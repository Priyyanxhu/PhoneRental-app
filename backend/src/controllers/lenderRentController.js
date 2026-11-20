const { pool } = require('../config/db');

/**
 * Lender Rent & 5-Month Commitment Payouts Controller
 * Tracks every user who has lent their smartphone on PhoneRent,
 * calculates monthly rental payouts due to lenders, payment periods,
 * and records UPI disbursements with automatic next-due calculation
 * and red-highlight urgency triggers.
 */

// In-memory / persistent ledger state for demo lenders
let persistentLenderRecords = null;

function initializeDefaultLenders() {
  const today = new Date();
  
  // Date formatting helpers
  const fmt = (d) => d.toISOString().split('T')[0];
  
  // Lender 1: DUE TODAY / OVERDUE -> triggers RED highlight on sidebar!
  const l1Start = new Date(today);
  l1Start.setMonth(today.getMonth() - 1);
  l1Start.setDate(today.getDate() - 1); // 1 day overdue!
  
  const l1NextDue = new Date(today);
  l1NextDue.setDate(today.getDate()); // Due today!

  // Lender 2: DUE IN 3 DAYS -> triggers "Date a rahi hai" upcoming warning!
  const l2NextDue = new Date(today);
  l2NextDue.setDate(today.getDate() + 3);

  // Lender 3: Due in 12 days
  const l3NextDue = new Date(today);
  l3NextDue.setDate(today.getDate() + 12);

  // Lender 4: Completed 5/5 Months
  const l4Start = new Date(today);
  l4Start.setMonth(today.getMonth() - 5);

  return [
    {
      id: 'lr-ctr-101',
      contract_code: 'PR-CTR-S24U-01',
      contract_months: 5,
      monthly_rent: 4200,
      start_date: fmt(l1Start),
      end_date: fmt(new Date(l1Start.getTime() + 150 * 86400000)),
      paid_installments: 1, // Month 1 paid, Month 2 due today!
      next_due_date: fmt(l1NextDue),
      lender: {
        id: 'usr-lnd-001',
        user_code: 'PR-USR-89D12A',
        name: 'Rohit Sharma',
        email: 'rohit.sharma88@gmail.com',
        phone: '+91 98201-49210',
        upi_id: 'rohitsharma@oksbi',
        bank_name: 'HDFC Bank',
        bank_account_no: '••••••••4821',
        ifsc_code: 'HDFC0001234',
        kyc_status: 'verified',
        city: 'Mumbai',
      },
      device: {
        listing_id: 'lst-dev-01',
        device_code: 'PR-DEV-S24U',
        brand: 'Samsung',
        model: 'Galaxy S24 Ultra',
        specs: '12GB RAM · 512GB Storage · Titanium Black',
        color: 'Titanium Black',
        imei: '358921098472910',
        photo_url: 'https://images.unsplash.com/photo-1610945265064-0e34e5519bbf?w=800&auto=format&fit=crop',
        condition_grade: 'Excellent (Like New)',
        purchase_price: 129999,
        original_box_verified: true,
      },
      history: [
        {
          installment_no: 1,
          amount: 4200,
          due_date: fmt(l1Start),
          paid_date: new Date(l1Start.getTime() + 1 * 86400000).toISOString(),
          payment_method: 'UPI',
          upi_id: 'rohitsharma@oksbi',
          utr_number: 'UPI482910482190',
          admin_notes: 'Month 1 rental advance disbursed via GPay UPI.',
        }
      ]
    },
    {
      id: 'lr-ctr-102',
      contract_code: 'PR-CTR-IP16P-02',
      contract_months: 5,
      monthly_rent: 4900,
      start_date: '2026-09-23',
      end_date: '2027-02-23',
      paid_installments: 2, // Month 1 & 2 paid, Month 3 due in 3 days!
      next_due_date: fmt(l2NextDue),
      lender: {
        id: 'usr-lnd-002',
        user_code: 'PR-USR-73B49C',
        name: 'Priya Patel',
        email: 'priyapatel.tech@gmail.com',
        phone: '+91 98450-28194',
        upi_id: 'priyapatel@axl',
        bank_name: 'ICICI Bank',
        bank_account_no: '••••••••9102',
        ifsc_code: 'ICIC0000456',
        kyc_status: 'verified',
        city: 'Bengaluru',
      },
      device: {
        listing_id: 'lst-dev-02',
        device_code: 'PR-DEV-IP16P',
        brand: 'Apple',
        model: 'iPhone 16 Pro Max',
        specs: '8GB RAM · 256GB Storage · Desert Titanium',
        color: 'Desert Titanium',
        imei: '359812048591024',
        photo_url: 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop',
        condition_grade: 'Pristine A+',
        purchase_price: 144900,
        original_box_verified: true,
      },
      history: [
        {
          installment_no: 1,
          amount: 4900,
          due_date: '2026-09-23',
          paid_date: '2026-09-23T14:20:00Z',
          payment_method: 'UPI',
          upi_id: 'priyapatel@axl',
          utr_number: 'UPI389201948123',
          admin_notes: 'Month 1 rent sent to Axis Bank UPI.',
        },
        {
          installment_no: 2,
          amount: 4900,
          due_date: '2026-10-23',
          paid_date: '2026-10-23T11:05:00Z',
          payment_method: 'UPI',
          upi_id: 'priyapatel@axl',
          utr_number: 'UPI390491823901',
          admin_notes: 'Month 2 rent disbursed.',
        }
      ]
    },
    {
      id: 'lr-ctr-103',
      contract_code: 'PR-CTR-PX9P-03',
      contract_months: 5,
      monthly_rent: 3800,
      start_date: '2026-11-02',
      end_date: '2027-04-02',
      paid_installments: 1,
      next_due_date: fmt(l3NextDue),
      lender: {
        id: 'usr-lnd-003',
        user_code: 'PR-USR-51F88D',
        name: 'Amitabh Sen',
        email: 'amitabh.sen.kol@gmail.com',
        phone: '+91 98300-47120',
        upi_id: 'amitabhsen@paytm',
        bank_name: 'State Bank of India',
        bank_account_no: '••••••••3319',
        ifsc_code: 'SBIN0000123',
        kyc_status: 'verified',
        city: 'Kolkata',
      },
      device: {
        listing_id: 'lst-dev-03',
        device_code: 'PR-DEV-PX9P',
        brand: 'Google',
        model: 'Pixel 9 Pro XL',
        specs: '16GB RAM · 256GB Storage · Obsidian Black',
        color: 'Obsidian Black',
        imei: '354891029481029',
        photo_url: 'https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop',
        condition_grade: 'Excellent',
        purchase_price: 124999,
        original_box_verified: true,
      },
      history: [
        {
          installment_no: 1,
          amount: 3800,
          due_date: '2026-11-02',
          paid_date: '2026-11-02T16:45:00Z',
          payment_method: 'UPI',
          upi_id: 'amitabhsen@paytm',
          utr_number: 'UPI491029481029',
          admin_notes: 'Month 1 rent sent via Paytm UPI.',
        }
      ]
    },
    {
      id: 'lr-ctr-104',
      contract_code: 'PR-CTR-OP13-04',
      contract_months: 5,
      monthly_rent: 3200,
      start_date: fmt(l4Start),
      end_date: fmt(today),
      paid_installments: 5, // All 5 months completed!
      next_due_date: fmt(today),
      lender: {
        id: 'usr-lnd-004',
        user_code: 'PR-USR-99E23A',
        name: 'Kavita Reddy',
        email: 'kavita.reddy.blr@gmail.com',
        phone: '+91 98860-91283',
        upi_id: 'kavitareddy@ybl',
        bank_name: 'Axis Bank',
        bank_account_no: '••••••••7721',
        ifsc_code: 'UTIB0000789',
        kyc_status: 'verified',
        city: 'Hyderabad',
      },
      device: {
        listing_id: 'lst-dev-04',
        device_code: 'PR-DEV-OP13',
        brand: 'OnePlus',
        model: 'OnePlus 13',
        specs: '16GB RAM · 512GB Storage · Midnight Black',
        color: 'Midnight Black',
        imei: '352981048201948',
        photo_url: 'https://images.unsplash.com/photo-1580910051074-3eb694886505?w=800&auto=format&fit=crop',
        condition_grade: 'Good',
        purchase_price: 69999,
        original_box_verified: true,
      },
      history: [
        { installment_no: 1, amount: 3200, due_date: 'Month 1', paid_date: '2026-06-15T12:00:00Z', payment_method: 'UPI', upi_id: 'kavitareddy@ybl', utr_number: 'UPI1001' },
        { installment_no: 2, amount: 3200, due_date: 'Month 2', paid_date: '2026-07-15T12:00:00Z', payment_method: 'UPI', upi_id: 'kavitareddy@ybl', utr_number: 'UPI1002' },
        { installment_no: 3, amount: 3200, due_date: 'Month 3', paid_date: '2026-08-15T12:00:00Z', payment_method: 'UPI', upi_id: 'kavitareddy@ybl', utr_number: 'UPI1003' },
        { installment_no: 4, amount: 3200, due_date: 'Month 4', paid_date: '2026-09-15T12:00:00Z', payment_method: 'UPI', upi_id: 'kavitareddy@ybl', utr_number: 'UPI1004' },
        { installment_no: 5, amount: 3200, due_date: 'Month 5', paid_date: '2026-10-15T12:00:00Z', payment_method: 'UPI', upi_id: 'kavitareddy@ybl', utr_number: 'UPI1005' },
      ]
    }
  ];
}

function getEnrichedLenders() {
  if (!persistentLenderRecords) {
    persistentLenderRecords = initializeDefaultLenders();
  }

  const today = new Date();
  today.setHours(0, 0, 0, 0);

  return persistentLenderRecords.map((item) => {
    const isCompleted = item.paid_installments >= item.contract_months;
    const dueDate = new Date(item.next_due_date);
    dueDate.setHours(0, 0, 0, 0);

    const diffDays = Math.round((dueDate.getTime() - today.getTime()) / (1000 * 60 * 60 * 24));

    let urgency = 'upcoming';
    let is_overdue = false;
    let is_due_today = false;
    let is_due_soon = false;

    if (isCompleted) {
      urgency = 'completed';
    } else if (diffDays < 0) {
      urgency = 'overdue';
      is_overdue = true;
    } else if (diffDays === 0) {
      urgency = 'due_today';
      is_due_today = true;
    } else if (diffDays <= 3) {
      urgency = 'due_soon';
      is_due_soon = true;
    }

    const current_installment_no = isCompleted ? item.contract_months : item.paid_installments + 1;
    const total_contract_amount = item.monthly_rent * item.contract_months;
    const total_paid_so_far = item.monthly_rent * item.paid_installments;
    const remaining_amount = total_contract_amount - total_paid_so_far;

    return {
      ...item,
      current_installment_no,
      total_contract_amount,
      total_paid_so_far,
      remaining_amount,
      diff_days: diffDays,
      urgency,
      is_overdue,
      is_due_today,
      is_due_soon,
      is_completed: isCompleted,
    };
  });
}

function computeStats(lenders) {
  const activeLenders = lenders.filter((l) => !l.is_completed);
  const overdueCount = lenders.filter((l) => l.is_overdue || l.is_due_today).length;
  const dueSoonCount = lenders.filter((l) => l.is_due_soon).length;
  const completedCount = lenders.filter((l) => l.is_completed).length;

  const totalMonthlyLiability = activeLenders.reduce((sum, l) => sum + (l.monthly_rent || 0), 0);
  const totalPaidAllTime = lenders.reduce((sum, l) => sum + (l.total_paid_so_far || 0), 0);

  return {
    total_lenders: lenders.length,
    active_lenders: activeLenders.length,
    overdue_count: overdueCount,
    due_soon_count: dueSoonCount,
    completed_count: completedCount,
    has_critical_due: overdueCount > 0, // When true, highlights sidebar in RED!
    total_monthly_liability: totalMonthlyLiability,
    total_paid_all_time: totalPaidAllTime,
  };
}

// GET /api/v1/admin/lender-rents (All lent phones, users, contracts & dues)
async function getLenderRents(req, res) {
  try {
    const lenders = getEnrichedLenders();
    const stats = computeStats(lenders);

    // Also check for critical payment alerts
    const alerts = [];
    lenders.forEach((l) => {
      if (l.is_due_today) {
        alerts.push({
          type: 'danger',
          title: `Rent Due Today for ${l.lender.name}`,
          message: `Monthly rent of ₹${l.monthly_rent.toLocaleString('en-IN')} for ${l.device.brand} ${l.device.model} is due TODAY. Pay via UPI: ${l.lender.upi_id}.`,
          lender_id: l.lender.id,
          contract_id: l.id,
        });
      } else if (l.is_overdue) {
        alerts.push({
          type: 'danger',
          title: `Overdue Rent: ${l.lender.name}`,
          message: `Rent payment is ${Math.abs(l.diff_days)} day(s) overdue (₹${l.monthly_rent.toLocaleString('en-IN')}). Disburse immediately to ${l.lender.upi_id}.`,
          lender_id: l.lender.id,
          contract_id: l.id,
        });
      } else if (l.is_due_soon) {
        alerts.push({
          type: 'warning',
          title: `Date aa rahi hai: ${l.lender.name}`,
          message: `Rent of ₹${l.monthly_rent.toLocaleString('en-IN')} is due in ${l.diff_days} day(s) on ${l.next_due_date}. Timely payment kar dena.`,
          lender_id: l.lender.id,
          contract_id: l.id,
        });
      }
    });

    return res.json({
      lenders,
      stats,
      alerts,
    });
  } catch (err) {
    console.error('getLenderRents error:', err);
    return res.status(500).json({ error: err.message || 'Failed to fetch lender rents' });
  }
}

// POST /api/v1/admin/lender-rents/:id/pay (Admin clicks "Mark as Paid")
async function payLenderRent(req, res) {
  try {
    const { id } = req.params;
    const { utr_number, admin_notes, payment_method } = req.body || {};

    const lenders = getEnrichedLenders();
    const target = persistentLenderRecords.find((l) => l.id === id);

    if (!target) {
      return res.status(404).json({ error: 'Lender contract not found' });
    }

    if (target.paid_installments >= target.contract_months) {
      return res.status(400).json({ error: 'All 5 contract installments are already paid' });
    }

    const currentInstallment = target.paid_installments + 1;
    const paidDate = new Date();
    const utr = utr_number || `UPI${Date.now().toString().slice(-8)}${Math.floor(100 + Math.random() * 900)}`;

    // 1. Record installment payment in history
    const record = {
      installment_no: currentInstallment,
      amount: target.monthly_rent,
      due_date: target.next_due_date,
      paid_date: paidDate.toISOString(),
      payment_method: payment_method || 'UPI',
      upi_id: target.lender.upi_id,
      utr_number: utr,
      admin_notes: admin_notes || `Month ${currentInstallment} rent disbursed by Admin.`,
    };

    target.history = target.history || [];
    target.history.unshift(record);

    // 2. Increment paid installments
    target.paid_installments = currentInstallment;

    // 3. Automatically advance Next Due Date by exactly 1 month
    const nextDue = new Date(target.next_due_date);
    nextDue.setMonth(nextDue.getMonth() + 1);
    target.next_due_date = nextDue.toISOString().split('T')[0];

    // Persist to DB table if available
    try {
      await pool.query(
        `INSERT INTO lender_rent_payouts (
           id, contract_id, lender_id, installment_no, total_months, amount,
           due_date, paid_date, status, payment_method, upi_id, utr_number, admin_notes
         ) VALUES ($1, $2, $3, $4, $5, $6, $7, NOW(), 'paid', $8, $9, $10, $11)`,
        [
          'lrp-' + Date.now().toString(36),
          target.id,
          target.lender.id,
          currentInstallment,
          target.contract_months,
          target.monthly_rent,
          record.due_date,
          record.payment_method,
          record.upi_id,
          utr,
          record.admin_notes,
        ]
      );
    } catch (_) {}

    const updatedLenders = getEnrichedLenders();
    const stats = computeStats(updatedLenders);

    return res.json({
      success: true,
      message: `Rent payment of ₹${target.monthly_rent.toLocaleString('en-IN')} recorded for Month ${currentInstallment}! Next due date set to ${target.next_due_date}.`,
      updatedLender: updatedLenders.find((l) => l.id === id),
      stats,
    });
  } catch (err) {
    console.error('payLenderRent error:', err);
    return res.status(500).json({ error: err.message || 'Failed to record rent payment' });
  }
}

// Function used by adminController.stats to power real-time sidebar badges
function getLenderRentDueCounts() {
  const lenders = getEnrichedLenders();
  const overdueCount = lenders.filter((l) => l.is_overdue || l.is_due_today).length;
  const dueSoonCount = lenders.filter((l) => l.is_due_soon).length;
  return {
    overdueCount,
    dueSoonCount,
    hasCriticalDue: overdueCount > 0,
  };
}

module.exports = {
  getLenderRents,
  payLenderRent,
  getLenderRentDueCounts,
};

