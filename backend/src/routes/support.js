const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { requireAdmin } = require('../middleware/requireAdmin');
const asyncHandler = require('../middleware/asyncHandler');
const {
  postChatMessage,
  listTickets,
  getTicket,
  postTicketMessage,
  updateTicket,
  getSupportOverview,
  getFAQ,
  getCustomerSupport,
} = require('../controllers/supportController');

// Optional auth for public chatbot queries
function optionalAuthenticate(req, res, next) {
  const authHeader = req.headers.authorization;
  if (authHeader && authHeader.startsWith('Bearer ')) {
    return authenticate(req, res, next);
  }
  return next();
}

router.get('/faq', asyncHandler(getFAQ));
router.get('/customer-support', asyncHandler(getCustomerSupport));
router.post('/chat', optionalAuthenticate, asyncHandler(postChatMessage));
router.get('/tickets', authenticate, asyncHandler(listTickets));
router.get('/tickets/:id', authenticate, asyncHandler(getTicket));
router.post('/tickets/:id/messages', authenticate, asyncHandler(postTicketMessage));
router.patch('/tickets/:id', authenticate, requireAdmin, asyncHandler(updateTicket));
router.get('/overview', authenticate, requireAdmin, asyncHandler(getSupportOverview));

module.exports = router;
