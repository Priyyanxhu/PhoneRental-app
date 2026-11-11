const { pool } = require('../config/db');

async function lenderDashboard(req, res) {
  const lenderId = req.user.id;
  const { rows: earnings } = await pool.query(
    `SELECT COALESCE(SUM(amount), 0)::numeric AS total_earned,
            COALESCE(SUM(CASE WHEN status = 'paid' THEN amount ELSE 0 END), 0)::numeric AS collected
     FROM transactions WHERE lender_id = $1`,
    [lenderId]
  );
  const { rows: active } = await pool.query(
    `SELECT COUNT(*)::int AS count FROM contracts WHERE lender_id = $1 AND status = 'active'`,
    [lenderId]
  );
  const { rows: listings } = await pool.query(
    `SELECT COUNT(*)::int AS total,
            COUNT(*) FILTER (WHERE status = 'active')::int AS active,
            COUNT(*) FILTER (WHERE status = 'rented')::int AS rented,
            COUNT(*) FILTER (WHERE status = 'sold')::int AS sold
     FROM listings WHERE lender_id = $1`,
    [lenderId]
  );
  const { rows: defaults } = await pool.query(
    `SELECT COUNT(*)::int AS count, COALESCE(SUM(late_fee), 0)::numeric AS late_fees
     FROM transactions WHERE lender_id = $1 AND status = 'late'`,
    [lenderId]
  );
  const { rows: buybacks } = await pool.query(
    `SELECT COUNT(*)::int AS count FROM contracts WHERE lender_id = $1 AND status = 'sold'`,
    [lenderId]
  );
  const { rows: recent } = await pool.query(
    `SELECT t.id, t.amount, t.status, t.due_date, t.paid_at, l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.lender_id = $1 ORDER BY t.created_at DESC LIMIT 20`,
    [lenderId]
  );

  res.json({
    total_earned: Number(earnings[0].total_earned),
    collected: Number(earnings[0].collected),
    active_contracts: active[0].count,
    listings: listings[0],
    defaults: { count: defaults[0].count, late_fees: Number(defaults[0].late_fees) },
    buybacks: buybacks[0].count,
    recent_transactions: recent,
  });
}

module.exports = { lenderDashboard };
