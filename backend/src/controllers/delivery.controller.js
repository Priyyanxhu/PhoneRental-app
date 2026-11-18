const {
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
} = require('../services/delivery.service');
const logger = require('../config/logger');

// In-memory persistent shipment store with rich consignee details for Shiprocket
let savedShipments = [
  {
    waybill: 'SRK928471924',
    parcel_tag: 'PR-PKT-11111111',
    booking_id: 'BK-IP15P-8921',
    customer_name: 'Amit Sharma',
    customer_phone: '9833445566',
    pincode: '400051',
    phone_model: 'Apple iPhone 15 Pro (256 GB, Natural Titanium)',
    direction: 'outbound',
    courier: 'Shiprocket (Delhivery Express)',
    status: 'IN_TRANSIT',
    created_at: '2026-11-13T10:30:00Z',
    delivery_address: 'Flat 402, Lotus Residency, Near Infinity Mall, Link Road, Andheri West',
    landmark: 'Opposite Star Bazaar',
    city: 'Mumbai',
    state: 'Maharashtra',
    delivery_notes: 'Ring doorbell twice. Handover strictly upon 6-digit OTP verification.',
    recipient_names: ['Amit Sharma (Primary Renter)', 'Sunita Sharma (Spouse)'],
    contact_phones: [
      { phone: '9833445566', label: 'Primary Contact' },
      { phone: '9820112233', label: 'Secondary Mobile / WhatsApp' },
      { phone: '022-26345678', label: 'Residence Landline' }
    ],
    delivery_addresses: [
      {
        label: 'Primary Residence',
        address: 'Flat 402, Lotus Residency, Near Infinity Mall, Link Road, Andheri West',
        landmark: 'Opposite Star Bazaar',
        city: 'Mumbai',
        state: 'Maharashtra',
        pincode: '400051'
      },
      {
        label: 'Office / Workplace (Alternate Delivery)',
        address: 'Unit 401, Tech Park B, Mindspace IT Hub, Malad West',
        landmark: 'Near Inorbit Mall',
        city: 'Mumbai',
        state: 'Maharashtra',
        pincode: '400064'
      }
    ]
  },
  {
    waybill: 'SRK847291039',
    parcel_tag: 'PR-PKT-22222222',
    booking_id: 'BK-S24U-3948',
    customer_name: 'Priya Nair',
    customer_phone: '9822334455',
    pincode: '411001',
    phone_model: 'Samsung Galaxy S24 Ultra (512 GB, Titanium Gray)',
    direction: 'outbound',
    courier: 'Shiprocket (BlueDart Air)',
    status: 'OUT_FOR_DELIVERY',
    created_at: '2026-11-12T14:15:00Z',
    delivery_address: 'Bungalow 7, Koregaon Park, Lane 5',
    landmark: 'Near German Bakery',
    city: 'Pune',
    state: 'Maharashtra',
    delivery_notes: 'Available for delivery after 12:00 PM. Call rider before arrival.',
    recipient_names: ['Priya Nair (Primary Renter)', 'Karan Nair (Brother)'],
    contact_phones: [
      { phone: '9822334455', label: 'Primary Mobile' },
      { phone: '9819223344', label: 'Alternate Mobile' }
    ],
    delivery_addresses: [
      {
        label: 'Primary Residence',
        address: 'Bungalow 7, Koregaon Park, Lane 5',
        landmark: 'Near German Bakery',
        city: 'Pune',
        state: 'Maharashtra',
        pincode: '411001'
      }
    ]
  },
  {
    waybill: 'SRK710294821',
    parcel_tag: 'PR-PKT-77777777',
    booking_id: 'RET-IP14-1928',
    customer_name: 'Rahul Verma',
    customer_phone: '9820123456',
    pincode: '400001',
    phone_model: 'Apple iPhone 14 (128 GB, Midnight)',
    direction: 'reverse_pickup',
    courier: 'Shiprocket (Shadowfax Local)',
    status: 'DELIVERED',
    created_at: '2026-11-10T09:00:00Z',
    delivery_address: 'Central Quality Hub, Unit 4B, BKC Tech Park, Bandra Kurla Complex',
    landmark: 'Behind ICICI Towers',
    city: 'Mumbai',
    state: 'Maharashtra',
    delivery_notes: 'Return inspection parcel. Sealed tamper bag verified.',
    recipient_names: ['Rahul Verma (Renter Handover)', 'Security Gate 2 (Desk)'],
    contact_phones: [
      { phone: '9820123456', label: 'Primary Mobile' }
    ],
    delivery_addresses: [
      {
        label: 'Pickup Address',
        address: 'Room 204, Sea Green Apartments, Nariman Point',
        landmark: 'Near Cricket Club of India',
        city: 'Mumbai',
        state: 'Maharashtra',
        pincode: '400001'
      }
    ]
  }
];

async function getPincodeStatus(req, res, next) {
  try {
    const { pincode } = req.params;
    const result = await checkPincodeServiceability(pincode);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function listShipments(req, res, next) {
  try {
    res.json(savedShipments);
  } catch (err) {
    next(err);
  }
}

async function getShipmentDetails(req, res, next) {
  try {
    const { waybill } = req.params;
    const item = savedShipments.find((s) => s.waybill === waybill);
    if (!item) {
      return res.status(404).json({ error: 'Shipment not found' });
    }
    res.json(item);
  } catch (err) {
    next(err);
  }
}

async function updateShipmentConsignee(req, res, next) {
  try {
    const { waybill } = req.params;
    const {
      recipient_names,
      contact_phones,
      delivery_addresses,
      delivery_notes,
      landmark,
      city,
      state
    } = req.body;

    const item = savedShipments.find((s) => s.waybill === waybill);
    if (!item) {
      return res.status(404).json({ error: 'Shipment not found' });
    }

    if (Array.isArray(recipient_names) && recipient_names.length > 0) {
      item.recipient_names = recipient_names;
      item.customer_name = recipient_names[0].replace(/\s*\(.*?\)/, '');
    }

    if (Array.isArray(contact_phones) && contact_phones.length > 0) {
      item.contact_phones = contact_phones;
      item.customer_phone = contact_phones[0].phone || item.customer_phone;
    }

    if (Array.isArray(delivery_addresses) && delivery_addresses.length > 0) {
      item.delivery_addresses = delivery_addresses;
      item.delivery_address = delivery_addresses[0].address || item.delivery_address;
      item.pincode = delivery_addresses[0].pincode || item.pincode;
      item.city = delivery_addresses[0].city || item.city;
      item.state = delivery_addresses[0].state || item.state;
      item.landmark = delivery_addresses[0].landmark || item.landmark;
    }

    if (delivery_notes !== undefined) {
      item.delivery_notes = delivery_notes;
    }
    if (landmark !== undefined) item.landmark = landmark;
    if (city !== undefined) item.city = city;
    if (state !== undefined) item.state = state;

    let remoteSync = null;
    if (item.shiprocket_order_id) {
      remoteSync = await updateOrderDeliveryAddress({
        orderId: item.shiprocket_order_id,
        customerName: item.customer_name,
        phone: item.customer_phone,
        address: item.delivery_address,
        address2: item.landmark || '',
        city: item.city || 'Mumbai',
        state: item.state || 'Maharashtra',
        pincode: item.pincode,
        alternatePhone: item.contact_phones?.[1]?.phone || ''
      });
    }

    res.json({
      success: true,
      message: 'Consignee delivery details updated successfully for Shiprocket handover',
      remoteSync,
      shipment: item
    });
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
      customerEmail,
      deliveryAddress,
      pincode,
      phoneModel,
      isReversePickup,
      alternateNames,
      alternatePhones,
      alternateAddresses,
      landmark,
      city,
      state,
      deliveryNotes,
      pickupLocation,
      courierId,
      declaredValue
    } = req.body;

    if (!pincode || !deliveryAddress) {
      return res.status(400).json({
        success: false,
        error: 'pincode and deliveryAddress are required for courier dispatch'
      });
    }

    // Call underlying Shiprocket service (supports both Forward & Reverse Pickup + Auto AWB/Pickup)
    const result = await createShipmentOrder({
      bookingId: bookingId || 'BK-' + Date.now().toString(36),
      customerName: customerName || 'Valued Customer',
      customerPhone: customerPhone || '9999999999',
      customerEmail: customerEmail || 'support@phonerent.app',
      deliveryAddress,
      address2: landmark || '',
      city: city || 'Mumbai',
      state: state || 'Maharashtra',
      pincode,
      phoneModel: phoneModel || 'Flagship Smartphone',
      isReversePickup: !!isReversePickup,
      pickupLocation,
      courierId,
      declaredValue: declaredValue || 1000
    });

    const primaryName = (customerName || 'Valued Customer').trim();
    const primaryPhone = (customerPhone || '9999999999').trim();
    const primaryAddress = deliveryAddress.trim();

    // Prepare rich recipient names
    const namesList = [primaryName];
    if (Array.isArray(alternateNames)) {
      alternateNames.filter(Boolean).forEach((n) => namesList.push(n.trim()));
    }

    // Prepare rich contact phones
    const phonesList = [{ phone: primaryPhone, label: 'Primary Contact' }];
    if (Array.isArray(alternatePhones)) {
      alternatePhones.filter(Boolean).forEach((p, idx) => {
        if (typeof p === 'string') {
          phonesList.push({ phone: p.trim(), label: `Alternate Phone ${idx + 1}` });
        } else if (p && p.phone) {
          phonesList.push({ phone: p.phone.trim(), label: p.label || `Alternate Phone ${idx + 1}` });
        }
      });
    }

    // Prepare rich delivery addresses
    const addressesList = [
      {
        label: 'Primary Delivery Address',
        address: primaryAddress,
        landmark: landmark || '',
        city: city || 'Mumbai',
        state: state || 'Maharashtra',
        pincode: pincode
      }
    ];
    if (Array.isArray(alternateAddresses)) {
      alternateAddresses.filter(Boolean).forEach((a, idx) => {
        if (typeof a === 'string') {
          addressesList.push({
            label: `Alternate Address ${idx + 1}`,
            address: a.trim(),
            pincode: pincode,
            city: city || 'Mumbai',
            state: state || 'Maharashtra'
          });
        } else if (a && a.address) {
          addressesList.push({
            label: a.label || `Alternate Address ${idx + 1}`,
            address: a.address.trim(),
            landmark: a.landmark || '',
            city: a.city || city || 'Mumbai',
            state: a.state || state || 'Maharashtra',
            pincode: a.pincode || pincode
          });
        }
      });
    }

    const newShipment = {
      waybill: result.waybill || 'SRK' + Date.now().toString().slice(-9),
      awb_code: result.awbCode || null,
      shipment_id: result.shipmentId || null,
      shiprocket_order_id: result.shiprocketOrderId || null,
      parcel_tag: 'PR-PKT-' + Date.now().toString(36).slice(-6).toUpperCase(),
      booking_id: bookingId || 'BK-' + Date.now().toString(36),
      customer_name: primaryName,
      customer_phone: primaryPhone,
      pincode: pincode,
      phone_model: phoneModel || 'Flagship Smartphone',
      direction: isReversePickup ? 'reverse_pickup' : 'outbound',
      courier: result.carrier || 'Shiprocket Express Logistics',
      status: result.status || 'MANIFESTED',
      pickup_scheduled_date: result.pickupScheduledDate || null,
      created_at: new Date().toISOString(),
      delivery_address: primaryAddress,
      landmark: landmark || '',
      city: city || 'Mumbai',
      state: state || 'Maharashtra',
      delivery_notes: deliveryNotes || 'Handover strictly upon 6-digit OTP verification.',
      recipient_names: namesList,
      contact_phones: phonesList,
      delivery_addresses: addressesList,
      scans: []
    };

    savedShipments.unshift(newShipment);

    res.status(201).json({
      ...result,
      waybill: newShipment.waybill,
      shipment: newShipment
    });
  } catch (err) {
    next(err);
  }
}

async function getTrackingInfo(req, res, next) {
  try {
    const { waybill } = req.params;
    const tracked = await trackShipment(waybill);

    // Look for matching consignee details in savedShipments
    const matched = savedShipments.find(
      (s) => s.waybill === waybill || s.awb_code === waybill
    );

    const webhookTimeline =
      matched && Array.isArray(matched.scans) && matched.scans.length > 0
        ? matched.scans.map((s) => ({
            title: s.activity || s['sr-status-label'] || s.status || 'Carrier update',
            location: s.location || null,
            time: s.date || null,
            done: true
          }))
        : [];

    res.json({
      ...tracked,
      currentStatus: tracked.currentStatus || matched?.status || null,
      courier: tracked.courier || matched?.courier || null,
      expectedDelivery: tracked.expectedDelivery || matched?.etd || null,
      timeline:
        Array.isArray(tracked.timeline) && tracked.timeline.length > 0
          ? tracked.timeline
          : webhookTimeline,
      consignee: matched ? {
        customer_name: matched.customer_name,
        customer_phone: matched.customer_phone,
        recipient_names: matched.recipient_names,
        contact_phones: matched.contact_phones,
        delivery_addresses: matched.delivery_addresses,
        delivery_address: matched.delivery_address,
        landmark: matched.landmark,
        city: matched.city,
        state: matched.state,
        pincode: matched.pincode,
        delivery_notes: matched.delivery_notes,
        phone_model: matched.phone_model,
        booking_id: matched.booking_id,
        parcel_tag: matched.parcel_tag
      } : null
    });
  } catch (err) {
    next(err);
  }
}

async function addPickup(req, res, next) {
  try {
    const { pickupLocation, name, email, phone, address, address2, city, state, country, pinCode } = req.body;
    if (!pickupLocation || !name || !email || !phone || !address || !city || !state || !pinCode) {
      return res.status(400).json({
        success: false,
        error: 'pickupLocation, name, email, phone, address, city, state, and pinCode are required'
      });
    }
    const result = await addPickupLocation({
      pickupLocation, name, email, phone, address, address2, city, state, country, pinCode
    });
    res.status(result.success ? 201 : 400).json(result);
  } catch (err) {
    next(err);
  }
}

async function getPickups(req, res, next) {
  try {
    const result = await listPickupLocations();
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function assignShipmentAwb(req, res, next) {
  try {
    const { shipmentId, courierId, isReassign } = req.body;
    if (!shipmentId) {
      return res.status(400).json({ success: false, error: 'shipmentId is required' });
    }
    const result = await assignAwb(shipmentId, courierId, Boolean(isReassign));
    if (result.success && result.awbCode) {
      const matched = savedShipments.find((s) => String(s.shipment_id) === String(shipmentId));
      if (matched) {
        matched.awb_code = result.awbCode;
        matched.waybill = result.awbCode;
        if (result.courierName) matched.courier = result.courierName;
      }
    }
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function requestShipmentPickup(req, res, next) {
  try {
    const { shipmentIds, shipmentId } = req.body;
    const ids = shipmentIds || (shipmentId ? [shipmentId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'shipmentId or shipmentIds is required' });
    }
    const result = await schedulePickup(ids);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function getShippingLabel(req, res, next) {
  try {
    const { shipmentIds, shipmentId } = req.body;
    const ids = shipmentIds || (shipmentId ? [shipmentId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'shipmentId or shipmentIds is required' });
    }
    const result = await generateShippingLabel(ids);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function getShipmentManifest(req, res, next) {
  try {
    const { shipmentIds, shipmentId, orderIds } = req.body;
    if (Array.isArray(orderIds) && orderIds.length > 0) {
      const printed = await printManifest(orderIds);
      return res.json(printed);
    }
    const ids = shipmentIds || (shipmentId ? [shipmentId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'shipmentIds or orderIds is required' });
    }
    const generated = await generateManifest(ids);
    res.json(generated);
  } catch (err) {
    next(err);
  }
}

async function getShipmentInvoice(req, res, next) {
  try {
    const { orderIds, orderId } = req.body;
    const ids = orderIds || (orderId ? [orderId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'orderId or orderIds is required' });
    }
    const result = await printInvoice(ids);
    res.json(result);
  } catch (err) {
    next(err);
  }
}

async function cancelShipments(req, res, next) {
  try {
    const { orderIds, orderId } = req.body;
    const ids = orderIds || (orderId ? [orderId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'orderId or orderIds is required' });
    }
    const result = await cancelShipmentOrders(ids);
    if (result.success) {
      ids.forEach((id) => {
        const matched = savedShipments.find(
          (s) => String(s.shiprocket_order_id) === String(id) || String(s.booking_id) === String(id)
        );
        if (matched) matched.status = 'CANCELLED';
      });
    }
    res.json(result);
  } catch (err) {
    next(err);
  }
}

/**
 * Official Shiprocket Tracking Webhook Receiver.
 * Endpoint URL: POST /api/delivery/parcel-events
 * (Strictly avoids forbidden keywords: shiprocket, kartrocket, sr, kr in URL.)
 * Validates optional x-api-key header and ALWAYS returns HTTP 200 per Shiprocket spec.
 */
async function handleParcelWebhook(req, res) {
  try {
    const expectedSecret = (process.env.DELIVERY_WEBHOOK_SECRET || '').trim();
    const providedKey = (req.headers['x-api-key'] || '').toString().trim();

    if (expectedSecret && providedKey !== expectedSecret) {
      logger.warn('Delivery webhook rejected due to x-api-key mismatch');
      return res.status(200).json({ received: false, reason: 'invalid_token' });
    }

    const body = req.body || {};
    const awb = body.awb ? String(body.awb) : null;
    const srOrderId = body.sr_order_id || null;
    const orderId = body.order_id ? String(body.order_id) : null;
    const currentStatus = body.current_status || body.shipment_status || null;

    if (awb || orderId || srOrderId) {
      const matched = savedShipments.find(
        (s) =>
          (awb && (s.waybill === awb || s.awb_code === awb)) ||
          (orderId && s.booking_id === orderId) ||
          (srOrderId && String(s.shiprocket_order_id) === String(srOrderId))
      );

      if (matched) {
        if (currentStatus) matched.status = String(currentStatus).toUpperCase().replace(/\s+/g, '_');
        if (body.courier_name) matched.courier = body.courier_name;
        if (body.etd) matched.etd = body.etd;
        if (body.pod_status) matched.pod_status = body.pod_status;
        if (Array.isArray(body.scans)) matched.scans = body.scans;
        matched.last_webhook_at = new Date().toISOString();
      } else {
        savedShipments.unshift({
          waybill: awb || `EXT-${Date.now().toString().slice(-8)}`,
          awb_code: awb,
          shiprocket_order_id: srOrderId,
          booking_id: orderId || 'EXTERNAL',
          courier: body.courier_name || 'Courier Network',
          status: currentStatus
            ? String(currentStatus).toUpperCase().replace(/\s+/g, '_')
            : 'IN_TRANSIT',
          direction: body.is_return ? 'reverse_pickup' : 'outbound',
          etd: body.etd || null,
          pod_status: body.pod_status || null,
          scans: Array.isArray(body.scans) ? body.scans : [],
          created_at: body.awb_assigned_date || new Date().toISOString(),
          last_webhook_at: new Date().toISOString()
        });
      }
      logger.info(`Parcel tracking webhook synced: AWB=${awb || 'N/A'} status=${currentStatus || 'N/A'}`);
    }

    return res.status(200).json({ received: true, status: 200 });
  } catch (err) {
    logger.error(`Parcel webhook processing error: ${err.message}`);
    // Shiprocket spec requires HTTP 200 response
    return res.status(200).json({ received: true });
  }
}

/**
 * Shipment helpers used by the contract flow so a rental request can start,
 * edit and cancel its doorstep delivery without duplicating the in-memory store.
 */
function findShipmentByContract(contractId) {
  if (!contractId) return null;
  return savedShipments.find((s) => String(s.contract_id) === String(contractId)) || null;
}

function upsertContractShipment(contractId, patch) {
  const existing = findShipmentByContract(contractId);
  // A cancelled shipment is replaced outright so re-booking after an address
  // edit does not inherit stale cancel metadata.
  if (existing && existing.status === 'CANCELLED') {
    const index = savedShipments.indexOf(existing);
    if (index >= 0) savedShipments.splice(index, 1);
    const created = { contract_id: contractId, direction: 'reverse_pickup', scans: [], created_at: new Date().toISOString(), ...patch };
    savedShipments.unshift(created);
    return created;
  }
  if (existing) {
    Object.assign(existing, patch, { contract_id: contractId, updated_at: new Date().toISOString() });
    return existing;
  }
  const created = {
    contract_id: contractId,
    direction: 'reverse_pickup',
    scans: [],
    created_at: new Date().toISOString(),
    ...patch
  };
  savedShipments.unshift(created);
  return created;
}

function markContractShipmentCancelled(contractId, reason) {
  const existing = findShipmentByContract(contractId);
  if (!existing) return null;
  existing.status = 'CANCELLED';
  existing.cancel_reason = reason || 'Cancelled by customer';
  existing.cancelled_at = new Date().toISOString();
  return existing;
}

module.exports = {
  getPincodeStatus,
  listShipments,
  getShipmentDetails,
  updateShipmentConsignee,
  createShipment,
  getTrackingInfo,
  addPickup,
  getPickups,
  assignShipmentAwb,
  requestShipmentPickup,
  getShippingLabel,
  getShipmentManifest,
  getShipmentInvoice,
  cancelShipments,
  handleParcelWebhook,
  findShipmentByContract,
  upsertContractShipment,
  markContractShipmentCancelled
};
