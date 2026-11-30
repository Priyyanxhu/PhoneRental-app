const fs = require('fs');
const path = require('path');
const crypto = require('crypto');
const { pool } = require('./db');

function toValidUuid(idStr) {
  if (!idStr) return crypto.randomUUID();
  const str = String(idStr);
  if (/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(str)) {
    return str;
  }
  const hash = crypto.createHash('md5').update(str).digest('hex');
  return `${hash.slice(0, 8)}-${hash.slice(8, 12)}-4${hash.slice(13, 16)}-a${hash.slice(17, 20)}-${hash.slice(20, 32)}`;
}

async function seedRealData(options = {}) {
  const force = Boolean(options.force);

  // In local-fallback mode, .local_dev_db.json IS the live store (not just a
  // seed source). Inserting through the fallback handlers would duplicate and
  // corrupt it on every boot, so skip seeding entirely — the store loader
  // already provides default data for a fresh store.
  try {
    const health = await pool.checkHealth();
    if (health && health.mode === 'local-fallback') {
      return { success: true, reason: 'local_fallback_store_active' };
    }
  } catch (_) { /* fall through to normal seeding if health check fails */ }

  const jsonPath = path.resolve(__dirname, '..', '..', '.local_dev_db.json');
  const fallbackJsonPath = path.resolve(__dirname, '..', '.local_dev_db.json');
  const catalogDataPath = path.resolve(__dirname, 'catalogPhonesData.json');

  let raw = null;
  if (fs.existsSync(jsonPath)) {
    raw = JSON.parse(fs.readFileSync(jsonPath, 'utf8'));
  } else if (fs.existsSync(fallbackJsonPath)) {
    raw = JSON.parse(fs.readFileSync(fallbackJsonPath, 'utf8'));
  }

  // Ensure all 182 phones from catalogPhonesData.json are always present
  if (fs.existsSync(catalogDataPath)) {
    try {
      const catPhones = JSON.parse(fs.readFileSync(catalogDataPath, 'utf8'));
      if (Array.isArray(catPhones) && catPhones.length) {
        if (!raw) raw = {};
        raw.phone_models = catPhones;
      }
    } catch (_) {}
  }

  if (!raw) {
    console.log('[Seed] No .local_dev_db.json found to seed from.');
    return { success: false, reason: 'no_seed_data_file' };
  }

  const results = {
    phone_models: 0,
    users: 0,
    listings: 0,
    contracts: 0,
    transactions: 0,
    payout_requests: 0,
    disputes: 0,
    support_tickets: 0,
  };

  try {
    // Track deleted catalog phone IDs in app_migrations so deletions persist across serverless cold starts
    const deletedCatalogIds = new Set();
    try {
      await pool.query(
        `CREATE TABLE IF NOT EXISTS app_migrations (
           name TEXT PRIMARY KEY,
           applied_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
         )`
      );
      const { rows: mig } = await pool.query(
        `SELECT 1 FROM app_migrations WHERE name = 'catalog_4brands_reset_2026_11_29'`
      );
      if (!mig.length) {
        await pool.query(
          `UPDATE listings
           SET phone_model_id = NULL
           WHERE phone_model_id IN (
             SELECT id FROM phone_models WHERE LOWER(brand) IN ('samsung', 'google', 'oneplus', 'xiaomi')
           )`
        );
        await pool.query(
          `DELETE FROM phone_models WHERE LOWER(brand) IN ('samsung', 'google', 'oneplus', 'xiaomi')`
        );
        await pool.query(
          `INSERT INTO app_migrations (name) VALUES ('catalog_4brands_reset_2026_11_29') ON CONFLICT DO NOTHING`
        );
      }
      const { rows: mig7 } = await pool.query(
        `SELECT 1 FROM app_migrations WHERE name = 'catalog_7brands_reset_2026_11_30'`
      );
      if (!mig7.length) {
        await pool.query(
          `UPDATE listings
           SET phone_model_id = NULL
           WHERE phone_model_id IN (
             SELECT id FROM phone_models WHERE LOWER(brand) IN ('oppo', 'vivo', 'motorola', 'nothing', 'realme', 'poco', 'iqoo')
           )`
        );
        await pool.query(
          `DELETE FROM phone_models WHERE LOWER(brand) IN ('oppo', 'vivo', 'motorola', 'nothing', 'realme', 'poco', 'iqoo')`
        );
        await pool.query(
          `INSERT INTO app_migrations (name) VALUES ('catalog_7brands_reset_2026_11_30') ON CONFLICT DO NOTHING`
        );
      }
      const { rows: tombstones } = await pool.query(
        `SELECT name FROM app_migrations WHERE name LIKE 'deleted_phone_%'`
      );
      for (const row of tombstones) {
        deletedCatalogIds.add(String(row.name).replace(/^deleted_phone_/, ''));
      }
    } catch (_) {}

    // 1. Seed phone_models
    if (Array.isArray(raw.phone_models) && raw.phone_models.length) {
      for (const m of raw.phone_models) {
        const rawId = String(m.id || `${m.brand}-${m.model}`);
        const id = toValidUuid(rawId);
        if (deletedCatalogIds.has(id) || deletedCatalogIds.has(rawId)) {
          continue;
        }
        const displayName = m.display_name || (String(m.model || '').toLowerCase().startsWith(String(m.brand || '').toLowerCase()) ? m.model : `${m.brand} ${m.model}`);
        const specs = typeof m.specs === 'object' && m.specs ? m.specs : {
          ram: m.ramOptions?.[0] || '8 GB',
          storage: m.storageOptions?.[0] || '128 GB',
          ramOptions: m.ramOptions || ['8 GB'],
          storageOptions: m.storageOptions || ['128 GB', '256 GB'],
          colorOptions: m.colorOptions || ['Default'],
          baseMonthlyRent: m.baseMonthlyRent || (Number(m.basePricePerDay || 100) * 30),
          securityDeposit: m.securityDeposit || (Number(m.basePricePerDay || 100) * 60),
        };
        const img = m.imageUrl || (Array.isArray(m.images) && m.images[0]) || '/images/phones/phone_iphone16_promax.png';

        try {
          await pool.query(
            `INSERT INTO phone_models (id, brand, model, display_name, specs, image_url, launch_year, is_active, created_at, updated_at)
             VALUES ($1, $2, $3, $4, $5, $6, $7, $8, NOW(), NOW())
             ON CONFLICT (id) DO UPDATE SET
               specs = EXCLUDED.specs,
               image_url = EXCLUDED.image_url,
               is_active = EXCLUDED.is_active
             WHERE phone_models.updated_at = phone_models.created_at`,
            [id, m.brand, m.model, displayName, JSON.stringify(specs), img, m.launchYear || 2024, m.isActive !== false]
          );
          results.phone_models += 1;
        } catch (_) {}
      }
    }

    // 2. Seed users (15 real users across lenders, renters, pending KYC, admins)
    if (Array.isArray(raw.users) && raw.users.length) {
      for (const u of raw.users) {
        const id = toValidUuid(u.id);
        try {
          await pool.query(
            `INSERT INTO users (
               id, email, phone, password_hash, full_name, role, kyc_status,
               is_admin, admin_role, admin_permissions, is_banned, ban_reason,
               kyc_document_no, kyc_document_url, kyc_selfie_url, kyc_verified_at,
               upi_id, bank_account_no, ifsc_code, account_holder_name,
               created_at, updated_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $20, NOW(), NOW())
             ON CONFLICT (email) DO UPDATE SET
               full_name = EXCLUDED.full_name,
               role = EXCLUDED.role,
               kyc_status = EXCLUDED.kyc_status,
               is_admin = EXCLUDED.is_admin,
               admin_role = EXCLUDED.admin_role,
               upi_id = COALESCE(EXCLUDED.upi_id, users.upi_id),
               bank_account_no = COALESCE(EXCLUDED.bank_account_no, users.bank_account_no),
               ifsc_code = COALESCE(EXCLUDED.ifsc_code, users.ifsc_code),
               account_holder_name = COALESCE(EXCLUDED.account_holder_name, users.account_holder_name)`,
            [
              id,
              u.email,
              u.phone || '9876543210',
              u.password_hash || '$2a$10$GYkhWIfx7fQtoaQInRy1oulaMqeHVQ1R1eNVRIiHlrb2iY78rFPIW',
              u.full_name,
              u.role || 'both',
              u.kyc_status || 'verified',
              Boolean(u.is_admin),
              u.admin_role || (u.is_admin ? 'super_admin' : 'user'),
              JSON.stringify(u.admin_permissions || []),
              Boolean(u.is_banned),
              u.ban_reason || null,
              u.kyc_document_no || null,
              u.kyc_document_url || null,
              u.kyc_selfie_url || null,
              u.kyc_verified_at ? new Date(u.kyc_verified_at) : (u.kyc_status === 'verified' ? new Date() : null),
              u.upi_id || null,
              u.bank_account_no || null,
              u.ifsc_code || null,
              u.account_holder_name || u.full_name || null,
            ]
          );
          results.users += 1;
        } catch (_) {}
      }
    }

    // 3. Seed listings (7 realistic devices with IMEI and original box photos)
    if (Array.isArray(raw.listings) && raw.listings.length) {
      for (const l of raw.listings) {
        const id = toValidUuid(l.id);
        const lenderId = toValidUuid(l.lender_id);
        const pDate = l.purchase_date ? new Date(l.purchase_date) : new Date(Date.now() - 180 * 86400000);
        const photos = Array.isArray(l.photos) ? l.photos : [l.photos || '/images/phones/phone_iphone16_pro.png'];

        try {
          await pool.query(
            `INSERT INTO listings (
               id, lender_id, brand, model, imei, serial_number, purchase_date,
               purchase_price, condition_grade, base_monthly_rent, buyout_price,
               storage_gb, battery_health_pct, city, photos, box_photo_url,
               box_verification_status, box_verification_note, box_verified_at, status,
               created_at, updated_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, $16, $17, $18, $19, $20, NOW(), NOW())
             ON CONFLICT (id) DO UPDATE SET
               status = EXCLUDED.status,
               box_verification_status = EXCLUDED.box_verification_status,
               box_photo_url = EXCLUDED.box_photo_url`,
            [
              id,
              lenderId,
              l.brand,
              l.model,
              l.imei || '359128110923841',
              l.serial_number || 'SER982410',
              pDate,
              Number(l.purchase_price || 99900),
              l.condition_grade || 'excellent',
              Number(l.base_monthly_rent || 3500),
              l.buyout_price ? Number(l.buyout_price) : null,
              l.storage_gb || 256,
              l.battery_health_pct || 96,
              l.city || 'Mumbai',
              photos,
              l.box_photo_url || 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop&q=80',
              l.box_verification_status || 'approved',
              l.box_verification_note || 'IMEI matched against packaging sticker.',
              l.box_verification_status === 'approved' ? new Date() : null,
              l.status || 'active',
            ]
          );
          results.listings += 1;
        } catch (_) {}
      }
    }

    // 4. Seed contracts (3 contracts with lock-in period and installment dues)
    if (Array.isArray(raw.contracts) && raw.contracts.length) {
      for (const c of raw.contracts) {
        const id = toValidUuid(c.id);
        const listingId = toValidUuid(c.listing_id);
        const lenderId = toValidUuid(c.lender_id);
        const renterId = toValidUuid(c.renter_id);
        const startDate = c.start_date ? new Date(c.start_date) : new Date(Date.now() - 60 * 86400000);
        const lockInEndDate = c.lock_in_end_date ? new Date(c.lock_in_end_date) : new Date(startDate.getTime() + 150 * 86400000);

        try {
          await pool.query(
            `INSERT INTO contracts (
               id, listing_id, lender_id, renter_id, start_date, end_date,
               lock_in_end_date, monthly_rent, buyout_price, total_paid, status,
               insurance_covered, insurance_premium, handoff_token, checked_out_at,
               created_at, updated_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13, $14, $15, NOW(), NOW())
             ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status`,
            [
              id,
              listingId,
              lenderId,
              renterId,
              startDate,
              c.end_date ? new Date(c.end_date) : null,
              lockInEndDate,
              Number(c.monthly_rent || 2800),
              c.buyout_price ? Number(c.buyout_price) : null,
              Number(c.total_paid || 5600),
              c.status || 'active',
              Boolean(c.insurance_covered),
              c.insurance_premium ? Number(c.insurance_premium) : null,
              c.handoff_token || 'HND-8291',
              c.checked_out_at ? new Date(c.checked_out_at) : new Date(startDate),
            ]
          );
          results.contracts += 1;
        } catch (_) {}
      }
    }

    // 5. Seed transactions (rent payment ledger)
    if (Array.isArray(raw.transactions) && raw.transactions.length) {
      for (const t of raw.transactions) {
        const id = toValidUuid(t.id);
        const contractId = toValidUuid(t.contract_id);
        const renterId = toValidUuid(t.renter_id);
        const lenderId = toValidUuid(t.lender_id);
        const dueDate = t.due_date ? new Date(t.due_date) : new Date();

        try {
          await pool.query(
            `INSERT INTO transactions (
               id, contract_id, renter_id, lender_id, amount, late_fee,
               due_date, paid_at, status, gateway, gateway_order_id, gateway_payment_id,
               created_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, NOW())
             ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status`,
            [
              id,
              contractId,
              renterId,
              lenderId,
              Number(t.amount || 2800),
              Number(t.late_fee || 0),
              dueDate,
              t.paid_at ? new Date(t.paid_at) : (t.status === 'paid' ? new Date() : null),
              t.status || 'paid',
              t.gateway || 'razorpay',
              t.gateway_order_id || `order_${id.slice(0, 8)}`,
              t.gateway_payment_id || `pay_${id.slice(0, 8)}`,
            ]
          );
          results.transactions += 1;
        } catch (_) {}
      }
    }

    // 6. Seed payout_requests
    if (Array.isArray(raw.payouts) && raw.payouts.length) {
      for (const p of raw.payouts) {
        const id = toValidUuid(p.id);
        const lenderId = toValidUuid(p.lender_id);
        try {
          await pool.query(
            `INSERT INTO payout_requests (id, lender_id, amount, status, gateway_ref, created_at)
             VALUES ($1, $2, $3, $4, $5, NOW())
             ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status`,
            [id, lenderId, Number(p.amount || 5600), p.status || 'approved', p.gateway_ref || 'UTR-82910482']
          );
          results.payout_requests += 1;
        } catch (_) {}
      }
    }

    // 7. Seed disputes
    if (Array.isArray(raw.disputes) && raw.disputes.length) {
      for (const d of raw.disputes) {
        const id = toValidUuid(d.id);
        const contractId = toValidUuid(d.contract_id);
        const raisedBy = toValidUuid(d.raised_by);
        const againstId = toValidUuid(d.against_id);

        try {
          await pool.query(
            `INSERT INTO disputes (
               id, contract_id, raised_by, against_id, reason,
               evidence_urls, status, resolution, resolved_by, created_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW())
             ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status`,
            [
              id,
              contractId,
              raisedBy,
              againstId,
              d.reason || 'Screen scratch discovered upon delivery packaging inspection.',
              Array.isArray(d.evidence_urls) ? d.evidence_urls : [d.evidence_urls || 'https://images.unsplash.com/photo-1592750475338-74b7b21085ab?w=800&auto=format&fit=crop&q=80'],
              d.status || 'open',
              d.resolution || null,
              d.resolved_by ? toValidUuid(d.resolved_by) : null,
            ]
          );
          results.disputes += 1;
        } catch (_) {}
      }
    }

    // 8. Seed support_tickets & support_messages
    if (Array.isArray(raw.support_tickets) && raw.support_tickets.length) {
      for (const t of raw.support_tickets) {
        const id = String(t.id || `tkt-${Math.floor(1000 + Math.random() * 9000)}`);
        const userId = t.user_id ? toValidUuid(t.user_id) : null;

        try {
          await pool.query(
            `INSERT INTO support_tickets (
               id, user_id, user_name, user_email, user_phone,
               subject, category, priority, status, created_at, updated_at
             ) VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW(), NOW())
             ON CONFLICT (id) DO UPDATE SET status = EXCLUDED.status, priority = EXCLUDED.priority`,
            [
              id,
              userId,
              t.user_name || 'Customer',
              t.user_email || 'user@example.com',
              t.user_phone || '9999999999',
              t.subject || 'General Inquiry',
              t.category || 'general',
              t.priority || 'medium',
              t.status || 'open',
            ]
          );
          results.support_tickets += 1;
        } catch (_) {}
      }
    }

    if (Array.isArray(raw.support_messages) && raw.support_messages.length) {
      for (const m of raw.support_messages) {
        const id = String(m.id || `msg-${Math.floor(10000 + Math.random() * 90000)}`);
        const ticketId = String(m.ticket_id);

        try {
          await pool.query(
            `INSERT INTO support_messages (id, ticket_id, sender_role, sender_name, message, created_at)
             VALUES ($1, $2, $3, $4, $5, NOW())
             ON CONFLICT (id) DO NOTHING`,
            [id, ticketId, m.sender_role || 'user', m.sender_name || 'Customer', m.message || '']
          );
        } catch (_) {}
      }
    }

    // 9. Seed banners
    const bannersList = Array.isArray(raw.banners) && raw.banners.length ? raw.banners : [
      {
        id: 'banner-01',
        title: 'Monsoon Mega Rental Fest',
        subtitle: 'Flat ₹500 off on Flagship Apple & Samsung Rentals • Use Code: MONSOON500',
        badge: 'LIMITED OFFER',
        bg_color: 'navy',
        image_url: '/images/phones/phone_iphone16_promax.png',
        has_arrow: true,
        link_type: 'custom_page',
        link_target: 'monsoon-sale',
        is_active: true,
        sort_order: 1
      },
      {
        id: 'banner-02',
        title: 'Zero Deposit & 100% Escrow Shield',
        subtitle: 'Rent verified flagships with instant KYC & safe doorstep verification',
        badge: 'VERIFIED ESCROW',
        bg_color: 'green',
        image_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
        has_arrow: true,
        link_type: 'custom_page',
        link_target: 'zero-deposit-guarantee',
        is_active: true,
        sort_order: 2
      },
      {
        id: 'banner-03',
        title: 'Pro Gaming & Creator Lineup',
        subtitle: 'Snapdragon 8 Elite beasts starting ₹1,499/mo with zero lock-in commitment',
        badge: 'NEW ARRIVAL',
        bg_color: 'white',
        image_url: '/images/phones/phone_iqoo_13.png',
        has_arrow: true,
        link_type: 'custom_page',
        link_target: 'gaming-creators-hub',
        is_active: true,
        sort_order: 3
      }
    ];
    for (const b of bannersList) {
      try {
        await pool.query(
          `INSERT INTO banners (id, title, subtitle, badge, bg_color, image_url, has_arrow, link_type, link_target, is_active, sort_order, created_at, updated_at)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, NOW(), NOW())
           ON CONFLICT (id) DO UPDATE SET title = EXCLUDED.title, subtitle = EXCLUDED.subtitle, bg_color = EXCLUDED.bg_color, is_active = EXCLUDED.is_active`,
          [b.id, b.title, b.subtitle || '', b.badge || '', b.bg_color || 'navy', b.image_url || '', b.has_arrow !== false, b.link_type || 'custom_page', b.link_target || '', b.is_active !== false, b.sort_order || 0]
        );
      } catch (_) {}
    }

    // 10. Seed custom_pages
    const pagesList = Array.isArray(raw.custom_pages) && raw.custom_pages.length ? raw.custom_pages : [
      {
        id: 'page-01',
        slug: 'monsoon-sale',
        title: 'Monsoon Mega Rental Fest 2026',
        subtitle: 'Save up to ₹500/mo on certified Grade A+ smartphones with zero security deposit.',
        hero_image_url: '/images/phones/phone_iphone16_promax.png',
        content: '# Monsoon Mega Rental Fest\n\nUpgrade without buying! Premium flagships with ₹500 discount using code MONSOON500.',
        cta_text: 'Explore Flagship Phones',
        cta_link: 'selection',
        is_published: true
      },
      {
        id: 'page-02',
        slug: 'zero-deposit-guarantee',
        title: 'Zero Deposit & Escrow Protection Program',
        subtitle: 'How PhoneRent protects both renters and device lenders with escrow technology.',
        hero_image_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
        content: '# 100% Escrow & Zero Deposit\n\nRent without large upfront security deposits. Verified lenders and hardware warranty.',
        cta_text: 'Rent With Escrow Coverage',
        cta_link: 'selection',
        is_published: true
      },
      {
        id: 'page-03',
        slug: 'gaming-creators-hub',
        title: 'High Performance Gaming & Creator Hub',
        subtitle: 'Rent top-tier esports and content creation flagships on flexible 3-6 month terms.',
        hero_image_url: '/images/phones/phone_iqoo_13.png',
        content: '# High Performance Gaming\n\nSnapdragon 8 Elite, 144Hz displays, and pro cameras for creators and gamers.',
        cta_text: 'View Gaming Phones',
        cta_link: 'selection',
        is_published: true
      }
    ];
    for (const p of pagesList) {
      try {
        await pool.query(
          `INSERT INTO custom_pages (id, slug, title, subtitle, hero_image_url, content, cta_text, cta_link, is_published, created_at, updated_at)
           VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW(), NOW())
           ON CONFLICT (id) DO UPDATE SET title = EXCLUDED.title, content = EXCLUDED.content, is_published = EXCLUDED.is_published`,
          [p.id, p.slug, p.title, p.subtitle || '', p.hero_image_url || '', p.content, p.cta_text || 'Explore Now', p.cta_link || 'selection', p.is_published !== false]
        );
      } catch (_) {}
    }

    console.log('[Seed] Database populated successfully with real platform data:', results);
    return { success: true, seeded: results };
  } catch (err) {
    console.error('[Seed] Database population encountered error:', err);
    return { success: false, error: err.message, partial: results };
  }
}

module.exports = { seedRealData, toValidUuid };
