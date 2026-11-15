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
    total_earned: Number(earnings[0]?.total_earned || 0),
    collected: Number(earnings[0]?.collected || 0),
    active_contracts: active[0]?.count || 0,
    listings: listings[0] || { total: 0, active: 0, rented: 0, sold: 0 },
    defaults: { count: defaults[0]?.count || 0, late_fees: Number(defaults[0]?.late_fees || 0) },
    buybacks: buybacks[0]?.count || 0,
    recent_transactions: recent,
  });
}

async function renterDashboard(req, res) {
  const renterId = req.user.id;
  const { rows: activeContracts } = await pool.query(
    `SELECT c.*, l.brand, l.model, l.ram, l.storage, l.color, l.imei
     FROM contracts c
     JOIN listings l ON l.id = c.listing_id
     WHERE c.renter_id = $1 AND c.status = 'active'
     ORDER BY c.created_at DESC`,
    [renterId]
  );
  const { rows: txns } = await pool.query(
    `SELECT t.*, l.brand, l.model
     FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE t.renter_id = $1
     ORDER BY t.due_date DESC`,
    [renterId]
  );

  const activeCount = activeContracts.length;
  const monthlyRentTotal = activeContracts.reduce((s, c) => s + Number(c.monthly_rent || 0), 0);
  const securityDepositsHeld = activeContracts.reduce((s, c) => s + (Number(c.monthly_rent || 0) * 2), 0);
  const totalPaid = txns.filter((t) => t.status === 'paid').reduce((s, t) => s + Number(t.amount || 0), 0);
  const upcomingPayments = txns.filter((t) => t.status === 'pending' || t.status === 'late');

  res.json({
    active_rentals: activeCount,
    monthly_rent_total: monthlyRentTotal,
    security_deposits_held: securityDepositsHeld,
    total_paid: totalPaid,
    active_devices: activeContracts,
    upcoming_payments: upcomingPayments,
  });
}

async function userSummary(req, res) {
  const userId = req.user.id;
  const { rows: contracts } = await pool.query(
    `SELECT c.*, l.brand, l.model
     FROM contracts c
     JOIN listings l ON l.id = c.listing_id
     WHERE c.lender_id = $1 OR c.renter_id = $1`,
    [userId]
  );
  const { rows: txns } = await pool.query(
    `SELECT t.* FROM transactions t
     JOIN contracts c ON c.id = t.contract_id
     WHERE t.renter_id = $1 OR t.lender_id = $1`,
    [userId]
  );

  const lenderContracts = contracts.filter((c) => c.lender_id === userId && c.status === 'active');
  const renterContracts = contracts.filter((c) => c.renter_id === userId && c.status === 'active');
  const monthlyEarnings = lenderContracts.reduce((s, c) => s + Number(c.monthly_rent || 0), 0);
  const monthlyExpenses = renterContracts.reduce((s, c) => s + Number(c.monthly_rent || 0), 0);
  const totalReceived = txns.filter((t) => t.lender_id === userId && t.status === 'paid').reduce((s, t) => s + Number(t.amount || 0), 0);
  const totalPaid = txns.filter((t) => t.renter_id === userId && t.status === 'paid').reduce((s, t) => s + Number(t.amount || 0), 0);

  res.json({
    active_leased_devices: lenderContracts.length,
    active_rented_devices: renterContracts.length,
    monthly_income: monthlyEarnings,
    monthly_rent: monthlyExpenses,
    total_received: totalReceived,
    total_paid: totalPaid,
    escrow_balance: renterContracts.reduce((s, c) => s + (Number(c.monthly_rent || 0) * 2), 0),
  });
}

module.exports = { lenderDashboard, renterDashboard, userSummary };
