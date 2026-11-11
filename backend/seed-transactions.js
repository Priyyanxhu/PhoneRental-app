// Seed paid + late transactions for a contract so the admin panel has
// real ledger data to display (paid vs bakaya rent).
// Usage: node seed-transactions.js <contractId>
require('dotenv').config();
const { pool } = require('./src/config/db');

const contractId = process.argv[2];
if (!contractId) { console.error('contract id required'); process.exit(1); }

async function main() {
  const { rows } = await pool.query(
    'SELECT id, renter_id, lender_id, monthly_rent FROM contracts WHERE id = $1',
    [contractId]
  );
  if (!rows.length) { console.error('contract not found'); process.exit(1); }
  const c = rows[0];
  const rent = Number(c.monthly_rent);

  await pool.query(
    `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, paid_at, gateway, gateway_order_id)
     VALUES ($1,$2,$3,$4,'2026-10-09','paid','2026-10-09T10:00:00Z','razorpay','seed_paid'),
            ($1,$2,$3,$4,'2026-11-09','late',NULL,'razorpay','seed_late')
     ON CONFLICT DO NOTHING`,
    [c.id, c.renter_id, c.lender_id, rent]
  );

  // keep contracts.total_paid in sync with the paid installment
  await pool.query(
    `UPDATE contracts SET total_paid = (
        SELECT COALESCE(SUM(amount + late_fee),0) FROM transactions
        WHERE contract_id = $1 AND status = 'paid'
      ), updated_at = NOW() WHERE id = $1`,
    [c.id]
  );

  const { rows: txns } = await pool.query(
    `SELECT amount, due_date, status, late_fee FROM transactions WHERE contract_id = $1 ORDER BY due_date`,
    [c.id]
  );
  console.log('seeded transactions:', JSON.stringify(txns, null, 2));
  await pool.end();
}
main().catch((e) => { console.error('FAIL', e.message); process.exit(1); });
