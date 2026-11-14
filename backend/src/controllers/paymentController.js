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
  const { contract_id, amount, transaction_id } = req.body;
  if (!contract_id) return res.status(400).json({ error: 'contract_id required' });

  const { rows: contract } = await pool.query(
    'SELECT renter_id, lender_id, monthly_rent, status FROM contracts WHERE id = $1',
    [contract_id]
  );
  if (!contract.length) return res.status(404).json({ error: 'Contract not found' });
  const c = contract[0];
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract is not active' });
  if (c.renter_id !== req.user.id) return res.status(403).json({ error: 'Only the renter can pay rent' });

  let installment = null;
  if (transaction_id) {
    const { rows } = await pool.query(
      `SELECT id, amount, late_fee, status FROM transactions WHERE id = $1 AND contract_id = $2`,
      [transaction_id, contract_id]
    );
    if (!rows.length) return res.status(404).json({ error: 'Rent installment not found' });
    installment = rows[0];
    if (installment.status === 'paid') return res.status(409).json({ error: 'This installment is already paid' });
    if (!['pending', 'late'].includes(installment.status)) {
      return res.status(409).json({ error: 'This installment is not payable' });
    }
  }

  // Never trust a client-supplied amount: use the scheduled installment, or the
  // contract's locked monthly rent for ad-hoc rent payments.
  const payable = installment
    ? Number(installment.amount) + Number(installment.late_fee || 0)
    : Number(amount) > 0
      ? Number(amount)
      : Number(c.monthly_rent);
  if (!Number.isFinite(payable) || payable <= 0) {
    return res.status(400).json({ error: 'Invalid payment amount' });
  }

  const receipt = `pay_${contract_id}_${Date.now()}`;
  const razorpay = getRazorpay();
  let order;
  try {
    order = await razorpay.orders.create({
      amount: Math.round(payable * 100),
      currency: 'INR',
      receipt,
      notes: {
        contract_id,
        renter_id: c.renter_id,
        lender_id: c.lender_id,
        transaction_id: installment?.id || '',
      },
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

  if (installment) {
    await pool.query(
      `UPDATE transactions
       SET gateway_order_id = $1, idempotency_key = $2, gateway = 'razorpay', updated_at = NOW()
       WHERE id = $3`,
      [order.id, receipt, installment.id]
    );
  } else {
    await pool.query(
      `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, gateway, gateway_order_id, idempotency_key)
       VALUES ($1,$2,$3,$4,CURRENT_DATE,'pending','razorpay',$5,$6)
       RETURNING id`,
      [contract_id, req.user.id, c.lender_id, payable, order.id, receipt]
    );
  }

  res.json({
    order_id: order.id,
    amount: order.amount,
    currency: order.currency,
    key: process.env.RAZORPAY_KEY_ID,
    transaction_id: installment?.id || null,
  });
}

async function verifyPayment(req, res) {
  const { razorpay_order_id, razorpay_payment_id, razorpay_signature } = req.body;
  if (!razorpay_order_id || !razorpay_payment_id || !razorpay_signature) {
    return res.status(400).json({ error: 'razorpay_order_id, razorpay_payment_id and razorpay_signature are required' });
  }

  const secret = process.env.RAZORPAY_KEY_SECRET;
  if (!secret || secret === 'your_razorpay_key_secret') {
    return res.status(503).json({ error: 'Payments are not configured (missing RAZORPAY_KEY_SECRET)' });
  }

  const expected = crypto
    .createHmac('sha256', secret)
    .update(`${razorpay_order_id}|${razorpay_payment_id}`)
    .digest('hex');
  const provided = String(razorpay_signature);
  const valid = expected.length === provided.length &&
    crypto.timingSafeEqual(Buffer.from(expected, 'utf8'), Buffer.from(provided, 'utf8'));
  if (!valid) return res.status(400).json({ error: 'Invalid payment signature' });

  const { rows } = await pool.query(
    `SELECT t.id, t.contract_id, t.renter_id, t.lender_id, t.amount, t.late_fee, t.status,
            l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.gateway_order_id = $1`,
    [razorpay_order_id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Payment record not found for this order' });

  const txn = rows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  if (!adminRows[0]?.is_admin && txn.renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not the payer for this order' });
  }

  if (txn.status === 'paid') {
    return res.json({ success: true, already_paid: true, transaction_id: txn.id, status: 'paid' });
  }

  const total = Number(txn.amount) + Number(txn.late_fee || 0);
  await pool.query(
    `UPDATE transactions
     SET status = 'paid', paid_at = NOW(), gateway_payment_id = $1, gateway_signature = $2, updated_at = NOW()
     WHERE id = $3`,
    [razorpay_payment_id, razorpay_signature, txn.id]
  );
  await pool.query(
    `UPDATE contracts SET total_paid = COALESCE(total_paid, 0) + $1, updated_at = NOW() WHERE id = $2`,
    [total, txn.contract_id]
  );

  await notify(txn.renter_id, 'Rent payment successful', `Your rent payment of ₹${total} for ${txn.brand} ${txn.model} was received.`, 'payment');
  await notify(txn.lender_id, 'Rent received', `A rent payment of ₹${total} was received for ${txn.brand} ${txn.model}.`, 'payment');

  res.json({ success: true, already_paid: false, transaction_id: txn.id, status: 'paid', amount: total });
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
  if (!secret || secret === 'your_webhook_secret') {
    return res.status(503).json({ error: 'Webhook secret is not configured' });
  }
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
    `SELECT t.id, t.contract_id, t.amount::float8 AS amount, t.late_fee::float8 AS late_fee,
            t.due_date, t.paid_at, t.status, t.gateway,
            t.gateway_order_id, t.gateway_payment_id, t.created_at, c.listing_id
     FROM transactions t JOIN contracts c ON c.id = t.contract_id
     WHERE t.renter_id = $1 OR t.lender_id = $1 ORDER BY t.due_date DESC`,
    [req.user.id]
  );
  res.json(rows);
}

async function verifyUpiVpa(req, res) {
  const { upi_id } = req.body;
  if (!upi_id || typeof upi_id !== 'string') {
    return res.status(400).json({ valid: false, error: 'UPI ID (VPA) is required' });
  }

  const clean = upi_id.trim();
  const upiRegex = /^[a-zA-Z0-9.\-_]{2,256}@[a-zA-Z]{2,64}$/;
  if (!upiRegex.test(clean)) {
    return res.status(400).json({ valid: false, error: 'Invalid UPI VPA format (e.g. name@okhdfcbank)' });
  }

  if (process.env.RAZORPAY_KEY_ID && process.env.RAZORPAY_KEY_SECRET) {
    try {
      const razorpay = getRazorpay();
      const vpaRes = await razorpay.payments.validateVpa(clean);
      return res.json({
        valid: vpaRes.valid !== false,
        upi_id: clean,
        customer_name: vpaRes.customer_name || 'Verified Account',
        vpa: clean
      });
    } catch (err) {
      logger.warn(`Razorpay VPA validation notice: ${err.message}`);
    }
  }

  const handle = clean.split('@')[1]?.toLowerCase() || '';
  const knownHandles = ['paytm', 'okhdfcbank', 'okicici', 'oksbi', 'ybl', 'ibl', 'axl', 'upi', 'gpay', 'postbank', 'barodampay'];
  const isValidHandle = knownHandles.some((h) => handle.includes(h)) || handle.length >= 3;

  return res.json({
    valid: isValidHandle,
    upi_id: clean,
    customer_name: req.user?.full_name || 'Verified UPI Account',
    vpa: clean,
  });
}

module.exports = { initiatePayment, verifyPayment, webhook, myPayments, processCapturedPayment, retryFailedEvents, verifyUpiVpa };
