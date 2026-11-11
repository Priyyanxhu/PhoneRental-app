const jwt = require('jsonwebtoken');
const jwtConfig = require('../config/jwt');

/**
 * Resolves the acting user for routes that use the legacy resolver.
 *
 * Priority:
 *   1. Authorization: Bearer <JWT>  -> verified user (real logins)
 *   2. x-user-id header             -> explicit override (legacy/testing only)
 *   3. otherwise                    -> 401 (demo-user fallback was removed;
 *                                      every write must belong to a real user)
 *
 * Previously an implicit demo user (id 11111111-...) owned every anonymous
 * write, which caused ownership 403s for logged-in users and phantom rows.
 */
function resolveUser(req, res, next) {
  const header = req.headers.authorization;
  if (header && header.startsWith('Bearer ')) {
    try {
      const decoded = jwt.verify(header.split(' ')[1], jwtConfig.accessSecret);
      req.user = { id: decoded.id, role: decoded.role, email: decoded.email };
      return next();
    } catch (err) {
      return res.status(401).json({ error: 'Token expired or invalid' });
    }
  }

  if (process.env.NODE_ENV === 'development' && process.env.ALLOW_HEADER_USER_ID === 'true') {
    const headerId = req.headers['x-user-id'];
    if (headerId) {
      req.user = { id: headerId, role: 'both', email: 'header@phonerent.app' };
      return next();
    }
  }

  return res.status(401).json({ error: 'Authentication required' });
}

module.exports = { resolveUser };
