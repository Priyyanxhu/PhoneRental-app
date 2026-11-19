/**
 * Pure helpers that translate Shiprocket parcel/tracking payloads into the
 * contract delivery lifecycle used by the rental flow.
 *
 * Kept dependency-free so it can be unit tested without a database or network.
 */

// Higher rank == further along the forward delivery lifecycle. A webhook may
// arrive out of order, so we never regress a shipment/contract status.
const DELIVERY_STATUS_RANK = {
  not_requested: 0,
  awaiting_address: 0,
  pending: 1,
  booking_failed: 1,
  booked: 2,
  in_transit: 3,
  out_for_delivery: 4,
  failed: 4,
  rto: 4,
  delivered: 5,
  cancelled: 5
};

const TERMINAL_DELIVERY_STATUSES = new Set(['delivered', 'cancelled']);

/**
 * Maps a raw carrier status string (Shiprocket `current_status` / activity
 * label) onto a contract `delivery_status` value. Returns null when the text
 * carries no recognisable milestone so callers can leave the status untouched.
 */
function mapCarrierStatusToDeliveryStatus(rawStatus) {
  const status = String(rawStatus || '').trim().toLowerCase();
  if (!status) return null;

  if (/\bdelivered\b|pod delivered|delivery completed/.test(status)) return 'delivered';
  if (/cancel/.test(status)) return 'cancelled';
  if (/\brto\b|return to origin|rto initiated|returned to origin|rto delivered/.test(status)) return 'rto';
  if (/undeliver|delivery failed|failed delivery|exception|lost|damaged|returned/.test(status)) return 'failed';
  if (/out for delivery|\bofd\b/.test(status)) return 'out_for_delivery';
  if (/in transit|in-transit|picked up|picked|shipped|dispatched|reached|departed|arrived|in ?scan|transit/.test(status)) {
    return 'in_transit';
  }
  if (/manifest|booked|pickup scheduled|awb|order created/.test(status)) return 'booked';
  return null;
}

/**
 * True when `next` should replace `current`. Terminal statuses are sticky and
 * lower-ranked (stale) webhook events are ignored.
 */
function shouldAdvanceDeliveryStatus(currentStatus, nextStatus) {
  if (!nextStatus) return false;
  const current = String(currentStatus || 'not_requested').toLowerCase();
  if (TERMINAL_DELIVERY_STATUSES.has(current)) return false;
  const currentRank = DELIVERY_STATUS_RANK[current] ?? 0;
  const nextRank = DELIVERY_STATUS_RANK[nextStatus];
  if (nextRank === undefined) return false;
  return nextRank >= currentRank;
}

/**
 * Normalises the many shapes of a Shiprocket webhook body into one object.
 */
function normalizeWebhookPayload(body = {}) {
  const pick = (...keys) => {
    for (const key of keys) {
      const value = body[key];
      if (value !== undefined && value !== null && String(value).trim() !== '') {
        return String(value).trim();
      }
    }
    return null;
  };

  return {
    awb: pick('awb', 'awb_code', 'airway_bill_no'),
    orderId: pick('order_id', 'channel_order_id', 'booking_id'),
    srOrderId: pick('sr_order_id'),
    status: pick('current_status', 'shipment_status', 'status'),
    courier: pick('courier_name', 'courier'),
    etd: pick('etd', 'expected_delivery_date'),
    podStatus: pick('pod_status'),
    scans: Array.isArray(body.scans) ? body.scans : [],
    isReturn: Boolean(body.is_return)
  };
}

const CANCELLATION_ALREADY_DONE = /already\s+(?:been\s+)?cancel+ed/i;
const CANCELLATION_REFUSED = /(pick(?:ed)?\s*up|shipped|in\s*transit|out\s+for\s+delivery|delivered|manifest(?:ed)?|awb\s+(?:has\s+been\s+)?assign|already\s+assign|cannot\s+be\s+cancel+ed|cannot\s+cancel|not\s+allowed)/i;
const CANCELLATION_UNAVAILABLE = /(credentials\s+incomplete|unconfigured|not\s+configured|timed?\s*out|ECONN|ENOTFOUND|EAI_AGAIN|ETIMEDOUT|network|socket|HTTP\s+5\d\d|internal\s+server)/i;

/**
 * Classifies a failed carrier cancellation so callers can distinguish "the
 * courier already moved the parcel" from "we could not reach the courier".
 * Never treats a transport/configuration failure as a definitive refusal.
 */
function classifyCancellationOutcome(result = {}, thrownMessage = null) {
  const message = String(
    thrownMessage || result?.error || result?.message || ''
  ).trim();

  if (result?.success === true) return { outcome: 'cancelled', message };
  if (CANCELLATION_ALREADY_DONE.test(message)) return { outcome: 'already_cancelled', message };
  if (CANCELLATION_REFUSED.test(message)) return { outcome: 'refused', message };
  if (CANCELLATION_UNAVAILABLE.test(message)) return { outcome: 'unavailable', message };
  return {
    outcome: 'unavailable',
    message: message || 'Carrier cancellation could not be confirmed'
  };
}

module.exports = {
  DELIVERY_STATUS_RANK,
  TERMINAL_DELIVERY_STATUSES,
  mapCarrierStatusToDeliveryStatus,
  shouldAdvanceDeliveryStatus,
  normalizeWebhookPayload,
  classifyCancellationOutcome
};
