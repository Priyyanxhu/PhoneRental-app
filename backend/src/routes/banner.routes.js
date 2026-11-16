const express = require('express');
const router = express.Router();
const asyncHandler = require('../middleware/asyncHandler');
const { getPublicBanners } = require('../controllers/bannerController');

// Public endpoints
router.get('/', asyncHandler(getPublicBanners));

module.exports = router;
