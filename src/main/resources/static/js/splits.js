document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'splits',
    'Split & IOUs',
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-new-split">+ Add Split</button>'
  );

  function openSplitModal() {
    document.getElementById('split-form').reset();
    document.getElementById('sp-date').value = RR.todayISO();
    RR.openModal('split-modal');
  }

  document.getElementById('btn-new-split')?.addEventListener('click', openSplitModal);
  document.getElementById('empty-add-split')?.addEventListener('click', openSplitModal);

  async function loadSplits() {
    try {
      const data = await RR.api('/api/splits', { skipAuthRedirect: true });
      document.getElementById('sp-owed-to-me').textContent = RR.formatINR(data.owedToMeTotal);
      document.getElementById('sp-i-owe').textContent = RR.formatINR(data.iOweTotal);
      document.getElementById('sp-net').textContent = RR.formatINR(data.netBalance);
      renderList(data.items || []);
    } catch (_) {
      // ignore
    }
  }

  function renderList(items) {
    const box = document.getElementById('splits-list');
    if (!items.length) {
      box.innerHTML = `
        <div class="rr-empty-state">
          <h3>No shared splits yet</h3>
          <p>Track shared hostel bills, trips, and dinners with friends here.</p>
          <button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="empty-split-inline">Add split</button>
        </div>`;
      document.getElementById('empty-split-inline')?.addEventListener('click', openSplitModal);
      return;
    }

    box.innerHTML = `
      <div class="rr-table-wrap">
        <table class="rr-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Friend</th>
              <th>Type</th>
              <th>Description</th>
              <th>Status</th>
              <th class="num">Amount</th>
              <th style="text-align:right;">Actions</th>
            </tr>
          </thead>
          <tbody>
            ${items.map((s) => `
              <tr>
                <td>${RR.escapeHtml(s.expenseDate)}</td>
                <td><strong>${RR.escapeHtml(s.friendName)}</strong></td>
                <td><span class="rr-badge ${s.direction === 'OWED_TO_ME' ? 'rr-badge-income' : 'rr-badge-expense'}">${s.direction === 'OWED_TO_ME' ? 'Owes me' : 'I owe'}</span></td>
                <td>${RR.escapeHtml(s.description)}</td>
                <td><span class="rr-badge ${s.settled ? 'rr-badge-neutral' : 'rr-badge-warning'}">${s.settled ? 'Settled' : 'Open'}</span></td>
                <td class="num">${RR.formatINR(s.amount)}</td>
                <td style="text-align:right; white-space:nowrap;">
                  ${!s.settled ? `<button type="button" class="rr-btn rr-btn-primary rr-btn-sm btn-settle" data-id="${s.id}">Settle &amp; Log</button>` : ''}
                  <button type="button" class="rr-btn rr-btn-danger rr-btn-sm btn-del-sp" data-id="${s.id}">Delete</button>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;

    box.querySelectorAll('.btn-settle').forEach((btn) => {
      btn.addEventListener('click', () => RR.withSubmitLock(btn, async () => {
        try {
          await RR.api(`/api/splits/${btn.dataset.id}/settle`, {
            method: 'POST',
            body: JSON.stringify({ recordTransaction: true, paymentMethod: 'UPI' })
          });
          RR.toast('Settled and logged to transactions', 'success');
          await loadSplits();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      }));
    });
    box.querySelectorAll('.btn-del-sp').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await RR.api(`/api/splits/${btn.dataset.id}`, { method: 'DELETE' });
          RR.toast('Split deleted', 'success');
          await loadSplits();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      });
    });
  }

  document.getElementById('split-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('sp-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/splits', {
          method: 'POST',
          body: JSON.stringify({
            friendName: document.getElementById('sp-friend').value.trim(),
            direction: document.getElementById('sp-direction').value,
            amount: document.getElementById('sp-amount').value,
            expenseDate: document.getElementById('sp-date').value,
            description: document.getElementById('sp-desc').value.trim()
          })
        });
        RR.closeModal('split-modal');
        RR.toast('Split saved', 'success');
        await loadSplits();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadSplits();
});
