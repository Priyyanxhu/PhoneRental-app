const { pool } = require('../config/db');

/**
 * FAQs & Knowledge Base Controller
 * Enables dynamic self-service answers for customers across Android App & Web.
 * Administrators can add, edit, reorder, toggle, and delete FAQs from the Admin Portal.
 */

const DEFAULT_FAQS = [
  // 1. Renting
  {
    id: 'faq-rent-01',
    question: 'How does renting a phone work on PhoneRent?',
    answer: 'Browse 180+ smartphones across Samsung, Apple, OnePlus, Google, Xiaomi, Vivo, etc. Select your desired rental tenure (3, 7, 15, or 30+ days), complete instant digital KYC verification, and pay the first rental cycle + refundable security deposit. Your phone will be delivered securely to your doorstep.',
    category: 'Renting',
    sort_order: 1,
    is_active: true,
  },
  {
    id: 'faq-rent-02',
    question: 'Can I extend my active phone rental period?',
    answer: 'Yes! Open "My Contracts" in the app, select your active rental contract, and tap "Extend Lease". Daily rates are adjusted automatically without having to return and re-rent.',
    category: 'Renting',
    sort_order: 2,
    is_active: true,
  },
  {
    id: 'faq-rent-03',
    question: 'What happens if I return the phone late?',
    answer: 'A grace period of 3 hours is included with every rental. After that, standard daily rental rates plus a nominal late fee will apply until device pickup or handover is verified.',
    category: 'Renting',
    sort_order: 3,
    is_active: true,
  },
  {
    id: 'faq-rent-04',
    question: 'Can I permanently buy the phone I am renting (Rent-to-Own)?',
    answer: 'Yes! You can choose the Rent-to-Own buyout option anytime. 70% of your paid rental amount is deducted directly from the final device market value.',
    category: 'Renting',
    sort_order: 4,
    is_active: true,
  },

  // 2. Payments & Deposits
  {
    id: 'faq-pay-01',
    question: 'Is the security deposit 100% refundable?',
    answer: 'Yes, 100% refundable! Your deposit is held securely in an RBI-compliant escrow account during the rental duration. Once the phone is picked up and passes the diagnostic inspection, the full amount is credited back to your linked bank account or UPI within 24 to 48 hours.',
    category: 'Payments',
    sort_order: 5,
    is_active: true,
  },
  {
    id: 'faq-pay-02',
    question: 'What payment methods are supported on PhoneRent?',
    answer: 'We support all major payment methods including UPI (Google Pay, PhonePe, Paytm, BHIM), Debit & Credit Cards (Visa, Mastercard, RuPay), and Net Banking.',
    category: 'Payments',
    sort_order: 6,
    is_active: true,
  },
  {
    id: 'faq-pay-03',
    question: 'When do lenders receive their rental earnings payouts?',
    answer: 'Lender earnings are credited directly to your primary verified UPI ID on the 5th of each calendar month or within 3 business days following the completion of each rental cycle.',
    category: 'Payments',
    sort_order: 7,
    is_active: true,
  },

  // 3. Damages & Protection
  {
    id: 'faq-dam-01',
    question: 'What if the phone gets damaged during my rental?',
    answer: 'All rentals include standard PhoneRent Shield protection. Normal cosmetic wear & tear is 100% covered. In case of accidental drops or liquid spills, transparent pre-fixed repair rate cards apply, covered up to 80% under standard protection.',
    category: 'Damages',
    sort_order: 8,
    is_active: true,
  },
  {
    id: 'faq-dam-02',
    question: 'What happens in case of theft or total loss?',
    answer: 'If the device is stolen or lost, immediately report it via the Complaints Desk in the app and file an official police FIR within 24 hours to initiate insurance claim processing.',
    category: 'Damages',
    sort_order: 9,
    is_active: true,
  },
  {
    id: 'faq-dam-03',
    question: 'Is the rented device certified and sanitized?',
    answer: 'Yes! Every device undergoes our rigorous 28-point diagnostic hardware audit, battery health check, camera & sensor testing, and medical-grade sanitization before being packaged.',
    category: 'Damages',
    sort_order: 10,
    is_active: true,
  },

  // 4. Lending (Phone Owners)
  {
    id: 'faq-lend-01',
    question: 'How do I list my phone to earn passive income as a lender?',
    answer: 'Tap "List Phone" from the home screen or lender dashboard. Provide details (Brand, Model, RAM/Storage, photos, original box IMEI evidence, and purchase bill). Once approved by our audit team, your device goes live to start earning monthly rent.',
    category: 'Lending',
    sort_order: 11,
    is_active: true,
  },
  {
    id: 'faq-lend-02',
    question: 'Is my phone safe when rented out to other users?',
    answer: 'Yes! Renters must complete strict biometric KYC verification (Aadhaar & PAN), pay a security deposit into escrow, and sign a legally binding digital rental agreement. All devices are tracked and covered by PhoneRent guarantee.',
    category: 'Lending',
    sort_order: 12,
    is_active: true,
  },
  {
    id: 'faq-lend-03',
    question: 'What condition does my phone need to be in to qualify for listing?',
    answer: 'Devices must be in good working condition with clean displays, battery health above 80%, fully functional cameras and sensors, clean IMEI (not blacklisted), and valid proof of purchase.',
    category: 'Lending',
    sort_order: 13,
    is_active: true,
  },

  // 5. Delivery & Logistics
  {
    id: 'faq-del-01',
    question: 'How does doorstep delivery and pickup work?',
    answer: 'We partner with certified courier services including Shiprocket, BlueDart, and Delhivery. Deliveries and returns are fully tracked with OTP-authenticated handovers to ensure safe transit.',
    category: 'Delivery',
    sort_order: 14,
    is_active: true,
  },
  {
    id: 'faq-del-02',
    question: 'How long does phone delivery take?',
    answer: 'For metro cities, delivery is completed within 24 hours (same-day or next-day). For Tier 2 and Tier 3 locations, delivery typically takes 2 to 3 business days.',
    category: 'Delivery',
    sort_order: 15,
    is_active: true,
  },

  // 6. KYC & Verification
  {
    id: 'faq-kyc-01',
    question: 'What documents are required for KYC verification?',
    answer: 'Renters need a valid Government-issued Photo ID (Aadhaar Card, PAN Card, or Passport) and a quick real-time selfie liveness check. Verification is automated and takes less than 2 minutes.',
    category: 'Verification',
    sort_order: 16,
    is_active: true,
  },
];

const VALID_CATEGORIES = [
  'Renting',
  'Payments',
  'Damages',
  'Lending',
  'Delivery',
  'Verification',
  'General',
];

let seeded = false;

async function ensureFaqsSeeded() {
  if (seeded) return;
  try {
    const { rows } = await pool.query('SELECT COUNT(*) as count FROM faqs');
    const count = parseInt(rows[0]?.count || '0', 10);
    if (count === 0) {
      for (const item of DEFAULT_FAQS) {
        await pool.query(
          `INSERT INTO faqs (id, question, answer, category, sort_order, is_active)
           VALUES ($1, $2, $3, $4, $5, $6)
           ON CONFLICT (id) DO NOTHING`,
          [item.id, item.question, item.answer, item.category, item.sort_order, item.is_active]
        );
      }
    }
    seeded = true;
  } catch (err) {
    // If table not created yet or fallback mode
    seeded = true;
  }
}

// GET /api/v1/support/faq or /api/v1/faqs (Public endpoint for App & Web)
async function getPublicFaqs(req, res) {
  await ensureFaqsSeeded();
  try {
    const { rows } = await pool.query(
      `SELECT id, question, answer, category, sort_order
       FROM faqs
       WHERE is_active = true
       ORDER BY sort_order ASC, created_at ASC`
    );
    if (rows && rows.length > 0) {
      return res.json({ faqs: rows, total: rows.length });
    }
  } catch (_) {}

  // Fallback to defaults if DB is offline or empty
  const activeDefaults = DEFAULT_FAQS.filter((f) => f.is_active);
  return res.json({ faqs: activeDefaults, total: activeDefaults.length });
}

// GET /api/v1/admin/faqs (Admin endpoint)
async function adminListFaqs(req, res) {
  await ensureFaqsSeeded();
  try {
    const { rows } = await pool.query(
      `SELECT * FROM faqs ORDER BY sort_order ASC, created_at ASC`
    );
    const faqs = rows && rows.length > 0 ? rows : DEFAULT_FAQS;

    const stats = {
      total: faqs.length,
      active: faqs.filter((f) => f.is_active).length,
      inactive: faqs.filter((f) => !f.is_active).length,
      categories: Array.from(new Set(faqs.map((f) => f.category))).length,
    };

    return res.json({ faqs, stats });
  } catch (err) {
    return res.json({
      faqs: DEFAULT_FAQS,
      stats: {
        total: DEFAULT_FAQS.length,
        active: DEFAULT_FAQS.length,
        inactive: 0,
        categories: VALID_CATEGORIES.length,
      },
    });
  }
}

// POST /api/v1/admin/faqs (Create new FAQ)
async function adminCreateFaq(req, res) {
  const { question, answer, category, sort_order, is_active } = req.body || {};

  if (!question || typeof question !== 'string' || !question.trim()) {
    return res.status(400).json({ error: 'Question is required' });
  }
  if (!answer || typeof answer !== 'string' || !answer.trim()) {
    return res.status(400).json({ error: 'Answer is required' });
  }

  const cat = VALID_CATEGORIES.includes(category) ? category : 'General';
  const order = Number.isInteger(Number(sort_order)) ? Number(sort_order) : 10;
  const active = is_active !== false;
  const id = 'faq-' + Date.now().toString(36) + Math.random().toString(36).slice(2, 6);

  try {
    const { rows } = await pool.query(
      `INSERT INTO faqs (id, question, answer, category, sort_order, is_active, created_at, updated_at)
       VALUES ($1, $2, $3, $4, $5, $6, NOW(), NOW())
       RETURNING *`,
      [id, question.trim(), answer.trim(), cat, order, active]
    );

    return res.status(201).json(rows[0] || {
      id,
      question: question.trim(),
      answer: answer.trim(),
      category: cat,
      sort_order: order,
      is_active: active,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    });
  } catch (err) {
    console.error('adminCreateFaq error:', err);
    return res.status(500).json({ error: err.message || 'Failed to create FAQ' });
  }
}

// PUT /api/v1/admin/faqs/:id (Update FAQ)
async function adminUpdateFaq(req, res) {
  const { id } = req.params;
  const { question, answer, category, sort_order, is_active } = req.body || {};

  try {
    const { rows: existing } = await pool.query('SELECT * FROM faqs WHERE id = $1', [id]);
    const current = existing[0] || {};

    const q = question !== undefined ? String(question).trim() : current.question;
    const a = answer !== undefined ? String(answer).trim() : current.answer;
    const cat = category !== undefined ? (VALID_CATEGORIES.includes(category) ? category : current.category) : current.category;
    const order = sort_order !== undefined ? Number(sort_order) : (current.sort_order || 0);
    const active = is_active !== undefined ? Boolean(is_active) : (current.is_active !== false);

    const { rows } = await pool.query(
      `UPDATE faqs
       SET question = $1, answer = $2, category = $3, sort_order = $4, is_active = $5, updated_at = NOW()
       WHERE id = $6
       RETURNING *`,
      [q, a, cat, order, active, id]
    );

    return res.json(rows[0] || { id, question: q, answer: a, category: cat, sort_order: order, is_active: active });
  } catch (err) {
    console.error('adminUpdateFaq error:', err);
    return res.status(500).json({ error: err.message || 'Failed to update FAQ' });
  }
}

// DELETE /api/v1/admin/faqs/:id (Delete FAQ)
async function adminDeleteFaq(req, res) {
  const { id } = req.params;
  try {
    await pool.query('DELETE FROM faqs WHERE id = $1', [id]);
    return res.json({ success: true, message: 'FAQ deleted successfully', id });
  } catch (err) {
    console.error('adminDeleteFaq error:', err);
    return res.status(500).json({ error: err.message || 'Failed to delete FAQ' });
  }
}

module.exports = {
  getPublicFaqs,
  adminListFaqs,
  adminCreateFaq,
  adminUpdateFaq,
  adminDeleteFaq,
  DEFAULT_FAQS,
  VALID_CATEGORIES,
};

