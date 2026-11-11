// Wraps async route handlers so rejected promises reach the Express error handler
// instead of hanging the request (Express 4 does not catch async errors).
module.exports = function asyncHandler(fn) {
  return function wrapped(req, res, next) {
    Promise.resolve(fn(req, res, next)).catch(next);
  };
};
