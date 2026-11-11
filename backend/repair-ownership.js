// Repair rows created while resolveUser ignored the Bearer token:
// reassign the demo-owned test listing + contract to lender1.
require('dotenv').config();
const { pool } = require('./src/config/db');

async function main() {
  const { rows: [lender] } = await pool.query(
    `SELECT id FROM users WHERE email = 'lender1@test.app'`
  );
  if (!lender) { console.error('lender1 not found'); process.exit(1); }

  const l = await pool.query(
    `UPDATE listings SET lender_id = $1, updated_at = NOW()
      WHERE lender_id = '11111111-1111-1111-1111-111111111111'
        AND id = 'a29abd14-9d1f-49d3-b928-1c71d542cdfc'
      RETURNING id, lender_id`,
    [lender.id]
  );
  const c = await pool.query(
    `UPDATE contracts SET lender_id = $1, updated_at = NOW()
      WHERE lender_id = '11111111-1111-1111-1111-111111111111'
        AND id = '96450eff-6b64-4561-9285-0f845f3f9da2'
      RETURNING id, lender_id, status`,
    [lender.id]
  );
  console.log('listing repaired:', JSON.stringify(l.rows));
  console.log('contract repaired:', JSON.stringify(c.rows));
  await pool.end();
}
main().catch((e) => { console.error('FAIL', e.message); process.exit(1); });
