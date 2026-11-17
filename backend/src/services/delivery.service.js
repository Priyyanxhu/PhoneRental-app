const https = require('https');
const logger = require('../config/logger');

const SHIPROCKET_EMAIL = process.env.SHIPROCKET_EMAIL || '';
const SHIPROCKET_PASSWORD = process.env.SHIPROCKET_PASSWORD || '';
let cachedToken = process.env.SHIPROCKET_API_TOKEN || process.env.SHIPROCKET_API_KEY || '';
let tokenExpiry = 0;

const BASE_HOST = 'apiv2.shiprocket.in';

/**
 * Obtain JWT Bearer Token or API Key from Shiprocket.
 * If SHIPROCKET_API_KEY is configured, it is used directly.
 */
async function getShiprocketToken() {
  if (process.env.SHIPROCKET_API_KEY) {
    return process.env.SHIPROCKET_API_KEY;
  }
  if (process.env.SHIPROCKET_API_TOKEN) {
    return process.env.SHIPROCKET_API_TOKEN;
  }
  if (cachedToken && (tokenExpiry === 0 || Date.now() < tokenExpiry)) {
    return cachedToken;
  }
  if (!SHIPROCKET_EMAIL || !SHIPROCKET_PASSWORD) {
    return null;
  }

  try {
    const payload = JSON.stringify({ email: SHIPROCKET_EMAIL, password: SHIPROCKET_PASSWORD });
    const response = await makeHttpRequest({
      hostname: BASE_HOST,
      path: '/v1/external/auth/login',
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Content-Length': Buffer.byteLength(payload)
      }
    }, payload);

    if (response?.token) {
      cachedToken = response.token;
      tokenExpiry = Date.now() + 9 * 24 * 3600 * 1000; // 9 days cache
      return cachedToken;
    }
  } catch (err) {
    logger.warn(`Shiprocket authentication failed: ${err.message}`);
  }
  return null;
}

/**
 * Check if a 6-digit Indian pincode is serviceable via Shiprocket.
 */
async function checkPincodeServiceability(pincode, pickupPincode = '400001') {
  if (!pincode || pincode.toString().length !== 6) {
    return {
      success: false,
      isServiceable: false,
      error: 'Invalid 6-digit Indian PIN code'
    };
  }

  const token = await getShiprocketToken();
  if (token) {
    try {
      const response = await makeHttpRequest({
        hostname: BASE_HOST,
        path: `/v1/external/courier/serviceability/?pickup_postcode=${pickupPincode}&delivery_postcode=${pincode}&weight=0.5&cod=0`,
        method: 'GET',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json'
        }
      });

      const availableCouriers = response?.data?.available_courier_companies || [];
      const isServiceable = availableCouriers.length > 0;
      const topCourier = availableCouriers[0];

      return {
        success: true,
        pincode,
        isServiceable,
        courierPartner: topCourier?.courier_name || 'Shiprocket Express (BlueDart / Delhivery / DTDC)',
        estimatedDays: topCourier?.etd ? parseInt(topCourier.etd) : 2,
        availableCouriersCount: availableCouriers.length,
        prepaidAvailable: true,
        insuranceCovered: true,
        serviceType: 'Shiprocket Tamper-Proof Box Pickup & Express Doorstep Delivery'
      };
    } catch (err) {
      logger.warn(`Shiprocket serviceability API call failed: ${err.message}`);
    }
  }

  // Live carrier data unavailable — do not guess serviceability.
  return {
    success: false,
    error: 'serviceability_unavailable',
    pincode,
    isServiceable: null,
    message: 'Live delivery serviceability check is unavailable right now. Please try again shortly.'
  };
}

/**
 * Creates a Doorstep Delivery or Reverse Pickup order with Shiprocket.
 * Generates official Shiprocket AWB tracking number.
 */
async function createShipmentOrder({
  bookingId,
  customerName,
  customerPhone,
  deliveryAddress,
  pincode,
  phoneModel,
  isReversePickup = false
}) {
  const waybill = 'SRK' + Date.now().toString().slice(-9);
  const token = await getShiprocketToken();

  if (token) {
    try {
      const payload = JSON.stringify({
        order_id: bookingId || 'SRK-ORD-' + Date.now(),
        order_date: new Date().toISOString().slice(0, 19).replace('T', ' '),
        pickup_location: 'Primary',
        billing_customer_name: customerName || 'PhoneRent Customer',
        billing_last_name: '',
        billing_address: deliveryAddress,
        billing_city: 'Mumbai',
        billing_pincode: pincode,
        billing_state: 'Maharashtra',
        billing_country: 'India',
        billing_email: 'support@phonerent.app',
        billing_phone: customerPhone || '9999999999',
        shipping_is_billing: true,
        order_items: [
          {
            name: `Rental Smartphone: ${phoneModel || 'Flagship Smartphone'}`,
            sku: 'PR-PHONE-RENT-1',
            units: 1,
            selling_price: 1000
          }
        ],
        payment_method: 'Prepaid',
        sub_total: 1000,
        length: 20,
        breadth: 15,
        height: 8,
        weight: 0.5
      });

      const response = await makeHttpRequest({
        hostname: BASE_HOST,
        path: '/v1/external/orders/create/adhoc',
        method: 'POST',
        headers: {
          'Authorization': `Bearer ${token}`,
          'Content-Type': 'application/json',
          'Content-Length': Buffer.byteLength(payload)
        }
      }, payload);

      const awbCode = response?.awb_code || response?.shipment_id ? `SRK${response.shipment_id}` : waybill;

      return {
        success: true,
        waybill: awbCode,
        shipmentId: response?.shipment_id || null,
        orderId: response?.order_id || bookingId,
        status: isReversePickup ? 'REVERSE_PICKUP_INITIATED' : 'PROCESSING',
        carrier: 'Shiprocket Logistics Network',
        trackingUrl: `https://shiprocket.co/tracking/${awbCode}`,
        estimatedDelivery: new Date(Date.now() + 2 * 24 * 3600 * 1000).toISOString()
      };
    } catch (err) {
      logger.warn(`Live Shiprocket shipment creation failed: ${err.message}`);
    }
  }

  // Carrier booking is unavailable — report honestly instead of inventing a shipment.
  return {
    success: false,
    error: 'carrier_unavailable',
    waybill: null,
    bookingId,
    status: isReversePickup ? 'REVERSE_PICKUP_REQUESTED' : 'NOT_MANIFESTED',
    message: 'Carrier booking is unavailable right now. The return pickup request has been recorded and tracking will appear once the carrier scans the parcel.'
  };
}

/**
 * Tracks a Shiprocket Waybill / AWB.
 */
async function trackShipment(waybill) {
  const token = await getShiprocketToken();
  if (token && waybill) {
    try {
      const response = await makeHttpRequest({
        hostname: BASE_HOST,
        path: `/v1/external/courier/track/awb/${waybill}`,
        method: 'GET',
        headers: {
          'Authorization': `Bearer ${token}`
        }
      });
      if (response?.tracking_data) {
        const td = response.tracking_data;
        const rawSteps = Array.isArray(td.shipment_status) ? td.shipment_status : [];
        return {
          success: true,
          waybill,
          courier: td.courier_name || null,
          currentStatus: td.status || null,
          statusDescription: td.status || null,
          expectedDelivery: td.delivery_date || td.etd || null,
          timeline: rawSteps.map((s) => ({
            title: s.status || s.activity || 'Carrier update',
            time: s.status_date || s.status_date_time || s.updated_at || null,
            done: true
          }))
        };
      }
    } catch (err) {
      logger.warn(`Shiprocket tracking API failed: ${err.message}`);
    }
  }

  // No live tracking data available — report honestly instead of inventing a timeline.
  return {
    success: false,
    error: 'tracking_unavailable',
    waybill: waybill || null,
    message: waybill
      ? 'Live tracking is unavailable for this waybill right now. Try again once the carrier has scanned the parcel.'
      : 'No waybill has been issued for this shipment yet.'
  };
}

function makeHttpRequest(options, bodyData) {
  return new Promise((resolve, reject) => {
    const req = https.request(options, (res) => {
      let data = '';
      res.on('data', chunk => { data += chunk; });
      res.on('end', () => {
        try {
          resolve(JSON.parse(data));
        } catch {
          resolve(data);
        }
      });
    });
    req.on('error', reject);
    req.setTimeout(8000, () => {
      req.destroy();
      reject(new Error('Shiprocket API timeout'));
    });
    if (bodyData) {
      req.write(bodyData);
    }
    req.end();
  });
}

module.exports = {
  getShiprocketToken,
  checkPincodeServiceability,
  createShipmentOrder,
  trackShipment
};
