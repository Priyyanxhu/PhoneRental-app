#!/usr/bin/env node
/**
 * Seeds (or updates) a local admin account for the web admin panel.
 *
 * Usage:
 *   node scripts/seed-admin.js [email] [password]
 * Defaults: admin@phonerent.app / Admin@123456
 */
require('dotenv').config();
const bcrypt = require('bcryptjs');
const { pool } = require('../src/config/db');

const email = (process.argv[2] || 'admin@phonerent.app').toLowerCase();
const password = process.argv[3] || 'Admin@123456';

async function main() {
  const hash = await bcrypt.hash(password, 10);
  const { rows } = await pool.query(
    `INSERT INTO users (email, phone, password_hash, full_name, role, kyc_status, is_admin, kyc_verified_at)
     VALUES ($1, $2, $3, $4, 'both', 'verified', TRUE, NOW())
     ON CONFLICT (email) DO UPDATE
       SET password_hash = EXCLUDED.password_hash,
           is_admin = TRUE,
           kyc_status = 'verified',
           updated_at = NOW()
     RETURNING id, email, full_name, is_admin, kyc_status`,
    [email, '9000000001', hash, 'Admin User']
  );
  console.log('Admin ready:', JSON.stringify(rows[0], null, 2));
  console.log(`Login -> email: ${email}  password: ${password}`);
  await pool.end();
}

main().catch((err) => {
  console.error('Seed failed:', err.message);
  process.exit(1);
});
