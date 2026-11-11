let prisma;
try {
  const { PrismaClient } = require('@prisma/client');
  prisma = new PrismaClient();
} catch (e) {
  // Graceful fallback if prisma client hasn't been generated yet
  const { pool } = require('./db');
  prisma = {
    $isFallback: true,
    pool
  };
}

module.exports = prisma;

