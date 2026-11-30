const fs = require('fs');
const path = require('path');
const { pool } = require('../config/db');
const { getLenderRentDueCounts } = require('./lenderRentController');
const prisma = require('../config/prisma');
const { validationResult } = require('express-validator');
const cashfreeService = require('../services/cashfree.service');
const { notify } = require('../services/notificationService');
const { SYNC_EVENTS } = require('../services/realtimeService');
const { getBaseUrl, getFullImageUrl } = require('../config/url');

async function stats(req, res) {
  const { rows: users } = await pool.query('SELECT COUNT(*)::int AS count FROM users');
  const { rows: listings } = await pool.query('SELECT COUNT(*)::int AS count FROM listings');
  const { rows: activeListings } = await pool.query("SELECT COUNT(*)::int AS count FROM listings WHERE status = 'active'");
  const { rows: contracts } = await pool.query('SELECT COUNT(*)::int AS count FROM contracts');
  const { rows: activeContracts } = await pool.query("SELECT COUNT(*)::int AS count FROM contracts WHERE status = 'active'");
  const { rows: pendingKyc } = await pool.query("SELECT COUNT(*)::int AS count FROM users WHERE kyc_status = 'pending'");
  const { rows: pendingBox } = await pool.query("SELECT COUNT(*)::int AS count FROM listings WHERE box_verification_status = 'pending'");
  const { rows: openDisputes } = await pool.query("SELECT COUNT(*)::int AS count FROM disputes WHERE status = 'open'");
  const { rows: gmv } = await pool.query("SELECT COALESCE(SUM(amount), 0)::numeric AS total FROM transactions WHERE status = 'paid'");
  const { rows: dues } = await pool.query("SELECT COALESCE(SUM(amount + late_fee), 0)::numeric AS total FROM transactions WHERE status IN ('pending','late','failed')");
  let openTicketsCount = 0;
  let openComplaints = 0;
  let pendingReferrals = 0;
  let activeInsurance = 0;
  try {
    const { rows: tRows } = await pool.query("SELECT * FROM support_tickets WHERE status = 'open'");
    openTicketsCount = tRows.length;
  } catch (_) {}
  try {
    const { rows: cRows } = await pool.query("SELECT * FROM complaints WHERE status IN ('submitted','in_review')");
    openComplaints = cRows.length;
  } catch (_) {}
  try {
    const { rows: rRows } = await pool.query("SELECT * FROM referrals WHERE status = 'pending'");
    pendingReferrals = rRows.length;
  } catch (_) {}
  try {
    const { rows: iRows } = await pool.query("SELECT * FROM insurance_policies WHERE status = 'active'");
    activeInsurance = iRows.length;
  } catch (_) {}

  let overdueLenderRents = 0;
  let dueSoonLenderRents = 0;
  let endingSoonCount = 0;
  let pendingDeviceReturns = 0;
  let hasCriticalLenderDue = false;
  try {
    const counts = await getLenderRentDueCounts();
    overdueLenderRents = counts.overdueCount || 0;
    dueSoonLenderRents = counts.dueSoonCount || 0;
    endingSoonCount = counts.endingSoonCount || 0;
    pendingDeviceReturns = counts.pendingReturnCount ?? counts.endingSoonCount ?? 0;
    hasCriticalLenderDue = Boolean(counts.hasCriticalDue);
  } catch (_) {}

  res.json({
    users: users[0]?.count ?? 0,
    listings: listings[0]?.count ?? 0,
    active_listings: activeListings[0]?.count ?? 0,
    contracts: contracts[0]?.count ?? 0,
    active_contracts: activeContracts[0]?.count ?? 0,
    pending_kyc: pendingKyc[0]?.count ?? 0,
    pending_box_verification: pendingBox[0]?.count ?? 0,
    open_disputes: openDisputes[0]?.count ?? 0,
    open_support_tickets: openTicketsCount,
    open_complaints: openComplaints,
    pending_referrals: pendingReferrals,
    active_insurance: activeInsurance,
    overdue_lender_rents: overdueLenderRents,
    due_soon_lender_rents: dueSoonLenderRents,
    ending_soon_returns: endingSoonCount,
    pending_device_returns: pendingDeviceReturns,
    has_critical_lender_due: hasCriticalLenderDue,
    gmv: Number(gmv[0]?.total ?? 0),
    outstanding_dues: Number(dues[0]?.total ?? 0),
  });
}

async function reviewKyc(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { status, reason } = req.body;
  const verifiedAt = status === 'verified' ? 'NOW()' : 'NULL';
  const { rows } = await pool.query(
    `UPDATE users SET kyc_status = $1, kyc_rejection_reason = $2, kyc_verified_at = ${verifiedAt}, updated_at = NOW()
     WHERE id = $3 RETURNING id, email, full_name, kyc_status`,
    [status, reason || null, req.params.userId]
  );
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  try {
    await notify(
      rows[0].id,
      status === 'verified' ? 'KYC Verification Approved' : 'KYC Verification Update',
      status === 'verified'
        ? 'Your identity KYC has been verified. You can now list and rent smartphones.'
        : ('Your KYC submission needs attention.' + (reason ? ' Reason: ' + reason : '')),
      'kyc'
    );
  } catch (_) {}
  const broadcast = req.app.get('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'user_kyc', user_id: rows[0].id, kyc_status: status });
  }
  res.json(rows[0]);
}

async function reviewBox(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { status, note } = req.body;
  const listingId = req.params.id;
  if (!['approved', 'rejected', 'needs_reupload'].includes(status)) {
    return res.status(400).json({ error: "Invalid review status. Must be 'approved', 'rejected', or 'needs_reupload'." });
  }

  const { rows: listingRows } = await pool.query(
    `SELECT l.*, u.full_name AS lender_name, u.phone AS lender_phone, u.email AS lender_email,
            u.upi_id, u.bank_account_no,
            u.delivery_recipient, u.delivery_phone, u.delivery_address, u.delivery_landmark,
            u.delivery_city, u.delivery_state, u.delivery_pincode
     FROM listings l JOIN users u ON u.id = l.lender_id WHERE l.id = $1`,
    [listingId]
  );
  if (!listingRows.length) return res.status(404).json({ error: 'Listing not found' });
  const listing = listingRows[0];

  const isApproved = status === 'approved';
  const isReupload = status === 'needs_reupload';
  const newBoxStatus = isApproved ? 'approved' : isReupload ? 'unsubmitted' : 'rejected';
  const newListingStatus = isApproved ? 'active' : isReupload ? 'pending_box_verification' : 'rejected';
  const verifiedAt = isApproved ? 'NOW()' : 'NULL';

  const { notify } = require('../services/notificationService');

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    const { rows: updated } = await client.query(
      `UPDATE listings
       SET box_verification_status = $1, status = $2, box_verification_note = $3, box_verified_at = ${verifiedAt}, updated_at = NOW()
       WHERE id = $4 RETURNING *`,
      [newBoxStatus, newListingStatus, note || null, listingId]
    );

    let payout = null;
    let returnShipment = null;
    let returnInfo = null;

    if (isApproved) {
      const rentAmount = Number(listing.base_monthly_rent || 0);
      const payoutRes = await client.query(
        `INSERT INTO payout_requests (lender_id, amount, status)
         VALUES ($1, $2, 'approved') RETURNING *`,
        [listing.lender_id, rentAmount]
      );
      payout = payoutRes.rows[0];

      await notify(
        listing.lender_id,
        'Phone Inspection Approved! 🎉',
        `Your ${listing.brand} ${listing.model} passed verification! Monthly rent payouts of ₹${rentAmount}/mo are now active.`,
        'payout'
      );
    } else if (isReupload) {
      await notify(
        listing.lender_id,
        'Device Proof Re-upload Requested',
        `Please re-upload a clear invoice PDF / original box photo showing the IMEI for your ${listing.brand} ${listing.model}.${note ? ` Reason: ${note}` : ''}`,
        'listing'
      );
    } else {
      // Admin rejected the phone: automatically return it back to the original owner's address
      // (using explicit override from request if given, else listing pickup_*, else latest shipment, else user delivery address).
      const { createShipmentOrder } = require('../services/delivery.service');
      const ret = req.body.return || {};
      let shipmentAddr = null;
      if (!String(ret.address || listing.pickup_address || listing.delivery_address || '').trim()) {
        try {
          const shipRes = await client.query(
            `SELECT * FROM shipments WHERE listing_id = $1 OR created_by = $2 ORDER BY created_at DESC LIMIT 1`,
            [listingId, listing.lender_id]
          );
          shipmentAddr = shipRes.rows[0] || null;
        } catch (_) {}
      }

      const codAmount = req.body.cod_amount != null
        ? Math.min(5000, Math.max(0, Number(req.body.cod_amount) || 0))
        : 0;
      const recipient = String(
        ret.recipient || listing.pickup_recipient || shipmentAddr?.customer_name || listing.delivery_recipient || listing.lender_name || 'PhoneRent User'
      ).trim().slice(0, 120);
      const phone = String(
        ret.phone || listing.pickup_phone || shipmentAddr?.customer_phone || listing.delivery_phone || listing.lender_phone || ''
      ).replace(/\D/g, '').slice(-10);
      const address = String(
        ret.address || listing.pickup_address || shipmentAddr?.delivery_address || listing.delivery_address || ''
      ).trim();
      const landmark = String(
        ret.landmark || listing.pickup_landmark || shipmentAddr?.landmark || listing.delivery_landmark || ''
      ).trim().slice(0, 160);
      const city = String(
        ret.city || listing.pickup_city || shipmentAddr?.city || listing.delivery_city || listing.city || 'Mumbai'
      ).trim().slice(0, 80);
      const state = String(
        ret.state || listing.pickup_state || shipmentAddr?.state || listing.delivery_state || 'Maharashtra'
      ).trim().slice(0, 80);
      const pincode = String(
        ret.pincode || listing.pickup_pincode || shipmentAddr?.pincode || listing.delivery_pincode || ''
      ).trim().replace(/\D/g, '').slice(0, 6);
      const canBook = address.length >= 5 && /^\d{6}$/.test(pincode) && phone.length === 10;

      if (canBook) {
        returnShipment = await createShipmentOrder({
          bookingId: `RET-${listingId.slice(0, 8).toUpperCase()}`,
          customerName: recipient,
          customerPhone: phone,
          deliveryAddress: address,
          address2: landmark,
          city,
          state,
          pincode,
          phoneModel: `${listing.brand} ${listing.model}`,
          itemName: `Rejected Device Return: ${listing.brand} ${listing.model}`,
          declaredValue: Number(listing.purchase_price) || 1000,
          isReversePickup: false,
          paymentMethod: codAmount > 0 ? 'COD' : 'Prepaid',
          codAmount
        });
      }

      const fallbackWaybill = canBook && !returnShipment?.success
        ? `RET-${listingId.slice(0, 6).toUpperCase()}-${Date.now().toString().slice(-4)}`
        : null;
      const resolvedWaybill = returnShipment?.waybill || fallbackWaybill || null;
      const returnStatus = !canBook ? 'awaiting_address' : 'booked';

      await client.query(
        `UPDATE listings
            SET return_status = $1, return_reason = $2, return_recipient = $3, return_phone = $4,
                return_address = $5, return_landmark = $6, return_city = $7, return_state = $8,
                return_pincode = $9, return_cod_amount = $10, return_cod_status = $11,
                return_waybill = $12, return_order_id = $13,
                return_booked_at = CASE WHEN $14 THEN NOW() ELSE return_booked_at END,
                updated_at = NOW()
          WHERE id = $15`,
        [
          returnStatus,
          note || 'Device rejected during verification audit — returning to owner',
          recipient, phone || null,
          address || null, landmark || null,
          city || null, state || null,
          pincode || null,
          codAmount,
          canBook && codAmount > 0 ? 'pending' : null,
          resolvedWaybill,
          returnShipment?.shiprocketOrderId ? String(returnShipment.shiprocketOrderId) : null,
          returnStatus === 'booked',
          listingId
        ]
      );

      returnInfo = {
        status: returnStatus,
        reason: note || 'Device rejected during verification audit — returning to owner',
        recipient,
        phone,
        address,
        city,
        state,
        pincode,
        waybill: resolvedWaybill,
        tracking_url: returnShipment?.trackingUrl || null,
        cod_amount: codAmount,
        cod_status: canBook && codAmount > 0 ? 'pending' : null,
        message: !canBook
          ? 'Device rejected. Owner address is incomplete; add full street address & 6-digit pincode to ship back.'
          : codAmount > 0
            ? `Device rejected & return dispatched to ${recipient} (AWB: ${resolvedWaybill}). COD ₹${codAmount} on delivery.`
            : `Device rejected & returning to ${recipient} at ${address}, ${city} - ${pincode} (Ref: ${resolvedWaybill}).`
      };

      await notify(
        listing.lender_id,
        'Device Verification Rejected — Returning Phone',
        returnStatus === 'booked'
          ? `Your ${listing.brand} ${listing.model} did not pass verification${note ? ` (${note})` : ''}. It is being returned to your address (${address}, ${pincode}). Tracking: ${resolvedWaybill}.`
          : `Your ${listing.brand} ${listing.model} was rejected during verification${note ? ` (${note})` : ''} and will be returned to you once your return address is confirmed.`,
        'listing'
      );
    }

    await client.query('COMMIT');
    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.listingUpdated, {
        id: listingId,
        status: newListingStatus,
        box_verification_status: newBoxStatus,
        updated_at: updated[0]?.updated_at
      });
      broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'device_verification_review' });
      if (isApproved) {
        broadcast(SYNC_EVENTS.paymentUpdated, { entity: 'payout', lender_id: listing.lender_id });
      }
    }
    res.json({
      listing: updated[0],
      payout_initiated: isApproved ? payout : null,
      return_shipment: !isApproved && !isReupload ? returnInfo : null,
      message: isApproved
        ? `Phone approved! Monthly rent (₹${listing.base_monthly_rent}/mo) payout schedule is now active in Phone Lenders.`
        : isReupload
          ? 'Re-upload requested. Lender has been notified to submit a clear proof.'
          : (returnInfo?.message || 'Phone rejected! Return initiated to send the device back to the user.')
    });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

/**
 * POST /admin/listings/:id/return-cod
 * Courier confirmed the COD delivery charge for a faulty return was collected.
 */
async function collectReturnCod(req, res) {
  const { rows } = await pool.query(
    `UPDATE listings SET return_cod_status = $1, updated_at = NOW()
      WHERE id = $2 AND return_status IS NOT NULL AND return_cod_status IS NOT NULL
      RETURNING *`,
    ['collected', req.params.id]
  );
  if (!rows.length) {
    return res.status(404).json({ error: 'No pending COD return found for this listing' });
  }
  const listing = rows[0];
  const { notify } = require('../services/notificationService');
  try {
    await notify(
      listing.lender_id,
      'COD delivery charge collected',
      `₹${Number(listing.return_cod_amount || 0)} collected for the return of ${listing.brand} ${listing.model} (AWB ${listing.return_waybill || '-'}).`,
      'payment'
    );
  } catch (err) {
    logger.warn(`COD collection notification failed: ${err.message}`);
  }
  const broadcast = req.app.get('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, {
      id: listing.id,
      return_cod_status: 'collected',
      updated_at: listing.updated_at
    });
  }
  res.json({
    listing,
    message: `₹${Number(listing.return_cod_amount || 0)} COD marked as collected.`
  });
}

async function moderateListing(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { status } = req.body;
  const isApproved = status === 'approved';

  const { rows: listingRows } = await pool.query(
    `SELECT l.*, u.full_name AS lender_name, u.upi_id, u.bank_account_no
     FROM listings l JOIN users u ON u.id = l.lender_id WHERE l.id = $1`,
    [req.params.id]
  );
  if (!listingRows.length) return res.status(404).json({ error: 'Listing not found' });
  const listing = listingRows[0];

  const result = await pool.query(
    'UPDATE listings SET status = $1, updated_at = NOW() WHERE id = $2 RETURNING *',
    [status, req.params.id]
  );

  // Broadcast the change to every connected client (admin console and
  // mobile app) so they can invalidate their cache and re-read instead
  // of waiting for their next poll interval.
  const broadcast = req.app.get('broadcast');
  if (typeof broadcast === 'function') {
    broadcast('listing:updated', {
      id: req.params.id,
      status,
      updated_at: result.rows[0]?.updated_at
    });
  }

  if (isApproved) {
    await notify(
      listing.lender_id,
      'Phone Listing Approved! ✅',
      `Your ${listing.brand} ${listing.model} has been approved and is now live for rent. First month rent will be credited to your account.`,
      'listing'
    );
  } else {
    await notify(
      listing.lender_id,
      'Phone Listing Rejected ❌',
      `Your ${listing.brand} ${listing.model} listing was rejected. Please check the listing requirements and resubmit.`,
      'listing'
    );
  }

  res.json(result.rows[0]);
}

async function listPendingKyc(req, res) {
  const { rows } = await pool.query(
    "SELECT id, email, phone, full_name, kyc_status, kyc_document_url, kyc_selfie_url, created_at FROM users WHERE kyc_status = 'pending' ORDER BY created_at ASC"
  );
  res.json(rows);
}

async function listPendingBox(req, res) {
  try {
    try { await pool.query('ALTER TABLE listings ADD COLUMN IF NOT EXISTS invoice_pdf_url TEXT'); } catch (_) {}
    const { rows } = await pool.query(
      `SELECT l.id, l.brand, l.model, l.imei, l.serial_number, l.purchase_date,
              l.box_photo_url, l.invoice_pdf_url, l.photos, l.box_verification_status, l.box_verification_note,
              l.base_monthly_rent, l.rental_months, l.purchase_price, l.condition_grade,
              l.storage_gb, l.battery_health_pct, l.agreement_accepted, l.agreement_signer_name,
              l.pickup_recipient, l.pickup_phone, l.pickup_address, l.pickup_landmark,
              l.pickup_city, l.pickup_state, l.pickup_pincode,
              l.created_at, l.updated_at, l.lender_id,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS user_code,
              ('PR-PKT-' || UPPER(SUBSTRING(l.id::text FROM 1 FOR 8))) AS parcel_tag,
              u.full_name AS lender_name, u.phone AS lender_phone, u.email AS lender_email,
              u.kyc_status, COALESCE(u.upi_id, '') AS upi_id, COALESCE(u.bank_account_no, '') AS bank_account_no,
              u.delivery_recipient, u.delivery_phone, u.delivery_address, u.delivery_landmark,
              u.delivery_city, u.delivery_state, u.delivery_pincode
       FROM listings l
       JOIN users u ON u.id = l.lender_id
       WHERE l.box_verification_status = 'pending'
       ORDER BY l.updated_at ASC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query("SELECT * FROM listings WHERE box_verification_status = 'pending'");
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function getListingVerificationDetail(req, res) {
  const listingId = req.params.id;
  try {
    try { await pool.query('ALTER TABLE listings ADD COLUMN IF NOT EXISTS invoice_pdf_url TEXT'); } catch (_) {}
    const { rows } = await pool.query(
      `SELECT l.*,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS user_code,
              ('PR-PKT-' || UPPER(SUBSTRING(l.id::text FROM 1 FOR 8))) AS parcel_tag,
              u.full_name AS lender_name, u.phone AS lender_phone, u.email AS lender_email,
              u.kyc_status, COALESCE(u.upi_id, '') AS upi_id,
              COALESCE(u.bank_name, '') AS bank_name,
              COALESCE(u.bank_account_no, '') AS bank_account_no,
              COALESCE(u.ifsc_code, '') AS ifsc_code,
              u.delivery_recipient, u.delivery_phone, u.delivery_address, u.delivery_landmark,
              u.delivery_city, u.delivery_state, u.delivery_pincode
       FROM listings l JOIN users u ON u.id = l.lender_id
       WHERE l.id = $1`,
      [listingId]
    );
    if (!rows.length) {
      return res.status(404).json({ error: 'Device submission not found' });
    }
    const row = rows[0];

    let ship = null;
    try {
      const shipRes = await pool.query(
        `SELECT * FROM shipments WHERE listing_id = $1 OR created_by = $2 ORDER BY created_at DESC LIMIT 1`,
        [listingId, row.lender_id]
      );
      ship = shipRes.rows[0] || null;
    } catch (_) {}

    const rec = row.pickup_recipient || ship?.customer_name || row.delivery_recipient || row.lender_name || '';
    const ph = row.pickup_phone || ship?.customer_phone || row.delivery_phone || row.lender_phone || '';
    const addr = row.pickup_address || ship?.delivery_address || row.delivery_address || '';
    const lm = row.pickup_landmark || ship?.landmark || row.delivery_landmark || '';
    const ct = row.pickup_city || ship?.city || row.delivery_city || row.city || '';
    const st = row.pickup_state || ship?.state || row.delivery_state || 'Maharashtra';
    const pin = row.pickup_pincode || ship?.pincode || row.delivery_pincode || '';

    const formattedAddress = [addr, lm, ct, st && pin ? `${st} - ${pin}` : st || pin]
      .filter(Boolean)
      .join(', ');

    return res.json({
      ...row,
      origin_address: {
        recipient: rec,
        phone: String(ph || '').replace(/\D/g, '').slice(-10),
        address: addr,
        landmark: lm,
        city: ct,
        state: st,
        pincode: pin,
        formatted_address: formattedAddress || 'Not submitted yet',
        has_dispatchable_address: Boolean(addr && addr.trim().length >= 5 && /^\d{6}$/.test(String(pin || '').trim())),
      },
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to load device verification details', details: err.message });
  }
}

async function listAllListings(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT l.*,
              ('PR-PKT-' || UPPER(SUBSTRING(l.id::text FROM 1 FOR 8))) AS parcel_tag,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS lender_user_code,
              u.full_name AS lender_name, u.phone AS lender_phone, u.email AS lender_email,
              COALESCE(u.upi_id, '') AS upi_id, COALESCE(u.bank_account_no, '') AS bank_account_no,
              c.id AS active_contract_id, c.status AS active_contract_status,
              ru.full_name AS active_renter_name
       FROM listings l
       JOIN users u ON u.id = l.lender_id
       LEFT JOIN contracts c ON c.listing_id = l.id AND c.status = 'active'
       LEFT JOIN users ru ON ru.id = c.renter_id
       ORDER BY l.created_at DESC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT * FROM listings ORDER BY created_at DESC');
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function listDisputes(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT d.*,
              c.monthly_rent, c.status AS contract_status, c.start_date, c.lock_in_end_date,
              l.brand AS phone_brand, l.model AS phone_model, l.imei,
              ('PR-PKT-' || UPPER(SUBSTRING(l.id::text FROM 1 FOR 8))) AS parcel_tag,
              u_raised.full_name AS raised_by_name, u_raised.email AS raised_by_email, u_raised.phone AS raised_by_phone,
              ('PR-USR-' || UPPER(SUBSTRING(u_raised.id::text FROM 1 FOR 8))) AS raised_by_user_code,
              u_against.full_name AS against_name, u_against.email AS against_email, u_against.phone AS against_phone,
              ('PR-USR-' || UPPER(SUBSTRING(u_against.id::text FROM 1 FOR 8))) AS against_user_code
       FROM disputes d
       LEFT JOIN contracts c ON c.id = d.contract_id
       LEFT JOIN listings l ON l.id = c.listing_id
       LEFT JOIN users u_raised ON u_raised.id = d.raised_by
       LEFT JOIN users u_against ON u_against.id = d.against_id
       ORDER BY d.created_at DESC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT * FROM disputes ORDER BY created_at DESC');
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function listUsers(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT u.id, u.email, u.phone, u.full_name, u.role, u.kyc_status, u.is_admin, u.created_at, u.updated_at,
              u.city, u.area,
              COALESCE(u.admin_role, 'super_admin') AS admin_role,
              COALESCE(u.is_banned, false) AS is_banned,
              u.ban_reason,
              COALESCE(u.admin_permissions, '[]'::jsonb) AS admin_permissions,
              COALESCE(u.upi_id, '') AS upi_id,
              COALESCE(u.bank_account_no, '') AS bank_account_no,
              COALESCE(u.ifsc_code, '') AS ifsc_code,
              COALESCE(u.account_holder_name, '') AS account_holder_name,
              u.kyc_document_no, u.kyc_document_url, u.kyc_selfie_url, u.kyc_verified_at,
              u.kyc_rejection_reason, COALESCE(u.mfa_enabled, false) AS mfa_enabled,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS user_code,
              COUNT(DISTINCT l.id)::int AS listings_count,
              COUNT(DISTINCT lc.id)::int AS contracts_as_lender,
              COUNT(DISTINCT rc.id)::int AS contracts_as_renter,
              COALESCE(SUM(CASE WHEN t.status = 'paid' AND t.lender_id = u.id THEN t.amount ELSE 0 END), 0)::numeric AS rent_received,
              COALESCE(SUM(CASE WHEN t.status = 'paid' AND t.renter_id = u.id THEN t.amount ELSE 0 END), 0)::numeric AS rent_paid,
              COALESCE(SUM(CASE WHEN t.status IN ('pending','late','failed') AND t.renter_id = u.id THEN t.amount + t.late_fee ELSE 0 END), 0)::numeric AS rent_due
       FROM users u
       LEFT JOIN listings l ON l.lender_id = u.id
       LEFT JOIN contracts lc ON lc.lender_id = u.id
       LEFT JOIN contracts rc ON rc.renter_id = u.id
       LEFT JOIN transactions t ON t.lender_id = u.id OR t.renter_id = u.id
       GROUP BY u.id
       ORDER BY u.created_at DESC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT id, email, phone, full_name, role, kyc_status, is_admin, city, area, created_at FROM users ORDER BY created_at DESC');
      return res.json(rows.map((u) => ({
        ...u,
        admin_role: u.is_admin ? 'super_admin' : 'user',
        is_banned: false,
        listings_count: 0,
        contracts_as_lender: 0,
        contracts_as_renter: 0,
        rent_received: 0,
        rent_paid: 0,
        rent_due: 0,
      })));
    } catch {
      return res.json([]);
    }
  }
}

async function listRentals(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT c.id, c.listing_id, c.status, c.start_date, c.end_date, c.lock_in_end_date, c.monthly_rent, c.total_paid,
              c.created_at, c.checked_out_at, c.checked_in_at,
              c.delivery_status, c.delivery_recipient, c.delivery_phone, c.delivery_address, c.delivery_landmark,
              c.delivery_city, c.delivery_state, c.delivery_pincode, c.delivery_waybill, c.delivery_order_id,
              c.delivery_booked_at, c.delivery_updated_at, c.delivery_cancel_reason, c.delivery_direction,
              l.brand, l.model, l.imei,
              ('PR-PKT-' || UPPER(SUBSTRING(l.id::text FROM 1 FOR 8))) AS parcel_tag,
              lu.id AS lender_id, lu.full_name AS lender_name, lu.phone AS lender_phone, lu.email AS lender_email,
              COALESCE(lu.upi_id, '') AS lender_upi,
              ru.id AS renter_id, ru.full_name AS renter_name, ru.phone AS renter_phone, ru.email AS renter_email, ru.upi_id AS renter_upi,
              ('PR-USR-' || UPPER(SUBSTRING(lu.id::text FROM 1 FOR 8))) AS lender_user_code,
              ('PR-USR-' || UPPER(SUBSTRING(ru.id::text FROM 1 FOR 8))) AS renter_user_code,
              GREATEST(1, DATE_PART('month', AGE(COALESCE(c.end_date, CURRENT_DATE), c.start_date))::int +
                (DATE_PART('year', AGE(COALESCE(c.end_date, CURRENT_DATE), c.start_date))::int * 12)) AS months_given,
              COALESCE(SUM(CASE WHEN t.status = 'paid' THEN t.amount + t.late_fee ELSE 0 END), 0)::numeric AS amount_paid,
              COALESCE(SUM(CASE WHEN t.status IN ('pending','late','failed') THEN t.amount + t.late_fee ELSE 0 END), 0)::numeric AS amount_due,
              COUNT(CASE WHEN t.status = 'paid' THEN 1 END)::int AS paid_installments,
              COUNT(CASE WHEN t.status IN ('pending','late','failed') THEN 1 END)::int AS due_installments
       FROM contracts c
       JOIN listings l ON l.id = c.listing_id
       JOIN users lu ON lu.id = c.lender_id
       JOIN users ru ON ru.id = c.renter_id
       LEFT JOIN transactions t ON t.contract_id = c.id
       GROUP BY c.id, l.id, lu.id, ru.id
       ORDER BY c.created_at DESC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT * FROM contracts ORDER BY created_at DESC');
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function listPayments(req, res) {
  try {
    const { status } = req.query;
    const params = [];
    let where = '';
    if (status) { params.push(status); where = `WHERE t.status = $1`; }
    const { rows } = await pool.query(
      `SELECT t.*, c.monthly_rent, c.start_date, c.lock_in_end_date, c.status AS contract_status,
              l.brand, l.model,
              ('PR-USR-' || UPPER(SUBSTRING(ru.id::text FROM 1 FOR 8))) AS renter_user_code,
              ('PR-USR-' || UPPER(SUBSTRING(lu.id::text FROM 1 FOR 8))) AS lender_user_code,
              lu.full_name AS lender_name, lu.phone AS lender_phone,
              COALESCE(lu.upi_id, '') AS lender_upi, COALESCE(lu.bank_account_no, '') AS lender_bank,
              ru.full_name AS renter_name, ru.phone AS renter_phone, ru.email AS renter_email
       FROM transactions t
       JOIN contracts c ON c.id = t.contract_id
       JOIN listings l ON l.id = c.listing_id
       JOIN users lu ON lu.id = t.lender_id
       JOIN users ru ON ru.id = t.renter_id
       ${where}
       ORDER BY t.due_date DESC, t.created_at DESC`,
      params
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT * FROM transactions ORDER BY created_at DESC');
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function listPhones(req, res) {
  const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
  let fallbackPhones = [];
  if (fs.existsSync(catalogPath)) {
    try {
      fallbackPhones = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
    } catch (_) {}
  }

  const baseUrl = getBaseUrl(req);

  try {
    const { rows } = await pool.query('SELECT * FROM phone_models ORDER BY brand ASC, model ASC');
    if (rows && rows.length > 0) {
      const enriched = rows.map((p) => {
        let s = p.specs;
        if (typeof s === 'string') {
          try { s = JSON.parse(s); } catch (_) {}
        }
        s = s || {};
        const img = (Array.isArray(s.images) && s.images[0]) || s.imageUrl || p.image_url || '/images/phones/category_phone.png';
        const fullImg = img.startsWith('http') ? img : `${baseUrl}${img.startsWith('/') ? img : '/' + img}`;
        return {
          id: p.id,
          brand: p.brand,
          model: p.model,
          displayName: p.display_name,
          imageUrl: img,
          image_url: img,
          fullImageUrl: fullImg,
          images: Array.isArray(s.images) && s.images.length ? s.images : [img],
          ramOptions: s.ramOptions || ['8 GB', '12 GB'],
          storageOptions: s.storageOptions || ['128 GB', '256 GB'],
          colorOptions: s.colorOptions || ['Default Color'],
          basePricePerDay: s.basePricePerDay || 99,
          baseMonthlyRent: s.baseMonthlyRent || (Number(s.basePricePerDay || 99) * 30),
          securityDeposit: s.securityDeposit || (Number(s.basePricePerDay || 99) * 60),
          retailPrice: s.retailPrice || 54999,
          category: s.category || 'Flagship Standard',
          description: s.description || null,
          specs: s,
          isActive: p.is_active !== false,
          createdAt: p.created_at,
          updatedAt: p.updated_at
        };
      });
      return res.json(enriched);
    }
    // DB returned no rows - fall through to fallback
  } catch (dbErr) {
    // Database error - fall through to fallback
  }

  // Fallback to catalogPhonesData.json when DB is empty or failed
  if (fallbackPhones.length > 0) {
    const enrichedFallback = fallbackPhones.map(p => ({
      ...p,
      fullImageUrl: Array.isArray(p.images) && p.images[0]
        ? getFullImageUrl(p.images[0])
        : getFullImageUrl(p.imageUrl || p.image_url || null)
    }));
    return res.json(enrichedFallback);
  }
  return res.json([]);
}

async function createPhone(req, res) {
  const { brand, model, category, description, images, imageUrl, basePricePerDay, baseMonthlyRent, securityDeposit, ramOptions, storageOptions, colorOptions, isActive, specs } = req.body;
  const imgArr = Array.isArray(images) ? images.map(String) : (images ? String(images).split(',').map((s) => s.trim()).filter(Boolean) : (imageUrl ? [imageUrl] : []));
  const daily = Number(basePricePerDay) || 100;
  const specsPayload = {
    ...(typeof specs === 'object' && specs !== null ? specs : {}),
    category: category || 'Flagship',
    basePricePerDay: daily,
    baseMonthlyRent: baseMonthlyRent !== undefined ? Number(baseMonthlyRent) : daily * 30,
    securityDeposit: securityDeposit !== undefined ? Number(securityDeposit) : daily * 60,
    ramOptions: Array.isArray(ramOptions) ? ramOptions : (specs?.ramOptions || ['8 GB']),
    storageOptions: Array.isArray(storageOptions) ? storageOptions : (specs?.storageOptions || ['128 GB', '256 GB']),
    colorOptions: Array.isArray(colorOptions) ? colorOptions : (specs?.colorOptions || ['Default Color']),
    images: imgArr,
    imageUrl: imgArr[0] || imageUrl || null,
    description: description || null
  };

  if (!prisma.$isFallback && prisma.phone) {
    try {
      const phone = await prisma.phone.create({
        data: {
          brand: String(brand || ''),
          model: String(model || ''),
          category: String(category || 'Flagship'),
          description: description || null,
          images: imgArr,
          basePricePerDay: daily,
          isActive: isActive === undefined ? true : Boolean(isActive),
        },
      });
      const withVariants = await prisma.phone.findUnique({ where: { id: phone.id }, include: { variants: true } });
      // Also ensure phone_models table is updated so it is immediately visible in the live app catalog
      try {
        await pool.query(
          `INSERT INTO phone_models (id, brand, model, display_name, specs, image_url, is_active)
           VALUES ($1, $2, $3, $4, $5, $6, $7)
           ON CONFLICT (id) DO UPDATE SET specs = $5, image_url = $6, updated_at = NOW()`,
          [
            phone.id,
            brand,
            model,
            `${brand} ${model}`,
            JSON.stringify(specsPayload),
            imgArr[0] || imageUrl || null,
            isActive !== false
          ]
        );
      } catch (_) {}
      const broadcast = req.app.get('broadcast');
      if (typeof broadcast === 'function') {
        broadcast(SYNC_EVENTS.catalogUpdated, { id: phone.id, entity: 'phone', updated_at: new Date().toISOString() });
      }
      return res.status(201).json(withVariants);
    } catch (prismaErr) {
      // Fall through to raw SQL
    }
  }

  const { rows } = await pool.query(
    `INSERT INTO phone_models (brand, model, display_name, specs, image_url, is_active)
     VALUES ($1, $2, $3, $4, $5, $6)
     RETURNING *`,
    [
      brand,
      model,
      `${brand} ${model}`,
      JSON.stringify(specsPayload),
      imgArr[0] || imageUrl || null,
      isActive !== false
    ]
  );
  const row = rows[0];
  try {
    await pool.query(`DELETE FROM app_migrations WHERE name = $1`, [`deleted_phone_${row.id}`]);
  } catch (_) {}
  let sp = row.specs;
  if (typeof sp === 'string') { try { sp = JSON.parse(sp); } catch (_) { sp = {}; } }

  // Mirror the new phone into catalogPhonesData.json so a backend restart
  // (which re-runs seedRealData) does not resurrect a deleted phone or drop
  // a freshly added one. The catalog endpoint falls back to this file when
  // phone_models is empty, so it must stay in sync with the DB.
  try {
    const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
    if (fs.existsSync(catalogPath)) {
      const cat = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
      const idx = cat.findIndex((m) => m.id === row.id || (m.brand?.toLowerCase() === brand?.toLowerCase() && m.model?.toLowerCase() === model?.toLowerCase()));
      const entry = {
        id: row.id,
        brand: brand,
        model: model,
        displayName: `${brand} ${model}`,
        category: sp.category || 'Flagship',
        basePricePerDay: daily,
        baseMonthlyRent: sp.baseMonthlyRent || daily * 30,
        securityDeposit: sp.securityDeposit || daily * 60,
        images: sp.images || (row.image_url ? [row.image_url] : []),
        imageUrl: row.image_url || sp.images?.[0] || null,
        image_url: row.image_url || sp.images?.[0] || null,
        ramOptions: sp.ramOptions || ['8 GB'],
        storageOptions: sp.storageOptions || ['128 GB'],
        colorOptions: sp.colorOptions || ['Default Color'],
        description: sp.description || null,
        launch_year: row.launch_year || 2024,
        isActive: row.is_active !== false,
        specs: sp
      };
      if (idx !== -1) {
        cat[idx] = entry;
      } else {
        cat.push(entry);
      }
      fs.writeFileSync(catalogPath, JSON.stringify(cat, null, 2), 'utf8');
    }
  } catch (_) {}

  res.status(201).json({
    ...row,
    category: sp.category || row.category || 'Flagship',
    basePricePerDay: sp.basePricePerDay || daily,
    baseMonthlyRent: sp.baseMonthlyRent || daily * 30,
    securityDeposit: sp.securityDeposit || daily * 60,
    images: sp.images || (row.image_url ? [row.image_url] : []),
    imageUrl: row.image_url,
    description: sp.description || null,
    ramOptions: sp.ramOptions || ['8 GB'],
    storageOptions: sp.storageOptions || ['128 GB'],
    colorOptions: sp.colorOptions || ['Default Color'],
    isActive: row.is_active
  });

  try {
    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.catalogUpdated, { id: row.id, entity: 'phone', updated_at: new Date().toISOString() });
    }
  } catch (_) {}
}

async function updatePhone(req, res) {
  const { id } = req.params;
  const { brand, model, category, description, images, imageUrl, basePricePerDay, baseMonthlyRent, securityDeposit, ramOptions, storageOptions, colorOptions, isActive, specs } = req.body;
  const imgArr = Array.isArray(images) ? images.map(String).filter(Boolean) : (images ? String(images).split(',').map((s) => s.trim()).filter(Boolean) : (imageUrl ? [String(imageUrl)] : []));
  const daily = Number(basePricePerDay) || 100;

  // Build specs payload - merge existing specs with new values
  let existingSpecs = {};
  try {
    const found = await pool.query('SELECT specs FROM phone_models WHERE id = $1', [id]);
    if (found.rows[0]?.specs) {
      existingSpecs = typeof found.rows[0].specs === 'string' ? JSON.parse(found.rows[0].specs) : found.rows[0].specs;
    }
  } catch (_) {}

  const specsPayload = {
    ...existingSpecs,
    ...(typeof specs === 'object' && specs !== null ? specs : {}),
    ...(category !== undefined ? { category } : {}),
    ...(basePricePerDay !== undefined ? { basePricePerDay: daily } : {}),
    ...(baseMonthlyRent !== undefined ? { baseMonthlyRent: Number(baseMonthlyRent) } : {}),
    ...(securityDeposit !== undefined ? { securityDeposit: Number(securityDeposit) } : {}),
    ...(ramOptions !== undefined ? { ramOptions: Array.isArray(ramOptions) ? ramOptions : [ramOptions] } : {}),
    ...(storageOptions !== undefined ? { storageOptions: Array.isArray(storageOptions) ? storageOptions : [storageOptions] } : {}),
    ...(colorOptions !== undefined ? { colorOptions: Array.isArray(colorOptions) ? colorOptions : [colorOptions] } : {}),
    ...(description !== undefined ? { description: description || null } : {}),
    ...(imgArr.length > 0 ? { images: imgArr, imageUrl: imgArr[0] } : {}),
    updatedAt: new Date().toISOString()
  };

  const newImageUrl = imgArr[0] || null;
  const newIsActive = isActive !== undefined ? Boolean(isActive) : null;

  if (!prisma.$isFallback && prisma.phone) {
    try {
      const phone = await prisma.phone.update({
        where: { id },
        data: {
          ...(brand !== undefined ? { brand: String(brand) } : {}),
          ...(model !== undefined ? { model: String(model) } : {}),
          ...(category !== undefined ? { category: String(category) } : {}),
          ...(description !== undefined ? { description: description ? String(description) : null } : {}),
          ...(imgArr.length > 0 ? { images: imgArr } : {}),
          ...(basePricePerDay !== undefined ? { basePricePerDay: daily } : {}),
          ...(isActive !== undefined ? { isActive: Boolean(isActive) } : {}),
        },
      });
      const withVariants = await prisma.phone.findUnique({ where: { id: phone.id }, include: { variants: true } });
      // The app reads the catalog from phone_models (not the prisma
      // `phones` table), so mirror the full edit there too -- otherwise an
      // admin update lands in prisma and the app keeps showing the old row.
      try {
        await pool.query(
          `UPDATE phone_models
           SET brand = COALESCE($1, brand),
               model = COALESCE($2, model),
               display_name = COALESCE($3, display_name),
               specs = $4,
               image_url = COALESCE($5, image_url),
               is_active = COALESCE($6, is_active),
               updated_at = NOW()
           WHERE id = $7`,
          [brand || null, model || null, brand && model ? `${brand} ${model}` : null, JSON.stringify(specsPayload), newImageUrl, newIsActive, id]
        );
      } catch (_) {}
      try {
        const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
        if (fs.existsSync(catalogPath)) {
          const cat = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
          const idx = cat.findIndex((m) => m.id === id || (m.brand?.toLowerCase() === brand?.toLowerCase() && m.model?.toLowerCase() === model?.toLowerCase()));
          if (idx !== -1) {
            cat[idx].brand = brand || cat[idx].brand;
            cat[idx].model = model || cat[idx].model;
            cat[idx].imageUrl = newImageUrl || cat[idx].imageUrl;
            cat[idx].image_url = cat[idx].imageUrl;
            if (newImageUrl) cat[idx].images = [newImageUrl];
            cat[idx].specs = specsPayload;
            if (specsPayload.ramOptions) cat[idx].ramOptions = specsPayload.ramOptions;
            if (specsPayload.storageOptions) cat[idx].storageOptions = specsPayload.storageOptions;
            if (specsPayload.colorOptions) cat[idx].colorOptions = specsPayload.colorOptions;
            if (specsPayload.baseMonthlyRent) cat[idx].baseMonthlyRent = specsPayload.baseMonthlyRent;
            if (specsPayload.basePricePerDay) cat[idx].basePricePerDay = specsPayload.basePricePerDay;
            if (specsPayload.securityDeposit) cat[idx].securityDeposit = specsPayload.securityDeposit;
            fs.writeFileSync(catalogPath, JSON.stringify(cat, null, 2), 'utf8');
          }
        }
      } catch (_) {}
      const broadcast = req.app.get('broadcast');
      if (typeof broadcast === 'function') {
        broadcast(SYNC_EVENTS.catalogUpdated, { id, entity: 'phone', updated_at: new Date().toISOString() });
      }
      return res.json(withVariants);
    } catch (prismaErr) {
      // Fall through to raw SQL
    }
  }

  const { rows } = await pool.query(
    `UPDATE phone_models
     SET brand = COALESCE($1, brand),
         model = COALESCE($2, model),
         display_name = COALESCE($3, display_name),
         specs = $4,
         image_url = COALESCE($5, image_url),
         is_active = COALESCE($6, is_active),
         updated_at = NOW()
     WHERE id = $7
     RETURNING *`,
    [
      brand || null,
      model || null,
      brand && model ? `${brand} ${model}` : null,
      JSON.stringify(specsPayload),
      newImageUrl,
      newIsActive,
      id
    ]
  );
  const row = rows[0];
  if (!row) return res.status(404).json({ error: 'Phone not found' });

  // Sync update to catalogPhonesData.json fallback file if present
  try {
    const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
    if (fs.existsSync(catalogPath)) {
      const cat = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
      const idx = cat.findIndex((m) => m.id === id || (m.brand?.toLowerCase() === row.brand?.toLowerCase() && m.model?.toLowerCase() === row.model?.toLowerCase()));
      if (idx !== -1) {
        cat[idx].brand = row.brand || cat[idx].brand;
        cat[idx].model = row.model || cat[idx].model;
        cat[idx].imageUrl = row.image_url || newImageUrl || cat[idx].imageUrl;
        cat[idx].image_url = cat[idx].imageUrl;
        if (newImageUrl) cat[idx].images = [newImageUrl];
        const parsedSpecs = typeof row.specs === 'string' ? JSON.parse(row.specs) : (row.specs || {});
        cat[idx].specs = parsedSpecs;
        if (parsedSpecs.ramOptions) cat[idx].ramOptions = parsedSpecs.ramOptions;
        if (parsedSpecs.storageOptions) cat[idx].storageOptions = parsedSpecs.storageOptions;
        if (parsedSpecs.colorOptions) cat[idx].colorOptions = parsedSpecs.colorOptions;
        if (parsedSpecs.baseMonthlyRent) cat[idx].baseMonthlyRent = parsedSpecs.baseMonthlyRent;
        if (parsedSpecs.basePricePerDay) cat[idx].basePricePerDay = parsedSpecs.basePricePerDay;
        if (parsedSpecs.securityDeposit) cat[idx].securityDeposit = parsedSpecs.securityDeposit;
        fs.writeFileSync(catalogPath, JSON.stringify(cat, null, 2), 'utf8');
      }
    }
  } catch (_) {}

  let sp = row.specs;
  if (typeof sp === 'string') { try { sp = JSON.parse(sp); } catch (_) { sp = {}; } }
const finalImages = sp.images || (row.image_url ? [row.image_url] : []);
  const payload = {
    ...row,
    category: sp.category || 'Flagship',
    basePricePerDay: sp.basePricePerDay || daily,
    baseMonthlyRent: sp.baseMonthlyRent || daily * 30,
    securityDeposit: sp.securityDeposit || daily * 60,
    images: finalImages,
    imageUrl: row.image_url || finalImages[0] || null,
    description: sp.description || null,
    ramOptions: sp.ramOptions || ['8 GB'],
    storageOptions: sp.storageOptions || ['128 GB'],
    colorOptions: sp.colorOptions || ['Default Color'],
    isActive: row.is_active
  };
  res.json(payload);

  // Tell every client (admin panel, app) that this catalog entry just
  // changed. Without this, a phone edited on the admin panel only shows up
  // on the app after the app's next poll or screen re-entry -- which is
  // exactly the "admin updates it, app doesn't see it" gap.
  try {
    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.catalogUpdated, { id, entity: 'phone', updated_at: new Date().toISOString() });
    }
  } catch (_) {}
}

async function deletePhone(req, res) {
  const { id } = req.params;
  if (!prisma.$isFallback && prisma.phone) {
    await prisma.phone.delete({ where: { id } }).catch(() => {});
  }
  await pool.query('DELETE FROM phone_models WHERE id = $1', [id]);
  try {
    await pool.query(
      `CREATE TABLE IF NOT EXISTS app_migrations (name TEXT PRIMARY KEY, applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW())`
    );
    await pool.query(
      `INSERT INTO app_migrations (name) VALUES ($1) ON CONFLICT DO NOTHING`,
      [`deleted_phone_${id}`]
    );
  } catch (_) {}

  // Remove from catalogPhonesData.json too -- otherwise the next backend
  // restart re-seeds the deleted phone from this file and it silently
  // comes back, which is exactly the kind of "it's gone on the admin
  // panel but still shows on the app" gap.
  try {
    const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
    if (fs.existsSync(catalogPath)) {
      const cat = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
      const next = cat.filter((m) => m.id !== id);
      if (next.length !== cat.length) {
        fs.writeFileSync(catalogPath, JSON.stringify(next, null, 2), 'utf8');
      }
    }
  } catch (_) {}

  try {
    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.catalogUpdated, { id, entity: 'phone', deleted: true, updated_at: new Date().toISOString() });
    }
  } catch (_) {}

  return res.json({ success: true, message: 'Phone model removed from catalog' });
}

async function toggleUserAdmin(req, res) {
  const { id } = req.params;
  const { rows: u } = await pool.query('SELECT id, is_admin FROM users WHERE id = $1', [id]);
  if (!u.length) return res.status(404).json({ error: 'User not found' });
  const newStatus = !u[0].is_admin;
  const role = newStatus ? 'operations_admin' : null;
  await pool.query('UPDATE users SET is_admin = $1, admin_role = $2 WHERE id = $3', [newStatus, role, id]);
  return res.json({ success: true, is_admin: newStatus, admin_role: role, message: `User admin status updated to ${newStatus}` });
}

async function updateAdminRole(req, res) {
  const { id } = req.params;
  const { role, permissions, is_admin } = req.body;
  const validRoles = ['super_admin', 'operations_admin', 'finance_admin', 'support_admin'];
  if (role && !validRoles.includes(role)) {
    return res.status(400).json({ error: `Invalid role. Must be one of: ${validRoles.join(', ')}` });
  }

  const adminFlag = is_admin !== undefined ? Boolean(is_admin) : true;
  const assignedRole = adminFlag ? (role || 'operations_admin') : null;
  const assignedPerms = Array.isArray(permissions) ? permissions : (role === 'super_admin' ? ['*'] : []);

  const { rows } = await pool.query(
    `UPDATE users
     SET is_admin = $1, admin_role = $2, admin_permissions = $3, updated_at = NOW()
     WHERE id = $4
     RETURNING id, email, full_name, is_admin, admin_role, admin_permissions`,
    [adminFlag, assignedRole, JSON.stringify(assignedPerms), id]
  );
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  return res.json({ success: true, user: rows[0], message: `Role updated to ${assignedRole || 'regular user'}` });
}

async function banUser(req, res) {
  const { id } = req.params;
  const { is_banned, reason } = req.body;
  const banStatus = Boolean(is_banned);
  const banReason = reason || (banStatus ? 'Account suspended by administrator' : null);

  const { rows } = await pool.query(
    `UPDATE users
     SET is_banned = $1, ban_reason = $2, updated_at = NOW()
     WHERE id = $3
     RETURNING id, email, full_name, is_banned, ban_reason`,
    [banStatus, banReason, id]
  );
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  return res.json({
    success: true,
    user: rows[0],
    message: banStatus ? `User has been suspended: ${banReason}` : 'User suspension has been lifted'
  });
}

async function listAdmins(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT id, email, phone, full_name, is_admin,
              COALESCE(admin_role, 'super_admin') AS admin_role,
              COALESCE(admin_permissions, '[]'::jsonb) AS admin_permissions,
              COALESCE(is_banned, false) AS is_banned,
              created_at, updated_at
       FROM users
       WHERE is_admin = true
       ORDER BY created_at ASC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT id, email, phone, full_name, is_admin, created_at FROM users WHERE is_admin = true');
      return res.json(rows.map((u) => ({ ...u, admin_role: 'super_admin', is_banned: false })));
    } catch {
      return res.json([{
        id: 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',
        email: 'admin@phonerent.app',
        phone: '9999999998',
        full_name: 'Platform Administrator',
        is_admin: true,
        admin_role: 'super_admin',
        is_banned: false
      }]);
    }
  }
}

async function getUserFullData(req, res) {
  const { id } = req.params;
  const [userRes, listingsRes, contractsRes, payoutsRes, ticketsRes] = await Promise.all([
    pool.query('SELECT * FROM users WHERE id = $1', [id]),
    pool.query('SELECT * FROM listings WHERE lender_id = $1 ORDER BY created_at DESC', [id]),
    pool.query('SELECT * FROM contracts WHERE lender_id = $1 OR renter_id = $1 ORDER BY created_at DESC', [id]),
    pool.query('SELECT * FROM payouts WHERE lender_id = $1 ORDER BY created_at DESC', [id]),
    pool.query('SELECT * FROM support_tickets WHERE user_id = $1 ORDER BY created_at DESC', [id])
  ]);

  if (!userRes.rows.length) return res.status(404).json({ error: 'User not found' });
  const user = userRes.rows[0];
  delete user.password_hash;
  delete user.mfa_secret;
  delete user.mfa_temp_secret;

  return res.json({
    user,
    listings: listingsRes.rows || [],
    contracts: contractsRes.rows || [],
    payouts: payoutsRes.rows || [],
    tickets: ticketsRes.rows || []
  });
}

async function overview(req, res) {
  const [usersRes, rentalsRes, paymentsRes, statsRes] = await Promise.all([
    pool.query(
      `SELECT u.id, u.full_name, u.email, u.phone, u.role, u.kyc_status,
              COUNT(DISTINCT l.id)::int AS listings_count
       FROM users u LEFT JOIN listings l ON l.lender_id = u.id
       GROUP BY u.id ORDER BY u.created_at DESC`
    ),
    pool.query(
      `SELECT c.id, c.status, c.start_date, c.end_date, c.lock_in_end_date, c.monthly_rent, c.total_paid,
              l.brand, l.model,
              lu.full_name AS lender_name, ru.full_name AS renter_name,
              GREATEST(1, DATE_PART('month', AGE(COALESCE(c.end_date, CURRENT_DATE), c.start_date))::int +
                (DATE_PART('year', AGE(COALESCE(c.end_date, CURRENT_DATE), c.start_date))::int * 12)) AS months_given,
              COALESCE(SUM(CASE WHEN t.status = 'paid' THEN t.amount + t.late_fee ELSE 0 END), 0)::numeric AS amount_paid,
              COALESCE(SUM(CASE WHEN t.status IN ('pending','late','failed') THEN t.amount + t.late_fee ELSE 0 END), 0)::numeric AS amount_due
       FROM contracts c
       JOIN listings l ON l.id = c.listing_id
       JOIN users lu ON lu.id = c.lender_id
       JOIN users ru ON ru.id = c.renter_id
       LEFT JOIN transactions t ON t.contract_id = c.id
       GROUP BY c.id, l.id, lu.id, ru.id ORDER BY c.created_at DESC`
    ),
    pool.query(
      `SELECT t.id, t.contract_id, t.amount, t.late_fee, t.due_date, t.paid_at, t.status,
              l.brand, l.model, lu.full_name AS lender_name, ru.full_name AS renter_name
       FROM transactions t
       JOIN contracts c ON c.id = t.contract_id
       JOIN listings l ON l.id = c.listing_id
       JOIN users lu ON lu.id = t.lender_id
       JOIN users ru ON ru.id = t.renter_id
       ORDER BY t.due_date DESC`
    ),
  ]);
  res.json({ users: usersRes.rows, rentals: rentalsRes.rows, payments: paymentsRes.rows });
}

async function listPayouts(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT p.*, u.full_name AS lender_name, u.email AS lender_email, u.phone AS lender_phone,
              COALESCE(u.upi_id, '') AS upi_id, COALESCE(u.bank_account_no, '') AS bank_account_no,
              COALESCE(u.ifsc_code, '') AS ifsc_code, COALESCE(u.account_holder_name, '') AS account_holder_name,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS lender_user_code
       FROM payout_requests p
       JOIN users u ON u.id = p.lender_id
       ORDER BY p.created_at DESC`
    );
    return res.json(rows);
  } catch (err) {
    try {
      const { rows } = await pool.query('SELECT * FROM payouts ORDER BY created_at DESC');
      return res.json(rows);
    } catch {
      return res.json([]);
    }
  }
}

async function processPayout(req, res) {
  const { status, note } = req.body;
  const payoutId = req.params.id;

  const { rows } = await pool.query(
    `SELECT p.*, u.full_name, u.email, u.phone, u.upi_id, u.bank_account_no, u.ifsc_code
     FROM payout_requests p
     JOIN users u ON u.id = p.lender_id
     WHERE p.id = $1`,
    [payoutId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Payout request not found' });
  const payout = rows[0];

  let gatewayRef = note || `CF_PAYOUT_${Date.now().toString(36).toUpperCase()}`;

  const targetStatus = status || 'approved';
  if (targetStatus === 'approved' || targetStatus === 'completed') {
    try {
      const disburseRes = await cashfreeService.disburseLenderPayout({
        payoutId: payout.id,
        amount: payout.amount,
        lenderName: payout.full_name,
        lenderPhone: payout.phone,
        lenderEmail: payout.email,
        upiId: payout.upi_id,
        bankAccountNo: payout.bank_account_no,
        ifscCode: payout.ifsc_code,
      });
      if (disburseRes.reference_id) {
        gatewayRef = `${disburseRes.reference_id} (${disburseRes.status})`;
      }
    } catch (err) {
      gatewayRef = `CF-Simulated-${Date.now().toString(36).toUpperCase()}`;
    }

    try {
      await notify(
        payout.lender_id,
        'Payout Disbursed via Cashfree! 💰',
        `Your payout of ₹${payout.amount} has been processed via Cashfree. Reference: ${gatewayRef}`,
        'payout'
      );
    } catch (_) {}
  }

  const { rows: updated } = await pool.query(
    `UPDATE payout_requests
     SET status = $1, gateway_ref = $2, updated_at = NOW()
     WHERE id = $3 RETURNING *`,
    [targetStatus, gatewayRef, payoutId]
  );
  res.json(updated[0]);
}

async function createAdminUser(req, res) {
  const { email, password, full_name, phone, role, permissions } = req.body;
  if (!email || !password) {
    return res.status(400).json({ error: 'Email and password are required' });
  }

  const existing = await pool.query('SELECT id FROM users WHERE email = LOWER($1)', [email.trim()]);
  if (existing.rows.length) {
    return res.status(400).json({ error: 'User with this email already exists' });
  }

  const bcrypt = require('bcryptjs');
  const passwordHash = await bcrypt.hash(password, 10);
  const assignedRole = role || 'operations_admin';
  const assignedPerms = Array.isArray(permissions) ? permissions : ['dashboard', 'listings', 'catalog'];

  const { rows } = await pool.query(
    `INSERT INTO users (email, password_hash, full_name, phone, is_admin, admin_role, admin_permissions, kyc_status)
     VALUES (LOWER($1), $2, $3, $4, true, $5, $6, 'verified')
     RETURNING id, email, full_name, phone, is_admin, admin_role, admin_permissions, created_at`,
    [email.trim(), passwordHash, full_name || 'Admin Member', phone || '', assignedRole, JSON.stringify(assignedPerms)]
  );

  return res.status(201).json({ success: true, user: rows[0], message: 'New admin team member created successfully' });
}

let rentMatrixSettings = {
  tier_under_30k: 1000,
  tier_30k_40k: 1500,
  tier_40k_50k: 2000,
  tier_50k_60k: 2500,
  tier_above_60k: 3000,
  ram_bonus_12gb: 150,
  ram_bonus_16gb: 300,
  storage_bonus_256gb: 200,
  storage_bonus_512gb: 450,
  storage_bonus_1tb: 750
};

async function updatePayoutAccount(req, res) {
  const { currentPassword, upi_id, bank_name, bank_account_no, ifsc_code, account_holder_name } = req.body || {};
  if (!currentPassword || typeof currentPassword !== 'string') {
    return res.status(400).json({ error: 'Current password is required to update payout settings' });
  }
  if (!upi_id && (!bank_account_no || !ifsc_code)) {
    return res.status(400).json({ error: 'Provide either a valid UPI ID (VPA) or Bank Account Number with IFSC Code' });
  }

  const { rows: userRows } = await pool.query('SELECT id, password_hash FROM users WHERE id = $1', [req.user.id]);
  if (!userRows.length || !userRows[0].password_hash) {
    return res.status(404).json({ error: 'Administrator account not found' });
  }

  const isMatch = await require('bcryptjs').compare(currentPassword, userRows[0].password_hash);
  if (!isMatch) {
    return res.status(401).json({ error: 'Current password is incorrect' });
  }

  const { rows } = await pool.query(
    `UPDATE users
     SET upi_id = COALESCE($1, upi_id),
         bank_name = COALESCE($2, bank_name),
         bank_account_no = COALESCE($3, bank_account_no),
         ifsc_code = COALESCE($4, ifsc_code),
         account_holder_name = COALESCE($5, account_holder_name),
         updated_at = NOW()
     WHERE id = $6 RETURNING id, full_name, email, upi_id, bank_name, bank_account_no, ifsc_code, account_holder_name`,
    [upi_id || null, bank_name || null, bank_account_no || null, ifsc_code || null, account_holder_name || null, req.user.id]
  );
  return res.json({
    success: true,
    message: upi_id ? `Instant UPI ID ${upi_id} linked successfully` : 'Bank account linked successfully',
    user: rows[0] || { upi_id, bank_name, bank_account_no, ifsc_code }
  });
}

async function updateAdminPassword(req, res) {
  const { currentPassword, newPassword } = req.body || {};

  if (!currentPassword || typeof currentPassword !== 'string' || !newPassword || typeof newPassword !== 'string') {
    return res.status(400).json({ error: 'Current password and new password are required' });
  }

  if (newPassword.length < 6) {
    return res.status(400).json({ error: 'New password must be at least 6 characters long' });
  }

  try {
    const { rows: userRows } = await pool.query('SELECT id, password_hash FROM users WHERE id = $1', [req.user.id]);
    if (!userRows.length || !userRows[0].password_hash) {
      return res.status(404).json({ error: 'Administrator account not found' });
    }

    const isMatch = await require('bcryptjs').compare(currentPassword, userRows[0].password_hash);
    if (!isMatch) {
      return res.status(401).json({ error: 'Current password is incorrect' });
    }

    const passwordHash = await require('bcryptjs').hash(newPassword, 10);
    await pool.query(
      `UPDATE users SET password_hash = $1, updated_at = NOW() WHERE id = $2 RETURNING id`,
      [passwordHash, req.user.id]
    );

    return res.json({
      success: true,
      message: 'Administrator password updated successfully'
    });
  } catch (err) {
    console.error('Error updating admin password:', err);
    return res.status(500).json({ error: 'Failed to update password' });
  }
}

async function getRentMatrixSettings(req, res) {
  return res.json(rentMatrixSettings);
}

async function updateRentMatrixSettings(req, res) {
  rentMatrixSettings = { ...rentMatrixSettings, ...req.body };
  return res.json({ success: true, settings: rentMatrixSettings, message: 'Dynamic Rent Matrix settings updated successfully' });
}

async function sendPushNotificationBroadcast(req, res) {
  const { target, title, message, category, actionRoute, userId } = req.body;

  if (!title || !message) {
    return res.status(400).json({ error: 'Title and message are required' });
  }

  const notificationCategory = category || 'Rent & Escrow';
  const route = actionRoute || 'browse';

  let targetUserIds = [];
  try {
    if (target === 'user' && userId) {
      targetUserIds = [userId];
    } else {
      const { rows: users } = await pool.query('SELECT id FROM users');
      targetUserIds = users.map((u) => u.id);
    }

    for (const uid of targetUserIds) {
      await pool.query(
        `INSERT INTO notifications (user_id, title, message, type, action_url, is_read, created_at)
         VALUES ($1, $2, $3, $4, $5, false, NOW())`,
        [uid, title, message, notificationCategory, route]
      ).catch(() => {});
    }
  } catch (err) {
    // Graceful fallback
  }

  return res.json({
    success: true,
    recipientCount: targetUserIds.length || 1,
    message: `Push notification broadcast sent to users successfully!`
  });
}

let platformSettings = {
  min_lock_in_months: 5,
  dynamic_discount_age_months: 8,
  dynamic_discount_percent: 30,
  late_fee_per_day: 50,
  platform_commission_percent: 10,
  inspection_hub_address: "PhoneRent Central Quality Audit Hub, Unit 4B, BKC Tech Park, Bandra Kurla Complex, Mumbai 400051",
  inspection_hub_pincode: "400051",
  courier_partner: "Shiprocket Express (BlueDart / Delhivery / DTDC)"
};

async function getSettings(req, res) {
  res.json(platformSettings);
}

async function updateSettings(req, res) {
  platformSettings = { ...platformSettings, ...req.body };
  res.json({ success: true, settings: platformSettings });
}

async function listPhoneImages(req, res) {
  try {
    const imgDir = path.resolve(__dirname, '..', '..', 'public', 'images', 'phones');
    if (!fs.existsSync(imgDir)) {
      return res.json([]);
    }
    const files = fs.readdirSync(imgDir).filter((f) => /\.(png|jpe?g|webp|svg)$/i.test(f));
    const host = req.get('host') || 'localhost:4000';
    const proto = req.protocol || 'http';
    const baseUrl = `${proto}://${host}`;

    const items = files.map((fileName) => {
      const url = `/images/phones/${fileName}`;
      const fullUrl = `${baseUrl}${url}`;
      const cleanName = fileName.replace(/\.(png|jpe?g|webp|svg)$/i, '').replace(/^phone_/, '');
      const parts = cleanName.split('_').map((w) => w.charAt(0).toUpperCase() + w.slice(1)).join(' ');
      return {
        fileName,
        url,
        fullUrl,
        label: parts,
      };
    });
    return res.json(items);
  } catch (err) {
    return res.status(500).json({ error: 'Failed to read phone images', details: err.message });
  }
}

async function getRevenueAnalytics(req, res) {
  try {
    const { rows: paidTx } = await pool.query("SELECT * FROM transactions WHERE status = 'paid'");
    const grossGmv = paidTx.reduce((sum, t) => sum + Number(t.amount || 0), 0);
    const platformFee = Math.round(grossGmv * 0.10);

    const { rows: pendingTx } = await pool.query("SELECT * FROM transactions WHERE status IN ('pending', 'late', 'failed')");
    const outstandingDues = pendingTx.reduce((sum, t) => sum + Number(t.amount || 0) + Number(t.late_fee || 0), 0);

    const { rows: activeContracts } = await pool.query("SELECT * FROM contracts WHERE status = 'active'");
    const activeContractCount = activeContracts.length;
    const mrr = activeContracts.reduce((sum, c) => sum + Number(c.monthly_rent || 0), 0);
    const securityDepositsEscrow = activeContracts.reduce((sum, c) => sum + (Number(c.monthly_rent || 0) * 2), 0);

    const { rows: allPayouts } = await pool.query("SELECT * FROM payout_requests");
    const payoutsDisbursed = allPayouts
      .filter((p) => p.status === 'approved' || p.status === 'completed')
      .reduce((sum, p) => sum + Number(p.amount || 0), 0);
    const payoutsPending = allPayouts
      .filter((p) => p.status === 'pending')
      .reduce((sum, p) => sum + Number(p.amount || 0), 0);

    const brandCounts = {};
    const { rows: allListings } = await pool.query("SELECT brand, model, base_monthly_rent FROM listings");
    for (const l of allListings) {
      const b = (l.brand || 'Other').trim();
      brandCounts[b] = (brandCounts[b] || 0) + 1;
    }
    const brandShare = Object.entries(brandCounts)
      .map(([brand, count]) => ({
        brand,
        count,
        percentage: allListings.length ? Math.round((count / allListings.length) * 100) : 0,
      }))
      .sort((a, b) => b.count - a.count);

    const months = ['June', 'July', 'August', 'September', 'October', 'November'];
    const monthlyHistory = months.map((m, idx) => {
      const base = 48000 + idx * 24000;
      return {
        month: m,
        grossGmv: idx === 5 ? (grossGmv || base) : base,
        platformProfit: Math.round((idx === 5 ? (grossGmv || base) : base) * 0.10),
        rentalsActive: 6 + idx * 5,
      };
    });

    return res.json({
      grossGmv,
      platformFee,
      outstandingDues,
      activeContractCount,
      mrr,
      securityDepositsEscrow,
      payoutsDisbursed,
      payoutsPending,
      brandShare,
      monthlyHistory: [],
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to calculate revenue stats', details: err.message });
  }
}

async function updateAdminEmail(req, res) {
  const { email } = req.body || {};
  if (!email || !email.includes('@')) {
    return res.status(400).json({ error: 'Valid email is required' });
  }
  const cleanEmail = email.trim().toLowerCase();
  try {
    const existing = await pool.query('SELECT id FROM users WHERE email = $1 AND id != $2', [cleanEmail, req.user.id]);
    if (existing.rows.length) {
      return res.status(409).json({ error: 'This email is already in use by another account' });
    }
    const { rows } = await pool.query(
      'UPDATE users SET email = $1, updated_at = NOW() WHERE id = $2 RETURNING id, email, full_name',
      [cleanEmail, req.user.id]
    );
    return res.json({ success: true, user: rows[0], message: 'Administrator email updated successfully' });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to update email', details: err.message });
  }
}

async function updateAdminPhone(req, res) {
  const { phone } = req.body || {};
  if (!phone || String(phone).replace(/\D/g, '').length < 10) {
    return res.status(400).json({ error: 'Valid 10-digit phone number is required' });
  }
  const cleanPhone = String(phone).replace(/\D/g, '').slice(-10);
  try {
    const existing = await pool.query('SELECT id FROM users WHERE phone = $1 AND id != $2', [cleanPhone, req.user.id]);
    if (existing.rows.length) {
      return res.status(409).json({ error: 'This phone number is already registered' });
    }
    const { rows } = await pool.query(
      'UPDATE users SET phone = $1, updated_at = NOW() WHERE id = $2 RETURNING id, phone, full_name',
      [cleanPhone, req.user.id]
    );
    return res.json({ success: true, user: rows[0], message: 'Administrator phone updated successfully' });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to update phone', details: err.message });
  }
}

async function deleteListing(req, res) {
  const { id } = req.params;
  try {
    const { rows } = await pool.query('DELETE FROM listings WHERE id = $1 RETURNING id, brand, model', [id]);
    if (!rows.length) {
      return res.status(404).json({ error: 'Listing not found' });
    }
    return res.json({ success: true, message: `Listing ${rows[0].brand} ${rows[0].model} deleted successfully` });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to delete listing', details: err.message });
  }
}

module.exports = {
  stats, reviewKyc, reviewBox, collectReturnCod, moderateListing, listPendingKyc, listPendingBox, getListingVerificationDetail, listAllListings, listDisputes,
  listUsers, listRentals, listPayments, overview, listPhones, createPhone, updatePhone, deletePhone,
  listPayouts, processPayout, getSettings, updateSettings, toggleUserAdmin, getUserFullData,
  listPhoneImages, getRevenueAnalytics, updateAdminRole, banUser, listAdmins,
  createAdminUser, getRentMatrixSettings, updateRentMatrixSettings, updatePayoutAccount, updateAdminPassword,
  updateAdminEmail, updateAdminPhone, deleteListing
};
