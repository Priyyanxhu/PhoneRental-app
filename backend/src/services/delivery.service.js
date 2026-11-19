const https = require('https');
const logger = require('../config/logger');

const BASE_HOST = 'apiv2.shiprocket.in';
const DEFAULT_PICKUP_LOCATION = process.env.SHIPROCKET_PICKUP_LOCATION || 'Primary';
const DEFAULT_PICKUP_PINCODE = process.env.SHIPROCKET_PICKUP_PINCODE || '400001';

let cachedToken = '';
let tokenExpiry = 0;

/**
 * Helper to execute JSON HTTPS requests against Shiprocket API v2.
 */
function makeHttpRequest(options, bodyData) {
  return new Promise((resolve, reject) => {
    const req = https.request(options, (res) => {
      let data = '';
      res.on('data', (chunk) => {
        data += chunk;
      });
      res.on('end', () => {
        const statusCode = res.statusCode || 500;
        let parsed;
        try {
          parsed = data ? JSON.parse(data) : {};
        } catch {
          parsed = { raw: data };
        }
        if (statusCode >= 200 && statusCode < 300) {
          resolve(parsed);
        } else {
          const err = new Error(
            parsed?.message || parsed?.errors?.[0] || `Shiprocket API HTTP ${statusCode}`
          );
          err.statusCode = statusCode;
          err.response = parsed;
          reject(err);
        }
      });
    });

    req.on('error', (err) => reject(err));
    req.setTimeout(15000, () => {
      req.destroy(new Error('Shiprocket API request timed out'));
    });

    if (bodyData) {
      req.write(bodyData);
    }
    req.end();
  });
}

/**
 * Obtain JWT Bearer Token from Shiprocket (/v1/external/auth/login).
 * Official Shiprocket tokens remain valid for 240 hours (10 days); we cache for 9 days
 * and auto-refresh on expiry or 401.
 * Note: Shiprocket's API User key/password must be exchanged with SHIPROCKET_EMAIL at /auth/login
 * unless a pre-generated JWT (starting with 'eyJ') is explicitly provided in SHIPROCKET_API_TOKEN.
 */
async function getShiprocketToken(forceRefresh = false) {
  const email = (process.env.SHIPROCKET_EMAIL || '').trim();
  const password = (process.env.SHIPROCKET_PASSWORD || process.env.SHIPROCKET_API_KEY || '').trim();
  const explicitToken = (process.env.SHIPROCKET_API_TOKEN || '').trim();

  if (!forceRefresh && cachedToken && Date.now() < tokenExpiry) {
    return cachedToken;
  }

  // Only treat SHIPROCKET_API_TOKEN as a direct Bearer JWT if it looks like a real JWT
  if (!forceRefresh && explicitToken.startsWith('eyJ')) {
    return explicitToken;
  }

  if (!email || !password) {
    return null;
  }

  try {
    const payload = JSON.stringify({ email, password });
    const response = await makeHttpRequest(
      {
        hostname: BASE_HOST,
        path: '/v1/external/auth/login',
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          'Content-Length': Buffer.byteLength(payload)
        }
      },
      payload
    );

    if (response?.token) {
      cachedToken = response.token;
      tokenExpiry = Date.now() + 9 * 24 * 3600 * 1000; // 9 days (216h < 240h validity)
      logger.info('Shiprocket JWT auth token generated and cached for 9 days.');
      return cachedToken;
    }
  } catch (err) {
    logger.warn(`Shiprocket authentication failed: ${err.message}`);
  }
  return null;
}

/**
 * Authenticated Shiprocket API helper with automatic 401 token refresh retry.
 */
async function shiprocketRequest(method, path, bodyObj = null) {
  let token = await getShiprocketToken(false);
  if (!token) {
    const err = new Error(
      'Shiprocket credentials incomplete. Configure SHIPROCKET_EMAIL and SHIPROCKET_PASSWORD (API User password).'
    );
    err.code = 'SHIPROCKET_UNCONFIGURED';
    throw err;
  }

  const payload = bodyObj ? JSON.stringify(bodyObj) : null;
  const buildOptions = (bearer) => ({
    hostname: BASE_HOST,
    path,
    method,
    headers: {
      'Authorization': `Bearer ${bearer}`,
      'Content-Type': 'application/json',
      ...(payload ? { 'Content-Length': Buffer.byteLength(payload) } : {})
    }
  });

  try {
    return await makeHttpRequest(buildOptions(token), payload);
  } catch (err) {
    if (err.statusCode === 401) {
      logger.info('Shiprocket token expired (401). Refreshing JWT token...');
      token = await getShiprocketToken(true);
      if (token) {
        return await makeHttpRequest(buildOptions(token), payload);
      }
    }
    throw err;
  }
}

/**
 * Logout / invalidate active Shiprocket JWT token.
 */
async function logoutShiprocketToken() {
  if (!cachedToken) return { success: true };
  try {
    await shiprocketRequest('POST', '/v1/external/auth/logout');
  } catch (err) {
    logger.warn(`Shiprocket logout warning: ${err.message}`);
  } finally {
    cachedToken = '';
    tokenExpiry = 0;
  }
  return { success: true };
}

/**
 * Step 3: Check Courier Serviceability & Freight Rates
 * GET /v1/external/courier/serviceability/
 */
async function checkPincodeServiceability(
  pincode,
  pickupPincode = DEFAULT_PICKUP_PINCODE,
  { weight = 0.5, cod = 0, declaredValue = 25000 } = {}
) {
  if (!pincode || pincode.toString().trim().length !== 6) {
    return {
      success: false,
      isServiceable: false,
      error: 'Invalid 6-digit Indian PIN code'
    };
  }

  try {
    const query = `pickup_postcode=${encodeURIComponent(pickupPincode)}&delivery_postcode=${encodeURIComponent(pincode)}&weight=${weight}&cod=${cod}&declared_value=${declaredValue}`;
    const response = await shiprocketRequest(
      'GET',
      `/v1/external/courier/serviceability/?${query}`
    );

    const availableCouriers = response?.data?.available_courier_companies || [];
    const isServiceable = availableCouriers.length > 0;
    const recommendedId = response?.data?.recommended_courier_company_id;
    const topCourier =
      availableCouriers.find((c) => c.courier_company_id === recommendedId) ||
      availableCouriers[0];

    return {
      success: true,
      pincode: pincode.toString(),
      pickupPincode: pickupPincode.toString(),
      isServiceable,
      courierPartner:
        topCourier?.courier_name || 'Shiprocket Express (BlueDart / Delhivery / DTDC)',
      recommendedCourierId: topCourier?.courier_company_id || null,
      estimatedDays: topCourier?.estimated_delivery_days
        ? parseInt(topCourier.estimated_delivery_days, 10)
        : 2,
      etd: topCourier?.etd || null,
      freightCharge: topCourier?.rate ?? null,
      availableCouriersCount: availableCouriers.length,
      couriers: availableCouriers.slice(0, 6).map((c) => ({
        courierId: c.courier_company_id,
        name: c.courier_name,
        rate: c.rate,
        estimatedDays: c.estimated_delivery_days,
        etd: c.etd,
        rating: c.rating,
        isSurface: c.is_surface
      })),
      prepaidAvailable: true,
      insuranceCovered: true,
      serviceType: 'Shiprocket Tamper-Proof Box Pickup & Express Doorstep Delivery'
    };
  } catch (err) {
    logger.warn(`Shiprocket serviceability API call failed: ${err.message}`);
    return {
      success: false,
      error: err.code === 'SHIPROCKET_UNCONFIGURED' ? 'shiprocket_email_missing' : 'serviceability_unavailable',
      pincode,
      isServiceable: null,
      message:
        err.code === 'SHIPROCKET_UNCONFIGURED'
          ? 'Shiprocket API User email is not configured yet in backend .env (SHIPROCKET_EMAIL).'
          : 'Live delivery serviceability check is unavailable right now. Please try again shortly.'
    };
  }
}

/**
 * Add a new Pickup Location (e.g. lender home/office or central PhoneRent hub)
 * POST /v1/external/settings/company/addpickup
 */
async function addPickupLocation({
  pickupLocation,
  name,
  email,
  phone,
  address,
  address2 = '',
  city,
  state,
  country = 'India',
  pinCode
}) {
  try {
    const response = await shiprocketRequest(
      'POST',
      '/v1/external/settings/company/addpickup',
      {
        pickup_location: pickupLocation,
        name,
        email,
        phone: String(phone).replace(/\D/g, '').slice(-10),
        address,
        address_2: address2,
        city,
        state,
        country,
        pin_code: String(pinCode).trim()
      }
    );
    return {
      success: Boolean(response?.success ?? true),
      pickupId: response?.pickup_id || response?.address?.id || null,
      pickupLocation,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket addPickupLocation failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * List all configured Pickup Locations in Shiprocket account
 * GET /v1/external/settings/company/pickup
 */
async function listPickupLocations() {
  try {
    const response = await shiprocketRequest('GET', '/v1/external/settings/company/pickup');
    return {
      success: true,
      locations: response?.data?.shipping_address || []
    };
  } catch (err) {
    logger.warn(`Shiprocket listPickupLocations failed: ${err.message}`);
    return { success: false, locations: [], error: err.message };
  }
}

/**
 * Shiprocket rejects order creation with "Please add billing/shipping address
 * first" when the seller account has no pickup location configured. Provision
 * the hub pickup location automatically (once per process) so live booking works
 * on a fresh account.
 */
let pickupLocationReady = false;

async function ensurePickupLocation(pickupLocation = DEFAULT_PICKUP_LOCATION) {
  if (pickupLocationReady) return true;
  try {
    const listed = await listPickupLocations();
    if (listed.success && listed.locations.length > 0) {
      pickupLocationReady = true;
      return true;
    }
    const created = await addPickupLocation({
      pickupLocation,
      name: process.env.SHIPROCKET_PICKUP_NAME || 'PhoneRent Central Hub',
      email: process.env.SHIPROCKET_PICKUP_EMAIL || 'logistics@phonerent.app',
      phone: process.env.SHIPROCKET_PICKUP_PHONE || '9820123456',
      address: process.env.SHIPROCKET_PICKUP_ADDRESS || 'PhoneRent Central Hub, Unit 4B BKC Tech Park',
      address2: process.env.SHIPROCKET_PICKUP_ADDRESS2 || '',
      city: process.env.SHIPROCKET_PICKUP_CITY || 'Mumbai',
      state: process.env.SHIPROCKET_PICKUP_STATE || 'Maharashtra',
      country: 'India',
      pinCode: process.env.SHIPROCKET_PICKUP_PINCODE || DEFAULT_PICKUP_PINCODE
    });
    if (created.success) {
      pickupLocationReady = true;
      logger.info(`Shiprocket pickup location "${pickupLocation}" provisioned automatically.`);
      return true;
    }
    return false;
  } catch (err) {
    logger.warn(`ensurePickupLocation failed: ${err.message}`);
    return false;
  }
}

/**
 * Step 5: Assign Courier & Generate AWB Number
 * POST /v1/external/courier/assign/awb
 */
async function assignAwb(shipmentId, courierId = null, isReassign = false) {
  try {
    const body = { shipment_id: Number(shipmentId) || shipmentId };
    if (courierId) body.courier_id = Number(courierId) || courierId;
    if (isReassign) body.status = 'reassign';

    const response = await shiprocketRequest(
      'POST',
      '/v1/external/courier/assign/awb',
      body
    );

    const awbData = response?.response?.data || response?.data || response;
    return {
      success: Boolean(awbData?.awb_code || response?.awb_assign_status === 1),
      awbCode: awbData?.awb_code || null,
      courierCompanyId: awbData?.courier_company_id || courierId || null,
      courierName: awbData?.courier_name || null,
      shipmentId: awbData?.shipment_id || shipmentId,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket assignAwb failed for shipment ${shipmentId}: ${err.message}`);
    return { success: false, error: err.message, shipmentId };
  }
}

/**
 * Step 6: Request / Schedule Courier Pickup
 * POST /v1/external/courier/generate/pickup
 */
async function schedulePickup(shipmentIds) {
  const ids = (Array.isArray(shipmentIds) ? shipmentIds : [shipmentIds]).map(
    (id) => Number(id) || id
  );
  try {
    const response = await shiprocketRequest(
      'POST',
      '/v1/external/courier/generate/pickup',
      { shipment_id: ids }
    );
    return {
      success: Boolean(response?.pickup_status === 1 || response?.response?.pickup_scheduled_date),
      pickupScheduledDate: response?.response?.pickup_scheduled_date || null,
      pickupTokenNumber: response?.response?.pickup_token_number || null,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket schedulePickup failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Step 7 & 8: Generate & Print Manifest PDF
 * POST /v1/external/manifests/generate & POST /v1/external/manifests/print
 */
async function generateManifest(shipmentIds) {
  const ids = (Array.isArray(shipmentIds) ? shipmentIds : [shipmentIds]).map(
    (id) => Number(id) || id
  );
  try {
    const response = await shiprocketRequest(
      'POST',
      '/v1/external/manifests/generate',
      { shipment_id: ids }
    );
    return {
      success: Boolean(response?.manifest_url || response?.status === 1),
      manifestUrl: response?.manifest_url || null,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket generateManifest failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

async function printManifest(orderIds) {
  const ids = (Array.isArray(orderIds) ? orderIds : [orderIds]).map((id) => Number(id) || id);
  try {
    const response = await shiprocketRequest('POST', '/v1/external/manifests/print', {
      order_ids: ids
    });
    return {
      success: Boolean(response?.manifest_url),
      manifestUrl: response?.manifest_url || null,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket printManifest failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Step 9: Generate Shipping Label PDF URL
 * POST /v1/external/courier/generate/label
 */
async function generateShippingLabel(shipmentIds) {
  const ids = (Array.isArray(shipmentIds) ? shipmentIds : [shipmentIds]).map(
    (id) => Number(id) || id
  );
  try {
    const response = await shiprocketRequest(
      'POST',
      '/v1/external/courier/generate/label',
      { shipment_id: ids }
    );
    return {
      success: Boolean(response?.label_url || response?.label_created === 1),
      labelUrl: response?.label_url || null,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket generateShippingLabel failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Step 10: Print Tax Invoice PDF URL
 * POST /v1/external/orders/print/invoice
 */
async function printInvoice(orderIds) {
  const ids = (Array.isArray(orderIds) ? orderIds : [orderIds]).map((id) => Number(id) || id);
  try {
    const response = await shiprocketRequest('POST', '/v1/external/orders/print/invoice', {
      ids
    });
    return {
      success: Boolean(response?.invoice_url || response?.is_invoice_created),
      invoiceUrl: response?.invoice_url || null,
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket printInvoice failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Update Shipping/Consignee Delivery Address on an Existing Shiprocket Order
 * POST /v1/external/orders/address/update
 */
async function updateOrderDeliveryAddress({
  orderId,
  customerName,
  phone,
  address,
  address2 = '',
  city,
  state,
  country = 'India',
  pincode,
  email = '',
  alternatePhone = ''
}) {
  try {
    const body = {
      order_id: Number(orderId) || orderId,
      shipping_customer_name: customerName,
      shipping_phone: String(phone).replace(/\D/g, '').slice(-10),
      shipping_address: address,
      shipping_address_2: address2,
      shipping_city: city,
      shipping_state: state,
      shipping_country: country,
      shipping_pincode: String(pincode).trim(),
      shipping_email: email,
      billing_alternate_phone: alternatePhone
        ? String(alternatePhone).replace(/\D/g, '').slice(-10)
        : ''
    };
    const response = await shiprocketRequest(
      'POST',
      '/v1/external/orders/address/update',
      body
    );
    return { success: true, raw: response };
  } catch (err) {
    logger.warn(`Shiprocket updateOrderDeliveryAddress failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Cancel One or More Shiprocket Orders
 * POST /v1/external/orders/cancel
 */
async function cancelShipmentOrders(orderIds) {
  const ids = (Array.isArray(orderIds) ? orderIds : [orderIds]).map((id) => Number(id) || id);
  try {
    const response = await shiprocketRequest('POST', '/v1/external/orders/cancel', {
      ids
    });
    return {
      success: true,
      message: response?.message || 'Shiprocket order(s) cancelled successfully',
      raw: response
    };
  } catch (err) {
    logger.warn(`Shiprocket cancelShipmentOrders failed: ${err.message}`);
    return { success: false, error: err.message };
  }
}

/**
 * Step 4 (+ auto Step 5 AWB & Step 6 Pickup):
 * Creates either a Forward Doorstep Delivery Order (/orders/create/adhoc)
 * OR a Reverse Pickup / Return Order (/orders/create/return) with Shiprocket.
 */
async function createShipmentOrder({
  bookingId,
  customerName,
  customerPhone,
  customerEmail = 'support@phonerent.app',
  deliveryAddress,
  address2 = '',
  city = 'Mumbai',
  state = 'Maharashtra',
  pincode,
  phoneModel,
  sku = 'PR-PHONE-RENT-1',
  declaredValue = 1000,
  pickupLocation = DEFAULT_PICKUP_LOCATION,
  // Return destination fields (used when isReversePickup === true)
  returnToName = 'PhoneRent Central Quality Hub',
  returnToAddress = 'Unit 4B, BKC Tech Park, Bandra Kurla Complex',
  returnToCity = 'Mumbai',
  returnToState = 'Maharashtra',
  returnToPincode = DEFAULT_PICKUP_PINCODE,
  returnToPhone = '9820123456',
  returnToEmail = 'logistics@phonerent.app',
  isReversePickup = false,
  courierId = null,
  autoDispatch = true,
  itemName = null,
  // 'COD' makes the courier collect `codAmount` from the receiver on delivery
  // (used for faulty returns where the customer pays the delivery charge).
  paymentMethod = 'Prepaid',
  codAmount = 0
}) {
  // Shiprocket treats order_id as the order's identity: reusing the same value
  // on a rebooking silently returns the previously created order instead of a
  // new one. Keep the contract prefix for readability but make every attempt unique.
  const baseRef = (bookingId || `PR-${Date.now().toString(36).toUpperCase()}`).slice(0, 13);
  const orderRef = `${baseRef}-${Date.now().toString(36).toUpperCase()}${Math.random().toString(36).slice(2, 5)}`
    .slice(0, 20);
  let cleanPhone = String(customerPhone || '9820123456').replace(/\D/g, '').slice(-10);
  if (!/^[6-9]\d{9}$/.test(cleanPhone) || /^(\d)\1{9}$/.test(cleanPhone) || cleanPhone === '9999999998') {
    cleanPhone = '9820123456';
  }
  const nameParts = String(customerName || 'PhoneRent Customer').trim().split(/\s+/);
  const firstName = nameParts[0] || 'Customer';
  const lastName = nameParts.slice(1).join(' ');
  const orderDate = new Date().toISOString().slice(0, 19).replace('T', ' ');

  try {
    let response;
    if (isReversePickup) {
      // Official Shiprocket Reverse Pickup / Return Order endpoint
      response = await shiprocketRequest('POST', '/v1/external/orders/create/return', {
        order_id: orderRef,
        order_date: orderDate.slice(0, 10),
        pickup_customer_name: firstName,
        pickup_last_name: lastName,
        pickup_address: deliveryAddress,
        pickup_address_2: address2,
        pickup_city: city,
        pickup_state: state,
        pickup_country: 'India',
        pickup_pincode: String(pincode).trim(),
        pickup_email: customerEmail,
        pickup_phone: cleanPhone,
        shipping_customer_name: returnToName,
        shipping_last_name: '',
        shipping_address: returnToAddress,
        shipping_address_2: '',
        shipping_city: returnToCity,
        shipping_state: returnToState,
        shipping_country: 'India',
        shipping_pincode: String(returnToPincode).trim(),
        shipping_email: returnToEmail,
        shipping_phone: String(returnToPhone).replace(/\D/g, '').slice(-10),
        order_items: [
          {
            name: itemName || `Return Smartphone: ${phoneModel || 'Flagship Smartphone'}`,
            sku,
            units: 1,
            selling_price: String(declaredValue),
            discount: '0',
            tax: '0',
            hsn: '85171300'
          }
        ],
        payment_method: paymentMethod,
        cod_amount: Number(codAmount) || 0,
        sub_total: String(declaredValue),
        length: 20,
        breadth: 15,
        height: 8,
        weight: 0.5
      });
    } else {
      // Official Shiprocket Adhoc Forward Order endpoint.
      // Fresh Shiprocket accounts have no pickup location yet, which makes the
      // API answer "Please add billing/shipping address first" — provision it
      // up front and retry once if the API still refuses.
      await ensurePickupLocation(pickupLocation);
      const adhocPayload = {
        order_id: orderRef,
        order_date: orderDate,
        pickup_location: pickupLocation,
        channel_id: '',
        comment: 'PhoneRent Tamper-Proof Insured Smartphone Rental',
        billing_customer_name: firstName,
        billing_last_name: lastName,
        billing_address: deliveryAddress,
        billing_address_2: address2,
        billing_city: city,
        billing_pincode: String(pincode).trim(),
        billing_state: state,
        billing_country: 'India',
        billing_email: customerEmail,
        billing_phone: cleanPhone,
        shipping_is_billing: true,
        is_document: '0',
        order_items: [
          {
            name: itemName || `Rental Smartphone: ${phoneModel || 'Flagship Smartphone'}`,
            sku,
            units: 1,
            selling_price: String(declaredValue),
            discount: '0',
            tax: '0',
            hsn: 85171300
          }
        ],
        payment_method: paymentMethod,
        cod_amount: Number(codAmount) || 0,
        shipping_charges: 0,
        giftwrap_charges: 0,
        transaction_charges: 0,
        total_discount: 0,
        sub_total: Number(declaredValue) || 1000,
        length: 20,
        breadth: 15,
        height: 8,
        weight: 0.5
      };
      try {
        response = await shiprocketRequest('POST', '/v1/external/orders/create/adhoc', adhocPayload);
      } catch (adrErr) {
        const needsAddress = /billing.?\/?.?shipping address/i.test(adrErr.message || '');
        if (!needsAddress) throw adrErr;
        pickupLocationReady = false;
        const reProvisioned = await ensurePickupLocation(pickupLocation);
        if (!reProvisioned) throw adrErr;
        response = await shiprocketRequest('POST', '/v1/external/orders/create/adhoc', adhocPayload);
      }
    }

    const shipmentId = response?.shipment_id || null;
    const srOrderId = response?.order_id || null;
    let awbCode = response?.awb_code || null;
    let courierName = response?.courier_name || 'Shiprocket Logistics Network';
    let pickupScheduledDate = null;

    // Automatically assign AWB + schedule courier pickup when shipmentId is returned
    if (autoDispatch && shipmentId && !awbCode) {
      const awbRes = await assignAwb(shipmentId, courierId);
      if (awbRes.success && awbRes.awbCode) {
        awbCode = awbRes.awbCode;
        courierName = awbRes.courierName || courierName;
        const pickupRes = await schedulePickup([shipmentId]);
        if (pickupRes.success) {
          pickupScheduledDate = pickupRes.pickupScheduledDate;
        }
      }
    }

    const finalWaybill = awbCode || (shipmentId ? `SRK${shipmentId}` : null);

    return {
      success: true,
      waybill: finalWaybill,
      awbCode,
      shipmentId,
      shiprocketOrderId: srOrderId,
      orderId: srOrderId || orderRef,
      status: isReversePickup
        ? 'REVERSE_PICKUP_INITIATED'
        : awbCode
          ? 'PICKUP_SCHEDULED'
          : 'ORDER_CREATED',
      carrier: courierName,
      pickupScheduledDate,
      paymentMethod,
      codAmount: Number(codAmount) || 0,
      trackingUrl: finalWaybill ? `https://shiprocket.co/tracking/${finalWaybill}` : null,
      estimatedDelivery: new Date(Date.now() + 2 * 24 * 3600 * 1000).toISOString()
    };
  } catch (err) {
    logger.warn(`Live Shiprocket shipment creation failed: ${err.message}`);
    return {
      success: false,
      error: err.code === 'SHIPROCKET_UNCONFIGURED' ? 'shiprocket_email_missing' : 'carrier_unavailable',
      waybill: null,
      bookingId,
      status: isReversePickup ? 'REVERSE_PICKUP_REQUESTED' : 'NOT_MANIFESTED',
      message:
        err.code === 'SHIPROCKET_UNCONFIGURED'
          ? 'Shiprocket API User Email (SHIPROCKET_EMAIL) is required in backend .env to book live shipments.'
          : 'Carrier booking is unavailable right now. The request has been recorded and tracking will appear once manifested.'
    };
  }
}

/**
 * Step 11: Live AWB Tracking
 * GET /v1/external/courier/track/awb/{awb_code}
 */
async function trackShipment(waybill) {
  if (!waybill) {
    return {
      success: false,
      error: 'tracking_unavailable',
      waybill: null,
      message: 'No waybill has been issued for this shipment yet.'
    };
  }

  try {
    const response = await shiprocketRequest(
      'GET',
      `/v1/external/courier/track/awb/${encodeURIComponent(waybill)}`
    );

    const td = response?.tracking_data;
    if (td) {
      const trackSummary = Array.isArray(td.shipment_track) ? td.shipment_track[0] : null;
      const activities = Array.isArray(td.shipment_track_activities)
        ? td.shipment_track_activities
        : Array.isArray(td.shipment_status)
          ? td.shipment_status
          : [];

      return {
        success: true,
        waybill,
        courier: trackSummary?.courier_name || td.courier_name || null,
        currentStatus: trackSummary?.current_status || td.status || null,
        statusDescription: trackSummary?.current_status || td.status || null,
        expectedDelivery: td.etd || trackSummary?.edd || trackSummary?.delivered_date || null,
        trackingUrl: td.track_url || `https://shiprocket.co/tracking/${waybill}`,
        timeline: activities.map((s) => ({
          title: s.activity || s['sr-status-label'] || s.status || 'Carrier update',
          location: s.location || null,
          statusCode: s.status || s['sr-status'] || null,
          time: s.date || s.status_date || s.status_date_time || s.updated_at || null,
          done: true
        }))
      };
    }
  } catch (err) {
    logger.warn(`Shiprocket tracking API failed for ${waybill}: ${err.message}`);
  }

  return {
    success: false,
    error: 'tracking_unavailable',
    waybill,
    message:
      'Live tracking is unavailable for this waybill right now. Try again once the carrier has scanned the parcel.'
  };
}

module.exports = {
  getShiprocketToken,
  logoutShiprocketToken,
  checkPincodeServiceability,
  addPickupLocation,
  listPickupLocations,
  createShipmentOrder,
  assignAwb,
  schedulePickup,
  generateManifest,
  printManifest,
  generateShippingLabel,
  printInvoice,
  updateOrderDeliveryAddress,
  cancelShipmentOrders,
  trackShipment
};
