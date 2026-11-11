const { body, param, query, validationResult } = require('express-validator');

function validate(validations) {
  return async (req, res, next) => {
    for (const validation of validations) {
      await validation.run(req);
    }

    const errors = validationResult(req);
    if (errors.isEmpty()) {
      return next();
    }

    return res.status(400).json({
      success: false,
      errors: errors.array().map(e => ({ field: e.path, message: e.msg }))
    });
  };
}

const bookingValidator = validate([
  body('startDate').notEmpty().withMessage('startDate is required'),
  body('endDate').notEmpty().withMessage('endDate is required')
]);

const paymentOrderValidator = validate([
  body('bookingId').notEmpty().withMessage('bookingId is required')
]);

module.exports = {
  validate,
  bookingValidator,
  paymentOrderValidator
};

