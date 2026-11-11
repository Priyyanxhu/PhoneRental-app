const express = require('express');
const router = express.Router();
const { resolveUser } = require('../middleware/resolveUser');
const { requireKycVerified } = require('../middleware/auth');
const upload = require('../middleware/upload');
const asyncHandler = require('../middleware/asyncHandler');
const {
  createListing, bulkCreateListings, listListings, getListing, updateListing,
  uploadBoxVerification, publishListing, deactivateListing,
  calculateRentPreview, listingValidation,
} = require('../controllers/listingController');

router.get('/', asyncHandler(listListings));
router.get('/:id', asyncHandler(getListing));
// PRD AUTH-03 / LIST: KYC must be verified before a user can list or rent.
router.post('/', resolveUser, requireKycVerified, listingValidation, asyncHandler(createListing));
router.post('/bulk', resolveUser, requireKycVerified, asyncHandler(bulkCreateListings));
router.put('/:id', resolveUser, asyncHandler(updateListing));
router.delete('/:id', resolveUser, asyncHandler(deactivateListing));
router.post('/:id/box-verification', resolveUser, upload.single('box_photo'), asyncHandler(uploadBoxVerification));
router.post('/:id/publish', resolveUser, asyncHandler(publishListing));
router.post('/calculate-rent', resolveUser, asyncHandler(calculateRentPreview));

module.exports = router;
