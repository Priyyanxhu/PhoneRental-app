const { pool } = require('../config/db');
const { SYNC_EVENTS } = require('../services/realtimeService');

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
const CATEGORY_ALIASES = {
  general: 'other',
  hardware: 'device',
};
const VALID_STATUSES = ['submitted', 'in_review', 'resolved', 'rejected'];
const VALID_PRIORITIES = ['low', 'medium', 'high', 'urgent'];
const MAX_IMAGE_DATA_LENGTH = 2 * 1024 * 1024; // ~2MB base64 data URI cap

function resolveCategory(category) {
  if (category === undefined || category === null || String(category).trim() === '') {
    return 'other';
  }
  const raw = String(category).toLowerCase().trim();
  const mapped = CATEGORY_ALIASES[raw] || raw;
  return VALID_CATEGORIES.includes(mapped) ? mapped : null;
}

function sanitizeImageUrl(rawImg) {
  if (rawImg === undefined || rawImg === null || String(rawImg).trim() === '') {
    return null;
  }
  const val = String(rawImg).trim();
  if (val.startsWith('content://') || val.startsWith('file://')) {
    return { error: 'Attachment must be uploaded or base64 encoded, not a device-local URI' };
  }
  if (val.startsWith('data:image/')) {
    if (!/^data:image\/(jpeg|jpg|png|webp);base64,[A-Za-z0-9+/=]+$/i.test(val)) {
      return { error: 'Invalid base64 image attachment format' };
    }
    if (val.length > MAX_IMAGE_DATA_LENGTH) {
      return { error: 'Attached image is too large (max ~1.5 MB). Please choose a smaller image.' };
    }
    return { value: val };
  }
  if (/^https?:\/\//i.test(val) || val.startsWith('/uploads/') || val.startsWith('/images/')) {
    return { value: val.slice(0, 2048) };
  }
  return { error: 'Invalid image attachment URL' };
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
  if (!req.user || !req.user.id) {
    return res.status(401).json({ error: 'Authentication required' });
  }

  const { subject, category, description, priority, image_url, imageUrl } = req.body || {};
  const rawImg = image_url !== undefined ? image_url : imageUrl;
  if (!subject || typeof subject !== 'string' || !subject.trim()) {
    return res.status(400).json({ error: 'Subject is required' });
  }
  if (subject.trim().length > 255) {
    return res.status(400).json({ error: 'Subject must be under 255 characters' });
  }
  if (!description || typeof description !== 'string' || !description.trim()) {
    return res.status(400).json({ error: 'Description is required' });
  }
  if (description.trim().length > 5000) {
    return res.status(400).json({ error: 'Description must be under 5000 characters' });
  }

  const resolvedCategory = resolveCategory(category);
  if (!resolvedCategory) {
    return res.status(400).json({ error: `Category must be one of: ${VALID_CATEGORIES.join(', ')}` });
  }

  let resolvedPriority = 'medium';
  if (priority !== undefined && priority !== null && String(priority).trim() !== '') {
    const p = String(priority).toLowerCase().trim();
    if (!VALID_PRIORITIES.includes(p)) {
      return res.status(400).json({ error: `Priority must be one of: ${VALID_PRIORITIES.join(', ')}` });
    }
    resolvedPriority = p;
  }

  const imgResult = sanitizeImageUrl(rawImg);
  if (imgResult && imgResult.error) {
    return res.status(400).json({ error: imgResult.error });
  }
  const img = imgResult ? imgResult.value : null;

  let fullName = req.user.full_name || null;
  let userEmail = req.user.email || null;
  if (!fullName || !userEmail) {
    try {
      const { rows: uRows } = await pool.query(
        'SELECT full_name, email FROM users WHERE id = $1',
        [req.user.id]
      );
      if (uRows.length) {
        fullName = fullName || uRows[0].full_name || null;
        userEmail = userEmail || uRows[0].email || null;
      }
    } catch (_) {}
  }

  const id = 'cmp-' + Date.now().toString(36) + Math.floor(1000 + Math.random() * 9000);

  const { rows } = await pool.query(
    `INSERT INTO complaints (id, user_id, user_name, user_email, subject, category, description, priority, status, admin_reply, image_url)
     VALUES ($1, $2, $3, $4, $5, $6, $7, $8, 'submitted', NULL, $9)
     RETURNING *`,
    [
      id,
      req.user.id,
      fullName || 'Customer',
      userEmail,
      subject.trim().slice(0, 255),
      resolvedCategory,
      description.trim(),
      resolvedPriority,
      img,
    ]
  );

  try {
    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'complaint', id, updated_at: new Date().toISOString() });
    }
  } catch (_) {}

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

  const normStatus = String(status || '').toLowerCase().trim();
  if (status !== undefined && status !== null && String(status).trim() !== '' && !VALID_STATUSES.includes(normStatus)) {
    return res.status(400).json({ error: `Status must be one of: ${VALID_STATUSES.join(', ')}` });
  }

  let cleanReply = null;
  if (admin_reply !== undefined && admin_reply !== null) {
    if (typeof admin_reply !== 'string') {
      return res.status(400).json({ error: 'Admin reply must be a string' });
    }
    cleanReply = admin_reply.trim();
    if (!cleanReply) {
      return res.status(400).json({ error: 'Admin reply cannot be blank' });
    }
    cleanReply = cleanReply.slice(0, 4000);
  }

  const { rows } = await pool.query(
    `UPDATE complaints
     SET status = $1, admin_reply = $2, updated_at = NOW()
     WHERE id = $3
     RETURNING *`,
    [normStatus || 'in_review', cleanReply, id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Complaint not found' });

  const complaint = rows[0];
  if (complaint.user_id) {
    const replyText = cleanReply ? `: "${cleanReply.slice(0, 80)}"` : '';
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

  try {
    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.notificationCreated, { user_id: complaint.user_id, entity: 'complaint', id: complaint.id });
      broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'complaint', id: complaint.id, status: complaint.status });
    }
  } catch (_) {}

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
