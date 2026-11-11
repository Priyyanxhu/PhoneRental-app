const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { lenderDashboard } = require('../controllers/dashboardController');

router.get('/lender', authenticate, asyncHandler(lenderDashboard));

module.exports = router;
