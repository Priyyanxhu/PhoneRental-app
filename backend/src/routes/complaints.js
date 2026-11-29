const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin, requireRole } = require('../middleware/requireAdmin');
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
router.get('/overview/stats', authenticate, requireAdmin, requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(getComplaintStats));
router.get('/:id', authenticate, asyncHandler(getComplaint));
router.patch('/:id', authenticate, requireAdmin, requireRole('super_admin', 'support_admin', 'operations_admin'), asyncHandler(updateComplaint));

module.exports = router;
