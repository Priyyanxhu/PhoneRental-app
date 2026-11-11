const jwt = require('jsonwebtoken');
const { pool } = require('../config/db');
const jwtConfig = require('../config/jwt');

function authenticate(req, res, next) {
  const header = req.headers.authorization;
  if (!header || !header.startsWith('Bearer ')) {
    return res.status(401).json({ error: 'Missing or invalid Authorization header' });
  }
  const token = header.split(' ')[1];
  try {
    const decoded = jwt.verify(token, jwtConfig.accessSecret);
    req.user = { id: decoded.id, role: decoded.role, email: decoded.email };
    next();
  } catch (err) {
    return res.status(401).json({ error: 'Token expired or invalid' });
  }
}

function authorize(...roles) {
  return (req, res, next) => {
    if (!req.user || !roles.includes(req.user.role)) {
      return res.status(403).json({ error: 'Insufficient role' });
    }
    next();
  };
}

async function requireKycVerified(req, res, next) {
  const { rows } = await pool.query('SELECT kyc_status FROM users WHERE id = $1', [req.user.id]);
  if (!rows.length) return res.status(404).json({ error: 'User not found' });
  if (rows[0].kyc_status !== 'verified') {
    return res.status(403).json({ error: 'KYC verification required' });
  }
  next();
}

async function requireBoxVerification(req, res, next) {
  const { id } = req.params;
  const { rows } = await pool.query(
    'SELECT box_verification_status, status FROM listings WHERE id = $1 AND lender_id = $2',
    [id, req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Listing not found' });
  const listing = rows[0];
  if (listing.box_verification_status !== 'approved') {
    return res.status(403).json({ error: 'Box verification required before publishing' });
  }
  next();
}

module.exports = { authenticate, authorize, requireKycVerified, requireBoxVerification };
