# PhoneRent Web Admin Portal

Full-featured, production-ready Web Admin Portal for the **P2P Smartphone Rental & Marketplace Platform**.

Built with **React 19**, **TypeScript**, **Vite**, **Tailwind CSS**, and **Lucide Icons**.

---

## 🚀 Quick Start

### 1. Start the Backend API
```bash
cd backend
npm install
npm start
# Server listens on http://localhost:4000
```

### 2. Start the Web Admin Panel
```bash
cd admin-web
npm install
npm run dev
# Vite runs on http://localhost:5173
```

### 3. Production Build
```bash
cd admin-web
npm run build
```

---

## 🔑 Default Administrator Credentials

| Field | Value |
|---|---|
| **Email** | `admin@phonerent.app` |
| **Password** | `admin123` |
| **Role** | `Super Administrator` |

*(A one-click "Reset to demo admin" button is also provided on the sign-in page).*

---

## 📱 Modules & Features

### 1. Executive Overview (`/dashboard`)
- Real-time KPIs: Registered Users, Active Rented Phones, Available Listings, GMV, Outstanding Dues.
- Action Alert Banners: Instant counts and quick-links for Box Audits, KYC submissions, and Customer Disputes.
- 30-Day Revenue and Collections Line Chart (`Recharts`).
- Device Brand Distribution Donut Chart.
- Live Operations Ledger with recent rentals, handovers, and transactions.

### 2. Box Quality Audits (`/listings/approvals`)
- **P0 PRD Requirement**: Mandatory original phone box IMEI photo verification before marketplace activation.
- Master-detail split-screen inspection workstation.
- High-resolution box photo viewer with zoom modal.
- Comparison checklist: Declared IMEI vs label on outer box, model match, condition grading.
- Lender payout destination preview (linked UPI / Bank account).
- Actions:
  - **Approve & Release Payout**: Activates listing and schedules 1st month rent payout.
  - **Request Re-upload**: Prompt lender with reasons (illegible label, wrong box).
  - **Reject & Return Courier**: Dispatches reverse pickup shipment via integrated logistics to send device back to lender.

### 3. All Listings & Device Inventory (`/listings`)
- Complete directory across all statuses: `active`, `pending_box_verification`, `rented`, `draft`, `returned`, `sold`, `rejected`, `inactive`.
- Search by IMEI, serial number, brand, model, lender, or city.
- Filters by Status, Brand, and Condition Grade.
- Inspection modal: Full photo gallery, box photo, specifications, battery health %, purchase price, dynamic 30% age discount calculation (>8 months).
- Moderation actions: Activate, Pause/Deactivate, or Reject.
- Export inventory to CSV.

### 4. Master Device Catalog (`/catalog`)
- Central smartphone catalog used by lenders when listing devices.
- Filter by Category: `Flagship`, `Mid-Range`, `Budget`.
- Daily and monthly guidance rent calculations.
- Hardware specifications summary (RAM, Storage, Battery, Display, Camera).
- Add new phone model modal with form validation.
- Edit existing phone models and toggle active/published status.

### 5. Rental Contracts & Lifecycle (`/contracts`)
- Full rental contract lifecycle tracker.
- **5-Month Lock-in Period Progress Bar**: Visual progress indicator showing lock-in status and unlock date (PRD CONT-01).
- Handover Checkout OTP verification desk (`/api/v1/contracts/:id/checkout`).
- Return Check-in OTP verification desk (`/api/v1/contracts/:id/checkin`).
- Return Condition Inspection form with wear-and-tear grading and penalty assessment.
- Installment schedule ledger showing paid, pending, and overdue amounts.

### 6. Logistics & Courier Tracking (`/logistics`)
- Live **Shiprocket / Delhivery AWB Tracking Console**:
  - Track any courier Waybill (e.g. `SRK928471924`).
  - Vertical milestone progress timeline.
  - Delivery rider name and phone contact.
- **Pincode Serviceability Tool**:
  - Test any 6-digit Indian PIN code for express doorstep delivery and insurance coverage.
- **Dispatch Shipment Order Modal**:
  - Generate outbound delivery handovers or reverse return pickups.
- Recent shipments directory with parcel tags (`PR-PKT-...`) and waybill numbers.

### 7. Financial Ledger & Escrow (`/finance`)
- Master summary: GMV, Platform Fees (10%), Escrow Custody, Disbursed Payouts, Overdue Rent.
- **Tab 1: Transactions Ledger**:
  - Search and filter by status (`paid`, `pending`, `late`, `failed`).
  - Late fee penalty calculations.
  - Export transactions to CSV.
- **Tab 2: Lender Payouts**:
  - Disbursement requests from quality audits and rent earnings.
  - One-click "Disburse Payout" modal with automated UTR reference generation.
- **Tab 3: Escrow & Custody Breakdown**:
  - Refundable security deposits and platform revenue accounting.

### 8. Customer Disputes & Claims Desk (`/disputes`)
- Damage and delivery dispute resolution desk.
- Photo evidence gallery with full view lightbox.
- Complainant vs Respondent contact cards.
- Adjudication form: Uphold claim (resolve & settle) or Dismiss claim (reject) with official settlement notes.

### 9. User Management & KYC Compliance (`/users`)
- Complete user directory (Lenders, Renters, Admins).
- Aadhaar / Government ID document and selfie inspection viewer.
- KYC Approval and Rejection workflows.
- Financial activity summaries per user (rent received, rent paid, rent due).
- Export users to CSV.

### 10. Platform Settings & Rules (`/settings`)
- Mandatory Lock-in duration configuration (default: 5 months).
- Dynamic Age Discount threshold (default: 8 months) and rate (default: 30%).
- Late payment fee per day (default: ₹50).
- Platform commission rate (default: 10%).
- Quality audit warehouse address and PIN code.
- Live system health and database status monitors.

### 11. Administrator Profile & Security (`/profile`)
- Desktop admin credentials and session management.
- Admin capabilities matrix (KYC, audits, payouts, disputes).
- Password change and security credentials form.
