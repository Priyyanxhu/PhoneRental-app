// Debug: compare contract lender_id vs JWT-decoded user id for lender1.
require('dotenv').config();
const jwt = require('jsonwebtoken');
const jwtConfig = require('./src/config/jwt');
const { pool } = require('./src/config/db');

async function main() {
  const { rows: users } = await pool.query(
    `SELECT id, email, full_name FROM users WHERE email IN ('lender1@test.app','renter1@test.app')`
  );
  console.log('users:', JSON.stringify(users, null, 2));

  const { rows: contracts } = await pool.query(
    `SELECT c.id, c.lender_id, c.renter_id, c.status, l.brand, l.model, l.lender_id AS listing_lender_id
       FROM contracts c JOIN listings l ON l.id = c.listing_id
      ORDER BY c.created_at DESC LIMIT 5`
  );
  console.log('contracts:', JSON.stringify(contracts, null, 2));

  // sign a token like login does, and verify what authenticate() would decode
  const lender = users.find((u) => u.email === 'lender1@test.app');
  if (lender) {
    const token = jwt.sign({ id: lender.id, role: 'both', email: lender.email }, jwtConfig.accessSecret, { expiresIn: jwtConfig.accessExpiresIn });
    const decoded = jwt.verify(token, jwtConfig.accessSecret);
    console.log('decoded.id  =', decoded.id, typeof decoded.id);
    const c = contracts[0];
    if (c) console.log('lender_id   =', c.lender_id, typeof c.lender_id, 'match =', decoded.id === c.lender_id);
  }
  await pool.end();
}
main().catch((e) => { console.error('ERR', e.message); process.exit(1); });
