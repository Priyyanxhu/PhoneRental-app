const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { createOrGet, list, messages, send, unread, conversationValidation, sendMessageValidation } = require('../controllers/conversationController');

router.post('/', authenticate, conversationValidation, asyncHandler(createOrGet));
router.get('/', authenticate, asyncHandler(list));
router.get('/:id/messages', authenticate, asyncHandler(messages));
router.post('/:id/messages', authenticate, sendMessageValidation, asyncHandler(send));
router.get('/unread', authenticate, asyncHandler(unread));

module.exports = router;
