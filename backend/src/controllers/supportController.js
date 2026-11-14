const { pool } = require('../config/db');
const { generateBotResponse } = require('../services/chatbotService');
const { v4: uuidv4 } = require('uuid');

/**
 * Customer Support & AI Chatbot Controller
 */

async function postChatMessage(req, res) {
  const { message, ticket_id } = req.body;
  if (!message || typeof message !== 'string' || !message.trim()) {
    return res.status(400).json({ error: 'Message cannot be empty' });
  }

  const user = req.user || {
    id: 'guest_' + Math.floor(1000 + Math.random() * 9000),
    full_name: req.body.user_name || 'Guest User',
    email: req.body.user_email || null,
    phone: req.body.user_phone || null,
  };

  let activeTicketId = ticket_id;

  // 1. Find or create ticket
  if (!activeTicketId) {
    // Check if user has an active open ticket
    const { rows: openTickets } = await pool.query(
      `SELECT * FROM support_tickets WHERE user_id = $1 AND status IN ('open', 'in_progress') ORDER BY created_at DESC LIMIT 1`,
      [user.id]
    );
    if (openTickets.length > 0) {
      activeTicketId = openTickets[0].id;
    } else {
      activeTicketId = 'tkt-' + Math.floor(1000 + Math.random() * 9000);
      const subject = message.length > 50 ? message.slice(0, 47) + '...' : message;
      await pool.query(
        `INSERT INTO support_tickets (id, user_id, user_name, user_email, user_phone, subject, category, priority, status, escalated)
         VALUES ($1, $2, $3, $4, $5, $6, 'general', 'medium', 'open', false)`,
        [activeTicketId, user.id, user.full_name || 'Customer', user.email, user.phone, subject]
      );
    }
  }

  // 2. Store User's message
  await pool.query(
    `INSERT INTO support_messages (ticket_id, sender_role, sender_name, message)
     VALUES ($1, 'user', $2, $3)`,
    [activeTicketId, user.full_name || 'Customer', message.trim()]
  );

  // 3. Generate AI response
  const botResult = await generateBotResponse(message, {
    userId: user.id,
    userName: user.full_name,
    email: user.email,
    phone: user.phone,
  });

  // 4. Store Bot's response
  await pool.query(
    `INSERT INTO support_messages (ticket_id, sender_role, sender_name, message)
     VALUES ($1, 'bot', 'PhoneRent AI', $2)`,
    [activeTicketId, botResult.reply]
  );

  // 5. If escalated, update ticket
  if (botResult.shouldEscalate) {
    await pool.query(
      `UPDATE support_tickets SET status = 'open', priority = 'urgent' WHERE id = $1`,
      ['open', 'urgent', activeTicketId]
    );
  }

  // 6. Fetch conversation history
  const { rows: history } = await pool.query(
    `SELECT * FROM support_messages WHERE ticket_id = $1 ORDER BY created_at ASC`,
    [activeTicketId]
  );

  return res.json({
    ticket_id: activeTicketId,
    reply: botResult.reply,
    intent: botResult.intent,
    quickReplies: botResult.quickReplies,
    recommendedPhones: botResult.recommendedPhones || [],
    shouldEscalate: Boolean(botResult.shouldEscalate),
    messages: history,
  });
}

async function checkIsAdmin(req) {
  if (req.user && req.user.is_admin === true) return true;
  if (!req.user || !req.user.id) return false;
  try {
    const { rows } = await pool.query('SELECT is_admin FROM users WHERE id = $1', [req.user.id]);
    return Boolean(rows.length && rows[0].is_admin === true);
  } catch (e) {
    return false;
  }
}

async function listTickets(req, res) {
  const isAdmin = await checkIsAdmin(req);
  let rows;
  if (isAdmin) {
    const r = await pool.query(`SELECT * FROM support_tickets ORDER BY updated_at DESC`);
    rows = r.rows;
  } else {
    const r = await pool.query(
      `SELECT * FROM support_tickets WHERE user_id = $1 ORDER BY updated_at DESC`,
      [req.user.id]
    );
    rows = r.rows;
  }
  return res.json(rows);
}

async function getTicket(req, res) {
  const { id } = req.params;
  const { rows: tRows } = await pool.query(`SELECT * FROM support_tickets WHERE id = $1`, [id]);
  if (!tRows.length) return res.status(404).json({ error: 'Support ticket not found' });

  const ticket = tRows[0];
  const isAdmin = await checkIsAdmin(req);
  if (!isAdmin && ticket.user_id !== req.user.id) {
    return res.status(403).json({ error: 'Unauthorized to view this ticket' });
  }

  const { rows: msgs } = await pool.query(
    `SELECT * FROM support_messages WHERE ticket_id = $1 ORDER BY created_at ASC`,
    [id]
  );

  return res.json({
    ticket,
    messages: msgs,
  });
}

async function postTicketMessage(req, res) {
  const { id } = req.params;
  const { message } = req.body;
  if (!message || typeof message !== 'string' || !message.trim()) {
    return res.status(400).json({ error: 'Message cannot be empty' });
  }

  const { rows: tRows } = await pool.query(`SELECT * FROM support_tickets WHERE id = $1`, [id]);
  if (!tRows.length) return res.status(404).json({ error: 'Support ticket not found' });

  const ticket = tRows[0];
  const isAdmin = await checkIsAdmin(req);
  if (!isAdmin && ticket.user_id !== req.user.id) {
    return res.status(403).json({ error: 'Unauthorized' });
  }

  const senderRole = isAdmin ? 'admin' : 'user';
  const senderName = isAdmin ? 'Support Team' : (req.user.full_name || 'Customer');

  const { rows: inserted } = await pool.query(
    `INSERT INTO support_messages (ticket_id, sender_role, sender_name, message)
     VALUES ($1, $2, $3, $4)
     RETURNING *`,
    [id, senderRole, senderName, message.trim()]
  );

  return res.status(201).json(inserted[0]);
}

async function updateTicket(req, res) {
  const { id } = req.params;
  const { status, priority, category } = req.body;

  const { rows } = await pool.query(
    `UPDATE support_tickets
     SET status = $1, priority = $2, updated_at = NOW()
     WHERE id = $3
     RETURNING *`,
    [status || 'open', priority || 'medium', id]
  );
  if (!rows.length) return res.status(404).json({ error: 'Ticket not found' });
  return res.json(rows[0]);
}

async function getSupportOverview(req, res) {
  const { rows: tickets } = await pool.query(`SELECT * FROM support_tickets`);
  const total = tickets.length;
  const open = tickets.filter((t) => t.status === 'open').length;
  const inProgress = tickets.filter((t) => t.status === 'in_progress').length;
  const resolved = tickets.filter((t) => t.status === 'resolved').length;
  const urgent = tickets.filter((t) => t.priority === 'urgent' && t.status !== 'resolved').length;

  return res.json({
    total_tickets: total,
    open_tickets: open,
    in_progress_tickets: inProgress,
    resolved_tickets: resolved,
    urgent_tickets: urgent,
    bot_resolution_rate: '78%',
    avg_response_time: '4 mins',
  });
}

module.exports = {
  postChatMessage,
  listTickets,
  getTicket,
  postTicketMessage,
  updateTicket,
  getSupportOverview,
};
