const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate, requireKycVerified } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');

const insuranceValidation = [
  body('covered').isBoolean(),
];

async function optIn(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { contract_id, covered, coverage_amount } = req.body;
  const contractId = req.params.contract_id || contract_id;

  const { rows: contractRows } = await pool.query(
    'SELECT id, lender_id, renter_id, monthly_rent, status FROM contracts WHERE id = $1',
    [contractId]
  );
  if (!contractRows.length) return res.status(404).json({ error: 'Contract not found' });
  const contract = contractRows[0];
  if (contract.renter_id !== req.user.id) return res.status(403).json({ error: 'Not the renter' });
  if (contract.status !== 'active') return res.status(409).json({ error: 'Insurance can only be added to an active rental' });

  if (!covered) {
    await pool.query('DELETE FROM insurance_policies WHERE contract_id = $1', [contractId]);
    return res.json({ message: 'Insurance removed' });
  }

  const coverage = Number(coverage_amount) || Math.round(Number(contract.monthly_rent) * 10 * 100) / 100;
  const premium = Math.round(Number(contract.monthly_rent) * 0.05 * 100) / 100;

  const result = await pool.query(
    `INSERT INTO insurance_policies (contract_id, renter_id, lender_id, coverage_amount, premium_amount, status)
     VALUES ($1, $2, $3, $4, $5, 'active') RETURNING *`,
    [contractId, req.user.id, contract.lender_id, coverage, premium]
  );
  res.status(201).json(result.rows[0]);
}

async function listMine(req, res) {
  const { rows } = await pool.query(
    `SELECT i.*, c.lender_id, c.renter_id FROM insurance_policies i
     JOIN contracts c ON c.id = i.contract_id
     WHERE i.renter_id = $1 OR i.lender_id = $1
     ORDER BY i.created_at DESC`,
    [req.user.id]
  );
  res.json(rows);
}

module.exports = { optIn, listMine, insuranceValidation };
