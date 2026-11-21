const { RateLimiterMemory } = require('rate-limiter-flexible');

const apiLimiter = buildLimiter(120, 60, 'Too many requests, please try again in a minute.');
const authLimiter = buildLimiter(10, 15 * 60, 'Too many authentication attempts. Please try again in 15 minutes.', (req) => {
  const email = String((req.body && req.body.email) || '').trim().toLowerCase();
  return `${req.ip}:${email || 'anon'}`;
});
const mfaLimiter = buildLimiter(6, 5 * 60, 'Too many 2FA verification attempts. Please wait 5 minutes.', (req) => {
  const userKey = (req.user && req.user.id) || (req.body && req.body.mfa_token && req.body.mfa_token.slice(-16)) || 'anon';
  return `${req.ip}:${userKey}`;
});

function buildLimiter(points, duration, message, keySelector = (req) => req.ip) {
  const isDevOrTest = process.env.NODE_ENV === 'development' || process.env.NODE_ENV === 'test';
  const effectivePoints = isDevOrTest ? points * 100 : points;
  const limiter = new RateLimiterMemory({ points: effectivePoints, duration });
  return (req, res, next) => {
    if (process.env.NODE_ENV === 'test' || process.env.DISABLE_RATE_LIMITER === 'true') {
      return next();
    }
    limiter.consume(keySelector(req))
      .then(() => next())
      .catch((rejRes) => {
        const retrySecs = Math.max(1, Math.round((rejRes && rejRes.msBeforeNext) / 1000) || duration);
        res.set('Retry-After', String(retrySecs));
        res.status(429).json({ success: false, error: message });
      });
  };
}

module.exports = { apiLimiter, authLimiter, mfaLimiter };
