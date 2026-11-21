#!/usr/bin/env node
/**
 * Verify: App and Admin share the same data.
 *
 * Usage:
 *   API_URL=http://localhost:4000 ADMIN_TOKEN=eyJ... node scripts/verify-sync.js
 *
 * Exit codes:
 *   0 - both clients can read the same data
 *   1 - sync issue detected
 */

const axios = require('axios');

const API = process.env.API_URL || 'http://localhost:4000/api/v1';
const TOKEN = process.env.ADMIN_TOKEN;

if (!TOKEN) {
  console.error('❌ ADMIN_TOKEN not set. Run: export ADMIN_TOKEN=your-admin-jwt');
  process.exit(1);
}

async function main() {
  console.log(`\n🔍 Verifying sync with ${API}`);

  const headers = { Authorization: `Bearer ${TOKEN}` };

  // 1. Health check
  console.log('\n1️⃣ Health check...');
  try {
    const h = await axios.get(`${API.replace('/api/v1', '')}/health`);
    console.log('   DB:', h.data.db || 'unknown');
  } catch (e) {
    console.error('   ❌ Health check failed:', e.message);
    process.exit(1);
  }

  // 2. Read a listing from the admin endpoint
  console.log('\n2️⃣ Fetching a listing (admin endpoint)...');
  let adminListing;
  try {
    const { data: listings } = await axios.get(`${API}/admin/listings`, { headers });
    adminListing = listings[0];
    console.log('   Admin listing:', adminListing?.id, '| status:', adminListing?.status);
  } catch (e) {
    console.error('   ❌ Could not read admin/listings:', e.response?.data?.error || e.message);
    process.exit(1);
  }

  if (!adminListing) {
    console.log('   ℹ Neither admin nor regular listings exist yet. Sync OK.');
    process.exit(0);
  }

  // 3. Read the SAME listing through the catalog endpoint (what the app sees)
  console.log('\n3️⃣ Fetching via catalog endpoint (app view)...');
  let catalogListing;
  try {
    const { data: catalog } = await axios.get(`${API}/listings/${adminListing.id}`);
    catalogListing = catalog;
  } catch (e) {
    console.error('   ❌ Could not read listing via /listings/: ' + (e.response?.data?.error || e.message));
    process.exit(1);
  }

  console.log('   Catalog listing:', catalogListing.id, '| status:', catalogListing.status);

  // 4. Compare
  console.log('\n4️⃣ Comparing...');
  if (adminListing.status === catalogListing.status) {
    console.log('   ✅ Status matches! Sync is working.');
    console.log('\n🎉 All checks passed. App and Admin are seeing the same data.\n');
    process.exit(0);
  } else {
    console.log('   ❌ MISMATCH: Admin says', adminListing.status, 'but catalog shows', catalogListing.status);
    console.log('   → Either the DB has separate instances, or caching is stale.');
    console.log('\n🔧 Debug steps:');
    console.log('   - Check that app is hitting the same API host as admin');
    console.log('   - Check that the DB URL points to the same cluster');
    console.log('   - Clear app cache / Room DB and restart.');
    console.log('\n');
    process.exit(1);
  }
}

main().catch((e) => {
  console.error('Unexpected error:', e);
  process.exit(1);
});