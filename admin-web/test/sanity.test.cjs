const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');

const BASE_URL = process.env.TEST_BASE_URL || 'http://127.0.0.1:4000';

function request(path, options = {}) {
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
        resolve({
          statusCode: res.statusCode,
          headers: res.headers,
          body: data,
          json() {
            return JSON.parse(data);
          },
        });
      });
    });
    req.on('error', reject);
    if (bodyData) req.write(bodyData);
    req.end();
  });
}

test('SANITY SUITE: Regression, Security & Admin Build Integrity', async (t) => {
  await t.test('Sanity 1: Regression Test - /api/faqs handles asyncHandler without ReferenceError', async () => {
    const res = await request('/api/faqs');
    assert.equal(res.statusCode, 200, 'Endpoint should not crash with ReferenceError');
    const json = res.json();
    const faqList = Array.isArray(json) ? json : json.faqs;
    assert.ok(Array.isArray(faqList), 'Must return an array of FAQs');
    assert.ok(faqList.some((f) => f.question && f.answer), 'FAQs must have question and answer');
  });

  await t.test('Sanity 2: Security - Invalid credentials reject with 401 Unauthorized', async () => {
    const res = await request('/api/v1/users/login', {
      method: 'POST',
      body: { email: 'admin@phonerent.app', password: 'wrongpassword' },
    });
    assert.equal(res.statusCode, 401, 'Invalid password must return HTTP 401');
    const json = res.json();
    assert.ok(json.error || json.message, 'Must return error message');
  });

  await t.test('Sanity 3: Auth Sanity - Default admin account logs in and receives tokens', async () => {
    const res = await request('/api/v1/users/login', {
      method: 'POST',
      body: { email: 'admin@phonerent.app', password: 'admin123' },
    });
    assert.equal(res.statusCode, 200, 'Valid credentials must return HTTP 200');
    const json = res.json();
    assert.ok(json.token || json.accessToken, 'Must return JWT access token');
    assert.ok(json.user, 'Must return user object');
    assert.equal(json.user.email, 'admin@phonerent.app', 'User email must match admin');
    assert.equal(json.user.is_admin, true, 'is_admin flag must be true');
  });

  await t.test('Sanity 4: Authorization Sanity - Admin endpoints require valid Bearer token', async () => {
    const unauthRes = await request('/api/v1/admin/stats');
    assert.equal(unauthRes.statusCode, 401, 'Accessing admin stats without token must return HTTP 401');

    // Now test with invalid bearer token
    const invalidRes = await request('/api/v1/admin/stats', {
      headers: { Authorization: 'Bearer invalid.token.signature' },
    });
    assert.equal(invalidRes.statusCode, 401, 'Accessing admin stats with forged token must return HTTP 401');
  });

  await t.test('Sanity 5: Distribution Sanity - Synced admin-dist matches admin-web/dist build', async () => {
    const rootDir = path.resolve(__dirname, '..', '..');
    const srcIndex = path.join(rootDir, 'admin-web', 'dist', 'index.html');
    const backendAdminIndex = path.join(rootDir, 'backend', 'admin-dist', 'index.html');
    const publicAdminIndex = path.join(rootDir, 'backend', 'public', 'admin-dist', 'index.html');

    assert.ok(fs.existsSync(srcIndex), 'admin-web/dist/index.html must exist');
    assert.ok(fs.existsSync(backendAdminIndex), 'backend/admin-dist/index.html must exist');
    assert.ok(fs.existsSync(publicAdminIndex), 'backend/public/admin-dist/index.html must exist');

    const srcContent = fs.readFileSync(srcIndex, 'utf8');
    const backendContent = fs.readFileSync(backendAdminIndex, 'utf8');
    assert.equal(srcContent, backendContent, 'backend/admin-dist/index.html must be identical to build output');
  });

  await t.test('Sanity 6: HTTP Response Headers Sanity - Security and Cache-Control headers verified', async () => {
    const res = await request('/dashboard');
    assert.equal(res.statusCode, 200);
    const headers = res.headers;
    assert.equal(headers['x-content-type-options'], 'nosniff', 'Must enforce nosniff');
    assert.ok(headers['cache-control']?.includes('no-cache'), 'SPA root must disable caching to prevent stale admin sessions');
  });
});
