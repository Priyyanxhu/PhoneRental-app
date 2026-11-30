const { pool } = require('../config/db');
const { shouldAdvanceDeliveryStatus } = require('./deliveryTracking');
const logger = require('../config/logger');

/**
 * Persistent store for Shiprocket shipments and their live tracking data.
 *
 * Previously this data lived in a module-level array inside the delivery
 * controller, which meant every AWB/tracking record vanished on restart. It is
 * now backed by the `shipments` table (see database/schema.sql) with the same
 * JSON-shaped records the API returned before.
 *
 * `createShipmentStore(db)` lets tests inject an in-memory/SQL-compatible db.
 */
const SHIPMENT_COLUMNS = [
  'id',
  'contract_id',
  'listing_id',
  'created_by',
  'waybill',
  'awb_code',
  'shipment_id',
  'shiprocket_order_id',
  'booking_id',
  'parcel_tag',
  'customer_name',
  'customer_phone',
  'pincode',
  'phone_model',
  'direction',
  'courier',
  'status',
  'pickup_scheduled_date',
  'etd',
  'pod_status',
  'delivery_address',
  'landmark',
  'city',
  'state',
  'delivery_notes',
  'recipient_names',
  'contact_phones',
  'delivery_addresses',
  'scans',
  'cancel_reason',
  'cancelled_at',
  'last_webhook_at',
  'created_at',
  'updated_at'
];

const COLUMN_SET = new Set(SHIPMENT_COLUMNS);
const JSON_COLUMNS = ['recipient_names', 'contact_phones', 'delivery_addresses', 'scans'];
const IMMUTABLE_COLUMNS = new Set(['id', 'created_at', 'updated_at']);

function normalizeRow(row) {
  if (!row) return null;
  const out = { ...row };
  for (const column of JSON_COLUMNS) {
    if (typeof out[column] === 'string') {
      try {
        out[column] = JSON.parse(out[column]);
      } catch {
        out[column] = [];
      }
    }
    if (out[column] === null || out[column] === undefined) out[column] = [];
  }
  return out;
}

function toColumnValue(column, value) {
  if (JSON_COLUMNS.includes(column)) {
    if (value === null || value === undefined) return '[]';
    // node-postgres serialises JS arrays as PostgreSQL array literals, which is
    // not valid JSON for a JSONB column. Stringify objects/arrays explicitly.
    return typeof value === 'string' ? value : JSON.stringify(value);
  }
  return value;
}

function buildInsert(record) {
  const columns = SHIPMENT_COLUMNS.filter(
    (column) => record[column] !== undefined && COLUMN_SET.has(column)
  );
  if (!columns.length) throw new Error('Cannot insert an empty shipment record');
  const values = columns.map((column) => toColumnValue(column, record[column]));
  const placeholders = columns.map((_, index) => `$${index + 1}`);
  return {
    text: `INSERT INTO shipments (${columns.join(', ')}) VALUES (${placeholders.join(', ')}) RETURNING *`,
    values
  };
}

function buildUpdate(patch) {
  const columns = Object.keys(patch).filter(
    (column) => COLUMN_SET.has(column) && !IMMUTABLE_COLUMNS.has(column) && patch[column] !== undefined
  );
  if (!columns.length) return null;
  const values = columns.map((column) => toColumnValue(column, patch[column]));
  const assignments = columns.map((column, index) => `${column} = $${index + 1}`);
  return {
    text: `UPDATE shipments SET ${assignments.join(', ')}, updated_at = NOW() WHERE id = $${columns.length + 1} RETURNING *`,
    values: [...values, patch.id]
  };
}

function createShipmentStore(db = pool) {
  async function listShipments() {
    const { rows } = await db.query('SELECT * FROM shipments ORDER BY created_at DESC, id DESC');
    return rows.map(normalizeRow);
  }

  async function getShipmentByWaybill(waybill) {
    if (!waybill) return null;
    const { rows } = await db.query(
      'SELECT * FROM shipments WHERE waybill = $1 OR awb_code = $1 ORDER BY created_at DESC LIMIT 1',
      [waybill]
    );
    return normalizeRow(rows[0]);
  }

  async function getShipmentByRefs({ waybill, orderId, srOrderId, shipmentId } = {}) {
    const orderRef = orderId || srOrderId || null;
    if (!waybill && !orderRef && !shipmentId) return null;
    // `shiprocket_order_id` is BIGINT, so only feed it numeric values; anything
    // else is matched against the free-text booking reference instead.
    const numericOrderRef = /^\d+$/.test(String(orderRef || '')) ? String(orderRef) : null;
    const numericShipmentId = /^\d+$/.test(String(shipmentId || '')) ? String(shipmentId) : null;
    const { rows } = await db.query(
      `SELECT * FROM shipments
       WHERE waybill = $1 OR awb_code = $2 OR shiprocket_order_id = $3 OR booking_id = $4 OR shipment_id = $5
       ORDER BY created_at DESC LIMIT 1`,
      [waybill || null, waybill || null, numericOrderRef, orderRef, numericShipmentId]
    );
    return normalizeRow(rows[0]);
  }

  async function findShipmentByContract(contractId) {
    if (!contractId) return null;
    const { rows } = await db.query(
      'SELECT * FROM shipments WHERE contract_id = $1 ORDER BY created_at DESC LIMIT 1',
      [contractId]
    );
    return normalizeRow(rows[0]);
  }

  async function createShipment(record = {}) {
    const { text, values } = buildInsert(record);
    const { rows } = await db.query(text, values);
    return normalizeRow(rows[0]);
  }

  async function updateShipment(idOrShipment, patch = {}) {
    const target = idOrShipment && typeof idOrShipment === 'object' ? idOrShipment.id : idOrShipment;
    if (!target) return null;
    const statement = buildUpdate({ ...patch, id: target });
    if (!statement) return null;
    const { rows } = await db.query(statement.text, statement.values);
    return normalizeRow(rows[0]);
  }

  async function upsertContractShipment(contractId, patch = {}) {
    const existing = await findShipmentByContract(contractId);
    if (existing && String(existing.status).toUpperCase() !== 'CANCELLED') {
      return updateShipment(existing.id, patch);
    }
    return createShipment({ ...patch, contract_id: contractId });
  }

  async function markContractShipmentCancelled(contractId, reason) {
    const existing = await findShipmentByContract(contractId);
    if (!existing) return null;
    return updateShipment(existing.id, {
      status: 'CANCELLED',
      cancel_reason: reason || 'Cancelled by customer',
      cancelled_at: new Date().toISOString()
    });
  }

  async function markShipmentsCancelledByOrderIds(orderIds = [], reason = 'Cancelled by customer') {
    const cancelled = [];
    for (const orderId of orderIds) {
      const shipment = await getShipmentByRefs({ orderId });
      if (!shipment) continue;
      const updated = await updateShipment(shipment.id, {
        status: 'CANCELLED',
        cancel_reason: reason,
        cancelled_at: new Date().toISOString()
      });
      if (updated) cancelled.push(updated);
    }
    return cancelled;
  }

  /**
   * Mirrors a carrier milestone onto the linked contract row so the renter and
   * admin dashboards reflect delivered/failed/cancelled without a manual step.
   */
  async function updateContractDeliveryByRef({ waybill, orderId, status }) {
    if (!status || (!waybill && !orderId)) return null;
    const { rows } = await db.query(
      `SELECT * FROM contracts
       WHERE delivery_waybill = $1 OR delivery_order_id = $2
       ORDER BY created_at DESC LIMIT 1`,
      [waybill || null, orderId || null]
    );
    const contract = rows[0];
    if (!contract) return null;
    if (!shouldAdvanceDeliveryStatus(contract.delivery_status, status)) return contract;

    try {
      const { rows: updated } = await db.query(
        'UPDATE contracts SET delivery_status = $1, delivery_updated_at = NOW() WHERE id = $2 RETURNING *',
        [status, contract.id]
      );
      return updated[0] || contract;
    } catch (err) {
      logger.warn(`Failed to sync contract delivery status for ${contract.id}: ${err.message}`);
      return contract;
    }
  }

  return {
    listShipments,
    getShipmentByWaybill,
    getShipmentByRefs,
    findShipmentByContract,
    createShipment,
    updateShipment,
    upsertContractShipment,
    markContractShipmentCancelled,
    markShipmentsCancelledByOrderIds,
    updateContractDeliveryByRef
  };
}

const defaultStore = createShipmentStore(pool);

module.exports = {
  createShipmentStore,
  normalizeRow,
  ...defaultStore
};
