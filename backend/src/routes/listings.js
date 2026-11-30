const express = require('express');
const router = express.Router();
const { resolveUser } = require('../middleware/resolveUser');
const upload = require('../middleware/upload');
const asyncHandler = require('../middleware/asyncHandler');
const {
  createListing, bulkCreateListings, listListings, getListing, updateListing,
  uploadBoxVerification, uploadInvoiceProof, publishListing, deactivateListing,
  calculateRentPreview, listingValidation,
} = require('../controllers/listingController');

router.get('/', asyncHandler(listListings));
router.get('/:id', asyncHandler(getListing));
router.post('/', resolveUser, listingValidation, asyncHandler(createListing));
router.post('/bulk', resolveUser, asyncHandler(bulkCreateListings));
router.put('/:id', resolveUser, asyncHandler(updateListing));
router.delete('/:id', resolveUser, asyncHandler(deactivateListing));
router.post(
  '/:id/box-verification',
  resolveUser,
  upload.fields([{ name: 'box_photo', maxCount: 1 }, { name: 'invoice_pdf', maxCount: 1 }]),
  asyncHandler(uploadBoxVerification)
);
router.post(
  '/:id/invoice-proof',
  resolveUser,
  upload.fields([{ name: 'invoice_pdf', maxCount: 1 }, { name: 'box_photo', maxCount: 1 }]),
  asyncHandler(uploadInvoiceProof)
);
router.post('/:id/publish', resolveUser, asyncHandler(publishListing));
router.post('/calculate-rent', resolveUser, asyncHandler(calculateRentPreview));

module.exports = router;
