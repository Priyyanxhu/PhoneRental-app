/**
 * Phone catalog service: search & retrieve phone models for listing auto-population.
 */
const { pool } = require('../config/db');

async function searchPhones({ q, brand, limit = 20, offset = 0 }) {
  let query = `SELECT * FROM phone_models WHERE is_active = TRUE`;
  const params = [];
  let idx = 1;

  if (q) {
    query += ` AND (brand ILIKE $${idx} OR model ILIKE $${idx})`;
    params.push(`%${q}%`);
    idx++;
  }
  if (brand) {
    query += ` AND brand ILIKE $${idx}`;
    params.push(`%${brand}%`);
    idx++;
  }

  query += ` ORDER BY brand, model LIMIT $${idx} OFFSET $${idx + 1}`;
  params.push(limit, offset);

  const { rows } = await pool.query(query, params);
  return rows;
}

async function getPhoneById(id) {
  const { rows } = await pool.query('SELECT * FROM phone_models WHERE id = $1', [id]);
  return rows[0];
}

async function seedCatalog(models = []) {
  // Idempotent seed helper (call once in migration/dev)
  const client = await pool.connect();
  try {
    await client.query('BEGIN');
    for (const m of models) {
      await client.query(
        `INSERT INTO phone_models (brand, model, display_name, specs, image_url, launch_year)
         VALUES ($1,$2,$3,$4,$5,$6)
         ON CONFLICT DO NOTHING`,
        [m.brand, m.model, m.display_name, m.specs || {}, m.image_url, m.launch_year]
      );
    }
    await client.query('COMMIT');
  } catch (e) {
    await client.query('ROLLBACK');
    throw e;
  } finally {
    client.release();
  }
}

module.exports = { searchPhones, getPhoneById, seedCatalog };
