const { pool } = require('../config/db');
const asyncHandler = require('../middleware/asyncHandler');

async function getUserDeliveries(req, res) {
  try {
    const userId = req.user.id;
    const { status } = req.query;

    let query = `
      SELECT c.id as contract_id, c.status, c.start_date, c.end_date, c.lock_in_end_date,
             l.id as listing_id, l.brand, l.model, l.imei, l.base_monthly_rent,
             u_lender.full_name as lender_name, u_lender.upi_id as lender_upi,
             u_renter.full_name as renter_name, u_renter.upi_id as renter_upi,
             s.waybill, s.status as shipment_status, s.carrier, s.assigned_at
      FROM contracts c
      JOIN listings l ON l.id = c.listing_id
      JOIN users u_lender ON u_lender.id = c.lender_id
      JOIN users u_renter ON u_renter.id = c.renter_id
      LEFT JOIN shipments s ON s.listing_id = l.id
      WHERE c.lender_id = $1 OR c.renter_id = $1
    `;

    const params = [userId];
    if (status) {
      query += ` AND c.status = $${params.length + 1}`;
      params.push(status);
    }

    query += ` ORDER BY c.created_at DESC LIMIT 50`;

    const { rows } = await pool.query(query, params);
    res.json(rows);
  } catch (err) {
    res.status(500).json({ error: 'Failed to fetch deliveries', details: err.message });
  }
}

async function updateDeliveryAddress(req, res) {
  const userId = req.user.id;
  const { address, landmark, pincode, phone } = req.body;

  if (!address || !pincode) {
    return res.status(400).json({ error: 'Address and pincode are required' });
  }

  try {
    const { rows } = await pool.query(
      `UPDATE users 
       SET delivery_address = $1, delivery_landmark = $2, delivery_pincode = $3, delivery_phone = $4, updated_at = NOW()
       WHERE id = $5 RETURNING delivery_address, delivery_landmark, delivery_pincode, delivery_phone`,
      [address, landmark || null, pincode, phone || null, userId]
    );

    if (!rows.length) {
      return res.status(404).json({ error: 'User not found' });
    }

    res.json({ success: true, delivery_address: rows[0] });
  } catch (err) {
    res.status(500).json({ error: 'Failed to update delivery address', details: err.message });
  }
}

async function cancelDeliveryOrder(req, res) {
  const { contractId } = req.params;
  const userId = req.user.id;

  try {
    const client = await pool.connect();
    await client.query('BEGIN');

    const contractCheck = await client.query(
      `SELECT c.id, c.status, c.renter_id, c.lender_id
       FROM contracts c
       WHERE c.id = $1`,
      [contractId]
    );

    if (!contractCheck.rows.length) {
      await client.query('ROLLBACK');
      return res.status(404).json({ error: 'Contract not found' });
    }

    const contract = contractCheck.rows[0];
    if (contract.renter_id !== userId && contract.lender_id !== userId) {
      await client.query('ROLLBACK');
      return res.status(403).json({ error: 'Not authorized to cancel this contract' });
    }

    if (contract.status !== 'active' && contract.status !== 'pending') {
      await client.query('ROLLBACK');
      return res.status(400).json({ error: 'Contract cannot be cancelled in this status' });
    }

    await client.query(
      `UPDATE contracts SET status = 'cancelled', updated_at = NOW() WHERE id = $1`,
      [contractId]
    );

    await client.query('COMMIT');
    res.json({ success: true, message: 'Delivery order cancelled successfully' });
  } catch (err) {
    await client.query('ROLLBACK');
    res.status(500).json({ error: 'Failed to cancel delivery', details: err.message });
  } finally {
    client.release();
  }
}

module.exports = {
  getUserDeliveries,
  updateDeliveryAddress,
  cancelDeliveryOrder
};