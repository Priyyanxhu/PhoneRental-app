const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const {
  requestRental, acceptContract, getMyContracts, getContract, contractEligibility,
  sellPhone, returnPhone, extendContract, earlyReturn, handoffCheckout, handoffCheckin,
  returnInspection, contractValidation, extendValidation,
  getContractDelivery, updateContractDelivery, cancelContractDelivery,
  downloadContractPdf,
} = require('../controllers/contractController');
const { calculateRent } = require('../services/rentCalculation');

router.post('/calculate-rent', (req, res) => {
  const { purchaseDate, baseRent, purchasePrice, asOf } = req.body;
  if (!purchaseDate) {
    return res.status(400).json({ error: 'purchaseDate is required' });
  }
  const result = calculateRent(purchaseDate, baseRent, purchasePrice, asOf);
  return res.json(result);
});

router.post('/', authenticate, contractValidation, asyncHandler(requestRental));
router.post('/:id/accept', authenticate, asyncHandler(acceptContract));
router.get('/', authenticate, asyncHandler(getMyContracts));
router.get('/:id', authenticate, asyncHandler(getContract));
router.get('/:id/eligibility', authenticate, asyncHandler(contractEligibility));
router.get('/:id/delivery', authenticate, asyncHandler(getContractDelivery));
router.get('/:id/pdf', authenticate, asyncHandler(downloadContractPdf));
router.put('/:id/delivery', authenticate, asyncHandler(updateContractDelivery));
router.delete('/:id/delivery', authenticate, asyncHandler(cancelContractDelivery));
router.post('/:id/sell', authenticate, asyncHandler(sellPhone));
router.post('/:id/return', authenticate, asyncHandler(returnPhone));
router.post('/:id/extend', authenticate, extendValidation, asyncHandler(extendContract));
router.post('/:id/early-return', authenticate, asyncHandler(earlyReturn));
router.post('/:id/checkout', authenticate, asyncHandler(handoffCheckout));
router.post('/:id/checkin', authenticate, asyncHandler(handoffCheckin));
router.post('/:id/inspection', authenticate, asyncHandler(returnInspection));

module.exports = router;