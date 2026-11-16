const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const {
  getPincodeStatus,
  createShipment,
  getTrackingInfo,
  listShipments,
  getShipmentDetails,
  updateShipmentConsignee
} = require('../controllers/delivery.controller');

// GET /api/delivery/serviceability/:pincode
router.get('/serviceability/:pincode', asyncHandler(getPincodeStatus));

// GET /api/delivery/shipments
router.get('/shipments', asyncHandler(listShipments));

// GET /api/delivery/shipments/:waybill
router.get('/shipments/:waybill', asyncHandler(getShipmentDetails));

// PUT /api/delivery/shipments/:waybill/consignee
router.put('/shipments/:waybill/consignee', asyncHandler(updateShipmentConsignee));

// POST /api/delivery/create-shipment
router.post('/create-shipment', authenticate, asyncHandler(createShipment));

// GET /api/delivery/track/:waybill
router.get('/track/:waybill', asyncHandler(getTrackingInfo));

module.exports = router;
