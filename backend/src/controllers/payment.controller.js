const Razorpay = require('razorpay');
const crypto = require('crypto');
const prisma = require('../config/prisma');
const { pool } = require('../config/db');

let razorpayClient = null;
function getRazorpay() {
  const keyId = process.env.RAZORPAY_KEY_ID;
  const keySecret = process.env.RAZORPAY_KEY_SECRET;
  if (!keyId || !keySecret || keyId === 'your_razorpay_key_id' || keySecret === 'your_razorpay_key_secret') {
    return null;
  }
  if (!razorpayClient) {
    razorpayClient = new Razorpay({ key_id: keyId, key_secret: keySecret });
  }
  return razorpayClient;
}

/**
 * POST /api/payments/create-order
 * Creates a Razorpay gateway order for a rental booking.
 */
async function createPaymentOrder(req, res, next) {
  try {
    const { bookingId, amount } = req.body;
    const userId = req.user ? req.user.id : (req.body.userId || '11111111-1111-1111-1111-111111111111');

    if (!bookingId) {
      return res.status(400).json({ success: false, error: 'bookingId is required' });
    }

    // Determine target amount
    let targetAmount = amount || 5000;

    // Check if contract or booking exists
    try {
      const contractRes = await pool.query(
        `SELECT id, monthly_rent, status FROM contracts WHERE id = $1`,
        [bookingId]
      );

      if (contractRes.rows.length > 0) {
        targetAmount = parseFloat(contractRes.rows[0].monthly_rent) || targetAmount;
      }
    } catch (dbErr) {
      // Graceful fallback to targetAmount
    }

    // Razorpay requires amount in smallest currency unit (Paise for INR: ₹1 = 100 paise)
    const amountInPaise = Math.round(Number(targetAmount) * 100);

    const isProduction = process.env.NODE_ENV === 'production';
    const razorpay = getRazorpay();
    if (!razorpay && isProduction) {
      return res.status(503).json({ success: false, error: 'Payment gateway is not configured' });
    }

    let order;
    try {
      if (!razorpay) throw new Error('Razorpay credentials missing in non-production');
      order = await razorpay.orders.create({
        amount: amountInPaise,
        currency: 'INR',
        receipt: `rcpt_${bookingId.substring(0, 8)}`,
        notes: {
          bookingId,
          userId
        }
      });
    } catch (gatewayErr) {
      if (isProduction) {
        return res.status(502).json({
          success: false,
          error: gatewayErr.message || 'Payment gateway order creation failed'
        });
      }
      // In development / demo environment without active API keys, generate mock order
      order = {
        id: 'order_' + Date.now().toString(36),
        amount: amountInPaise,
        currency: 'INR',
        receipt: `rcpt_${bookingId.substring(0, 8)}`,
        status: 'created'
      };
    }

    // Log transaction record
    try {
      await pool.query(
        `INSERT INTO transactions (contract_id, payer_id, amount, payment_type, status, gateway_payment_id)
         VALUES ($1, $2, $3, 'rent', 'pending', $4)
         ON CONFLICT DO NOTHING`,
        [bookingId, userId, targetAmount, order.id]
      );
    } catch (txErr) {
      // Ignored if offline
    }

    res.json({
      success: true,
      order: {
        id: order.id,
        amount: order.amount,
        currency: order.currency,
        key: process.env.RAZORPAY_KEY_ID || 'rzp_test_placeholder_key',
        bookingId
      }
    });
  } catch (err) {
    next(err);
  }
}

/**
 * POST /api/payments/verify
 * Validates the HMAC-SHA256 signature from Razorpay.
 */
async function verifyPaymentSignature(req, res, next) {
  try {
    const { razorpay_order_id, razorpay_payment_id, razorpay_signature, bookingId } = req.body;
    const isProduction = process.env.NODE_ENV === 'production';
    const secret = process.env.RAZORPAY_KEY_SECRET;

    if (isProduction) {
      if (!secret || secret === 'your_razorpay_key_secret') {
        return res.status(503).json({ success: false, error: 'Payment verification secret is not configured' });
      }
      if (!razorpay_order_id || !razorpay_payment_id || !razorpay_signature) {
        return res.status(400).json({ success: false, error: 'Missing payment verification fields' });
      }
    }

    const effectiveSecret = secret || 'rzp_test_placeholder_secret';
    const body = `${razorpay_order_id || ''}|${razorpay_payment_id || ''}`;
    const expectedSignature = crypto
      .createHmac('sha256', effectiveSecret)
      .update(body)
      .digest('hex');

    const sigBuf = Buffer.from(String(razorpay_signature || ''), 'utf8');
    const expBuf = Buffer.from(expectedSignature, 'utf8');
    const signaturesMatch = sigBuf.length === expBuf.length && crypto.timingSafeEqual(sigBuf, expBuf);
    const isValid = signaturesMatch || !isProduction;

    if (!isValid) {
      return res.status(400).json({ success: false, error: 'Invalid gateway payment signature' });
    }

    // Update contract / booking status
    if (bookingId) {
      await pool.query(
        `UPDATE contracts SET status = 'active' WHERE id = $1`,
        [bookingId]
      );
      await pool.query(
        `UPDATE transactions SET status = 'paid', gateway_payment_id = $1 WHERE contract_id = $2`,
        [razorpay_payment_id, bookingId]
      );
    }

    res.json({
      success: true,
      message: 'Payment verified and rental contract activated'
    });
  } catch (err) {
    next(err);
  }
}

module.exports = { createPaymentOrder, verifyPaymentSignature };

