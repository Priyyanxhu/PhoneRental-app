const jwt = require('jsonwebtoken');
const { pool } = require('../config/db');
const jwtConfig = require('../config/jwt');

const SESSION_COOKIE = 'phonerent_session';

function parseCookie(cookieHeader, name) {
  if (!cookieHeader) return null;
  const parts = String(cookieHeader).split(';');
  for (const part of parts) {
    const eq = part.indexOf('=');
    if (eq <= 0) continue;
    const key = part.slice(0, eq).trim();
    if (key === name) {
      try {
        return decodeURIComponent(part.slice(eq + 1).trim());
      } catch (_) {
        return part.slice(eq + 1).trim();
      }
    }
  }
  return null;
}

function shouldUseSecureCookie(req) {
  return Boolean(
    process.env.NODE_ENV === 'production' ||
    (req && (req.secure || req.headers['x-forwarded-proto'] === 'https'))
  );
}

function setSessionCookie(res, req, token) {
  res.cookie(SESSION_COOKIE, token, {
    httpOnly: true,
    sameSite: 'strict',
    secure: shouldUseSecureCookie(req),
    maxAge: 15 * 60 * 1000,
    path: '/',
  });
}

function clearSessionCookie(res, req) {
  res.clearCookie(SESSION_COOKIE, {
    httpOnly: true,
    sameSite: 'strict',
    secure: shouldUseSecureCookie(req),
    path: '/',
  });
}

function authenticate(req, res, next) {
  const header = req.headers.authorization;
  let token = null;
  if (header && header.startsWith('Bearer ')) {
    token = header.split(' ')[1];
  } else {
    token = parseCookie(req.headers.cookie, SESSION_COOKIE);
  }
  if (!token) {
    return res.status(401).json({ error: 'Authentication required' });
  }
  try {
    const decoded = jwt.verify(token, jwtConfig.accessSecret);
    if (decoded.purpose === 'mfa_challenge') {
      return res.status(401).json({ error: 'Multi-factor verification required' });
    }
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

module.exports = {
  authenticate,
  authorize,
  requireKycVerified,
  requireBoxVerification,
  setSessionCookie,
  clearSessionCookie,
};
