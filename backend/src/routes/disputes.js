const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const { createDispute, listMyDisputes, resolveDispute, disputeValidation } = require('../controllers/disputeController');

router.post('/', authenticate, disputeValidation, asyncHandler(createDispute));
router.get('/mine', authenticate, asyncHandler(listMyDisputes));
router.post('/:id/resolve', authenticate, requireAdmin, asyncHandler(resolveDispute));

module.exports = router;
