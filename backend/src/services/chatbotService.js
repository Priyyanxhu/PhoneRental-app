const { pool } = require('../config/db');

/**
 * Intelligent Chatbot Assistant for PhoneRent
 * Handles automated user support, smart phone recommendations,
 * policy inquiries, order status lookups, and seamless escalation to human admin support.
 */

const QUICK_REPLIES = [
  '📱 Available Phones',
  '💰 Renting Rules & Discounts',
  '📦 Where is my phone?',
  '🛡️ Damage & Insurance',
  '💳 How do Payouts work?',
  '🙋 Talk to Human Support'
];

async function getAvailablePhones(brandFilter = '', maxBudget = Infinity) {
  try {
    const { rows } = await pool.query('SELECT * FROM phone_models ORDER BY basePricePerDay ASC');
    let phones = rows || [];
    if (brandFilter) {
      phones = phones.filter((p) => p.brand && p.brand.toLowerCase().includes(brandFilter.toLowerCase()));
    }
    if (maxBudget < Infinity) {
      phones = phones.filter((p) => (Number(p.basePricePerDay) * 30) <= maxBudget);
    }
    return phones.slice(0, 4);
  } catch (e) {
    return [];
  }
}

async function getUserActiveContract(userId) {
  if (!userId) return null;
  try {
    const { rows } = await pool.query(
      `SELECT c.*, l.brand, l.model, l.imei
       FROM contracts c
       JOIN listings l ON l.id = c.listing_id
       WHERE (c.renter_id = $1 OR c.lender_id = $1)
         AND c.status NOT IN ('completed', 'terminated')
       ORDER BY c.created_at DESC LIMIT 1`,
      [userId]
    );
    return rows[0] || null;
  } catch (e) {
    return null;
  }
}

async function generateBotResponse(text, context = {}) {
  const clean = String(text || '').trim().toLowerCase();
  const userId = context.userId;
  const userName = context.userName || 'there';

  // 1. Escalation to Human Support Agent
  if (
    clean.includes('human') ||
    clean.includes('agent') ||
    clean.includes('support team') ||
    clean.includes('manager') ||
    clean.includes('talk to someone') ||
    clean.includes('complain') ||
    clean.includes('complaint') ||
    clean.includes('help desk') ||
    clean.includes('representative')
  ) {
    return {
      reply: `I understand you would like to speak directly with our Support Desk! 🙋‍♂️\n\nI have created a priority customer support ticket for you. An Admin Support Executive has been alerted and will assist you directly in this conversation.`,
      intent: 'escalate_to_human',
      shouldEscalate: true,
      escalationReason: text,
      quickReplies: ['Check My Active Orders', 'Return Phone Policy', 'Back to Bot']
    };
  }

  // 2. Greetings
  if (
    clean === 'hi' ||
    clean === 'hello' ||
    clean === 'hey' ||
    clean.startsWith('hi ') ||
    clean.startsWith('hello ') ||
    clean.startsWith('good morning') ||
    clean.startsWith('good evening')
  ) {
    return {
      reply: `Hello ${userName}! 👋 Welcome to PhoneRent Customer Assistant. How can I assist you today?\n\n• Browse available smartphones to rent\n• Track your current rental delivery or status\n• Understand our 6-month lock-in & 30% age discount rules\n• Get help with KYC verification\n• Or connect you with human support`,
      intent: 'greeting',
      quickReplies: QUICK_REPLIES
    };
  }

  // 3. Phone Catalog & Recommendations
  if (
    clean.includes('phone') ||
    clean.includes('catalog') ||
    clean.includes('iphone') ||
    clean.includes('samsung') ||
    clean.includes('pixel') ||
    clean.includes('oneplus') ||
    clean.includes('device') ||
    clean.includes('available') ||
    clean.includes('rent a mobile')
  ) {
    let brand = '';
    if (clean.includes('apple') || clean.includes('iphone')) brand = 'Apple';
    else if (clean.includes('samsung') || clean.includes('galaxy')) brand = 'Samsung';
    else if (clean.includes('google') || clean.includes('pixel')) brand = 'Google';
    else if (clean.includes('oneplus')) brand = 'OnePlus';
    else if (clean.includes('vivo')) brand = 'Vivo';
    else if (clean.includes('xiaomi')) brand = 'Xiaomi';

    let maxBudget = Infinity;
    const budgetMatch = clean.match(/under\s*₹?\s*(\d+)/i) || clean.match(/below\s*₹?\s*(\d+)/i);
    if (budgetMatch) maxBudget = Number(budgetMatch[1]);

    const phones = await getAvailablePhones(brand, maxBudget);

    if (phones.length > 0) {
      const phoneListStr = phones.map((p) => {
        const daily = Number(p.basePricePerDay || 100);
        const monthly = daily * 30;
        return `📱 **${p.brand} ${p.model}** (${p.category || 'Flagship'})\n   • Rent: ₹${monthly.toLocaleString('en-IN')}/mo (₹${daily}/day)\n   • Specs: ${p.specs?.ram || '8GB RAM'} | ${p.specs?.storage || '128GB/256GB'}`;
      }).join('\n\n');

      return {
        reply: `Here are our top recommended smartphones ${brand ? `by ${brand}` : 'available for instant rental'}:\n\n${phoneListStr}\n\nAll phones undergo a 28-point diagnostic quality audit before dispatch!`,
        intent: 'phone_recommendation',
        recommendedPhones: phones,
        quickReplies: ['How does delivery work?', '30% Discount Policy', 'Rent this Phone', '🙋 Talk to Human Support']
      };
    } else {
      return {
        reply: `We have flagship smartphones from Apple, Samsung, Google Pixel, and OnePlus ready for rental. Check out our Master Catalog in the app to choose your favorite device!`,
        intent: 'phone_catalog',
        quickReplies: ['Show Apple iPhones', 'Show Samsung Galaxy', 'Renting Rules']
      };
    }
  }

  // 4. Renting Rules, Lock-in Period & 30% Age Discount
  if (
    clean.includes('discount') ||
    clean.includes('lock-in') ||
    clean.includes('lock in') ||
    clean.includes('rule') ||
    clean.includes('policy') ||
    clean.includes('how it works') ||
    clean.includes('age discount') ||
    clean.includes('price') ||
    clean.includes('pricing') ||
    clean.includes('rent calculation')
  ) {
    return {
      reply: `Here is how PhoneRent transparent pricing and policies work:\n\n1. **Standard 6-Month Lock-in**: Renters enjoy uninterrupted access to premium devices with a 6-month minimum tenure. After 6 months, you can continue month-to-month, return the device, or buy it out!\n\n2. **30% Age Discount Rule**: If the smartphone is older than 8 months from its original purchase date, an automatic **30% discount** is applied to your monthly rent!\n\n3. **Base Rent Tiers**:\n   • < ₹30,000 device: ₹1,000/mo base\n   • ₹30,000–₹40,000: ₹1,500/mo base\n   • ₹40,000–₹50,000: ₹2,000/mo base\n   • ₹50,000–₹60,000: ₹2,500/mo base\n   • > ₹60,000: ₹3,000/mo base (₹2,100/mo with 30% discount)`,
      intent: 'pricing_policy',
      quickReplies: ['📱 Available Phones', 'Security Deposit Policy', 'How does delivery work?']
    };
  }

  // 5. Order Tracking & Delivery
  if (
    clean.includes('where is my phone') ||
    clean.includes('track') ||
    clean.includes('tracking') ||
    clean.includes('delivery') ||
    clean.includes('courier') ||
    clean.includes('status') ||
    clean.includes('order')
  ) {
    const contract = await getUserActiveContract(userId);
    if (contract) {
      return {
        reply: `📦 **Your Active Rental Status**:\n\n• Device: **${contract.brand || ''} ${contract.model || 'Smartphone'}**\n• Status: **${String(contract.status).toUpperCase()}**\n• Contract ID: \`${contract.id.slice(0, 8)}\`\n• Monthly Rent: ₹${contract.monthly_rent || 2100}\n• Lock-in End Date: ${contract.lock_in_end_date ? new Date(contract.lock_in_end_date).toLocaleDateString('en-IN') : 'Active'}\n\nOur certified logistics courier is handling transit with doorstep IMEI verification.`,
        intent: 'order_status',
        quickReplies: ['Delivery Help', 'Contract Details', '🙋 Talk to Human Support']
      };
    } else {
      return {
        reply: `Deliveries are handled by our verified delivery partners within 24 to 48 hours of box audit approval! 🚚\n\nEvery delivery includes live GPS milestone tracking in the app and tamper-proof security seals.`,
        intent: 'delivery_info',
        quickReplies: ['📱 Available Phones', 'KYC Requirements', '🙋 Talk to Human Support']
      };
    }
  }

  // 6. Security Deposit & Escrow
  if (
    clean.includes('deposit') ||
    clean.includes('escrow') ||
    clean.includes('refund') ||
    clean.includes('security')
  ) {
    return {
      reply: `🔒 **Security Deposit & Escrow Protection**:\n\n• Security deposits are held safely in a licensed bank-grade escrow account.\n• The deposit is never spent or held by the lender.\n• Upon returning the phone at the end of your rental period, our hub inspects the device within 24 hours, and your security deposit is instantly released back to your bank account or UPI ID.`,
      intent: 'escrow_policy',
      quickReplies: ['Damage & Insurance Policy', 'Return Process', '📱 Available Phones']
    };
  }

  // 7. Damage & Insurance
  if (
    clean.includes('damage') ||
    clean.includes('insurance') ||
    clean.includes('broken') ||
    clean.includes('crack') ||
    clean.includes('theft') ||
    clean.includes('lost')
  ) {
    return {
      reply: `🛡️ **PhoneRent Shield (Comprehensive Protection)**:\n\n• For just 5% of monthly rent, your device is protected against accidental screen damage, liquid spills, and hardware malfunctions.\n• Minor cosmetic wear and tear is 100% forgiven.\n• In case of damage, simply submit photos in the app to initiate a cashless repair or replacement!`,
      intent: 'insurance_policy',
      quickReplies: ['Report a Device Issue', 'Renting Rules', '🙋 Talk to Human Support']
    };
  }

  // 8. KYC & Verification
  if (
    clean.includes('kyc') ||
    clean.includes('document') ||
    clean.includes('verify') ||
    clean.includes('verification') ||
    clean.includes('aadhaar') ||
    clean.includes('pan')
  ) {
    return {
      reply: `📋 **Fast & Secure KYC Verification**:\n\n1. Upload a clear photo of your Government ID (Aadhaar Card, PAN Card, Voter ID, or Passport).\n2. Take a quick live selfie.\n3. Automated verification takes under 5 minutes, after which your account is immediately verified for rentals and payouts!`,
      intent: 'kyc_info',
      quickReplies: ['Go to KYC Upload', 'Track My KYC Status', '🙋 Talk to Human Support']
    };
  }

  // 9. Lender Earnings & Payouts
  if (
    clean.includes('lender') ||
    clean.includes('earn') ||
    clean.includes('payout') ||
    clean.includes('list my phone') ||
    clean.includes('selling') ||
    clean.includes('bank') ||
    clean.includes('upi')
  ) {
    return {
      reply: `💼 **Lender Earnings & Instant Payouts**:\n\n• Monetize your idle smartphones safely! You earn consistent monthly rental income (up to ₹3,000/month per device).\n• We collect rent automatically on the 1st of every month via auto-debit and transfer earnings directly to your linked UPI ID or Bank Account.\n• Your phone is insured and protected by borrower security deposits throughout the rental period.`,
      intent: 'lender_payouts',
      quickReplies: ['List a Smartphone', 'Link Bank Account', 'Box Audit Process']
    };
  }

  // Default Fallback
  return {
    reply: `I'm here to help with all things PhoneRent! You can ask me about:\n\n• Finding and renting flagship phones\n• Monthly rental rates and the 30% age discount\n• Tracking your ongoing rental or delivery\n• Escrow security deposit and insurance\n• Or click below to connect with our human support team directly!`,
    intent: 'general_faq',
    quickReplies: QUICK_REPLIES
  };
}

module.exports = {
  generateBotResponse,
  QUICK_REPLIES,
};
