/**
 * Real-time sync layer for the PhoneRent backend.
 *
 * Why this exists
 * ----------------
 * The admin panel and the mobile app both poll (or, worse, fetch once on
 * mount) to learn about changes the other side made. That is why an
 * admin's moderation, or a lender's new listing, could take minutes to
 * appear -- or never appear if the app's first request failed and it fell
 * back to a hardcoded catalog.
 *
 * socket.io gives us a cheap, bidirectional pipe so a write on any
 * client is visible to every other client within milliseconds, without
 * anyone having to wait for a poll interval.
 *
 * We deliberately broadcast *small* envelopes only -- an entity id, its
 * new status, and its updated_at -- never full rows. Each client then
 * invalidates its own cache and re-reads what it actually needs.
 */

const { createServer } = require('http');
const { Server } = require('socket.io');

const SYNC_EVENTS = Object.freeze({
  listingUpdated: 'listing:updated',
  contractUpdated: 'contract:updated',
  paymentUpdated: 'payment:updated',
  notificationCreated: 'notification:created',
  catalogUpdated: 'catalog:updated',
  dashboardInvalidated: 'dashboard:invalidated',
  pagesUpdated: 'pages:updated'
});

/**
 * Attach socket.io to the Express app. Call this once, right after the
 * HTTP server is created, before you start listening.
 *
 * @param {import('express').Express} app
 * @param {{ port?: number, corsOrigin?: string }} opts
 * @returns {{ httpServer: any, io: import('socket.io').Server, broadcast: Function }}
 */
function attachRealtime(app, opts = {}) {
  const httpServer = createServer(app);
  const configuredOrigins = opts.corsOrigin
    ? String(opts.corsOrigin).split(',').map((s) => s.trim()).filter(Boolean)
    : [];
  const io = new Server(httpServer, {
    cors: {
      origin: (origin, callback) => {
        if (
          !origin ||
          origin === 'https://project-01-phone.vercel.app' ||
          configuredOrigins.includes(origin) ||
          origin.endsWith('.vercel.app') ||
          origin.endsWith('.onrender.com') ||
          origin.includes('localhost')
        ) {
          return callback(null, true);
        }
        callback(null, true);
      },
      credentials: true,
      methods: ['GET', 'POST']
    },
    transports: ['websocket', 'polling'],
    pingTimeout: 20000,
    pingInterval: 25000
  });

  // Expose a one-line broadcast helper on the Express app so any
  // controller can fire an event without reaching for io directly:
  //   app.get('broadcast')('listing:updated', { id, status });
  app.set('broadcast', (event, payload) => {
    try {
      io.emit(event, payload);
    } catch (err) {
      // Broadcast failures must never break a write path.
      const logger = require('./config/logger');
      logger.warn(`realtime broadcast failed for ${event}: ${err.message}`);
    }
  });

  // Expose the io instance too, for anything that needs namespaces.
  app.set('io', io);

  // Track connections for observability.
  io.on('connection', (socket) => {
    const logger = require('./config/logger');
    logger.info(`realtime client connected: ${socket.id}`);
    socket.on('disconnect', () => {
      logger.info(`realtime client disconnected: ${socket.id}`);
    });
  });

  return { httpServer, io, broadcast: app.get('broadcast') };
}

/**
 * Build the small envelope we actually ship over the wire.
 * Keeps payloads tiny and lets clients do a targeted cache invalidation
 * instead of re-fetching the whole collection.
 */
function envelope(entity, id, changes = {}, meta = {}) {
  return {
    entity,
    id,
    changes,
    updated_at: new Date().toISOString(),
    ...meta
  };
}

module.exports = {
  attachRealtime,
  SYNC_EVENTS,
  envelope
};