/**
 * Core business rules:
 * R1 - Box verification gate (listing cannot be active without approved box photo)
 * R2 - Dynamic rent: phone age > 8 months => base rent * 0.70 (30% discount)
 * R3 - 5-month mandatory lock-in
 */

const MS_PER_MONTH = 30 * 24 * 60 * 60 * 1000;

function monthsBetween(dateA, dateB) {
  const a = new Date(dateA);
  const b = new Date(dateB);
  return Math.floor((b - a) / MS_PER_MONTH);
}

/**
 * Tiered Base Rent Calculation by Purchase Price:
 * - ₹30,000 - ₹40,000: ₹1,500 / month
 * - ₹40,000 - ₹50,000: ₹2,000 / month
 * - ₹50,000 - ₹60,000: ₹2,500 / month
 * - < ₹30,000: ₹1,000 / month
 * - > ₹60,000: ₹3,000 / month
 */
function getTieredBaseRent(purchasePrice) {
  const price = Number(purchasePrice) || 0;
  if (price >= 30000 && price < 40000) return 1500;
  if (price >= 40000 && price < 50000) return 2000;
  if (price >= 50000 && price <= 60000) return 2500;
  if (price > 0 && price < 30000) return 1000;
  if (price > 60000) return 3000;
  return 1500;
}

/**
 * Calculate dynamic monthly rent based on phone age and purchase price tier.
 * Supports both signatures:
 *   calculateRent(purchaseDate, baseMonthlyRent, asOf)
 *   calculateRent(purchaseDate, baseMonthlyRent, purchasePrice, asOf)
 */
function calculateRent(purchaseDate, baseMonthlyRent, purchasePrice = null, asOf = new Date()) {
  let price = purchasePrice;
  let calculationDate = asOf;

  // If 3rd argument is a Date or date string, it was passed as asOf
  if (purchasePrice instanceof Date || (typeof purchasePrice === 'string' && (purchasePrice.includes('-') || purchasePrice.includes('/') || !isNaN(Date.parse(purchasePrice))))) {
    calculationDate = purchasePrice;
    price = null;
  }

  const base = baseMonthlyRent ? Number(baseMonthlyRent) : getTieredBaseRent(price);
  const ageInMonths = monthsBetween(purchaseDate, calculationDate);
  let discountApplied = false;
  let monthlyRent = base;

  if (ageInMonths > 8) {
    monthlyRent = Math.round(base * 0.7 * 100) / 100;
    discountApplied = true;
  }

  return { monthlyRent, ageInMonths, discountApplied, baseMonthlyRent: base, tieredBaseRent: getTieredBaseRent(price) };
}

/**
 * Compute lock-in end date = start date + 5 months.
 */
function computeLockInEndDate(startDate) {
  const d = new Date(startDate);
  d.setMonth(d.getMonth() + 5);
  return d;
}

/**
 * Eligibility for post-contract actions.
 */
function postContractEligibility(lockInEndDate) {
  const now = new Date();
  const lockIn = new Date(lockInEndDate);
  const lockInElapsed = now >= lockIn;
  const remainingMonths = lockInElapsed ? 0 : Math.max(0, monthsBetween(now, lockIn));
  return {
    lockInElapsed,
    canLenderRecall: lockInElapsed,
    canLenderSell: lockInElapsed,
    remainingMonths,
  };
}

/**
 * Calculate dynamic Buyout/Sell Price after 5-month lock-in:
 * - Age <= 6 months: 70% of original invoice price
 * - Age > 6 months & <= 9 months: 60% of original invoice price
 * - Age > 9 months: Ineligible (App will not accept or buy phones older than 9 months)
 */
function calculateBuyoutPrice(purchasePrice, purchaseDate, asOf = new Date()) {
  const price = Number(purchasePrice) || 0;
  const ageInMonths = monthsBetween(purchaseDate, asOf);

  if (ageInMonths > 9) {
    return {
      eligible: false,
      buyoutPrice: 0,
      percent: 0,
      ageInMonths,
      maxAllowedMonths: 9,
      reason: `Device is ${ageInMonths} months old. PhoneRent does not buy or accept smartphones older than 9 months.`,
    };
  }

  const percent = ageInMonths <= 6 ? 0.70 : 0.60;
  const buyoutPrice = Math.round(price * percent * 100) / 100;

  return {
    eligible: true,
    buyoutPrice,
    percent: Math.round(percent * 100),
    ageInMonths,
    reason: null,
  };
}

/**
 * Validate device age eligibility.
 * PhoneRent accepts smartphones purchased within the last 6 months only.
 */
function isDeviceEligibleByAge(purchaseDate, asOf = new Date()) {
  const ageInMonths = monthsBetween(purchaseDate, asOf);
  const eligible = ageInMonths <= 6;
  return {
    eligible,
    ageInMonths,
    maxAllowedMonths: 6,
    reason: !eligible ? `Device is ${ageInMonths} months old. PhoneRent accepts smartphones purchased within the last 6 months only.` : null,
  };
}

/**
 * Validate that a listing can be published to active.
 * Requires box verification approved.
 */
function canPublishListing(listing) {
  const reasons = [];
  if (!listing.box_photo_url) reasons.push('Box photo is required');
  if (listing.box_verification_status !== 'approved') {
    reasons.push('Box verification must be approved by admin');
  }
  if (listing.status !== 'draft' && listing.status !== 'pending_box_verification' && listing.status !== 'rejected') {
    reasons.push('Listing must be in draft/pending/rejected state to publish');
  }
  return { allowed: reasons.length === 0, reasons };
}

module.exports = {
  getTieredBaseRent,
  calculateRent,
  calculateBuyoutPrice,
  computeLockInEndDate,
  postContractEligibility,
  monthsBetween,
  isDeviceEligibleByAge,
  canPublishListing,
};
