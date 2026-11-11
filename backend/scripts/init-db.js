#!/usr/bin/env node
/**
 * Create the PostgreSQL database (if needed) and apply database/schema.sql.
 *
 * Usage:
 *   npm run db:init
 *
 * Reads DATABASE_URL from backend/.env or environment (defaults to local PostgreSQL).
 */
require('dotenv').config();
const fs = require('fs');
const { Client } = require('pg');
const { resolvePgSsl } = require('../src/config/db');
const { resolveSchemaPath } = require('../src/config/schema');

const DEFAULT_URL = 'postgresql://postgres:password@localhost:5432/phone_rental';
const databaseUrl = process.env.DATABASE_URL || DEFAULT_URL;

function withDatabase(url, database) {
  const parsed = new URL(url);
  parsed.pathname = `/${database}`;
  return parsed.toString();
}

async function main() {
  const target = new URL(databaseUrl);
  const databaseName = target.pathname.replace(/^\//, '') || 'phone_rental';
  const ssl = resolvePgSsl(databaseUrl);

  const admin = new Client({ connectionString: withDatabase(databaseUrl, 'postgres'), ssl });
  try {
    await admin.connect();
    try {
      const exists = await admin.query('SELECT 1 FROM pg_database WHERE datname = $1', [databaseName]);
      if (exists.rowCount === 0) {
        await admin.query(`CREATE DATABASE "${databaseName.replace(/"/g, '""')}"`);
        console.log(`Created database "${databaseName}"`);
      } else {
        console.log(`Database "${databaseName}" already exists`);
      }
    } finally {
      await admin.end();
    }
  } catch (err) {
    // Managed cloud Postgres providers (e.g. Railway) pre-create the target database
    // and may disallow connecting to the default "postgres" admin database.
    console.log(`Skipping CREATE DATABASE check (${err.message}); applying schema directly to "${databaseName}".`);
  }

  const client = new Client({ connectionString: databaseUrl, ssl });
  await client.connect();
  try {
    const applied = await client.query("SELECT to_regclass('public.users') AS table_name");
    if (applied.rows[0].table_name) {
      console.log('Schema already applied (users table found); nothing to do.');
      return;
    }
    const schemaPath = resolveSchemaPath();
    const sql = fs.readFileSync(schemaPath, 'utf8');
    await client.query(sql);
    console.log(`Applied schema from ${schemaPath}`);
  } finally {
    await client.end();
  }
}

main().catch((err) => {
  console.error(`Database init failed: ${err.message}`);
  process.exit(1);
});
