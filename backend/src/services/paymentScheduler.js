const cron = require('node-cron');
const { pool } = require('../config/db');
const logger = require('../config/logger');
const { notifyFromTemplate } = require('./notificationService');

async function collectDueRents() {
  const { rows } = await pool.query(
    `SELECT c.id, c.monthly_rent, c.lender_id, c.renter_id
     FROM contracts c
     WHERE c.status = 'active'`
  );
  logger.info(`Rent collection scan: ${rows.length} active contracts`);
  return rows;
}

/**
 * Ensures every active contract has exactly one open monthly rent installment.
 * The first installment is due on the contract start date; subsequent ones are
 * generated a month at a time once the previous installment is paid.
 */
async function generateMonthlyRentDues() {
  const { rows: contracts } = await pool.query(
    `SELECT id, renter_id, lender_id, monthly_rent, start_date
     FROM contracts WHERE status = 'active'`
  );
  let created = 0;
  for (const c of contracts) {
    const { rows: open } = await pool.query(
      `SELECT id FROM transactions
       WHERE contract_id = $1 AND status IN ('pending', 'late') LIMIT 1`,
      [c.id]
    );
    if (open.length) continue;

    const { rows: paid } = await pool.query(
      `SELECT COUNT(*)::int AS n FROM transactions WHERE contract_id = $1 AND status = 'paid'`,
      [c.id]
    );
    const monthsPaid = paid[0]?.n || 0;
    const due = new Date(c.start_date);
    due.setMonth(due.getMonth() + monthsPaid);
    const dueDate = due.toISOString().slice(0, 10);

    await pool.query(
      `INSERT INTO transactions (contract_id, renter_id, lender_id, amount, due_date, status, gateway)
       VALUES ($1, $2, $3, $4, $5, 'pending', 'razorpay')`,
      [c.id, c.renter_id, c.lender_id, c.monthly_rent, dueDate]
    );
    await notifyFromTemplate(c.renter_id, 'paymentReminder', c.monthly_rent, dueDate);
    created += 1;
  }
  if (created) logger.info(`Generated ${created} monthly rent installments`);
  return created;
}

async function sendReminders() {
  const { rows } = await pool.query(
    `SELECT t.id, t.due_date, t.amount, t.renter_id, u.phone, u.email
     FROM transactions t
     JOIN users u ON u.id = t.renter_id
     WHERE t.status = 'pending'
       AND t.due_date <= CURRENT_DATE + INTERVAL '1 day'
       AND t.due_date > CURRENT_DATE`
  );
  for (const r of rows) {
    logger.info(`Reminder for renter ${r.phone} due ${r.due_date}`);
    await notifyFromTemplate(r.renter_id, 'paymentReminder', r.amount, r.due_date);
  }
  return rows;
}

async function sendContractExpiryAlerts() {
  const { rows } = await pool.query(
    `SELECT c.id, c.renter_id, l.brand, l.model
     FROM contracts c JOIN listings l ON l.id = c.listing_id
     WHERE c.status = 'active'
       AND c.lock_in_end_date BETWEEN CURRENT_DATE AND CURRENT_DATE + INTERVAL '7 days'`
  );
  for (const r of rows) {
    await notifyFromTemplate(r.renter_id, 'contractExpiring', r.brand, r.model);
  }
  logger.info(`Contract expiry alerts sent: ${rows.length}`);
  return rows;
}

async function applyLateFees() {
  const graceDays = 3;
  const cutoff = new Date(Date.now() - graceDays * 86400000).toISOString().split('T')[0];
  const { rows } = await pool.query(
    `UPDATE transactions
     SET status = 'late', late_fee = ROUND(amount * 0.05 * 100) / 100, updated_at = NOW()
     WHERE status = 'pending' AND due_date < $1
     RETURNING id, renter_id, amount, late_fee`,
    [cutoff]
  );
  for (const r of rows) {
    await notifyFromTemplate(r.renter_id, 'lateFeeApplied', r.late_fee);
  }
  logger.info(`Applied late fees to ${rows.length} transactions`);
  return rows;
}

async function releaseEscrow() {
  const { rows } = await pool.query(
    `SELECT e.id, e.contract_id, e.amount_held, e.amount_released
     FROM escrow e
     WHERE e.status = 'held' AND e.amount_held > e.amount_released`
  );
  logger.info(`Escrow release scan: ${rows.length} escrows`);
  return rows;
}

async function retryWebhooks() {
  const { retryFailedEvents } = require('../controllers/paymentController');
  const results = await retryFailedEvents();
  if (results.length) logger.info(`Webhook retry processed ${results.length} events`);
  return results;
}

function startScheduler() {
  cron.schedule('0 0 * * *', collectDueRents);
  cron.schedule('5 0 * * *', generateMonthlyRentDues);
  cron.schedule('0 9 * * *', sendReminders);
  cron.schedule('30 9 * * *', sendContractExpiryAlerts);
  cron.schedule('0 1 * * *', applyLateFees);
  cron.schedule('0 2 * * *', releaseEscrow);
  cron.schedule('*/10 * * * *', retryWebhooks);
  generateMonthlyRentDues().catch((err) => logger.error(`Initial rent generation failed: ${err.message}`));
  logger.info('Scheduler started (rent collection, reminders, late fees, escrow, webhook retries)');
}

module.exports = {
  startScheduler, collectDueRents, generateMonthlyRentDues, sendReminders,
  sendContractExpiryAlerts, applyLateFees, releaseEscrow, retryWebhooks,
};
