const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { redeemReferral, listMine } = require('../controllers/referralController');

router.post('/redeem', authenticate, asyncHandler(redeemReferral));
router.get('/mine', authenticate, asyncHandler(listMine));

module.exports = router;
