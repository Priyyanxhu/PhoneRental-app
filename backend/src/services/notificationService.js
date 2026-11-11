const { pool } = require('../config/db');

async function notify(userId, title, body, type = 'system') {
  const { rows } = await pool.query(
    `INSERT INTO notifications (user_id, title, body, type) VALUES ($1, $2, $3, $4) RETURNING *`,
    [userId, title, body, type]
  );
  return rows[0];
}

const templates = {
  contractRequested: (brand, model) => ({
    title: 'New rental request',
    body: `A renter requested your ${brand} ${model}. Review and accept to activate the rental.`,
    type: 'rental',
  }),
  contractAccepted: (brand, model) => ({
    title: 'Rental accepted',
    body: `Your rental for ${brand} ${model} is now active. Use the handoff QR to check the device out.`,
    type: 'rental',
  }),
  checkoutComplete: (brand, model) => ({
    title: 'Device checked out',
    body: `The ${brand} ${model} has been checked out. Return it on or before the contract end date.`,
    type: 'rental',
  }),
  checkinComplete: (brand, model) => ({
    title: 'Device checked in',
    body: `The ${brand} ${model} has been checked back in. Thanks for completing the rental.`,
    type: 'rental',
  }),
  paymentReminder: (amount, dueDate) => ({
    title: 'Rent payment reminder',
    body: `Your rent of ${amount} is due on ${dueDate}.`,
    type: 'payment',
  }),
  lateFeeApplied: (amount) => ({
    title: 'Late fee applied',
    body: `A late fee of ${amount} was applied because your rent is overdue.`,
    type: 'payment',
  }),
  contractExpiring: (brand, model) => ({
    title: 'Contract expiring soon',
    body: `Your rental for ${brand} ${model} is nearing the end of its lock-in period.`,
    type: 'rental',
  }),
  disputeOpened: (brand, model) => ({
    title: 'Dispute opened',
    body: `A dispute was opened for your ${brand} ${model} rental. Our team will review it.`,
    type: 'dispute',
  }),
  disputeResolved: (outcome) => ({
    title: 'Dispute resolved',
    body: `Your dispute has been ${outcome}.`,
    type: 'dispute',
  }),
  ratingReceived: (rating) => ({
    title: 'New rating received',
    body: `You received a ${rating}-star rating from your latest rental.`,
    type: 'rating',
  }),
  referralRedeemed: (reward) => ({
    title: 'Referral redeemed',
    body: `You earned a ${reward} reward credit from a new referral.`,
    type: 'referral',
  }),
};

async function notifyFromTemplate(userId, key, ...args) {
  const build = templates[key];
  if (!build) return null;
  const t = build(...args);
  return notify(userId, t.title, t.body, t.type);
}

async function notifyMany(userIds, key, ...args) {
  const build = templates[key];
  if (!build) return [];
  const t = build(...args);
  return Promise.all(userIds.map((id) => notify(id, t.title, t.body, t.type)));
}

module.exports = { notify, notifyFromTemplate, notifyMany, templates };
