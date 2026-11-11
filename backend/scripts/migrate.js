#!/usr/bin/env node
/**
 * Idempotent schema migration.
 *
 * Applies every statement in database/schema.sql individually and ignores
 * "already exists" PostgreSQL error codes so new tables/columns always apply cleanly.
 *
 * Usage: npm run db:migrate
 */
require('dotenv').config();
const { migrateDatabase } = require('../src/config/schema');

const DEFAULT_URL = 'postgresql://postgres:password@localhost:5432/phone_rental';
const databaseUrl = process.env.DATABASE_URL || DEFAULT_URL;

migrateDatabase(databaseUrl)
  .then((result) => {
    if (result.skipped) {
      console.log(`Migration skipped (${result.reason}).`);
      return;
    }
    console.log(`Migration done: ${result.applied} applied, ${result.skippedStatements} skipped (already existed).`);
  })
  .catch((err) => {
    console.error(`Migration failed: ${err.message}`);
    if (Array.isArray(err.failures)) {
      for (const f of err.failures) {
        console.error(`- [${f.code}] ${f.message}\n  ${f.stmt}...`);
      }
    }
    process.exit(1);
  });
