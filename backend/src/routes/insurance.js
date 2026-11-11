const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { optIn, listMine, insuranceValidation } = require('../controllers/insuranceController');

router.post('/', authenticate, insuranceValidation, asyncHandler(optIn));
router.get('/mine', authenticate, asyncHandler(listMine));

module.exports = router;
