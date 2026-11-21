const fs = require('fs');
const path = require('path');
const { Client } = require('pg');
const { resolvePgSsl, isConnRefused } = require('./db');

const IGNORED_CODES = new Set([
  '42P07', // duplicate_table
  '42710', // duplicate_object (types, indexes)
  '42701', // duplicate_column
  '42P16', // multiple_primary_key / unique constraint on new column
  '42P06', // duplicate_schema
  '42704', // undefined_object (races)
  '42501', // insufficient_privilege (e.g. extension already created by cloud admin)
  '42P01', // undefined_table (if race during view replacement)
]);

function resolveSchemaPath() {
  const candidates = [
    path.resolve(__dirname, '..', '..', 'database', 'schema.sql'),
    path.resolve(__dirname, '..', '..', '..', 'database', 'schema.sql'),
  ];
  for (const candidate of candidates) {
    if (fs.existsSync(candidate)) return candidate;
  }
  throw new Error(`schema.sql not found in: ${candidates.join(', ')}`);
}

function loadSchemaStatements(schemaPath = resolveSchemaPath()) {
  const sql = fs.readFileSync(schemaPath, 'utf8');
  const withoutComments = sql
    .split('\n')
    .filter((line) => !line.trim().startsWith('--'))
    .join('\n');
  return withoutComments
    .split(';')
    .map((s) => s.trim())
    .filter(Boolean);
}

/**
 * Applies database/schema.sql idempotently so fresh cloud Postgres databases
 * initialize automatically without failing on existing tables/columns.
 */
async function migrateDatabase(connectionString = process.env.DATABASE_URL) {
  if (!connectionString) {
    return { skipped: true, reason: 'missing_database_url' };
  }
  const client = new Client({
    connectionString,
    ssl: resolvePgSsl(connectionString),
    connectionTimeoutMillis: 10000,
  });

  try {
    await client.connect();
  } catch (err) {
    if (isConnRefused(err)) {
      return { skipped: true, reason: 'connection_refused_fallback', error: err.message };
    }
    return { skipped: true, reason: 'database_unavailable', error: err.message };
  }

  const statements = loadSchemaStatements();
  let applied = 0;
  let skipped = 0;
  const failures = [];

  try {
    for (const stmt of statements) {
      try {
        await client.query(stmt);
        applied += 1;
      } catch (err) {
        if (IGNORED_CODES.has(err.code)) {
          skipped += 1;
        } else {
          failures.push({ code: err.code, message: err.message, stmt: stmt.slice(0, 120) });
        }
      }
    }
  } finally {
    await client.end();
  }

  if (failures.length) {
    const first = failures[0];
    const error = new Error(`${failures.length} schema statement(s) failed: [${first.code}] ${first.message}`);
    error.failures = failures;
    throw error;
  }

  return { skipped: false, applied, skippedStatements: skipped };
}

module.exports = { resolveSchemaPath, loadSchemaStatements, migrateDatabase };

