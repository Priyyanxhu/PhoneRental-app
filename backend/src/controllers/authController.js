const bcrypt = require('bcryptjs');
const jwt = require('jsonwebtoken');
const { pool } = require('../config/db');
const jwtConfig = require('../config/jwt');
const { body, validationResult } = require('express-validator');

// NOTE: isMobilePhone requires a locale. Calling it with no argument throws
// "Invalid locale 'undefined'" and turned every registration into a 500.
const registerValidation = [
  body('email').trim().isEmail().withMessage('A valid email is required'),
  body('phone').trim().isMobilePhone('any').withMessage('A valid phone number is required'),
  body('password').isLength({ min: 6 }).withMessage('Password must be at least 6 characters'),
  body('role').isIn(['lender', 'renter', 'both']).withMessage('Role must be lender, renter or both'),
  body('full_name').trim().notEmpty().withMessage('Full name is required'),
];

function normalizeEmail(value) {
  return String(value || '').trim().toLowerCase();
}

async function register(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) {
    return res.status(400).json({ error: errors.array()[0].msg, errors: errors.array() });
  }

  const email = normalizeEmail(req.body.email);
  const phone = String(req.body.phone || '').trim();
  const fullName = String(req.body.full_name || '').trim();
  const { password, role } = req.body;

  const existing = await pool.query('SELECT id FROM users WHERE email = $1 OR phone = $2', [email, phone]);
  if (existing.rows.length) {
    return res.status(409).json({ error: 'An account with this email or phone already exists' });
  }

  const passwordHash = await bcrypt.hash(password, 10);
  try {
    const { rows } = await pool.query(
      `INSERT INTO users (email, phone, password_hash, role, full_name, kyc_status)
       VALUES ($1,$2,$3,$4,$5,'pending')
       RETURNING id, email, phone, full_name, role, kyc_status, created_at`,
      [email, phone, passwordHash, role, fullName]
    );
    const user = rows[0];
    const token = jwt.sign(
      { id: user.id, role: user.role, email: user.email },
      jwtConfig.accessSecret,
      { expiresIn: jwtConfig.accessExpiresIn }
    );
    const refresh = jwt.sign({ id: user.id }, jwtConfig.refreshSecret, { expiresIn: jwtConfig.refreshExpiresIn });
    return res.status(201).json({ user, token, refresh });
  } catch (err) {
    // 23505 = unique_violation (race between the pre-check and insert)
    if (err.code === '23505') {
      return res.status(409).json({ error: 'An account with this email or phone already exists' });
    }
    throw err;
  }
}

async function login(req, res) {
  const email = normalizeEmail(req.body.email);
  const password = req.body.password;
  if (!email || !password) {
    return res.status(400).json({ error: 'Email and password are required' });
  }

  const { rows } = await pool.query('SELECT * FROM users WHERE email = $1', [email]);
  if (!rows.length) return res.status(401).json({ error: 'Invalid email or password' });

  const user = rows[0];
  const match = await bcrypt.compare(String(password), user.password_hash);
  if (!match) return res.status(401).json({ error: 'Invalid email or password' });

  const token = jwt.sign(
    { id: user.id, role: user.role, email: user.email },
    jwtConfig.accessSecret,
    { expiresIn: jwtConfig.accessExpiresIn }
  );
  const refresh = jwt.sign({ id: user.id }, jwtConfig.refreshSecret, { expiresIn: jwtConfig.refreshExpiresIn });

  return res.json({
    user: {
      id: user.id,
      email: user.email,
      phone: user.phone,
      full_name: user.full_name,
      role: user.role,
      kyc_status: user.kyc_status,
      is_admin: user.is_admin === true,
    },
    token,
    refresh,
  });
}

async function kycUpload(req, res) {
  // upload.fields() puts files in req.files (arrays), NOT req.file.
  const files = req.files || {};
  const document = Array.isArray(files.document) ? files.document[0] : undefined;
  const selfie = Array.isArray(files.selfie) ? files.selfie[0] : undefined;

  const documentUrl = document ? `/uploads/${document.filename}` : null;
  const selfieUrl = selfie ? `/uploads/${selfie.filename}` : null;

  if (!documentUrl) {
    return res.status(400).json({ error: 'KYC document is required' });
  }

  await pool.query(
    `UPDATE users SET kyc_document_no = $1, kyc_document_url = $2, kyc_selfie_url = $3, kyc_status = 'pending', updated_at = NOW() WHERE id = $4`,
    [req.body.kyc_document_no || null, documentUrl, selfieUrl, req.user.id]
  );
  return res.json({ message: 'KYC documents submitted; awaiting verification' });
}

async function kycStatus(req, res) {
  const { rows } = await pool.query(
    'SELECT kyc_status, kyc_rejection_reason, kyc_verified_at FROM users WHERE id = $1',
    [req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  return res.json(rows[0]);
}

async function me(req, res) {
  const { rows } = await pool.query(
    `SELECT id, email, phone, full_name, role, kyc_status, kyc_rejection_reason,
            kyc_document_no, kyc_document_url, kyc_selfie_url, kyc_verified_at,
            is_admin, created_at
     FROM users WHERE id = $1`,
    [req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  return res.json(rows[0]);
}

async function refresh(req, res) {
  const { refreshToken } = req.body;
  if (!refreshToken) return res.status(400).json({ error: 'refreshToken is required' });

  let decoded;
  try {
    decoded = jwt.verify(refreshToken, jwtConfig.refreshSecret);
  } catch (err) {
    return res.status(401).json({ error: 'Invalid or expired refresh token' });
  }

  const { rows } = await pool.query(
    'SELECT id, email, phone, full_name, role, kyc_status, is_admin FROM users WHERE id = $1',
    [decoded.id]
  );
  if (!rows.length) return res.status(401).json({ error: 'User not found' });

  const user = rows[0];
  const token = jwt.sign(
    { id: user.id, role: user.role, email: user.email },
    jwtConfig.accessSecret,
    { expiresIn: jwtConfig.accessExpiresIn }
  );
  // Rotation: issue a new refresh token so old ones can be invalidated later.
  const refreshNew = jwt.sign({ id: user.id }, jwtConfig.refreshSecret, { expiresIn: jwtConfig.refreshExpiresIn });
  return res.json({ user, token, refresh: refreshNew });
}

module.exports = { register, login, kycUpload, kycStatus, me, refresh, registerValidation };
