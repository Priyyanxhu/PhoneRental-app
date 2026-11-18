const fs = require('fs');
const path = require('path');

const rootDir = path.resolve(__dirname, '..');
const srcDist = path.join(rootDir, 'admin-web', 'dist');
const targets = [
  path.join(rootDir, 'backend', 'admin-dist'),
  path.join(rootDir, 'backend', 'public', 'admin-dist'),
];

if (!fs.existsSync(path.join(srcDist, 'index.html'))) {
  console.error(`Admin build not found at ${srcDist}. Run "cd admin-web && npm run build" first.`);
  process.exit(1);
}

for (const target of targets) {
  fs.rmSync(target, { recursive: true, force: true });
  fs.mkdirSync(target, { recursive: true });
  fs.cpSync(srcDist, target, { recursive: true });
  console.log(`Synced admin-web/dist -> ${path.relative(rootDir, target)}`);
}

