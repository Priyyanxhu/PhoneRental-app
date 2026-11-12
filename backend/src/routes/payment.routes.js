const express = require('express');
const router = express.Router();
const { createPaymentOrder, verifyPaymentSignature } = require('../controllers/payment.controller');
const { authenticate } = require('../middleware/auth');
const { paymentOrderValidator } = require('../middleware/validator');
const asyncHandler = require('../middleware/asyncHandler');

// POST /api/payments/create-order - Razorpay order creation
router.post('/create-order', authenticate, paymentOrderValidator, asyncHandler(createPaymentOrder));

// POST /api/payments/verify - Razorpay client signature verification
router.post('/verify', authenticate, asyncHandler(verifyPaymentSignature));

module.exports = router;

