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
    const userId = req.user && req.user.id;
    if (!userId) {
      return res.status(401).json({ success: false, error: 'Authentication required' });
    }

    if (!bookingId) {
      return res.status(400).json({ success: false, error: 'bookingId is required' });
    }

    let targetAmount = amount || 5000;

    // Derive payable rent from server-side contract record & verify actor belongs to contract.
    try {
      const contractRes = await pool.query(
        `SELECT id, renter_id, lender_id, monthly_rent, status FROM contracts WHERE id = $1`,
        [bookingId]
      );

      if (contractRes.rows.length > 0) {
        const contract = contractRes.rows[0];
        if (contract.renter_id !== userId && contract.lender_id !== userId) {
          return res.status(403).json({ success: false, error: 'Not authorized for this contract' });
        }
        targetAmount = parseFloat(contract.monthly_rent) || targetAmount;
      }
    } catch (dbErr) {
      // Ignore if offline or non-UUID synthetic booking
    }

    const amountInPaise = Math.round(Number(targetAmount) * 100);
    const isProduction = process.env.NODE_ENV === 'production';
    const allowMockPayments = !isProduction && process.env.ALLOW_MOCK_PAYMENTS === 'true';
    const razorpay = getRazorpay();
    if (!razorpay && !allowMockPayments) {
      return res.status(503).json({ success: false, error: 'Payment gateway is not configured' });
    }

    let order;
    try {
      if (!razorpay) throw new Error('Razorpay credentials missing');
      order = await razorpay.orders.create({
        amount: amountInPaise,
        currency: 'INR',
        receipt: `rcpt_${bookingId.substring(0, 8)}`,
        notes: { bookingId, userId },
      });
    } catch (gatewayErr) {
      if (!allowMockPayments) {
        return res.status(502).json({
          success: false,
          error: gatewayErr.message || 'Payment gateway order creation failed',
        });
      }
      order = {
        id: 'order_' + Date.now().toString(36),
        amount: amountInPaise,
        currency: 'INR',
        receipt: `rcpt_${bookingId.substring(0, 8)}`,
        status: 'created',
      };
    }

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
        key: process.env.RAZORPAY_KEY_ID || '',
        bookingId,
      },
    });
  } catch (err) {
    next(err);
  }
}

const EPHEMERAL_DEV_HMAC_SECRET = crypto.randomBytes(32).toString('hex');

async function verifyPaymentSignature(req, res, next) {
  try {
    const userId = req.user && req.user.id;
    if (!userId) {
      return res.status(401).json({ success: false, error: 'Authentication required' });
    }

    const { razorpay_order_id, razorpay_payment_id, razorpay_signature, bookingId } = req.body;
    const isProduction = process.env.NODE_ENV === 'production';
    const allowMockPayments = !isProduction && process.env.ALLOW_MOCK_PAYMENTS === 'true';
    const secret = process.env.RAZORPAY_KEY_SECRET;

    if (!secret || secret === 'your_razorpay_key_secret') {
      if (!allowMockPayments) {
        return res.status(503).json({ success: false, error: 'Payment verification secret is not configured' });
      }
    }
    if (!razorpay_order_id || !razorpay_payment_id || !razorpay_signature) {
      if (!allowMockPayments) {
        return res.status(400).json({ success: false, error: 'Missing payment verification fields' });
      }
    }

    const effectiveSecret = secret || EPHEMERAL_DEV_HMAC_SECRET;
    const body = `${razorpay_order_id || ''}|${razorpay_payment_id || ''}`;
    const expectedSignature = crypto
      .createHmac('sha256', effectiveSecret)
      .update(body)
      .digest('hex');

    const sigBuf = Buffer.from(String(razorpay_signature || ''), 'utf8');
    const expBuf = Buffer.from(expectedSignature, 'utf8');
    const signaturesMatch = sigBuf.length === expBuf.length && crypto.timingSafeEqual(sigBuf, expBuf);
    const isValid = signaturesMatch || allowMockPayments;

    if (!isValid) {
      return res.status(400).json({ success: false, error: 'Invalid gateway payment signature' });
    }

    if (bookingId) {
      const { rows } = await pool.query(
        'SELECT renter_id, lender_id FROM contracts WHERE id = $1',
        [bookingId]
      );
      if (rows.length > 0 && rows[0].renter_id !== userId && rows[0].lender_id !== userId) {
        return res.status(403).json({ success: false, error: 'Not authorized for this contract' });
      }
      await pool.query(`UPDATE contracts SET status = 'active' WHERE id = $1`, [bookingId]);
      await pool.query(
        `UPDATE transactions SET status = 'paid', gateway_payment_id = $1 WHERE contract_id = $2`,
        [razorpay_payment_id, bookingId]
      );
    }

    res.json({
      success: true,
      message: 'Payment verified and rental contract activated',
    });
  } catch (err) {
    next(err);
  }
}

module.exports = { createPaymentOrder, verifyPaymentSignature };

