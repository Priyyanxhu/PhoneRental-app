const test = require('node:test');
const assert = require('node:assert/strict');

// 1. Currency Formatters (mirroring admin-web/src/pages/DashboardPage.tsx & FinancePage.tsx)
function inr(value) {
  return '₹' + Number(value || 0).toLocaleString('en-IN', { maximumFractionDigits: 0 });
}

function compactInr(value) {
  const num = Number(value || 0);
  if (num >= 10000000) return `₹${(num / 10000000).toFixed(2)} Cr`;
  if (num >= 100000) return `₹${(num / 100000).toFixed(2)} L`;
  if (num >= 1000) return `₹${(num / 1000).toFixed(1)}k`;
  return `₹${Math.round(num)}`;
}

// 2. PRD RENT-01 & RENT-02: Dynamic Age Discount Calculator (>8 months -> 30% discount)
function calculateRentalPrice(baseMonthlyRent, purchaseDateStr, contractStartDateStr = new Date().toISOString()) {
  const purchase = new Date(purchaseDateStr);
  const start = new Date(contractStartDateStr);
  const elapsedMonths = (start.getFullYear() - purchase.getFullYear()) * 12 + (start.getMonth() - purchase.getMonth());
  const isDiscounted = elapsedMonths > 8;
  const effectiveRent = isDiscounted ? Math.round(baseMonthlyRent * 0.70) : Math.round(baseMonthlyRent);
  return {
    elapsedMonths,
    isDiscounted,
    discountPercent: isDiscounted ? 30 : 0,
    baseMonthlyRent,
    effectiveRent,
    discountAmount: baseMonthlyRent - effectiveRent,
  };
}

// 3. PRD CONT-01 & CONT-05: 5-Month Lock-in Period Calculator
function calculate5MonthLockin(startDateStr, currentDateStr = new Date().toISOString()) {
  const start = new Date(startDateStr);
  const current = new Date(currentDateStr);
  const lockInEnd = new Date(start);
  lockInEnd.setMonth(lockInEnd.getMonth() + 5);

  const totalLockInMs = lockInEnd.getTime() - start.getTime();
  const elapsedMs = Math.max(0, current.getTime() - start.getTime());
  const progressRatio = Math.min(1, elapsedMs / totalLockInMs);
  const progressPercent = Math.round(progressRatio * 100);
  const isLockedIn = current < lockInEnd;
  const daysRemaining = isLockedIn ? Math.ceil((lockInEnd.getTime() - current.getTime()) / (1000 * 60 * 60 * 24)) : 0;

  return {
    startDate: start.toISOString().split('T')[0],
    lockInEndDate: lockInEnd.toISOString().split('T')[0],
    isLockedIn,
    progressPercent,
    daysRemaining,
    canEarlyTerminate: !isLockedIn,
  };
}

// 4. PRD PAY-04: Late Payment Fee Calculator (Default ₹50/day after grace period)
function calculateLateFee(dueDateStr, paymentDateStr, feePerDay = 50, graceDays = 0) {
  const due = new Date(dueDateStr);
  const pay = new Date(paymentDateStr);
  const diffMs = pay.getTime() - due.getTime();
  const rawDaysLate = Math.floor(diffMs / (1000 * 60 * 60 * 24));
  const effectiveDaysLate = Math.max(0, rawDaysLate - graceDays);
  const totalLateFee = effectiveDaysLate * feePerDay;
  return {
    rawDaysLate,
    effectiveDaysLate,
    feePerDay,
    totalLateFee,
    isOverdue: effectiveDaysLate > 0,
  };
}

// 5. PRD ADM-04: Platform Commission Split (10% platform, 90% lender)
function calculateCommissionSplit(rentAmount, commissionPercent = 10) {
  const amount = Number(rentAmount || 0);
  const platformFee = Math.round((amount * commissionPercent) / 100);
  const lenderPayout = amount - platformFee;
  return {
    grossRent: amount,
    commissionPercent,
    platformFee,
    lenderPayout,
  };
}

// 6. Indian PIN Code Validator
function isValidIndianPincode(pincode) {
  if (typeof pincode !== 'string' && typeof pincode !== 'number') return false;
  const pin = String(pincode).trim();
  return /^[1-9][0-9]{5}$/.test(pin);
}

// 7. IMEI 15-Digit Luhn Validator
function isValidImei(imei) {
  if (typeof imei !== 'string' && typeof imei !== 'number') return false;
  const s = String(imei).trim();
  if (!/^\d{15}$/.test(s)) return false;

  let sum = 0;
  for (let i = 0; i < 15; i++) {
    let digit = parseInt(s[i], 10);
    if (i % 2 === 1) {
      digit *= 2;
      if (digit > 9) digit -= 9;
    }
    sum += digit;
  }
  return sum % 10 === 0;
}

// 8. RBAC Capability Checker (mirroring admin-web/src/contexts/AuthContext.tsx)
const ROLE_PERMISSIONS = {
  super_admin: ['*'],
  operations_admin: ['dashboard', 'audits', 'inventory', 'catalog', 'logistics', 'contracts'],
  finance_admin: ['dashboard', 'finance', 'contracts', 'payouts'],
  support_admin: ['dashboard', 'users_kyc', 'disputes', 'support', 'complaints', 'reviews'],
};

function hasRbacPermission(userRole, permission) {
  if (!userRole) return false;
  const perms = ROLE_PERMISSIONS[userRole] || [];
  if (perms.includes('*')) return true;
  return perms.includes(permission);
}

// UNIT TESTS
test('UNIT SUITE: Utility Functions, Financial Models & Validators', async (t) => {
  await t.test('Unit 1: Currency formatters inr() and compactInr()', () => {
    assert.equal(inr(1500), '₹1,500');
    assert.equal(inr(0), '₹0');
    assert.equal(inr(null), '₹0');
    assert.equal(inr(49999), '₹49,999');

    assert.equal(compactInr(500), '₹500');
    assert.equal(compactInr(4500), '₹4.5k');
    assert.equal(compactInr(250000), '₹2.50 L');
    assert.equal(compactInr(15000000), '₹1.50 Cr');
  });

  await t.test('Unit 2: Dynamic Age Discount (RENT-01, RENT-02)', () => {
    // Phone purchased 4 months ago (<= 8 months): No discount
    const newPhone = calculateRentalPrice(3000, '2026-07-01', '2026-11-01');
    assert.equal(newPhone.elapsedMonths, 4);
    assert.equal(newPhone.isDiscounted, false);
    assert.equal(newPhone.effectiveRent, 3000);
    assert.equal(newPhone.discountPercent, 0);

    // Phone purchased 9 months ago (> 8 months): 30% discount applies
    const agedPhone = calculateRentalPrice(3000, '2026-02-01', '2026-11-01');
    assert.equal(agedPhone.elapsedMonths, 9);
    assert.equal(agedPhone.isDiscounted, true);
    assert.equal(agedPhone.effectiveRent, 2100); // 3000 * 0.70 = 2100
    assert.equal(agedPhone.discountPercent, 30);
    assert.equal(agedPhone.discountAmount, 900);

    // Phone purchased exactly 8 months ago (threshold edge): No discount
    const exactThreshold = calculateRentalPrice(4000, '2026-03-01', '2026-11-01');
    assert.equal(exactThreshold.elapsedMonths, 8);
    assert.equal(exactThreshold.isDiscounted, false);
    assert.equal(exactThreshold.effectiveRent, 4000);
  });

  await t.test('Unit 3: 5-Month Lock-in Period Calculation (CONT-01, CONT-05)', () => {
    // Start date 2026-06-01 -> Lock-in ends 2026-11-01
    const completedContract = calculate5MonthLockin('2026-06-01', '2026-11-20');
    assert.equal(completedContract.lockInEndDate, '2026-11-01');
    assert.equal(completedContract.isLockedIn, false);
    assert.equal(completedContract.progressPercent, 100);
    assert.equal(completedContract.canEarlyTerminate, true);

    // Active contract halfway through 5 months
    const midContract = calculate5MonthLockin('2026-10-01', '2026-11-01');
    assert.equal(midContract.isLockedIn, true);
    assert.ok(midContract.progressPercent > 0 && midContract.progressPercent < 100);
    assert.equal(midContract.canEarlyTerminate, false);
    assert.ok(midContract.daysRemaining > 0);
  });

  await t.test('Unit 4: Late Payment Fee Calculation (PAY-04)', () => {
    // 0 days late
    const onTime = calculateLateFee('2026-11-10', '2026-11-10', 50);
    assert.equal(onTime.totalLateFee, 0);
    assert.equal(onTime.isOverdue, false);

    // 5 days late at ₹50/day
    const late5Days = calculateLateFee('2026-11-05', '2026-11-10', 50);
    assert.equal(late5Days.rawDaysLate, 5);
    assert.equal(late5Days.totalLateFee, 250);
    assert.equal(late5Days.isOverdue, true);

    // 5 days late with 2-day grace period = 3 billable days
    const withGrace = calculateLateFee('2026-11-05', '2026-11-10', 50, 2);
    assert.equal(withGrace.effectiveDaysLate, 3);
    assert.equal(withGrace.totalLateFee, 150);
  });

  await t.test('Unit 5: Platform Commission Split (ADM-04)', () => {
    const split = calculateCommissionSplit(4500, 10);
    assert.equal(split.grossRent, 4500);
    assert.equal(split.platformFee, 450); // 10%
    assert.equal(split.lenderPayout, 4050); // 90%
    assert.equal(split.platformFee + split.lenderPayout, 4500);
  });

  await t.test('Unit 6: Indian PIN Code Format Validation', () => {
    assert.equal(isValidIndianPincode('400051'), true); // Mumbai BKC
    assert.equal(isValidIndianPincode('110001'), true); // New Delhi
    assert.equal(isValidIndianPincode('560001'), true); // Bengaluru
    assert.equal(isValidIndianPincode('012345'), false); // Cannot start with 0
    assert.equal(isValidIndianPincode('40005'), false); // 5 digits
    assert.equal(isValidIndianPincode('4000511'), false); // 7 digits
    assert.equal(isValidIndianPincode('40005A'), false); // Non-digit
    assert.equal(isValidIndianPincode(null), false);
  });

  await t.test('Unit 7: IMEI 15-Digit Luhn Validation', () => {
    // Valid IMEI examples (calculated with Luhn checksum)
    assert.equal(isValidImei('358921098472918'), true);
    assert.equal(isValidImei('490154203237518'), true);

    // Invalid IMEI examples
    assert.equal(isValidImei('12345'), false); // Too short
    assert.equal(isValidImei('358921098472911'), false); // Bad checksum
    assert.equal(isValidImei('35892109847291A'), false); // Contains letter
  });

  await t.test('Unit 8: RBAC Permissions Policy Matrix', () => {
    // Super Admin has all access
    assert.equal(hasRbacPermission('super_admin', 'audits'), true);
    assert.equal(hasRbacPermission('super_admin', 'finance'), true);
    assert.equal(hasRbacPermission('super_admin', 'roles_management'), true);

    // Operations Admin
    assert.equal(hasRbacPermission('operations_admin', 'audits'), true);
    assert.equal(hasRbacPermission('operations_admin', 'inventory'), true);
    assert.equal(hasRbacPermission('operations_admin', 'finance'), false); // Restricted

    // Finance Admin
    assert.equal(hasRbacPermission('finance_admin', 'finance'), true);
    assert.equal(hasRbacPermission('finance_admin', 'payouts'), true);
    assert.equal(hasRbacPermission('finance_admin', 'audits'), false); // Restricted

    // Support Admin
    assert.equal(hasRbacPermission('support_admin', 'users_kyc'), true);
    assert.equal(hasRbacPermission('support_admin', 'disputes'), true);
    assert.equal(hasRbacPermission('support_admin', 'inventory'), false); // Restricted
  });
});
