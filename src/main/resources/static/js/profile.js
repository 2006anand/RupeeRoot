document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth('profile', 'Profile & Settings');

  try {
    const profile = await RR.api('/api/profile', { skipAuthRedirect: true });
    document.getElementById('p-name').value = profile.fullName || '';
    document.getElementById('p-email').value = profile.email || '';
    document.getElementById('p-allowance').value = profile.monthlyAllowanceGoal ?? '';
  } catch (_) {
    // Static preview
  }

  document.getElementById('profile-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('p-save');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/profile', {
          method: 'PUT',
          body: JSON.stringify({
            fullName: document.getElementById('p-name').value.trim(),
            monthlyAllowanceGoal: document.getElementById('p-allowance').value || null
          })
        });
        RR.toast('Profile updated', 'success');
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  document.getElementById('password-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const newPass = document.getElementById('pw-new').value;
    const confirmPass = document.getElementById('pw-confirm').value;
    if (newPass !== confirmPass) {
      RR.toast('New passwords do not match', 'error');
      return;
    }
    const btn = document.getElementById('pw-save');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/profile/password', {
          method: 'PUT',
          body: JSON.stringify({
            currentPassword: document.getElementById('pw-current').value,
            newPassword: newPass
          })
        });
        document.getElementById('password-form').reset();
        RR.toast('Password changed', 'success');
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  document.getElementById('btn-seed-demo')?.addEventListener('click', () => {
    const btn = document.getElementById('btn-seed-demo');
    RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/profile/demo-data', { method: 'POST' });
        RR.toast('Sample INR data loaded! Check your Dashboard.', 'success');
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  document.getElementById('btn-delete-account')?.addEventListener('click', () => {
    RR.openModal('delete-account-modal');
  });

  document.getElementById('confirm-delete-account')?.addEventListener('click', () => {
    const btn = document.getElementById('confirm-delete-account');
    RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/profile', { method: 'DELETE', skipAuthRedirect: true });
        window.location.href = '/?auth=register';
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });
});
