const https = require('https');
const logger = require('../config/logger');

const BREVO_HOST = 'api.brevo.com';
const BREVO_PATH = '/v3/smtp/email';

/**
 * Send a transactional email via Brevo (formerly Sendinblue) REST API v3.
 * Free tier: 300 emails/day (~9,000/month).
 * Requires BREVO_API_KEY and a verified BREVO_SENDER_EMAIL in environment variables.
 */
async function sendBrevoEmail({ toEmail, toName = '', subject, htmlContent, textContent = '' }) {
  const apiKey = (process.env.BREVO_API_KEY || '').trim();
  const senderEmail = (process.env.BREVO_SENDER_EMAIL || 'no-reply@phonerent.app').trim();
  const senderName = (process.env.BREVO_SENDER_NAME || 'PhoneRent Support').trim();

  if (!apiKey) {
    logger.warn('BREVO_API_KEY is not configured; skipping live Brevo email send.');
    return {
      delivered: false,
      provider: 'brevo',
      mode: 'unconfigured',
      reason: 'BREVO_API_KEY is not configured in environment variables.',
    };
  }

  const payload = JSON.stringify({
    sender: { name: senderName, email: senderEmail },
    to: [{ email: toEmail, ...(toName ? { name: toName } : {}) }],
    subject,
    htmlContent,
    ...(textContent ? { textContent } : {}),
  });

  return new Promise((resolve, reject) => {
    const req = https.request(
      {
        hostname: BREVO_HOST,
        path: BREVO_PATH,
        method: 'POST',
        headers: {
          'api-key': apiKey,
          'Content-Type': 'application/json',
          Accept: 'application/json',
          'Content-Length': Buffer.byteLength(payload),
        },
      },
      (res) => {
        let data = '';
        res.on('data', (chunk) => {
          data += chunk;
        });
        res.on('end', () => {
          const status = res.statusCode || 500;
          let parsed = {};
          try {
            parsed = data ? JSON.parse(data) : {};
          } catch {
            parsed = { raw: data };
          }
          if (status >= 200 && status < 300) {
            logger.info(`Brevo email sent to ${toEmail} (messageId=${parsed.messageId || 'n/a'})`);
            resolve({
              delivered: true,
              provider: 'brevo',
              messageId: parsed.messageId || null,
            });
          } else {
            const msg = parsed.message || `Brevo API error HTTP ${status}`;
            logger.error(`Brevo email failed (${status}): ${msg}`);
            const err = new Error(msg);
            err.statusCode = status;
            err.response = parsed;
            reject(err);
          }
        });
      }
    );

    req.on('error', (err) => {
      logger.error(`Brevo network error: ${err.message}`);
      reject(err);
    });

    req.setTimeout(15000, () => {
      req.destroy(new Error('Brevo API request timed out'));
    });

    req.write(payload);
    req.end();
  });
}

/**
 * Send branded 6-digit Password Reset OTP email via Brevo.
 */
async function sendPasswordResetOtpEmail({ toEmail, fullName = 'User', otp, expiryMinutes = 15 }) {
  const safeName = String(fullName || 'User').replace(/[<>&"]/g, '');
  const subject = `${otp} is your PhoneRent password reset code`;
  const textContent =
    `Hi ${safeName},\n\n` +
    `We received a request to reset your PhoneRent account password.\n` +
    `Your 6-digit password reset code is: ${otp}\n\n` +
    `This code expires in ${expiryMinutes} minutes. If you did not request this, you can safely ignore this email.\n\n` +
    `— PhoneRent Security Team`;

  const htmlContent = `
<!DOCTYPE html>
<html>
<head><meta charset="utf-8" /></head>
<body style="margin:0;padding:0;background-color:#f8fafc;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif;">
  <table role="presentation" width="100%" cellspacing="0" cellpadding="0" style="padding:32px 16px;">
    <tr>
      <td align="center">
        <table role="presentation" width="100%" style="max-width:480px;background:#ffffff;border:1px solid #e2e8f0;border-radius:16px;overflow:hidden;">
          <tr>
            <td style="background:#0f172a;padding:24px 28px;text-align:center;">
              <div style="font-size:20px;font-weight:800;color:#ffffff;letter-spacing:0.3px;">PhoneRent</div>
              <div style="font-size:12px;color:#94a3b8;margin-top:4px;">Account Security &amp; Password Recovery</div>
            </td>
          </tr>
          <tr>
            <td style="padding:28px;">
              <p style="margin:0 0 12px;font-size:15px;color:#0f172a;font-weight:600;">Hi ${safeName},</p>
              <p style="margin:0 0 20px;font-size:14px;line-height:1.6;color:#475569;">
                We received a request to reset the password for your PhoneRent account. Enter the 6-digit verification code below in the app:
              </p>
              <div style="background:#f1f5f9;border:2px dashed #0f172a;border-radius:12px;padding:18px;text-align:center;margin:0 0 20px;">
                <span style="font-size:32px;font-weight:900;letter-spacing:8px;color:#0f172a;font-family:monospace;">${otp}</span>
              </div>
              <p style="margin:0 0 12px;font-size:13px;color:#64748b;line-height:1.5;">
                This code is valid for <strong>${expiryMinutes} minutes</strong> and can only be used once.
              </p>
              <p style="margin:0;font-size:12px;color:#94a3b8;line-height:1.5;">
                If you didn't request a password reset, please ignore this email — your password will remain unchanged.
              </p>
            </td>
          </tr>
          <tr>
            <td style="background:#f8fafc;border-top:1px solid #e2e8f0;padding:14px 28px;text-align:center;font-size:11px;color:#94a3b8;">
              &copy; ${new Date().getFullYear()} PhoneRent · Automated Security Email via Brevo
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`;

  return sendBrevoEmail({
    toEmail,
    toName: safeName,
    subject,
    htmlContent,
    textContent,
  });
}

module.exports = {
  sendBrevoEmail,
  sendPasswordResetOtpEmail,
};

