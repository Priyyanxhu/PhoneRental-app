const { pool } = require('../config/db');

const LEGAL_PAGE_DEFINITIONS = [
  {
    id: 'legal-privacy',
    slug: 'privacy',
    title: 'Privacy Policy',
    subtitle: 'PhoneRent Data Protection & Security Policy (DPDP Act 2023)',
    hero_image_url: '',
    cta_text: 'Got It',
    cta_link: 'profile',
    is_published: true,
    content: `# PhoneRent Privacy Policy

### 1. Information Collected
We collect your name, email, phone number, device IMEI and box verification photos, rental contract records, and payment status references.

### 2. How Data Is Used
Data is used strictly to authenticate accounts, verify listed devices, execute escrow rental contracts, and send transactional alerts.

### 3. Security & Encrypted Storage
All network traffic uses HTTPS encryption, passwords are stored with salted bcrypt hashes, and device backup extraction is disabled.

### 4. Account Deletion
You can permanently delete your account inside Profile > Delete Account Permanently. Accounts with active contracts or held escrow must settle before deletion.`,
  },
  {
    id: 'legal-terms',
    slug: 'terms',
    title: 'Terms of Service',
    subtitle: 'PhoneRent 5-Month Lease Master Terms & Escrow Contract Rules (Indian IT Act 2000)',
    hero_image_url: '',
    cta_text: 'Accept & Continue',
    cta_link: 'profile',
    is_published: true,
    content: `# PhoneRent Terms of Service

### 1. Eligibility & User Consent
Users must be 18 or older and submit accurate account and hardware information before renting or hosting smartphones.

### 2. Mandatory 5-Month Lease Term
By listing or renting a smartphone, you agree to a mandatory minimum 5-month lock-in lease period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.

### 3. Box & IMEI Hardware Audit
Listed phones must belong to the host and match their declared IMEI, serial number, and condition grade.

### 4. Escrow & Rent Payout Guarantee
App Owner guarantees monthly lease rent payouts transferred to linked bank accounts on the 1st of every month. Deposits are held safely in escrow.`,
  },
  {
    id: 'legal-rental-contracts',
    slug: 'rental-contracts',
    title: 'Rental & Contract Agreement',
    subtitle: '5-Month Rental Agreement Terms with Escrow Protection and Lock-in Periods',
    hero_image_url: '',
    cta_text: 'I Understand & Agree',
    cta_link: 'profile',
    is_published: true,
    content: `# PhoneRent Rental & Contract Agreement

### 1. Minimum 5-Month Lease Term
By listing or renting a smartphone, you agree to a mandatory minimum 5-month lock-in lease period under Section 10A of the Indian IT Act 2000 & Indian Contract Act 1872.

### 2. Lock-in Period Commitment
The lock-in begins on the device handover date. During lock-in, early termination incurs a penalty equal to 50% of remaining monthly payments. The penalty is automatically deducted from the escrow deposit upon contract termination.

### 3. Escrow Protection
Monthly rent and security deposit are held in escrow until verified handoff. Lender receives payments only after device is confirmed delivered and IMEI matches. Renters cannot terminate without lender consent during lock-in. Escrow release requires both parties to confirm device condition.

### 4. Buyout Options
After 3 months, renters may request early buyout at 1.5x monthly rent. Buyout payment must be made in full via UPI/bank transfer. Device is released to lender upon successful buyout verification. Buyout cancels remaining rental obligations.

### 5. Return & Condition Requirements
Device must be returned in working condition (normal wear excepted). IMEI must match original listing. Original box and charger preferred but not mandatory. Damage beyond normal wear incurs additional penalties from escrow.

### 6. Dispute Resolution
Condition or payment disputes must be filed through the Escrow Support desk. Disputes must be raised before escrow release. Mediation is available 24/7 via toll-free helpline or WhatsApp.`,
  },
];

async function getLegalPageBySlug(slug) {
  try {
    const { rows } = await pool.query(
      `SELECT * FROM custom_pages WHERE slug = $1 AND is_published = true LIMIT 1`,
      [slug]
    );
    return rows[0] || null;
  } catch (err) {
    console.error('getLegalPageBySlug error:', err);
    return null;
  }
}

async function ensureLegalPages() {
  for (const page of LEGAL_PAGE_DEFINITIONS) {
    try {
      const { rows } = await pool.query(
        `SELECT id FROM custom_pages WHERE slug = $1 LIMIT 1`,
        [page.slug]
      );
      if (rows.length) continue;
      await pool.query(
        `INSERT INTO custom_pages (id, slug, title, subtitle, hero_image_url, content, cta_text, cta_link, is_published, created_at, updated_at)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW(), NOW())`,
        [
          page.id,
          page.slug,
          page.title,
          page.subtitle,
          page.hero_image_url,
          page.content,
          page.cta_text,
          page.cta_link,
          page.is_published,
        ]
      );
    } catch (err) {
      console.error(`ensureLegalPages(${page.slug}) error:`, err.message);
    }
  }
}

function escapeHtml(value) {
  return String(value == null ? '' : value)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

function inlineMarkup(value) {
  return escapeHtml(value).replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
}

function renderContentHtml(content) {
  const lines = String(content || '').split(/\r?\n/);
  const html = [];
  let listOpen = false;

  const closeList = () => {
    if (listOpen) {
      html.push('</ul>');
      listOpen = false;
    }
  };

  for (const rawLine of lines) {
    const line = rawLine.trim();
    if (!line) {
      closeList();
      continue;
    }
    if (/^#\s+/.test(line)) {
      closeList();
      html.push(`<h1>${inlineMarkup(line.replace(/^#\s+/, ''))}</h1>`);
    } else if (/^###\s+/.test(line) || /^##\s+/.test(line)) {
      closeList();
      html.push(`<h2>${inlineMarkup(line.replace(/^#{2,3}\s+/, ''))}</h2>`);
    } else if (/^[-*]\s+/.test(line)) {
      if (!listOpen) {
        html.push('<ul>');
        listOpen = true;
      }
      html.push(`<li>${inlineMarkup(line.replace(/^[-*]\s+/, ''))}</li>`);
    } else {
      closeList();
      html.push(`<p>${inlineMarkup(line)}</p>`);
    }
  }
  closeList();
  return html.join('\n');
}

function renderLegalPageHtml(page) {
  const title = escapeHtml(page.title || 'PhoneRent');
  const subtitle = escapeHtml(page.subtitle || '');
  return `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>PhoneRent - ${title}</title>
  <style>
    :root { --navy:#0B1B36; --blue:#2563EB; --bg:#F8FAFC; --card:#FFFFFF; --border:#E2E8F0; --text:#0F172A; --muted:#475569; }
    * { box-sizing:border-box; }
    body { margin:0; font-family:-apple-system,BlinkMacSystemFont,"Segoe UI",Roboto,sans-serif; background:var(--bg); color:var(--text); line-height:1.6; }
    header { background:var(--navy); color:#fff; padding:28px 20px; }
    .wrap { max-width:820px; margin:0 auto; }
    header h1 { margin:0 0 6px; font-size:24px; }
    header p { margin:0; color:#CBD5E1; font-size:14px; }
    .nav-links { margin-top:14px; font-size:13px; }
    .nav-links a { color:#93C5FD; margin-right:16px; text-decoration:none; font-weight:600; }
    main { padding:24px 20px 48px; }
    .card { background:var(--card); border:1px solid var(--border); border-radius:14px; padding:22px 24px; }
    h1 { font-size:22px; color:var(--navy); margin:0 0 12px; }
    h2 { font-size:18px; color:var(--navy); margin:22px 0 8px; }
    ul { padding-left:20px; margin:8px 0 0; color:var(--muted); }
    li { margin-bottom:6px; }
    p { color:var(--muted); margin:8px 0 0; }
    a { color:var(--blue); text-decoration:none; font-weight:600; }
    a:hover { text-decoration:underline; }
  </style>
</head>
<body>
  <header>
    <div class="wrap">
      <h1>${title}</h1>
      ${subtitle ? `<p>${subtitle}</p>` : ''}
      <div class="nav-links">
        <a href="/privacy">Privacy Policy</a>
        <a href="/terms">Terms of Service</a>
        <a href="/rental-contracts">Rental &amp; Contract Agreement</a>
      </div>
    </div>
  </header>
  <main>
    <div class="wrap">
      <div class="card">
${renderContentHtml(page.content)}
      </div>
    </div>
  </main>
</body>
</html>`;
}

module.exports = {
  LEGAL_PAGE_DEFINITIONS,
  getLegalPageBySlug,
  ensureLegalPages,
  renderLegalPageHtml,
  renderContentHtml,
};
