const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const {
  getPincodeStatus,
  createShipment,
  getTrackingInfo
} = require('../controllers/delivery.controller');

// GET /api/delivery/serviceability/:pincode
router.get('/serviceability/:pincode', asyncHandler(getPincodeStatus));

// POST /api/delivery/create-shipment
router.post('/create-shipment', authenticate, asyncHandler(createShipment));

// GET /api/delivery/track/:waybill
router.get('/track/:waybill', asyncHandler(getTrackingInfo));

module.exports = router;

