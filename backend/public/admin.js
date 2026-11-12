const API = location.origin + '/api';
let pendingMfaToken = '';
let currentUser = null;
let rentals = [], payments = [], users = [], kycQueue = [], boxQueue = [], disputes = [];
const TAB_IDS = ['rentals', 'payments', 'users', 'kyc', 'box', 'disputes'];

function fmt(n) {
  return '₹' + Number(n || 0).toLocaleString('en-IN', { maximumFractionDigits: 2 });
}

function esc(s) {
  return String(s ?? '').replace(/[&<>"']/g, (c) => ({
    '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'
  }[c]));
}

function safeHref(url) {
  const s = String(url || '').trim();
  if (s.startsWith('/uploads/') || s.startsWith('https://') || s.startsWith('http://')) {
    return esc(s);
  }
  return '#';
}

function pill(status) {
  const s = (status || '').toLowerCase();
  return `<span class="pill ${esc(s)}">${esc(status || '-')}</span>`;
}

function ago(d) {
  if (!d) return '-';
  const ms = Date.now() - new Date(d).getTime();
  const h = Math.floor(ms / 3600000);
  if (h < 1) return 'just now';
  if (h < 24) return h + 'h ago';
  return Math.floor(h / 24) + 'd ago';
}

async function api(path, opts) {
  const res = await fetch(API + path, Object.assign({
    credentials: 'same-origin',
    headers: { 'Content-Type': 'application/json' },
  }, opts || {}));
  const data = await res.json().catch(() => ({}));
  if (!res.ok) throw new Error(data.error || ('Request failed: ' + res.status));
  return data;
}

function post(path, body) {
  return api(path, { method: 'POST', body: JSON.stringify(body) });
}

async function login() {
  const email = document.getElementById('email').value.trim();
  const password = document.getElementById('password').value;
  const totpCode = document.getElementById('loginTotp').value.trim();
  const msg = document.getElementById('loginMsg');
  msg.textContent = '';
  msg.className = 'error';

  try {
    if (pendingMfaToken) {
      const data = await post('/v1/users/mfa/verify-login', {
        mfa_token: pendingMfaToken,
        code: totpCode,
        useCookie: true,
      });
      pendingMfaToken = '';
      await loadAll(data.user);
      return;
    }

    const data = await post('/auth/login', {
      email,
      password,
      totpCode: totpCode || undefined,
      useCookie: true,
    });
    if (data.mfa_required && data.mfa_token) {
      pendingMfaToken = data.mfa_token;
      document.getElementById('mfaLoginWrap').classList.remove('hidden');
      document.getElementById('loginTotp').focus();
      msg.className = 'ok';
      msg.textContent = 'Enter the 6-digit code from your Authenticator app to finish login.';
      return;
    }
    await loadAll(data.user);
  } catch (e) {
    msg.textContent = e.message;
  }
}

async function loadAll(user) {
  try {
    const [stats, r, p, u, k, b, d] = await Promise.all([
      api('/v1/admin/stats'),
      api('/v1/admin/rentals'),
      api('/v1/admin/payments'),
      api('/v1/admin/users'),
      api('/v1/admin/kyc/pending'),
      api('/v1/admin/box/pending'),
      api('/v1/admin/disputes'),
    ]);
    if (user && user.email) currentUser = user;
    rentals = r; payments = p; users = u; kycQueue = k; boxQueue = b; disputes = d;
    document.getElementById('loginCard').classList.add('hidden');
    document.getElementById('app').classList.remove('hidden');
    document.getElementById('who').textContent = (currentUser?.full_name || 'Admin') + ' (' + (currentUser?.email || '') + ')';
    document.getElementById('baseInfo').textContent = 'Connected to ' + API + ' (HttpOnly cookie session)';
    renderStats(stats); renderRentals(); renderPayments(); renderUsers(); renderKyc(); renderBox(); renderDisputes();
  } catch (e) {
    document.getElementById('loginMsg').textContent = e.message.includes('Admin')
      ? 'Admin access required. Set is_admin=true on your admin account.'
      : e.message;
  }
}

async function renderMfaPanel() {
  const area = document.getElementById('mfaSetupArea');
  try {
    const status = await api('/v1/users/mfa/status');
    if (status.mfa_enabled) {
      area.innerHTML = '<strong>Authenticator 2FA is ENABLED</strong><div class="muted" style="margin-top:4px">Your admin session requires a 6-digit TOTP code on every login.</div>';
      return;
    }
    area.innerHTML = `
      <strong>Protect Admin Account with Authenticator 2FA</strong>
      <div class="muted" style="margin:4px 0 8px">Use Google Authenticator or Authy for admin sign-ins.</div>
      <button id="startMfaBtn" type="button">Generate 2FA Secret</button>
      <div id="mfaSecretBox"></div>
    `;
    document.getElementById('startMfaBtn').onclick = async () => {
      const setup = await post('/v1/users/mfa/setup', {});
      document.getElementById('mfaSecretBox').innerHTML = `
        <div style="margin-top:10px">Setup Key: <code>${esc(setup.secret)}</code></div>
        <div class="row" style="margin-top:8px">
          <div><label for="enableCode">6-Digit Code</label><input id="enableCode" type="text" maxlength="6" placeholder="123456" /></div>
          <div><button id="confirmMfaBtn" type="button">Verify &amp; Enable</button></div>
        </div>
        <div id="mfaSetupMsg"></div>
      `;
      document.getElementById('confirmMfaBtn').onclick = async () => {
        const msg = document.getElementById('mfaSetupMsg');
        try {
          const code = document.getElementById('enableCode').value.trim();
          const res = await post('/v1/users/mfa/enable', { code });
          msg.className = 'ok';
          msg.textContent = res.message || '2FA enabled.';
          setTimeout(renderMfaPanel, 800);
        } catch (err) {
          msg.className = 'error';
          msg.textContent = err.message;
        }
      };
    };
  } catch (e) {
    area.textContent = e.message;
  }
}

function renderStats(s) {
  const items = [
    ['Users', s.users], ['Active Contracts', s.active_contracts], ['Contracts', s.contracts],
    ['GMV (Paid)', fmt(s.gmv)], ['Outstanding Dues', fmt(s.outstanding_dues)],
    ['Pending KYC', s.pending_kyc], ['Pending Box', s.pending_box_verification], ['Open Disputes', s.open_disputes]
  ];
  document.getElementById('stats').innerHTML = items.map((i) => `<div class="stat"><div class="k">${esc(i[0])}</div><div class="v">${esc(i[1])}</div></div>`).join('');
}

function renderRentals() {
  const q = (document.getElementById('rentalSearch').value || '').toLowerCase();
  const rows = rentals.filter((r) => !q || [r.brand, r.model, r.lender_name, r.renter_name, r.lender_phone, r.renter_phone].join(' ').toLowerCase().includes(q));
  document.querySelector('#rentalsTable tbody').innerHTML = rows.map((r) => `<tr>
    <td><strong>${esc(r.brand)} ${esc(r.model)}</strong><div class="muted">${esc(r.id)}</div></td>
    <td>${esc(r.lender_name)}<div class="muted">${esc(r.lender_phone || '')}</div></td>
    <td>${esc(r.renter_name)}<div class="muted">${esc(r.renter_phone || '')}</div></td>
    <td class="num"><strong>${esc(r.months_given)}</strong> mahine</td>
    <td class="num">${fmt(r.monthly_rent)}</td>
    <td class="num">${fmt(r.amount_paid || r.total_paid)}</td>
    <td class="num" style="color:${Number(r.amount_due) > 0 ? '#dc2626' : '#166534'}"><strong>${fmt(r.amount_due)}</strong><div class="muted">${esc(r.due_installments || 0)} due</div></td>
    <td>${pill(r.status)}</td>
    <td>${esc((r.start_date || '').toString().slice(0, 10))}</td>
    <td>${esc((r.lock_in_end_date || '').toString().slice(0, 10))}</td>
  </tr>`).join('') || '<tr><td colspan="10" class="muted">No rentals found</td></tr>';
}

function renderPayments() {
  const q = (document.getElementById('paymentSearch').value || '').toLowerCase();
  const f = document.getElementById('payFilter').value;
  const rows = payments.filter((p) => (!f || p.status === f) && (!q || [p.brand, p.model, p.lender_name, p.renter_name, p.lender_phone, p.renter_phone].join(' ').toLowerCase().includes(q)));
  document.querySelector('#paymentsTable tbody').innerHTML = rows.map((p) => `<tr>
    <td>${esc((p.due_date || '').toString().slice(0, 10))}</td>
    <td><strong>${esc(p.brand)} ${esc(p.model)}</strong></td>
    <td>${esc(p.renter_name)}<div class="muted">${esc(p.renter_phone || '')}</div></td>
    <td>${esc(p.lender_name)}<div class="muted">${esc(p.lender_phone || '')}</div></td>
    <td class="num">${fmt(p.amount)}</td>
    <td class="num">${fmt(p.late_fee)}</td>
    <td>${pill(p.status)}<div class="muted">${p.status === 'paid' ? 'Rent de diya gaya' : (p.status === 'late' || p.status === 'failed' ? 'Rent bakaya' : 'Rent dena hai')}</div></td>
    <td>${esc((p.paid_at || '-').toString().slice(0, 19).replace('T', ' '))}</td>
  </tr>`).join('') || '<tr><td colspan="8" class="muted">No payments found</td></tr>';
}

function renderUsers() {
  const q = (document.getElementById('userSearch').value || '').toLowerCase();
  const rows = users.filter((u) => !q || [u.full_name, u.email, u.phone].join(' ').toLowerCase().includes(q));
  document.querySelector('#usersTable tbody').innerHTML = rows.map((u) => `<tr>
    <td><strong>${esc(u.full_name)}</strong><div class="muted">${esc(u.id)}</div></td>
    <td>${esc(u.email)}<div class="muted">${esc(u.phone || '')}</div></td>
    <td>${esc(u.role)} / ${esc(u.kyc_status)}${u.is_admin ? ' <span class="pill active">admin</span>' : ''}</td>
    <td class="num">${esc(u.listings_count)}</td>
    <td class="num">${esc(u.contracts_as_lender)}</td>
    <td class="num">${esc(u.contracts_as_renter)}</td>
    <td class="num">${fmt(u.rent_received)}</td>
    <td class="num">${fmt(u.rent_paid)}</td>
    <td class="num" style="color:${Number(u.rent_due) > 0 ? '#dc2626' : '#166534'}"><strong>${fmt(u.rent_due)}</strong></td>
  </tr>`).join('') || '<tr><td colspan="9" class="muted">No users found</td></tr>';
}

function docLink(url, label) {
  if (!url) return '<span class="muted">not uploaded</span>';
  const href = safeHref(url);
  if (href === '#') return '<span class="muted">invalid link</span>';
  return `<a href="${href}" target="_blank" rel="noopener noreferrer">${esc(label)}</a>`;
}

function renderKyc() {
  document.querySelector('#kycTable tbody').innerHTML = kycQueue.map((u) => `<tr>
    <td><strong>${esc(u.full_name || u.email)}</strong><div class="muted">${esc(u.id)}</div></td>
    <td>${esc(u.email)}<div class="muted">${esc(u.phone || '')}</div></td>
    <td>${docLink(u.kyc_document_url, 'Document')} · ${docLink(u.kyc_selfie_url, 'Selfie')}</td>
    <td>${esc(ago(u.created_at))}</td>
    <td>
      <button data-kyc="${esc(u.id)}" data-status="verified">Verify</button>
      <button class="secondary" data-kyc="${esc(u.id)}" data-status="rejected">Reject</button>
    </td>
  </tr>`).join('') || '<tr><td colspan="5" class="muted">No pending KYC — sab verified hain</td></tr>';
}

function renderBox() {
  document.querySelector('#boxTable tbody').innerHTML = boxQueue.map((l) => `<tr>
    <td><strong>${esc(l.brand)} ${esc(l.model)}</strong><div class="muted">${esc(l.id)}</div></td>
    <td>${esc(l.imei || '-')}</td>
    <td>${docLink(l.box_photo_url, 'View photo')}</td>
    <td class="muted">${esc(l.lender_id)}</td>
    <td>
      <button data-box="${esc(l.id)}" data-status="approved">Approve</button>
      <button class="secondary" data-box="${esc(l.id)}" data-status="rejected">Reject</button>
    </td>
  </tr>`).join('') || '<tr><td colspan="5" class="muted">No pending box verifications</td></tr>';
}

function renderDisputes() {
  document.querySelector('#disputesTable tbody').innerHTML = disputes.map((d) => `<tr>
    <td><strong>${esc(d.reason)}</strong>${d.description ? `<div class="muted">${esc(d.description)}</div>` : ''}</td>
    <td class="muted">${esc(d.contract_id)}</td>
    <td class="muted">${esc(d.raised_by || d.reporter_id || '-')}</td>
    <td>${pill(d.status)}</td>
    <td>${esc(ago(d.created_at))}</td>
    <td>
      ${d.status === 'open'
        ? `<button data-dispute="${esc(d.id)}" data-outcome="resolved">Resolve</button>
           <button class="secondary" data-dispute="${esc(d.id)}" data-outcome="rejected">Reject</button>`
        : '<span class="muted">closed</span>'}
    </td>
  </tr>`).join('') || '<tr><td colspan="6" class="muted">No disputes</td></tr>';
}

document.addEventListener('click', async (e) => {
  const b = e.target.closest('button[data-kyc],button[data-box],button[data-dispute]');
  if (!b) return;
  b.disabled = true;
  try {
    if (b.dataset.kyc) {
      const reason = b.dataset.status === 'rejected' ? (prompt('Rejection reason (optional)') || '') : '';
      await post('/v1/admin/kyc/' + encodeURIComponent(b.dataset.kyc) + '/review', { status: b.dataset.status, reason });
    } else if (b.dataset.box) {
      const note = b.dataset.status === 'rejected' ? (prompt('Rejection note (optional)') || '') : '';
      await post('/v1/admin/listings/' + encodeURIComponent(b.dataset.box) + '/box-verification', { status: b.dataset.status, note });
    } else if (b.dataset.dispute) {
      const resolution = prompt('Resolution note (optional)') || '';
      await post('/v1/admin/disputes/' + encodeURIComponent(b.dataset.dispute) + '/resolve', { resolution, outcome: b.dataset.outcome });
    }
    await loadAll(currentUser);
  } catch (err) {
    alert(err.message);
    b.disabled = false;
  }
});

document.getElementById('loginBtn').onclick = login;
document.getElementById('logoutBtn').onclick = async () => {
  try { await post('/v1/users/logout', {}); } catch (_) {}
  location.reload();
};
document.getElementById('refreshBtn').onclick = () => loadAll(currentUser);
document.getElementById('mfaToggleBtn').onclick = () => {
  const p = document.getElementById('mfaPanel');
  p.classList.toggle('hidden');
  if (!p.classList.contains('hidden')) renderMfaPanel();
};
document.querySelectorAll('.tab').forEach((t) => {
  t.onclick = () => {
    document.querySelectorAll('.tab').forEach((x) => x.classList.remove('active'));
    t.classList.add('active');
    TAB_IDS.forEach((id) => document.getElementById('tab-' + id).classList.toggle('hidden', id !== t.dataset.tab));
  };
});
['rentalSearch', 'paymentSearch', 'userSearch', 'payFilter'].forEach((id) => {
  document.getElementById(id).addEventListener('input', () => { renderRentals(); renderPayments(); renderUsers(); });
});

(async function resumeSession() {
  try {
    const me = await api('/v1/users/me');
    if (me && me.is_admin) await loadAll(me);
  } catch (_) {}
})();

