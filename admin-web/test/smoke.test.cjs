const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');

const BASE_URL = process.env.TEST_BASE_URL || 'http://127.0.0.1:4000';

function fetchUrl(path, options = {}) {
  return new Promise((resolve, reject) => {
    const url = new URL(path, BASE_URL);
    const req = http.request(url, options, (res) => {
      let data = '';
      res.on('data', (chunk) => { data += chunk; });
      res.on('end', () => {
        resolve({
          statusCode: res.statusCode,
          headers: res.headers,
          body: data,
        });
      });
    });
    req.on('error', reject);
    if (options.body) {
      req.write(typeof options.body === 'string' ? options.body : JSON.stringify(options.body));
    }
    req.end();
  });
}

test('SMOKE SUITE: Core Platform & Admin Panel Health', async (t) => {
  await t.test('Smoke 1: Server Health Check responds with status ok', async () => {
    const res = await fetchUrl('/health');
    assert.equal(res.statusCode, 200, 'Health endpoint must return HTTP 200');
    const json = JSON.parse(res.body);
    assert.equal(json.status, 'ok', 'Status should be ok');
    assert.ok(json.adminPanel, 'adminPanel flag must be truthy');
  });

  await t.test('Smoke 2: Root (/) serves React Web Admin index.html', async () => {
    const res = await fetchUrl('/');
    assert.equal(res.statusCode, 200, 'Root path must return HTTP 200');
    assert.ok(res.headers['content-type']?.includes('text/html'), 'Content-Type must be text/html');
    assert.ok(res.body.includes('<div id="root"></div>'), 'Must contain React #root mount point');
    assert.ok(res.body.includes('/assets/index-'), 'Must reference modern Vite client asset bundle');
  });

  await t.test('Smoke 3: JavaScript and CSS bundles load with HTTP 200', async () => {
    const indexRes = await fetchUrl('/');
    const jsMatch = indexRes.body.match(/src="([^"]+\.js)"/);
    const cssMatch = indexRes.body.match(/href="([^"]+\.css)"/);

    assert.ok(jsMatch, 'JavaScript bundle script tag must be present in index.html');
    assert.ok(cssMatch, 'CSS bundle link tag must be present in index.html');

    const jsRes = await fetchUrl(jsMatch[1]);
    assert.equal(jsRes.statusCode, 200, 'Main JavaScript bundle must return HTTP 200');
    assert.ok(jsRes.body.length > 50000, 'JS bundle size must be non-trivial');

    const cssRes = await fetchUrl(cssMatch[1]);
    assert.equal(cssRes.statusCode, 200, 'Main CSS bundle must return HTTP 200');
    assert.ok(cssRes.body.length > 1000, 'CSS bundle size must be non-trivial');
  });

  await t.test('Smoke 4: Client-side SPA routes fallback cleanly to index.html without 404', async () => {
    const criticalRoutes = [
      '/login',
      '/dashboard',
      '/reports',
      '/listings/approvals',
      '/listings',
      '/catalog',
      '/contracts',
      '/lender-rents',
      '/logistics',
      '/finance',
      '/disputes',
      '/support',
      '/faqs',
      '/complaints',
      '/reviews',
      '/growth',
      '/notifications',
      '/audit-logs',
      '/users',
      '/roles',
      '/settings',
      '/profile',
    ];

    for (const route of criticalRoutes) {
      const res = await fetchUrl(route);
      assert.equal(res.statusCode, 200, `Route ${route} must return 200`);
      assert.ok(res.body.includes('<div id="root"></div>'), `Route ${route} must serve SPA index.html`);
    }
  });

  await t.test('Smoke 5: Public API endpoints return valid JSON response', async () => {
    const res = await fetchUrl('/api/faqs');
    assert.equal(res.statusCode, 200, '/api/faqs must return HTTP 200');
    const json = JSON.parse(res.body);
    const faqList = Array.isArray(json) ? json : json.faqs;
    assert.ok(Array.isArray(faqList), 'Public FAQs must be or contain an array');
    assert.ok(faqList.length > 0, 'Public FAQs must contain default entries');
  });
});
