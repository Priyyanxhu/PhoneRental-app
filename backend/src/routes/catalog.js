const express = require('express');
const router = express.Router();
const asyncHandler = require('../middleware/asyncHandler');
const { searchPhones: searchPhonesCtrl, getPhone: getPhoneCtrl } = require('../controllers/phoneCatalogController');

router.get('/phones', asyncHandler(searchPhonesCtrl));
router.get('/phones/:id', asyncHandler(getPhoneCtrl));

module.exports = router;
