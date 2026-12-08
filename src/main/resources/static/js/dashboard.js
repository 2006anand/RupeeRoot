document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'dashboard',
    'Dashboard',
    '<button type="button" class="rr-btn rr-btn-secondary rr-btn-sm" id="btn-add-income">+ Income</button>' +
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-add-expense">+ Expense</button>'
  );

  const qType = document.getElementById('q-type');
  const qCat = document.getElementById('q-category');
  const qMethod = document.getElementById('q-method');
  const qDate = document.getElementById('q-date');

  RR.populatePaymentSelect(qMethod);
  const openQuick = (type) => {
    qType.value = type;
    RR.populateCategorySelect(qCat, type);
    qDate.value = RR.todayISO();
    document.getElementById('quick-tx-title').textContent = type === 'INCOME' ? 'Add Income' : 'Add Expense';
    RR.openModal('quick-tx-modal');
  };

  qType?.addEventListener('change', () => RR.populateCategorySelect(qCat, qType.value));
  document.getElementById('btn-add-income')?.addEventListener('click', () => openQuick('INCOME'));
  document.getElementById('btn-add-expense')?.addEventListener('click', () => openQuick('EXPENSE'));

  let monthlyChart = null;
  const radialChart = RRRadialExpenseChart.mount('dash-radial-expense-card', { defaultPeriod: 'MONTHLY' });

  async function loadDashboard() {
    try {
      const [summary, monthly, recent, budgets, goals, recurring, healthScore] = await Promise.all([
        RR.api('/api/analytics/summary', { skipAuthRedirect: true }),
        RR.api('/api/analytics/monthly?months=6', { skipAuthRedirect: true }),
        RR.api('/api/transactions?size=5&sort=transactionDate,desc', { skipAuthRedirect: true }),
        RR.api(`/api/budgets?month=${new Date().getMonth() + 1}&year=${new Date().getFullYear()}`, { skipAuthRedirect: true }),
        RR.api('/api/goals', { skipAuthRedirect: true }),
        RR.api('/api/recurring', { skipAuthRedirect: true }),
        RR.api('/api/health-score', { skipAuthRedirect: true }).catch(() => null),
        radialChart ? radialChart.load() : Promise.resolve()
      ]);

      document.getElementById('kpi-balance').textContent = RR.formatINR(summary.totalBalance);
      document.getElementById('kpi-income').textContent = RR.formatINR(summary.monthlyIncome);
      document.getElementById('kpi-expenses').textContent = RR.formatINR(summary.monthlyExpenses);
      document.getElementById('kpi-savings').textContent = RR.formatINR(summary.monthlySavings);
      document.getElementById('kpi-daily-safe').textContent = RR.formatINR(summary.dailySafeToSpend);

      renderHealthCard(healthScore);
      renderMonthlyChart(monthly || []);
      renderRecent(recent?.content || []);
      renderBudgets(budgets || []);
      renderGoals(goals || []);
      renderRecurring(recurring || []);
    } catch (_) {
      // Static preview or initial empty state before backend starts
    }
  }

  function renderHealthCard(hs) {
    if (!hs) return;
    const scoreEl = document.getElementById('dash-hs-score');
    const badgeEl = document.getElementById('dash-hs-badge');
    const subEl = document.getElementById('dash-hs-sub');
    if (hs.score === null || hs.score === undefined) {
      scoreEl.textContent = '--';
      badgeEl.className = 'rr-badge rr-badge-neutral';
      badgeEl.textContent = 'Need history';
      subEl.textContent = (hs.warnings && hs.warnings[0]) || 'Add at least 1 full month of transactions.';
      return;
    }
    const bandStyles = {
      EXCELLENT: ['Excellent', 'rr-badge-income'],
      GOOD: ['Good', 'rr-badge-info'],
      FAIR: ['Fair', 'rr-badge-warning'],
      NEEDS_ATTENTION: ['Needs Attention', 'rr-badge-expense']
    };
    const [label, cls] = bandStyles[hs.band] || ['Scored', 'rr-badge-info'];
    scoreEl.textContent = `${hs.score}/100`;
    badgeEl.className = `rr-badge ${cls}`;
    badgeEl.textContent = label;
    subEl.textContent = (hs.tips && hs.tips[0]?.message) || 'View full component breakdown and personalized tips.';
  }

  function renderMonthlyChart(points) {
    const wrap = document.getElementById('monthly-chart-wrap');
    const empty = document.getElementById('monthly-chart-empty');
    const hasValues = points.some((p) => Number(p.income) > 0 || Number(p.expenses) > 0);
    if (!hasValues || typeof Chart === 'undefined') {
      wrap.style.display = 'none';
      empty.style.display = 'block';
      return;
    }
    wrap.style.display = 'block';
    empty.style.display = 'none';
    monthlyChart?.destroy();
    monthlyChart = new Chart(document.getElementById('dash-monthly-chart'), {
      type: 'bar',
      data: {
        labels: points.map((p) => p.label),
        datasets: [
          { label: 'Income', data: points.map((p) => p.income), backgroundColor: '#1F8A68', borderRadius: 6 },
          { label: 'Expenses', data: points.map((p) => p.expenses), backgroundColor: '#C94A5A', borderRadius: 6 }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } },
        scales: { y: { beginAtZero: true } }
      }
    });
  }

  function renderRecent(items) {
    const box = document.getElementById('dash-recent-list');
    if (!items.length) return;
    box.innerHTML = `
      <div class="rr-table-wrap">
        <table class="rr-table">
          <thead><tr><th>Date</th><th>Category</th><th>Description</th><th class="num">Amount</th></tr></thead>
          <tbody>
            ${items.map((t) => `
              <tr>
                <td>${RR.escapeHtml(t.transactionDate)}</td>
                <td><span class="rr-badge ${t.type === 'INCOME' ? 'rr-badge-income' : 'rr-badge-expense'}">${RR.escapeHtml(t.category)}</span></td>
                <td>${RR.escapeHtml(t.description || '-')}</td>
                <td class="num ${t.type === 'INCOME' ? 'text-income' : 'text-expense'}">${t.type === 'INCOME' ? '+' : '-'}${RR.formatINR(t.amount)}</td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;
  }

  function renderBudgets(items) {
    const box = document.getElementById('dash-budgets-list');
    if (!items.length) return;
    box.innerHTML = `<div class="rr-stack" style="gap:var(--space-3);">
      ${items.slice(0, 4).map((b) => {
        const cls = b.alertLevel === 'EXCEEDED' ? 'exceeded' : (b.alertLevel === 'WARNING' ? 'warning' : '');
        const pct = Math.min(100, Number(b.utilizationPercent || 0));
        return `
          <div>
            <div style="display:flex; justify-content:space-between; font-size:var(--text-sm); margin-bottom:4px;">
              <strong>${RR.escapeHtml(b.category)}</strong>
              <span class="tabular-nums">${RR.formatINR(b.spent)} / ${RR.formatINR(b.limitAmount)} (${b.utilizationPercent}%)</span>
            </div>
            <div class="rr-progress"><div class="rr-progress-fill ${cls}" style="width:${pct}%"></div></div>
          </div>
        `;
      }).join('')}
    </div>`;
  }

  function renderGoals(items) {
    const box = document.getElementById('dash-goals-list');
    if (!items.length) return;
    box.innerHTML = `<div class="rr-stack" style="gap:var(--space-3);">
      ${items.slice(0, 4).map((g) => {
        const pct = Math.min(100, Number(g.progressPercent || 0));
        return `
          <div>
            <div style="display:flex; justify-content:space-between; font-size:var(--text-sm); margin-bottom:4px;">
              <strong>${RR.escapeHtml(g.name)}</strong>
              <span class="tabular-nums">${RR.formatINR(g.currentAmount)} / ${RR.formatINR(g.targetAmount)} (${g.progressPercent}%)</span>
            </div>
            <div class="rr-progress"><div class="rr-progress-fill ${g.status === 'COMPLETED' ? 'complete' : ''}" style="width:${pct}%"></div></div>
          </div>
        `;
      }).join('')}
    </div>`;
  }

  function renderRecurring(items) {
    const box = document.getElementById('dash-recurring-list');
    if (!items.length) return;
    box.innerHTML = `<div class="rr-stack" style="gap:var(--space-3);">
      ${items.slice(0, 4).map((r) => `
        <div style="display:flex; justify-content:space-between; align-items:center; gap:var(--space-3); font-size:var(--text-sm);">
          <div>
            <strong>${RR.escapeHtml(r.title)}</strong>
            <div class="text-muted" style="font-size:var(--text-xs);">Due ${RR.escapeHtml(r.nextDueDate)}</div>
          </div>
          <span class="tabular-nums" style="font-weight:700;">${RR.formatINR(r.amount)}</span>
        </div>
      `).join('')}
    </div>`;
  }

  document.getElementById('quick-tx-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const btn = document.getElementById('q-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api('/api/transactions', {
          method: 'POST',
          body: JSON.stringify({
            type: qType.value,
            amount: document.getElementById('q-amount').value,
            category: qCat.value,
            paymentMethod: qMethod.value,
            transactionDate: qDate.value,
            description: document.getElementById('q-desc').value.trim()
          })
        });
        RR.closeModal('quick-tx-modal');
        document.getElementById('quick-tx-form').reset();
        RR.toast('Transaction saved', 'success');
        await loadDashboard();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadDashboard();
});
