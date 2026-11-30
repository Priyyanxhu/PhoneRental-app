const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { calculateRent, canPublishListing, isDeviceEligibleByAge } = require('../services/rentCalculation');
const { hasDuplicateActiveImei } = require('../services/fraudService');
const { SYNC_EVENTS } = require('../services/realtimeService');

let listingSchemaEnsured = false;
async function ensureListingProofColumn() {
  if (listingSchemaEnsured) return;
  listingSchemaEnsured = true;
  try {
    await pool.query('ALTER TABLE listings ADD COLUMN IF NOT EXISTS invoice_pdf_url TEXT');
  } catch (_) {}
}

const listingValidation = [
  body('brand').notEmpty(),
  body('model').notEmpty(),
  body('imei').isLength({ min: 10, max: 20 }),
  body('purchase_date').isISO8601(),
  body('purchase_price').isNumeric(),
  body('condition_grade').isIn(['excellent', 'good', 'fair', 'poor']),
  body('base_monthly_rent').isNumeric(),
  body('rental_months').optional().isInt({ min: 5, max: 24 }),
  body('photos').optional().isArray(),
  body('is_manual_entry').optional().isBoolean(),
  body('manual_brand').optional().notEmpty(),
  body('manual_model').optional().notEmpty(),
];

async function insertListing(client, lenderId, data) {
  await ensureListingProofColumn();
  const {
    brand, model, imei, serial_number, purchase_date, purchase_price,
    condition_grade, base_monthly_rent, buyout_price, photos,
    phone_model_id, is_manual_entry, manual_brand, manual_model, manual_specs,
    storage_gb, battery_health_pct, latitude, longitude, city, rental_months,
    agreement_accepted, agreement_accepted_at, agreement_signer_name, agreement_version,
    pickup_recipient, pickup_phone, pickup_address, pickup_landmark,
    pickup_city, pickup_state, pickup_pincode, invoice_pdf_url, box_photo_url,
  } = data;
  const term = Number(rental_months);
  const termMonths = Number.isFinite(term) && rental_months != null
    ? Math.min(24, Math.max(5, Math.round(term)))
    : 5;
  const acceptedBool = agreement_accepted === undefined ? true : Boolean(agreement_accepted);
  const acceptedAt = acceptedBool
    ? (agreement_accepted_at ? new Date(agreement_accepted_at).toISOString() : new Date().toISOString())
    : null;
  const { rows } = await client.query(
    `INSERT INTO listings (
       lender_id, phone_model_id, is_manual_entry, manual_brand, manual_model, manual_specs,
       brand, model, imei, serial_number, purchase_date, purchase_price, condition_grade,
       base_monthly_rent, buyout_price, photos, storage_gb, battery_health_pct, latitude, longitude, city, rental_months,
       agreement_accepted, agreement_accepted_at, agreement_signer_name, agreement_version,
       pickup_recipient, pickup_phone, pickup_address, pickup_landmark, pickup_city, pickup_state, pickup_pincode,
       status
     ) VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19,$20,$21,$22,$23,$24,$25,$26,$27,$28,$29,$30,$31,$32,$33,'pending_box_verification')
     RETURNING *`,
    [
      lenderId, phone_model_id || null, is_manual_entry || false,
      manual_brand || null, manual_model || null, manual_specs || {},
      brand, model, imei, serial_number, purchase_date, purchase_price,
      condition_grade, base_monthly_rent, buyout_price || null, photos || [],
      storage_gb || null, battery_health_pct || null, latitude || null, longitude || null, city || null,
      termMonths,
      acceptedBool, acceptedAt, agreement_signer_name ? String(agreement_signer_name).trim().slice(0, 255) : null,
      agreement_version ? String(agreement_version).trim().slice(0, 120) : null,
      pickup_recipient ? String(pickup_recipient).trim().slice(0, 255) : null,
      pickup_phone ? String(pickup_phone).trim().slice(0, 30) : null,
      pickup_address ? String(pickup_address).trim() : null,
      pickup_landmark ? String(pickup_landmark).trim().slice(0, 255) : null,
      pickup_city ? String(pickup_city).trim().slice(0, 120) : null,
      pickup_state ? String(pickup_state).trim().slice(0, 120) : null,
      pickup_pincode ? String(pickup_pincode).trim().slice(0, 10) : null,
    ]
  );
  let row = rows[0];
  if (row && (invoice_pdf_url || box_photo_url)) {
    const upd = await client.query(
      `UPDATE listings
       SET invoice_pdf_url = COALESCE($1, invoice_pdf_url),
           box_photo_url = COALESCE($2, box_photo_url),
           box_verification_status = 'pending',
           updated_at = NOW()
       WHERE id = $3
       RETURNING *`,
      [invoice_pdf_url || null, box_photo_url || null, row.id]
    );
    if (upd.rows[0]) row = upd.rows[0];
  }
  return row;
}

async function createListing(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const lenderId = req.user.id;
  const { imei, purchase_date } = req.body;

  const ageCheck = isDeviceEligibleByAge(purchase_date);
  if (!ageCheck.eligible) {
    return res.status(400).json({ error: ageCheck.reason });
  }

  if (await hasDuplicateActiveImei(imei)) {
    return res.status(409).json({ error: 'IMEI already has an active/rented/pending listing' });
  }

  const client = await pool.connect();
  try {
    const listing = await insertListing(client, lenderId, req.body);
    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.listingUpdated, { id: listing.id, status: listing.status });
    }
    res.status(201).json(listing);
  } finally {
    client.release();
  }
}

async function bulkCreateListings(req, res) {
  const items = Array.isArray(req.body.listings) ? req.body.listings : null;
  if (!items || !items.length) return res.status(400).json({ error: 'Provide a non-empty listings array' });
  if (items.length > 100) return res.status(400).json({ error: 'Maximum 100 listings per batch' });

  const required = ['brand', 'model', 'imei', 'purchase_date', 'purchase_price', 'condition_grade', 'base_monthly_rent'];
  const created = [];
  const failed = [];
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    for (let i = 0; i < items.length; i += 1) {
      const item = items[i];
      const missing = required.filter((k) => item[k] === undefined || item[k] === '');
      if (missing.length) {
        failed.push({ index: i, error: `Missing fields: ${missing.join(', ')}` });
        continue;
      }
      if (await hasDuplicateActiveImei(item.imei)) {
        failed.push({ index: i, error: 'Duplicate active IMEI' });
        continue;
      }
      const listing = await insertListing(client, req.user.id, item);
      created.push(listing);
    }
    await client.query('COMMIT');
    res.status(201).json({ created, failed, created_count: created.length, failed_count: failed.length });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function listListings(req, res) {
  const {
    status = 'active', brand, model, condition_grade, city,
    min_rent, max_rent, min_battery, storage_gb, lat, lng, radius_km,
  } = req.query;

  const clauses = ['status = $1'];
  const params = [status];
  const p = (v) => { params.push(v); return `$${params.length}`; };

  if (brand) clauses.push(`brand ILIKE ${p(`%${brand}%`)}`);
  if (model) clauses.push(`model ILIKE ${p(`%${model}%`)}`);
  if (condition_grade) clauses.push(`condition_grade = ${p(condition_grade)}`);
  if (city) clauses.push(`city ILIKE ${p(`%${city}%`)}`);
  if (min_rent) clauses.push(`base_monthly_rent >= ${p(Number(min_rent))}`);
  if (max_rent) clauses.push(`base_monthly_rent <= ${p(Number(max_rent))}`);
  if (min_battery) clauses.push(`battery_health_pct >= ${p(Number(min_battery))}`);
  if (storage_gb) clauses.push(`storage_gb = ${p(Number(storage_gb))}`);

  let orderBy = 'created_at DESC';
  if (lat && lng) {
    const latNum = Number(lat);
    const lngNum = Number(lng);
    const distExpr = `((latitude - ${p(latNum)})^2 + (longitude - ${p(lngNum)})^2)`;
    if (radius_km) {
      const deg = Number(radius_km) / 111.0;
      clauses.push(`latitude IS NOT NULL AND longitude IS NOT NULL`);
      clauses.push(`${distExpr} <= ${p(deg * deg)}`);
    }
    orderBy = `${distExpr} ASC NULLS LAST`;
  }

  const { rows } = await pool.query(
    `SELECT * FROM listings WHERE ${clauses.join(' AND ')} ORDER BY ${orderBy}`,
    params
  );
  res.json(rows);
}

async function getListing(req, res) {
  const { rows } = await pool.query('SELECT * FROM listings WHERE id = $1', [req.params.id]);
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  res.json(rows[0]);
}

async function updateListing(req, res) {
  const { rows: owner } = await pool.query('SELECT lender_id, status FROM listings WHERE id = $1', [req.params.id]);
  if (!owner.length) return res.status(404).json({ error: 'Listing not found' });
  if (owner[0].lender_id !== req.user.id) return res.status(403).json({ error: 'Not owner' });
  if (owner[0].status === 'active' || owner[0].status === 'rented') {
    return res.status(409).json({ error: 'Cannot edit listing with active or rented contract' });
  }

  const fields = [];
  const values = [];
  let idx = 2;
  const allowed = [
    'brand','model','imei','serial_number','purchase_date','purchase_price','condition_grade',
    'base_monthly_rent','rental_months','buyout_price','photos','phone_model_id',
    'is_manual_entry','manual_brand','manual_model','manual_specs','storage_gb',
    'battery_health_pct','latitude','longitude','city',
    'agreement_accepted','agreement_accepted_at','agreement_signer_name','agreement_version',
    'pickup_recipient','pickup_phone','pickup_address','pickup_landmark','pickup_city','pickup_state','pickup_pincode',
  ];
  for (const k of allowed) {
    if (req.body[k] !== undefined) { fields.push(`${k} = $${idx++}`); values.push(req.body[k]); }
  }
  if (!fields.length) return res.status(400).json({ error: 'No fields to update' });
  values.push(req.params.id);
  const query = `UPDATE listings SET ${fields.join(', ')}, updated_at = NOW() WHERE id = $${idx} RETURNING *`;
  const { rows } = await pool.query(query, values);
  res.json(rows[0]);
}

async function uploadBoxVerification(req, res) {
  await ensureListingProofColumn();
  const { rows } = await pool.query(
    'SELECT box_verification_status FROM listings WHERE id = $1 AND lender_id = $2',
    [req.params.id, req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  if (rows[0].box_verification_status === 'approved') {
    return res.status(409).json({ error: 'Device already verified' });
  }

  const boxFile = req.file || req.files?.box_photo?.[0] || null;
  const invoiceFile = req.files?.invoice_pdf?.[0] || null;
  const boxPhotoUrl = boxFile ? `/uploads/${boxFile.filename}` : null;
  const invoicePdfUrl = invoiceFile ? `/uploads/${invoiceFile.filename}` : null;

  await pool.query(
    `UPDATE listings
     SET box_photo_url = COALESCE($1, box_photo_url),
         invoice_pdf_url = COALESCE($2, invoice_pdf_url),
         box_verification_status = 'pending',
         status = 'pending_box_verification',
         updated_at = NOW()
     WHERE id = $3 RETURNING *`,
    [boxPhotoUrl, invoicePdfUrl, req.params.id]
  );

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, { id: req.params.id, box_verification_status: 'pending' });
  }
  res.json({
    message: 'Verification proof submitted; awaiting admin inspection',
    box_photo_url: boxPhotoUrl,
    invoice_pdf_url: invoicePdfUrl,
  });
}

async function uploadInvoiceProof(req, res) {
  await ensureListingProofColumn();
  const { rows } = await pool.query(
    'SELECT id, box_verification_status FROM listings WHERE id = $1 AND lender_id = $2',
    [req.params.id, req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });

  const invoiceFile = req.file || req.files?.invoice_pdf?.[0] || null;
  const boxFile = req.files?.box_photo?.[0] || null;
  if (!invoiceFile && !boxFile) {
    return res.status(400).json({ error: 'Invoice PDF or proof image file is required' });
  }

  const invoicePdfUrl = invoiceFile ? `/uploads/${invoiceFile.filename}` : null;
  const boxPhotoUrl = boxFile ? `/uploads/${boxFile.filename}` : null;
  const nextBoxStatus = rows[0].box_verification_status === 'approved' ? 'approved' : 'pending';

  const { rows: updated } = await pool.query(
    `UPDATE listings
     SET invoice_pdf_url = COALESCE($1, invoice_pdf_url),
         box_photo_url = COALESCE($2, box_photo_url),
         box_verification_status = $3,
         status = CASE WHEN $3 = 'pending' THEN 'pending_box_verification' ELSE status END,
         updated_at = NOW()
     WHERE id = $4 RETURNING *`,
    [invoicePdfUrl, boxPhotoUrl, nextBoxStatus, req.params.id]
  );

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, { id: req.params.id, box_verification_status: nextBoxStatus });
  }
  res.json({
    message: 'Invoice PDF & proof uploaded; awaiting admin verification',
    invoice_pdf_url: invoicePdfUrl || updated[0]?.invoice_pdf_url || null,
    box_photo_url: boxPhotoUrl || updated[0]?.box_photo_url || null,
    listing: updated[0] || null,
  });
}

async function publishListing(req, res) {
  const { rows } = await pool.query('SELECT * FROM listings WHERE id = $1 AND lender_id = $2', [req.params.id, req.user.id]);
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  const listing = rows[0];

  const check = canPublishListing(listing);
  if (!check.allowed) return res.status(409).json({ error: check.reasons });

  const { rows: updated } = await pool.query(
    `UPDATE listings SET status = 'active', updated_at = NOW() WHERE id = $1 RETURNING *`,
    [req.params.id]
  );
  res.json(updated[0]);
}

async function deactivateListing(req, res) {
  const { rows } = await pool.query(
    `UPDATE listings SET status = 'inactive', updated_at = NOW() WHERE id = $1 AND lender_id = $2 RETURNING *`,
    [req.params.id, req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found or not owner' });
  res.json(rows[0]);
}

async function calculateRentPreview(req, res) {
  const { purchase_date, base_monthly_rent } = req.body;
  if (!purchase_date || !base_monthly_rent) return res.status(400).json({ error: 'purchase_date and base_monthly_rent required' });
  const result = calculateRent(purchase_date, base_monthly_rent);
  res.json(result);
}

module.exports = {
  createListing, bulkCreateListings, listListings, getListing, updateListing,
  uploadBoxVerification, uploadInvoiceProof, publishListing, deactivateListing,
  calculateRentPreview, listingValidation,
};
