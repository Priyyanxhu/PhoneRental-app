const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { initiatePayment, verifyPayment, webhook, myPayments, verifyUpiVpa } = require('../controllers/paymentController');

router.post('/initiate', authenticate, asyncHandler(initiatePayment));
router.post('/verify', authenticate, asyncHandler(verifyPayment));
router.post('/verify-upi', authenticate, asyncHandler(verifyUpiVpa));
router.post('/webhook', asyncHandler(webhook));
router.post('/cashfree/webhook', asyncHandler(webhook));

// Web return redirect for Cashfree checkout
router.get('/cashfree/return', (req, res) => {
  const params = new URLSearchParams(req.query).toString();
  res.redirect(`phonerent://payment-return?${params}`);
});

router.get('/', authenticate, asyncHandler(myPayments));
router.get('/my', authenticate, asyncHandler(myPayments));

module.exports = router;
