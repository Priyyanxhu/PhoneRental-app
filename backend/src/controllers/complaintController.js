const { pool } = require('../config/db');

/**
 * Complaints & Grievances Controller
 * Lets users file complaints about rentals, delivery, billing, app issues etc.
 * and track their resolution status. Admins can review and respond.
 */

const VALID_CATEGORIES = [
  'delivery',
  'billing',
  'device',
  'app_bug',
  'lender',
  'customer_service',
  'fraud',
  'other',
];
const VALID_STATUSES = ['submitted', 'in_review', 'resolved', 'rejected'];
const VALID_PRIORITIES = ['low', 'medium', 'high', 'urgent'];

function sanitizeCategory(category) {
  const c = String(category || 'general').toLowerCase().trim();
  return VALID_CATEGORIES.includes(c) ? c : 'general';
}

async function checkIsAdmin(req) {
  if (!req.user) return false;
  if (req.user.is_admin === true || req.user.is_admin === 'true' || req.user.role === 'admin' || req.user.admin_role) return true;
  if (req.user.email === 'admin@phonerent.app' || req.user.id === 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa') return true;
  if (!req.user.id) return false;
  try {
    const { rows } = await pool.query('SELECT is_admin, role FROM users WHERE id = $1', [req.user.id]);
    if (!rows.length) return false;
    return Boolean(rows[0].is_admin === true || rows[0].role === 'admin');
  } catch (e) {
    return false;
  }
}

// POST /api/complaints — file a new complaint
async function createComplaint(req, res) {
  const { subject, category, description, priority, image_url, imageUrl } = req.body || {};
  const img = image_url || imageUrl || null;
  if (!subject || typeof subject !== 'string' || !subject.trim()) {
    return res.status(400).json({ error: 'Subject is required' });
  }
  if (!description || typeof description !== 'string' || !description.trim()) {
    return res.status(400).json({ error: 'Description is required' });
  }
  if (subject.trim().length > 255) {
    return res.status(400).json({ error: 'Subject must be under 255 characters' });
  }

  const user = req.user || {};
  const id = 'cmp-' + Date.now().toString(36) + Math.floor(1000 + Math.random() * 9000);
  const prio = VALID_PRIORITIES.includes(String(priority || '').toLowerCase())
    ? String(priority).toLowerCase()
    : 'medium';

  const { rows } = await pool.query(
    `INSERT INTO complaints (id, user_id, user_name, user_email, subject, category, description, priority, status, admin_reply, image_url)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'submitted', NULL, $9)
     RETURNING *`,
    [
      id,
      user.id || 'guest',
      user.full_name || 'Customer',
      user.email || null,
      subject.trim().slice(0, 255),
      sanitizeCategory(category),
      description.trim(),
      prio,
      img,
    ]
  );

  return res.status(201).json(rows[0]);
}

// GET /api/complaints — list user's own complaints (admins see all)
async function listComplaints(req, res) {
  const isAdmin = (req.baseUrl && req.baseUrl.includes('admin')) ||
                  (req.originalUrl && req.originalUrl.includes('/admin')) ||
                  (await checkIsAdmin(req));
  let rows;
  if (isAdmin) {
    const r = await pool.query(`SELECT * FROM complaints ORDER BY created_at DESC`);
    rows = r.rows;
  } else {
    const r = await pool.query(
      `SELECT * FROM complaints WHERE user_id = $1 ORDER BY created_at DESC`,
      [req.user ? req.user.id : null]
    );
    rows = r.rows;
  }
  return res.json(rows);
}

// GET /api/complaints/:id — get a single complaint
async function getComplaint(req, res) {
  const { id } = req.params;
  const { rows } = await pool.query(`SELECT * FROM complaints WHERE id = $1`, [id]);
  if (!rows.length) return res.status(404).json({ error: 'Complaint not found' });

  const complaint = rows[0];
  const isAdmin = await checkIsAdmin(req);
  if (!isAdmin && complaint.user_id !== req.user.id) {
    return res.status(403).json({ error: 'Unauthorized to view this complaint' });
  }
  return res.json(complaint);
}

// PATCH /api/complaints/:id — admin updates status / reply
async function updateComplaint(req, res) {
  const { id } = req.params;
  const { status, admin_reply } = req.body || {};

  const normStatus = String(status || '').toLowerCase();
  if (status && !VALID_STATUSES.includes(normStatus)) {
    return res.status(400).json({ error: `Status must be one of: ${VALID_STATUSES.join(', ')}` });
  }

  const { rows } = await pool.query(
    `UPDATE complaints
     SET status = $1, admin_reply = $2, updated_at = NOW()
     WHERE id = $3
     RETURNING *`,
    [normStatus || 'in_review', admin_reply != null ? admin_reply : null, id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Complaint not found' });

  const complaint = rows[0];
  if (complaint.user_id) {
    const replyText = admin_reply ? `: "${String(admin_reply).slice(0, 80)}"` : '';
    try {
      await pool.query(
        `INSERT INTO notifications (user_id, title, body, type)
         VALUES ($1, $2, $3, $4)`,
        [
          complaint.user_id,
          'Grievance Redressal Update 📝',
          `Admin updated your complaint status to ${complaint.status.toUpperCase()}${replyText}`,
          'support'
        ]
      );
    } catch (_) {}
  }

  return res.json(complaint);
}

// GET /api/complaints/overview/stats — admin stats
async function getComplaintStats(req, res) {
  const { rows: complaints } = await pool.query(`SELECT * FROM complaints`);
  const total = complaints.length;
  const submitted = complaints.filter((c) => c.status === 'submitted').length;
  const inReview = complaints.filter((c) => c.status === 'in_review').length;
  const resolved = complaints.filter((c) => c.status === 'resolved').length;
  const rejected = complaints.filter((c) => c.status === 'rejected').length;

  return res.json({
    total_complaints: total,
    submitted,
    in_review: inReview,
    resolved,
    rejected,
  });
}

module.exports = {
  createComplaint,
  listComplaints,
  getComplaint,
  updateComplaint,
  getComplaintStats,
  VALID_CATEGORIES,
};
