const { pool } = require('../config/db');
const logger = require('../config/logger');

async function notify(userId, title, body, type = 'system') {
  try {
    const { rows } = await pool.query(
      `INSERT INTO notifications (user_id, title, body, type) VALUES ($1, $2, $3, $4) RETURNING *`,
      [userId, title, body, type]
    );
    return rows[0];
  } catch (err) {
    logger.warn(`Notification save failed: ${err.message}`);
    return { user_id: userId, title, body, type, created_at: new Date().toISOString() };
  }
}

const templates = {
  // Category 1: Payments & Financials
  paymentReminder: (amount, dueDate) => ({
    title: 'Rent Payment Reminder ⏰',
    body: `Your monthly rent of ₹${amount} is due on ${dueDate}. Pay now to avoid late fees.`,
    type: 'payment',
  }),
  paymentSuccessRenter: (amount, orderId) => ({
    title: 'Rent Payment Successful! ✅',
    body: `Payment Received! Your rent payment of ₹${amount} was successful. Order #${orderId}.`,
    type: 'payment',
  }),
  rentPayoutCredited: (amount, upiOrBank) => ({
    title: 'Rent Payout Credited! 💸',
    body: `Rent Credited! 🎉 ₹${amount} has been transferred to your linked account (${upiOrBank}).`,
    type: 'payout',
  }),
  lateFeeApplied: (amount) => ({
    title: 'Late Fee Applied 🚨',
    body: `A late fee of ₹${amount} was applied because your rent is overdue. Please clear your dues immediately.`,
    type: 'payment',
  }),

  // Category 2: Phone Listing & Quality Inspection Audits
  boxPhotoSubmitted: (parcelTag) => ({
    title: 'Box Audit Submitted 📦',
    body: `Your delivery packet (${parcelTag}) photo has been submitted and is under admin quality audit.`,
    type: 'listing',
  }),
  phoneInspectionApproved: (brand, model, rentAmount) => ({
    title: 'Phone Inspection Approved! 🎉',
    body: `Your ${brand} ${model} passed quality inspection! 1st month rent payout of ₹${rentAmount} has been initiated to your account.`,
    type: 'payout',
  }),
  phoneInspectionRejected: (brand, model, reason, awb) => ({
    title: 'Phone Inspection Rejected ❌',
    body: `Your ${brand} ${model} inspection failed (${reason}). Shiprocket return shipping booked (AWB: ${awb}).`,
    type: 'listing',
  }),
  contractRequested: (brand, model) => ({
    title: 'New Rental Request',
    body: `A verified renter requested your ${brand} ${model}. Review and accept to activate the rental.`,
    type: 'rental',
  }),
  rentalOrderPlaced: (brand, model, imei, lenderName, lenderUpi, renterName, awb, direction) => ({
    title: 'New Rental Order Placed',
    body: `A rental delivery was placed for ${brand} ${model} (IMEI ${imei}). Direction: ${
      direction === 'reverse_pickup' ? 'reverse pickup from owner' : 'forward delivery to renter'
    }. AWB: ${awb || 'pending'}. Lender: ${lenderName} (UPI ${lenderUpi || 'n/a'}). Renter: ${renterName}. Review the device from the admin panel and approve or reject.`,
    type: 'rental',
  }),
  contractAccepted: (brand, model) => ({
    title: 'Rental Request Accepted 🤝',
    body: `Your rental for ${brand} ${model} was accepted by the lender! Track your doorstep delivery.`,
    type: 'rental',
  }),
  checkoutComplete: (brand, model) => ({
    title: 'Device Checked Out 📱',
    body: `The ${brand} ${model} has been checked out. Return it on or before the contract end date.`,
    type: 'rental',
  }),
  checkinComplete: (brand, model) => ({
    title: 'Device Checked In 📲',
    body: `The ${brand} ${model} has been checked back in. Thanks for completing the rental.`,
    type: 'rental',
  }),

  // Category 3: Shipping & Logistics (Shiprocket)
  shipmentDispatched: (awb, carrier) => ({
    title: 'Shipment Dispatched 🚛',
    body: `On its way! Your smartphone package (AWB: ${awb}) has been dispatched via ${carrier}.`,
    type: 'logistics',
  }),
  outForDelivery: (riderName, otp) => ({
    title: 'Out for Doorstep Handover 🛵',
    body: `Out for Delivery! Courier rider ${riderName} is on his way. Handover Delivery OTP: ${otp}.`,
    type: 'logistics',
  }),
  reversePickupScheduled: (awb) => ({
    title: 'Reverse Return Pickup Scheduled 🔄',
    body: `Shiprocket reverse pickup courier has been booked for your smartphone return (AWB: ${awb}).`,
    type: 'logistics',
  }),
  deviceReturnedToLender: (brand, model) => ({
    title: 'Device Return Complete 📦',
    body: `Your ${brand} ${model} has been delivered back to your doorstep. Inspection closed.`,
    type: 'rental',
  }),

  // Category 4: 5-Month Minimum Lock-In & Tenure
  lockInCompleted: (brand, model) => ({
    title: '5-Month Lock-In Completed! 🌟',
    body: `Your 5-month minimum commitment for ${brand} ${model} is complete. You can now recall your phone anytime.`,
    type: 'rental',
  }),
  tenureExpiring: (brand, model, daysLeft) => ({
    title: 'Rental Tenure Expiring ⏳',
    body: `Your rental for ${brand} ${model} expires in ${daysLeft} days. Extend your tenure or schedule return.`,
    type: 'rental',
  }),
  contractExpiring: (brand, model) => ({
    title: 'Contract Expiring Soon ⏳',
    body: `Your rental for ${brand} ${model} is nearing the end of its lock-in period.`,
    type: 'rental',
  }),

  // Category 5: Identity, Security & Disputes
  kycStatusUpdated: (status, reason) => ({
    title: status === 'verified' ? 'KYC Approved! ✓' : 'KYC Status Update',
    body: status === 'verified'
      ? 'Identity verified! You can now list or rent flagship smartphones on PhoneRent.'
      : `KYC status updated: ${status}. ${reason || ''}`,
    type: 'security',
  }),
  securityLoginAlert: (os, city) => ({
    title: 'Security Sign-In Alert 🔐',
    body: `New login detected on ${os} device in ${city}. If this wasn't you, reset your password.`,
    type: 'security',
  }),
  disputeOpened: (brand, model) => ({
    title: 'Dispute Ticket Opened ⚖️',
    body: `A dispute ticket was opened for ${brand} ${model}. Our escrow desk is reviewing it.`,
    type: 'dispute',
  }),
  disputeResolved: (outcome) => ({
    title: 'Dispute Ticket Resolved',
    body: `Your dispute ticket has been marked ${outcome} by the support desk.`,
    type: 'dispute',
  }),

  // Category 6: Chat & Social Referrals
  chatMessageReceived: (senderName) => ({
    title: `Message from ${senderName} 💬`,
    body: `${senderName} sent you a direct message regarding your smartphone contract.`,
    type: 'chat',
  }),
  ratingReceived: (rating) => ({
    title: 'New Rating Received ⭐',
    body: `You received a ${rating}-star rating from your latest rental contract.`,
    type: 'rating',
  }),
  referralRedeemed: (reward) => ({
    title: 'Referral Bonus Credited! 🎁',
    body: `You earned ₹${reward} referral reward credit from a new friend sign-up.`,
    type: 'referral',
  }),
};

async function notifyFromTemplate(userId, key, ...args) {
  const build = templates[key];
  if (!build) return null;
  const t = build(...args);
  return notify(userId, t.title, t.body, t.type);
}

async function notifyMany(userIds, key, ...args) {
  const build = templates[key];
  if (!build) return [];
  const t = build(...args);
  return Promise.all(userIds.map((id) => notify(id, t.title, t.body, t.type)));
}

async function notifyAll(title, body, type = 'system') {
  try {
    const { rows: users } = await pool.query(`SELECT id FROM users`);
    if (users && users.length) {
      await Promise.all(users.map((u) => notify(u.id, title, body, type)));
    } else {
      await notify('all', title, body, type);
    }
  } catch (err) {
    await notify('all', title, body, type);
  }
}

module.exports = { notify, notifyAll, notifyFromTemplate, notifyMany, templates };
