# Functional Architecture
## P2P Smartphone Rental & Marketplace Platform

---

## 1. Recommended Tech Stack

### Mobile Client (Android)

| Layer | Technology | Rationale |
|-------|------------|-----------|
| Language | Kotlin | First-class Android, null safety, coroutines |
| UI | Jetpack Compose + Material 3 | Modern declarative UI, faster iteration |
| Navigation | Compose Navigation + Deep Links | Type-safe navigation |
| Networking | Retrofit + OkHttp + Kotlin Coroutines + Moshi | Typed API client, JSON serialization |
| Local DB | Room | Offline cache, scheduled payments, draft listings |
| DI | Hilt | Dependency injection |
| Images | Coil | Compose-native image loading |
| Payments | Razorpay / Cashfree Android SDK + UPI intent | In-app checkout |
| Push | Firebase Cloud Messaging (FCM) | Payment reminders, contract expiry alerts |
| State | StateFlow / ViewModel + Compose state | Unidirectional data flow |
| Camera | CameraX | Box photo capture for verification |

### Backend (Node.js)

| Layer | Technology | Rationale |
|-------|------------|-----------|
| Runtime | Node.js LTS | Fast I/O, rich npm ecosystem |
| Framework | Express.js (TypeScript/JavaScript) | Minimal, mature middleware ecosystem |
| Language | JavaScript (ESM/CommonJS) | Rapid development, easy hiring |
| Database | PostgreSQL (ACID for escrow/transactions) | Financial integrity for rent/escrow |
| ODM/ORM | `pg` (raw/query builder) or Prisma | Type-safe DB access |
| Cache / Queue | Redis + BullMQ | Scheduled rent collection, reminders, late fees |
| File Storage | AWS S3 / CloudFront (presigned URLs) | Listing photos, KYC docs, box photos |
| Payments | Razorpay / Cashfree API + webhooks | UPI, cards, net banking, wallets |
| Auth | JWT (access) + Refresh tokens (Redis blocklist) | Stateless auth |
| Logging | Winston + structured JSON | Observability |
| Container | Docker + Docker Compose | Local dev, consistent builds |
| CI/CD | GitHub Actions | Build, test, deploy |

### Infrastructure

- Compute: AWS EC2 / ECS / EKS or Docker-compatible VPS
- DB: Amazon RDS PostgreSQL (Multi-AZ)
- Cache: Amazon ElastiCache Redis
- Object Storage: Amazon S3
- Domain + DNS: Route 53
- Monitoring: CloudWatch + Sentry (error tracking)

---

## 2. High-Level Architecture Diagram (text)

```
[ Android Client (Compose) ]
        | HTTPS / REST
        v
[ API Gateway / Load Balancer ]
        |
        v
[ Express.js API Server (stateless, autoscaled) ]
        |
   +----+----+----+----+
   |    |    |    |    |
   v    v    v    v    v
[Auth] [Catalog] [Listings] [Contracts] [Payments] [Notifications]
   |    |    |    |    |     |
   v    v    v    v    v     v
[PostgreSQL (ACID)]  [Redis (Cache + BullMQ)]  [S3 (Files)]
        |
        v
[ Payment Gateway (Razorpay/Cashfree) ]  <==>  [Webhooks]
```

---

## 3. Core Domain Entities & Relationships

```
User (1)  —<  Listing (many)        (Lender owns many phones)
User (1)  —<  Contract (many)       (Renter has many rentals)
User (1)  —<  Transaction (many)    (Payments per user)
PhoneModel (1) —< Listing (many)    (Catalog model used by listings)
Listing (1) —< Contract (many)      (A phone can have sequential contracts)
Contract (1) —< Transaction (many)  (Monthly installments per contract)
Contract (1) —< Escrow (1)          (Escrow per active contract)
```

---

## 4. Business Logic Rules (Implemented in Backend)

### Rule R1 — Box Verification Gate
A listing cannot transition to `active` unless:
- `box_photo_url` is present
- `box_verified = true` (Admin or system-verified IMEI match on box photo)
- `box_verified_at` is set

### Rule R2 — Dynamic Rent (8-month age discount)
```
age_in_months = floor((contract_start_date - purchase_date) / 30 days)
monthly_rent = base_monthly_rent
IF age_in_months > 8 THEN
    monthly_rent = base_monthly_rent * 0.70
END IF
```
Locked at contract creation.

### Rule R3 — 5-Month Lock-in
```
lock_in_end_date = contract_start_date + 5 months
```
Lender recall/sell endpoints return 409 if lock-in not elapsed.

### Rule R4 — Monthly Payment & Late Fee
- Due date = same day-of-month as contract start (recurring).
- Cron job daily: reminders at D-3, D-1, D0. After 3-day grace, mark `late` and apply `late_fee = rent * 0.05`.

### Rule R5 — Post-Contract Options
When `now >= lock_in_end_date` AND status = `active`:
- Lender may `sell` → transfer ownership, status `sold`, lump-sum payout.
- Lender may `return` → initiate return, status `returned`.

### Rule R6 — Escrow
- Renter payment → held in `escrow`.
- Released to Lender after settlement (T+1) via payout job.
- On dispute, funds held until Admin resolution.

---

## 5. API Design (REST)

Base path: `/api/v1`

| Method | Endpoint | Description | Auth |
|--------|----------|-------------|------|
| `POST` | `/auth/register` | Register user (role, OTP) | Public |
| `POST` | `/auth/login` | Login, return JWT + refresh | Public |
| `POST` | `/auth/kyc/upload` | Upload Aadhaar/ID + selfie | User |
| `GET` | `/auth/kyc/status` | KYC status | User |
| `GET` | `/catalog/phones` | Search phone database catalog | Public |
| `GET` | `/catalog/phones/:id` | Catalog model detail | Public |
| `POST` | `/listings` | Create phone listing (draft) | Lender |
| `GET` | `/listings` | List/search available phones | Public |
| `GET` | `/listings/:id` | Listing detail | Public |
| `PUT` | `/listings/:id` | Update listing (no active contract) | Lender |
| `POST` | `/listings/:id/box-verification` | Upload box photo for verification | Lender |
| `POST` | `/admin/listings/:id/box-verification` | Approve/reject box verification | Admin |
| `DELETE` | `/listings/:id` | Deactivate listing | Lender |
| `POST` | `/rentals/calculate-rent` | Preview dynamic rent | Lender |
| `POST` | `/contracts` | Request rental (create contract pending) | Renter |
| `POST` | `/contracts/:id/accept` | Lender accepts rental request | Lender |
| `GET` | `/contracts` | My contracts (lender/renter) | User |
| `GET` | `/contracts/:id` | Contract detail | Parties |
| `GET` | `/contracts/:id/eligibility` | Lock-in + post-contract options | Parties |
| `POST` | `/contracts/:id/sell` | Sell phone to renter (post-lock-in) | Lender |
| `POST` | `/contracts/:id/return` | Request phone back (post-lock-in) | Lender |
| `POST` | `/payments/initiate` | Create payment order (gateway) | Renter |
| `POST` | `/payments/webhook` | Gateway webhook (idempotent) | Public (signed) |
| `GET` | `/payments` | My payments / schedule | User |
| `GET` | `/admin/kyc` | KYC queue | Admin |
| `POST` | `/admin/kyc/:id/approve\|reject` | KYC action | Admin |

---

## 6. Security & Compliance

- **KYC & box data**: Encrypted at rest (AES-256); access restricted to Admin + compliance service.
- **Payment**: Never store raw card details; rely on Razorpay/Cashfree tokens (PCI DSS via gateway).
- **Auth**: Short-lived JWT (15 min), refresh token rotation, Redis blocklist on logout.
- **Webhooks**: Verify Razorpay/Cashfree signature before processing.
- **Idempotency**: Idempotency-key header on payment initiation.
- **Data localization**: PostgreSQL hosted in India region.

---

## 7. Scheduled Jobs (BullMQ / Redis)

| Job | Cron | Purpose |
|-----|------|---------|
| `rent-collection` | Daily 00:00 | Detect due installments, create pending transactions |
| `payment-reminder` | Daily 09:00 | Push D-3, D-1, D0 reminders |
| `late-fee` | Daily 00:00 | Apply late fees after grace period |
| `escrow-release` | Daily 02:00 | Release settled escrow to Lenders |
| `contract-expiry-check` | Daily 00:00 | Flag contracts reaching lock-in end; notify Lender |

---

## 8. Failure Handling & Edge Cases

| Scenario | Handling |
|----------|----------|
| Payment fails on due date | Mark `failed`, retry via gateway, send reminder, apply late fee after grace |
| Renter doesn't return after lock-in | Contract auto month-to-month; Admin dispute; late fees; legal notice |
| Phone damaged at return | Condition report + photos at handover; Admin dispute; security deposit deduction |
| Box photo missing / IMEI mismatch | Listing stays `pending_box_verification`; cannot be rented |
| Lender unresponsive post-lock-in | Auto-convert to month-to-month after 14 days; notify both parties |
| Gateway webhook duplicate | Idempotency key prevents double-processing |
| KYC rejected | User re-uploads; cannot list/rent until verified |

---

## 9. Deployment & CI/CD

1. `git push` → GitHub Actions (lint, unit tests, build Docker image)
2. Push image to ECR / Docker Hub
3. Deploy to ECS/EKS or VPS via rolling update
4. Run migrations
5. Health check: `GET /health` (DB + Redis connectivity)

---

## 10. Data Flow Summary (Rent Payment)

1. Renter opens contract detail → sees due amount + due date.
2. Calls `POST /payments/initiate` → backend creates Razorpay order, returns `order_id`.
3. Android SDK opens checkout → payment → gateway redirects/webhooks.
4. `POST /payments/webhook` verifies signature → marks transaction `paid` → credits escrow.
5. Escrow release job → transfers to Lender (minus platform fee).
6. If unpaid → reminder job → late fee job.

---
