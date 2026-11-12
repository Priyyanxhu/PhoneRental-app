const form = document.getElementById('deleteForm');
const msg = document.getElementById('statusMsg');
const btn = document.getElementById('submitBtn');
const totpRow = document.getElementById('totpRow');
const totpInput = document.getElementById('totpCode');

function showMsg(text, kind) {
  msg.textContent = text;
  msg.className = 'msg ' + kind;
}

form.addEventListener('submit', async (e) => {
  e.preventDefault();
  const email = document.getElementById('email').value.trim();
  const password = document.getElementById('password').value;
  const confirmText = document.getElementById('confirmText').value.trim();
  const totpCode = totpInput ? totpInput.value.trim() : '';

  if (confirmText !== 'DELETE') {
    showMsg('Please type DELETE in uppercase to confirm permanent account deletion.', 'error');
    return;
  }

  btn.disabled = true;
  showMsg('Verifying credentials...', 'ok');

  try {
    const loginRes = await fetch('/api/v1/users/login', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ email, password, totpCode: totpCode || undefined }),
    });
    const loginJson = await loginRes.json().catch(() => ({}));
    if (loginJson.mfa_required) {
      if (totpRow) totpRow.style.display = 'block';
      showMsg('Enter your 6-digit Authenticator code below and click Delete again.', 'error');
      btn.disabled = false;
      return;
    }
    if (!loginRes.ok || !loginJson.token) {
      showMsg(loginJson.error || 'Invalid email or password.', 'error');
      btn.disabled = false;
      return;
    }

    const delRes = await fetch('/api/v1/users/me', {
      method: 'DELETE',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + loginJson.token,
      },
      body: JSON.stringify({ password }),
    });
    const delJson = await delRes.json().catch(() => ({}));
    if (!delRes.ok) {
      showMsg(delJson.error || 'Could not delete account right now.', 'error');
      btn.disabled = false;
      return;
    }

    showMsg(delJson.message || 'Your PhoneRent account has been permanently deleted.', 'ok');
    form.reset();
  } catch (err) {
    showMsg('Network error while contacting PhoneRent server. Please retry.', 'error');
  } finally {
    btn.disabled = false;
  }
});

