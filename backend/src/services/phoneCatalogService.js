/**
 * Phone catalog service: search & retrieve phone models for listing auto-population.
 */
const fs = require('fs');
const path = require('path');
const { pool } = require('../config/db');

function getFallbackPhones() {
  try {
    const catalogPath = path.join(__dirname, '..', 'config', 'catalogPhonesData.json');
    if (fs.existsSync(catalogPath)) {
      return JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
    }
  } catch (_) {}
  return [];
}

async function searchPhones({ q, brand, limit = 250, offset = 0 }) {
  let query = `SELECT * FROM phone_models`;
  const params = [];
  let idx = 1;

  if (q) {
    query += ` WHERE (brand ILIKE $${idx} OR model ILIKE $${idx})`;
    params.push(`%${q}%`);
    idx++;
  }
  if (brand) {
    query += `${q ? ' AND' : ' WHERE'} brand ILIKE $${idx}`;
    params.push(`%${brand}%`);
    idx++;
  }

  query += ` ORDER BY brand, model LIMIT $${idx} OFFSET $${idx + 1}`;
  params.push(limit, offset);

  let rows = [];
  try {
    const res = await pool.query(query, params);
    rows = res.rows || [];
  } catch (_) {}

  if (!rows || rows.length === 0) {
    let all = getFallbackPhones();
    if (q) {
      const qLower = q.toLowerCase();
      all = all.filter((p) => p.brand?.toLowerCase().includes(qLower) || p.model?.toLowerCase().includes(qLower));
    }
    if (brand) {
      const bLower = brand.toLowerCase();
      all = all.filter((p) => p.brand?.toLowerCase().includes(bLower));
    }
    return all.slice(offset, offset + limit);
  }

  return (rows || []).map((p) => {
    let s = p.specs;
    if (typeof s === 'string') {
      try { s = JSON.parse(s); } catch (e) {}
    }
    const img = (Array.isArray(p.images) && p.images[0]) || p.imageUrl || p.image_url || null;
    const fullImg = img && !img.startsWith('http') ? `https://phonerent-api.onrender.com${img.startsWith('/') ? img : '/' + img}` : img;
    return {
      ...p,
      imageUrl: img,
      image_url: img,
      fullImageUrl: fullImg,
      ramOptions: p.ramOptions || s?.ramOptions || ['8 GB'],
      storageOptions: p.storageOptions || s?.storageOptions || ['128 GB', '256 GB'],
      colorOptions: p.colorOptions || s?.colorOptions || ['Default Color'],
      baseMonthlyRent: p.baseMonthlyRent || s?.baseMonthlyRent || (Number(p.basePricePerDay || 100) * 30),
      securityDeposit: p.securityDeposit || s?.securityDeposit || (Number(p.basePricePerDay || 100) * 60)
    };
  });
}

async function getPhoneById(id) {
  const { rows } = await pool.query('SELECT * FROM phone_models WHERE id = $1', [id]);
  const p = rows[0];
  if (!p) return null;
  let s = p.specs;
  if (typeof s === 'string') {
    try { s = JSON.parse(s); } catch (e) {}
  }
  const img = (Array.isArray(p.images) && p.images[0]) || p.imageUrl || p.image_url || null;
  return {
    ...p,
    imageUrl: img,
    image_url: img,
    ramOptions: p.ramOptions || s?.ramOptions || ['8 GB'],
    storageOptions: p.storageOptions || s?.storageOptions || ['128 GB', '256 GB'],
    colorOptions: p.colorOptions || s?.colorOptions || ['Default Color'],
    baseMonthlyRent: p.baseMonthlyRent || s?.baseMonthlyRent || (Number(p.basePricePerDay || 100) * 30),
    securityDeposit: p.securityDeposit || s?.securityDeposit || (Number(p.basePricePerDay || 100) * 60)
  };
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
