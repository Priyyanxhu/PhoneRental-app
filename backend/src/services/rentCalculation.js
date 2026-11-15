/**
 * Core business rules:
 * R1 - Box verification gate (listing cannot be active without approved box photo)
 * R2 - Dynamic rent: phone age > 8 months => base rent * 0.70 (30% discount)
 * R3 - Lock-in term: minimum 5 months (default), configurable up to 24 months
 */

const MS_PER_MONTH = 30 * 24 * 60 * 60 * 1000;

function monthsBetween(dateA, dateB) {
  const a = new Date(dateA);
  const b = new Date(dateB);
  return Math.floor((b - a) / MS_PER_MONTH);
}

/**
 * Tiered Base Rent Calculation by Purchase Price with RAM & Storage Variant Bonus:
 * - ₹30,000 - ₹40,000: ₹1,500 base / month
 * - ₹40,000 - ₹50,000: ₹2,000 base / month
 * - ₹50,000 - ₹60,000: ₹2,500 base / month
 * - < ₹30,000: ₹1,000 base / month
 * - > ₹60,000: ₹3,000 base / month
 *
 * RAM Upgrade Bonus: 12GB (+₹150), 16GB/24GB (+₹300)
 * Storage Upgrade Bonus: 256GB (+₹200), 512GB (+₹450), 1TB (+₹750)
 */
function getRamBonus(ram) {
  if (!ram) return 0;
  const r = String(ram).toUpperCase();
  if (r.includes('16GB') || r.includes('16 GB') || r.includes('24GB') || r.includes('24 GB')) return 300;
  if (r.includes('12GB') || r.includes('12 GB')) return 150;
  return 0;
}

function getStorageBonus(storage) {
  if (!storage) return 0;
  const s = String(storage).toUpperCase();
  if (s.includes('1TB') || s.includes('1 TB')) return 750;
  if (s.includes('512GB') || s.includes('512 GB')) return 450;
  if (s.includes('256GB') || s.includes('256 GB')) return 200;
  return 0;
}

function getTieredBaseRent(purchasePrice, ram = null, storage = null) {
  const price = Number(purchasePrice) || 0;
  let baseTier = 1500;
  if (price >= 30000 && price < 40000) baseTier = 1500;
  else if (price >= 40000 && price < 50000) baseTier = 2000;
  else if (price >= 50000 && price <= 60000) baseTier = 2500;
  else if (price > 0 && price < 30000) baseTier = 1000;
  else if (price > 60000) baseTier = 3000;

  const ramBonus = getRamBonus(ram);
  const storageBonus = getStorageBonus(storage);

  return baseTier + ramBonus + storageBonus;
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
 * Compute lock-in end date = start date + months (minimum 5).
 */
function computeLockInEndDate(startDate, months = 5) {
  const term = Number(months);
  const termMonths = Number.isFinite(term) ? Math.min(24, Math.max(5, Math.round(term))) : 5;
  const d = new Date(startDate);
  d.setMonth(d.getMonth() + termMonths);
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
