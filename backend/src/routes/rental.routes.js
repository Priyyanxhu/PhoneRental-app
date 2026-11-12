const express = require('express');
const router = express.Router();
const { createRentalBooking, getUserRentals } = require('../controllers/rental.controller');
const { authenticate } = require('../middleware/auth');
const { bookingValidator } = require('../middleware/validator');
const asyncHandler = require('../middleware/asyncHandler');

// POST /api/rentals/book - Atomic availability check & rental booking
router.post('/book', authenticate, bookingValidator, asyncHandler(createRentalBooking));

// GET /api/rentals/user/:id - Active & past rentals for specific user
router.get('/user/:id', authenticate, asyncHandler(getUserRentals));

module.exports = router;

