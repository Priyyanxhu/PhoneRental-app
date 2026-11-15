const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { lenderDashboard, renterDashboard, userSummary } = require('../controllers/dashboardController');

router.get('/lender', authenticate, asyncHandler(lenderDashboard));
router.get('/renter', authenticate, asyncHandler(renterDashboard));
router.get('/summary', authenticate, asyncHandler(userSummary));
router.get('/user', authenticate, asyncHandler(userSummary));

module.exports = router;
