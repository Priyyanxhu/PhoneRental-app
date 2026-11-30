require('dotenv').config();
const path = require('path');
const bcrypt = require('bcryptjs');
const express = require('express');
const helmet = require('helmet');
const cors = require('cors');
const { startScheduler } = require('./services/paymentScheduler');
const { attachRealtime, SYNC_EVENTS } = require('./services/realtimeService');
const logger = require('./config/logger');
const { pool } = require('./config/db');
const { migrateDatabase } = require('./config/schema');
const { seedRealData } = require('./config/seedRealData');
const upload = require('./middleware/upload');
const asyncHandler = require('./middleware/asyncHandler');

const userRoutes = require('./routes/users');
const listingRoutes = require('./routes/listings');
const contractRoutes = require('./routes/contracts');
const legacyPaymentRoutes = require('./routes/payments');
const paymentRoutes = require('./routes/payment.routes');
const phoneRoutes = require('./routes/phone.routes');
const rentalRoutes = require('./routes/rental.routes');
const deliveryRoutes = require('./routes/delivery.routes');
const catalogRoutes = require('./routes/catalog');
const conversationRoutes = require('./routes/conversations');
const dashboardRoutes = require('./routes/dashboard');
const adminRoutes = require('./routes/admin');
const payoutRoutes = require('./routes/payouts');
const referralRoutes = require('./routes/referrals');
const insuranceRoutes = require('./routes/insurance');
const disputeRoutes = require('./routes/disputes');
const ratingRoutes = require('./routes/ratings');
const notificationRoutes = require('./routes/notifications');
const supportRoutes = require('./routes/support');
const complaintRoutes = require('./routes/complaints');
const bannerRoutes = require('./routes/banner.routes');
const pageRoutes = require('./routes/page.routes');
const { ensureLegalPages, getLegalPageBySlug, renderLegalPageHtml } = require('./services/legalPages');
const { apiLimiter } = require('./middleware/rateLimiter');

const fs = require('fs');

const app = express();
const PORT = process.env.PORT || 4000;
app.set('broadcast', () => {});

app.set('trust proxy', 1);
app.use(helmet({
  contentSecurityPolicy: false,
  crossOriginResourcePolicy: { policy: 'cross-origin' },
}));
const strictCsp = helmet.contentSecurityPolicy({
  directives: {
    defaultSrc: ["'self'"],
    scriptSrc: ["'self'", "'unsafe-inline'"],
    styleSrc: ["'self'", "'unsafe-inline'"],
    imgSrc: ["'self'", 'data:', 'blob:', 'https:'],
    connectSrc: ["'self'", 'http:', 'https:', 'ws:', 'wss:'],
    objectSrc: ["'none'"],
    frameAncestors: ["'none'"],
    baseUri: ["'self'"],
  },
});
app.use(['/admin', '/admin/*', '/admin.html', '/delete-account', '/delete-account.html', '/privacy', '/terms', '/rental-contracts', '/api'], strictCsp);
const defaultAllowedOrigins = [
  'https://project-01-phone.vercel.app',
  'https://phonerent-admin.onrender.com',
  'http://localhost:5173',
  'http://localhost:3000',
  'http://localhost:4000'
];
const configuredOrigins = process.env.CORS_ORIGIN
  ? process.env.CORS_ORIGIN.split(',').map((s) => s.trim())
  : [];
const allAllowedOrigins = Array.from(new Set([...defaultAllowedOrigins, ...configuredOrigins]));

app.use(cors({
  origin: (origin, callback) => {
    if (!origin) return callback(null, true);
    if (
      allAllowedOrigins.includes(origin) ||
      origin.endsWith('.onrender.com') ||
      origin.endsWith('.vercel.app') ||
      process.env.NODE_ENV !== 'production'
    ) {
      return callback(null, true);
    }
    const corsErr = new Error('Not allowed by CORS');
    corsErr.statusCode = 403;
    return callback(corsErr);
  },
  credentials: true,
}));
app.options('*', cors());
// Rate limiter applied across all incoming API requests
app.use('/api', apiLimiter);
// Capture the raw body so the payment webhook can verify the gateway signature.
app.use(express.json({
  limit: '6mb',
  verify: (req, res, buf) => { req.rawBody = buf; },
}));
app.use('/uploads', express.static(upload.uploadDir));

// Modern React Web Admin Portal (Integrated directly with Backend for unified Railway deployment)
const possibleAdminPaths = [
  path.join(__dirname, '..', '..', 'admin-web', 'dist'),
  path.join(__dirname, '..', 'admin-dist'),
  path.join(__dirname, '..', 'public', 'admin-dist')
];
const adminDistPath = process.env.VERCEL
  ? null
  : possibleAdminPaths.find(p => fs.existsSync(path.join(p, 'index.html')));
if (adminDistPath) {
  // Static assets for Web Admin Panel
  app.use('/admin', express.static(adminDistPath));
  app.use('/assets', express.static(path.join(adminDistPath, 'assets')));
  app.use('/admin/assets', express.static(path.join(adminDistPath, 'assets')));
  app.use('/phones', express.static(path.join(adminDistPath, 'phones')));
  app.use('/admin/phones', express.static(path.join(adminDistPath, 'phones')));
  app.get(['/favicon.svg', '/admin/favicon.svg'], (req, res) => res.sendFile(path.join(adminDistPath, 'favicon.svg')));
  app.get(['/icons.svg', '/admin/icons.svg'], (req, res) => res.sendFile(path.join(adminDistPath, 'icons.svg')));

  const sendAdminIndex = (req, res) => {
    res.setHeader('Cache-Control', 'no-cache, no-store, must-revalidate');
    res.sendFile(path.join(adminDistPath, 'index.html'));
  };

  // Primary Web Admin routes (supports both root '/' and '/admin/*' on Railway)
  app.get([
    '/',
    '/admin',
    '/admin/*',
    '/login',
    '/dashboard',
    '/catalog',
    '/banners',
    '/pages',
    '/finance',
    '/listings',
    '/listings/*',
    '/contracts',
    '/contracts/*',
    '/lender-rents',
    '/device-history',
    '/returns',
    '/policies',
    '/logistics',
    '/faqs',
    '/disputes',
    '/support',
    '/notifications',
    '/audit-logs',
    '/users',
    '/roles',
    '/settings',
    '/profile'
  ], sendAdminIndex);
} else {
  app.get('/admin', (req, res) => res.sendFile(path.join(__dirname, '..', 'public', 'admin.html')));
}

// Optional customer landing route
app.get(['/customer', '/landing', '/rephone'], (req, res) => {
  res.sendFile(path.join(__dirname, '..', 'public', 'index.html'));
});

app.use(express.static(path.join(__dirname, '..', 'public')));

// Direct Android APK Download endpoint
app.get('/download/app.apk', (req, res) => {
  const rootApk = path.join(__dirname, '..', '..', 'PhoneRent.apk');
  const debugApk = path.join(__dirname, '..', '..', 'android', 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk');
  const releaseApk = path.join(__dirname, '..', '..', 'android', 'app', 'build', 'outputs', 'apk', 'release', 'app-release.apk');
  const target = fs.existsSync(rootApk) ? rootApk : (fs.existsSync(debugApk) ? debugApk : releaseApk);
  if (fs.existsSync(target)) {
    res.download(target, 'PhoneRent-Cashify.apk');
  } else {
    res.status(404).send('APK file currently compiling. Please try again in a few moments.');
  }
});

app.get('/health', async (req, res) => {
  try {
    const db = await pool.checkHealth();
    res.status(200).json({
      status: db.ok ? 'ok' : 'degraded',
      db: db.mode || 'fallback',
      adminPanel: Boolean(adminDistPath),
      time: new Date().toISOString(),
    });
  } catch (err) {
    res.status(200).json({
      status: 'degraded',
      db: 'fallback',
      error: err.message,
      adminPanel: Boolean(adminDistPath),
      time: new Date().toISOString(),
    });
  }
});

async function serveLegalPage(res, slug, fallbackFile) {
  try {
    const page = await getLegalPageBySlug(slug);
    if (page) {
      res.setHeader('Content-Type', 'text/html; charset=utf-8');
      return res.send(renderLegalPageHtml(page));
    }
  } catch (err) {
    logger.warn(`Failed to render legal page "${slug}": ${err.message}`);
  }
  if (fallbackFile) {
    return res.sendFile(path.join(__dirname, '..', 'public', fallbackFile));
  }
  return res.status(404).send('Page not found');
}

app.get('/privacy', (req, res) => serveLegalPage(res, 'privacy', 'privacy.html'));
app.get('/terms', (req, res) => serveLegalPage(res, 'terms', 'terms.html'));
app.get('/rental-contracts', (req, res) => serveLegalPage(res, 'rental-contracts', null));
app.get('/delete-account', (req, res) => res.sendFile(path.join(__dirname, '..', 'public', 'delete-account.html')));

// Core REST API Endpoints requested for Google Play Store Backend Architecture
app.use('/api/phones', phoneRoutes);
app.use('/api/v1/phones', phoneRoutes);
app.use('/api/banners', bannerRoutes);
app.use('/api/v1/banners', bannerRoutes);
app.use('/api/pages', pageRoutes);
app.use('/api/v1/pages', pageRoutes);
app.use('/api/rentals', rentalRoutes);
app.use('/api/v1/rentals', rentalRoutes);
app.use('/api/payments', paymentRoutes);
app.use('/api/delivery', deliveryRoutes);
app.use('/api/v1/delivery', deliveryRoutes);
app.use('/api/auth', userRoutes);

app.use('/api/v1/catalog', catalogRoutes);
app.use('/api/v1/users', userRoutes);
app.use('/api/v1/listings', listingRoutes);
app.use('/api/v1/contracts', contractRoutes);
app.use('/api/v1/payments', legacyPaymentRoutes);
app.use('/api/v1/conversations', conversationRoutes);
app.use('/api/v1/dashboard', dashboardRoutes);
app.use('/api/admin', adminRoutes);
app.use('/api/v1/admin', adminRoutes);
app.use('/api/v1/payouts', payoutRoutes);
app.use('/api/v1/referrals', referralRoutes);
app.use('/api/v1/insurance', insuranceRoutes);
app.use('/api/v1/disputes', disputeRoutes);
app.use('/api/v1/ratings', ratingRoutes);
app.use('/api/v1/notifications', notificationRoutes);
app.use('/api/support', supportRoutes);
app.use('/api/v1/support', supportRoutes);
app.use('/api/v1/admin/support', supportRoutes);
app.use('/api/complaints', complaintRoutes);
app.use('/api/v1/complaints', complaintRoutes);
const { getPublicFaqs } = require('./controllers/faqController');
app.get('/api/faqs', asyncHandler(getPublicFaqs));
app.get('/api/v1/faqs', asyncHandler(getPublicFaqs));

app.get('/api/cron/daily', asyncHandler(async (req, res) => {
  const cronSecret = process.env.CRON_SECRET;
  const isProdOrVercel = process.env.NODE_ENV === 'production' || Boolean(process.env.VERCEL);
  if (isProdOrVercel && !cronSecret) {
    return res.status(401).json({ error: 'Unauthorized: CRON_SECRET is not configured' });
  }
  if (cronSecret && req.headers.authorization !== `Bearer ${cronSecret}`) {
    return res.status(401).json({ error: 'Unauthorized' });
  }
  const {
    collectDueRents,
    generateMonthlyRentDues,
    sendReminders,
    sendContractExpiryAlerts,
    applyLateFees,
    releaseEscrow,
    retryWebhooks,
  } = require('./services/paymentScheduler');
  const results = await Promise.allSettled([
    collectDueRents(),
    generateMonthlyRentDues(),
    sendReminders(),
    sendContractExpiryAlerts(),
    applyLateFees(),
    releaseEscrow(),
    retryWebhooks(),
  ]);
  const failed = results.filter((r) => r.status === 'rejected').length;
  res.json({ ok: failed === 0, tasks: results.length, failed, ranAt: new Date().toISOString() });
}));

// Fallback to Web Admin SPA for all non-API web routes
app.get('*', (req, res, next) => {
  if (
    req.path.startsWith('/api') ||
    req.path.startsWith('/uploads') ||
    req.path.startsWith('/images') ||
    req.path.startsWith('/assets') ||
    req.path.startsWith('/download') ||
    req.path.startsWith('/health') ||
    req.path === '/privacy' ||
    req.path === '/terms' ||
    req.path === '/rental-contracts' ||
    req.path === '/delete-account'
  ) {
    return next();
  }
  if (adminDistPath && fs.existsSync(path.join(adminDistPath, 'index.html'))) {
    res.setHeader('Cache-Control', 'no-cache, no-store, must-revalidate');
    return res.sendFile(path.join(adminDistPath, 'index.html'));
  }
  const indexPath = path.join(__dirname, '..', 'public', 'index.html');
  if (fs.existsSync(indexPath)) {
    return res.sendFile(indexPath);
  }
  next();
});

app.use((err, req, res, next) => {
  logger.error(err.stack);
  // Postgres cast errors (e.g. malformed UUID in :id params) are client mistakes, not server bugs.
  if (err.code === '22P02' || err.code === '22007' || err.code === '22008') {
    return res.status(400).json({ error: 'Invalid ID or parameter format' });
  }
  const status = err.statusCode || 500;
  const message = status >= 500 && !err.statusCode ? 'Internal server error' : (err.message || 'Request failed');
  res.status(status).json({ error: message });
});

async function ensureDatabaseReady(maxAttempts = 3) {
  for (let attempt = 1; attempt <= maxAttempts; attempt += 1) {
    try {
      const result = await migrateDatabase();
      if (!result.skipped) {
        logger.info(`Database schema verified (${result.applied} applied, ${result.skippedStatements} existing)`);
      } else {
        logger.info(`Database initialization skipped (${result.reason})`);
      }
      return;
    } catch (err) {
      logger.warn(`Database init attempt ${attempt}/${maxAttempts} failed: ${err.message}`);
      if (attempt === maxAttempts) {
        logger.warn(`Database migration skipped (${err.message}). Continuing in resilient mode.`);
        return;
      }
      await new Promise((resolve) => setTimeout(resolve, 1000));
    }
  }
}

async function ensureAdminUser() {
  const seedPassword =
    process.env.ADMIN_SEED_PASSWORD ||
    process.env.ADMIN_PASSWORD ||
    (process.env.NODE_ENV !== 'production' ? 'admin123' : '');
  if (!seedPassword) {
    logger.warn('ADMIN_SEED_PASSWORD not configured in production; skipping default admin password seed.');
    return;
  }
  try {
    const hash = await bcrypt.hash(seedPassword, 10);
    await pool.query(
      `INSERT INTO users (id, email, phone, full_name, password_hash, role, is_admin, admin_role, kyc_status, kyc_verified_at)
       VALUES ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'admin@phonerent.app', '9820123456', 'Platform Administrator', $1, 'both', TRUE, 'super_admin', 'verified', NOW())
       ON CONFLICT (email) DO UPDATE SET is_admin = TRUE, admin_role = 'super_admin'`,
      [hash]
    );
    await pool.query(
      `INSERT INTO users (id, email, phone, full_name, password_hash, role, is_admin, admin_role, kyc_status, kyc_verified_at)
       VALUES ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'anupkarmakar207@gmail.com', '9820123456', 'Anup Karmakar (Admin)', $1, 'both', TRUE, 'super_admin', 'verified', NOW())
       ON CONFLICT (email) DO UPDATE SET is_admin = TRUE, admin_role = 'super_admin'`,
      [hash]
    );
    logger.info('Default admin accounts ready in database: admin@phonerent.app & anupkarmakar207@gmail.com');
  } catch (err) {
    logger.warn('Could not auto-seed admin into database: ' + err.message);
  }
}

let initPromise = null;

async function ensureReady() {
  if (!initPromise) {
    initPromise = (async () => {
      try {
        await ensureDatabaseReady(process.env.VERCEL ? 1 : 3);
      } catch (err) {
        logger.warn(`ensureDatabaseReady warning: ${err.message}`);
      }

      try {
        await ensureAdminUser();
      } catch (err) {
        logger.warn(`ensureAdminUser warning: ${err.message}`);
      }

      try {
        await seedRealData();
      } catch (err) {
        logger.warn(`seedRealData warning: ${err.message}`);
      }

      try {
        await ensureLegalPages();
      } catch (err) {
        logger.warn(`ensureLegalPages warning: ${err.message}`);
      }
    })().catch((err) => {
      logger.warn(`Background bootstrap warning: ${err.message}`);
    });
  }
  return initPromise;
}

async function startServer() {
  // Attach socket.io so writes on any client are broadcast to every
  // other client in near-real-time.
  const { httpServer } = attachRealtime(app, { corsOrigin: process.env.CORS_ORIGIN });

  // Bind to PORT immediately so cloud edge proxies (Render, Railway, Heroku) see the port open instantly
  const server = httpServer.listen(PORT, '0.0.0.0', () => {
    logger.info(`Server listening on port ${PORT} (with real-time sync)`);
    startScheduler();
  });

  // Run initialization routines asynchronously so server startup is instantaneous
  void ensureReady();

  return server;
}

app.ensureReady = ensureReady;

if (require.main === module) {
  startServer().catch((err) => {
    logger.error(`Server failed to start: ${err.stack || err.message}`);
    process.exit(1);
  });
}

module.exports = app;
module.exports.startServer = startServer;
