-- ============================================================================
-- P2P Smartphone Rental & Marketplace — PostgreSQL Schema
-- Includes: phone catalog, box verification, manual entries, contract timelines
-- ============================================================================
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- ------------------------------------------------------------
-- ENUMS
-- ------------------------------------------------------------
CREATE TYPE user_role AS ENUM ('lender', 'renter', 'both');
CREATE TYPE kyc_status AS ENUM ('pending', 'verified', 'rejected');
CREATE TYPE listing_status AS ENUM ('draft','pending_box_verification','active','rented','returned','sold','inactive','rejected');
CREATE TYPE contract_status AS ENUM ('pending','active','completed','terminated','returned','sold');
CREATE TYPE payment_status AS ENUM ('pending','paid','late','failed','refunded');
CREATE TYPE escrow_status AS ENUM ('held','released','disputed','refunded');
CREATE TYPE box_verification_status AS ENUM ('unsubmitted','pending','approved','rejected');

-- ------------------------------------------------------------
-- TABLE: phone_models (in-app catalog)
-- ------------------------------------------------------------
CREATE TABLE phone_models (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    brand           VARCHAR(100) NOT NULL,
    model           VARCHAR(100) NOT NULL,
    display_name    VARCHAR(200),
    specs           JSONB NOT NULL DEFAULT '{}',       -- RAM, storage, display, camera, battery, etc.
    image_url       TEXT,
    launch_year     INTEGER,
    is_active       BOOLEAN NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_phone_models_brand_model ON phone_models(brand, model);
CREATE INDEX idx_phone_models_active ON phone_models(is_active) WHERE is_active = TRUE;

-- ------------------------------------------------------------
-- TABLE: users
-- ------------------------------------------------------------
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    email           VARCHAR(255) UNIQUE NOT NULL,
    phone           VARCHAR(20) UNIQUE NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    full_name       VARCHAR(255) NOT NULL,
    city            VARCHAR(120),
    area            VARCHAR(120),
    role            user_role NOT NULL DEFAULT 'both',
    kyc_status      kyc_status NOT NULL DEFAULT 'pending',
    kyc_document_no VARCHAR(64),
    kyc_document_url TEXT,
    kyc_selfie_url   TEXT,
    kyc_verified_at  TIMESTAMPTZ,
    kyc_rejection_reason TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_users_kyc_status ON users(kyc_status);
CREATE INDEX idx_users_role ON users(role);

-- No pre-seeded demo account with verified KYC or placeholder password in production schemas.

-- ------------------------------------------------------------
-- TABLE: user_devices (FCM / push tokens)
-- ------------------------------------------------------------
CREATE TABLE user_devices (
    id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    fcm_token  TEXT NOT NULL,
    device_os  VARCHAR(20) DEFAULT 'android',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- ------------------------------------------------------------
-- TABLE: listings (phones offered for rent)
-- ------------------------------------------------------------
CREATE TABLE listings (
    id                     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    lender_id              UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    phone_model_id         UUID REFERENCES phone_models(id),           -- NULL if manual entry
    is_manual_entry        BOOLEAN NOT NULL DEFAULT FALSE,
    manual_brand           VARCHAR(100),
    manual_model           VARCHAR(100),
    manual_specs           JSONB NOT NULL DEFAULT '{}',
    brand                  VARCHAR(100) NOT NULL,                      -- denormalized for search
    model                  VARCHAR(100) NOT NULL,
    imei                   VARCHAR(32) NOT NULL,
    serial_number          VARCHAR(100),
    purchase_date          DATE NOT NULL,
    purchase_price         DECIMAL(12,2) NOT NULL,
    condition_grade        VARCHAR(20) NOT NULL CHECK (condition_grade IN ('excellent','good','fair','poor')),
    base_monthly_rent      DECIMAL(10,2) NOT NULL CHECK (base_monthly_rent > 0),
    rental_months          INTEGER NOT NULL DEFAULT 5 CHECK (rental_months >= 5 AND rental_months <= 24), -- offered lease term
    buyout_price           DECIMAL(12,2),                              -- optional post-contract sale price
    photos                 TEXT[] NOT NULL DEFAULT '{}',               -- phone photos
    box_photo_url          TEXT,                                       -- original box photo (IMEI proof)
    invoice_pdf_url        TEXT,                                       -- purchase invoice PDF / bill proof
    box_verification_status box_verification_status NOT NULL DEFAULT 'unsubmitted',
    box_verified_at         TIMESTAMPTZ,
    box_verification_note   TEXT,
    status                  listing_status NOT NULL DEFAULT 'draft',
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_listings_imei_active ON listings(imei) WHERE status IN ('active','rented','pending_box_verification');
CREATE INDEX idx_listings_lender ON listings(lender_id);
CREATE INDEX idx_listings_status ON listings(status);
CREATE INDEX idx_listings_box_status ON listings(box_verification_status) WHERE box_verification_status = 'pending';
CREATE INDEX idx_listings_manual ON listings(is_manual_entry) WHERE is_manual_entry = TRUE;

-- ------------------------------------------------------------
-- TABLE: contracts (rental agreements)
-- ------------------------------------------------------------
CREATE TABLE contracts (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    listing_id         UUID NOT NULL REFERENCES listings(id) ON DELETE CASCADE,
    lender_id          UUID NOT NULL REFERENCES users(id),
    renter_id          UUID NOT NULL REFERENCES users(id),
    start_date         DATE NOT NULL,
    end_date           DATE,                     -- actual end (set on return/sell)
    lock_in_end_date   DATE NOT NULL,            -- start_date + rental term (min 5 months)
    monthly_rent       DECIMAL(10,2) NOT NULL CHECK (monthly_rent > 0),  -- locked at creation
    buyout_price       DECIMAL(12,2),
    total_paid         DECIMAL(12,2) NOT NULL DEFAULT 0,
    waybill            VARCHAR(64),              -- Shiprocket AWB once a return shipment is booked
    agreement_url      TEXT,                     -- URL to signed contract PDF
    status             contract_status NOT NULL DEFAULT 'pending',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_renter_not_lender CHECK (renter_id <> lender_id)
);

CREATE INDEX idx_contracts_listing ON contracts(listing_id);
CREATE INDEX idx_contracts_lender ON contracts(lender_id);
CREATE INDEX idx_contracts_renter ON contracts(renter_id);
CREATE INDEX idx_contracts_status ON contracts(status);
CREATE INDEX idx_contracts_lock_in_end ON contracts(lock_in_end_date);

-- ------------------------------------------------------------
-- TABLE: transactions / installments (monthly rent payments)
-- ------------------------------------------------------------
CREATE TABLE transactions (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id        UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    renter_id          UUID NOT NULL REFERENCES users(id),
    lender_id          UUID NOT NULL REFERENCES users(id),
    amount             DECIMAL(10,2) NOT NULL CHECK (amount > 0),
    late_fee           DECIMAL(10,2) NOT NULL DEFAULT 0,
    due_date           DATE NOT NULL,
    paid_at            TIMESTAMPTZ,
    status             payment_status NOT NULL DEFAULT 'pending',
    gateway            VARCHAR(50),
    gateway_order_id   VARCHAR(255),
    gateway_payment_id VARCHAR(255),
    gateway_signature  TEXT,
    idempotency_key    VARCHAR(255) UNIQUE,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_contract ON transactions(contract_id);
CREATE INDEX idx_transactions_status ON transactions(status);
CREATE INDEX idx_transactions_due_date ON transactions(due_date);
CREATE INDEX idx_transactions_idempotency ON transactions(idempotency_key);

-- ------------------------------------------------------------
-- TABLE: escrow (funds held per contract)
-- ------------------------------------------------------------
CREATE TABLE escrow (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id        UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    amount_held        DECIMAL(12,2) NOT NULL DEFAULT 0,
    amount_released    DECIMAL(12,2) NOT NULL DEFAULT 0,
    status             escrow_status NOT NULL DEFAULT 'held',
    released_at        TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_escrow_contract ON escrow(contract_id);
CREATE INDEX idx_escrow_status ON escrow(status);

-- ------------------------------------------------------------
-- TABLE: payouts (funds released to lenders)
-- ------------------------------------------------------------
CREATE TABLE payouts (
    id                 UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    escrow_id          UUID NOT NULL REFERENCES escrow(id) ON DELETE CASCADE,
    lender_id          UUID NOT NULL REFERENCES users(id),
    amount             DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    platform_fee       DECIMAL(10,2) NOT NULL DEFAULT 0,
    status             payment_status NOT NULL DEFAULT 'pending',
    paid_at            TIMESTAMPTZ,
    created_at         TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payouts_lender ON payouts(lender_id);
CREATE INDEX idx_payouts_status ON payouts(status);

-- ------------------------------------------------------------
-- TABLE: audit_log (immutable ledger for financial actions)
-- ------------------------------------------------------------
CREATE TABLE audit_log (
    id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    actor_id   UUID REFERENCES users(id),
    action     VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50) NOT NULL,
    entity_id  UUID NOT NULL,
    metadata   JSONB NOT NULL DEFAULT '{}',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_audit_entity ON audit_log(entity_type, entity_id);
CREATE INDEX idx_audit_created ON audit_log(created_at);

-- ------------------------------------------------------------
-- TABLE: notifications (in-app / push log)
-- ------------------------------------------------------------
CREATE TABLE notifications (
    id         UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id    UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title      VARCHAR(255) NOT NULL,
    body       TEXT,
    type       VARCHAR(50) NOT NULL,
    read_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_notifications_user ON notifications(user_id);

-- ------------------------------------------------------------
-- TABLE: conversations (rental-related chat threads)
-- ------------------------------------------------------------
CREATE TABLE conversations (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id    UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    last_message_at TIMESTAMPTZ
);

CREATE INDEX idx_conversations_contract ON conversations(contract_id);

-- ------------------------------------------------------------
-- TABLE: conversation_participants (lender / renter membership)
-- ------------------------------------------------------------
CREATE TABLE conversation_participants (
    conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    user_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role           VARCHAR(20) NOT NULL DEFAULT 'renter',
    last_read_at  TIMESTAMPTZ,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (conversation_id, user_id)
);

-- ------------------------------------------------------------
-- TABLE: messages (chat messages within a conversation)
-- ------------------------------------------------------------
CREATE TABLE messages (
    id               UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    conversation_id UUID NOT NULL REFERENCES conversations(id) ON DELETE CASCADE,
    sender_id        UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    body             TEXT NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_messages_conversation ON messages(conversation_id, created_at DESC);

-- ------------------------------------------------------------
-- TABLE: ratings (two-sided reviews per completed rental)
-- ------------------------------------------------------------
CREATE TABLE ratings (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    rater_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    ratee_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    rating     INTEGER NOT NULL CHECK (rating >= 1 AND rating <= 5),
    review     TEXT,
    category   VARCHAR(50) NOT NULL DEFAULT 'device',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_rating_not_self CHECK (rater_id <> ratee_id),
    UNIQUE (contract_id, rater_id)
);

CREATE INDEX idx_ratings_ratee ON ratings(ratee_id, created_at DESC);

-- ------------------------------------------------------------
-- TABLE: disputes (damage / dispute reporting on rentals)
-- ------------------------------------------------------------
CREATE TABLE disputes (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    raised_by  UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    against_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    reason     TEXT NOT NULL,
    evidence_urls TEXT[] NOT NULL DEFAULT '{}',
    status     VARCHAR(20) NOT NULL DEFAULT 'open',
    resolution TEXT,
    resolved_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    resolved_at TIMESTAMPTZ,
    CONSTRAINT chk_dispute_not_self CHECK (raised_by <> against_id)
);

CREATE INDEX idx_disputes_contract ON disputes(contract_id);
CREATE INDEX idx_disputes_status ON disputes(status);

-- ------------------------------------------------------------
-- TABLE: insurance_policies (rental protection add-on)
-- ------------------------------------------------------------
CREATE TABLE insurance_policies (
    id           UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id UUID NOT NULL REFERENCES contracts(id) ON DELETE CASCADE,
    renter_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    lender_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    coverage_amount DECIMAL(12,2) NOT NULL,
    premium_amount DECIMAL(10,2) NOT NULL,
    status      VARCHAR(20) NOT NULL DEFAULT 'active',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_insurance_contract ON insurance_policies(contract_id);

-- ------------------------------------------------------------
-- TABLE: referrals (self-referral reward ledger)
-- ------------------------------------------------------------
CREATE TABLE referrals (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    referrer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    referee_id  UUID REFERENCES users(id) ON DELETE SET NULL,
    code        VARCHAR(64) NOT NULL UNIQUE,
    status      VARCHAR(20) NOT NULL DEFAULT 'pending',
    reward_amount DECIMAL(10,2) NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_referrals_referrer ON referrals(referrer_id, status);

-- ------------------------------------------------------------
-- TABLE: payout_requests (disbursements initiated to lenders)
-- ------------------------------------------------------------
CREATE TABLE payout_requests (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    lender_id   UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    amount      DECIMAL(12,2) NOT NULL CHECK (amount > 0),
    status      VARCHAR(20) NOT NULL DEFAULT 'pending',
    gateway_ref VARCHAR(255),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ
);

CREATE INDEX idx_payout_requests_lender ON payout_requests(lender_id, status);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS insurance_covered BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS insurance_premium DECIMAL(10,2);

-- Feature additions: admin flag, geo discovery, handoff + inspection, webhook events
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_admin BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS admin_role VARCHAR(50) DEFAULT 'super_admin';
ALTER TABLE users ADD COLUMN IF NOT EXISTS admin_permissions JSONB DEFAULT '[]';
ALTER TABLE users ADD COLUMN IF NOT EXISTS is_banned BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS ban_reason TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS mfa_enabled BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE users ADD COLUMN IF NOT EXISTS mfa_secret TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS mfa_temp_secret TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS upi_id VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS bank_account_no VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS ifsc_code VARCHAR(50);
ALTER TABLE users ADD COLUMN IF NOT EXISTS account_holder_name VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS city VARCHAR(120);
ALTER TABLE users ADD COLUMN IF NOT EXISTS area VARCHAR(120);
CREATE INDEX IF NOT EXISTS idx_users_geo ON users(city, area);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS storage_gb INTEGER;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS battery_health_pct INTEGER;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS latitude DOUBLE PRECISION;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS longitude DOUBLE PRECISION;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS city VARCHAR(120);
UPDATE users u
SET city = (
    SELECT NULLIF(TRIM(l.city), '')
    FROM listings l
    WHERE l.lender_id = u.id AND NULLIF(TRIM(l.city), '') IS NOT NULL
    ORDER BY l.created_at DESC
    LIMIT 1
)
WHERE NULLIF(TRIM(u.city), '') IS NULL
  AND EXISTS (
    SELECT 1 FROM listings l
    WHERE l.lender_id = u.id AND NULLIF(TRIM(l.city), '') IS NOT NULL
  );
ALTER TABLE listings ADD COLUMN IF NOT EXISTS rental_months INTEGER NOT NULL DEFAULT 5;
CREATE INDEX IF NOT EXISTS idx_listings_geo ON listings(latitude, longitude);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS handoff_token VARCHAR(64);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS checked_out_at TIMESTAMPTZ;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS checked_in_at TIMESTAMPTZ;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS return_condition_grade VARCHAR(20);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS return_notes TEXT;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS waybill VARCHAR(64);
-- Doorstep delivery (Shiprocket) driven straight from the rental request
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_recipient VARCHAR(255);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_phone VARCHAR(30);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_address TEXT;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_landmark VARCHAR(255);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_city VARCHAR(120);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_state VARCHAR(120);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_pincode VARCHAR(10);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_status VARCHAR(30) NOT NULL DEFAULT 'not_requested';
-- 'reverse_pickup' (owner-confirmed handover) or 'forward' (renter delivery)
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_direction VARCHAR(30);

-- Faulty phone returns (admin rejects the box audit and ships the device back;
-- the receiver pays the delivery charge in cash on delivery)
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_status VARCHAR(30);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_reason TEXT;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_recipient VARCHAR(255);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_phone VARCHAR(30);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_address TEXT;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_landmark VARCHAR(255);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_city VARCHAR(120);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_state VARCHAR(120);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_pincode VARCHAR(10);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_cod_amount DECIMAL(10,2);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_cod_status VARCHAR(30);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_waybill VARCHAR(64);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_order_id VARCHAR(64);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_booked_at TIMESTAMPTZ;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_waybill VARCHAR(64);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_order_id VARCHAR(64);
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_cancel_reason TEXT;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_booked_at TIMESTAMPTZ;
ALTER TABLE contracts ADD COLUMN IF NOT EXISTS delivery_updated_at TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS idx_contracts_delivery_status ON contracts(delivery_status);

-- Default user doorstep delivery profile
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_recipient VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_phone VARCHAR(30);
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_address TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_landmark VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_city VARCHAR(120);
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_state VARCHAR(120);
ALTER TABLE users ADD COLUMN IF NOT EXISTS delivery_pincode VARCHAR(10);

-- ------------------------------------------------------------
-- TABLE: shipments (Shiprocket shipment + tracking persistence)
-- Replaces the previous in-memory shipment store so AWB/tracking data
-- survives a server restart and can be reconciled from carrier webhooks.
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS shipments (
    id                     UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    contract_id            UUID REFERENCES contracts(id) ON DELETE SET NULL,
    created_by             UUID REFERENCES users(id) ON DELETE SET NULL,
    waybill                VARCHAR(64),
    awb_code               VARCHAR(64),
    shipment_id            BIGINT,
    shiprocket_order_id    BIGINT,
    booking_id             VARCHAR(64),
    parcel_tag             VARCHAR(64),
    customer_name          VARCHAR(255),
    customer_phone         VARCHAR(30),
    pincode                VARCHAR(10),
    phone_model            VARCHAR(255),
    direction              VARCHAR(30) NOT NULL DEFAULT 'reverse_pickup',
    courier                VARCHAR(120),
    status                 VARCHAR(60) NOT NULL DEFAULT 'ORDER_CREATED',
    pickup_scheduled_date  VARCHAR(64),
    etd                    VARCHAR(64),
    pod_status             VARCHAR(60),
    delivery_address       TEXT,
    landmark               VARCHAR(255),
    city                   VARCHAR(120),
    state                  VARCHAR(120),
    delivery_notes         TEXT,
    recipient_names        JSONB NOT NULL DEFAULT '[]'::jsonb,
    contact_phones         JSONB NOT NULL DEFAULT '[]'::jsonb,
    delivery_addresses     JSONB NOT NULL DEFAULT '[]'::jsonb,
    scans                  JSONB NOT NULL DEFAULT '[]'::jsonb,
    cancel_reason          TEXT,
    cancelled_at           TIMESTAMPTZ,
    last_webhook_at        TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at             TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_shipments_contract ON shipments(contract_id);
CREATE INDEX IF NOT EXISTS idx_shipments_waybill ON shipments(waybill);
CREATE INDEX IF NOT EXISTS idx_shipments_awb ON shipments(awb_code);
CREATE INDEX IF NOT EXISTS idx_shipments_shiprocket_order ON shipments(shiprocket_order_id);
CREATE INDEX IF NOT EXISTS idx_shipments_booking ON shipments(booking_id);
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS created_by UUID REFERENCES users(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_shipments_created_by ON shipments(created_by);

CREATE TABLE IF NOT EXISTS payment_events (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    event_id    VARCHAR(255) UNIQUE NOT NULL,
    event_type  VARCHAR(100),
    payload     JSONB NOT NULL DEFAULT '{}',
    status      VARCHAR(20) NOT NULL DEFAULT 'received',
    retry_count INTEGER NOT NULL DEFAULT 0,
    last_error  TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    processed_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_payment_events_status ON payment_events(status);

CREATE TABLE IF NOT EXISTS support_tickets (
    id          VARCHAR(64) PRIMARY KEY,
    user_id     UUID REFERENCES users(id) ON DELETE SET NULL,
    user_name   VARCHAR(255) NOT NULL,
    user_email  VARCHAR(255),
    user_phone  VARCHAR(50),
    subject     TEXT NOT NULL,
    category    VARCHAR(50) DEFAULT 'general',
    priority    VARCHAR(20) DEFAULT 'medium',
    status      VARCHAR(20) DEFAULT 'open',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE support_tickets ADD COLUMN IF NOT EXISTS escalated BOOLEAN NOT NULL DEFAULT false;

CREATE TABLE IF NOT EXISTS support_messages (
    id          VARCHAR(64) PRIMARY KEY DEFAULT ('msg-' || md5(random()::text || clock_timestamp()::text)),
    ticket_id   VARCHAR(64) NOT NULL REFERENCES support_tickets(id) ON DELETE CASCADE,
    sender_role VARCHAR(20) NOT NULL,
    sender_name VARCHAR(255) NOT NULL,
    message     TEXT NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE support_messages ALTER COLUMN id SET DEFAULT ('msg-' || md5(random()::text || clock_timestamp()::text));
-- User Complaints & Grievances System
CREATE TABLE IF NOT EXISTS complaints (
    id          VARCHAR(64) PRIMARY KEY,
    user_id     VARCHAR(64) NOT NULL,
    user_name   VARCHAR(255),
    user_email  VARCHAR(255),
    subject     VARCHAR(255) NOT NULL,
    category    VARCHAR(50) NOT NULL DEFAULT 'other',
    description TEXT NOT NULL,
    priority    VARCHAR(20) NOT NULL DEFAULT 'medium',
    status      VARCHAR(20) NOT NULL DEFAULT 'submitted',
    admin_reply TEXT,
    image_url   TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE complaints ADD COLUMN IF NOT EXISTS admin_reply TEXT;
ALTER TABLE complaints ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ DEFAULT NOW();
ALTER TABLE complaints ADD COLUMN IF NOT EXISTS image_url TEXT;
ALTER TABLE users ADD COLUMN IF NOT EXISTS bank_name VARCHAR(100);
ALTER TABLE users ADD COLUMN IF NOT EXISTS profile_photo_url TEXT;

CREATE INDEX IF NOT EXISTS idx_complaints_user_id ON complaints(user_id);
CREATE INDEX IF NOT EXISTS idx_complaints_status ON complaints(status);

CREATE OR REPLACE VIEW phones AS SELECT * FROM phone_models;

-- Dynamic Home Banners & Admin Custom Pages
CREATE TABLE IF NOT EXISTS banners (
    id          VARCHAR(64) PRIMARY KEY,
    title       VARCHAR(255) NOT NULL,
    subtitle    TEXT NOT NULL DEFAULT '',
    badge       VARCHAR(100) DEFAULT '',
    bg_color    VARCHAR(20) NOT NULL DEFAULT 'navy', -- 'navy', 'white', 'green'
    image_url   VARCHAR(500) DEFAULT '',
    has_arrow   BOOLEAN NOT NULL DEFAULT true,
    link_type   VARCHAR(50) NOT NULL DEFAULT 'custom_page', -- 'custom_page', 'route', 'external', 'none'
    link_target VARCHAR(255) DEFAULT '',
    is_active   BOOLEAN NOT NULL DEFAULT true,
    sort_order  INTEGER NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS custom_pages (
    id             VARCHAR(64) PRIMARY KEY,
    slug           VARCHAR(100) NOT NULL UNIQUE,
    title          VARCHAR(255) NOT NULL,
    subtitle       TEXT DEFAULT '',
    hero_image_url VARCHAR(500) DEFAULT '',
    content        TEXT NOT NULL DEFAULT '',
    cta_text       VARCHAR(100) DEFAULT 'Explore Now',
    cta_link       VARCHAR(255) DEFAULT 'selection',
    is_published   BOOLEAN NOT NULL DEFAULT true,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS password_reset_otps (
    id          UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    email       VARCHAR(255) NOT NULL,
    otp_hash    VARCHAR(128) NOT NULL,
    attempts    INTEGER NOT NULL DEFAULT 0,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_password_reset_otps_email ON password_reset_otps(email, created_at DESC);

-- FAQs & Self-Service Knowledge Base
CREATE TABLE IF NOT EXISTS faqs (
    id          VARCHAR(64) PRIMARY KEY DEFAULT ('faq-' || md5(random()::text || clock_timestamp()::text)),
    question    TEXT NOT NULL,
    answer      TEXT NOT NULL,
    category    VARCHAR(50) NOT NULL DEFAULT 'Renting',
    sort_order  INTEGER NOT NULL DEFAULT 0,
    is_active   BOOLEAN NOT NULL DEFAULT true,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_faqs_category ON faqs(category);
CREATE INDEX IF NOT EXISTS idx_faqs_active ON faqs(is_active);

-- Lender Rent Payouts & 5-Month Commitment Schedules
CREATE TABLE IF NOT EXISTS lender_rent_payouts (
    id               VARCHAR(64) PRIMARY KEY DEFAULT ('lrp-' || md5(random()::text || clock_timestamp()::text)),
    contract_id      VARCHAR(64) NOT NULL,
    lender_id        VARCHAR(64) NOT NULL,
    listing_id       VARCHAR(64),
    installment_no   INTEGER NOT NULL,
    total_months     INTEGER NOT NULL DEFAULT 5,
    amount           DECIMAL(12,2) NOT NULL,
    due_date         DATE NOT NULL,
    paid_date        TIMESTAMPTZ,
    status           VARCHAR(20) NOT NULL DEFAULT 'paid',
    payment_method   VARCHAR(50) DEFAULT 'UPI',
    upi_id           VARCHAR(100),
    utr_number       VARCHAR(100),
    admin_notes      TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_lrp_contract ON lender_rent_payouts(contract_id);
CREATE INDEX IF NOT EXISTS idx_lrp_lender ON lender_rent_payouts(lender_id);
CREATE INDEX IF NOT EXISTS idx_lrp_status ON lender_rent_payouts(status);
CREATE INDEX IF NOT EXISTS idx_lrp_due_date ON lender_rent_payouts(due_date);

-- Legal agreement consent & original pickup address tracking for verified custody returns
ALTER TABLE listings ADD COLUMN IF NOT EXISTS agreement_accepted BOOLEAN NOT NULL DEFAULT TRUE;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS agreement_accepted_at TIMESTAMPTZ;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS agreement_signer_name VARCHAR(255);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS agreement_version VARCHAR(120);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_recipient VARCHAR(255);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_phone VARCHAR(30);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_address TEXT;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_landmark VARCHAR(255);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_city VARCHAR(120);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_state VARCHAR(120);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS pickup_pincode VARCHAR(10);
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_address_updated_by_user BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS return_address_updated_at TIMESTAMPTZ;
ALTER TABLE listings ADD COLUMN IF NOT EXISTS invoice_pdf_url TEXT;
ALTER TABLE shipments ADD COLUMN IF NOT EXISTS listing_id UUID REFERENCES listings(id) ON DELETE SET NULL;
CREATE INDEX IF NOT EXISTS idx_shipments_listing ON shipments(listing_id);

-- ============================================================================
-- End of schema
-- ============================================================================
