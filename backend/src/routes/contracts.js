const express = require('express');
const router = express.Router();
const { authenticate, requireKycVerified } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const {
  requestRental, acceptContract, getMyContracts, getContract, contractEligibility,
  sellPhone, returnPhone, extendContract, earlyReturn, handoffCheckout, handoffCheckin,
  returnInspection, contractValidation, extendValidation,
} = require('../controllers/contractController');

router.post('/', authenticate, requireKycVerified, contractValidation, asyncHandler(requestRental));
router.post('/:id/accept', authenticate, asyncHandler(acceptContract));
router.get('/', authenticate, asyncHandler(getMyContracts));
router.get('/:id', authenticate, asyncHandler(getContract));
router.get('/:id/eligibility', authenticate, asyncHandler(contractEligibility));
router.post('/:id/sell', authenticate, asyncHandler(sellPhone));
router.post('/:id/return', authenticate, asyncHandler(returnPhone));
router.post('/:id/extend', authenticate, extendValidation, asyncHandler(extendContract));
router.post('/:id/early-return', authenticate, asyncHandler(earlyReturn));
router.post('/:id/checkout', authenticate, asyncHandler(handoffCheckout));
router.post('/:id/checkin', authenticate, asyncHandler(handoffCheckin));
router.post('/:id/inspection', authenticate, asyncHandler(returnInspection));

module.exports = router;
