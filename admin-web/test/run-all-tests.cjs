const { spawn } = require('node:child_process');
const path = require('node:path');

const testSuites = [
  { name: '1. SMOKE TESTING', file: 'smoke.test.cjs', description: 'Critical path health check (server, assets, index.html, 21 SPA routes, public APIs)' },
  { name: '2. SANITY TESTING', file: 'sanity.test.cjs', description: 'Regression verification, asyncHandler fix validation, auth security, distribution hash check' },
  { name: '3. UNIT TESTING', file: 'unit.test.cjs', description: 'Isolated utility functions, 30% age discount, 5-month lock-in, late fee, commission split, Luhn & PIN validators, RBAC' },
  { name: '4. INTEGRATION TESTING', file: 'integration.test.cjs', description: 'API client integration, JWT Bearer auth, catalog data, audit queues, user management, revenue analytics' },
  { name: '5. SYSTEM TESTING', file: 'system.test.cjs', description: 'End-to-end multi-module lifecycles: User KYC -> Listing Audit -> 5-Month Contract -> Payout Settlement' },
  { name: '6. ACCEPTANCE TESTING', file: 'acceptance.test.cjs', description: 'PRD Business Requirements & User Acceptance Testing (AC-AUTH-06, AC-LIST-05/06, AC-RENT-02, AC-CONT-01, AC-PAY-04, AC-LOG-01, AC-ADM)' },
];

async function runSuite(suite) {
  return new Promise((resolve) => {
    const startTime = Date.now();
    const filePath = path.join(__dirname, suite.file);
    const proc = spawn('node', ['--test', filePath], {
      stdio: 'pipe',
      shell: true,
      env: process.env,
    });

    let stdout = '';
    let stderr = '';
    proc.stdout.on('data', (d) => { stdout += d.toString(); });
    proc.stderr.on('data', (d) => { stderr += d.toString(); });

    proc.on('close', (code) => {
      const durationMs = Date.now() - startTime;
      const passed = code === 0;

      // Extract test counts from Node test runner TAP/spec output
      const passMatch = stdout.match(/pass\s+(\d+)/i) || stdout.match(/✔\s+(\d+)/g);
      const failMatch = stdout.match(/fail\s+(\d+)/i) || stdout.match(/✖\s+(\d+)/g);

      resolve({
        suite,
        passed,
        durationMs,
        stdout,
        stderr,
        exitCode: code,
      });
    });
  });
}

async function main() {
  console.log('========================================================================');
  console.log('  PHONERENT WEB ADMIN PORTAL - COMPREHENSIVE AUTOMATED TEST SUITE');
  console.log('========================================================================\n');

  const results = [];
  let allPassed = true;

  for (const suite of testSuites) {
    process.stdout.write(`Executing [${suite.name}] ... `);
    const result = await runSuite(suite);
    results.push(result);
    if (result.passed) {
      console.log(`PASS (${result.durationMs}ms)`);
    } else {
      console.log(`FAIL (${result.durationMs}ms)`);
      allPassed = false;
    }
  }

  console.log('\n========================================================================');
  console.log('  TEST EXECUTION SUMMARY MATRIX');
  console.log('========================================================================');

  results.forEach((r, idx) => {
    const statusLabel = r.passed ? 'PASS' : 'FAIL';
    const tag = r.passed ? '✓' : '✗';
    console.log(`[${tag}] ${r.suite.name} [${statusLabel}] - ${r.durationMs}ms`);
    console.log(`    Scope: ${r.suite.description}`);
    if (!r.passed) {
      console.log(`    Error Output:\n${r.stderr || r.stdout.slice(-500)}`);
    }
  });

  console.log('\n========================================================================');
  if (allPassed) {
    console.log('  OVERALL RESULT: ALL 6 TEST TYPES PASSED SUCCESSFULLY (100%)');
  } else {
    console.log('  OVERALL RESULT: SOME TESTS FAILED');
  }
  console.log('========================================================================');

  process.exit(allPassed ? 0 : 1);
}

main().catch((err) => {
  console.error('Test Runner Failed:', err);
  process.exit(1);
});
