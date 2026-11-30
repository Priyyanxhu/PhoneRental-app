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
const { pool } = require('../config/db');
const shipmentStore = require('../services/shipmentStore');
const { notify } = require('../services/notificationService');
const { SYNC_EVENTS } = require('../services/realtimeService');
const {
  normalizeWebhookPayload,
  mapCarrierStatusToDeliveryStatus,
  classifyCancellationOutcome
} = require('../services/deliveryTracking');

function emitDeliverySync(req, payload = {}) {
  const broadcast = req?.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.contractUpdated, { entity: 'shipment', ...payload });
    broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'shipment', ...payload });
  }
}

// Static demo records used to populate an otherwise empty shipment list in
// development. Real shipments are persisted in the `shipments` table.
const DEMO_SHIPMENTS = [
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

/**
 * Seeds the static demo shipments into an empty store in development so the
 * admin logistics screen is not blank on a fresh database. Disabled in tests
 * and production via SEED_DEMO_SHIPMENTS=false / NODE_ENV=production.
 */
async function seedDemoShipmentsIfNeeded(existing = []) {
  const enabled = process.env.SEED_DEMO_SHIPMENTS !== 'false' && process.env.NODE_ENV !== 'production';
  if (!enabled || existing.length > 0) return;
  for (const demo of DEMO_SHIPMENTS) {
    try {
      await shipmentStore.createShipment(demo);
    } catch (err) {
      logger.warn(`Could not seed demo shipment ${demo.waybill}: ${err.message}`);
    }
  }
}

async function loadShipments() {
  let shipments = await shipmentStore.listShipments();
  if (!shipments.length) {
    await seedDemoShipmentsIfNeeded(shipments);
    shipments = await shipmentStore.listShipments();
  }
  return shipments;
}

function isAdminUser(user) {
  return Boolean(user && (user.is_admin === true || user.role === 'admin'));
}

function denyNonAdmin(req, res) {
  if (isAdminUser(req.user)) return false;
  res.status(403).json({ error: 'Admin access required' });
  return true;
}

/**
 * Consignee PII is only exposed to an admin or to a party of the contract that
 * owns the shipment. Shipments without a contract (manual dispatch) stay
 * admin-only.
 */
async function canViewShipment(user, shipment) {
  if (!shipment) return true;
  if (isAdminUser(user)) return true;
  if (!user) return false;
  if (shipment.created_by && shipment.created_by === user.id) return true;
  if (!shipment.contract_id) return false;
  const { rows } = await pool.query(
    'SELECT renter_id, lender_id FROM contracts WHERE id = $1',
    [shipment.contract_id]
  );
  const contract = rows[0];
  return Boolean(
    contract && (contract.renter_id === user.id || contract.lender_id === user.id)
  );
}

async function listShipments(req, res, next) {
  if (denyNonAdmin(req, res)) return;
  try {
    res.json(await loadShipments());
  } catch (err) {
    next(err);
  }
}

async function getShipmentDetails(req, res, next) {
  if (denyNonAdmin(req, res)) return;
  try {
    const { waybill } = req.params;
    const item = await shipmentStore.getShipmentByWaybill(waybill);
    if (!item) {
      return res.status(404).json({ error: 'Shipment not found' });
    }
    res.json(item);
  } catch (err) {
    next(err);
  }
}

async function updateShipmentConsignee(req, res, next) {
  if (denyNonAdmin(req, res)) return;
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

    const item = await shipmentStore.getShipmentByWaybill(waybill);
    if (!item) {
      return res.status(404).json({ error: 'Shipment not found' });
    }

    const patch = {};

    if (Array.isArray(recipient_names) && recipient_names.length > 0) {
      patch.recipient_names = recipient_names;
      patch.customer_name = String(recipient_names[0]).replace(/\s*\(.*?\)/, '');
    }

    if (Array.isArray(contact_phones) && contact_phones.length > 0) {
      patch.contact_phones = contact_phones;
      patch.customer_phone = contact_phones[0].phone || item.customer_phone;
    }

    if (Array.isArray(delivery_addresses) && delivery_addresses.length > 0) {
      patch.delivery_addresses = delivery_addresses;
      patch.delivery_address = delivery_addresses[0].address || item.delivery_address;
      patch.pincode = delivery_addresses[0].pincode || item.pincode;
      patch.city = delivery_addresses[0].city || item.city;
      patch.state = delivery_addresses[0].state || item.state;
      patch.landmark = delivery_addresses[0].landmark || item.landmark;
    }

    if (delivery_notes !== undefined) patch.delivery_notes = delivery_notes;
    if (landmark !== undefined) patch.landmark = landmark;
    if (city !== undefined) patch.city = city;
    if (state !== undefined) patch.state = state;

    const updated = (await shipmentStore.updateShipment(item.id, patch)) || { ...item, ...patch };

    let remoteSync = null;
    if (updated.shiprocket_order_id) {
      remoteSync = await updateOrderDeliveryAddress({
        orderId: updated.shiprocket_order_id,
        customerName: updated.customer_name,
        phone: updated.customer_phone,
        address: updated.delivery_address,
        address2: updated.landmark || '',
        city: updated.city || 'Mumbai',
        state: updated.state || 'Maharashtra',
        pincode: updated.pincode,
        alternatePhone: updated.contact_phones?.[1]?.phone || ''
      });
    }

    emitDeliverySync(req, { waybill: updated.waybill, contract_id: updated.contract_id || null });

    res.json({
      success: true,
      message: 'Consignee delivery details updated successfully for Shiprocket handover',
      remoteSync,
      shipment: updated
    });
  } catch (err) {
    next(err);
  }
}

async function createShipment(req, res, next) {
  try {
    const {
      bookingId,
      contractId,
      listingId,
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

    let linkedContractId = null;
    if (contractId && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(String(contractId))) {
      const { rows: contractRows } = await pool.query(
        'SELECT id, renter_id, lender_id FROM contracts WHERE id = $1',
        [contractId]
      );
      const foundContract = contractRows[0];
      if (
        foundContract &&
        (isAdminUser(req.user) || foundContract.renter_id === req.user?.id || foundContract.lender_id === req.user?.id)
      ) {
        linkedContractId = foundContract.id;
      }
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
    const rawDigits = String(customerPhone || '').replace(/\D/g, '').slice(-10);
    const primaryPhone = /^[6-9]\d{9}$/.test(rawDigits) ? rawDigits : '9999999999';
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

    let linkedListingId = null;
    if (listingId && /^[0-9a-zA-Z_-]{6,64}$/.test(String(listingId))) {
      const { rows: lstRows } = await pool.query(
        'SELECT id, lender_id FROM listings WHERE id = $1',
        [listingId]
      );
      const foundLst = lstRows[0];
      if (foundLst && (isAdminUser(req.user) || foundLst.lender_id === req.user?.id)) {
        linkedListingId = foundLst.id;
      }
    } else if (req.user?.id && deliveryNotes) {
      const imeiMatch = String(deliveryNotes).match(/IMEI:\s*(\d{10,20})/i);
      if (imeiMatch) {
        const { rows: imeiRows } = await pool.query(
          'SELECT id FROM listings WHERE imei = $1 AND lender_id = $2 ORDER BY created_at DESC LIMIT 1',
          [imeiMatch[1], req.user.id]
        );
        if (imeiRows[0]) linkedListingId = imeiRows[0].id;
      }
    }

    const localRefWaybill = 'PR-' + Date.now().toString(36).slice(-8).toUpperCase();
    const newShipment = {
      contract_id: linkedContractId,
      listing_id: linkedListingId,
      waybill: result.waybill || localRefWaybill,
      created_by: req.user?.id || null,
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
      courier: result.carrier || (result.success ? 'Shiprocket Express Logistics' : 'Shiprocket (Queued / Offline)'),
      status: result.success ? (result.status || 'PICKUP_SCHEDULED') : 'BOOKING_PENDING',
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

    const savedShipment = await shipmentStore.createShipment(newShipment);

    if (linkedContractId) {
      try {
        await pool.query(
          `UPDATE contracts
           SET delivery_waybill = $1,
               delivery_order_id = $2,
               delivery_status = $3,
               delivery_direction = $4,
               delivery_booked_at = CASE WHEN $5 THEN NOW() ELSE delivery_booked_at END,
               delivery_updated_at = NOW()
           WHERE id = $6`,
          [
            savedShipment.waybill,
            result.shiprocketOrderId ? String(result.shiprocketOrderId) : null,
            result.success ? 'booked' : 'pending',
            isReversePickup ? 'reverse_pickup' : 'forward',
            result.success === true,
            linkedContractId
          ]
        );
      } catch (contractErr) {
        logger.warn(`Could not sync linked contract ${linkedContractId}: ${contractErr.message}`);
      }
    }

    if (linkedListingId) {
      try {
        await pool.query(
          `UPDATE listings
           SET pickup_recipient = $1,
               pickup_phone = $2,
               pickup_address = $3,
               pickup_landmark = $4,
               pickup_city = $5,
               pickup_state = $6,
               pickup_pincode = $7,
               updated_at = NOW()
           WHERE id = $8`,
          [
            primaryName,
            primaryPhone,
            primaryAddress,
            landmark ? String(landmark).trim() : null,
            city ? String(city).trim() : null,
            state ? String(state).trim() : null,
            pincode ? String(pincode).trim() : null,
            linkedListingId,
          ]
        );
      } catch (lstErr) {
        logger.warn(`Could not persist pickup address on listing ${linkedListingId}: ${lstErr.message}`);
      }
    }

    emitDeliverySync(req, {
      waybill: savedShipment.waybill,
      contract_id: linkedContractId
    });

    res.status(201).json({
      ...result,
      success: true,
      carrier_booked: Boolean(result.success),
      carrier_status: result.success ? 'carrier_booked' : (result.error || 'carrier_unavailable'),
      waybill: savedShipment.waybill,
      carrier: savedShipment.courier,
      status: savedShipment.status,
      shipment: savedShipment
    });
  } catch (err) {
    next(err);
  }
}

async function getTrackingInfo(req, res, next) {
  try {
    const { waybill } = req.params;
    const tracked = await trackShipment(waybill);

    // Look for matching consignee details in the persisted shipment store
    const matched = await shipmentStore.getShipmentByWaybill(waybill);

    if (matched && !(await canViewShipment(req.user, matched))) {
      return res.status(403).json({ success: false, error: 'Not authorised to view this shipment' });
    }

    const webhookTimeline =
      matched && Array.isArray(matched.scans) && matched.scans.length > 0
        ? matched.scans.map((s) => ({
            title: s.activity || s['sr-status-label'] || s.status || 'Carrier update',
            location: s.location || null,
            time: s.date || null,
            done: true
          }))
        : [];

    const response = {
      ...tracked,
      // A persisted webhook/tracking record is usable even when the carrier's
      // live tracking endpoint is down or not configured.
      success: tracked.success === true || Boolean(matched),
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
    };

    if (matched) {
      delete response.error;
      delete response.message;
    }

    res.json(response);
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
      const matched = await shipmentStore.getShipmentByRefs({ shipmentId });
      if (matched) {
        await shipmentStore.updateShipment(matched.id, {
          awb_code: result.awbCode,
          waybill: result.awbCode,
          status: 'AWB_ASSIGNED',
          ...(result.courierName ? { courier: result.courierName } : {})
        });
        emitDeliverySync(req, { waybill: result.awbCode, contract_id: matched.contract_id || null });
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
    if (result.success) {
      for (const sid of ids) {
        const matched = await shipmentStore.getShipmentByRefs({ shipmentId: sid });
        if (matched) {
          await shipmentStore.updateShipment(matched.id, {
            status: 'PICKUP_SCHEDULED',
            ...(result.pickupScheduledDate ? { pickup_scheduled_date: result.pickupScheduledDate } : {})
          });
        }
      }
      emitDeliverySync(req, { shipment_ids: ids });
    }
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
    const { orderIds, orderId, reason } = req.body;
    const ids = orderIds || (orderId ? [orderId] : null);
    if (!ids || ids.length === 0) {
      return res.status(400).json({ success: false, error: 'orderId or orderIds is required' });
    }
    const cancelReason = reason ? String(reason).slice(0, 300) : 'Cancelled by PhoneRent admin';
    const result = await cancelShipmentOrders(ids);
    if (result.success) {
      const cancelledList = await shipmentStore.markShipmentsCancelledByOrderIds(ids, cancelReason);
      for (const item of cancelledList) {
        await shipmentStore.updateContractDeliveryByRef({
          waybill: item.waybill,
          orderId: item.shiprocket_order_id ? String(item.shiprocket_order_id) : item.booking_id,
          status: 'cancelled'
        });
      }
      emitDeliverySync(req, { cancelled_order_ids: ids });
      return res.json(result);
    }

    const { outcome, message } = classifyCancellationOutcome(result);
    if (outcome === 'already_cancelled') {
      const cancelledList = await shipmentStore.markShipmentsCancelledByOrderIds(ids, cancelReason);
      for (const item of cancelledList) {
        await shipmentStore.updateContractDeliveryByRef({
          waybill: item.waybill,
          orderId: item.shiprocket_order_id ? String(item.shiprocket_order_id) : item.booking_id,
          status: 'cancelled'
        });
      }
      emitDeliverySync(req, { cancelled_order_ids: ids });
      return res.json({
        ...result,
        success: true,
        message: message || 'Order was already cancelled at the carrier.'
      });
    }
    if (outcome === 'refused') {
      return res.status(409).json({
        ...result,
        error: message || 'The carrier has already picked up this shipment and it cannot be cancelled.'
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

    const event = normalizeWebhookPayload(req.body || {});
    const numericId = (value) => (/^\d+$/.test(String(value || '')) ? String(value) : null);
    const srOrderId = numericId(event.srOrderId) || numericId(event.orderId);

    if (event.awb || event.orderId || srOrderId) {
      const existing = await shipmentStore.getShipmentByRefs({
        waybill: event.awb,
        orderId: event.orderId,
        srOrderId
      });

      const carrierStatus = event.status
        ? String(event.status).toUpperCase().replace(/\s+/g, '_').slice(0, 60)
        : null;

      if (existing) {
        await shipmentStore.updateShipment(existing.id, {
          ...(carrierStatus ? { status: carrierStatus } : {}),
          ...(event.courier ? { courier: event.courier } : {}),
          ...(event.etd ? { etd: event.etd } : {}),
          ...(event.podStatus ? { pod_status: event.podStatus } : {}),
          ...(event.scans.length ? { scans: event.scans } : {}),
          last_webhook_at: new Date().toISOString()
        });
      } else {
        await shipmentStore.createShipment({
          waybill: event.awb || `EXT-${Date.now().toString().slice(-8)}`,
          awb_code: event.awb,
          shiprocket_order_id: srOrderId,
          booking_id: event.orderId || 'EXTERNAL',
          courier: event.courier || 'Courier Network',
          status: carrierStatus || 'IN_TRANSIT',
          direction: event.isReturn ? 'reverse_pickup' : 'outbound',
          etd: event.etd,
          pod_status: event.podStatus,
          scans: event.scans,
          created_at: new Date().toISOString(),
          last_webhook_at: new Date().toISOString()
        });
      }

      // Mirror the carrier milestone onto the linked contract so delivered /
      // failed / cancelled states surface automatically in the app and admin.
      const contractDeliveryStatus = mapCarrierStatusToDeliveryStatus(event.status || event.podStatus);
      let updatedContract = null;
      if (contractDeliveryStatus) {
        updatedContract = await shipmentStore.updateContractDeliveryByRef({
          waybill: event.awb,
          orderId: srOrderId || event.orderId,
          status: contractDeliveryStatus
        });
      }

      if (updatedContract && ['out_for_delivery', 'delivered', 'failed', 'rto'].includes(contractDeliveryStatus)) {
        const milestoneLabels = {
          out_for_delivery: 'Phone Out for Delivery',
          delivered: 'Phone Delivered',
          failed: 'Delivery Attempt Failed',
          rto: 'Shipment Returning to Hub'
        };
        const title = milestoneLabels[contractDeliveryStatus] || 'Shipment Update';
        const bodyText = `Tracking AWB ${event.awb || updatedContract.delivery_waybill || ''}: status is now ${event.status || contractDeliveryStatus}.`;
        for (const uid of [updatedContract.renter_id, updatedContract.lender_id].filter(Boolean)) {
          try {
            await notify(uid, title, bodyText, 'delivery');
          } catch (_) {}
        }
      }

      emitDeliverySync(req, {
        waybill: event.awb || null,
        contract_id: updatedContract?.id || null,
        delivery_status: contractDeliveryStatus || carrierStatus || null
      });

      logger.info(`Parcel tracking webhook synced: AWB=${event.awb || 'N/A'} status=${event.status || 'N/A'}`);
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
 * edit and cancel its doorstep delivery. These are DB-backed re-exports of the
 * persistent shipment store.
 */
const findShipmentByContract = shipmentStore.findShipmentByContract;
const upsertContractShipment = shipmentStore.upsertContractShipment;
const markContractShipmentCancelled = shipmentStore.markContractShipmentCancelled;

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
