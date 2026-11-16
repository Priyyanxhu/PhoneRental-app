const express = require('express');
const router = express.Router();
const asyncHandler = require('../middleware/asyncHandler');
const { getPublicPages, getPageBySlug } = require('../controllers/pageController');

// Public endpoints
router.get('/', asyncHandler(getPublicPages));
router.get('/:slug', asyncHandler(getPageBySlug));

module.exports = router;
