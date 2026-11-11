# Product Requirement Specification (PRD)
## P2P Smartphone Rental & Marketplace Platform

---

### 1. Document Overview

| Field | Value |
|-------|-------|
| Product | P2P Smartphone Rental & Marketplace |
| Version | 1.1 |
| Status | Draft / For Review |
| Owner | Product & Engineering |
| Target Platform | Android (Kotlin / Jetpack Compose) + Node.js Backend |

---

### 2. Problem Statement

Users have old / unused smartphones lying idle. Meanwhile, others need a smartphone temporarily without paying full retail price. There is no trusted P2P platform that enables medium-term phone rentals with a mandatory minimum contract, KYC-verified parties, mandatory original-box verification (IMEI matching), automated rent calculation based on device age, and clear post-contract exit options (sell or return).

---

### 3. Goals & Non-Goals

**Goals**
- Enable Lenders to monetize idle smartphones via fixed-term rentals.
- Enable Renters to access smartphones on affordable monthly rent.
- Mandatory 5-month minimum lock-in to protect Lenders.
- Phone database catalog search with manual entry fallback.
- Mandatory original-box photo verification (IMEI match) before a listing can be published.
- Automated, dynamic rent pricing based on phone age (30% discount after 8 months from purchase date).
- Secure KYC (Aadhaar / Government ID) verification for both parties.
- In-app monthly payments via Razorpay / Cashfree / UPI with escrow tracking.
- Automated payment reminders and late-fee penalties.
- Post-contract options: permanent sale (ownership transfer) or phone return.

**Non-Goals (v1)**
- Short-term (< 5 month) rentals.
- International shipping / cross-border rentals.
- Phone insurance / damage claims (basic condition reporting only).
- Credit scoring / loan financing beyond monthly rent.
- iOS / Web client.

---

### 4. User Roles

| Role | Description |
|------|-------------|
| Lender | Phone owner who lists a device for rent, receives monthly rent, and decides post-contract outcome. |
| Renter | User who rents a phone, pays monthly rent, and at contract end chooses to buy or return. |
| Admin | Platform operator managing KYC approvals, box-verification audits, disputes, payouts, and platform fees. |

---

### 5. Functional Requirements

#### 5.1 Authentication & KYC

| ID | Requirement | Priority |
|----|-------------|----------|
| AUTH-01 | Email + phone-based registration with OTP verification. | P0 |
| AUTH-02 | Role selection at signup: Lender, Renter, or Both. | P0 |
| AUTH-03 | Mandatory KYC (Aadhaar / Government ID) before listing or renting. | P0 |
| AUTH-04 | KYC status: `pending`, `verified`, `rejected`. Rejected users can re-upload. | P0 |
| AUTH-05 | Secure password hashing (bcrypt) and JWT-based stateless auth. | P0 |
| AUTH-06 | Admin dashboard to approve/reject KYC documents. | P1 |

#### 5.2 Phone Catalog Search & Listing Creation (Lender Side)

| ID | Requirement | Priority |
|----|-------------|----------|
| LIST-01 | Lender can search an in-app phone database/catalog by brand/model to auto-populate specifications. | P0 |
| LIST-02 | If model not found, Lender may use manual entry form (brand, model, specs). | P0 |
| LIST-03 | Manual-entry listings are flagged `is_manual_entry = true` and may require additional Admin review. | P1 |
| LIST-04 | Lender enters purchase date, purchase price, condition grade, base monthly rent, optional buyout price. | P0 |
| LIST-05 | **Mandatory Box Verification:** Lender must upload a clear photo of the original phone box showing the IMEI. | P0 |
| LIST-06 | System validates that box photo is present before allowing listing status `active`. | P0 |
| LIST-07 | Listing status: `draft`, `pending_box_verification`, `active`, `rented`, `returned`, `sold`, `inactive`, `rejected`. | P0 |
| LIST-08 | IMEI uniqueness enforced per active/rented listing. | P0 |
| LIST-09 | Lender can edit/unlist only when no active contract exists. | P0 |

#### 5.3 Dynamic Rent Calculation

| ID | Requirement | Priority |
|----|-------------|----------|
| RENT-01 | Phone age = months elapsed from `purchase_date` to contract start date. | P0 |
| RENT-02 | If phone age > 8 months, monthly rent = base_rent × 0.70 (30% discount). Else rent = base_rent. | P0 |
| RENT-03 | Calculated rent locked at contract creation; immutable for the contract term. | P0 |
| RENT-04 | Rent calculation exposed via API for Lender preview before listing/publishing. | P1 |

#### 5.4 Rental Contract & Lock-in

| ID | Requirement | Priority |
|----|-------------|----------|
| CONT-01 | Minimum contract duration: 5 months (lock-in period). | P0 |
| CONT-02 | Lender cannot recall/terminate before lock-in end date. | P0 |
| CONT-03 | Renter pays monthly rent on fixed due date (auto-debit / manual pay). | P0 |
| CONT-04 | Contract status: `pending`, `active`, `completed`, `terminated`, `returned`, `sold`. | P0 |
| CONT-05 | Lock-in end date = contract start date + 5 months. | P0 |

#### 5.5 Payments & Escrow

| ID | Requirement | Priority |
|----|-------------|----------|
| PAY-01 | In-app payment integration (Razorpay / Cashfree / UPI). | P0 |
| PAY-02 | Monthly rent collected and held in escrow; released to Lender after settlement window (T+1). | P0 |
| PAY-03 | Automated payment reminders (D-3, D-1, due date). | P1 |
| PAY-04 | Late-fee penalty applied after grace period (e.g., +5% after 3 days overdue). | P1 |
| PAY-05 | Payment status: `pending`, `paid`, `late`, `failed`, `refunded`. | P0 |
| PAY-06 | Idempotent payment-gateway webhook handling. | P0 |

#### 5.6 Post-Contract Options (After 5 Months)

| ID | Requirement | Priority |
|----|-------------|----------|
| POST-01 | On lock-in completion, Lender dashboard shows two options: Sell to Renter OR Request phone back. | P0 |
| POST-02 | Sell: ownership transfer at agreed buyout price; Lender receives lump sum; phone marked `sold`. | P0 |
| POST-03 | Return: initiate return shipment/handover; phone marked `returned` and available for re-listing. | P0 |
| POST-04 | If Lender takes no action within X days, contract auto-converts to month-to-month until decision. | P2 |

#### 5.7 Notifications

| ID | Requirement | Priority |
|----|-------------|----------|
| NOT-01 | Push notifications for KYC status, box verification, payment due, late fee, contract expiry, post-contract options. | P0 |
| NOT-02 | In-app notification center. | P1 |

#### 5.8 Admin / Platform

| ID | Requirement | Priority |
|----|-------------|----------|
| ADM-01 | KYC approval/rejection workflow. | P0 |
| ADM-02 | Box-verification audit (approve/reject uploaded box photo). | P0 |
| ADM-03 | Dispute management (damage, non-return, non-payment). | P1 |
| ADM-04 | Platform fee configuration (% of rent). | P1 |
| ADM-05 | Payout management to Lenders. | P1 |

---

### 6. User Journey Flows

See `docs/flowcharts.mmd` for detailed Mermaid diagrams:

1. **Registration & KYC Flow**
2. **Phone Catalog Search, Manual Entry & Box Verification Flow**
3. **Rental Request, Lock-in & Monthly Payment Flow**
4. **Post-Contract Sell vs Return Flow**

---

### 7. Non-Functional Requirements

| Category | Requirement |
|----------|-------------|
| Security | KYC & box-verification data encrypted at rest; IMEI masking in logs; JWT expiry 15 min; refresh token rotation. |
| Performance | API p95 < 300ms; listing search < 200ms. |
| Reliability | 99.9% uptime; idempotent payment webhooks; immutable escrow ledger. |
| Scalability | Horizontal pod autoscaling; read replicas for listings/catalog. |
| Compliance | RBI/PPCI guidelines via Razorpay/Cashfree; data localization (India); Aadhaar masking per UIDAI. |

---

### 8. Success Metrics (KPIs)

- KYC verification rate > 85%
- Box-verification approval rate > 90%
- Monthly active renters / lenders
- Contract completion rate (5-month lock-in honored)
- On-time rent payment rate > 90%
- Post-contract sell vs return conversion
- Platform GMV per month

---

### 9. Out of Scope for MVP

- Damage / insurance claims
- Credit-based financing
- Cross-border shipping

---
