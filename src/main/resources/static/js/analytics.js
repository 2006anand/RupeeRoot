document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth('analytics', 'Analytics');

  const startEl = document.getElementById('a-start');
  const endEl = document.getElementById('a-end');
  let monthlyChart = null;
  let catChart = null;
  let weeklyChart = null;
  const radialChart = RRRadialExpenseChart.mount('analytics-radial-expense-card', { defaultPeriod: 'MONTHLY' });

  function dateParams() {
    const p = new URLSearchParams();
    if (startEl.value) p.set('startDate', startEl.value);
    if (endEl.value) p.set('endDate', endEl.value);
    return p.toString();
  }

  async function loadAnalytics() {
    const qs = dateParams();
    const suffix = qs ? `?${qs}` : '';
    try {
      const [summary, monthly, categories, trends] = await Promise.all([
        RR.api(`/api/analytics/summary${suffix}`, { skipAuthRedirect: true }),
        RR.api(`/api/analytics/monthly${suffix ? suffix + '&months=6' : '?months=6'}`, { skipAuthRedirect: true }),
        RR.api(`/api/analytics/categories${suffix ? suffix + '&type=EXPENSE' : '?type=EXPENSE'}`, { skipAuthRedirect: true }),
        RR.api(`/api/analytics/trends${suffix}`, { skipAuthRedirect: true }),
        radialChart ? radialChart.load() : Promise.resolve()
      ]);

      document.getElementById('a-income').textContent = RR.formatINR(summary.filteredIncome ?? summary.monthlyIncome);
      document.getElementById('a-expenses').textContent = RR.formatINR(summary.filteredExpenses ?? summary.monthlyExpenses);
      document.getElementById('a-savings').textContent = RR.formatINR(summary.filteredSavings ?? summary.monthlySavings);
      document.getElementById('a-rate').textContent = `${summary.savingsRatePercent ?? 0}%`;

      renderMonthly(monthly || []);
      renderCategories(categories || []);
      renderWeekly(trends?.weeklySpending || []);
    } catch (_) {
      // Static preview state
    }
  }

  function renderMonthly(points) {
    const wrap = document.getElementById('a-monthly-wrap');
    const empty = document.getElementById('a-monthly-empty');
    if (!points.length || typeof Chart === 'undefined') {
      wrap.style.display = 'none';
      empty.style.display = 'block';
      return;
    }
    wrap.style.display = 'block';
    empty.style.display = 'none';
    monthlyChart?.destroy();
    monthlyChart = new Chart(document.getElementById('a-monthly-chart'), {
      type: 'bar',
      data: {
        labels: points.map((p) => p.label),
        datasets: [
          { label: 'Income', data: points.map((p) => p.income), backgroundColor: '#1F8A68', borderRadius: 6 },
          { label: 'Expenses', data: points.map((p) => p.expenses), backgroundColor: '#C94A5A', borderRadius: 6 },
          { label: 'Savings', data: points.map((p) => p.savings), backgroundColor: '#3CC3DA', borderRadius: 6 }
        ]
      },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
    });
  }

  function renderCategories(items) {
    const wrap = document.getElementById('a-cat-wrap');
    const empty = document.getElementById('a-cat-empty');
    const tbl = document.getElementById('a-cat-table');
    if (!items.length || typeof Chart === 'undefined') {
      wrap.style.display = 'none';
      empty.style.display = 'block';
      return;
    }
    wrap.style.display = 'block';
    empty.style.display = 'none';
    catChart?.destroy();
    catChart = new Chart(document.getElementById('a-cat-chart'), {
      type: 'doughnut',
      data: {
        labels: items.map((c) => c.category),
        datasets: [{ data: items.map((c) => c.total), backgroundColor: RR.CHART_COLORS }]
      },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
    });

    tbl.innerHTML = `
      <div class="rr-table-wrap">
        <table class="rr-table">
          <thead><tr><th>Category</th><th class="num">Total</th><th class="num">Share</th></tr></thead>
          <tbody>
            ${items.map((c) => `
              <tr>
                <td>${RR.escapeHtml(c.category)}</td>
                <td class="num">${RR.formatINR(c.total)}</td>
                <td class="num">${c.percentage}%</td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;
  }

  function renderWeekly(points) {
    const wrap = document.getElementById('a-weekly-wrap');
    const empty = document.getElementById('a-weekly-empty');
    if (!points.length || typeof Chart === 'undefined') {
      wrap.style.display = 'none';
      empty.style.display = 'block';
      return;
    }
    wrap.style.display = 'block';
    empty.style.display = 'none';
    weeklyChart?.destroy();
    weeklyChart = new Chart(document.getElementById('a-weekly-chart'), {
      type: 'line',
      data: {
        labels: points.map((p) => p.weekLabel),
        datasets: [
          {
            label: 'Weekly Spending',
            data: points.map((p) => p.spent),
            borderColor: '#3CC3DA',
            backgroundColor: 'rgba(60, 195, 218, 0.2)',
            fill: true,
            tension: 0.3
          }
        ]
      },
      options: { responsive: true, maintainAspectRatio: false, plugins: { legend: { position: 'bottom' } } }
    });
  }

  document.getElementById('a-apply')?.addEventListener('click', loadAnalytics);
  document.getElementById('a-reset')?.addEventListener('click', () => {
    startEl.value = '';
    endEl.value = '';
    loadAnalytics();
  });

  await loadAnalytics();
});
