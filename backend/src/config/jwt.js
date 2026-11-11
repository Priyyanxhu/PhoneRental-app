require('dotenv').config();

const DEFAULT_ACCESS_SECRET = 'access_secret_change_me';
const DEFAULT_REFRESH_SECRET = 'refresh_secret_change_me';

const accessSecret = process.env.JWT_ACCESS_SECRET || DEFAULT_ACCESS_SECRET;
const refreshSecret = process.env.JWT_REFRESH_SECRET || DEFAULT_REFRESH_SECRET;

if (process.env.NODE_ENV === 'production') {
  if (!process.env.JWT_ACCESS_SECRET || accessSecret === DEFAULT_ACCESS_SECRET || accessSecret.length < 32) {
    throw new Error('FATAL: JWT_ACCESS_SECRET must be set to a strong (>=32 char) secret in production');
  }
  if (!process.env.JWT_REFRESH_SECRET || refreshSecret === DEFAULT_REFRESH_SECRET || refreshSecret.length < 32) {
    throw new Error('FATAL: JWT_REFRESH_SECRET must be set to a strong (>=32 char) secret in production');
  }
}

module.exports = {
  accessSecret,
  refreshSecret,
  accessExpiresIn: '15m',
  refreshExpiresIn: '7d',
};
