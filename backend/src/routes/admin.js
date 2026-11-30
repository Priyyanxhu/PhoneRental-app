const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin, requireRole } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  stats, reviewKyc, reviewBox, collectReturnCod, moderateListing, listPendingKyc, listPendingBox, getListingVerificationDetail, listAllListings, listDisputes,
  listUsers, listRentals, listPayments, overview, listPhones, createPhone, updatePhone, deletePhone,
  listPayouts, processPayout, getSettings, updateSettings, toggleUserAdmin, getUserFullData,
  listPhoneImages, getRevenueAnalytics, updateAdminRole, banUser, listAdmins,
  createAdminUser, getRentMatrixSettings, updateRentMatrixSettings, updatePayoutAccount, updateAdminPassword,
  updateAdminEmail, updateAdminPhone, deleteListing
} = require('../controllers/adminController');
const { resolveDispute } = require('../controllers/disputeController');
const { seedRealData } = require('../config/seedRealData');
const {
  adminListBanners, adminCreateBanner, adminUpdateBanner, adminDeleteBanner
} = require('../controllers/bannerController');
const {
  adminListPages, adminCreatePage, adminUpdatePage, adminDeletePage,
  adminGetLegalPages, adminUpdateLegalPage, adminResetLegalPage
} = require('../controllers/pageController');
const {
  listComplaints, updateComplaint, getComplaintStats
} = require('../controllers/complaintController');
const {
  adminListFaqs, adminCreateFaq, adminUpdateFaq, adminDeleteFaq
} = require('../controllers/faqController');
const {
  getLenderRents, getDeviceHistory, payLenderRent, dispatchLenderReturn, updateLenderOriginAddress
} = require('../controllers/lenderRentController');
const {
  listRatings, deleteRating, listReferrals, updateReferral,
  listInsurance, updateInsurance, listAuditLogs, listNotifications,
  listNotificationAudience, broadcastNotification,
} = require('../controllers/adminInsightsController');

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
router.delete('/listings/:id', requireRole('super_admin'), asyncHandler(deleteListing));
router.get('/listings', asyncHandler(listAllListings));
router.get('/overview', asyncHandler(overview));
router.put('/admin/me/email', asyncHandler(updateAdminEmail));
router.put('/admin/me/phone', asyncHandler(updateAdminPhone));
router.put('/admin/me/password', asyncHandler(updateAdminPassword));
router.get('/users', asyncHandler(listUsers));
router.get('/users/:id/full', asyncHandler(getUserFullData));
router.post('/users/:id/toggle-admin', requireRole('super_admin'), asyncHandler(toggleUserAdmin));
router.post('/users/:id/role', requireRole('super_admin'), asyncHandler(updateAdminRole));
router.post('/users/:id/ban', requireRole('super_admin', 'support_admin'), asyncHandler(banUser));
router.get('/rentals', asyncHandler(listRentals));
router.get('/payments', asyncHandler(listPayments));
router.get('/payouts', asyncHandler(listPayouts));
router.post('/payouts/:id/process', requireRole('super_admin', 'finance_admin'), asyncHandler(processPayout));
router.get('/kyc/pending', asyncHandler(listPendingKyc));
router.post('/kyc/:userId/review', requireRole('super_admin', 'support_admin'), asyncHandler(reviewKyc));
router.get('/box/pending', asyncHandler(listPendingBox));
router.get('/listings/:id/verification', asyncHandler(getListingVerificationDetail));
router.post('/listings/:id/box-verification', requireRole('super_admin', 'operations_admin'), asyncHandler(reviewBox));
router.post('/listings/:id/return-cod', requireRole('super_admin', 'operations_admin', 'finance_admin'), asyncHandler(collectReturnCod));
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

// Complaints & Grievances Management
router.get('/complaints', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(listComplaints));
router.get('/complaints/overview/stats', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(getComplaintStats));
router.patch('/complaints/:id', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(updateComplaint));

// FAQs & Knowledge Base Management
router.get('/faqs', asyncHandler(adminListFaqs));
router.post('/faqs', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(adminCreateFaq));
router.put('/faqs/:id', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(adminUpdateFaq));
router.delete('/faqs/:id', requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(adminDeleteFaq));

// Lender Rent Payouts & 5-Month Commitment Management
router.get('/lender-rents', asyncHandler(getLenderRents));
router.get('/device-history', asyncHandler(getDeviceHistory));
router.post('/lender-rents/:id/pay', requireRole('super_admin', 'finance_admin', 'operations_admin'), asyncHandler(payLenderRent));
router.post('/lender-rents/:id/return-dispatch', requireRole('super_admin', 'operations_admin'), asyncHandler(dispatchLenderReturn));
router.put('/lender-rents/:id/origin-address', requireRole('super_admin', 'operations_admin'), asyncHandler(updateLenderOriginAddress));

// Dedicated Pages & Legal Policy Management
router.get('/pages', asyncHandler(adminListPages));
router.post('/pages', requireRole('super_admin', 'operations_admin'), asyncHandler(adminCreatePage));
router.put('/pages/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminUpdatePage));
router.delete('/pages/:id', requireRole('super_admin', 'operations_admin'), asyncHandler(adminDeletePage));
router.get('/legal-pages', asyncHandler(adminGetLegalPages));
router.put('/legal-pages/:slug', requireRole('super_admin', 'operations_admin'), asyncHandler(adminUpdateLegalPage));
router.post('/legal-pages/:slug/reset', requireRole('super_admin', 'operations_admin'), asyncHandler(adminResetLegalPage));

// Reviews & Ratings
router.get('/ratings', asyncHandler(listRatings));
router.delete('/ratings/:id', requireRole('super_admin', 'support_admin'), asyncHandler(deleteRating));

// Referral programme
router.get('/referrals', asyncHandler(listReferrals));
router.patch('/referrals/:id', requireRole('super_admin', 'finance_admin'), asyncHandler(updateReferral));

// Rental protection / insurance
router.get('/insurance', asyncHandler(listInsurance));
router.patch('/insurance/:id', requireRole('super_admin', 'operations_admin', 'finance_admin'), asyncHandler(updateInsurance));

// Audit trail & notifications
router.get('/audit-logs', asyncHandler(listAuditLogs));
router.get('/notifications', asyncHandler(listNotifications));
router.get('/notifications/audience', asyncHandler(listNotificationAudience));
router.post('/notifications/broadcast', requireRole('super_admin', 'operations_admin', 'support_admin'), asyncHandler(broadcastNotification));

// Payout Account Management
router.put('/payout-account', asyncHandler(updatePayoutAccount));

// Password Update (admin)
router.put('/password', asyncHandler(updateAdminPassword));

module.exports = router;
