const fs = require('fs');
const path = require('path');
const { v4: uuidv4 } = require('uuid');

const STORE_PATH = path.resolve(__dirname, '..', '..', '.local_dev_db.json');

function loadStore() {
  const defaultStore = {
    users: [
      {
        id: '11111111-1111-1111-1111-111111111111',
        email: 'demo@phonerent.app',
        phone: '9999999999',
        password_hash: '$2a$10$7EqJtq98hPqEX7fNZaFWoO5l3f3kG6b3F9x8F6Q5L4V1Y2Z3K8S9W',
        full_name: 'Demo User',
        role: 'both',
        kyc_status: 'verified',
        is_admin: false,
        mfa_enabled: false,
        mfa_secret: null,
        mfa_temp_secret: null,
        kyc_document_no: null,
        kyc_document_url: null,
        kyc_selfie_url: null,
        kyc_verified_at: new Date().toISOString(),
        kyc_rejection_reason: null,
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      },
    ],
    listings: [],
    contracts: [],
    notifications: [],
    phone_models: [],
    payments: [],
    conversations: [],
    messages: [],
    referrals: [],
    payouts: [],
    disputes: [],
  };
  try {
    if (fs.existsSync(STORE_PATH)) {
      const parsed = JSON.parse(fs.readFileSync(STORE_PATH, 'utf8'));
      return { ...defaultStore, ...parsed };
    }
  } catch (_) { }
  return defaultStore;
}

function saveStore(store) {
  try {
    fs.writeFileSync(STORE_PATH, JSON.stringify(store, null, 2), 'utf8');
  } catch (_) { }
}

function executeLocalQuery(rawSql, params = []) {
  const sql = String(rawSql || '').replace(/\s+/g, ' ').trim();
  const upper = sql.toUpperCase();
  const store = loadStore();

  // USERS QUERIES
  if (upper.startsWith('SELECT ID FROM USERS WHERE EMAIL = $1 OR PHONE = $2')) {
    const email = String(params[0] || '').toLowerCase();
    const phone = String(params[1] || '');
    const rows = store.users.filter((u) => u.email.toLowerCase() === email || u.phone === phone).map((u) => ({ id: u.id }));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO USERS')) {
    const [email, phone, password_hash, role, full_name] = params;
    const now = new Date().toISOString();
    const user = {
      id: uuidv4(),
      email: String(email).toLowerCase(),
      phone: String(phone),
      password_hash,
      full_name,
      role: role || 'both',
      kyc_status: 'pending',
      is_admin: false,
      mfa_enabled: false,
      mfa_secret: null,
      mfa_temp_secret: null,
      kyc_document_no: null,
      kyc_document_url: null,
      kyc_selfie_url: null,
      kyc_verified_at: null,
      kyc_rejection_reason: null,
      created_at: now,
      updated_at: now,
    };
    store.users.push(user);
    // Seed a welcome notification for new users
    store.notifications.push({
      id: uuidv4(),
      user_id: user.id,
      title: 'Welcome to PhoneRent!',
      body: 'Account created! Complete KYC verification to start renting or hosting smartphones.',
      type: 'system',
      read_at: null,
      created_at: now,
    });
    saveStore(store);
    const { password_hash: _ph, ...publicUser } = user;
    return { rows: [publicUser], rowCount: 1 };
  }

  if (upper.startsWith('SELECT * FROM USERS WHERE EMAIL = $1')) {
    const email = String(params[0] || '').toLowerCase();
    const rows = store.users.filter((u) => u.email.toLowerCase() === email);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT ') && upper.includes('FROM USERS WHERE ID = $1')) {
    const userId = params[0];
    const rows = store.users.filter((u) => u.id === userId);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_TEMP_SECRET')) {
    const [tempSecret, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_temp_secret = tempSecret;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_SECRET')) {
    const [secret, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_secret = secret;
    u.mfa_temp_secret = null;
    u.mfa_enabled = true;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id, mfa_enabled: true }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_ENABLED = FALSE')) {
    const [userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_enabled = false;
    u.mfa_secret = null;
    u.mfa_temp_secret = null;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id, mfa_enabled: false }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET KYC_DOCUMENT_NO')) {
    const [docNo, docUrl, selfieUrl, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      u.kyc_document_no = docNo;
      u.kyc_document_url = docUrl;
      u.kyc_selfie_url = selfieUrl;
      u.kyc_status = 'pending';
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // NOTIFICATIONS QUERIES
  if (upper.includes('FROM NOTIFICATIONS WHERE USER_ID = $1')) {
    const userId = params[0];
    const rows = store.notifications
      .filter((n) => n.user_id === userId)
      .sort((a, b) => String(b.created_at).localeCompare(String(a.created_at)))
      .slice(0, 100);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE NOTIFICATIONS SET READ_AT') && upper.includes('WHERE ID = $1 AND USER_ID = $2')) {
    const [id, userId] = params;
    const n = store.notifications.find((x) => x.id === id && x.user_id === userId);
    if (!n) return { rows: [], rowCount: 0 };
    n.read_at = n.read_at || new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: n.id, read_at: n.read_at }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE NOTIFICATIONS SET READ_AT') && upper.includes('WHERE USER_ID = $1')) {
    const userId = params[0];
    let updated = 0;
    const now = new Date().toISOString();
    store.notifications.forEach((n) => {
      if (n.user_id === userId && !n.read_at) {
        n.read_at = now;
        updated++;
      }
    });
    saveStore(store);
    return { rows: [], rowCount: updated };
  }

  // LISTINGS QUERIES
  if (upper.includes('FROM LISTINGS WHERE ID = $1')) {
    const rows = store.listings.filter((l) => l.id === params[0]);
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM LISTINGS WHERE')) {
    const status = params[0] || 'active';
    const rows = store.listings.filter((l) => l.status === status);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO LISTINGS')) {
    const listing = {
      id: uuidv4(),
      lender_id: params[0],
      brand: params[1] || 'Apple',
      model: params[2] || 'iPhone 15 Pro',
      imei: params[3] || '000000000000000',
      serial_number: params[4] || null,
      purchase_date: params[5] || '2024-01-01',
      purchase_price: Number(params[6] || 100000),
      condition_grade: params[7] || 'excellent',
      base_monthly_rent: Number(params[8] || 3000),
      buyout_price: Number(params[9] || 45000),
      photos: params[10] || [],
      box_photo_url: null,
      box_verification_status: 'unsubmitted',
      is_manual_entry: Boolean(params[12]),
      status: 'pending_box_verification',
      created_at: new Date().toISOString(),
    };
    store.listings.push(listing);
    saveStore(store);
    return { rows: [listing], rowCount: 1 };
  }

  if (upper.startsWith('DELETE FROM USERS WHERE ID = $1')) {
    const userId = params[0];
    const before = store.users.length;
    store.users = store.users.filter((u) => u.id !== userId);
    store.notifications = store.notifications.filter((n) => n.user_id !== userId);
    store.listings = store.listings.filter((l) => l.lender_id !== userId);
    if (store.users.length !== before) {
      saveStore(store);
      return { rows: [{ id: userId }], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // GENERIC SAFE EMPTY FALLBACK FOR CATALOG / CONTRACTS / PAYMENTS / CONVERSATIONS / GROWTH
  return { rows: [], rowCount: 0 };
}

module.exports = { executeLocalQuery };

