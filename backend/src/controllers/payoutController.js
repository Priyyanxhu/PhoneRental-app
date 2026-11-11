const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');

const payoutValidation = [
  body('amount').optional().isNumeric(),
];

async function initiate(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { amount } = req.body;
  const { rows: lenderRows } = await pool.query(
    'SELECT id, full_name FROM users WHERE id = $1',
    [req.user.id]
  );
  if (!lenderRows.length) return res.status(404).json({ error: 'User not found' });

  const payoutAmount = amount ? Number(amount) : 0;
  const result = await pool.query(
    `INSERT INTO payout_requests (lender_id, amount, status) VALUES ($1, $2, 'pending') RETURNING *`,
    [req.user.id, payoutAmount]
  );
  res.status(201).json(result.rows[0]);
}

async function listMine(req, res) {
  const { rows } = await pool.query(
    'SELECT * FROM payout_requests WHERE lender_id = $1 ORDER BY created_at DESC',
    [req.user.id]
  );
  res.json(rows);
}

module.exports = { initiate, listMine, payoutValidation };
