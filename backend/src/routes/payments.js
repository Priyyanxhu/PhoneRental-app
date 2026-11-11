const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { initiatePayment, webhook, myPayments } = require('../controllers/paymentController');

router.post('/initiate', authenticate, asyncHandler(initiatePayment));
router.post('/webhook', asyncHandler(webhook));
router.get('/', authenticate, asyncHandler(myPayments));

module.exports = router;
