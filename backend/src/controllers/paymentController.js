const { pool } = require('../config/db');
const crypto = require('crypto');
const Razorpay = require('razorpay');
const logger = require('../config/logger');
const { notifyFromTemplate, notify } = require('../services/notificationService');

let razorpayClient = null;
function getRazorpay() {
  if (!process.env.RAZORPAY_KEY_ID || !process.env.RAZORPAY_KEY_SECRET) {
    const err = new Error('Payments are not configured (missing RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET)');
    err.statusCode = 503;
    throw err;
  }
  if (!razorpayClient) {
    razorpayClient = new Razorpay({
      key_id: process.env.RAZORPAY_KEY_ID,
      key_secret: process.env.RAZORPAY_KEY_SECRET,
    });
  }
  return razorpayClient;
}

async function initiatePayment(req, res) {
  const { contract_id, amount } = req.body;
  if (!contract_id || !amount) return res.status(400).json({ error: 'contract_id and amount required' });

  const { rows: contract } = await pool.query('SELECT renter_id, monthly_rent FROM contracts WHERE id = $1 AND status = $2', [contract_id, 'active']);
  if (!contract.length) return res.status(404).json({ error: 'Active contract not found' });
  if (contract[0].renter_id !== req.user.id) return res.status(403).json({ error: 'Not the renter' });

  const idempotencyKey = `pay_${contract_id}_${Date.now()}`;
  const razorpay = getRazorpay();
  let order;
  try {
    order = await razorpay.orders.create({
      amount: Math.round(Number(amount) * 100),
      currency: 'INR',
      receipt: idempotencyKey,
      notes: { contract_id, renter_id: contract[0].renter_id },
    });
  } catch (err) {
    // Razorpay SDK errors carry statusCode but often an empty message; without
    // valid keys this surfaced as a confusing 401 "Request failed".
    const gwStatus = err.statusCode || err.status || 502;
    const detail = err.message || err.error?.description || `gateway status ${gwStatus}`;
    logger.error(`Razorpay order creation failed: ${detail}`);
    const wrapped = new Error(`Payment gateway unavailable: ${detail}. Check RAZORPAY_KEY_ID / RAZORPAY_KEY_SECRET.`);
    wrapped.statusCode = 502;
    throw wrapped;
  }

  await pool.query(
    `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, gateway, gateway_order_id, idempotency_key)
     VALUES ($1,$2,(SELECT lender_id FROM contracts WHERE id=$3),$4,CURRENT_DATE,'pending','razorpay',$5,$6)
     RETURNING id`,
    [contract_id, req.user.id, contract_id, Number(amount), order.id, idempotencyKey]
  );

  res.json({ order_id: order.id, amount: order.amount, currency: order.currency, key: process.env.RAZORPAY_KEY_ID });
}

async function processCapturedPayment(payment) {
  const orderId = payment.order_id;
  const { rows } = await pool.query(
    `SELECT t.id, t.status, t.renter_id, t.lender_id, t.amount, c.listing_id, l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.gateway_order_id = $1`,
    [orderId]
  );
  if (!rows.length) return { updated: false };
  const txn = rows[0];
  if (txn.status !== 'pending') return { updated: false, alreadyPaid: true };

  await pool.query(
    `UPDATE transactions SET status = 'paid', paid_at = NOW(), gateway_payment_id = $1, updated_at = NOW() WHERE id = $2`,
    [payment.id, txn.id]
  );
  await pool.query(
    `UPDATE contracts SET total_paid = total_paid + $1, updated_at = NOW() WHERE id = (SELECT contract_id FROM transactions WHERE id = $2)`,
    [Number(txn.amount), txn.id]
  );
  await notify(txn.renter_id, 'Payment successful', `Your rent payment of ${txn.amount} was received for ${txn.brand} ${txn.model}.`, 'payment');
  await notify(txn.lender_id, 'Rent received', `A rent payment of ${txn.amount} was received for ${txn.brand} ${txn.model}.`, 'payment');
  return { updated: true };
}

async function webhook(req, res) {
  const secret = process.env.RAZORPAY_WEBHOOK_SECRET;
  const shasum = crypto.createHmac('sha256', secret);
  const raw = req.rawBody ? req.rawBody.toString('utf8') : JSON.stringify(req.body);
  shasum.update(raw);
  const digest = shasum.digest('hex');

  if (digest !== req.headers['x-razorpay-signature']) {
    return res.status(400).json({ error: 'Invalid signature' });
  }

  const { event, payload } = req.body;
  const eventId = req.headers['x-razorpay-event-id'] || crypto.createHash('sha256').update(raw).digest('hex');

  const inserted = await pool.query(
    `INSERT INTO payment_events (event_id, event_type, payload, status)
     VALUES ($1, $2, $3, 'received')
     ON CONFLICT (event_id) DO NOTHING RETURNING id`,
    [eventId, event || 'unknown', JSON.stringify(req.body)]
  );

  if (!inserted.rows.length) {
    return res.status(200).json({ status: 'ok', duplicate: true });
  }

  const eventRowId = inserted.rows[0].id;
  try {
    if (event === 'payment.captured' || event === 'order.paid') {
      const payment = payload.payment || payload.order;
      await processCapturedPayment(payment);
    }
    await pool.query(`UPDATE payment_events SET status = 'processed', processed_at = NOW() WHERE id = $1`, [eventRowId]);
    res.status(200).json({ status: 'ok' });
  } catch (err) {
    await pool.query(
      `UPDATE payment_events SET status = 'failed', last_error = $1, retry_count = retry_count + 1 WHERE id = $2`,
      [err.message || 'processing failed', eventRowId]
    );
    res.status(500).json({ error: 'Webhook processing failed; will retry' });
  }
}

async function retryFailedEvents() {
  const { rows } = await pool.query(
    `SELECT * FROM payment_events WHERE status = 'failed' AND retry_count < 5 ORDER BY created_at ASC LIMIT 25`
  );
  const results = [];
  for (const ev of rows) {
    try {
      const body = ev.payload || {};
      if (ev.event_type === 'payment.captured' || ev.event_type === 'order.paid') {
        const payment = body.payload ? (body.payload.payment || body.payload.order) : null;
        if (payment) await processCapturedPayment(payment);
      }
      await pool.query(`UPDATE payment_events SET status = 'processed', processed_at = NOW() WHERE id = $1`, [ev.id]);
      results.push({ id: ev.id, ok: true });
    } catch (err) {
      await pool.query(
        `UPDATE payment_events SET last_error = $1, retry_count = retry_count + 1 WHERE id = $2`,
        [err.message || 'retry failed', ev.id]
      );
      results.push({ id: ev.id, ok: false });
    }
  }
  return results;
}

async function myPayments(req, res) {
  const { rows } = await pool.query(
    `SELECT t.*, c.listing_id FROM transactions t JOIN contracts c ON c.id = t.contract_id
     WHERE t.renter_id = $1 OR t.lender_id = $1 ORDER BY t.due_date DESC`,
    [req.user.id]
  );
  res.json(rows);
}

module.exports = { initiatePayment, webhook, myPayments, processCapturedPayment, retryFailedEvents };
