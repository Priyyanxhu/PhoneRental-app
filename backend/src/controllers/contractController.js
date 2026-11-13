const crypto = require('crypto');
const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { calculateRent, computeLockInEndDate, postContractEligibility } = require('../services/rentCalculation');
const { checkRentalVelocity } = require('../services/fraudService');
const { notify, notifyFromTemplate } = require('../services/notificationService');

const contractValidation = [
  body('listing_id').isUUID(),
  body('start_date').isISO8601(),
];

const extendValidation = [
  body('months').isInt({ min: 1, max: 24 }),
];

async function requestRental(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const renterId = req.user.id;
  const { listing_id, start_date } = req.body;
  const insurance = req.body.insurance === true || req.body.insurance === 'true';

  const velocity = await checkRentalVelocity(renterId);
  if (velocity.flagged) {
    return res.status(429).json({ error: 'Too many rental requests. Please try again later.', count: velocity.count });
  }

  const { rows: listing } = await pool.query(
    'SELECT * FROM listings WHERE id = $1 AND status = $2 AND box_verification_status = $3',
    [listing_id, 'active', 'approved']
  );
  if (!listing.length) return res.status(404).json({ error: 'Active, box-verified listing not found' });
  if (listing[0].lender_id === renterId) return res.status(409).json({ error: 'Cannot rent your own phone' });

  const rentCalc = calculateRent(listing[0].purchase_date, listing[0].base_monthly_rent, start_date);
  const lockInEnd = computeLockInEndDate(start_date);
  const insurancePremium = insurance ? Math.round(rentCalc.monthlyRent * 0.05 * 100) / 100 : 0;

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('UPDATE listings SET status = $1 WHERE id = $2', ['rented', listing_id]);
    const { rows } = await client.query(
      `INSERT INTO contracts (listing_id, lender_id, renter_id, start_date, lock_in_end_date, monthly_rent, buyout_price, status, insurance_covered, insurance_premium)
       VALUES ($1,$2,$3,$4,$5,$6,$7,'pending',$8,$9)
       RETURNING *`,
      [listing_id, listing[0].lender_id, renterId, start_date, lockInEnd, rentCalc.monthlyRent, listing[0].buyout_price || null, insurance, insurancePremium]
    );
    await client.query(
      `INSERT INTO escrow (contract_id, amount_held, amount_released, status) VALUES ($1, 0, 0, 'held')`,
      [rows[0].id]
    );
    if (insurance) {
      await client.query(
        `INSERT INTO insurance_policies (contract_id, renter_id, lender_id, coverage_amount, premium_amount, status)
         VALUES ($1, $2, $3, $4, $5, 'active')`,
        [rows[0].id, renterId, listing[0].lender_id, Math.round(rentCalc.monthlyRent * 10 * 100) / 100, insurancePremium]
      );
    }
    await client.query('COMMIT');

    await notifyFromTemplate(
      listing[0].lender_id,
      'contractRequested',
      listing[0].brand,
      listing[0].model
    );

    res.status(201).json({ ...rows[0], monthly_rent_calc: rentCalc });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function acceptContract(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.lender_id, c.renter_id, c.status, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: au3 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin3 = au3[0]?.is_admin === true;
  if (!isAdmin3 && rows[0].lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (rows[0].status !== 'pending') return res.status(409).json({ error: 'Contract not in pending state' });

  const handoffToken = crypto.randomBytes(16).toString('hex');
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET status = 'active', handoff_token = $1, updated_at = NOW() WHERE id = $2 RETURNING *`,
    [handoffToken, contractId]
  );

  await notifyFromTemplate(rows[0].renter_id, 'contractAccepted', rows[0].brand, rows[0].model);
  res.json(updated[0]);
}

async function getMyContracts(req, res) {
  const { role } = req.query;
  let query, params;
  if (role === 'lender') {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.lender_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  } else if (role === 'renter') {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.renter_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  } else {
    query = `SELECT c.*, l.brand, l.model FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.lender_id = $1 OR c.renter_id = $1 ORDER BY c.created_at DESC`;
    params = [req.user.id];
  }
  const { rows } = await pool.query(query, params);
  res.json(rows);
}

async function getContract(req, res) {
  const { rows } = await pool.query(
    `SELECT c.*, l.brand, l.model, l.imei, l.purchase_date, l.base_monthly_rent
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [req.params.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: adminRows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin = adminRows[0]?.is_admin === true;
  if (!isAdmin && rows[0].lender_id !== req.user.id && rows[0].renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  res.json(rows[0]);
}

async function contractEligibility(req, res) {
  const { rows } = await pool.query('SELECT lock_in_end_date, status FROM contracts WHERE id = $1', [req.params.id]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const eligibility = postContractEligibility(rows[0].lock_in_end_date);
  eligibility.contract_status = rows[0].status;
  res.json(eligibility);
}

async function sellPhone(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query('SELECT lender_id, status, lock_in_end_date, buyout_price FROM contracts WHERE id = $1', [contractId]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const elig = postContractEligibility(c.lock_in_end_date);
  if (!elig.canLenderSell) return res.status(409).json({ error: '5-month lock-in not yet completed' });

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('UPDATE contracts SET status = $1, end_date = CURRENT_DATE, updated_at = NOW() WHERE id = $2', ['sold', contractId]);
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['sold', contractId]);
    await client.query('COMMIT');
    res.json({ message: 'Ownership transferred to renter', contract_id: contractId, buyout_price: c.buyout_price });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function returnPhone(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query('SELECT lender_id, status, lock_in_end_date FROM contracts WHERE id = $1', [contractId]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const elig = postContractEligibility(c.lock_in_end_date);
  if (!elig.canLenderRecall) return res.status(409).json({ error: '5-month lock-in not yet completed' });

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('UPDATE contracts SET status = $1, end_date = CURRENT_DATE, updated_at = NOW() WHERE id = $2', ['returned', contractId]);
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['returned', contractId]);
    await client.query('COMMIT');
    res.json({ message: 'Return initiated', contract_id: contractId });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function extendContract(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const contractId = req.params.id;
  const months = Number(req.body.months);
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.end_date, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.renter_id !== req.user.id) return res.status(403).json({ error: 'Only the renter can extend' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const base = c.end_date ? new Date(c.end_date) : new Date();
  base.setMonth(base.getMonth() + months);
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET end_date = $1, updated_at = NOW() WHERE id = $2 RETURNING *`,
    [base.toISOString().split('T')[0], contractId]
  );
  res.json(updated[0]);
}

async function earlyReturn(req, res) {
  const contractId = req.params.id;
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.end_date, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  if (c.renter_id !== req.user.id) return res.status(403).json({ error: 'Only the renter can request an early return' });
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });

  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    await client.query('UPDATE contracts SET status = $1, end_date = CURRENT_DATE, updated_at = NOW() WHERE id = $2', ['returned', contractId]);
    await client.query('UPDATE listings SET status = $1 WHERE id = (SELECT listing_id FROM contracts WHERE id = $2)', ['returned', contractId]);
    await client.query('COMMIT');
    await notifyFromTemplate(c.lender_id, 'checkinComplete', c.brand, c.model);
    res.json({ message: 'Early return requested', contract_id: contractId });
  } catch (err) {
    await client.query('ROLLBACK');
    throw err;
  } finally {
    client.release();
  }
}

async function handoffCheckout(req, res) {
  const contractId = req.params.id;
  const { token } = req.body;
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.handoff_token, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: au1 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin1 = au1[0]?.is_admin === true;
  if (!isAdmin1 && c.renter_id !== req.user.id && c.lender_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  if (c.status !== 'active') return res.status(409).json({ error: 'Contract not active' });
  if (!isAdmin1 && (!c.handoff_token || c.handoff_token !== token)) {
    return res.status(400).json({ error: 'Invalid handoff code' });
  }
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET checked_out_at = NOW(), updated_at = NOW() WHERE id = $1 RETURNING *`,
    [contractId]
  );
  await notify(rows[0].lender_id, 'Device checked out', `The ${c.brand} ${c.model} was checked out.`, 'rental');
  res.json(updated[0]);
}

async function handoffCheckin(req, res) {
  const contractId = req.params.id;
  const { token } = req.body;
  const { rows } = await pool.query(
    `SELECT c.renter_id, c.lender_id, c.status, c.handoff_token, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id WHERE c.id = $1`,
    [contractId]
  );
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const c = rows[0];
  const { rows: au2 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin2 = au2[0]?.is_admin === true;
  if (!isAdmin2 && c.renter_id !== req.user.id && c.lender_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }
  if (!isAdmin2 && (!c.handoff_token || c.handoff_token !== token)) {
    return res.status(400).json({ error: 'Invalid handoff code' });
  }
  const { rows: updated } = await pool.query(
    `UPDATE contracts SET checked_in_at = NOW(), updated_at = NOW() WHERE id = $1 RETURNING *`,
    [contractId]
  );
  res.json(updated[0]);
}

async function returnInspection(req, res) {
  const contractId = req.params.id;
  const { condition_grade, notes } = req.body;
  const allowed = ['excellent', 'good', 'fair', 'poor'];
  if (condition_grade && !allowed.includes(condition_grade)) {
    return res.status(400).json({ error: 'Invalid condition grade' });
  }
  const { rows } = await pool.query('SELECT lender_id, status FROM contracts WHERE id = $1', [contractId]);
  if (!rows.length) return res.status(404).json({ error: 'Contract not found' });
  const { rows: au3 } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
  const isAdmin3 = au3[0]?.is_admin === true;
  if (!isAdmin3 && rows[0].lender_id !== req.user.id) return res.status(403).json({ error: 'Not lender' });

  const { rows: updated } = await pool.query(
    `UPDATE contracts SET return_condition_grade = $1, return_notes = $2, updated_at = NOW()
     WHERE id = $3 RETURNING *`,
    [condition_grade || null, notes || null, contractId]
  );
  res.json(updated[0]);
}

module.exports = {
  requestRental, acceptContract, getMyContracts, getContract, contractEligibility,
  sellPhone, returnPhone, extendContract, earlyReturn, handoffCheckout, handoffCheckin,
  returnInspection, contractValidation, extendValidation,
};
