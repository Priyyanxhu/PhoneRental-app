const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate, authorize } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');

const disputeValidation = [
  body('contract_id').isUUID(),
  body('reason').isString().trim().isLength({ min: 5, max: 2000 }),
  body('evidence_urls').optional().isArray(),
];

async function createDispute(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { contract_id, reason, evidence_urls } = req.body;
  const contractId = req.params.contract_id || contract_id;

  const { rows: contractRows } = await pool.query(
    'SELECT id, lender_id, renter_id FROM contracts WHERE id = $1',
    [contractId]
  );
  if (!contractRows.length) return res.status(404).json({ error: 'Contract not found' });
  const contract = contractRows[0];
  if (contract.lender_id !== req.user.id && contract.renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }

  const result = await pool.query(
    `INSERT INTO disputes (contract_id, raised_by, against_id, reason, evidence_urls, status)
     VALUES ($1, $2, $3, $4, $5, 'open') RETURNING *`,
    [contractId, req.user.id, isRenterOrLender(contract, req.user.id), reason, evidence_urls || []]
  );
  res.status(201).json(result.rows[0]);
}

function isRenterOrLender(contract, userId) {
  return contract.lender_id === userId ? contract.renter_id : contract.lender_id;
}

async function listMyDisputes(req, res) {
  const { rows } = await pool.query(
    `SELECT d.*, c.listing_id AS contract_listing_id FROM disputes d
     JOIN contracts c ON c.id = d.contract_id
     WHERE d.raised_by = $1 OR d.against_id = $1
     ORDER BY d.created_at DESC`,
    [req.user.id]
  );
  res.json(rows);
}

async function resolveDispute(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { resolution, outcome } = req.body;
  const status = outcome === 'rejected' ? 'rejected' : 'resolved';
  const { rows } = await pool.query(
    `UPDATE disputes SET status = $1, resolution = $2, resolved_by = $3, resolved_at = NOW()
     WHERE id = $4 RETURNING *`,
    [status, resolution || null, req.user.id, req.params.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Dispute not found' });
  res.json(rows[0]);
}

module.exports = { createDispute, listMyDisputes, resolveDispute, disputeValidation };
