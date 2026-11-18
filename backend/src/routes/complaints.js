const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  createComplaint,
  listComplaints,
  getComplaint,
  updateComplaint,
  getComplaintStats,
} = require('../controllers/complaintController');

router.post('/', authenticate, asyncHandler(createComplaint));
router.get('/', authenticate, asyncHandler(listComplaints));
router.get('/overview/stats', authenticate, requireAdmin, asyncHandler(getComplaintStats));
router.get('/:id', authenticate, asyncHandler(getComplaint));
router.patch('/:id', authenticate, requireAdmin, asyncHandler(updateComplaint));

module.exports = router;
