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
 * Calculate dynamic monthly rent based on phone age.
 */
function calculateRent(purchaseDate, baseMonthlyRent, asOf = new Date()) {
  const base = Number(baseMonthlyRent);
  const ageInMonths = monthsBetween(purchaseDate, asOf);
  let discountApplied = false;
  let monthlyRent = base;

  if (ageInMonths > 8) {
    monthlyRent = Math.round(base * 0.7 * 100) / 100;
    discountApplied = true;
  }

  return { monthlyRent, ageInMonths, discountApplied };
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
  calculateRent,
  computeLockInEndDate,
  postContractEligibility,
  monthsBetween,
  canPublishListing,
};
