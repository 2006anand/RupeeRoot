document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'recurring',
    'Recurring Bills & Income',
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-new-rec">+ Add Recurring</button>'
  );

  const recType = document.getElementById('rec-type');
  const recCat = document.getElementById('rec-category');
  const recMethod = document.getElementById('rec-method');
  RR.populateCategorySelect(recCat, 'EXPENSE');
  RR.populatePaymentSelect(recMethod);
  recType.addEventListener('change', () => RR.populateCategorySelect(recCat, recType.value));

  function openRecModal(item = null) {
    document.getElementById('rec-id').value = item?.id || '';
    document.getElementById('rec-modal-title').textContent = item ? 'Edit Recurring Item' : 'Add Recurring Item';
    document.getElementById('rec-title').value = item?.title || '';
    recType.value = item?.type || 'EXPENSE';
    RR.populateCategorySelect(recCat, recType.value);
    recCat.value = item?.category || recCat.options[0].value;
    recMethod.value = item?.paymentMethod || 'UPI';
    document.getElementById('rec-amount').value = item?.amount || '';
    document.getElementById('rec-day').value = item?.dayOfMonth || 1;
    document.getElementById('rec-due').value = item?.nextDueDate || '';
    RR.openModal('rec-modal');
  }

  document.getElementById('btn-new-rec')?.addEventListener('click', () => openRecModal());
  document.getElementById('empty-add-rec')?.addEventListener('click', () => openRecModal());

  async function loadRecurring() {
    try {
      const items = await RR.api('/api/recurring', { skipAuthRedirect: true });
      renderGrid(items || []);
    } catch (_) {
      // ignore
    }
  }

  function renderGrid(items) {
    const grid = document.getElementById('recurring-grid');
    if (!items.length) {
      grid.innerHTML = `
        <article class="rr-card" style="grid-column: 1 / -1;">
          <div class="rr-empty-state">
            <h3>No recurring items yet</h3>
            <p>Add monthly rent, subscriptions, or stipend entries to log them in one click.</p>
            <button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="empty-rec-inline">Add recurring item</button>
          </div>
        </article>`;
      document.getElementById('empty-rec-inline')?.addEventListener('click', () => openRecModal());
      return;
    }

    grid.innerHTML = items.map((r) => `
      <article class="rr-card">
        <div class="rr-card-header" style="margin-bottom:var(--space-2);">
          <h3 class="rr-card-title">${RR.escapeHtml(r.title)}</h3>
          <span class="rr-badge ${r.dueSoon ? 'rr-badge-warning' : (r.type === 'INCOME' ? 'rr-badge-income' : 'rr-badge-neutral')}">
            ${r.dueSoon ? 'Due Soon' : RR.escapeHtml(r.type)}
          </span>
        </div>
        <div class="tabular-nums" style="font-size:var(--text-xl); font-weight:800; margin-bottom:var(--space-2);">
          ${RR.formatINR(r.amount)}
        </div>
        <div class="text-secondary" style="font-size:var(--text-xs); margin-bottom:var(--space-4);">
          ${RR.escapeHtml(r.category)} &bull; ${RR.escapeHtml(r.paymentMethod)} &bull; Next due: <strong>${RR.escapeHtml(r.nextDueDate)}</strong>
        </div>
        <div style="display:flex; justify-content:flex-end; gap:var(--space-2);">
          <button type="button" class="rr-btn rr-btn-primary rr-btn-sm btn-log-rec" data-id="${r.id}">Log Now</button>
          <button type="button" class="rr-btn rr-btn-ghost rr-btn-sm btn-edit-rec" data-id="${r.id}">Edit</button>
          <button type="button" class="rr-btn rr-btn-danger rr-btn-sm btn-del-rec" data-id="${r.id}">Delete</button>
        </div>
      </article>
    `).join('');

    grid.querySelectorAll('.btn-log-rec').forEach((btn) => {
      btn.addEventListener('click', () => RR.withSubmitLock(btn, async () => {
        try {
          await RR.api(`/api/recurring/${btn.dataset.id}/log`, { method: 'POST' });
          RR.toast('Logged transaction & advanced next due date', 'success');
          await loadRecurring();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      }));
    });
    grid.querySelectorAll('.btn-edit-rec').forEach((btn) => {
      btn.addEventListener('click', () => openRecModal(items.find((x) => String(x.id) === btn.dataset.id)));
    });
    grid.querySelectorAll('.btn-del-rec').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await RR.api(`/api/recurring/${btn.dataset.id}`, { method: 'DELETE' });
          RR.toast('Recurring item deleted', 'success');
          await loadRecurring();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      });
    });
  }

  document.getElementById('rec-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('rec-id').value;
    const btn = document.getElementById('rec-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(id ? `/api/recurring/${id}` : '/api/recurring', {
          method: id ? 'PUT' : 'POST',
          body: JSON.stringify({
            title: document.getElementById('rec-title').value.trim(),
            type: recType.value,
            amount: document.getElementById('rec-amount').value,
            category: recCat.value,
            paymentMethod: recMethod.value,
            dayOfMonth: Number(document.getElementById('rec-day').value),
            nextDueDate: document.getElementById('rec-due').value || null,
            active: true
          })
        });
        RR.closeModal('rec-modal');
        RR.toast('Recurring item saved', 'success');
        await loadRecurring();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadRecurring();
});
