const fs = require('fs');
const path = require('path');
const winston = require('winston');

const transports = [new winston.transports.Console()];

if (!process.env.VERCEL) {
  try {
    const logDir = path.join(__dirname, '..', '..', 'logs');
    fs.mkdirSync(logDir, { recursive: true });
    transports.push(
      new winston.transports.File({ filename: path.join(logDir, 'error.log'), level: 'error' }),
      new winston.transports.File({ filename: path.join(logDir, 'combined.log') })
    );
  } catch (_) {
    // Read-only filesystem (e.g. serverless): fall back to console logging only.
  }
}

const logger = winston.createLogger({
  level: process.env.LOG_LEVEL || 'info',
  format: winston.format.combine(
    winston.format.timestamp(),
    winston.format.json()
  ),
  transports,
});

module.exports = logger;
