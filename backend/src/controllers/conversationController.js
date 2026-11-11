const { pool } = require('../config/db');
const { body, validationResult } = require('express-validator');
const { authenticate } = require('../middleware/auth');
const asyncHandler = require('../middleware/asyncHandler');
const { ensureConversation, getConversationForUser, getMessages, sendMessage, countUnread } = require('../services/conversationService');

const conversationValidation = [
  body('contract_id').isUUID(),
  body('message').optional({ nullable: true }).isString().trim().isLength({ min: 1, max: 2000 }),
];

const sendMessageValidation = [
  body('message').isString().trim().isLength({ min: 1, max: 2000 }).withMessage('Message must be between 1 and 2000 characters'),
];

async function createOrGet(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });

  const { contract_id } = req.body;
  const { rows: contractRows } = await pool.query(
    'SELECT id, lender_id, renter_id FROM contracts WHERE id = $1',
    [contract_id]
  );
  if (!contractRows.length) return res.status(404).json({ error: 'Contract not found' });
  const contract = contractRows[0];
  if (contract.lender_id !== req.user.id && contract.renter_id !== req.user.id) {
    return res.status(403).json({ error: 'Not a party to this contract' });
  }

  const conversation = await ensureConversation(contract_id);
  res.json(conversation);
}

async function list(req, res) {
  const { rows } = await pool.query(
    `SELECT c.*, l.brand, l.model
     FROM conversations c
     JOIN contracts ct ON ct.id = c.contract_id
     JOIN listings l ON l.id = ct.listing_id
     JOIN conversation_participants cp ON cp.conversation_id = c.id AND cp.user_id = $1
     WHERE ct.lender_id = $2 OR ct.renter_id = $2
     ORDER BY c.updated_at DESC`,
    [req.user.id, req.user.id]
  );
  res.json(rows);
}

async function messages(req, res) {
  const result = await getMessages(req.params.id, req.user.id);
  if (result.error) return res.status(403).json({ error: result.error });
  res.json(result.messages);
}

async function send(req, res) {
  const errors = validationResult(req);
  if (!errors.isEmpty()) return res.status(400).json({ errors: errors.array() });
  const message = await sendMessage(req.params.id, req.user.id, req.body.message);
  if (!message) return res.status(404).json({ error: 'Conversation not found' });
  res.status(201).json(message);
}

async function unread(req, res) {
  const rows = await countUnread(req.user.id);
  res.json(rows);
}

module.exports = { createOrGet, list, messages, send, unread, conversationValidation, sendMessageValidation };
