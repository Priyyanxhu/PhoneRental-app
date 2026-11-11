const { RateLimiterMemory } = require('rate-limiter-flexible');

const rateLimiter = new RateLimiterMemory({
  points: 120, // 120 requests
  duration: 60, // per 60 seconds
});

const apiLimiter = (req, res, next) => {
  rateLimiter.consume(req.ip)
    .then(() => {
      next();
    })
    .catch(() => {
      res.status(429).json({
        success: false,
        error: 'Too many requests, please try again in a minute.'
      });
    });
};

module.exports = { apiLimiter };

