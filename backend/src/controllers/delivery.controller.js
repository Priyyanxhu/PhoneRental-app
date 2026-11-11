const {
  checkPincodeServiceability,
  createShipmentOrder,
  trackShipment
} = require('../services/delivery.service');

async function getPincodeStatus(req, res, next) {
  try {
    const { pincode } = req.params;
    const result = await checkPincodeServiceability(pincode);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function createShipment(req, res, next) {
  try {
    const {
      bookingId,
      customerName,
      customerPhone,
      deliveryAddress,
      pincode,
      phoneModel,
      isReversePickup
    } = req.body;

    if (!pincode || !deliveryAddress) {
      return res.status(400).json({
        success: false,
        error: 'pincode and deliveryAddress are required for courier dispatch'
      });
    }

    const result = await createShipmentOrder({
      bookingId: bookingId || 'BK-' + Date.now().toString(36),
      customerName: customerName || 'Valued Customer',
      customerPhone: customerPhone || '9999999999',
      deliveryAddress,
      pincode,
      phoneModel: phoneModel || 'Flagship Smartphone',
      isReversePickup: !!isReversePickup
    });

    res.status(201).json(result);
  } catch (err) {
    next(err);
  }
}

async function getTrackingInfo(req, res, next) {
  try {
    const { waybill } = req.params;
    const result = await trackShipment(waybill);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

module.exports = {
  getPincodeStatus,
  createShipment,
  getTrackingInfo
};

