const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin, requireRole } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  stats, reviewKyc, reviewBox, moderateListing, listPendingKyc, listPendingBox, listAllListings, listDisputes,
  listUsers, listRentals, listPayments, overview, listPhones, createPhone, updatePhone, deletePhone,
  listPayouts, processPayout, getSettings, updateSettings, toggleUserAdmin, getUserFullData,
  listPhoneImages, getRevenueAnalytics, updateAdminRole, banUser, listAdmins,
  createAdminUser, getRentMatrixSettings, updateRentMatrixSettings
} = require('../controllers/adminController');
const { resolveDispute } = require('../controllers/disputeController');
const { seedRealData } = require('../config/seedRealData');
const {
  adminListBanners, adminCreateBanner, adminUpdateBanner, adminDeleteBanner
} = require('../controllers/bannerController');
const {
  adminListPages, adminCreatePage, adminUpdatePage, adminDeletePage
} = require('../controllers/pageController');

router.use(authenticate, requireAdmin);

router.post('/seed', requireRole('super_admin'), asyncHandler(async (req, res) => {
  const result = await seedRealData({ force: true });
  res.json(result);
}));

router.get('/stats', asyncHandler(stats));
router.get('/revenue-analytics', asyncHandler(getRevenueAnalytics));
router.get('/analytics/revenue', asyncHandler(getRevenueAnalytics));
router.get('/phone-images', asyncHandler(listPhoneImages));
router.get('/admins', requireRole('super_admin'), asyncHandler(listAdmins));
router.post('/admins', requireRole('super_admin'), asyncHandler(createAdminUser));
router.get('/rent-matrix', asyncHandler(getRentMatrixSettings));
router.put('/rent-matrix', requireRole('super_admin'), asyncHandler(updateRentMatrixSettings));
router.get('/phones', asyncHandler(listPhones));
router.post('/phones', requireRole('super_admin', 'operations_admin'), asyncHandler(createPhone));
router.put('/phones/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(updatePhone));
router.delete('/phones/:id', requireRole('super_admin'), asyncHandler(deletePhone));
router.get('/overview', asyncHandler(overview));
router.get('/users', asyncHandler(listUsers));
router.get('/users/:id/full', asyncHandler(getUserFullData));
router.post('/users/:id/toggle-admin', requireRole('super_admin'), asyncHandler(toggleUserAdmin));
router.post('/users/:id/role', requireRole('super_admin'), asyncHandler(updateAdminRole));
router.post('/users/:id/ban', requireRole('super_admin', 'support_admin'), asyncHandler(banUser));
router.get('/listings', asyncHandler(listAllListings));
router.get('/rentals', asyncHandler(listRentals));
router.get('/payments', asyncHandler(listPayments));
router.get('/payouts', asyncHandler(listPayouts));
router.post('/payouts/:id/process', requireRole('super_admin', 'finance_admin'), asyncHandler(processPayout));
router.get('/kyc/pending', asyncHandler(listPendingKyc));
router.post('/kyc/:userId/review', requireRole('super_admin', 'support_admin'), asyncHandler(reviewKyc));
router.get('/box/pending', asyncHandler(listPendingBox));
router.post('/listings/:id/box-verification', requireRole('super_admin', 'operations_admin'), asyncHandler(reviewBox));
router.post('/listings/:id/moderate', requireRole('super_admin', 'operations_admin'), asyncHandler(moderateListing));
router.get('/disputes', asyncHandler(listDisputes));
router.post('/disputes/:id/resolve', requireRole('super_admin', 'support_admin'), asyncHandler(resolveDispute));
router.get('/settings', asyncHandler(getSettings));
router.put('/settings', requireRole('super_admin'), asyncHandler(updateSettings));

// Banners Management
router.get('/banners', asyncHandler(adminListBanners));
router.post('/banners', requireRole('super_admin', 'operations_admin'), asyncHandler(adminCreateBanner));
router.put('/banners/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminUpdateBanner));
router.delete('/banners/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminDeleteBanner));

// Dedicated Pages Management
router.get('/pages', asyncHandler(adminListPages));
router.post('/pages', requireRole('super_admin', 'operations_admin'), asyncHandler(adminCreatePage));
router.put('/pages/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminUpdatePage));
router.delete('/pages/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminDeletePage));

module.exports = router;
