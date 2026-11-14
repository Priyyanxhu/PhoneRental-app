const { pool } = require('../config/db');
const asyncHandler = require('../middleware/asyncHandler');

async function listNotifications(req, res) {
  const { rows } = await pool.query(
    `SELECT id, title, body, type, read_at, created_at
     FROM notifications
     WHERE user_id = $1
     ORDER BY created_at DESC
     LIMIT 100`,
    [req.user.id]
  );
  res.json(rows);
}

async function markRead(req, res) {
  const { rows } = await pool.query(
    `UPDATE notifications SET read_at = COALESCE(read_at, NOW())
     WHERE id = $1 AND user_id = $2
     RETURNING id, read_at`,
    [req.params.id, req.user.id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Notification not found' });
  res.json(rows[0]);
}

async function markAllRead(req, res) {
  const { rowCount } = await pool.query(
    `UPDATE notifications SET read_at = COALESCE(read_at, NOW())
     WHERE user_id = $1 AND read_at IS NULL`,
    [req.user.id]
  );
  res.json({ updated: rowCount });
}

async function deleteNotification(req, res) {
  const { rowCount } = await pool.query(
    `DELETE FROM notifications WHERE id = $1 AND user_id = $2`,
    [req.params.id, req.user.id]
  );
  if (!rowCount) return res.status(404).json({ error: 'Notification not found' });
  res.json({ message: 'Notification deleted' });
}

module.exports = {
  listNotifications: asyncHandler(listNotifications),
  markRead: asyncHandler(markRead),
  markAllRead: asyncHandler(markAllRead),
  deleteNotification: asyncHandler(deleteNotification),
};
