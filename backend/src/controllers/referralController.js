const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');

async function redeemReferral(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });
  const { code } = req.body;

  const referrerId = String(code || '').trim();
  if (!referrerId) return res.status(400).json({ error: 'Referral code is required' });
  if (referrerId === req.user.id) return res.status(400).json({ error: 'You cannot refer yourself' });

  const { rows: referrerRows } = await pool.query('SELECT id FROM users WHERE id = $1', [referrerId]);
  if (!referrerRows.length) return res.status(404).json({ error: 'Referral code not found' });

  const { rows: existing } = await pool.query(
    'SELECT id FROM referrals WHERE referrer_id = $1 AND referee_id = $2',
    [referrerId, req.user.id]
  );
  if (existing.length) return res.status(409).json({ error: 'Referral already redeemed' });

  const reward = 20;
  const result = await pool.query(
    `INSERT INTO referrals (referrer_id, referee_id, code, status, reward_amount) VALUES ($1, $2, $3, 'pending', $4) RETURNING *`,
    [referrerId, req.user.id, referrerId, reward]
  );
  res.status(201).json(result.rows[0]);
}

async function listMine(req, res) {
  const { rows } = await pool.query(
    'SELECT * FROM referrals WHERE referrer_id = $1 ORDER BY created_at DESC',
    [req.user.id]
  );
  res.json(rows);
}

module.exports = { redeemReferral, listMine };
