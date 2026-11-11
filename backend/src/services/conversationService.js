const { pool } = require('../config/db');

async function ensureConversation(contractId) {
  const { rows } = await pool.query(
    `INSERT INTO conversations (contract_id) VALUES ($1) ON CONFLICT DO NOTHING RETURNING id`,
    [contractId]
  );
  const conversationId = rows.length ? rows[0].id : null;
  let conversation;
  if (conversationId) {
    const { rows: created } = await pool.query('SELECT * FROM conversations WHERE id = $1', [conversationId]);
    conversation = created[0];
  } else {
    const { rows: existing } = await pool.query('SELECT * FROM conversations WHERE contract_id = $1', [contractId]);
    conversation = existing[0];
  }
  if (!conversation) return null;

  // Membership drives message reads (getMessages) and the conversation list.
  const { rows: contractRows } = await pool.query(
    'SELECT lender_id, renter_id FROM contracts WHERE id = $1',
    [contractId]
  );
  if (contractRows.length) {
    const { lender_id, renter_id } = contractRows[0];
    await pool.query(
      `INSERT INTO conversation_participants (conversation_id, user_id, role)
       VALUES ($1, $2, 'lender'), ($1, $3, 'renter')
       ON CONFLICT DO NOTHING`,
      [conversation.id, lender_id, renter_id]
    );
  }
  return conversation;
}

async function getConversationForUser(userId) {
  const { rows } = await pool.query(
    `SELECT c.*, l.brand, l.model
     FROM conversations c
     JOIN contracts ct ON ct.id = c.contract_id
     JOIN listings l ON l.id = ct.listing_id
     JOIN conversation_participants cp ON cp.conversation_id = c.id AND cp.user_id = $1
     WHERE ct.lender_id = $2 OR ct.renter_id = $2
     ORDER BY c.updated_at DESC`,
    [userId, userId]
  );
  return rows;
}

async function getMessages(conversationId, userId) {
  const { rows: participants } = await pool.query(
    'SELECT * FROM conversation_participants WHERE conversation_id = $1 AND user_id = $2',
    [conversationId, userId]
  );
  if (!participants.length) return { error: 'forbidden' };

  const lastRead = participants[0].last_read_at;
  await pool.query(
    'UPDATE conversation_participants SET last_read_at = NOW() WHERE conversation_id = $1 AND user_id = $2',
    [conversationId, userId]
  );

  const { rows } = await pool.query(
    `SELECT m.*, u.full_name AS sender_name FROM messages m
     JOIN users u ON u.id = m.sender_id
     WHERE m.conversation_id = $1 ORDER BY m.created_at ASC`,
    [conversationId]
  );
  return { messages: rows };
}

async function sendMessage(conversationId, senderId, body) {
  const { rows } = await pool.query(
    `INSERT INTO messages (conversation_id, sender_id, body) VALUES ($1, $2, $3) RETURNING *`,
    [conversationId, senderId, body]
  );
  await pool.query(
    'UPDATE conversations SET updated_at = NOW(), last_message_at = NOW() WHERE id = $1',
    [conversationId]
  );
  return rows[0];
}

async function countUnread(userId) {
  const { rows } = await pool.query(
    `SELECT c.id AS conversation_id, COUNT(m.id) AS unread
     FROM conversations c
     JOIN conversation_participants cp ON cp.conversation_id = c.id AND cp.user_id = $1
     LEFT JOIN messages m ON m.conversation_id = c.id AND m.sender_id <> $1 AND (m.created_at > COALESCE(cp.last_read_at, '-infinity'))
     GROUP BY c.id`,
    [userId]
  );
  return rows;
}

module.exports = { ensureConversation, getConversationForUser, getMessages, sendMessage, countUnread };
