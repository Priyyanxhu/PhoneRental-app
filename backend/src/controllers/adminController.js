const { pool } = require('../config/db');
const { validationResult } = require('express-validator');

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

  res.json({
    users: users[0].count,
    listings: listings[0].count,
    active_listings: activeListings[0].count,
    contracts: contracts[0].count,
    active_contracts: activeContracts[0].count,
    pending_kyc: pendingKyc[0].count,
    pending_box_verification: pendingBox[0].count,
    open_disputes: openDisputes[0].count,
    gmv: Number(gmv[0].total),
    outstanding_dues: Number(dues[0].total),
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
  res.json(rows[0]);
}

async function reviewBox(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { status, note } = req.body;
  const verifiedAt = status === 'approved' ? 'NOW()' : 'NULL';
  const { rows } = await pool.query(
    `UPDATE listings SET box_verification_status = $1, box_verification_note = $2, box_verified_at = ${verifiedAt}, updated_at = NOW()
     WHERE id = $3 RETURNING id, brand, model, status, box_verification_status`,
    [status, note || null, req.params.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  res.json(rows[0]);
}

async function moderateListing(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { status } = req.body;
  const { rows } = await pool.query(
    'UPDATE listings SET status = $1, updated_at = NOW() WHERE id = $2 RETURNING *',
    [status, req.params.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  res.json(rows[0]);
}

async function listPendingKyc(req, res) {
  const { rows } = await pool.query(
    "SELECT id, email, phone, full_name, kyc_status, kyc_document_url, kyc_selfie_url, created_at FROM users WHERE kyc_status = 'pending' ORDER BY created_at ASC"
  );
  res.json(rows);
}

async function listPendingBox(req, res) {
  const { rows } = await pool.query(
    "SELECT id, brand, model, imei, box_photo_url, box_verification_status, lender_id FROM listings WHERE box_verification_status = 'pending' ORDER BY updated_at ASC"
  );
  res.json(rows);
}

async function listDisputes(req, res) {
  const { rows } = await pool.query(
    'SELECT * FROM disputes ORDER BY created_at DESC'
  );
  res.json(rows);
}

async function listUsers(req, res) {
  const { rows } = await pool.query(
    `SELECT u.id, u.email, u.phone, u.full_name, u.role, u.kyc_status, u.is_admin, u.created_at,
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
  res.json(rows);
}

async function listRentals(req, res) {
  const { rows } = await pool.query(
    `SELECT c.id, c.listing_id, c.status, c.start_date, c.end_date, c.lock_in_end_date, c.monthly_rent, c.total_paid,
            c.created_at, c.checked_out_at, c.checked_in_at,
            l.brand, l.model, l.imei,
            lu.id AS lender_id, lu.full_name AS lender_name, lu.phone AS lender_phone, lu.email AS lender_email,
            ru.id AS renter_id, ru.full_name AS renter_name, ru.phone AS renter_phone, ru.email AS renter_email,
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
  res.json(rows);
}

async function listPayments(req, res) {
  const { status } = req.query;
  const params = [];
  let where = '';
  if (status) { params.push(status); where = `WHERE t.status = $1`; }
  const { rows } = await pool.query(
    `SELECT t.*, c.monthly_rent, c.start_date, c.lock_in_end_date, c.status AS contract_status,
            l.brand, l.model,
            lu.full_name AS lender_name, lu.phone AS lender_phone,
            ru.full_name AS renter_name, ru.phone AS renter_phone
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     JOIN users lu ON lu.id = t.lender_id
     JOIN users ru ON ru.id = t.renter_id
     ${where}
     ORDER BY t.due_date DESC, t.created_at DESC`,
    params
  );
  res.json(rows);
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

module.exports = {
  stats, reviewKyc, reviewBox, moderateListing, listPendingKyc, listPendingBox, listDisputes,
  listUsers, listRentals, listPayments, overview,
};
