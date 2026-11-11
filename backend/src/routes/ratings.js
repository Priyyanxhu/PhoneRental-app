const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { submitRating, getUserRatings, ratingValidation } = require('../controllers/ratingController');

router.post('/', authenticate, ratingValidation, asyncHandler(submitRating));
router.get('/user/:userId', asyncHandler(getUserRatings));

module.exports = router;
