const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  getPincodeStatus,
  createShipment,
  getTrackingInfo,
  listShipments,
  getShipmentDetails,
  updateShipmentConsignee,
  addPickup,
  getPickups,
  assignShipmentAwb,
  requestShipmentPickup,
  getShippingLabel,
  getShipmentManifest,
  getShipmentInvoice,
  cancelShipments,
  handleParcelWebhook
} = require('../controllers/delivery.controller');

// GET /api/delivery/serviceability/:pincode
router.get('/serviceability/:pincode', asyncHandler(getPincodeStatus));

// GET /api/delivery/shipments
router.get('/shipments', authenticate, requireAdmin, asyncHandler(listShipments));

// GET /api/delivery/shipments/:waybill
router.get('/shipments/:waybill', authenticate, requireAdmin, asyncHandler(getShipmentDetails));

// PUT /api/delivery/shipments/:waybill/consignee
router.put('/shipments/:waybill/consignee', authenticate, requireAdmin, asyncHandler(updateShipmentConsignee));

// POST /api/delivery/create-shipment (Forward Delivery & Reverse Pickup)
router.post('/create-shipment', authenticate, asyncHandler(createShipment));

// Pickup Location Management (Lender / Warehouse addresses)
router.get('/pickup-locations', authenticate, requireAdmin, asyncHandler(getPickups));
router.post('/pickup-locations', authenticate, requireAdmin, asyncHandler(addPickup));

// Courier Dispatch Pipeline (Assign AWB, Schedule Pickup, Cancel)
router.post('/assign-awb', authenticate, requireAdmin, asyncHandler(assignShipmentAwb));
router.post('/schedule-pickup', authenticate, requireAdmin, asyncHandler(requestShipmentPickup));
router.post('/cancel', authenticate, requireAdmin, asyncHandler(cancelShipments));

// Shipping Documents (Label PDF, Manifest PDF, Tax Invoice PDF)
router.post('/documents/label', authenticate, requireAdmin, asyncHandler(getShippingLabel));
router.post('/documents/manifest', authenticate, requireAdmin, asyncHandler(getShipmentManifest));
router.post('/documents/invoice', authenticate, requireAdmin, asyncHandler(getShipmentInvoice));

// GET /api/delivery/track/:waybill
router.get('/track/:waybill', authenticate, asyncHandler(getTrackingInfo));

// POST /api/delivery/parcel-events (Live Tracking Webhook — no forbidden keywords in URL)
router.post('/parcel-events', asyncHandler(handleParcelWebhook));

module.exports = router;
