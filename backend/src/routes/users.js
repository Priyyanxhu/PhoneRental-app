const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { authLimiter, mfaLimiter } = require('../middleware/rateLimiter');
const {
  register,
  login,
  sendOtp,
  verifyOtp,
  forgotPassword,
  resetPassword,
  verifyMfaLogin,
  logout,
  mfaStatus,
  mfaSetup,
  mfaEnable,
  mfaDisable,
  kycUpload,
  kycStatus,
  me,
  updateProfile,
  refresh,
  deleteAccount,
  updatePayoutAccount,
  registerValidation,
} = require('../controllers/authController');

const {
  getUserDeliveries,
  getDeliveryAddress,
  updateDeliveryAddress,
  cancelDeliveryOrder
} = require('../controllers/deliveryController');
const {
  getMyLeasedDevices,
  updateMyDeviceReturnAddress
} = require('../controllers/lenderRentController');
const upload = require('../middleware/upload');
const asyncHandler = require('../middleware/asyncHandler');

router.post('/register', authLimiter, upload.single('profile_photo'), registerValidation, asyncHandler(register));
router.post('/login', authLimiter, asyncHandler(login));
router.post('/otp/send', authLimiter, asyncHandler(sendOtp));
router.post('/otp/verify', authLimiter, asyncHandler(verifyOtp));
router.post('/forgot-password', authLimiter, asyncHandler(forgotPassword));
router.post('/reset-password', authLimiter, asyncHandler(resetPassword));
router.post('/refresh', authLimiter, asyncHandler(refresh));
router.post('/logout', asyncHandler(logout));
router.post('/mfa/verify-login', mfaLimiter, asyncHandler(verifyMfaLogin));

router.get('/mfa/status', authenticate, asyncHandler(mfaStatus));
router.post('/mfa/setup', authenticate, mfaLimiter, asyncHandler(mfaSetup));
router.post('/mfa/enable', authenticate, mfaLimiter, asyncHandler(mfaEnable));
router.post('/mfa/disable', authenticate, mfaLimiter, asyncHandler(mfaDisable));

router.get('/me', authenticate, asyncHandler(me));
router.put('/me', authenticate, asyncHandler(updateProfile));
router.put('/profile', authenticate, asyncHandler(updateProfile));
router.put('/payout-account', authenticate, asyncHandler(updatePayoutAccount));
router.delete('/me', authenticate, asyncHandler(deleteAccount));

// Delivery Management & 4-Day Return Address endpoints
router.get('/deliveries', authenticate, asyncHandler(getUserDeliveries));
router.get('/delivery-address', authenticate, asyncHandler(getDeliveryAddress));
router.put('/delivery-address', authenticate, asyncHandler(updateDeliveryAddress));
router.get('/my-devices', authenticate, asyncHandler(getMyLeasedDevices));
router.put('/my-devices/:id/return-address', authenticate, asyncHandler(updateMyDeviceReturnAddress));
router.delete('/contracts/:contractId/cancel', authenticate, asyncHandler(cancelDeliveryOrder));

// KYC upload must NOT require an already-verified KYC (that would deadlock onboarding).
router.post(
  '/kyc/upload',
  authenticate,
  upload.fields([{ name: 'document' }, { name: 'selfie' }]),
  asyncHandler(kycUpload)
);
router.get('/kyc/status', authenticate, asyncHandler(kycStatus));

module.exports = router;
