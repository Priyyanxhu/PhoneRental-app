const express = require('express');
const router = express.Router();
const { authenticate } = require('../middleware/auth');
const { listNotifications, markRead, markAllRead } = require('../controllers/notificationController');

router.use(authenticate);
router.get('/', listNotifications);
router.post('/read-all', markAllRead);
router.post('/:id/read', markRead);

module.exports = router;
