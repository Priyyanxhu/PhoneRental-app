const { pool } = require('../config/db');

async function hasDuplicateActiveImei(imei) {
  const { rows } = await pool.query(
    `SELECT id FROM listings WHERE imei = $1 AND status IN ('active','rented','pending_box_verification')`,
    [imei]
  );
  return rows.length > 0;
}

async function checkRentalVelocity(renterId, options = {}) {
  const windowHours = options.windowHours || 24;
  const maxRequests = options.maxRequests || 5;
  const { rows } = await pool.query(
    `SELECT COUNT(*)::int AS count FROM contracts
     WHERE renter_id = $1 AND created_at >= NOW() - ($2 * INTERVAL '1 hour')`,
    [renterId, windowHours]
  );
  const count = rows[0] ? rows[0].count : 0;
  return { flagged: count >= maxRequests, count, windowHours, maxRequests };
}

module.exports = { hasDuplicateActiveImei, checkRentalVelocity };
