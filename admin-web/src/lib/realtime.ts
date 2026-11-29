/**
 * Real-time client for the admin panel.
 *
 * The admin panel previously only learned about changes on the mobile app
 * when its 20-45s polling interval happened to fire. This module opens a
 * socket.io connection to the backend and invalidates the relevant
 * queries the instant a write is broadcast, so an approved listing or a
 * freshly rented contract shows up without a poll cycle.
 *
 * It is deliberately defensive: a failed WebSocket falls back to polling
 * transparently, and a bad event never crashes the UI.
 */

import { io, Socket } from 'socket.io-client';
import { API_BASE } from './api';

type EventHandler = (payload?: any) => void;

let socket: Socket | null = null;
const listeners = new Set<EventHandler>();

function ensureSocket(): Socket {
  if (socket) return socket;
  socket = io(API_BASE, {
    transports: ['websocket', 'polling'],
    withCredentials: true,
    reconnection: true,
    reconnectionAttempts: Infinity,
    reconnectionDelay: 1000,
    reconnectionDelayMax: 5000,
    timeout: 20000
  });

  socket.on('connect_error', (err) => {
    // Polling remains the fallback; we just don't spam the console.
    console.warn('[realtime] connect error, falling back to polling:', err?.message);
  });

  return socket;
}

const LOCAL_SYNC_PREFIX = 'phonerent:sync:';

/**
 * Subscribe to backend-broadcast and same-tab local sync events.
 * Returning the unsubscribe callback cleans up both socket and window listeners.
 */
export function onSyncEvent(event: string, handler: EventHandler): () => void {
  const s = ensureSocket();
  s.on(event, handler);
  listeners.add(handler);
  const windowHandler = (e: Event) => {
    handler((e as CustomEvent).detail);
  };
  if (typeof window !== 'undefined') {
    window.addEventListener(`${LOCAL_SYNC_PREFIX}${event}`, windowHandler);
  }
  return () => {
    s.off(event, handler);
    listeners.delete(handler);
    if (typeof window !== 'undefined') {
      window.removeEventListener(`${LOCAL_SYNC_PREFIX}${event}`, windowHandler);
    }
  };
}

/**
 * Notify Sidebar, TopBar, and tab counters in the current browser session
 * right away (critical on serverless backends without persistent WebSockets).
 */
export function emitLocalSync(event: string, payload?: any): void {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent(`${LOCAL_SYNC_PREFIX}${event}`, { detail: payload }));
  }
}

/**
 * Connect once at app bootstrap and let every page register its own
 * handlers via onSyncEvent. Safe to call multiple times.
 */
export function initRealtime(): void {
  ensureSocket();
}

/**
 * Tear down the socket (e.g. on logout or test teardown).
 */
export function destroyRealtime(): void {
  if (socket) {
    for (const h of listeners) {
      try { (socket as any).offAny?.(h); } catch (_) {}
    }
    socket.disconnect();
    socket = null;
    listeners.clear();
  }
}

export const SYNC_EVENTS = {
  listingUpdated: 'listing:updated',
  contractUpdated: 'contract:updated',
  paymentUpdated: 'payment:updated',
  notificationCreated: 'notification:created',
  catalogUpdated: 'catalog:updated',
  dashboardInvalidated: 'dashboard:invalidated',
  pagesUpdated: 'pages:updated'
};
