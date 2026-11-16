const {
  checkPincodeServiceability,
  createShipmentOrder,
  trackShipment
} = require('../services/delivery.service');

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

    res.json({
      success: true,
      message: 'Consignee delivery details updated successfully for Shiprocket handover',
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
      deliveryNotes
    } = req.body;

    if (!pincode || !deliveryAddress) {
      return res.status(400).json({
        success: false,
        error: 'pincode and deliveryAddress are required for courier dispatch'
      });
    }

    // Call underlying service
    const result = await createShipmentOrder({
      bookingId: bookingId || 'BK-' + Date.now().toString(36),
      customerName: customerName || 'Valued Customer',
      customerPhone: customerPhone || '9999999999',
      deliveryAddress,
      pincode,
      phoneModel: phoneModel || 'Flagship Smartphone',
      isReversePickup: !!isReversePickup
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
      parcel_tag: 'PR-PKT-' + Date.now().toString(36).slice(-6).toUpperCase(),
      booking_id: bookingId || 'BK-' + Date.now().toString(36),
      customer_name: primaryName,
      customer_phone: primaryPhone,
      pincode: pincode,
      phone_model: phoneModel || 'Flagship Smartphone',
      direction: isReversePickup ? 'reverse_pickup' : 'outbound',
      courier: result.carrier || 'Shiprocket Express Logistics',
      status: result.status || 'MANIFESTED',
      created_at: new Date().toISOString(),
      delivery_address: primaryAddress,
      landmark: landmark || '',
      city: city || 'Mumbai',
      state: state || 'Maharashtra',
      delivery_notes: deliveryNotes || 'Handover strictly upon 6-digit OTP verification.',
      recipient_names: namesList,
      contact_phones: phonesList,
      delivery_addresses: addressesList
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
    const matched = savedShipments.find((s) => s.waybill === waybill);

    res.json({
      ...tracked,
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

module.exports = {
  getPincodeStatus,
  listShipments,
  getShipmentDetails,
  updateShipmentConsignee,
  createShipment,
  getTrackingInfo
};
