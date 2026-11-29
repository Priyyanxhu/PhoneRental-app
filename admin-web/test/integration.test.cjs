const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');

const BASE_URL = process.env.TEST_BASE_URL || 'http://127.0.0.1:4000';

function apiRequest(path, options = {}) {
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
        try {
          json = JSON.parse(data);
        } catch (_) {}
        resolve({
          statusCode: res.statusCode,
          headers: res.headers,
          body: data,
          json,
        });
      });
    });
    req.on('error', reject);
    if (bodyData) req.write(bodyData);
    req.end();
  });
}

test('INTEGRATION SUITE: API Controllers, Auth & DB Fallback Flow', async (t) => {
  let authToken = null;
  let adminUser = null;

  await t.test('Integration 1: Admin Login API returns JWT token and Admin User', async () => {
    const res = await apiRequest('/api/v1/users/login', {
      method: 'POST',
      body: { email: 'admin@phonerent.app', password: 'admin123' },
    });
    assert.equal(res.statusCode, 200, 'Login must succeed with 200');
    assert.ok(res.json, 'Response must be valid JSON');
    authToken = res.json.token || res.json.accessToken;
    adminUser = res.json.user;
    assert.ok(authToken, 'Auth token must be present');
    assert.equal(adminUser.email, 'admin@phonerent.app');
    assert.equal(adminUser.is_admin, true);
  });

  await t.test('Integration 2: Authenticated /api/v1/admin/stats returns platform metrics', async () => {
    assert.ok(authToken, 'Auth token is required from test 1');
    const res = await apiRequest('/api/v1/admin/stats', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, 'Stats endpoint must return 200 for authenticated admin');
    const stats = res.json;
    assert.ok(typeof stats.users !== 'undefined', 'Must include users count');
    assert.ok(typeof stats.listings !== 'undefined', 'Must include listings count');
    assert.ok(typeof stats.active_listings !== 'undefined', 'Must include active_listings count');
    assert.ok(stats.users >= 1, 'Total users must include at least the admin');
  });

  await t.test('Integration 3: Master Device Catalog API returns smartphone models', async () => {
    assert.ok(authToken);
    const res = await apiRequest('/api/v1/admin/phones', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, '/api/v1/admin/phones must return 200');
    assert.ok(Array.isArray(res.json), 'Catalog must return an array of devices');
    assert.ok(res.json.length > 0, 'Catalog should contain pre-populated smartphone models');

    const first = res.json[0];
    assert.ok(first.brand, 'Device must specify brand');
    assert.ok(first.model, 'Device must specify model');
    assert.ok(typeof first.basePricePerDay !== 'undefined' || typeof first.baseMonthlyRent !== 'undefined');
  });

  await t.test('Integration 4: Box Quality Audits API handles pending review requests', async () => {
    assert.ok(authToken);
    const res = await apiRequest('/api/v1/admin/box/pending', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, 'Pending box reviews endpoint must return 200');
    assert.ok(Array.isArray(res.json), 'Must return an array of submissions');
  });

  await t.test('Integration 5: Users & KYC Compliance API returns registered users directory', async () => {
    assert.ok(authToken);
    const res = await apiRequest('/api/v1/admin/users', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, 'Admin users list endpoint must return 200');
    assert.ok(Array.isArray(res.json), 'Must return an array of users');
    assert.ok(res.json.length >= 1, 'Must include at least 1 user');

    const adminEntry = res.json.find((u) => u.email === 'admin@phonerent.app');
    assert.ok(adminEntry, 'Admin account must appear in users list');
    assert.equal(adminEntry.is_admin, true);
  });

  await t.test('Integration 6: Financial Revenue Analytics API returns treasury breakdown', async () => {
    assert.ok(authToken);
    const res = await apiRequest('/api/v1/admin/revenue-analytics', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, 'Revenue analytics must return 200');
    assert.ok(res.json, 'Response must be JSON');
    assert.ok(typeof res.json.grossGmv !== 'undefined', 'grossGmv must be present');
    assert.ok(typeof res.json.platformFee !== 'undefined', 'platformFee must be present');
  });

  await t.test('Integration 7: Admin Overview endpoint returns consolidated operational queues', async () => {
    assert.ok(authToken);
    const res = await apiRequest('/api/v1/admin/overview', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(res.statusCode, 200, 'Admin overview must return 200');
    const overview = res.json;
    assert.ok(overview, 'Overview payload must exist');
    assert.ok(Array.isArray(overview.listings || []), 'Listings must be an array');
    assert.ok(Array.isArray(overview.contracts || []), 'Contracts must be an array');
  });

  await t.test('Integration 8: Support Desk & Delivery Shipments admin APIs respond cleanly', async () => {
    assert.ok(authToken);
    const [ticketsRes, overviewRes, shipmentsRes] = await Promise.all([
      apiRequest('/api/v1/support/tickets', { headers: { Authorization: `Bearer ${authToken}` } }),
      apiRequest('/api/v1/support/overview', { headers: { Authorization: `Bearer ${authToken}` } }),
      apiRequest('/api/delivery/shipments', { headers: { Authorization: `Bearer ${authToken}` } }),
    ]);
    assert.equal(ticketsRes.statusCode, 200, '/api/v1/support/tickets must return 200');
    assert.ok(Array.isArray(ticketsRes.json), 'Support tickets must be an array');
    assert.equal(overviewRes.statusCode, 200, '/api/v1/support/overview must return 200');
    assert.equal(shipmentsRes.statusCode, 200, '/api/delivery/shipments must return 200');
    assert.ok(Array.isArray(shipmentsRes.json), 'Shipments must be an array');
  });

  await t.test('Integration 9: User default doorstep delivery address persists via API', async () => {
    assert.ok(authToken);
    const saveRes = await apiRequest('/api/v1/users/delivery-address', {
      method: 'PUT',
      headers: { Authorization: `Bearer ${authToken}` },
      body: {
        recipient: 'Platform Admin Desk',
        address: '42 Tech Tower, Bandra East',
        landmark: 'Near BKC',
        city: 'Mumbai',
        state: 'Maharashtra',
        pincode: '400051',
        phone: '9820112233'
      },
    });
    assert.equal(saveRes.statusCode, 200, 'PUT /api/v1/users/delivery-address must return 200');
    assert.equal(saveRes.json?.delivery_address?.pincode, '400051');

    const getRes = await apiRequest('/api/v1/users/delivery-address', {
      headers: { Authorization: `Bearer ${authToken}` },
    });
    assert.equal(getRes.statusCode, 200, 'GET /api/v1/users/delivery-address must return 200');
    assert.equal(getRes.json?.pincode, '400051');
  });
});
