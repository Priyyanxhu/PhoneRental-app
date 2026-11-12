require('dotenv').config();
const crypto = require('crypto');

const isProduction = process.env.NODE_ENV === 'production';

function resolveJwtSecret(envName) {
  const configured = process.env[envName];
  if (configured && configured.length >= 32) {
    return configured;
  }
  if (isProduction) {
    throw new Error(`FATAL: ${envName} must be set to a strong (>=32 char) secret in production`);
  }
  // Ephemeral CSPRNG secret in non-production avoids hardcoded credentials in source control.
  return crypto.randomBytes(48).toString('hex');
}

const accessSecret = resolveJwtSecret('JWT_ACCESS_SECRET');
const refreshSecret = resolveJwtSecret('JWT_REFRESH_SECRET');

module.exports = {
  accessSecret,
  refreshSecret,
  accessExpiresIn: '15m',
  refreshExpiresIn: '7d',
};
