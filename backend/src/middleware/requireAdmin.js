const { pool } = require('../config/db');

async function requireAdmin(req, res, next) {
  try {
    const { rows } = await pool.query('SELECT is_admin, admin_role, admin_permissions, is_banned FROM users WHERE id = $1', [req.user.id]);
    if (!rows.length || !rows[0].is_admin) {
      return res.status(403).json({ error: 'Admin access required' });
    }
    if (rows[0].is_banned) {
      return res.status(403).json({ error: 'Admin account has been suspended' });
    }
    req.user.is_admin = true;
    req.user.admin_role = rows[0].admin_role || 'super_admin';
    req.user.admin_permissions = rows[0].admin_permissions || [];
    next();
  } catch (err) {
    next(err);
  }
}

function requireRole(...allowedRoles) {
  return (req, res, next) => {
    if (!req.user || !req.user.is_admin) {
      return res.status(403).json({ error: 'Admin access required' });
    }
    const currentRole = req.user.admin_role || 'super_admin';
    // super_admin always has access to all admin routes
    if (currentRole === 'super_admin') {
      return next();
    }
    if (allowedRoles.includes(currentRole)) {
      return next();
    }
    return res.status(403).json({
      error: `Access denied. Requires one of roles: [${allowedRoles.join(', ')}]. Current role: ${currentRole}`
    });
  };
}

module.exports = { requireAdmin, requireRole };
