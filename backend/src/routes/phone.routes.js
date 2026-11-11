const express = require('express');
const router = express.Router();
const { getPhones } = require('../controllers/phone.controller');
const asyncHandler = require('../middleware/asyncHandler');

// GET /api/phones - with pagination, search, category & price filtering
router.get('/', asyncHandler(getPhones));

module.exports = router;

