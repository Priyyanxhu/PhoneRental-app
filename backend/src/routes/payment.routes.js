const express = require('express');
const router = express.Router();
const { createPaymentOrder, verifyPaymentSignature } = require('../controllers/payment.controller');
const { resolveUser } = require('../middleware/resolveUser');
const { paymentOrderValidator } = require('../middleware/validator');
const asyncHandler = require('../middleware/asyncHandler');

// POST /api/payments/create-order - Razorpay order creation
router.post('/create-order', resolveUser, paymentOrderValidator, asyncHandler(createPaymentOrder));

// POST /api/payments/verify - Razorpay webhook/client signature verification
router.post('/verify', asyncHandler(verifyPaymentSignature));

module.exports = router;

