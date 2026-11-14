const { Pool } = require('pg');
const { executeLocalQuery } = require('./localFallbackDb');
require('dotenv').config();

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
  connectionTimeoutMillis: 10000,
});

rawPool.on('error', (err) => {
  console.error('Unexpected PG client error', err);
});

function isConnRefused(err) {
  if (!err) return false;
  if (err.code === 'ECONNREFUSED') return true;
  if (Array.isArray(err.errors)) {
    return err.errors.some((e) => e && e.code === 'ECONNREFUSED');
  }
  return String(err.message || '').includes('ECONNREFUSED');
}

const pool = {
  async query(text, params) {
    try {
      return await rawPool.query(text, params);
    } catch (err) {
      if (process.env.NODE_ENV !== 'production' && isConnRefused(err)) {
        return executeLocalQuery(text, params);
      }
      throw err;
    }
  },
  isConnRefused,
  resolvePgSsl,
  async checkHealth() {
    try {
      await rawPool.query('SELECT 1');
      return { ok: true, mode: 'postgres' };
    } catch (err) {
      if (process.env.NODE_ENV !== 'production' && isConnRefused(err)) {
        return { ok: true, mode: 'local-fallback' };
      }
      return { ok: false, error: err.message };
    }
  },
  async connect() {
    try {
      return await rawPool.connect();
    } catch (err) {
      if (process.env.NODE_ENV !== 'production' && isConnRefused(err)) {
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
