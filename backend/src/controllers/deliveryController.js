const { pool } = require('../config/db');
const logger = require('../config/logger');
const { cancelShipmentOrders } = require('../services/delivery.service');
const { markContractShipmentCancelled } = require('../services/shipmentStore');
const { classifyCancellationOutcome } = require('../services/deliveryTracking');
const { notify } = require('../services/notificationService');
const { SYNC_EVENTS } = require('../services/realtimeService');

async function getUserDeliveries(req, res) {
  try {
    const userId = req.user.id;
    const { status } = req.query;

    let query = `
      SELECT c.id AS contract_id, c.status, c.start_date, c.end_date, c.lock_in_end_date,
             c.delivery_recipient, c.delivery_phone, c.delivery_address, c.delivery_landmark,
             c.delivery_city, c.delivery_state, c.delivery_pincode,
             c.delivery_status, c.delivery_direction, c.delivery_booked_at, c.delivery_cancel_reason,
             COALESCE(c.delivery_waybill, c.waybill, s.waybill) AS waybill,
             l.id AS listing_id, l.brand, l.model, l.imei, l.base_monthly_rent,
             u_lender.full_name AS lender_name, u_lender.upi_id AS lender_upi,
             u_renter.full_name AS renter_name, u_renter.upi_id AS renter_upi,
             s.status AS shipment_status, s.courier, s.pickup_scheduled_date AS assigned_at
      FROM contracts c
      JOIN listings l ON l.id = c.listing_id
      JOIN users u_lender ON u_lender.id = c.lender_id
      JOIN users u_renter ON u_renter.id = c.renter_id
      LEFT JOIN LATERAL (
        SELECT waybill, status, courier, pickup_scheduled_date
        FROM shipments
        WHERE contract_id = c.id
        ORDER BY created_at DESC
        LIMIT 1
      ) s ON TRUE
      WHERE (c.lender_id = $1 OR c.renter_id = $1)
    `;

    const params = [userId];
    if (status) {
      query += ` AND c.status = $${params.length + 1}`;
      params.push(status);
    }

    query += ` ORDER BY c.created_at DESC LIMIT 50`;

    const { rows } = await pool.query(query, params);
    res.json(rows);
  } catch (err) {
    res.status(500).json({ error: 'Failed to fetch deliveries', details: err.message });
  }
}

async function getDeliveryAddress(req, res) {
  const userId = req.user.id;
  try {
    const { rows } = await pool.query(
      `SELECT delivery_recipient, delivery_address, delivery_landmark, delivery_city,
              delivery_state, delivery_pincode, delivery_phone, full_name, phone
       FROM users WHERE id = $1`,
      [userId]
    );
    if (!rows.length) {
      return res.status(404).json({ error: 'User not found' });
    }
    const row = rows[0];
    return res.json({
      recipient: row.delivery_recipient || row.full_name || null,
      phone: row.delivery_phone || row.phone || null,
      address: row.delivery_address || null,
      landmark: row.delivery_landmark || null,
      city: row.delivery_city || null,
      state: row.delivery_state || null,
      pincode: row.delivery_pincode || null,
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to load delivery address', details: err.message });
  }
}

async function updateDeliveryAddress(req, res) {
  const userId = req.user.id;
  const {
    recipient,
    address,
    landmark,
    city,
    state,
    pincode,
    phone,
  } = req.body || {};

  const cleanAddress = String(address || '').trim();
  const cleanPincode = String(pincode || '').trim();
  if (cleanAddress.length < 5 || !/^\d{6}$/.test(cleanPincode)) {
    return res.status(400).json({ error: 'Full address (min 5 characters) and a valid 6-digit pincode are required' });
  }

  try {
    const { rows } = await pool.query(
      `UPDATE users
       SET delivery_recipient = $1,
           delivery_address = $2,
           delivery_landmark = $3,
           delivery_city = $4,
           delivery_state = $5,
           delivery_pincode = $6,
           delivery_phone = $7,
           updated_at = NOW()
       WHERE id = $8
       RETURNING delivery_recipient, delivery_address, delivery_landmark, delivery_city,
                 delivery_state, delivery_pincode, delivery_phone`,
      [
        recipient ? String(recipient).trim() : null,
        cleanAddress,
        landmark ? String(landmark).trim() : null,
        city ? String(city).trim() : null,
        state ? String(state).trim() : null,
        cleanPincode,
        phone ? String(phone).trim() : null,
        userId
      ]
    );

    if (!rows.length) {
      return res.status(404).json({ error: 'User not found' });
    }

    const row = rows[0];
    return res.json({
      success: true,
      delivery_address: {
        recipient: row.delivery_recipient || null,
        address: row.delivery_address,
        landmark: row.delivery_landmark || null,
        city: row.delivery_city || null,
        state: row.delivery_state || null,
        pincode: row.delivery_pincode,
        phone: row.delivery_phone || null,
      }
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to update delivery address', details: err.message });
  }
}

async function cancelDeliveryOrder(req, res) {
  const { contractId } = req.params;
  const userId = req.user.id;
  const reason = String(req.body?.reason || 'Cancelled by customer').slice(0, 300);

  const client = await pool.connect();
  try {
    await client.query('BEGIN');

    const contractCheck = await client.query(
      `SELECT id, listing_id, status, renter_id, lender_id, delivery_status, delivery_order_id
       FROM contracts WHERE id = $1`,
      [contractId]
    );

    if (!contractCheck.rows.length) {
      await client.query('ROLLBACK');
      return res.status(404).json({ error: 'Contract not found' });
    }

    const contract = contractCheck.rows[0];
    if (contract.renter_id !== userId && contract.lender_id !== userId) {
      await client.query('ROLLBACK');
      return res.status(403).json({ error: 'Not authorized to cancel this contract' });
    }

    if (['delivered', 'cancelled'].includes(contract.delivery_status)) {
      await client.query('ROLLBACK');
      return res.status(409).json({ error: `Delivery is already ${contract.delivery_status}.` });
    }

    if (contract.status !== 'active' && contract.status !== 'pending') {
      await client.query('ROLLBACK');
      return res.status(409).json({ error: 'Contract cannot be cancelled in this status' });
    }

    if (contract.delivery_order_id) {
      let cancelRes = null;
      let cancelErr = null;
      try {
        cancelRes = await cancelShipmentOrders([contract.delivery_order_id]);
      } catch (err) {
        cancelErr = err.message;
      }
      const outcome = classifyCancellationOutcome(cancelRes || {}, cancelErr);
      if (outcome.outcome === 'refused') {
        await client.query('ROLLBACK');
        return res.status(409).json({
          error: 'The courier has already collected this shipment, so it cannot be cancelled.',
          detail: outcome.message
        });
      }
    }

    await markContractShipmentCancelled(contract.id, reason);

    const nextContractStatus = contract.status === 'pending' ? 'terminated' : contract.status;
    await client.query(
      `UPDATE contracts
       SET delivery_status = 'cancelled',
           delivery_cancel_reason = $1,
           status = $2,
           delivery_updated_at = NOW(),
           updated_at = NOW()
       WHERE id = $3`,
      [reason, nextContractStatus, contractId]
    );

    if (contract.status === 'pending' && contract.listing_id) {
      await client.query(
        'UPDATE listings SET status = $1, updated_at = NOW() WHERE id = $2',
        ['active', contract.listing_id]
      );
    }

    await client.query('COMMIT');

    const otherPartyId = contract.renter_id === userId ? contract.lender_id : contract.renter_id;
    try {
      await notify(
        otherPartyId,
        'Delivery Order Cancelled',
        `Doorstep delivery for contract ${contractId.slice(0, 8)} was cancelled. Reason: ${reason}`,
        'rental'
      );
    } catch (notifyErr) {
      logger.warn(`Delivery cancel notify failed: ${notifyErr.message}`);
    }

    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.contractUpdated, {
        id: contractId,
        status: nextContractStatus,
        delivery_status: 'cancelled'
      });
      if (contract.status === 'pending' && contract.listing_id) {
        broadcast(SYNC_EVENTS.listingUpdated, { id: contract.listing_id, status: 'active' });
      }
    }

    return res.json({
      success: true,
      contract_id: contractId,
      delivery_status: 'cancelled',
      contract_status: nextContractStatus,
      message: 'Delivery order cancelled successfully'
    });
  } catch (err) {
    try { await client.query('ROLLBACK'); } catch (_) {}
    return res.status(500).json({ error: 'Failed to cancel delivery', details: err.message });
  } finally {
    client.release();
  }
}

module.exports = {
  getUserDeliveries,
  getDeliveryAddress,
  updateDeliveryAddress,
  cancelDeliveryOrder
};
