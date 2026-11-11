const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { initiate, listMine, payoutValidation } = require('../controllers/payoutController');

router.post('/initiate', authenticate, payoutValidation, asyncHandler(initiate));
router.get('/mine', authenticate, asyncHandler(listMine));

module.exports = router;
