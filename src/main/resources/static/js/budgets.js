document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'budgets',
    'Monthly Budgets',
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-new-budget">+ Set Budget</button>'
  );

  const MONTHS = [
    'January', 'February', 'March', 'April', 'May', 'June',
    'July', 'August', 'September', 'October', 'November', 'December'
  ];

  const now = new Date();
  const fMonth = document.getElementById('b-month');
  const fYear = document.getElementById('b-year');
  const mMonth = document.getElementById('budget-month');
  const mYear = document.getElementById('budget-year');
  const mCat = document.getElementById('budget-category');

  const monthOpts = MONTHS.map((m, i) => `<option value="${i + 1}">${m}</option>`).join('');
  fMonth.innerHTML = monthOpts;
  mMonth.innerHTML = monthOpts;
  fMonth.value = String(now.getMonth() + 1);
  fYear.value = String(now.getFullYear());
  RR.populateCategorySelect(mCat, 'EXPENSE');

  function openBudgetModal(budget = null) {
    document.getElementById('budget-id').value = budget?.id || '';
    document.getElementById('budget-modal-title').textContent = budget ? 'Edit Budget' : 'Set Category Budget';
    mCat.value = budget?.category || RR.CATEGORIES.EXPENSE[0];
    mCat.disabled = Boolean(budget);
    mMonth.value = String(budget?.budgetMonth || fMonth.value);
    mYear.value = String(budget?.budgetYear || fYear.value);
    document.getElementById('budget-limit').value = budget?.limitAmount || '';
    RR.openModal('budget-modal');
  }

  document.getElementById('btn-new-budget')?.addEventListener('click', () => openBudgetModal());
  document.querySelectorAll('.btn-open-budget').forEach((b) => b.addEventListener('click', () => openBudgetModal()));

  async function loadBudgets() {
    try {
      const items = await RR.api(`/api/budgets?month=${fMonth.value}&year=${fYear.value}`, { skipAuthRedirect: true });
      renderBudgets(items || []);
    } catch (_) {
      // Static preview state
    }
  }

  function renderBudgets(items) {
    const grid = document.getElementById('budgets-grid');
    if (!items.length) {
      grid.innerHTML = `
        <article class="rr-card" style="grid-column: 1 / -1;">
          <div class="rr-empty-state">
            <h3>No budgets set for this month</h3>
            <p>Create category limits to track remaining allowance and get early warnings.</p>
            <button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="empty-create-budget">Create budget</button>
          </div>
        </article>`;
      document.getElementById('empty-create-budget')?.addEventListener('click', () => openBudgetModal());
      return;
    }

    grid.innerHTML = items.map((b) => {
      const badgeCls = b.alertLevel === 'EXCEEDED' ? 'rr-badge-expense' : (b.alertLevel === 'WARNING' ? 'rr-badge-warning' : 'rr-badge-income');
      const fillCls = b.alertLevel === 'EXCEEDED' ? 'exceeded' : (b.alertLevel === 'WARNING' ? 'warning' : '');
      const pct = Math.min(100, Number(b.utilizationPercent || 0));
      return `
        <article class="rr-card">
          <div class="rr-card-header" style="margin-bottom:var(--space-2);">
            <h3 class="rr-card-title">${RR.escapeHtml(b.category)}</h3>
            <span class="rr-badge ${badgeCls}">${RR.escapeHtml(b.alertLevel)} (${b.utilizationPercent}%)</span>
          </div>
          <div class="tabular-nums" style="font-size:var(--text-xl); font-weight:800; margin-bottom:var(--space-2);">
            ${RR.formatINR(b.spent)} <span class="text-muted" style="font-size:var(--text-sm); font-weight:500;">/ ${RR.formatINR(b.limitAmount)}</span>
          </div>
          <div class="rr-progress" style="margin-bottom:var(--space-3);">
            <div class="rr-progress-fill ${fillCls}" style="width:${pct}%"></div>
          </div>
          <div style="display:flex; justify-content:space-between; align-items:center; font-size:var(--text-xs);" class="text-secondary">
            <span>Remaining: <strong class="tabular-nums">${RR.formatINR(b.remaining)}</strong></span>
            <div>
              <button type="button" class="rr-btn rr-btn-ghost rr-btn-sm btn-edit-b" data-id="${b.id}">Edit</button>
              <button type="button" class="rr-btn rr-btn-danger rr-btn-sm btn-del-b" data-id="${b.id}">Delete</button>
            </div>
          </div>
        </article>`;
    }).join('');

    grid.querySelectorAll('.btn-edit-b').forEach((btn) => {
      btn.addEventListener('click', () => openBudgetModal(items.find((x) => String(x.id) === btn.dataset.id)));
    });
    grid.querySelectorAll('.btn-del-b').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await RR.api(`/api/budgets/${btn.dataset.id}`, { method: 'DELETE' });
          RR.toast('Budget deleted', 'success');
          await loadBudgets();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      });
    });
  }

  fMonth.addEventListener('change', loadBudgets);
  fYear.addEventListener('change', loadBudgets);

  function shiftMonth(delta) {
    let m = Number(fMonth.value) + delta;
    let y = Number(fYear.value);
    if (m < 1) { m = 12; y -= 1; }
    if (m > 12) { m = 1; y += 1; }
    fMonth.value = String(m);
    fYear.value = String(y);
    loadBudgets();
  }
  document.getElementById('b-prev-month')?.addEventListener('click', () => shiftMonth(-1));
  document.getElementById('b-next-month')?.addEventListener('click', () => shiftMonth(1));

  document.getElementById('budget-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('budget-id').value;
    const btn = document.getElementById('budget-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(id ? `/api/budgets/${id}` : '/api/budgets', {
          method: id ? 'PUT' : 'POST',
          body: JSON.stringify({
            category: mCat.value,
            budgetMonth: Number(mMonth.value),
            budgetYear: Number(mYear.value),
            limitAmount: document.getElementById('budget-limit').value
          })
        });
        RR.closeModal('budget-modal');
        RR.toast('Budget saved', 'success');
        await loadBudgets();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadBudgets();
});
