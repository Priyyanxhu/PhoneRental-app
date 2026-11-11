require('dotenv').config({ path: 'D:/Project_01/backend/.env' });
const { pool } = require('D:/Project_01/backend/src/config/db');

async function main() {
  try {
    const t = await pool.query("SELECT table_name FROM information_schema.tables WHERE table_schema='public' ORDER BY table_name");
    console.log('TABLES:', t.rows.map(r => r.table_name).join(', '));

    const uc = await pool.query("SELECT column_name FROM information_schema.columns WHERE table_name='users' ORDER BY ordinal_position");
    console.log('USERS COLS:', uc.rows.map(r => r.column_name).join(', '));

    const cc = await pool.query("SELECT column_name FROM information_schema.columns WHERE table_name='contracts' ORDER BY ordinal_position");
    console.log('CONTRACTS COLS:', cc.rows.map(r => r.column_name).join(', '));

    const lc = await pool.query("SELECT column_name FROM information_schema.columns WHERE table_name='listings' ORDER BY ordinal_position");
    console.log('LISTINGS COLS:', lc.rows.map(r => r.column_name).join(', '));

    const users = await pool.query('SELECT email, full_name, role, kyc_status FROM users ORDER BY created_at ASC LIMIT 30');
    console.log('USERS:', JSON.stringify(users.rows, null, 2));
  } catch (e) {
    console.error('ERR', e.code, e.message);
  } finally {
    await pool.end();
  }
}
main();
