const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  stats, reviewKyc, reviewBox, moderateListing, listPendingKyc, listPendingBox, listAllListings, listDisputes,
  listUsers, listRentals, listPayments, overview, listPhones, createPhone, updatePhone, deletePhone,
  listPayouts, processPayout, getSettings, updateSettings, toggleUserAdmin, getUserFullData,
  listPhoneImages, getRevenueAnalytics,
} = require('../controllers/adminController');
const { resolveDispute } = require('../controllers/disputeController');

router.use(authenticate, requireAdmin);

router.get('/stats', asyncHandler(stats));
router.get('/revenue-analytics', asyncHandler(getRevenueAnalytics));
router.get('/phone-images', asyncHandler(listPhoneImages));
router.get('/phones', asyncHandler(listPhones));
router.post('/phones', asyncHandler(createPhone));
router.put('/phones/:id', asyncHandler(updatePhone));
router.delete('/phones/:id', asyncHandler(deletePhone));
router.get('/overview', asyncHandler(overview));
router.get('/users', asyncHandler(listUsers));
router.get('/users/:id/full', asyncHandler(getUserFullData));
router.post('/users/:id/toggle-admin', asyncHandler(toggleUserAdmin));
router.get('/listings', asyncHandler(listAllListings));
router.get('/rentals', asyncHandler(listRentals));
router.get('/payments', asyncHandler(listPayments));
router.get('/payouts', asyncHandler(listPayouts));
router.post('/payouts/:id/process', asyncHandler(processPayout));
router.get('/kyc/pending', asyncHandler(listPendingKyc));
router.post('/kyc/:userId/review', asyncHandler(reviewKyc));
router.get('/box/pending', asyncHandler(listPendingBox));
router.post('/listings/:id/box-verification', asyncHandler(reviewBox));
router.post('/listings/:id/moderate', asyncHandler(moderateListing));
router.get('/disputes', asyncHandler(listDisputes));
router.post('/disputes/:id/resolve', asyncHandler(resolveDispute));
router.get('/settings', asyncHandler(getSettings));
router.put('/settings', asyncHandler(updateSettings));

module.exports = router;
