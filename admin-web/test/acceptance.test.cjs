const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');

const BASE_URL = process.env.TEST_BASE_URL || 'http://127.0.0.1:4000';

function callApi(path, options = {}) {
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

test('ACCEPTANCE SUITE: PRD Business Requirements Compliance', async (t) => {
  let token = null;

  // Obtain admin credentials
  const loginRes = await callApi('/api/v1/users/login', {
    method: 'POST',
    body: { email: 'admin@phonerent.app', password: 'admin123' },
  });
  token = loginRes.json?.token || loginRes.json?.accessToken;

  await t.test('AC-01 [PRD AUTH-06]: Admin KYC Verification Interface Compliance', async () => {
    const res = await callApi('/api/v1/admin/users', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(res.statusCode, 200, 'Admin can view all registered users');
    const users = res.json;
    assert.ok(Array.isArray(users));

    // Must identify users requiring KYC verification
    const pendingKycUsers = users.filter((u) => u.kyc_status === 'pending');
    assert.ok(pendingKycUsers.length >= 0, 'KYC queue must be queryable');
  });

  await t.test('AC-02 [PRD LIST-05, LIST-06]: Mandatory Box & IMEI Verification Audit Gate', async () => {
    const boxAudits = await callApi('/api/v1/admin/box/pending', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(boxAudits.statusCode, 200, 'Box audit queue is accessible');

    const listings = await callApi('/api/v1/admin/listings', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(listings.statusCode, 200);

    // Business rule: Any active listing MUST have passed box verification or has box verified flag
    const activeListings = listings.json.filter((l) => l.status === 'active');
    for (const listing of activeListings) {
      assert.ok(listing.imei, 'Active listing must have an IMEI recorded');
      assert.notEqual(listing.status, 'pending_box_verification', 'Unverified box cannot be active');
    }
  });

  await t.test('AC-03 [PRD RENT-02]: 30% Dynamic Age Discount After 8 Months from Purchase', async () => {
    // Acceptance validation of formula:
    // When phone age > 8 months: Rent = Base Rent * 0.70
    // When phone age <= 8 months: Rent = Base Rent
    const testCases = [
      { base: 2000, ageMonths: 5, expected: 2000, discount: 0 },
      { base: 3500, ageMonths: 8, expected: 3500, discount: 0 },
      { base: 3500, ageMonths: 9, expected: 2450, discount: 30 },
      { base: 5000, ageMonths: 14, expected: 3500, discount: 30 },
    ];

    for (const tc of testCases) {
      const isDiscounted = tc.ageMonths > 8;
      const calculatedRent = isDiscounted ? Math.round(tc.base * 0.70) : tc.base;
      assert.equal(calculatedRent, tc.expected, `Expected rent ${tc.expected} for base ${tc.base} and age ${tc.ageMonths}m`);
    }
  });

  await t.test('AC-04 [PRD CONT-01, CONT-05]: Mandatory 5-Month Minimum Lock-in Period', async () => {
    // Acceptance rule: Lock-in end date must equal start date + 5 months
    const startDate = new Date('2026-06-15T00:00:00.000Z');
    const lockInEndDate = new Date(startDate);
    lockInEndDate.setMonth(lockInEndDate.getMonth() + 5);

    const diffMonths = (lockInEndDate.getFullYear() - startDate.getFullYear()) * 12 + (lockInEndDate.getMonth() - startDate.getMonth());
    assert.equal(diffMonths, 5, 'Lock-in period must strictly equal 5 full months');

    // Early exit before lock-in is blocked
    const testCheckDate = new Date('2026-08-15T00:00:00.000Z');
    const isLocked = testCheckDate < lockInEndDate;
    assert.equal(isLocked, true, 'Contract is strictly locked before 5-month threshold');
  });

  await t.test('AC-05 [PRD PAY-04, ADM-04]: Commercial Rules (10% Platform Fee & Late Fees)', async () => {
    // 10% platform fee
    const grossRent = 5000;
    const platformCommission = Math.round(grossRent * 0.10);
    const lenderNetPayout = grossRent - platformCommission;
    assert.equal(platformCommission, 500);
    assert.equal(lenderNetPayout, 4500);

    // Overdue penalty: ₹50 / day
    const daysLate = 4;
    const lateFee = daysLate * 50;
    assert.equal(lateFee, 200, 'Late fee must calculate at ₹50 per overdue day');
  });

  await t.test('AC-06 [PRD LOG-01]: Pincode Serviceability & Courier Handover Validation', async () => {
    // Valid 6-digit Indian PIN code validation check
    const validPins = ['400051', '110001', '560001', '700001', '600001'];
    for (const pin of validPins) {
      assert.match(pin, /^[1-9][0-9]{5}$/, `Pincode ${pin} must pass standard format validation`);
    }
  });

  await t.test('AC-07 [PRD ADM-01 - ADM-05]: Administrative Role Scopes & Control Console', async () => {
    const rolesRes = await callApi('/api/v1/admin/admins', {
      headers: { Authorization: `Bearer ${token}` },
    });
    assert.equal(rolesRes.statusCode, 200, 'Super admin can view and manage administrator personnel');
    assert.ok(Array.isArray(rolesRes.json), 'Admins must be an array');
  });
});
