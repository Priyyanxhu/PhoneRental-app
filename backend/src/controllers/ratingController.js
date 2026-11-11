const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');

const ratingValidation = [
  body('contract_id').isUUID(),
  body('rating').isInt({ min: 1, max: 5 }),
  body('category').optional().isIn(['device', 'communication', 'timeliness', 'overall']),
];

async function submitRating(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { contract_id, rating, review, category } = req.body;
  const contractId = req.params.contract_id || contract_id;

  const { rows: contractRows } = await pool.query(
    'SELECT id, lender_id, renter_id, status FROM contracts WHERE id = $1',
    [contractId]
  );
  if (!contractRows.length) return res.status(404).json({ error: 'Contract not found' });
  const contract = contractRows[0];
  const isRenter = contract.renter_id === req.user.id;
  const isLender = contract.lender_id === req.user.id;
  if (!isRenter && !isLender) return res.status(403).json({ error: 'Not a party to this contract' });
  if (contract.status === 'pending' || contract.status === 'active') {
    return res.status(409).json({ error: 'Ratings can only be submitted for completed rentals' });
  }

  const result = await pool.query(
    `INSERT INTO ratings (contract_id, rater_id, ratee_id, rating, review, category)
     VALUES ($1, $2, $3, $4, $5, $6)
     ON CONFLICT (contract_id, rater_id) DO NOTHING
     RETURNING id, contract_id, rater_id, ratee_id, rating, review, category, created_at`,
    [contractId, req.user.id, isRenter ? contract.lender_id : contract.renter_id, rating, review || null, category || 'overall']
  );
  if (!result.rows.length) return res.status(409).json({ error: 'You have already rated this rental' });
  res.status(201).json(result.rows[0]);
}

async function getUserRatings(req, res) {
  const { rows } = await pool.query(
    `SELECT r.*, u.full_name AS ratee_name, l.brand, l.model
     FROM ratings r
     JOIN users u ON u.id = r.ratee_id
     JOIN contracts c ON c.id = r.contract_id
     JOIN listings l ON l.id = c.listing_id
     WHERE r.ratee_id = $1
     ORDER BY r.created_at DESC`,
    [req.params.userId]
  );
  const avg = rows.length ? rows.reduce((sum, r) => sum + Number(r.rating), 0) / rows.length : 0;
  res.json({ ratings: rows, average: avg, count: rows.length });
}

module.exports = { submitRating, getUserRatings, ratingValidation };
