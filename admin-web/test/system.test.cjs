const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');

const BASE_URL = process.env.TEST_BASE_URL || 'http://127.0.0.1:4000';

function call(path, options = {}) {
  return new Promise((resolve, reject) => {
    const url = new URL(path, BASE_URL);
    const headers = { ...options.headers };
    let bodyData = null;
    if (options.body) {
      bodyData = typeof options.body === 'string' ? options.body : JSON.stringify(options.body);
      headers['Content-Type'] = headers['Content-Type'] || 'application/json';
      headers['Content-Length'] = Buffer.byteLength(bodyData);
    }
    const req = http.request(url, { ...options, headers }, (res) => {
      let data = '';
      res.on('data', (chunk) => { data += chunk; });
      res.on('end', () => {
        let json = null;
        try { json = JSON.parse(data); } catch (_) {}
        resolve({ statusCode: res.statusCode, headers: res.headers, body: data, json });
      });
    });
    req.on('error', reject);
    if (bodyData) req.write(bodyData);
    req.end();
  });
}

test('SYSTEM SUITE: End-to-End Multi-Module Platform Lifecycles', async (t) => {
  let token = null;

  await t.test('System 1: Authentication & Admin Session Provisioning', async () => {
    const loginRes = await call('/api/v1/users/login', {
      method: 'POST',
      body: { email: 'admin@phonerent.app', password: 'admin123' },
    });
    assert.equal(loginRes.statusCode, 200);
    token = loginRes.json.token || loginRes.json.accessToken;
    assert.ok(token);

    // Verify session identity with /api/v1/users/me
    const meRes = await call('/api/v1/users/me', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(meRes.statusCode, 200);
    assert.equal(meRes.json.email, 'admin@phonerent.app');
    assert.equal(meRes.json.is_admin, true);
  });

  await t.test('System 2: Marketplace Listing & Box Verification System Flow', async () => {
    // 1. Fetch all listings across marketplace
    const listingsRes = await call('/api/v1/admin/listings', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(listingsRes.statusCode, 200);
    const listings = listingsRes.json;
    assert.ok(Array.isArray(listings), 'Listings must be an array');

    // 2. Verify all active listings have valid IMEIs and brands
    const activeListings = listings.filter((l) => l.status === 'active');
    for (const listing of activeListings) {
      assert.ok(listing.imei, `Active listing ${listing.id} must have an IMEI`);
      assert.ok(listing.brand, `Active listing ${listing.id} must specify brand`);
      assert.ok(listing.model, `Active listing ${listing.id} must specify model`);
    }

    // 3. Verify box audit endpoint state consistency
    const pendingAudits = await call('/api/v1/admin/box/pending', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(pendingAudits.statusCode, 200);
    assert.ok(Array.isArray(pendingAudits.json));
  });

  await t.test('System 3: User Compliance & KYC Verification Workflow', async () => {
    // 1. Fetch user directory
    const usersRes = await call('/api/v1/admin/users', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(usersRes.statusCode, 200);
    const users = usersRes.json;
    assert.ok(Array.isArray(users));

    // 2. Check pending KYC queue
    const pendingKyc = await call('/api/v1/admin/kyc/pending', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(pendingKyc.statusCode, 200);
    assert.ok(Array.isArray(pendingKyc.json));

    // 3. Verify user KYC state flags: pending, verified, or rejected
    for (const u of users) {
      assert.ok(
        ['pending', 'verified', 'rejected'].includes(u.kyc_status),
        `User ${u.id} has invalid kyc_status: ${u.kyc_status}`
      );
    }
  });

  await t.test('System 4: Rental Contracts & 5-Month Commitment Integrity', async () => {
    const contractsRes = await call('/api/v1/admin/rentals', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(contractsRes.statusCode, 200);
    const contracts = contractsRes.json;
    assert.ok(Array.isArray(contracts));

    // For any existing contract, verify 5-month lock-in structure
    for (const contract of contracts) {
      assert.ok(contract.start_date, 'Contract must have a start_date');
      assert.ok(contract.monthly_rent, 'Contract must define monthly_rent');
      if (contract.lock_in_end_date) {
        const start = new Date(contract.start_date);
        const lockIn = new Date(contract.lock_in_end_date);
        const diffMonths = (lockIn.getFullYear() - start.getFullYear()) * 12 + (lockIn.getMonth() - start.getMonth());
        assert.ok(diffMonths >= 5, `Contract ${contract.id} lock-in period must be at least 5 months`);
      }
    }
  });

  await t.test('System 5: Financial Operations, Ledger & Payout Workflow', async () => {
    // 1. Fetch payment transactions
    const paymentsRes = await call('/api/v1/admin/payments', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(paymentsRes.statusCode, 200);
    assert.ok(Array.isArray(paymentsRes.json));

    // 2. Fetch lender payouts
    const payoutsRes = await call('/api/v1/admin/payouts', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(payoutsRes.statusCode, 200);
    assert.ok(Array.isArray(payoutsRes.json));

    // 3. Verify payout record schema (amount, status, lender identity)
    for (const p of payoutsRes.json) {
      assert.ok(typeof p.amount !== 'undefined', 'Payout must have an amount');
      assert.ok(['pending', 'processing', 'completed', 'failed'].includes(p.status), `Invalid status ${p.status}`);
    }
  });
});
