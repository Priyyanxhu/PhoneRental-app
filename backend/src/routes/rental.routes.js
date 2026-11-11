const express = require('express');
const router = express.Router();
const { createRentalBooking, getUserRentals } = require('../controllers/rental.controller');
const { resolveUser } = require('../middleware/resolveUser');
const { bookingValidator } = require('../middleware/validator');
const asyncHandler = require('../middleware/asyncHandler');

// POST /api/rentals/book - Atomic availability check & rental booking
router.post('/book', resolveUser, bookingValidator, asyncHandler(createRentalBooking));

// GET /api/rentals/user/:id - Active & past rentals for specific user
router.get('/user/:id', resolveUser, asyncHandler(getUserRentals));

module.exports = router;

