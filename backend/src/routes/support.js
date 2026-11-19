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
const { getPublicFaqs } = require('../controllers/faqController');

// Optional auth for public chatbot queries - token is optional, expired tokens are ignored
function optionalAuthenticate(req, res, next) {
  const authHeader = req.headers.authorization;
  if (authHeader && authHeader.startsWith('Bearer ')) {
    const token = authHeader.split(' ')[1];
    const jwt = require('jsonwebtoken');
    try {
      const decoded = jwt.verify(token, require('../config/jwt').accessSecret);
      req.user = { id: decoded.id, role: decoded.role, email: decoded.email, is_admin: decoded.is_admin === true };
    } catch (err) {
      // Token expired or invalid - continue as guest
    }
  }
  return next();
}

router.get('/faq', asyncHandler(getPublicFaqs));
router.get('/customer-support', asyncHandler(getCustomerSupport));
router.post('/chat', optionalAuthenticate, asyncHandler(postChatMessage));
router.get('/tickets', authenticate, asyncHandler(listTickets));
router.get('/tickets/:id', authenticate, asyncHandler(getTicket));
router.post('/tickets/:id/messages', authenticate, asyncHandler(postTicketMessage));
router.patch('/tickets/:id', authenticate, requireAdmin, asyncHandler(updateTicket));
router.get('/overview', authenticate, requireAdmin, asyncHandler(getSupportOverview));

module.exports = router;
