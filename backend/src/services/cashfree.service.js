const crypto = require('crypto');
const logger = require('../config/logger');

class CashfreeService {
  constructor() {
    this.appId = process.env.CASHFREE_APP_ID || process.env.CASHFREE_CLIENT_ID || '';
    this.secretKey = process.env.CASHFREE_SECRET_KEY || '';
    this.environment = (process.env.CASHFREE_ENVIRONMENT || 'sandbox').toLowerCase();
    this.apiVersion = process.env.CASHFREE_API_VERSION || '2023-08-01';

    this.pgBaseUrl = this.environment === 'production'
      ? 'https://api.cashfree.com/pg'
      : 'https://sandbox.cashfree.com/pg';

    this.payoutBaseUrl = this.environment === 'production'
      ? 'https://api.cashfree.com/payout'
      : 'https://sandbox.cashfree.com/payout';

    this.webCheckoutBaseUrl = this.environment === 'production'
      ? 'https://payments.cashfree.com/order/#'
      : 'https://payments-test.cashfree.com/order/#';
  }

  isConfigured() {
    return Boolean(
      this.appId &&
      this.secretKey &&
      this.appId !== 'your_cashfree_app_id' &&
      this.secretKey !== 'your_cashfree_secret_key'
    );
  }

  getHeaders() {
    return {
      'Content-Type': 'application/json',
      'x-client-id': this.appId,
      'x-client-secret': this.secretKey,
      'x-api-version': this.apiVersion,
    };
  }

  /**
   * Create an order in Cashfree PG (Payment Gateway)
   */
  async createOrder({
    orderId,
    orderAmount,
    customerId,
    customerName,
    customerEmail,
    customerPhone,
    returnUrl,
    notifyUrl,
    orderNote,
  }) {
    const cleanOrderId = orderId || `cf_order_${Date.now()}`;
    const cleanAmount = Number(parseFloat(orderAmount).toFixed(2));
    const cleanPhone = String(customerPhone || '9999999999').replace(/[^0-9]/g, '').slice(-10) || '9999999999';

    if (!this.isConfigured()) {
      logger.warn('[Cashfree] API credentials not configured. Generating simulated sandbox session.');
      const mockSessionId = `session_sim_${cleanOrderId}_${Date.now().toString(36)}`;
      return {
        success: true,
        order_id: cleanOrderId,
        order_amount: cleanAmount,
        order_currency: 'INR',
        payment_session_id: mockSessionId,
        payment_url: `${this.webCheckoutBaseUrl}${mockSessionId}`,
        order_status: 'ACTIVE',
        is_simulated: true,
      };
    }

    const payload = {
      order_id: cleanOrderId,
      order_amount: cleanAmount,
      order_currency: 'INR',
      customer_details: {
        customer_id: String(customerId || 'cust_anonymous').slice(0, 50),
        customer_name: String(customerName || 'PhoneRent Customer').slice(0, 100),
        customer_email: String(customerEmail || 'support@phonerent.app').slice(0, 100),
        customer_phone: cleanPhone,
      },
      order_meta: {
        return_url: returnUrl || `https://phonerent.app/api/v1/payments/cashfree/return?order_id={order_id}`,
        notify_url: notifyUrl || `https://phonerent.app/api/v1/payments/cashfree/webhook`,
        payment_methods: 'cc,dc,upi,nb,wallet',
      },
      order_note: orderNote || `PhoneRent - Monthly Lease Payment #${cleanOrderId}`,
    };

    try {
      const response = await fetch(`${this.pgBaseUrl}/orders`, {
        method: 'POST',
        headers: this.getHeaders(),
        body: JSON.stringify(payload),
      });

      const data = await response.json();

      if (!response.ok) {
        logger.error(`[Cashfree] Create order error (${response.status}):`, data);
        throw new Error(data.message || data.error || `Cashfree order creation failed with status ${response.status}`);
      }

      return {
        success: true,
        order_id: data.order_id,
        order_amount: data.order_amount,
        order_currency: data.order_currency,
        payment_session_id: data.payment_session_id,
        payment_url: `${this.webCheckoutBaseUrl}${data.payment_session_id}`,
        order_status: data.order_status,
        is_simulated: false,
      };
    } catch (err) {
      logger.error('[Cashfree] Network or API error creating order:', err.message);
      // Fallback for developer resilience in non-production
      if (process.env.NODE_ENV !== 'production') {
        const mockSessionId = `session_sim_${cleanOrderId}_${Date.now().toString(36)}`;
        return {
          success: true,
          order_id: cleanOrderId,
          order_amount: cleanAmount,
          order_currency: 'INR',
          payment_session_id: mockSessionId,
          payment_url: `${this.webCheckoutBaseUrl}${mockSessionId}`,
          order_status: 'ACTIVE',
          is_simulated: true,
          error_note: err.message,
        };
      }
      throw err;
    }
  }

  /**
   * Fetch order status from Cashfree
   */
  async getOrder(orderId) {
    if (!this.isConfigured()) {
      return {
        order_id: orderId,
        order_status: 'PAID',
        is_simulated: true,
      };
    }

    try {
      const response = await fetch(`${this.pgBaseUrl}/orders/${orderId}`, {
        method: 'GET',
        headers: this.getHeaders(),
      });

      const data = await response.json();
      return data;
    } catch (err) {
      logger.error(`[Cashfree] Failed to fetch order ${orderId}:`, err.message);
      throw err;
    }
  }

  /**
   * Fetch payment attempts and status for an order
   */
  async getOrderPayments(orderId) {
    if (!this.isConfigured()) {
      return [
        {
          payment_status: 'SUCCESS',
          cf_payment_id: `cf_pay_sim_${Date.now()}`,
          payment_currency: 'INR',
          payment_amount: 2450.0,
          payment_time: new Date().toISOString(),
          payment_method: { upi: { channel: 'gpay' } },
          is_simulated: true,
        },
      ];
    }

    try {
      const response = await fetch(`${this.pgBaseUrl}/orders/${orderId}/payments`, {
        method: 'GET',
        headers: this.getHeaders(),
      });

      const data = await response.json();
      return Array.isArray(data) ? data : [];
    } catch (err) {
      logger.error(`[Cashfree] Failed to fetch payments for order ${orderId}:`, err.message);
      return [];
    }
  }

  /**
   * Verify Webhook Signature sent by Cashfree
   */
  verifyWebhook(signature, timestamp, rawBody) {
    if (!this.secretKey || !signature || !timestamp) return false;
    try {
      const data = String(timestamp) + String(rawBody);
      const computed = crypto
        .createHmac('sha256', this.secretKey)
        .update(data)
        .digest('base64');
      return computed === signature;
    } catch (err) {
      logger.error('[Cashfree] Signature verification failed:', err.message);
      return false;
    }
  }

  /**
   * Disburse payout to lender UPI or Bank via Cashfree Payouts
   */
  async disburseLenderPayout({
    payoutId,
    amount,
    lenderName,
    lenderPhone,
    lenderEmail,
    upiId,
    bankAccountNo,
    ifscCode,
  }) {
    const cleanAmount = Number(parseFloat(amount).toFixed(2));
    const transferId = `payout_${payoutId || Date.now()}`;

    if (!this.isConfigured()) {
      logger.warn('[Cashfree Payouts] Using simulated payout transfer.');
      return {
        success: true,
        transfer_id: transferId,
        status: 'SUCCESS',
        reference_id: `CF_SIM_REF_${Date.now().toString(36).toUpperCase()}`,
        is_simulated: true,
        message: 'Simulated payout completed successfully',
      };
    }

    // Direct Cashfree Payout transfer API payload
    const transferPayload = {
      transferId,
      amount: cleanAmount,
      transferMode: upiId ? 'upi' : 'banktransfer',
      remarks: `PhoneRent Lender Monthly Payout #${payoutId}`,
      beneficiaryDetails: upiId
        ? {
            beneficiaryVpa: upiId,
            beneficiaryName: lenderName || 'PhoneRent Partner',
          }
        : {
            beneficiaryAccount: bankAccountNo,
            beneficiaryIFSC: ifscCode,
            beneficiaryName: lenderName || 'PhoneRent Partner',
          },
    };

    try {
      const response = await fetch(`${this.payoutBaseUrl}/transfers`, {
        method: 'POST',
        headers: this.getHeaders(),
        body: JSON.stringify(transferPayload),
      });

      const data = await response.json();
      if (!response.ok) {
        throw new Error(data.message || 'Cashfree Payout transfer failed');
      }

      return {
        success: true,
        transfer_id: transferId,
        status: data.status || 'SUCCESS',
        reference_id: data.referenceId || data.utr || transferId,
        data,
      };
    } catch (err) {
      logger.error('[Cashfree Payout] Transfer error:', err.message);
      return {
        success: false,
        transfer_id: transferId,
        status: 'FAILED',
        error: err.message,
      };
    }
  }
}

module.exports = new CashfreeService();
