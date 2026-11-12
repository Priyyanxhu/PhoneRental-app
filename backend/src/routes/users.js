const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { register, login, kycUpload, kycStatus, me, refresh, deleteAccount, registerValidation } = require('../controllers/authController');
const upload = require('../middleware/upload');
const asyncHandler = require('../middleware/asyncHandler');

router.post('/register', registerValidation, asyncHandler(register));
router.post('/login', asyncHandler(login));
router.post('/refresh', asyncHandler(refresh));
router.get('/me', authenticate, asyncHandler(me));
router.delete('/me', authenticate, asyncHandler(deleteAccount));

// KYC upload must NOT require an already-verified KYC (that would deadlock onboarding).
router.post(
  '/kyc/upload',
  authenticate,
  upload.fields([{ name: 'document' }, { name: 'selfie' }]),
  asyncHandler(kycUpload)
);
router.get('/kyc/status', authenticate, asyncHandler(kycStatus));

module.exports = router;
