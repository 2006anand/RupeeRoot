document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'goals',
    'Savings Goals',
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-new-goal">+ New Goal</button>'
  );

  function openGoalModal(goal = null) {
    document.getElementById('goal-id').value = goal?.id || '';
    document.getElementById('goal-modal-title').textContent = goal ? 'Edit Savings Goal' : 'Create Savings Goal';
    document.getElementById('goal-name').value = goal?.name || '';
    document.getElementById('goal-target').value = goal?.targetAmount || '';
    document.getElementById('goal-current').value = goal?.currentAmount ?? '0';
    document.getElementById('goal-date').value = goal?.targetDate || '';
    document.getElementById('goal-status').value = goal?.status || 'ACTIVE';
    document.getElementById('goal-emergency').checked = goal?.goalType === 'EMERGENCY_FUND';
    RR.openModal('goal-modal');
  }

  document.getElementById('btn-new-goal')?.addEventListener('click', () => openGoalModal());
  document.getElementById('empty-add-goal')?.addEventListener('click', () => openGoalModal());

  async function loadGoals() {
    try {
      const items = await RR.api('/api/goals', { skipAuthRedirect: true });
      renderGoals(items || []);
    } catch (_) {
      // Static preview
    }
  }

  function renderGoals(items) {
    const grid = document.getElementById('goals-grid');
    if (!items.length) {
      grid.innerHTML = `
        <article class="rr-card" style="grid-column: 1 / -1;">
          <div class="rr-empty-state">
            <h3>No savings goals yet</h3>
            <p>Set a target amount and target date to build consistent savings habits.</p>
            <button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="empty-goal-inline">Create goal</button>
          </div>
        </article>`;
      document.getElementById('empty-goal-inline')?.addEventListener('click', () => openGoalModal());
      return;
    }

    grid.innerHTML = items.map((g) => {
      const pct = Math.min(100, Number(g.progressPercent || 0));
      const badgeCls = g.status === 'COMPLETED' ? 'rr-badge-income' : (g.status === 'PAUSED' ? 'rr-badge-warning' : 'rr-badge-info');
      const efBadge = g.goalType === 'EMERGENCY_FUND' ? '<span class="rr-badge rr-badge-income">Emergency Fund</span>' : '';
      return `
        <article class="rr-card">
          <div class="rr-card-header" style="margin-bottom:var(--space-2);">
            <h3 class="rr-card-title">${RR.escapeHtml(g.name)}</h3>
            <div style="display:flex; gap:4px; flex-wrap:wrap;">${efBadge}<span class="rr-badge ${badgeCls}">${RR.escapeHtml(g.status)}</span></div>
          </div>
          <div class="tabular-nums" style="font-size:var(--text-xl); font-weight:800; margin-bottom:var(--space-2);">
            ${RR.formatINR(g.currentAmount)} <span class="text-muted" style="font-size:var(--text-sm); font-weight:500;">/ ${RR.formatINR(g.targetAmount)}</span>
          </div>
          <div class="rr-progress" style="margin-bottom:var(--space-2);">
            <div class="rr-progress-fill ${g.status === 'COMPLETED' ? 'complete' : ''}" style="width:${pct}%"></div>
          </div>
          <div style="display:flex; justify-content:space-between; font-size:var(--text-xs);" class="text-secondary">
            <span>${g.progressPercent}% funded</span>
            <span>${g.targetDate ? 'Target: ' + RR.escapeHtml(g.targetDate) : 'No deadline'}</span>
          </div>
          <div style="display:flex; justify-content:flex-end; gap:var(--space-2); margin-top:var(--space-4);">
            <button type="button" class="rr-btn rr-btn-primary rr-btn-sm btn-gp" data-id="${g.id}">+ Progress</button>
            <button type="button" class="rr-btn rr-btn-ghost rr-btn-sm btn-edit-g" data-id="${g.id}">Edit</button>
            <button type="button" class="rr-btn rr-btn-danger rr-btn-sm btn-del-g" data-id="${g.id}">Delete</button>
          </div>
        </article>`;
    }).join('');

    grid.querySelectorAll('.btn-gp').forEach((btn) => {
      btn.addEventListener('click', () => {
        document.getElementById('gp-id').value = btn.dataset.id;
        document.getElementById('gp-amount').value = '';
        RR.openModal('goal-progress-modal');
      });
    });
    grid.querySelectorAll('.btn-edit-g').forEach((btn) => {
      btn.addEventListener('click', () => openGoalModal(items.find((x) => String(x.id) === btn.dataset.id)));
    });
    grid.querySelectorAll('.btn-del-g').forEach((btn) => {
      btn.addEventListener('click', async () => {
        try {
          await RR.api(`/api/goals/${btn.dataset.id}`, { method: 'DELETE' });
          RR.toast('Goal deleted', 'success');
          await loadGoals();
        } catch (err) {
          RR.toast(err.message, 'error');
        }
      });
    });
  }

  document.getElementById('goal-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('goal-id').value;
    const btn = document.getElementById('goal-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(id ? `/api/goals/${id}` : '/api/goals', {
          method: id ? 'PUT' : 'POST',
          body: JSON.stringify({
            name: document.getElementById('goal-name').value.trim(),
            targetAmount: document.getElementById('goal-target').value,
            currentAmount: document.getElementById('goal-current').value,
            targetDate: document.getElementById('goal-date').value || null,
            status: document.getElementById('goal-status').value,
            goalType: document.getElementById('goal-emergency').checked ? 'EMERGENCY_FUND' : 'OTHER'
          })
        });
        RR.closeModal('goal-modal');
        RR.toast('Goal saved', 'success');
        await loadGoals();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  document.getElementById('goal-progress-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('gp-id').value;
    const btn = document.getElementById('gp-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(`/api/goals/${id}/progress`, {
          method: 'PATCH',
          body: JSON.stringify({
            mode: document.getElementById('gp-mode').value,
            amount: document.getElementById('gp-amount').value
          })
        });
        RR.closeModal('goal-progress-modal');
        RR.toast('Progress updated', 'success');
        await loadGoals();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadGoals();
});
