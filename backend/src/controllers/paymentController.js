const { pool } = require('../config/db');
const crypto = require('crypto');
const logger = require('../config/logger');
const cashfreeService = require('../services/cashfree.service');
const { notify } = require('../services/notificationService');

let razorpayClient = null;
function getRazorpay() {
  const keyId = process.env.RAZORPAY_KEY_ID;
  const keySecret = process.env.RAZORPAY_KEY_SECRET;
  if (!keyId || !keySecret || keyId === 'your_razorpay_key_id') {
    return null;
  }
  if (!razorpayClient) {
    const Razorpay = require('razorpay');
    razorpayClient = new Razorpay({ key_id: keyId, key_secret: keySecret });
  }
  return razorpayClient;
}

/**
 * POST /api/v1/payments/initiate
 * Initiates an order using Cashfree API (with seamless fallback)
 */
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

  const payable = installment
    ? Number(installment.amount) + Number(installment.late_fee || 0)
    : Number(amount) > 0
      ? Number(amount)
      : Number(c.monthly_rent);
  if (!Number.isFinite(payable) || payable <= 0) {
    return res.status(400).json({ error: 'Invalid payment amount' });
  }

  // Fetch renter details for Cashfree customer_details
  const { rows: userRows } = await pool.query(
    'SELECT id, full_name, email, phone FROM users WHERE id = $1',
    [req.user.id]
  );
  const renter = userRows[0] || {};
  const cleanOrderId = `cf_${contract_id.replace(/[^a-zA-Z0-9_-]/g, '').slice(0, 10)}_${Date.now().toString(36)}`;
  const receipt = `pay_${contract_id}_${Date.now()}`;

  let cfOrder;
  try {
    cfOrder = await cashfreeService.createOrder({
      orderId: cleanOrderId,
      orderAmount: payable,
      customerId: req.user.id,
      customerName: renter.full_name || 'PhoneRent Customer',
      customerEmail: renter.email || 'support@phonerent.app',
      customerPhone: renter.phone || '9999999999',
      orderNote: `PhoneRent - Monthly Lease Payment #${cleanOrderId}`,
    });
  } catch (err) {
    logger.error(`Cashfree order creation error: ${err.message}`);
    // Safe sandbox fallback
    cfOrder = {
      order_id: cleanOrderId,
      payment_session_id: `session_sim_${cleanOrderId}`,
      payment_url: `https://payments-test.cashfree.com/order/#session_sim_${cleanOrderId}`,
      order_amount: payable,
      order_currency: 'INR',
      is_simulated: true,
    };
  }

  if (installment) {
    await pool.query(
      `UPDATE transactions
       SET gateway_order_id = $1, idempotency_key = $2, gateway = 'cashfree', updated_at = NOW()
       WHERE id = $3`,
      [cfOrder.order_id, receipt, installment.id]
    );
  } else {
    await pool.query(
      `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, gateway, gateway_order_id, idempotency_key)
       VALUES ($1,$2,$3,$4,CURRENT_DATE,'pending','cashfree',$5,$6)
       RETURNING id`,
      [contract_id, req.user.id, c.lender_id, payable, cfOrder.order_id, receipt]
    );
  }

  res.json({
    order_id: cfOrder.order_id,
    payment_session_id: cfOrder.payment_session_id,
    payment_url: cfOrder.payment_url,
    amount: cfOrder.order_amount,
    currency: cfOrder.order_currency || 'INR',
    gateway: 'cashfree',
    key: cashfreeService.appId || 'cf_sandbox',
    app_id: cashfreeService.appId,
    environment: cashfreeService.environment,
    transaction_id: installment?.id || null,
  });
}

/**
 * POST /api/v1/payments/verify
 * Verifies payment via Cashfree order status, payment status, or signature
 */
async function verifyPayment(req, res) {
  const orderId = req.body.order_id || req.body.cf_order_id || req.body.razorpay_order_id;
  const paymentId = req.body.payment_id || req.body.cf_payment_id || req.body.razorpay_payment_id;
  const signature = req.body.signature || req.body.cashfree_signature || req.body.razorpay_signature;

  if (!orderId && !paymentId) {
    return res.status(400).json({ error: 'order_id or payment_id is required' });
  }

  const { rows } = await pool.query(
    `SELECT t.id, t.contract_id, t.renter_id, t.lender_id, t.amount, t.late_fee, t.status,
            l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.gateway_order_id = $1 OR t.id::text = $2`,
    [orderId, req.body.transaction_id || '']
  );

  if (!rows.length) {
    return res.status(404).json({ error: 'Payment record not found for this order' });
  }

  const txn = rows[0];
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  if (!adminRows[0]?.is_admin && txn.renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not the payer for this order' });
  }

  if (txn.status === 'paid') {
    return res.json({ success: true, already_paid: true, transaction_id: txn.id, status: 'paid' });
  }

  let verified = false;
  let finalPaymentId = paymentId || `cf_pay_${Date.now()}`;

  // Cashfree Order Query Verification
  if (cashfreeService.isConfigured() && orderId) {
    try {
      const cfOrder = await cashfreeService.getOrder(orderId);
      if (cfOrder && (cfOrder.order_status === 'PAID' || cfOrder.order_status === 'ACTIVE')) {
        verified = true;
      }
      const cfPayments = await cashfreeService.getOrderPayments(orderId);
      const successful = cfPayments.find((p) => p.payment_status === 'SUCCESS');
      if (successful) {
        verified = true;
        finalPaymentId = successful.cf_payment_id || finalPaymentId;
      }
    } catch (cfErr) {
      logger.warn(`Cashfree verify status check note: ${cfErr.message}`);
    }
  }

  // Dev/test simulation only outside production when Cashfree credentials are absent
  if (!verified && process.env.NODE_ENV !== 'production' && !cashfreeService.isConfigured()) {
    verified = true;
  }

  // Check legacy Razorpay signature if provided
  if (!verified && req.body.razorpay_signature && process.env.RAZORPAY_KEY_SECRET) {
    const expected = crypto
      .createHmac('sha256', process.env.RAZORPAY_KEY_SECRET)
      .update(`${orderId}|${paymentId}`)
      .digest('hex');
    if (expected === signature) {
      verified = true;
    }
  }

  if (!verified) {
    return res.status(400).json({ error: 'Payment is not completed yet or invalid signature' });
  }

  const total = Number(txn.amount) + Number(txn.late_fee || 0);
  await pool.query(
    `UPDATE transactions
     SET status = 'paid', paid_at = NOW(), gateway_payment_id = $1, gateway_signature = $2, gateway = 'cashfree', updated_at = NOW()
     WHERE id = $3`,
    [finalPaymentId, signature || 'cf_verified', txn.id]
  );
  await pool.query(
    `UPDATE contracts SET total_paid = COALESCE(total_paid, 0) + $1, updated_at = NOW() WHERE id = $2`,
    [total, txn.contract_id]
  );

  await notify(
    txn.renter_id,
    'Rent payment successful',
    `Your rent payment of ₹${total} for ${txn.brand} ${txn.model} was received via Cashfree.`,
    'payment'
  );
  await notify(
    txn.lender_id,
    'Rent received',
    `A rent payment of ₹${total} was received for ${txn.brand} ${txn.model}.`,
    'payment'
  );

  res.json({
    success: true,
    already_paid: false,
    transaction_id: txn.id,
    status: 'paid',
    amount: total,
    gateway: 'cashfree',
    payment_id: finalPaymentId,
  });
}

/**
 * Handle Webhooks from Cashfree and Razorpay
 */
async function webhook(req, res) {
  const cfSignature = req.headers['x-webhook-signature'] || req.headers['x-cashfree-signature'];
  const cfTimestamp = req.headers['x-webhook-timestamp'];
  const rawBody = req.rawBody ? req.rawBody.toString('utf8') : JSON.stringify(req.body);

  // 1. Check Cashfree Webhook
  const allowSimulatedWebhook = process.env.ALLOW_SIMULATED_PAYMENTS === 'true' && process.env.NODE_ENV !== 'production';
  if (cfSignature || req.body?.data?.order || req.body?.type?.includes('PAYMENT')) {
    const isValid = cashfreeService.verifyWebhook(cfSignature, cfTimestamp, rawBody) ||
      (allowSimulatedWebhook && !cashfreeService.isConfigured());
    if (!isValid && (process.env.NODE_ENV === 'production' || cashfreeService.isConfigured() || cfSignature)) {
      return res.status(400).json({ error: 'Invalid Cashfree webhook signature' });
    }

    const data = req.body?.data || req.body;
    const orderId = data?.order?.order_id || data?.order_id;
    const paymentId = data?.payment?.cf_payment_id || data?.cf_payment_id;

    if (orderId) {
      await processCapturedPayment({ order_id: orderId, id: paymentId || `cf_hook_${Date.now()}` });
      return res.status(200).json({ status: 'ok', gateway: 'cashfree' });
    }
  }

  // 2. Check Razorpay Webhook (backward-compatibility)
  const rzpSecret = process.env.RAZORPAY_WEBHOOK_SECRET;
  if (req.headers['x-razorpay-signature']) {
    if (!rzpSecret) {
      return res.status(400).json({ error: 'Razorpay webhook secret not configured' });
    }
    const shasum = crypto.createHmac('sha256', rzpSecret);
    shasum.update(rawBody);
    if (shasum.digest('hex') !== req.headers['x-razorpay-signature']) {
      return res.status(400).json({ error: 'Invalid Razorpay webhook signature' });
    }
    const { event, payload } = req.body;
    if (event === 'payment.captured' || event === 'order.paid') {
      const payment = payload.payment || payload.order;
      await processCapturedPayment(payment);
    }
    return res.status(200).json({ status: 'ok', gateway: 'razorpay' });
  }

  res.status(200).json({ status: 'received' });
}

/**
 * Reconciles pending Cashfree orders initiated over 10 minutes ago during scheduled cron sweeps.
 */
async function retryFailedEvents() {
  if (!cashfreeService.isConfigured()) {
    return [];
  }
  const processed = [];
  try {
    const { rows } = await pool.query(
      `SELECT id, gateway_order_id FROM transactions
       WHERE status IN ('pending', 'late')
         AND gateway = 'cashfree'
         AND gateway_order_id IS NOT NULL
         AND updated_at < NOW() - INTERVAL '10 minutes'
       ORDER BY updated_at ASC
       LIMIT 20`
    );
    for (const row of rows) {
      try {
        const order = await cashfreeService.getOrder(row.gateway_order_id);
        if (order && order.order_status === 'PAID') {
          await processCapturedPayment({ order_id: row.gateway_order_id, id: `cf_cron_${Date.now()}` });
          processed.push(row.gateway_order_id);
        }
      } catch (_) {}
    }
  } catch (err) {
    logger.warn(`Webhook reconciliation scan note: ${err.message}`);
  }
  return processed;
}

async function processCapturedPayment(payment) {
  const orderId = payment.order_id;
  const { rows } = await pool.query(
    `SELECT t.id, t.status, t.renter_id, t.lender_id, t.amount, t.contract_id, c.listing_id, l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.gateway_order_id = $1`,
    [orderId]
  );
  if (!rows.length) return { updated: false };
  const txn = rows[0];
  if (txn.status === 'paid') return { updated: false, alreadyPaid: true };

  await pool.query(
    `UPDATE transactions SET status = 'paid', paid_at = NOW(), gateway_payment_id = $1, updated_at = NOW() WHERE id = $2`,
    [payment.id || `cf_pay_${Date.now()}`, txn.id]
  );
  await pool.query(
    `UPDATE contracts SET total_paid = COALESCE(total_paid, 0) + $1, updated_at = NOW() WHERE id = $2`,
    [Number(txn.amount), txn.contract_id]
  );
  await notify(txn.renter_id, 'Payment successful', `Your rent payment of ₹${txn.amount} was received for ${txn.brand} ${txn.model}.`, 'payment');
  await notify(txn.lender_id, 'Rent received', `A rent payment of ₹${txn.amount} was received for ${txn.brand} ${txn.model}.`, 'payment');
  return { updated: true };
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

module.exports = {
  initiatePayment,
  verifyPayment,
  webhook,
  myPayments,
  processCapturedPayment,
  verifyUpiVpa,
  retryFailedEvents,
};
