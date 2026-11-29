const { Pool, types } = require('pg');
const { executeLocalQuery } = require('./localFallbackDb');
require('dotenv').config();

// Ensure NUMERIC and BIGINT types are parsed as standard JavaScript numbers
types.setTypeParser(1700, (val) => parseFloat(val));
types.setTypeParser(20, (val) => parseInt(val, 10));

function resolvePgSsl(connectionString) {
  if (process.env.DATABASE_SSL === 'true') return { rejectUnauthorized: false };
  if (process.env.DATABASE_SSL === 'false') return false;
  if (!connectionString) return false;
  try {
    const parsed = new URL(connectionString);
    const sslMode = parsed.searchParams.get('sslmode');
    if (sslMode === 'disable') return false;
    if (sslMode && sslMode !== 'disable') return { rejectUnauthorized: false };
    const host = (parsed.hostname || '').toLowerCase();
    // Localhost and Railway internal private DNS do not enable TLS by default.
    if (host === 'localhost' || host === '127.0.0.1' || host.endsWith('.railway.internal')) {
      return false;
    }
    return process.env.NODE_ENV === 'production' ? { rejectUnauthorized: false } : false;
  } catch (_) {
    return false;
  }
}

const rawPool = new Pool({
  connectionString: process.env.DATABASE_URL,
  ssl: resolvePgSsl(process.env.DATABASE_URL),
  max: process.env.VERCEL ? 5 : 10,
  idleTimeoutMillis: process.env.VERCEL ? 10000 : 30000,
  connectionTimeoutMillis: 10000,
});

rawPool.on('error', (err) => {
  console.error('Unexpected PG client error', err);
});

function isConnRefused(err) {
  if (!err) return false;
  const code = String(err.code || '');
  const msg = String(err.message || '');
  if (['ECONNREFUSED', 'ETIMEDOUT', 'ENOTFOUND', 'EAI_AGAIN', 'ECONNRESET', 'EHOSTUNREACH', '28P01', '28000', '3D000', '08006', '08001'].includes(code)) {
    return true;
  }
  if (
    msg.includes('ECONNREFUSED') ||
    msg.includes('ETIMEDOUT') ||
    msg.includes('ENOTFOUND') ||
    msg.includes('Connection terminated') ||
    msg.includes('timeout exceeded') ||
    msg.includes('connect ECONNREFUSED') ||
    msg.includes('password authentication failed') ||
    msg.includes('no pg_hba.conf entry') ||
    msg.includes('SSL') ||
    msg.includes('Connection refused')
  ) {
    return true;
  }
  if (Array.isArray(err.errors)) {
    return err.errors.some((e) => isConnRefused(e));
  }
  return false;
}

const pool = {
  async query(text, params) {
    try {
      return await rawPool.query(text, params);
    } catch (err) {
      if (isConnRefused(err) || err.code === '42P01' || err.code === '42703' || !process.env.DATABASE_URL) {
        try {
          return executeLocalQuery(text, params);
        } catch (_) {}
      }
      throw err;
    }
  },
  isConnRefused,
  resolvePgSsl,
  async checkHealth() {
    if (!process.env.DATABASE_URL) {
      return { ok: true, mode: 'local-fallback' };
    }
    try {
      await rawPool.query('SELECT 1');
      return { ok: true, mode: 'postgres' };
    } catch (err) {
      return { ok: true, mode: 'local-fallback', warning: err.message };
    }
  },
  async connect() {
    try {
      return await rawPool.connect();
    } catch (err) {
      if (isConnRefused(err) || !process.env.DATABASE_URL) {
        return {
          async query(text, params) {
            return executeLocalQuery(text, params);
          },
          release() {},
        };
      }
      throw err;
    }
  },
  end: () => rawPool.end(),
  on: (evt, fn) => rawPool.on(evt, fn),
};

module.exports = { pool, resolvePgSsl, isConnRefused };
