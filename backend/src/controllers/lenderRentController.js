const crypto = require('crypto');
const { pool } = require('../config/db');
const logger = require('../config/logger');
const { notify } = require('../services/notificationService');
const { SYNC_EVENTS } = require('../services/realtimeService');
const { LEGAL_PAGE_DEFINITIONS, getLegalPageBySlug } = require('../services/legalPages');
const { createShipmentOrder } = require('../services/delivery.service');
const shipmentStore = require('../services/shipmentStore');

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

function canonicalUserCode(id, storedCode) {
  if (storedCode && String(storedCode).trim()) return String(storedCode).trim();
  const raw = String(id || '').toUpperCase().slice(0, 8);
  return `PR-USR-${raw || '00000000'}`;
}

function shortCode(prefix, id) {
  const clean = String(id || '').replace(/[^a-z0-9]/gi, '').toUpperCase().slice(0, 8);
  return `${prefix}-${clean || '00000000'}`;
}

function formatDeviceSpecs(row) {
  const parts = [];
  if (row.storage_gb) parts.push(`${row.storage_gb}GB Storage`);
  if (row.battery_health_pct) parts.push(`${row.battery_health_pct}% Battery`);
  if (row.listing_city || row.lender_city) parts.push(row.listing_city || row.lender_city);
  return parts.length ? parts.join(' · ') : 'Verified Smartphone';
}

function sanitizePaymentMethod(method) {
  const raw = String(method || '').trim();
  const found = ALLOWED_METHODS.find((m) => m.toLowerCase() === raw.toLowerCase());
  return found || 'UPI';
}

function formatAddressParts({ recipient, address, landmark, city, state, pincode }) {
  const lines = [];
  if (address) lines.push(String(address).trim());
  if (landmark) lines.push(`Near ${String(landmark).trim()}`);
  const cityStatePin = [city, state].filter(Boolean).join(', ') + (pincode ? ` - ${pincode}` : '');
  if (cityStatePin.trim()) lines.push(cityStatePin.trim());
  if (lines.length === 0 && recipient) return recipient;
  return lines.join(', ');
}

function resolveOriginAddress(row) {
  const candidates = [
    {
      source: 'listing_pickup',
      recipient: row.pickup_recipient,
      phone: row.pickup_phone,
      address: row.pickup_address,
      landmark: row.pickup_landmark,
      city: row.pickup_city,
      state: row.pickup_state,
      pincode: row.pickup_pincode,
      waybill: row.shipment_waybill || row.contract_delivery_waybill || null,
    },
    {
      source: 'shipment',
      recipient: row.shipment_recipient,
      phone: row.shipment_phone,
      address: row.shipment_address,
      landmark: row.shipment_landmark,
      city: row.shipment_city,
      state: row.shipment_state,
      pincode: row.shipment_pincode,
      waybill: row.shipment_waybill || null,
    },
    {
      source: 'contract',
      recipient: row.contract_delivery_recipient,
      phone: row.contract_delivery_phone,
      address: row.contract_delivery_address,
      landmark: row.contract_delivery_landmark,
      city: row.contract_delivery_city,
      state: row.contract_delivery_state,
      pincode: row.contract_delivery_pincode,
      waybill: row.contract_delivery_waybill || null,
    },
    {
      source: 'user_profile',
      recipient: row.user_delivery_recipient,
      phone: row.user_delivery_phone,
      address: row.user_delivery_address,
      landmark: row.user_delivery_landmark,
      city: row.user_delivery_city,
      state: row.user_delivery_state,
      pincode: row.user_delivery_pincode,
      waybill: row.shipment_waybill || row.contract_delivery_waybill || null,
    },
  ];

  const picked = candidates.find((c) => String(c.address || '').trim().length >= 5) || null;
  if (picked) {
    const recipient = String(picked.recipient || row.lender_name || '').trim();
    const phone = String(picked.phone || row.lender_phone || '').trim();
    const address = String(picked.address || '').trim();
    const landmark = String(picked.landmark || '').trim();
    const city = String(picked.city || row.listing_city || row.lender_city || '').trim();
    const state = String(picked.state || '').trim();
    const pincode = String(picked.pincode || '').trim();
    return {
      source: picked.source,
      recipient,
      phone,
      address,
      landmark,
      city,
      state,
      pincode,
      waybill: picked.waybill || null,
      formatted_address: formatAddressParts({ recipient, address, landmark, city, state, pincode }),
      has_dispatchable_address: address.length >= 5 && /^\d{6}$/.test(pincode),
    };
  }

  const cityOnly = String(row.listing_city || row.lender_city || '').trim();
  const areaOnly = String(row.lender_area || '').trim();
  const fallbackSummary = [areaOnly, cityOnly].filter(Boolean).join(', ');
  return {
    source: fallbackSummary ? 'city_only' : 'missing',
    recipient: String(row.lender_name || '').trim(),
    phone: String(row.lender_phone || '').trim(),
    address: fallbackSummary,
    landmark: '',
    city: cityOnly,
    state: '',
    pincode: '',
    waybill: row.shipment_waybill || row.contract_delivery_waybill || null,
    formatted_address: fallbackSummary || 'Pickup street address not captured yet',
    has_dispatchable_address: false,
  };
}

function resolveReturnDestination(row, pickupOrigin) {
  const customAddr = String(row.return_address || '').trim();
  if (customAddr.length >= 5) {
    const recipient = String(row.return_recipient || pickupOrigin.recipient || row.lender_name || '').trim();
    const phone = String(row.return_phone || pickupOrigin.phone || row.lender_phone || '').trim();
    const landmark = String(row.return_landmark || '').trim();
    const city = String(row.return_city || pickupOrigin.city || row.lender_city || '').trim();
    const state = String(row.return_state || pickupOrigin.state || '').trim();
    const pincode = String(row.return_pincode || pickupOrigin.pincode || '').trim();
    const isCustomByUser = Boolean(row.return_address_updated_by_user);
    return {
      recipient,
      phone,
      address: customAddr,
      landmark,
      city,
      state,
      pincode,
      formatted_address: formatAddressParts({ recipient, address: customAddr, landmark, city, state, pincode }),
      has_dispatchable_address: customAddr.length >= 5 && /^\d{6}$/.test(pincode),
      is_custom_updated: isCustomByUser,
      updated_at: row.return_address_updated_at || null,
      source: isCustomByUser ? 'user_app' : 'admin_return',
    };
  }

  return {
    recipient: pickupOrigin.recipient,
    phone: pickupOrigin.phone,
    address: pickupOrigin.address,
    landmark: pickupOrigin.landmark,
    city: pickupOrigin.city,
    state: pickupOrigin.state,
    pincode: pickupOrigin.pincode,
    formatted_address: pickupOrigin.formatted_address,
    has_dispatchable_address: pickupOrigin.has_dispatchable_address,
    is_custom_updated: false,
    updated_at: null,
    source: pickupOrigin.source,
  };
}

function parseLegalSections(markdown) {
  const lines = String(markdown || '').replace(/\r\n/g, '\n').split('\n');
  const sections = [];
  let heading = null;
  let bodyLines = [];

  const flush = () => {
    if (heading !== null) {
      const body = bodyLines.join('\n').trim();
      if (body) sections.push({ heading, body });
    }
    bodyLines = [];
  };

  for (const raw of lines) {
    const trimmed = raw.trim();
    if (trimmed.startsWith('### ') || trimmed.startsWith('## ')) {
      flush();
      heading = trimmed.replace(/^#{2,3}\s+/, '').trim();
    } else if (trimmed.startsWith('# ')) {
      // Top-level heading skipped in section cards
    } else if (heading !== null) {
      bodyLines.push(raw);
    }
  }
  flush();
  return sections;
}

function applyTemplateVariables(templateText, vars) {
  let output = String(templateText || '');
  for (const [key, val] of Object.entries(vars)) {
    const safeVal = val == null ? '' : String(val);
    const re = new RegExp(`\\{${key}\\}`, 'gi');
    output = output.replace(re, safeVal);
  }
  return output;
}

function buildLegalProof(row, templateDoc, computed) {
  const fallbackTemplate = LEGAL_PAGE_DEFINITIONS.find((d) => d.slug === 'rental-contracts');
  const activeTemplate = templateDoc || fallbackTemplate;
  const signerName = String(row.agreement_signer_name || row.lender_name || 'Verified Lender').trim();
  const upiDisplay = row.upi_id || row.bank_account_no || 'Registered Payout Account';
  const deviceLabel = `${row.brand || ''} ${row.model || ''}`.trim() || 'Verified Smartphone';

  const renderedMarkdown = applyTemplateVariables(activeTemplate?.content || '', {
    name: signerName,
    user_name: signerName,
    unique_id: computed.userCode,
    user_code: computed.userCode,
    upi: upiDisplay,
    phone: row.lender_phone || 'Registered Mobile',
    email: row.lender_email || '',
    device: deviceLabel,
    imei: row.imei || 'N/A',
    months: String(computed.contractMonths),
    monthly_rent: `₹${computed.monthlyRent.toLocaleString('en-IN')}`,
    total_rent: `₹${computed.totalContractAmount.toLocaleString('en-IN')}`,
    start_date: computed.startDate,
    end_date: computed.endDate,
    address: computed.pickupOrigin?.formatted_address || 'Registered Pickup Address',
  });

  const renderedSections = parseLegalSections(renderedMarkdown);
  const voluntaryDeclaration = `I, ${signerName} (Unique ID: ${computed.userCode}${row.lender_phone ? `, Mobile: ${row.lender_phone}` : ''}), hereby affirm that I am the lawful owner of the smartphone ${deviceLabel} (IMEI: ${row.imei || 'N/A'}) and am voluntarily, out of my own free will without any pressure or coercion, giving my device on rent to PhoneRent for a binding ${computed.contractMonths}-month lending period (${computed.startDate} to ${computed.endDate}) at ₹${computed.monthlyRent.toLocaleString('en-IN')}/month (Total Contract Value: ₹${computed.totalContractAmount.toLocaleString('en-IN')}) credited to ${upiDisplay}.`;

  return {
    agreement_title: activeTemplate?.title || `${computed.contractMonths}-Month Phone Lending Contract`,
    agreement_subtitle: activeTemplate?.subtitle || '',
    contract_hash: `PR-CONTRACT-${computed.contractMonths}M-${String(row.lender_id || '').toUpperCase().slice(0, 8)}`,
    accepted: row.agreement_accepted !== false,
    signed_at: row.agreement_accepted_at || row.listing_created_at || computed.startDate,
    signed_by_name: signerName,
    signed_by_unique_id: computed.userCode,
    signed_by_phone: row.lender_phone || '',
    signed_upi_id: upiDisplay,
    voluntary_declaration: voluntaryDeclaration,
    personalized_markdown: renderedMarkdown,
    rendered_sections: renderedSections,
  };
}

async function fetchLenderCommitments(options = {}) {
  const { lenderId = null, includeAllHistory = false } = options;
  await ensureLenderRentTable();
  try {
    await pool.query('ALTER TABLE listings ADD COLUMN IF NOT EXISTS invoice_pdf_url TEXT');
  } catch (_) {}

  const whereClause = includeAllHistory
    ? `/* INCLUDE_ALL_HISTORY */
         u.is_admin IS NOT TRUE
         AND LOWER(COALESCE(u.email, '')) <> 'platform@phonerent.app'`
    : `l.box_verification_status = 'approved'
         AND l.status IN ('active', 'rented')
         AND COALESCE(l.return_status, '') <> 'delivered'
         AND u.is_admin IS NOT TRUE
         AND LOWER(COALESCE(u.email, '')) <> 'platform@phonerent.app'`;

  const [commitmentsRes, payoutsRes, contractTemplate] = await Promise.all([
    pool.query(
      `SELECT l.id AS listing_id,
              l.brand, l.model, l.imei, l.serial_number, l.purchase_date,
              l.condition_grade, l.base_monthly_rent,
              COALESCE(l.rental_months, 5) AS rental_months,
              l.purchase_price, l.storage_gb, l.battery_health_pct, l.city AS listing_city,
              l.photos, l.box_photo_url, l.invoice_pdf_url, l.box_verification_status, l.box_verified_at, l.box_verification_note,
              l.status AS listing_status, l.created_at AS listing_created_at,
              l.agreement_accepted, l.agreement_accepted_at, l.agreement_signer_name, l.agreement_version,
              l.pickup_recipient, l.pickup_phone, l.pickup_address, l.pickup_landmark,
              l.pickup_city, l.pickup_state, l.pickup_pincode,
              l.return_status, l.return_reason, l.return_recipient, l.return_phone,
              l.return_address, l.return_landmark, l.return_city, l.return_state,
              l.return_pincode, l.return_waybill, l.return_order_id, l.return_booked_at,
              COALESCE(l.return_address_updated_by_user, FALSE) AS return_address_updated_by_user,
              l.return_address_updated_at,
              u.id AS lender_id,
              ('PR-USR-' || UPPER(SUBSTRING(u.id::text FROM 1 FOR 8))) AS user_code,
              u.full_name AS lender_name, u.email AS lender_email,
              u.phone AS lender_phone, u.upi_id, u.bank_name, u.bank_account_no,
              u.ifsc_code, u.account_holder_name, u.kyc_status, u.kyc_document_no, u.kyc_verified_at,
              u.city AS lender_city, u.area AS lender_area, u.is_admin AS lender_is_admin,
              u.delivery_recipient AS user_delivery_recipient, u.delivery_phone AS user_delivery_phone,
              u.delivery_address AS user_delivery_address, u.delivery_landmark AS user_delivery_landmark,
              u.delivery_city AS user_delivery_city, u.delivery_state AS user_delivery_state,
              u.delivery_pincode AS user_delivery_pincode,
              lc.id AS contract_id, lc.status AS contract_status,
              lc.start_date AS contract_start_date, lc.end_date AS contract_end_date,
              lc.lock_in_end_date AS contract_lock_in_end_date,
              lc.monthly_rent AS contract_monthly_rent,
              lc.delivery_recipient AS contract_delivery_recipient, lc.delivery_phone AS contract_delivery_phone,
              lc.delivery_address AS contract_delivery_address, lc.delivery_landmark AS contract_delivery_landmark,
              lc.delivery_city AS contract_delivery_city, lc.delivery_state AS contract_delivery_state,
              lc.delivery_pincode AS contract_delivery_pincode, lc.delivery_waybill AS contract_delivery_waybill,
              lc.delivery_status AS contract_delivery_status,
              ls.customer_name AS shipment_recipient, ls.customer_phone AS shipment_phone,
              ls.delivery_address AS shipment_address, ls.landmark AS shipment_landmark,
              ls.city AS shipment_city, ls.state AS shipment_state, ls.pincode AS shipment_pincode,
              COALESCE(ls.waybill, ls.awb_code) AS shipment_waybill, ls.status AS shipment_status, ls.courier AS shipment_courier
       FROM listings l
       JOIN users u ON u.id = l.lender_id
       LEFT JOIN LATERAL (
         SELECT c.id, c.status, c.start_date, c.end_date, c.lock_in_end_date, c.monthly_rent,
                c.delivery_recipient, c.delivery_phone, c.delivery_address, c.delivery_landmark,
                c.delivery_city, c.delivery_state, c.delivery_pincode, c.delivery_waybill, c.delivery_status
         FROM contracts c
         WHERE c.listing_id = l.id AND c.status <> 'terminated'
         ORDER BY c.created_at DESC
         LIMIT 1
       ) lc ON true
       LEFT JOIN LATERAL (
         SELECT s.customer_name, s.customer_phone, s.delivery_address, s.landmark, s.city, s.state, s.pincode,
                s.waybill, s.awb_code, s.status, s.courier
         FROM shipments s
         WHERE (
           s.listing_id = l.id
           OR (lc.id IS NOT NULL AND s.contract_id = lc.id)
           OR (s.created_by = u.id AND NULLIF(TRIM(s.delivery_address), '') IS NOT NULL)
         )
         ORDER BY
           CASE WHEN s.listing_id = l.id THEN 0 WHEN lc.id IS NOT NULL AND s.contract_id = lc.id THEN 1 ELSE 2 END,
           s.created_at DESC
         LIMIT 1
       ) ls ON true
       WHERE ${whereClause}
       ORDER BY l.created_at DESC`
    ),
    pool.query(
      `SELECT * FROM lender_rent_payouts ORDER BY installment_no DESC, paid_date DESC, created_at DESC`
    ),
    getLegalPageBySlug('rental-contracts').catch(() => null),
  ]);

  let rows = commitmentsRes.rows || [];
  if (lenderId) {
    rows = rows.filter((r) => r.lender_id === lenderId);
  }
  const payoutRows = payoutsRes.rows || [];

  const enriched = rows.map((row) => {
    const contractId = row.contract_id || null;
    const listingId = row.listing_id;
    const recordId = contractId || listingId;
    const contractMonths = Math.max(5, Math.min(24, Number(row.rental_months || 5)));
    const monthlyRent = Number(row.contract_monthly_rent ?? row.base_monthly_rent ?? 0);
    const userCode = canonicalUserCode(row.lender_id, row.user_code);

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
    const remainingInstallments = Math.max(0, contractMonths - paidInstallments);
    const isSold = row.listing_status === 'sold' || row.contract_status === 'sold';
    const isCompleted = paidInstallments >= contractMonths || isSold || row.contract_status === 'completed';

    const nextDueDate = isCompleted ? endDate : addMonthsClamped(startDate, paidInstallments);
    const diffDays = isCompleted ? 0 : diffDaysFromToday(nextDueDate);
    const daysRemainingInAgreement = diffDaysFromToday(endDate);
    const returnWindowOpen = daysRemainingInAgreement <= 4;
    const isEndingSoon = daysRemainingInAgreement >= 0 && daysRemainingInAgreement <= 4;
    const isReturnDueNow = daysRemainingInAgreement <= 2;
    const isTenureEnded = daysRemainingInAgreement < 0;
    const needsReturnDispatch = (daysRemainingInAgreement <= 4 || row.return_status === 'booked') && row.return_status !== 'delivered';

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

    const pickupOrigin = resolveOriginAddress(row);
    const returnDestination = resolveReturnDestination(row, pickupOrigin);
    const legalProof = buildLegalProof(row, contractTemplate, {
      userCode,
      contractMonths,
      monthlyRent,
      totalContractAmount,
      startDate,
      endDate,
      pickupOrigin,
    });

    let historyStage = 'in_custody';
    if (row.box_verification_status === 'rejected' || row.listing_status === 'rejected') {
      historyStage = 'rejected_returned';
    } else if (row.return_status === 'delivered' || row.listing_status === 'returned') {
      historyStage = 'returned_to_owner';
    } else if (
      ['pending', 'unsubmitted'].includes(row.box_verification_status) ||
      ['pending_box_verification', 'draft'].includes(row.listing_status)
    ) {
      historyStage = 'pending_verification';
    } else if (isCompleted) {
      historyStage = 'completed';
    }

    return {
      id: recordId,
      contract_code: shortCode('PR-CTR', recordId),
      submitted_at: row.listing_created_at || startDate,
      verified_at: row.box_verified_at || null,
      custody_status: historyStage === 'in_custody' || historyStage === 'completed' ? 'verified_in_custody' : historyStage,
      history_stage: historyStage,
      contract_months: contractMonths,
      monthly_rent: monthlyRent,
      start_date: startDate,
      end_date: endDate,
      paid_installments: paidInstallments,
      remaining_installments: remainingInstallments,
      next_due_date: nextDueDate,
      current_installment_no: currentInstallmentNo,
      total_contract_amount: totalContractAmount,
      total_paid_so_far: totalPaidSoFar,
      remaining_amount: remainingAmount,
      diff_days: diffDays,
      days_remaining_in_agreement: daysRemainingInAgreement,
      return_window_open: returnWindowOpen,
      is_ending_soon: isEndingSoon,
      is_return_due_now: isReturnDueNow,
      is_tenure_ended: isTenureEnded,
      needs_return_dispatch: needsReturnDispatch,
      urgency,
      is_overdue: isOverdue,
      is_due_today: isDueToday,
      is_due_soon: isDueSoon,
      is_completed: isCompleted,
      lender: {
        id: row.lender_id,
        user_code: userCode,
        name: row.lender_name || 'Verified Lender',
        email: row.lender_email || '',
        phone: row.lender_phone || '',
        upi_id: row.upi_id || '',
        bank_name: row.bank_name || '',
        bank_account_no: row.bank_account_no || '',
        ifsc_code: row.ifsc_code || '',
        account_holder_name: row.account_holder_name || row.lender_name || '',
        kyc_status: row.kyc_status || 'pending',
        kyc_document_no: row.kyc_document_no || '',
        kyc_verified_at: row.kyc_verified_at || null,
        city: row.lender_city || row.listing_city || '',
        area: row.lender_area || '',
      },
      device: {
        listing_id: listingId,
        device_code: shortCode('PR-DEV', listingId),
        parcel_tag: shortCode('PR-PKT', listingId),
        brand: row.brand || '',
        model: row.model || '',
        specs: formatDeviceSpecs(row),
        color: '',
        imei: row.imei || '',
        serial_number: row.serial_number || '',
        purchase_date: row.purchase_date || '',
        photo_url: primaryPhoto,
        box_photo_url: row.box_photo_url || '',
        invoice_pdf_url: row.invoice_pdf_url || '',
        condition_grade: row.condition_grade || 'good',
        purchase_price: Number(row.purchase_price || 0),
        original_box_verified: row.box_verification_status === 'approved',
        box_verified_at: row.box_verified_at || null,
        box_verification_note: row.box_verification_note || '',
        listing_status: row.listing_status || 'active',
      },
      pickup_origin: pickupOrigin,
      return_destination: returnDestination,
      return_dispatch: {
        status: row.return_status || null,
        reason: row.return_reason || null,
        recipient: returnDestination.recipient || '',
        phone: returnDestination.phone || '',
        address: returnDestination.address || '',
        landmark: returnDestination.landmark || '',
        city: returnDestination.city || '',
        state: returnDestination.state || '',
        pincode: returnDestination.pincode || '',
        waybill: row.return_waybill || null,
        order_id: row.return_order_id || null,
        booked_at: row.return_booked_at || null,
        updated_by_user: returnDestination.is_custom_updated,
        updated_by_user_at: returnDestination.updated_at,
      },
      legal_proof: legalProof,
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
  const endingSoonCount = lenders.filter((l) => l.needs_return_dispatch).length;
  const returnDueNowCount = lenders.filter((l) => l.needs_return_dispatch && l.is_return_due_now).length;
  const returnBookedCount = lenders.filter((l) => l.return_dispatch?.status === 'booked').length;

  const totalMonthlyLiability = activeLenders.reduce((sum, l) => sum + Number(l.monthly_rent || 0), 0);
  const totalPaidAllTime = lenders.reduce((sum, l) => sum + Number(l.total_paid_so_far || 0), 0);

  return {
    total_lenders: lenders.length,
    active_lenders: activeLenders.length,
    overdue_count: overdueCount,
    due_soon_count: dueSoonCount,
    completed_count: completedCount,
    ending_soon_count: endingSoonCount,
    return_due_now_count: returnDueNowCount,
    return_booked_count: returnBookedCount,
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
        title: `Rent Due Today for ${l.lender.name} (${l.lender.user_code})`,
        message: `Monthly rent of ₹${l.monthly_rent.toLocaleString('en-IN')} for ${l.device.brand} ${l.device.model} is due TODAY. Pay via ${upiLabel}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    } else if (l.is_overdue) {
      alerts.push({
        type: 'danger',
        title: `Overdue Rent: ${l.lender.name} (${l.lender.user_code})`,
        message: `Rent payment is ${Math.abs(l.diff_days)} day(s) overdue (₹${l.monthly_rent.toLocaleString('en-IN')}). Disburse to ${upiLabel}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    } else if (l.is_due_soon) {
      alerts.push({
        type: 'warning',
        title: `Date aa rahi hai: ${l.lender.name} (${l.lender.user_code})`,
        message: `Rent of ₹${l.monthly_rent.toLocaleString('en-IN')} is due in ${l.diff_days} day(s) on ${l.next_due_date}.`,
        lender_id: l.lender.id,
        contract_id: l.id,
      });
    }

    if (l.needs_return_dispatch && l.return_dispatch?.status !== 'booked') {
      const remText = l.days_remaining_in_agreement < 0
        ? `ended ${Math.abs(l.days_remaining_in_agreement)} day(s) ago`
        : l.days_remaining_in_agreement === 0
          ? 'ends TODAY'
          : `ends in ${l.days_remaining_in_agreement} day(s)`;
      const destNote = l.return_destination.is_custom_updated
        ? `User updated return address in app: ${l.return_destination.formatted_address}`
        : `Returning to original pickup address: ${l.return_destination.formatted_address}`;
      alerts.push({
        type: 'warning',
        title: `Device Return Queue (${l.lender.user_code}): ${l.device.brand} ${l.device.model}`,
        message: `Agreement ${remText}. ${destNote}.`,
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

// GET /api/v1/users/my-devices
async function getMyLeasedDevices(req, res) {
  try {
    const userId = req.user?.id;
    if (!userId) return res.status(401).json({ error: 'Authentication required' });

    const items = await fetchLenderCommitments({ lenderId: userId });
    const devices = items.map((item) => ({
      id: item.id,
      listing_id: item.device.listing_id,
      contract_code: item.contract_code,
      brand: item.device.brand,
      model: item.device.model,
      specs: item.device.specs,
      imei: item.device.imei,
      monthly_rent: item.monthly_rent,
      contract_months: item.contract_months,
      total_contract_amount: item.total_contract_amount,
      paid_installments: item.paid_installments,
      remaining_installments: item.remaining_installments,
      total_paid_so_far: item.total_paid_so_far,
      remaining_amount: item.remaining_amount,
      start_date: item.start_date,
      end_date: item.end_date,
      next_due_date: item.next_due_date,
      days_remaining_in_agreement: item.days_remaining_in_agreement,
      return_window_open: item.return_window_open,
      return_destination: item.return_window_open ? {
        recipient: item.return_destination.recipient,
        phone: item.return_destination.phone,
        address: item.return_destination.address,
        landmark: item.return_destination.landmark,
        city: item.return_destination.city,
        state: item.return_destination.state,
        pincode: item.return_destination.pincode,
        formatted_address: item.return_destination.formatted_address,
        origin_formatted_address: item.pickup_origin.formatted_address,
        is_custom_updated: item.return_destination.is_custom_updated,
        updated_at: item.return_destination.updated_at,
        source: item.return_destination.source,
        can_edit: item.return_dispatch?.status !== 'delivered' && item.return_dispatch?.status !== 'booked',
        return_status: item.return_dispatch?.status || null,
        return_waybill: item.return_dispatch?.waybill || null,
      } : null,
      history: item.history,
    }));

    return res.json(devices);
  } catch (err) {
    logger.error(`getMyLeasedDevices failed: ${err.message}`);
    return res.status(500).json({ error: err.message || 'Failed to load leased devices' });
  }
}

// PUT /api/v1/users/my-devices/:id/return-address
async function updateMyDeviceReturnAddress(req, res) {
  const userId = req.user?.id;
  if (!userId) return res.status(401).json({ error: 'Authentication required' });

  const { id } = req.params;
  const userDevices = await fetchLenderCommitments({ lenderId: userId });
  const target = userDevices.find((l) => l.id === id || l.device.listing_id === id);

  if (!target) {
    return res.status(404).json({ error: 'Verified custody device not found for this account' });
  }
  if (!target.return_window_open) {
    return res.status(400).json({
      error: `Return address opens 4 days before your return date (${target.end_date}). ${target.days_remaining_in_agreement} days currently remaining.`,
    });
  }
  if (target.return_dispatch?.status === 'delivered') {
    return res.status(409).json({ error: 'This device has already been returned and delivered' });
  }
  if (target.return_dispatch?.status === 'booked') {
    return res.status(409).json({ error: 'Courier return has already been booked. Please contact support to reroute delivery.' });
  }

  const recipient = String(req.body?.recipient || target.return_destination.recipient || target.lender.name || '').trim().slice(0, 255);
  const phone = String(req.body?.phone || target.return_destination.phone || target.lender.phone || '').replace(/\D/g, '').slice(-10);
  const address = String(req.body?.address || '').trim();
  const landmark = String(req.body?.landmark || '').trim().slice(0, 255);
  const city = String(req.body?.city || target.return_destination.city || target.lender.city || '').trim().slice(0, 120);
  const state = String(req.body?.state || target.return_destination.state || 'Maharashtra').trim().slice(0, 120);
  const pincode = String(req.body?.pincode || '').trim().slice(0, 10);

  if (address.length < 5) {
    return res.status(400).json({ error: 'Full street return address (min 5 characters) is required' });
  }
  if (!/^\d{6}$/.test(pincode)) {
    return res.status(400).json({ error: 'Valid 6-digit pincode is required' });
  }
  if (!/^\d{10}$/.test(phone)) {
    return res.status(400).json({ error: 'Valid 10-digit mobile number is required for return delivery' });
  }

  await pool.query(
    `UPDATE listings
     SET return_recipient = $1,
         return_phone = $2,
         return_address = $3,
         return_landmark = $4,
         return_city = $5,
         return_state = $6,
         return_pincode = $7,
         return_address_updated_by_user = TRUE,
         return_address_updated_at = NOW(),
         updated_at = NOW()
     WHERE id = $8
     RETURNING *`,
    [recipient || null, phone, address, landmark || null, city || null, state || null, pincode, target.device.listing_id]
  );

  try {
    await notify(
      userId,
      'Return Delivery Address Updated 📍',
      `Your ${target.device.brand} ${target.device.model} will be returned to: ${address}, ${city} - ${pincode}.`,
      'listing'
    );
  } catch (err) {
    logger.warn(`User return address notification warning: ${err.message}`);
  }

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, {
      id: target.device.listing_id,
      entity: 'user_return_address_updated',
    });
    broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'user_return_address_updated' });
  }

  const refreshed = await fetchLenderCommitments({ lenderId: userId });
  const updatedDevice = refreshed.find((l) => l.device.listing_id === target.device.listing_id);

  return res.json({
    success: true,
    message: 'Return delivery address saved and synced with PhoneRent admin.',
    return_destination: updatedDevice?.return_destination || null,
  });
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
    return res.status(404).json({ error: 'Lender contract or verified custody device not found' });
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

// PUT /api/v1/admin/lender-rents/:id/origin-address
async function updateLenderOriginAddress(req, res) {
  const { id } = req.params;
  const lenders = await fetchLenderCommitments();
  const target = lenders.find((l) => l.id === id || l.device.listing_id === id);
  if (!target) {
    return res.status(404).json({ error: 'Verified custody lender device not found' });
  }

  const recipient = String(req.body?.recipient || target.pickup_origin.recipient || target.lender.name || '').trim().slice(0, 255);
  const phone = String(req.body?.phone || target.pickup_origin.phone || target.lender.phone || '').replace(/\D/g, '').slice(-10);
  const address = String(req.body?.address || '').trim();
  const landmark = String(req.body?.landmark || '').trim().slice(0, 255);
  const city = String(req.body?.city || target.pickup_origin.city || target.lender.city || '').trim().slice(0, 120);
  const state = String(req.body?.state || target.pickup_origin.state || 'Maharashtra').trim().slice(0, 120);
  const pincode = String(req.body?.pincode || '').trim().slice(0, 10);

  if (address.length < 5) {
    return res.status(400).json({ error: 'Full street pickup/return address (min 5 characters) is required' });
  }
  if (!/^\d{6}$/.test(pincode)) {
    return res.status(400).json({ error: 'Valid 6-digit pincode is required' });
  }

  await pool.query(
    `UPDATE listings
     SET pickup_recipient = $1,
         pickup_phone = $2,
         pickup_address = $3,
         pickup_landmark = $4,
         pickup_city = $5,
         pickup_state = $6,
         pickup_pincode = $7,
         updated_at = NOW()
     WHERE id = $8
     RETURNING *`,
    [recipient || null, phone || null, address, landmark || null, city || null, state || null, pincode, target.device.listing_id]
  );

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, {
      id: target.device.listing_id,
      entity: 'lender_origin_address',
    });
    broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'lender_origin_address' });
  }

  const updatedLenders = await fetchLenderCommitments();
  const updatedLender = updatedLenders.find((l) => l.device.listing_id === target.device.listing_id) || null;
  const stats = computeStats(updatedLenders);

  return res.json({
    success: true,
    message: 'Original pickup/return address updated.',
    updatedLender,
    stats,
  });
}

// POST /api/v1/admin/lender-rents/:id/return-dispatch
async function dispatchLenderReturn(req, res) {
  const { id } = req.params;
  const action = String(req.body?.action || 'book').trim().toLowerCase();

  const lenders = await fetchLenderCommitments();
  const target = lenders.find((l) => l.id === id || l.device.listing_id === id);
  if (!target) {
    return res.status(404).json({ error: 'Verified custody lender device not found' });
  }

  if (action === 'mark_delivered') {
    await pool.query(
      `UPDATE listings SET return_status = $1, status = $2, updated_at = NOW() WHERE id = $3 RETURNING *`,
      ['delivered', 'returned', target.device.listing_id]
    );

    try {
      await notify(
        target.lender.id,
        'Device Returned Safely 🎉',
        `Your ${target.device.brand} ${target.device.model} (${target.device.imei}) has been delivered back upon completion of the ${target.contract_months}-month agreement.`,
        'listing'
      );
    } catch (err) {
      logger.warn(`Return delivered notification warning: ${err.message}`);
    }

    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(SYNC_EVENTS.listingUpdated, {
        id: target.device.listing_id,
        status: 'returned',
        return_status: 'delivered',
      });
      broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'lender_return_delivered' });
    }

    const updatedLenders = await fetchLenderCommitments();
    const stats = computeStats(updatedLenders);
    const alerts = buildAlerts(updatedLenders);
    return res.json({
      success: true,
      message: `${target.device.brand} ${target.device.model} marked returned to ${target.lender.name} (${target.lender.user_code}).`,
      returned_listing_id: target.device.listing_id,
      lenders: updatedLenders,
      stats,
      alerts,
    });
  }

  const dest = target.return_destination || target.pickup_origin || {};
  const recipient = String(req.body?.recipient || dest.recipient || target.lender.name || 'PhoneRent Lender').trim().slice(0, 120);
  const rawPhone = String(req.body?.phone || dest.phone || target.lender.phone || '').replace(/\D/g, '').slice(-10);
  const phone = /^\d{10}$/.test(rawPhone) ? rawPhone : '9999999999';
  const address = String(req.body?.address || dest.address || '').trim();
  const landmark = String(req.body?.landmark || dest.landmark || '').trim().slice(0, 160);
  const city = String(req.body?.city || dest.city || target.lender.city || 'Mumbai').trim().slice(0, 80);
  const state = String(req.body?.state || dest.state || 'Maharashtra').trim().slice(0, 80);
  const pincode = String(req.body?.pincode || dest.pincode || '').trim();

  if (address.length < 5 || !/^\d{6}$/.test(pincode)) {
    return res.status(400).json({
      error: 'A valid street return address (min 5 characters) and 6-digit pincode are required to dispatch device return.',
      requires_address: true,
    });
  }

  // Only backfill pickup_* if no original pickup address was captured yet
  if (!target.pickup_origin?.has_dispatchable_address) {
    await pool.query(
      `UPDATE listings
       SET pickup_recipient = $1,
           pickup_phone = $2,
           pickup_address = $3,
           pickup_landmark = $4,
           pickup_city = $5,
           pickup_state = $6,
           pickup_pincode = $7,
           updated_at = NOW()
       WHERE id = $8
       RETURNING *`,
      [recipient, phone, address, landmark || null, city, state, pincode, target.device.listing_id]
    );
  }

  const bookingId = `RET-END-${String(target.device.listing_id).slice(0, 8).toUpperCase()}`;
  const reason = String(req.body?.courier_notes || `${target.contract_months}-Month Lending Commitment ending — returning device to ${dest.is_custom_updated ? 'user-updated return address' : 'original pickup address'}.`).trim().slice(0, 300);

  let shipmentRes = null;
  try {
    shipmentRes = await createShipmentOrder({
      bookingId,
      customerName: recipient,
      customerPhone: phone,
      customerEmail: target.lender.email || 'support@phonerent.app',
      deliveryAddress: address,
      address2: landmark,
      city,
      state,
      pincode,
      phoneModel: `${target.device.brand} ${target.device.model}`,
      itemName: `End-of-Term Return: ${target.device.brand} ${target.device.model}`,
      declaredValue: Number(target.device.purchase_price) || 15000,
      isReversePickup: false,
      paymentMethod: 'Prepaid',
      codAmount: 0,
    });
  } catch (err) {
    logger.warn(`dispatchLenderReturn carrier warning: ${err.message}`);
    shipmentRes = { success: false, error: err.message };
  }

  const returnStatus = 'booked';
  const resolvedWaybill = shipmentRes?.waybill || `PR-RET-${Date.now().toString(36).slice(-6).toUpperCase()}`;

  await pool.query(
    `UPDATE listings
        SET return_status = $1, return_reason = $2, return_recipient = $3, return_phone = $4,
            return_address = $5, return_landmark = $6, return_city = $7, return_state = $8,
            return_pincode = $9, return_cod_amount = $10, return_cod_status = $11,
            return_waybill = $12, return_order_id = $13,
            return_booked_at = CASE WHEN $14 THEN NOW() ELSE return_booked_at END,
            updated_at = NOW()
      WHERE id = $15`,
    [
      returnStatus,
      reason,
      recipient,
      phone,
      address,
      landmark || null,
      city,
      state,
      pincode,
      0,
      null,
      resolvedWaybill,
      shipmentRes?.shiprocketOrderId ? String(shipmentRes.shiprocketOrderId) : null,
      true,
      target.device.listing_id,
    ]
  );

  try {
    await shipmentStore.createShipment({
      listing_id: target.device.listing_id,
      created_by: target.lender.id,
      waybill: resolvedWaybill,
      awb_code: shipmentRes?.awbCode || null,
      shipment_id: shipmentRes?.shipmentId || null,
      shiprocket_order_id: shipmentRes?.shiprocketOrderId || null,
      booking_id: bookingId,
      parcel_tag: target.device.parcel_tag,
      customer_name: recipient,
      customer_phone: phone,
      pincode,
      phone_model: `${target.device.brand} ${target.device.model}`,
      direction: 'outbound',
      courier: shipmentRes?.carrier || 'Shiprocket Return Dispatch',
      status: shipmentRes?.success ? 'PICKUP_SCHEDULED' : 'BOOKED_FOR_RETURN',
      delivery_address: address,
      landmark,
      city,
      state,
      delivery_notes: `${reason} | Lender ID: ${target.lender.user_code}`,
      recipient_names: [recipient],
      contact_phones: [{ phone, label: 'Lender Return Contact' }],
      delivery_addresses: [{ label: dest.is_custom_updated ? 'User Updated Return Address' : 'Original Pickup Address', address, landmark, city, state, pincode }],
    });
  } catch (shipErr) {
    logger.warn(`Return shipment store log warning: ${shipErr.message}`);
  }

  try {
    await notify(
      target.lender.id,
      'Return Dispatch Scheduled 📦',
      `Your ${target.contract_months}-month agreement for ${target.device.brand} ${target.device.model} is concluding. Return dispatch (AWB: ${resolvedWaybill}) is scheduled to ${address}, ${city} - ${pincode}.`,
      'listing'
    );
  } catch (err) {
    logger.warn(`Return booking notification failed: ${err.message}`);
  }

  const broadcast = req.app?.get?.('broadcast');
  if (typeof broadcast === 'function') {
    broadcast(SYNC_EVENTS.listingUpdated, {
      id: target.device.listing_id,
      return_status: returnStatus,
      return_waybill: resolvedWaybill,
    });
    broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'lender_return_dispatch' });
  }

  const updatedLenders = await fetchLenderCommitments();
  const updatedLender = updatedLenders.find((l) => l.device.listing_id === target.device.listing_id) || null;
  const stats = computeStats(updatedLenders);

  return res.json({
    success: true,
    message: `Return shipment scheduled back to ${recipient} at ${address}, ${city} - ${pincode} (Ref: ${resolvedWaybill}).`,
    waybill: resolvedWaybill,
    updatedLender,
    stats,
  });
}

// GET /api/v1/admin/device-history
async function getDeviceHistory(req, res) {
  try {
    const items = await fetchLenderCommitments({ includeAllHistory: true });
    items.sort((a, b) => new Date(b.submitted_at || 0).getTime() - new Date(a.submitted_at || 0).getTime());

    const stats = {
      total_devices: items.length,
      in_custody_count: items.filter((d) => d.history_stage === 'in_custody').length,
      completed_count: items.filter((d) => d.history_stage === 'completed').length,
      returned_count: items.filter((d) => d.history_stage === 'returned_to_owner').length,
      rejected_count: items.filter((d) => d.history_stage === 'rejected_returned').length,
      pending_count: items.filter((d) => d.history_stage === 'pending_verification').length,
      total_disbursed_all_time: items.reduce((sum, d) => sum + Number(d.total_paid_so_far || 0), 0),
    };

    return res.json({ history: items, stats });
  } catch (err) {
    logger.error(`getDeviceHistory failed: ${err.message}`);
    return res.status(500).json({ error: err.message || 'Failed to load device history' });
  }
}

// Used by adminController.stats for real-time sidebar badges
async function getLenderRentDueCounts() {
  try {
    const lenders = await fetchLenderCommitments();
    const overdueCount = lenders.filter((l) => l.is_overdue || l.is_due_today).length;
    const dueSoonCount = lenders.filter((l) => l.is_due_soon).length;
    const endingSoonCount = lenders.filter((l) => l.needs_return_dispatch).length;
    const pendingReturnCount = lenders.filter((l) => l.needs_return_dispatch && l.return_dispatch?.status !== 'booked').length;
    return {
      overdueCount,
      dueSoonCount,
      endingSoonCount,
      pendingReturnCount,
      hasCriticalDue: overdueCount > 0,
    };
  } catch (err) {
    logger.warn(`getLenderRentDueCounts warning: ${err.message}`);
    return { overdueCount: 0, dueSoonCount: 0, endingSoonCount: 0, pendingReturnCount: 0, hasCriticalDue: false };
  }
}

module.exports = {
  getLenderRents,
  getDeviceHistory,
  payLenderRent,
  updateLenderOriginAddress,
  dispatchLenderReturn,
  getLenderRentDueCounts,
  getMyLeasedDevices,
  updateMyDeviceReturnAddress,
};
