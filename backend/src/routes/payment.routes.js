const express = require('express');
const router = express.Router();
const { createPaymentOrder, verifyPaymentSignature } = require('../controllers/payment.controller');
const { webhook } = require('../controllers/paymentController');
const { authenticate } = require('../middleware/auth');
const { paymentOrderValidator } = require('../middleware/validator');
const asyncHandler = require('../middleware/asyncHandler');

// POST /api/payments/create-order - Cashfree / Gateway order creation
router.post('/create-order', authenticate, paymentOrderValidator, asyncHandler(createPaymentOrder));

// POST /api/payments/verify - Cashfree client verification
router.post('/verify', authenticate, asyncHandler(verifyPaymentSignature));

// POST /api/payments/webhook
router.post('/webhook', asyncHandler(webhook));
router.post('/cashfree/webhook', asyncHandler(webhook));

module.exports = router;
