const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  stats, reviewKyc, reviewBox, moderateListing, listPendingKyc, listPendingBox, listDisputes,
  listUsers, listRentals, listPayments, overview,
} = require('../controllers/adminController');
const { resolveDispute } = require('../controllers/disputeController');

router.use(authenticate, requireAdmin);

router.get('/stats', asyncHandler(stats));
router.get('/overview', asyncHandler(overview));
router.get('/users', asyncHandler(listUsers));
router.get('/rentals', asyncHandler(listRentals));
router.get('/payments', asyncHandler(listPayments));
router.get('/kyc/pending', asyncHandler(listPendingKyc));
router.post('/kyc/:userId/review', asyncHandler(reviewKyc));
router.get('/box/pending', asyncHandler(listPendingBox));
router.post('/listings/:id/box-verification', asyncHandler(reviewBox));
router.post('/listings/:id/moderate', asyncHandler(moderateListing));
router.get('/disputes', asyncHandler(listDisputes));
router.post('/disputes/:id/resolve', asyncHandler(resolveDispute));

module.exports = router;
