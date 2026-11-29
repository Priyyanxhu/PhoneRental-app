const crypto = require('crypto');
const bcrypt = require('bcryptjs');
const { pool } = require('../config/db');
const logger = require('../config/logger');
const { body, validationResult } = require('express-validator');
const { calculateRent, computeLockInEndDate, postContractEligibility } = require('../services/rentCalculation');
const { checkRentalVelocity } = require('../services/fraudService');
const { notify, notifyFromTemplate } = require('../services/notificationService');
const {
  createShipmentOrder,
  cancelShipmentOrders
} = require('../services/delivery.service');
const {
  findShipmentByContract,
  upsertContractShipment,
  markContractShipmentCancelled
} = require('../services/shipmentStore');
const { classifyCancellationOutcome } = require('../services/deliveryTracking');
const { SYNC_EVENTS } = require('../services/realtimeService');

function emitContractSync(req, payload = {}) {
  const broadcast = req?.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.contractUpdated, payload);
  }
}

const contractValidation = [
  body('listing_id').isUUID(),
  body('start_date').isISO8601(),
  body('rental_months').optional().isInt({ min: 5, max: 24 }),
];

const extendValidation = [
  body('months').isInt({ min: 1, max: 24 }),
];

/** Reads a delivery address from either { delivery: {...} } or flat fields. */
function normalizeDelivery(input) {
  if (!input || typeof input !== 'object') return null;
  const pick = (...keys) => {
    for (const key of keys) {
      const value = input[key];
      if (value != null && String(value).trim() !== '') return String(value).trim();
    }
    return null;
  };
  const address = pick('address', 'delivery_address', 'line1');
  const pincode = pick('pincode', 'zip', 'postal_code');
  const recipient = pick('recipient', 'name', 'full_name');
  const phone = pick('phone', 'mobile', 'phone_number');
  const city = pick('city');
  const state = pick('state');
  const landmark = pick('landmark', 'area', 'locality');
  if (!address && !pincode && !recipient && !phone && !city && !state && !landmark) return null;
  return { recipient, phone, address, landmark, city, state, pincode };
}

function isCompleteAddress(address) {
  return Boolean(address && address.address && /^\d{6}$/.test(String(address.pincode || '')));
}

function deliveryColumns() {
  return {
    delivery_recipient: 'delivery_recipient',
    delivery_phone: 'delivery_phone',
    delivery_address: 'delivery_address',
    delivery_landmark: 'delivery_landmark',
    delivery_city: 'delivery_city',
    delivery_state: 'delivery_state',
    delivery_pincode: 'delivery_pincode'
  };
}

function deliveryParams(address) {
  const columns = deliveryColumns();
  return Object.keys(columns).map((key) => {
    const field = key.replace('delivery_', '');
    return address ? (address[field] || null) : null;
  });
}

async function saveDeliveryAddress(contractId, address) {
  const columns = deliveryColumns();
  const keys = Object.keys(columns);
  const setClause = keys.map((key, index) => `${columns[key]} = $${index + 1}`).join(', ');
  await pool.query(
    `UPDATE contracts SET ${setClause}, delivery_updated_at = NOW() WHERE id = $${keys.length + 1}`,
    [...deliveryParams(address), contractId]
  );
}

/**
 * Books the doorstep shipment for a rental request. Never throws: a carrier
 * failure leaves the contract intact and the delivery retryable from the app.
 */
async function bookContractDelivery(contract, listing, address) {
  const phoneLabel = `${listing.brand || ''} ${listing.model || ''}`.trim() || 'Smartphone';

  // The address carried by an owner-confirmed request is the owner's pickup
  // point (reverse pickup: owner doorstep -> PhoneRent hub). A renter's address
  // is where the phone is delivered (forward: PhoneRent hub -> renter).
  const isReversePickup = contract.delivery_direction
    ? contract.delivery_direction === 'reverse_pickup'
    : true;
  const direction = isReversePickup ? 'reverse_pickup' : 'forward';

  const result = await createShipmentOrder({
    bookingId: 'PR-' + String(contract.id || '').replace(/-/g, '').slice(0, 12).toUpperCase(),
    customerName: address.recipient || 'PhoneRent Customer',
    customerPhone: address.phone || '9999999999',
    customerEmail: 'support@phonerent.app',
    deliveryAddress: address.address,
    address2: address.landmark || '',
    city: address.city || 'Mumbai',
    state: address.state || 'Maharashtra',
    pincode: address.pincode,
    phoneModel: phoneLabel,
    declaredValue: Number(listing.purchase_price) || 1000,
    isReversePickup,
    itemName: isReversePickup ? `Rental Pickup: ${phoneLabel}` : `Rental Delivery: ${phoneLabel}`
  });

  const status = result.success ? 'booked' : 'booking_failed';
  const waybill = result.waybill || null;
  const orderId = result.shiprocketOrderId || null;

  try {
    await pool.query(
      `UPDATE contracts
         SET delivery_status = $1, delivery_waybill = $2, delivery_order_id = $3,
             delivery_booked_at = CASE WHEN $4 THEN NOW() ELSE delivery_booked_at END,
             delivery_updated_at = NOW()
       WHERE id = $5`,
      [status, waybill, orderId, result.success === true, contract.id]
    );
  } catch (err) {
    logger.warn(`Failed to persist delivery booking for contract ${contract.id}: ${err.message}`);
  }

  await upsertContractShipment(contract.id, {
    direction,
    waybill: waybill || null,
    awb_code: result.awbCode || null,
    shipment_id: result.shipmentId || null,
    shiprocket_order_id: orderId,
    booking_id: 'PR-' + String(contract.id || '').replace(/-/g, '').slice(0, 12).toUpperCase(),
    parcel_tag: 'PR-PKT-' + Date.now().toString(36).slice(-6).toUpperCase(),
    customer_name: address.recipient || 'PhoneRent Customer',
    customer_phone: address.phone || '9999999999',
    pincode: address.pincode,
    phone_model: phoneLabel,
    courier: result.carrier || 'Shiprocket Express Logistics',
    status: result.success ? (result.status || 'ORDER_CREATED') : 'NOT_MANIFESTED',
    pickup_scheduled_date: result.pickupScheduledDate || null,
    delivery_address: address.address,
    landmark: address.landmark || '',
    city: address.city || 'Mumbai',
    state: address.state || 'Maharashtra',
    recipient_names: [address.recipient || 'PhoneRent Customer'],
    contact_phones: [{ phone: address.phone || '9999999999', label: 'Primary Contact' }],
    delivery_addresses: [{
      label: isReversePickup ? 'Pickup Address (Owner)' : 'Delivery Address (Renter)',
      address: address.address,
      landmark: address.landmark || '',
      city: address.city || 'Mumbai',
      state: address.state || 'Maharashtra',
      pincode: address.pincode
    }],
    tracking_url: result.trackingUrl || null,
    delivery_book_status: status
  });

  logger.info(`${isReversePickup ? 'Reverse pickup' : 'Forward delivery'} ${status} for contract ${contract.id} (${waybill || 'no AWB yet'})`);

  return {
    status,
    waybill,
    order_id: orderId,
    tracking_url: result.trackingUrl || null,
    direction,
    message: result.success
      ? (isReversePickup
          ? 'Doorstep pickup booked with the courier partner.'
          : 'Doorstep delivery booked with the courier partner.')
      : (result.message || 'Carrier booking is pending and will be retried automatically.')
  };
}

async function loadContractForDelivery(contractId, userId) {
  const { rows } = await pool.query('SELECT * FROM contracts WHERE id = $1', [contractId]);
  if (!rows.length) return { error: { status: 404, message: 'Contract not found' } };
  const contract = rows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [userId]);
  const isAdmin = adminRows[0]?.is_admin === true;
  const isRenter = contract.renter_id === userId;
  const isLender = contract.lender_id === userId;
  if (!isAdmin && !isRenter && !isLender) return { error: { status: 403, message: 'Not a party to this contract' } };
  return { contract, isAdmin, isRenter, isLender };
}


const PLATFORM_EMAIL = 'platform@phonerent.app';

/**
 * The PhoneRent platform account. Owner-initiated leases (the owner confirming
 * the handover on their own listing) are booked against this account so the
 * owner is paid every month without being their own renter.
 */
async function ensurePlatformAccountId() {
  const { rows: existing } = await pool.query('SELECT * FROM users WHERE email = $1', [PLATFORM_EMAIL]);
  if (existing[0]?.id) return existing[0].id;

  const passwordHash = await bcrypt.hash(crypto.randomBytes(24).toString('hex'), 10);
  try {
    const { rows: created } = await pool.query(
      `INSERT INTO users (email, phone, password_hash, role, full_name, kyc_status)
       VALUES ($1,$2,$3,$4,$5,'verified') RETURNING id`,
      [PLATFORM_EMAIL, '9999000001', passwordHash, 'both', 'PhoneRent Platform']
    );
    if (created[0]?.id) {
      logger.info('Platform rental account created for owner-initiated leases');
      return created[0].id;
    }
  } catch (err) {
    logger.warn(`Platform account insert failed: ${err.message}`);
    const { rows: retry } = await pool.query('SELECT * FROM users WHERE email = $1', [PLATFORM_EMAIL]);
    if (retry[0]?.id) return retry[0].id;
  }
  throw new Error('Platform rental account is unavailable');
}


async function requestRental(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const renterId = req.user.id;
  const { listing_id, start_date } = req.body;
  const insurance = req.body.insurance === true || req.body.insurance === 'true';

  const requestedTerm = Number(req.body.rental_months);
  const rentalMonths = Number.isFinite(requestedTerm) && req.body.rental_months != null
    ? Math.min(24, Math.max(5, Math.round(requestedTerm)))
    : 5;

  const velocity = await checkRentalVelocity(renterId);
  if (velocity.flagged) {
    return res.status(429).json({ error: 'Too many rental requests. Please try again later.', count: velocity.count });
  }

  const { rows: listing } = await pool.query(
    'SELECT * FROM listings WHERE id = $1 AND status = $2 AND box_verification_status = $3',
    [listing_id, 'active', 'approved']
  );
  if (!listing.length) return res.status(404).json({ error: 'Active, box-verified listing not found' });

  // Dual-mode handover: when the listing's own owner confirms the lease the
  // phone is collected from their address (reverse pickup, hub is the
  // destination) and the platform account is the lease counterparty. Anyone
  // else is a normal rental delivered forward to the address they type here.
  const isOwnerRequest = listing[0].lender_id === renterId;
  const deliveryDirection = isOwnerRequest ? 'reverse_pickup' : 'forward';
  const effectiveRenterId = isOwnerRequest ? await ensurePlatformAccountId() : renterId;

  const rentCalc = calculateRent(listing[0].purchase_date, listing[0].base_monthly_rent, start_date);
  const lockInEnd = computeLockInEndDate(start_date, rentalMonths);
  const insurancePremium = insurance ? Math.round(rentCalc.monthlyRent * 0.05 * 100) / 100 : 0;

  // Doorstep delivery is collected with the rental request so the courier
  // pickup can start the moment the customer confirms the lease.
  const delivery = normalizeDelivery(req.body.delivery ?? req.body);
  const deliveryStatus = !delivery ? 'not_requested' : isCompleteAddress(delivery) ? 'pending' : 'awaiting_address';

  const client = await pool.connect();
  let createdContract;
  try {
    await client.query('BEGIN');
    await client.query('UPDATE listings SET status = $1 WHERE id = $2', ['rented', listing_id]);
      // Notify every connected client that this listing just became rented.
      const broadcast = req.app.get('broadcast');
      if (typeof broadcast === 'function') {
        broadcast('listing:updated', { id: listing_id, status: 'rented' });
      }
    const { rows } = await client.query(
      `INSERT INTO contracts (listing_id, lender_id, renter_id, start_date, lock_in_end_date, monthly_rent, buyout_price, status, insurance_covered, insurance_premium,
                              delivery_recipient, delivery_phone, delivery_address, delivery_landmark, delivery_city, delivery_state, delivery_pincode, delivery_status, delivery_direction)
       VALUES ($1,$2,$3,$4,$5,$6,$7,'pending',$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18)
       RETURNING *`,
      [
        listing_id, listing[0].lender_id, effectiveRenterId, start_date, lockInEnd, rentCalc.monthlyRent, listing[0].buyout_price || null,
        insurance, insurancePremium,
        delivery?.recipient || null, delivery?.phone || null, delivery?.address || null,
        delivery?.landmark || null, delivery?.city || null, delivery?.state || null,
        delivery?.pincode || null, deliveryStatus, deliveryDirection
      ]
    );
    createdContract = rows[0];
    await client.query(
      `INSERT INTO escrow (contract_id, amount_held, amount_released, status) VALUES ($1, 0, 0, 'held')`,
      [rows[0].id]
    );
    if (insurance) {
      await client.query(
        `INSERT INTO insurance_policies (contract_id, renter_id, lender_id, coverage_amount, premium_amount, status)
         VALUES ($1, $2, $3, $4, $5, 'active')`,
        [rows[0].id, effectiveRenterId, listing[0].lender_id, Math.round(rentCalc.monthlyRent * 10 * 100) / 100, insurancePremium]
      );
    }
    await client.query('COMMIT');

    // After a successful commit, broadcast the new contract to every
    // connected client so the renter's "My Contracts" and the admin's
    // contract list refresh without polling.
    if (typeof broadcast === 'function') {
      broadcast('contract:updated', {
        id: createdContract.id,
        listing_id,
        status: createdContract.status,
        renter_id: effectiveRenterId,
        lender_id: listing[0].lender_id
      });
    }
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }

  await notifyFromTemplate(
    listing[0].lender_id,
    'contractRequested',
    listing[0].brand,
    listing[0].model
  );

  // Start the delivery process immediately (best effort, never blocks the lease).
  let deliveryResult = null;
  if (delivery && isCompleteAddress(delivery)) {
    try {
      deliveryResult = await bookContractDelivery(createdContract, listing[0], delivery);
    } catch (err) {
      logger.warn(`Delivery booking failed for contract ${createdContract.id}: ${err.message}`);
      deliveryResult = { status: 'booking_failed', message: 'Carrier booking failed and can be retried from the contract screen.' };
    }
  }

  // Re-read the row so the response carries the real delivery_booked_at /
  // delivery_updated_at written by the booking instead of the pre-book values.
  let responseContract = createdContract;
  if (deliveryResult && createdContract?.id) {
    try {
      const { rows } = await pool.query('SELECT * FROM contracts WHERE id = $1', [createdContract.id]);
      if (rows[0]) responseContract = rows[0];
    } catch (err) {
      logger.warn(`Could not refresh contract after delivery booking: ${err.message}`);
    }
  }

  res.status(201).json({
    ...responseContract,
    ...(deliveryResult
      ? {
          delivery_status: deliveryResult.status,
          delivery_waybill: deliveryResult.waybill || responseContract.delivery_waybill || null,
          delivery_order_id: deliveryResult.order_id || responseContract.delivery_order_id || null
        }
      : {}),
    delivery_tracking_url: deliveryResult?.tracking_url || null,
    delivery_direction: deliveryDirection,
    delivery_message: deliveryResult?.message
      || (deliveryStatus === 'awaiting_address' ? 'Add your delivery address to start the doorstep pickup.' : null),
    monthly_rent_calc: rentCalc
  });

  // Notify the operations team that the user placed a delivery (rental order).
  try {
    const { rows: adminRows } = await pool.query('SELECT id FROM users WHERE is_admin = TRUE');
    const lenderRow = (await pool.query(
      'SELECT id, full_name, upi_id FROM users WHERE id = $1',
      [listing[0].lender_id]
    )).rows[0];
    const renterRow = (await pool.query(
      'SELECT id, full_name, upi_id FROM users WHERE id = $1',
      [effectiveRenterId]
    )).rows[0];
    for (const admin of adminRows) {
      await notifyFromTemplate(
        admin.id,
        'rentalOrderPlaced',
        listing[0].brand,
        listing[0].model,
        listing[0].imei,
        lenderRow?.full_name || 'Lender',
        lenderRow?.upi_id || '',
        renterRow?.full_name || 'Renter',
        deliveryResult?.waybill || null,
        deliveryDirection
      );
    }
  } catch (err) {
    logger.warn(`Admin rental order notification failed: ${err.message}`);
  }
}

async function acceptContract(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.lender_id, c.renter_id, c.status, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: au3 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin3 = au3[0]?.is_admin === true;
  if (!isAdmin3 && rows[0].lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (rows[0].status !== 'pending') return res.status(409).json({ error: 'Contract not in pending state' });

  const handoffToken = crypto.randomBytes(16).toString('hex');
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET status = 'active', handoff_token = $1, updated_at = NOW() WHERE id = $2 RETURNING *`,
    [handoffToken, contractId]
  );

  // Seed the first monthly rent installment so the renter can pay it via
  // Razorpay. Later installments are generated by paymentScheduler.
  try {
    await pool.query(
      `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, gateway)
       SELECT c.id, c.renter_id, c.lender_id, c.monthly_rent, GREATEST(c.start_date, CURRENT_DATE), 'pending', 'razorpay'
       FROM contracts c
       WHERE c.id = $1
         AND NOT EXISTS (SELECT 1 FROM transactions t WHERE t.contract_id = c.id)`,
      [contractId]
    );
  } catch (err) {
    logger.warn(`Failed to seed first rent installment for contract ${contractId}: ${err.message}`);
  }

  await notifyFromTemplate(rows[0].renter_id, 'contractAccepted', rows[0].brand, rows[0].model);
  emitContractSync(req, { id: contractId, status: 'active', renter_id: rows[0].renter_id, lender_id: rows[0].lender_id });
  res.json(updated[0]);
}

async function getMyContracts(req, res) {
  const { role } = req.query;
  let query, params;
  if (role === 'lender') {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.lender_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  } else if (role === 'renter') {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.renter_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  } else {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.lender_id = $1 OR c.renter_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  }
  const { rows } = await pool.query(query, params);
  res.json(rows);
}

async function getContract(req, res) {
  const { rows } = await pool.query(
    `SELECT c.*, l.brand, l.model, l.imei, l.purchase_date, l.base_monthly_rent
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [req.params.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin = adminRows[0]?.is_admin === true;
  if (!isAdmin && rows[0].lender_id !== req.user.id && rows[0].renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  res.json(rows[0]);
}

async function contractEligibility(req, res) {
  const { rows } = await pool.query('SELECT lock_in_end_date, status FROM contracts WHERE id = $1', [req.params.id]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const eligibility = postContractEligibility(rows[0].lock_in_end_date);
  eligibility.contract_status = rows[0].status;
  res.json(eligibility);
}

async function sellPhone(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.lender_id, c.status, c.lock_in_end_date, c.buyout_price,
            l.brand, l.model, l.purchase_price, l.purchase_date,
            lu.full_name AS lender_name, lu.upi_id, lu.bank_account_no
     FROM contracts c
     JOIN listings l ON l.id = c.listing_id
     JOIN users lu ON lu.id = c.lender_id
     WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin = adminRows[0]?.is_admin === true;
  if (!isAdmin && c.lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const elig = postContractEligibility(c.lock_in_end_date);
  if (!isAdmin && !elig.canLenderSell) {
    return res.status(409).json({ error: '5-month minimum lock-in period is not yet completed.' });
  }

  const { calculateBuyoutPrice } = require('../services/rentCalculation');
  const buyoutInfo = calculateBuyoutPrice(c.purchase_price, c.purchase_date);
  if (!buyoutInfo.eligible) {
    return res.status(400).json({ error: buyoutInfo.reason });
  }

  const finalBuyoutPrice = c.buyout_price ? Number(c.buyout_price) : buyoutInfo.buyoutPrice;
  const { notify } = require('../services/notificationService');

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('UPDATE contracts SET status = $1, buyout_price = $2, end_date = CURRENT_DATE, updated_at = NOW() WHERE id = $3', ['sold', finalBuyoutPrice, contractId]);
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['sold', contractId]);

    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast('contract:updated', { id: contractId, status: 'sold' });
      broadcast('listing:updated', { id: contractId, status: 'sold' });
    }

    // Auto-create payout request for Lender's buyout amount
    const payoutRes = await client.query(
      `INSERT INTO payout_requests (lender_id, amount, status)
       VALUES ($1, $2, 'approved') RETURNING *`,
      [c.lender_id, finalBuyoutPrice]
    );

    await notify(
      c.lender_id,
      'Phone Sold to App Owner! 🎉',
      `Your ${c.brand} ${c.model} was bought out for ₹${finalBuyoutPrice} (${buyoutInfo.percent}% of invoice price). Funds have been credited to your linked account.`,
      'payout'
    );

    await client.query('COMMIT');
    res.json({
      message: `Phone sold to app owner successfully for ₹${finalBuyoutPrice} (${buyoutInfo.percent}% rate)!`,
      contract_id: contractId,
      buyout_price: finalBuyoutPrice,
      percent: buyoutInfo.percent,
      age_months: buyoutInfo.ageInMonths,
      payout: payoutRes.rows[0]
    });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function returnPhone(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.lender_id, c.renter_id, c.status, c.lock_in_end_date,
            l.brand, l.model, l.city,
            lu.full_name AS lender_name, lu.phone AS lender_phone
     FROM contracts c
     JOIN listings l ON l.id = c.listing_id
     JOIN users lu ON lu.id = c.lender_id
     WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin = adminRows[0]?.is_admin === true;
  if (!isAdmin && c.lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const elig = postContractEligibility(c.lock_in_end_date);
  if (!isAdmin && !elig.canLenderRecall) {
    return res.status(409).json({ error: `Lock-in not yet completed. ${elig.remainingMonths} month(s) remaining.` });
  }

  const { createShipmentOrder } = require('../services/delivery.service');
  const { notify } = require('../services/notificationService');

  const pickupPhone = c.lender_phone || '9999999999';
  const pickupCity = c.city || 'Mumbai';
  const returnShipment = await createShipmentOrder({
    bookingId: `RET-${contractId.slice(0, 8)}`,
    customerName: c.lender_name || 'Lender',
    customerPhone: pickupPhone,
    deliveryAddress: c.city || 'Lender Address',
    city: pickupCity,
    pincode: '400001',
    phoneModel: `${c.brand} ${c.model}`,
    isReversePickup: true
  });

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query(
      `UPDATE contracts
       SET status = $1, end_date = CURRENT_DATE, waybill = $2,
           delivery_waybill = $2, delivery_order_id = $3, delivery_direction = 'reverse_pickup',
           delivery_status = $4, delivery_booked_at = CASE WHEN $5 THEN NOW() ELSE delivery_booked_at END,
           updated_at = NOW()
       WHERE id = $6`,
      [
        'returned',
        returnShipment.waybill || null,
        returnShipment.shiprocketOrderId ? String(returnShipment.shiprocketOrderId) : null,
        returnShipment.success ? 'booked' : 'pending',
        returnShipment.success === true,
        contractId
      ]
    );
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['returned', contractId]);
    await client.query('COMMIT');

    await upsertContractShipment(contractId, {
      direction: 'reverse_pickup',
      waybill: returnShipment.waybill || null,
      awb_code: returnShipment.awbCode || null,
      shipment_id: returnShipment.shipmentId || null,
      shiprocket_order_id: returnShipment.shiprocketOrderId || null,
      booking_id: `RET-${contractId.slice(0, 8).toUpperCase()}`,
      parcel_tag: 'PR-RET-' + Date.now().toString(36).slice(-6).toUpperCase(),
      customer_name: c.lender_name || 'Lender',
      customer_phone: pickupPhone,
      pincode: '400001',
      phone_model: `${c.brand} ${c.model}`,
      courier: returnShipment.carrier || 'Shiprocket Express Logistics',
      status: returnShipment.success ? (returnShipment.status || 'REVERSE_PICKUP_INITIATED') : 'BOOKING_PENDING',
      pickup_scheduled_date: returnShipment.pickupScheduledDate || null,
      delivery_address: c.city || 'Lender Address',
      city: pickupCity,
      state: 'Maharashtra'
    }).catch((err) => logger.warn(`Could not save return shipment record: ${err.message}`));

    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast('contract:updated', { id: contractId, status: 'returned' });
      broadcast('listing:updated', { id: contractId, status: 'returned' });
    }

    await notify(
      c.lender_id,
      'Device Return Recall Initiated 🚚',
      returnShipment.waybill
        ? `Your lock-in is complete! Shiprocket reverse pickup for ${c.brand} ${c.model} has been booked. Tracking AWB: ${returnShipment.waybill}`
        : `Your lock-in is complete! Reverse pickup for ${c.brand} ${c.model} has been requested. Tracking will appear once the carrier scans the parcel.`,
      'contract'
    );

    res.json({
      message: returnShipment.waybill
        ? 'Lock-in completed! Device recall & Shiprocket return pickup initiated.'
        : 'Lock-in completed! Return pickup requested — carrier booking is pending.',
      contract_id: contractId,
      waybill: returnShipment.waybill || null,
      carrier: returnShipment.carrier || null
    });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function extendContract(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const contractId = req.params.id;
  const months = Number(req.body.months);
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.end_date, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.renter_id !== req.user.id) return res.status(403).json({ error: 'Only the renter can extend' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const base = c.end_date ? new Date(c.end_date) : new Date();
  base.setMonth(base.getMonth() + months);
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET end_date = $1, updated_at = NOW() WHERE id = $2 RETURNING *`,
    [base.toISOString().split('T')[0], contractId]
  );
  res.json(updated[0]);
}

async function earlyReturn(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.listing_id, c.renter_id, c.lender_id, c.status, c.end_date,
            c.delivery_recipient, c.delivery_phone, c.delivery_address, c.delivery_landmark,
            c.delivery_city, c.delivery_state, c.delivery_pincode,
            l.brand, l.model, l.purchase_price
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.renter_id !== req.user.id) return res.status(403).json({ error: 'Only the renter can request an early return' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  let returnShipment = null;
  if (c.delivery_address && /^\d{6}$/.test(String(c.delivery_pincode || ''))) {
    try {
      returnShipment = await createShipmentOrder({
        bookingId: `ERET-${contractId.slice(0, 8).toUpperCase()}`,
        customerName: c.delivery_recipient || 'PhoneRent Renter',
        customerPhone: c.delivery_phone || '9999999999',
        deliveryAddress: c.delivery_address,
        address2: c.delivery_landmark || '',
        city: c.delivery_city || 'Mumbai',
        state: c.delivery_state || 'Maharashtra',
        pincode: c.delivery_pincode,
        phoneModel: `${c.brand} ${c.model}`,
        declaredValue: Number(c.purchase_price) || 1000,
        isReversePickup: true
      });
    } catch (err) {
      logger.warn(`Early return reverse pickup failed: ${err.message}`);
    }
  }

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query(
      `UPDATE contracts
       SET status = $1, end_date = CURRENT_DATE,
           waybill = COALESCE($2, waybill),
           delivery_waybill = COALESCE($2, delivery_waybill),
           delivery_order_id = COALESCE($3, delivery_order_id),
           delivery_direction = 'reverse_pickup',
           delivery_status = CASE WHEN $4 IS NOT NULL THEN $4 ELSE delivery_status END,
           updated_at = NOW()
       WHERE id = $5`,
      [
        'returned',
        returnShipment?.waybill || null,
        returnShipment?.shiprocketOrderId ? String(returnShipment.shiprocketOrderId) : null,
        returnShipment ? (returnShipment.success ? 'booked' : 'pending') : null,
        contractId
      ]
    );
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['returned', contractId]);
    await client.query('COMMIT');

    if (returnShipment) {
      await upsertContractShipment(contractId, {
        direction: 'reverse_pickup',
        waybill: returnShipment.waybill || null,
        awb_code: returnShipment.awbCode || null,
        shipment_id: returnShipment.shipmentId || null,
        shiprocket_order_id: returnShipment.shiprocketOrderId || null,
        booking_id: `ERET-${contractId.slice(0, 8).toUpperCase()}`,
        parcel_tag: 'PR-ERET-' + Date.now().toString(36).slice(-6).toUpperCase(),
        customer_name: c.delivery_recipient || 'PhoneRent Renter',
        customer_phone: c.delivery_phone || '9999999999',
        pincode: c.delivery_pincode,
        phone_model: `${c.brand} ${c.model}`,
        courier: returnShipment.carrier || 'Shiprocket Express Logistics',
        status: returnShipment.success ? (returnShipment.status || 'REVERSE_PICKUP_INITIATED') : 'BOOKING_PENDING',
        delivery_address: c.delivery_address,
        city: c.delivery_city || 'Mumbai',
        state: c.delivery_state || 'Maharashtra'
      }).catch(() => {});
    }

    const broadcast = req?.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.contractUpdated, { id: contractId, status: 'returned', waybill: returnShipment?.waybill || null });
      broadcast(SYNC_EVENTS.listingUpdated, { id: c.listing_id, status: 'returned' });
    }
    await notifyFromTemplate(c.lender_id, 'checkinComplete', c.brand, c.model);
    res.json({
      message: 'Early return requested',
      contract_id: contractId,
      waybill: returnShipment?.waybill || null
    });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function handoffCheckout(req, res) {
  const contractId = req.params.id;
  const { token } = req.body;
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.handoff_token, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: au1 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin1 = au1[0]?.is_admin === true;
  if (!isAdmin1 && c.renter_id !== req.user.id && c.lender_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });
  if (!isAdmin1 && (!c.handoff_token || c.handoff_token !== token)) {
    return res.status(400).json({ error: 'Invalid handoff code' });
  }
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET checked_out_at = NOW(), updated_at = NOW() WHERE id = $1 RETURNING *`,
    [contractId]
  );
  await notify(rows[0].lender_id, 'Device checked out', `The ${c.brand} ${c.model} was checked out.`, 'rental');
  emitContractSync(req, { id: contractId, checked_out: true });
  res.json(updated[0]);
}

async function handoffCheckin(req, res) {
  const contractId = req.params.id;
  const { token } = req.body;
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.handoff_token, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: au2 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin2 = au2[0]?.is_admin === true;
  if (!isAdmin2 && c.renter_id !== req.user.id && c.lender_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  if (!isAdmin2 && (!c.handoff_token || c.handoff_token !== token)) {
    return res.status(400).json({ error: 'Invalid handoff code' });
  }
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET checked_in_at = NOW(), updated_at = NOW() WHERE id = $1 RETURNING *`,
    [contractId]
  );
  emitContractSync(req, { id: contractId, checked_in: true });
  res.json(updated[0]);
}

async function returnInspection(req, res) {
  const contractId = req.params.id;
  const { condition_grade, notes } = req.body;
  const allowed = ['excellent', 'good', 'fair', 'poor'];
  if (condition_grade && !allowed.includes(condition_grade)) {
    return res.status(400).json({ error: 'Invalid condition grade' });
  }
  const { rows } = await pool.query('SELECT lender_id, status FROM contracts WHERE id = $1', [contractId]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: au3 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin3 = au3[0]?.is_admin === true;
  if (!isAdmin3 && rows[0].lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });

  const { rows: updated } = await pool.query(
    `UPDATE contracts SET return_condition_grade = $1, return_notes = $2, updated_at = NOW()
     WHERE id = $3 RETURNING *`,
    [condition_grade || null, notes || null, contractId]
  );
  emitContractSync(req, { id: contractId, inspection_saved: true });
  res.json(updated[0]);
}

/**
 * GET /contracts/:id/delivery - current doorstep delivery state + shipment.
 */
async function getContractDelivery(req, res) {
  const loaded = await loadContractForDelivery(req.params.id, req.user.id);
  if (loaded.error) return res.status(loaded.error.status).json({ error: loaded.error.message });
  const { contract } = loaded;

  const shipment = await findShipmentByContract(contract.id);
  res.json({
    contract_id: contract.id,
    status: contract.delivery_status || 'not_requested',
    recipient: contract.delivery_recipient || null,
    phone: contract.delivery_phone || null,
    address: contract.delivery_address || null,
    landmark: contract.delivery_landmark || null,
    city: contract.delivery_city || null,
    state: contract.delivery_state || null,
    pincode: contract.delivery_pincode || null,
    waybill: contract.delivery_waybill || shipment?.waybill || null,
    order_id: contract.delivery_order_id || shipment?.shiprocket_order_id || null,
    direction: shipment?.direction || contract.delivery_direction || 'reverse_pickup',
    cancel_reason: contract.delivery_cancel_reason || null,
    booked_at: contract.delivery_booked_at || null,
    updated_at: contract.delivery_updated_at || null,
    shipment: shipment || null,
    editable: !['delivered', 'cancelled'].includes(contract.delivery_status)
  });
}

/**
 * PUT /contracts/:id/delivery - edit the address, or book delivery if it is
 * still pending (renter & lender of the contract, or an admin, may edit).
 */
async function updateContractDelivery(req, res) {
  const loaded = await loadContractForDelivery(req.params.id, req.user.id);
  if (loaded.error) return res.status(loaded.error.status).json({ error: loaded.error.message });
  const { contract } = loaded;

  if (['delivered', 'cancelled'].includes(contract.delivery_status)) {
    return res.status(409).json({ error: 'Delivery for this contract can no longer be edited.' });
  }

  const delivery = normalizeDelivery(req.body.delivery ?? req.body);
  if (!delivery || !isCompleteAddress(delivery)) {
    return res.status(400).json({ error: 'Full delivery address and a 6-digit pincode are required.' });
  }

  const { rows: listingRows } = await pool.query(
    'SELECT brand, model, purchase_price FROM listings WHERE id = $1',
    [contract.listing_id]
  );
  const listing = listingRows[0] || {};

  const refetchContract = async () => {
    const { rows } = await pool.query('SELECT * FROM contracts WHERE id = $1', [contract.id]);
    return rows[0] || {};
  };

  // This shipment is a reverse pickup, so the stored address IS the courier's
  // pickup point: changing it means cancelling the old Shiprocket order and
  // booking a brand new one against the corrected address.
  const existingShipment = await findShipmentByContract(contract.id);
  const hasOrder = Boolean(contract.delivery_order_id) || Boolean(existingShipment);
  if (hasOrder) {
    let cancelResult = null;
    let cancelError = null;
    if (contract.delivery_order_id) {
      try {
        cancelResult = await cancelShipmentOrders([contract.delivery_order_id]);
      } catch (err) {
        cancelError = err.message;
        logger.warn(`Carrier cancellation before rebook failed for contract ${contract.id}: ${err.message}`);
      }
    }

    const cancellation = classifyCancellationOutcome(cancelResult || {}, cancelError);
    if (cancellation.outcome === 'refused') {
      return res.status(409).json({
        error: 'This shipment has already been collected by the courier and cannot be rebooked. Contact PhoneRent support to arrange a correction.',
        detail: cancellation.message
      });
    }
    if (cancellation.outcome === 'unavailable' && contract.delivery_order_id) {
      return res.status(502).json({
        error: 'The courier could not be reached to cancel the existing shipment, so a new booking was not created. Your saved address was left unchanged; please try again shortly.',
        detail: cancellation.message
      });
    }

    await pool.query(
      `UPDATE contracts SET delivery_order_id = NULL, delivery_waybill = NULL,
              delivery_status = 'pending', delivery_booked_at = NULL, delivery_updated_at = NOW()
       WHERE id = $1`,
      [contract.id]
    );
  }

  await saveDeliveryAddress(contract.id, delivery);

  const booking = await bookContractDelivery(contract, listing, delivery);
  const fresh = await refetchContract();
  emitContractSync(req, { id: contract.id, delivery_status: booking.status, waybill: booking.waybill });
  return res.json({
    ...fresh,
    delivery_tracking_url: booking.tracking_url,
    delivery_message: booking.message
  });
}

/**
 * DELETE /contracts/:id/delivery - cancel the shipment. A contract that is
 * still pending is terminated and its listing goes back on the market.
 */
async function cancelContractDelivery(req, res) {
  const loaded = await loadContractForDelivery(req.params.id, req.user.id);
  if (loaded.error) return res.status(loaded.error.status).json({ error: loaded.error.message });
  const { contract } = loaded;

  if (['delivered', 'cancelled'].includes(contract.delivery_status)) {
    return res.status(409).json({ error: 'Delivery is already ' + contract.delivery_status + '.' });
  }

  const reason = String(req.body.reason || 'Cancelled by customer').slice(0, 300);

  let carrierCancellation = { outcome: 'none', message: '' };
  if (contract.delivery_order_id) {
    let result = null;
    let cancelError = null;
    try {
      result = await cancelShipmentOrders([contract.delivery_order_id]);
    } catch (err) {
      cancelError = err.message;
      logger.warn(`Carrier cancellation errored for contract ${contract.id}: ${err.message}`);
    }
    carrierCancellation = classifyCancellationOutcome(result || {}, cancelError);

    if (carrierCancellation.outcome === 'refused') {
      return res.status(409).json({
        error: 'The courier has already collected this shipment, so it cannot be cancelled. Contact PhoneRent support to handle the return.',
        detail: carrierCancellation.message
      });
    }
    if (carrierCancellation.outcome === 'unavailable') {
      logger.warn(
        `Carrier cancellation unconfirmed for contract ${contract.id}: ${carrierCancellation.message}`
      );
    }
  }

  await markContractShipmentCancelled(contract.id, reason);

  await pool.query(
    `UPDATE contracts SET delivery_status = 'cancelled', delivery_cancel_reason = $1, delivery_updated_at = NOW()
     WHERE id = $2`,
    [reason, contract.id]
  );

  // A lease that never got accepted should not keep the listing off the market.
  let contractStatus = contract.status;
  if (contract.status === 'pending') {
    contractStatus = 'terminated';
    const { rows: updated } = await pool.query(
      `UPDATE contracts SET status = 'terminated', updated_at = NOW() WHERE id = $1 RETURNING *`,
      [contract.id]
    );
    contractStatus = updated[0]?.status || contractStatus;
    await pool.query(`UPDATE listings SET status = $1 WHERE id = $2`, ['active', contract.listing_id]);
    try {
      await notify(contract.lender_id, 'Rental request cancelled', `The delivery for ${contract.listing_id} was cancelled before acceptance.`, 'rental');
    } catch (err) {
      logger.warn(`Cancellation notification failed: ${err.message}`);
    }
  }

  emitContractSync(req, { id: contract.id, delivery_status: 'cancelled', status: contractStatus });
  res.json({
    contract_id: contract.id,
    delivery_status: 'cancelled',
    cancel_reason: reason,
    contract_status: contractStatus,
    carrier_cancel_status: carrierCancellation.outcome,
    carrier_cancel_message: carrierCancellation.message || null
  });
}

/**
 * GET /contracts/:id/pdf - Download contract PDF
 * Returns the signed agreement PDF URL or generates it if not done yet.
 */
async function downloadContractPdf(req, res) {
  const contractId = req.params.id;

  const { rows: contractRows } = await pool.query(
    `SELECT c.*, l.brand, l.model, l.imei,
            ru.full_name AS renter_name, ru.email AS renter_email, ru.phone AS renter_phone,
            lu.full_name AS lender_name, lu.email AS lender_email, lu.phone AS lender_phone,
            l.city AS lender_city, l.state AS lender_state
     FROM contracts c
     JOIN listings l ON l.id = c.listing_id
     JOIN users ru ON ru.id = c.renter_id
     JOIN users lu ON lu.id = c.lender_id
     WHERE c.id = $1`,
    [contractId]
  );

  if (!contractRows.length) {
    return res.status(404).json({ error: 'Contract not found' });
  }

  const contract = contractRows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin = adminRows[0]?.is_admin === true;

  if (!isAdmin && contract.renter_id !== req.user.id && contract.lender_id !== req.user.id) {
    return res.status(403).json({ error: 'Not authorized to access this contract' });
  }

  const contractStatus = contract.status?.toLowerCase() || 'pending';
  if (!['active', 'completed', 'returned'].includes(contractStatus)) {
    return res.status(409).json({ error: 'Contract is not active for download', status: contractStatus });
  }

  if (contract.agreement_url) {
    return res.json({
      contract_id: contract.id,
      agreement_url: contract.agreement_url,
      signed_at: contract.signed_at ? contract.signed_at.toISOString() : null,
      download_name: `PhoneRent_Contract_${contractId.slice(0, 8)}.pdf`
    });
  }

  const fileName = `contract_${contractId.slice(0, 8)}_${Date.now()}.pdf`;

  const pdfUrl = `/documents/contracts/${fileName}`;

  await pool.query(
    'UPDATE contracts SET agreement_url = $1, signed_at = NOW(), updated_at = NOW() WHERE id = $2',
    [pdfUrl, contractId]
  );

  return res.json({
    contract_id: contract.id,
    agreement_url: pdfUrl,
    signed_at: new Date().toISOString(),
    download_name: `PhoneRent_Contract_${contractId.slice(0, 8)}.pdf`,
    message: 'Contract PDF URL generated. Admin should link actual PDF generation service.'
  });
}

module.exports = {
  requestRental, acceptContract, getMyContracts, getContract, contractEligibility,
  sellPhone, returnPhone, extendContract, earlyReturn, handoffCheckout, handoffCheckin,
  returnInspection, contractValidation, extendValidation,
  getContractDelivery, updateContractDelivery, cancelContractDelivery,
  downloadContractPdf,
};
