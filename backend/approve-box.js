// Approve box verification for a listing (simulates admin box approval).
// Usage: node approve-box.js <listingId>
require('dotenv').config();
const { pool } = require('./src/config/db');

const id = process.argv[2];
if (!id) { console.error('listing id required'); process.exit(1); }

pool.query(
  `UPDATE listings
      SET box_photo_url = COALESCE(box_photo_url, '/uploads/box.jpg'),
          box_verification_status = 'approved',
          box_verified_at = NOW()
    WHERE id = $1
    RETURNING id, status, box_verification_status`,
  [id]
).then((r) => {
  if (!r.rows.length) { console.error('FAIL listing not found'); process.exit(1); }
  console.log('box approved OK', JSON.stringify(r.rows[0]));
  return pool.end();
}).catch((e) => {
  console.error('FAIL', e.message);
  process.exit(1);
});
