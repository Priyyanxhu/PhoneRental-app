const crypto = require('crypto');
const { pool } = require('../config/db');
const logger = require('../config/logger');
const { notify } = require('../services/notificationService');
const { SYNC_EVENTS } = require('../services/realtimeService');

const ALLOWED_METHODS = ['UPI', 'IMPS', 'NEFT', 'Bank Transfer'];

let ensuredTablePromise = null;

async function ensureLenderRentTable() {
  if (!ensuredTablePromise) {
    ensuredTablePromise = pool
      .query(
        `CREATE TABLE IF NOT EXISTS lender_rent_payouts (
           id VARCHAR(64) PRIMARY KEY,
           contract_id VARCHAR(64) NOT NULL,
           lender_id VARCHAR(64) NOT NULL,
           listing_id VARCHAR(64),
           installment_no INTEGER NOT NULL,
           total_months INTEGER NOT NULL DEFAULT 5,
           amount DECIMAL(12,2) NOT NULL,
           due_date DATE NOT NULL,
           paid_date TIMESTAMPTZ,
           status VARCHAR(20) NOT NULL DEFAULT 'paid',
           payment_method VARCHAR(50) DEFAULT 'UPI',
           upi_id VARCHAR(100),
           utr_number VARCHAR(100),
           admin_notes TEXT,
           created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
           updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
         )`
      )
      .catch((err) => {
        ensuredTablePromise = null;
        logger.warn(`lender_rent_payouts table check warning: ${err.message}`);
      });
  }
  return ensuredTablePromise;
}

function toDateOnly(value) {
  if (!value) return new Date().toISOString().slice(0, 10);
  if (value instanceof Date && !Number.isNaN(value.getTime())) {
    return value.toISOString().slice(0, 10);
  }
  const str = String(value).trim();
  if (/^\d{4}-\d{2}-\d{2}/.test(str)) return str.slice(0, 10);
  const parsed = new Date(str);
  return Number.isNaN(parsed.getTime())
    ? new Date().toISOString().slice(0, 10)
    : parsed.toISOString().slice(0, 10);
}

function addMonthsClamped(dateStr, months) {
  const [y, m, d] = toDateOnly(dateStr).split('-').map((n) => Number(n));
  const totalMonths = (y * 12 + (m - 1)) + Number(months || 0);
  const targetYear = Math.floor(totalMonths / 12);
  const targetMonthIndex = totalMonths % 12;
  const maxDay = new Date(Date.UTC(targetYear, targetMonthIndex + 1, 0)).getUTCDate();
  const clampedDay = Math.min(d, maxDay);
  return new Date(Date.UTC(targetYear, targetMonthIndex, clampedDay)).toISOString().slice(0, 10);
}

function diffDaysFromToday(targetDateStr) {
  const todayStr = new Date().toISOString().slice(0, 10);
  const todayUtc = new Date(`${todayStr}T00:00:00Z`).getTime();
  const dueUtc = new Date(`${toDateOnly(targetDateStr)}T00:00:00Z`).getTime();
  return Math.round((dueUtc - todayUtc) / 86400000);
}

function shortCode(prefix, id) {
  const clean = String(id || '').replace(/[^a-z0-9]/gi, '').toUpperCase().slice(0, 8);
  return `${prefix}-${clean || '00000000'}`;
}

function formatDeviceSpecs(row) {
  const parts = [];
  if (row.storage_gb) parts.push(`${row.storage_gb}GB Storage`);
  if (row.battery_health_pct) parts.push(`${row.battery_health_pct}% Battery`);
  if (row.listing_city) parts.push(row.listing_city);
  return parts.length ? parts.join(' · ') : 'Verified Smartphone';
}

function sanitizePaymentMethod(method) {
  const raw = String(method || '').trim();
  const found = ALLOWED_METHODS.find((m) => m.toLowerCase() === raw.toLowerCase());
  return found || 'UPI';
}

async function fetchLenderCommitments() {
  await ensureLenderRentTable();

  const [commitmentsRes, payoutsRes] = await Promise.all([
    pool.query(
      `SELECT l.id AS listing_id,
              l.brand, l.model, l.imei, l.condition_grade, l.base_monthly_rent,
              COALESCE(l.rental_months, 5) AS rental_months,
              l.purchase_price, l.storage_gb, l.battery_health_pct, l.city AS listing_city,
              l.photos, l.box_photo_url, l.box_verification_status, l.box_verified_at,
              l.status AS listing_status, l.created_at AS listing_created_at,
              u.id AS lender_id, u.full_name AS lender_name, u.email AS lender_email,
              u.phone AS lender_phone, u.upi_id, u.bank_name, u.bank_account_no,
              u.ifsc_code, u.kyc_status, u.city AS lender_city, u.is_admin AS lender_is_admin,
              lc.id AS contract_id, lc.status AS contract_status,
              lc.start_date AS contract_start_date, lc.end_date AS contract_end_date,
              lc.lock_in_end_date AS contract_lock_in_end_date,
              lc.monthly_rent AS contract_monthly_rent
       FROM listings l
       JOIN users u ON u.id = l.lender_id
       LEFT JOIN LATERAL (
         SELECT c.id, c.status, c.start_date, c.end_date, c.lock_in_end_date, c.monthly_rent
         FROM contracts c
         WHERE c.listing_id = l.id AND c.status <> 'terminated'
         ORDER BY c.created_at DESC
         LIMIT 1
       ) lc ON true
       WHERE (l.box_verification_status = 'approved' OR l.status IN ('active', 'rented', 'returned', 'sold'))
         AND (
           (u.is_admin IS NOT TRUE AND LOWER(COALESCE(u.email, '')) <> 'platform@phonerent.app')
           OR EXISTS (
             SELECT 1 FROM lender_rent_payouts lrp
             WHERE lrp.listing_id = l.id::text
                OR lrp.contract_id = l.id::text
                OR (lc.id IS NOT NULL AND lrp.contract_id = lc.id::text)
           )
         )
       ORDER BY l.created_at DESC`
    ),
    pool.query(
      `SELECT * FROM lender_rent_payouts ORDER BY installment_no DESC, paid_date DESC, created_at DESC`
    ),
  ]);

  const rows = commitmentsRes.rows || [];
  const payoutRows = payoutsRes.rows || [];

  const enriched = rows.map((row) => {
    const contractId = row.contract_id || null;
    const listingId = row.listing_id;
    const recordId = contractId || listingId;
    const contractMonths = Math.max(5, Math.min(24, Number(row.rental_months || 5)));
    const monthlyRent = Number(row.contract_monthly_rent ?? row.base_monthly_rent ?? 0);

    const matchingPayouts = payoutRows.filter(
      (p) =>
        p.listing_id === listingId ||
        p.contract_id === listingId ||
        (contractId && p.contract_id === contractId)
    );

    const seenInstallments = new Set();
    const history = [];
    for (const p of matchingPayouts) {
      if (p.status && p.status !== 'paid') continue;
      const instNo = Number(p.installment_no || 1);
      if (seenInstallments.has(instNo)) continue;
      seenInstallments.add(instNo);
      history.push({
        id: p.id,
        installment_no: instNo,
        amount: Number(p.amount || monthlyRent),
        due_date: toDateOnly(p.due_date || p.paid_date || p.created_at),
        paid_date: p.paid_date || p.created_at,
        payment_method: p.payment_method || 'UPI',
        upi_id: p.upi_id || row.upi_id || '',
        utr_number: p.utr_number || '',
        admin_notes: p.admin_notes || '',
      });
    }
    history.sort((a, b) => a.installment_no - b.installment_no);

    const startDate = toDateOnly(row.contract_start_date || row.box_verified_at || row.listing_created_at);
    const endDate = row.contract_end_date
      ? toDateOnly(row.contract_end_date)
      : row.contract_lock_in_end_date
        ? toDateOnly(row.contract_lock_in_end_date)
        : addMonthsClamped(startDate, contractMonths);

    const paidInstallments = Math.min(contractMonths, history.length);
    const isSold = row.listing_status === 'sold' || row.contract_status === 'sold';
    const isCompleted = paidInstallments >= contractMonths || isSold || row.contract_status === 'completed';

    const nextDueDate = isCompleted ? endDate : addMonthsClamped(startDate, paidInstallments);
    const diffDays = isCompleted ? 0 : diffDaysFromToday(nextDueDate);

    let urgency = 'upcoming';
    let isOverdue = false;
    let isDueToday = false;
    let isDueSoon = false;

    if (isCompleted) {
      urgency = 'completed';
    } else if (diffDays < 0) {
      urgency = 'overdue';
      isOverdue = true;
    } else if (diffDays === 0) {
      urgency = 'due_today';
      isDueToday = true;
    } else if (diffDays <= 5) {
      urgency = 'due_soon';
      isDueSoon = true;
    }

    const totalContractAmount = monthlyRent * contractMonths;
    const totalPaidFromLedger = history.reduce((sum, h) => sum + Number(h.amount || 0), 0);
    const totalPaidSoFar = totalPaidFromLedger || (monthlyRent * paidInstallments);
    const remainingAmount = isCompleted ? 0 : Math.max(0, totalContractAmount - totalPaidSoFar);
    const currentInstallmentNo = isCompleted ? contractMonths : paidInstallments + 1;
    const photos = Array.isArray(row.photos) ? row.photos : [];
    const primaryPhoto = photos[0] || row.box_photo_url || '';

    return {
      id: recordId,
      contract_code: shortCode('PR-CTR', recordId),
      contract_months: contractMonths,
      monthly_rent: monthlyRent,
      start_date: startDate,
      end_date: endDate,
      paid_installments: paidInstallments,
      next_due_date: nextDueDate,
      current_installment_no: currentInstallmentNo,
      total_contract_amount: totalContractAmount,
      total_paid_so_far: totalPaidSoFar,
      remaining_amount: remainingAmount,
      diff_days: diffDays,
      urgency,
      is_overdue: isOverdue,
      is_due_today: isDueToday,
      is_due_soon: isDueSoon,
      is_completed: isCompleted,
      lender: {
        id: row.lender_id,
        user_code: shortCode('PR-USR', row.lender_id),
        name: row.lender_name || 'Verified Lender',
        email: row.lender_email || '',
        phone: row.lender_phone || '',
        upi_id: row.upi_id || '',
        bank_name: row.bank_name || '',
        bank_account_no: row.bank_account_no || '',
        ifsc_code: row.ifsc_code || '',
        kyc_status: row.kyc_status || 'pending',
        city: row.lender_city || row.listing_city || '',
      },
      device: {
        listing_id: listingId,
        device_code: shortCode('PR-DEV', listingId),
        brand: row.brand || '',
        model: row.model || '',
        specs: formatDeviceSpecs(row),
        color: '',
        imei: row.imei || '',
        photo_url: primaryPhoto,
        condition_grade: row.condition_grade || 'good',
        purchase_price: Number(row.purchase_price || 0),
        original_box_verified: row.box_verification_status === 'approved',
      },
      history,
    };
  });

  const urgencyRank = { overdue: 0, due_today: 1, due_soon: 2, upcoming: 3, completed: 4 };
  enriched.sort((a, b) => {
    const rankDiff = (urgencyRank[a.urgency] ?? 5) - (urgencyRank[b.urgency] ?? 5);
    if (rankDiff !== 0) return rankDiff;
    return String(a.next_due_date).localeCompare(String(b.next_due_date));
  });

  return enriched;
}

function computeStats(lenders) {
  const activeLenders = lenders.filter((l) => !l.is_completed);
  const overdueCount = lenders.filter((l) => l.is_overdue || l.is_due_today).length;
  const dueSoonCount = lenders.filter((l) => l.is_due_soon).length;
  const completedCount = lenders.filter((l) => l.is_completed).length;

  const totalMonthlyLiability = activeLenders.reduce((sum, l) => sum + Number(l.monthly_rent || 0), 0);
  const totalPaidAllTime = lenders.reduce((sum, l) => sum + Number(l.total_paid_so_far || 0), 0);

  return {
    total_lenders: lenders.length,
    active_lenders: activeLenders.length,
    overdue_count: overdueCount,
    due_soon_count: dueSoonCount,
    completed_count: completedCount,
    has_critical_due: overdueCount > 0,
    total_monthly_liability: totalMonthlyLiability,
    total_paid_all_time: totalPaidAllTime,
  };
}

function buildAlerts(lenders) {
  const alerts = [];
  for (const l of lenders) {
    const upiLabel = l.lender.upi_id || l.lender.bank_account_no || 'registered payout account';
    if (l.is_due_today) {
      alerts.push({
        type: 'danger',
        title: `Rent Due Today for ${l.lender.name}`,
        message: `Monthly rent of ₹${l.monthly_rent.toLocaleString('en-IN')} for ${l.device.brand} ${l.device.model} is due TODAY. Pay via ${upiLabel}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    } else if (l.is_overdue) {
      alerts.push({
        type: 'danger',
        title: `Overdue Rent: ${l.lender.name}`,
        message: `Rent payment is ${Math.abs(l.diff_days)} day(s) overdue (₹${l.monthly_rent.toLocaleString('en-IN')}). Disburse to ${upiLabel}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    } else if (l.is_due_soon) {
      alerts.push({
        type: 'warning',
        title: `Date aa rahi hai: ${l.lender.name}`,
        message: `Rent of ₹${l.monthly_rent.toLocaleString('en-IN')} is due in ${l.diff_days} day(s) on ${l.next_due_date}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    }
  }
  return alerts;
}

// GET /api/v1/admin/lender-rents
async function getLenderRents(req, res) {
  try {
    const lenders = await fetchLenderCommitments();
    const stats = computeStats(lenders);
    const alerts = buildAlerts(lenders);
    return res.json({ lenders, stats, alerts });
  } catch (err) {
    logger.error(`getLenderRents failed: ${err.message}`);
    return res.status(500).json({ error: err.message || 'Failed to fetch lender rents' });
  }
}

// POST /api/v1/admin/lender-rents/:id/pay
async function payLenderRent(req, res) {
  const { id } = req.params;
  const rawUtr = req.body?.utr_number != null ? String(req.body.utr_number).trim() : '';
  const rawNotes = req.body?.admin_notes != null ? String(req.body.admin_notes).trim() : '';
  const paymentMethod = sanitizePaymentMethod(req.body?.payment_method);

  if (rawUtr.length > 100) {
    return res.status(400).json({ error: 'UTR / Reference number must be 100 characters or fewer' });
  }
  if (rawNotes.length > 500) {
    return res.status(400).json({ error: 'Admin notes must be 500 characters or fewer' });
  }

  const lenders = await fetchLenderCommitments();
  const target = lenders.find((l) => l.id === id || l.device.listing_id === id);

  if (!target) {
    return res.status(404).json({ error: 'Lender contract or approved listing not found' });
  }

  if (target.is_completed || target.paid_installments >= target.contract_months) {
    return res.status(400).json({ error: `All ${target.contract_months} contract installments are already settled` });
  }

  const currentInstallment = target.paid_installments + 1;
  const utr = rawUtr || `${paymentMethod.replace(/[^A-Z]/gi, '').slice(0, 4).toUpperCase()}${Date.now().toString().slice(-8)}${Math.floor(100 + Math.random() * 900)}`;
  const adminNotes = rawNotes || `Month ${currentInstallment} rent disbursed via ${paymentMethod}.`;
  const payoutId = `lrp-${crypto.randomUUID().replace(/-/g, '').slice(0, 12)}`;
  const gatewayRef = `${paymentMethod}:${utr}${rawNotes ? ` — ${rawNotes}` : ''}`.slice(0, 255);

  const client = await pool.connect();
  let insertedRow;
  try {
    await client.query('BEGIN');

    const { rows: existingPaid } = await client.query(
      `SELECT id FROM lender_rent_payouts
       WHERE (listing_id = $1 OR contract_id = $2 OR contract_id = $1)
         AND installment_no = $3 AND status = 'paid'
       LIMIT 1`,
      [target.device.listing_id, target.id, currentInstallment]
    );
    if (existingPaid.length) {
      await client.query('ROLLBACK');
      return res.status(409).json({ error: `Month ${currentInstallment} installment has already been paid` });
    }

    const { rows: inserted } = await client.query(
      `INSERT INTO lender_rent_payouts (
         id, contract_id, lender_id, listing_id, installment_no, total_months,
         amount, due_date, paid_date, status, payment_method, upi_id, utr_number, admin_notes
       ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, NOW(), 'paid', $9, $10, $11, $12)
       RETURNING *`,
      [
        payoutId,
        target.id,
        target.lender.id,
        target.device.listing_id,
        currentInstallment,
        target.contract_months,
        target.monthly_rent,
        target.next_due_date,
        paymentMethod,
        target.lender.upi_id || '',
        utr,
        adminNotes,
      ]
    );
    insertedRow = inserted[0];

    await client.query(
      `INSERT INTO payout_requests (lender_id, amount, status, gateway_ref)
       VALUES ($1, $2, $3, $4)`,
      [target.lender.id, target.monthly_rent, 'approved', gatewayRef]
    );

    await client.query('COMMIT');
  } catch (err) {
    try { await client.query('ROLLBACK'); } catch (_) {}
    logger.error(`payLenderRent failed: ${err.message}`);
    return res.status(500).json({ error: err.message || 'Failed to record rent payment' });
  } finally {
    client.release();
  }

  try {
    const dest = target.lender.upi_id || target.lender.bank_account_no || 'your linked payout account';
    await notify(
      target.lender.id,
      `Month ${currentInstallment} Rent Payout Credited! 💸`,
      `₹${target.monthly_rent.toLocaleString('en-IN')} rent for your ${target.device.brand} ${target.device.model} has been sent to ${dest} (Ref: ${utr}).`,
      'payout'
    );
  } catch (err) {
    logger.warn(`Lender payout notification failed: ${err.message}`);
  }

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.paymentUpdated, {
      entity: 'lender_rent_payout',
      lender_id: target.lender.id,
      listing_id: target.device.listing_id,
      contract_id: target.id,
      installment_no: currentInstallment,
    });
    broadcast(SYNC_EVENTS.notificationCreated, {
      user_id: target.lender.id,
      type: 'payout',
    });
    broadcast(SYNC_EVENTS.dashboardInvalidated, {
      entity: 'lender_rent_payout',
      lender_id: target.lender.id,
    });
  }

  const updatedLenders = await fetchLenderCommitments();
  const updatedLender = updatedLenders.find((l) => l.id === target.id || l.device.listing_id === target.device.listing_id) || null;
  const stats = computeStats(updatedLenders);

  return res.json({
    success: true,
    message: updatedLender && !updatedLender.is_completed
      ? `Rent payment of ₹${target.monthly_rent.toLocaleString('en-IN')} recorded for Month ${currentInstallment}! Next due date set to ${updatedLender.next_due_date}.`
      : `Rent payment of ₹${target.monthly_rent.toLocaleString('en-IN')} recorded for Month ${currentInstallment}! Contract schedule settled.`,
    payout: insertedRow,
    updatedLender,
    stats,
  });
}

// Used by adminController.stats for real-time sidebar badges
async function getLenderRentDueCounts() {
  try {
    const lenders = await fetchLenderCommitments();
    const overdueCount = lenders.filter((l) => l.is_overdue || l.is_due_today).length;
    const dueSoonCount = lenders.filter((l) => l.is_due_soon).length;
    return {
      overdueCount,
      dueSoonCount,
      hasCriticalDue: overdueCount > 0,
    };
  } catch (err) {
    logger.warn(`getLenderRentDueCounts warning: ${err.message}`);
    return { overdueCount: 0, dueSoonCount: 0, hasCriticalDue: false };
  }
}

module.exports = {
  getLenderRents,
  payLenderRent,
  getLenderRentDueCounts,
};
