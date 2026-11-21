#!/usr/bin/env node
/**
 * Seed phone models from catalogPhonesData.json into the database.
 * 
 * Usage:
 *   npm run seed:phones
 *   or
 *   node scripts/seed-phones.js
 * 
 * Reads DATABASE_URL from .env file or environment.
 */
require('dotenv').config();
const fs = require('fs');
const path = require('path');
const { pool } = require('../src/config/db');
const crypto = require('crypto');

function toValidUuid(idStr) {
  if (!idStr) return crypto.randomUUID();
  const str = String(idStr);
  if (/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9-a-f]{4}-[0-9-a-f]{4}-[0-9-a-f]{12}$/i.test(str)) {
    return str;
  }
  const hash = crypto.createHash('md5').update(str).digest('hex');
  return `${hash.slice(0, 8)}-${hash.slice(8, 12)}-4${hash.slice(13, 16)}-a${hash.slice(17, 20)}-${hash.slice(20, 32)}`;
}

async function seedPhones() {
  const catalogPath = path.join(__dirname, '..', 'src', 'config', 'catalogPhonesData.json');
  
  if (!fs.existsSync(catalogPath)) {
    console.error('catalogPhonesData.json not found at:', catalogPath);
    process.exit(1);
  }
  
  const catPhones = JSON.parse(fs.readFileSync(catalogPath, 'utf8'));
  console.log(`Found ${catPhones.length} phones in catalogPhonesData.json`);
  
  let inserted = 0;
  let updated = 0;
  let errors = 0;
  
  for (const m of catPhones) {
    const id = toValidUuid(m.id || `${m.brand}-${m.model}`);
    const displayName = `${m.brand} ${m.model}`;
    
    let s = m.specs || {};
    if (typeof s === 'string') {
      try { s = JSON.parse(s); } catch (_) { s = {}; }
    }
    
    s = {
      ...s,
      ramOptions: m.ramOptions || s.ramOptions || ['8 GB'],
      storageOptions: m.storageOptions || s.storageOptions || ['128 GB', '256 GB'],
      colorOptions: m.colorOptions || s.colorOptions || ['Default Color'],
      baseMonthlyRent: m.baseMonthlyRent || (Number(m.basePricePerDay || 100) * 30),
      securityDeposit: m.securityDeposit || (Number(m.basePricePerDay || 100) * 60),
    };
    
    const img = m.imageUrl || (Array.isArray(m.images) && m.images[0]) || '/images/phones/phone_iphone16_promax.png';
    
    try {
      const result = await pool.query(
        `INSERT INTO phone_models (id, brand, model, display_name, specs, image_url, launch_year, is_active, created_at, updated_at)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, NOW(), NOW())
         ON CONFLICT (id) DO UPDATE SET
           specs = EXCLUDED.specs,
           image_url = EXCLUDED.image_url,
           is_active = EXCLUDED.is_active
         RETURNING (xmax = 0) AS inserted`,
        [id, m.brand, m.model, displayName, JSON.stringify(s), img, m.launchYear || 2024, m.isActive !== false]
      );
      
      if (result.rows[0].inserted) {
        inserted++;
      } else {
        updated++;
      }
    } catch (err) {
      console.error(`Error seeding ${m.brand} ${m.model}:`, err.message);
      errors++;
    }
  }
  
  console.log(`\nSeeding complete:
- Inserted: ${inserted}
- Updated: ${updated}
- Errors: ${errors}`);
  
  process.exit(errors > 0 ? 1 : 0);
}

pool.query('SELECT 1')
  .then(() => seedPhones())
  .catch((err) => {
    console.error('Database connection failed:', err.message);
    process.exit(1);
  });