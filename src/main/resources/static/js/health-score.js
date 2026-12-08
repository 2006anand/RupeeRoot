document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth('health-score', 'Financial Health Score');

  const LABELS = {
    SAVINGS_RATE: 'Savings Rate',
    BUDGET_ADHERENCE: 'Budget Adherence',
    EMERGENCY_FUND: 'Emergency Fund',
    DEBT_LOAD: 'Debt Load'
  };

  const BAND_META = {
    EXCELLENT: { label: 'Excellent', badge: 'rr-badge-income', color: '#1F8A68' },
    GOOD: { label: 'Good', badge: 'rr-badge-info', color: '#3CC3DA' },
    FAIR: { label: 'Fair', badge: 'rr-badge-warning', color: '#C27D1A' },
    NEEDS_ATTENTION: { label: 'Needs Attention', badge: 'rr-badge-expense', color: '#C94A5A' }
  };

  let gaugeChart = null;

  async function loadHealthScore() {
    const loadingEl = document.getElementById('hs-loading');
    const errEl = document.getElementById('hs-error');
    const emptyEl = document.getElementById('hs-empty');
    const contentEl = document.getElementById('hs-content');

    loadingEl.style.display = 'block';
    errEl.style.display = 'none';
    emptyEl.style.display = 'none';
    contentEl.style.display = 'none';

    try {
      const data = await RR.api('/api/health-score');
      loadingEl.style.display = 'none';

      if (data.score === null || data.score === undefined) {
        emptyEl.style.display = 'block';
        document.getElementById('hs-empty-msg').textContent =
          (data.warnings && data.warnings[0]) || 'Add transactions and financial goals to generate your score.';
        return;
      }

      contentEl.style.display = 'flex';
      renderScore(data);
    } catch (err) {
      loadingEl.style.display = 'none';
      errEl.style.display = 'block';
      document.getElementById('hs-error-msg').textContent = err.message || 'Could not load Health Score.';
    }
  }

  function renderScore(data) {
    const band = BAND_META[data.band] || BAND_META.FAIR;
    document.getElementById('hs-score-num').textContent = String(data.score);
    const badge = document.getElementById('hs-band-badge');
    badge.className = `rr-badge ${band.badge}`;
    badge.textContent = band.label;
    document.getElementById('hs-band-label').textContent = band.label.toUpperCase();

    const notices = document.getElementById('hs-notices');
    if (data.warnings && data.warnings.length) {
      notices.innerHTML = data.warnings.map((w) => `
        <div class="rr-notice-banner">${RR.escapeHtml(w)}</div>
      `).join('');
    } else {
      notices.innerHTML = '';
    }

    if (typeof Chart !== 'undefined') {
      gaugeChart?.destroy();
      const remaining = Math.max(0, 100 - Number(data.score));
      gaugeChart = new Chart(document.getElementById('hs-gauge-chart'), {
        type: 'doughnut',
        data: {
          datasets: [{
            data: [data.score, remaining],
            backgroundColor: [band.color, '#E5F6FA'],
            borderWidth: 0
          }]
        },
        options: {
          responsive: true,
          maintainAspectRatio: true,
          cutout: '76%',
          plugins: { legend: { display: false }, tooltip: { enabled: false } }
        }
      });
    }

    const tipsBox = document.getElementById('hs-tips-list');
    if (!data.tips || !data.tips.length) {
      tipsBox.innerHTML = '<div class="text-muted" style="font-size:var(--text-sm);">No additional improvement tips right now.</div>';
    } else {
      tipsBox.innerHTML = data.tips.map((t) => `
        <div class="rr-tip-row">
          <div style="font-size:var(--text-sm); font-weight:600; color:var(--text-primary);">${RR.escapeHtml(t.message)}</div>
          <span class="rr-badge rr-badge-income">${t.pointsGain > 0 ? `+${t.pointsGain} pts` : 'On track'}</span>
        </div>
      `).join('');
    }

    const compBox = document.getElementById('hs-components-list');
    compBox.innerHTML = (data.components || []).map((c) => {
      const name = LABELS[c.type] || c.type;
      if (c.status === 'NO_DATA') {
        return `
          <div class="rr-component-row excluded">
            <div style="display:flex; justify-content:space-between; align-items:center; gap:var(--space-2); margin-bottom:4px; flex-wrap:wrap;">
              <strong>${RR.escapeHtml(name)}</strong>
              <span class="rr-badge rr-badge-neutral">Excluded (No Data)</span>
            </div>
            <div class="text-muted" style="font-size:var(--text-xs);">${RR.escapeHtml(c.detail)}</div>
          </div>
        `;
      }
      const val = Number(c.score || 0);
      const fillCls = val >= 80 ? 'complete' : (val >= 50 ? '' : (val >= 30 ? 'warning' : 'exceeded'));
      return `
        <div class="rr-component-row">
          <div style="display:flex; justify-content:space-between; align-items:center; gap:var(--space-2); margin-bottom:6px; flex-wrap:wrap;">
            <div>
              <strong>${RR.escapeHtml(name)}</strong>
              <span class="rr-badge rr-badge-neutral" style="margin-left:6px;">Weight ${c.weight}%</span>
            </div>
            <strong class="tabular-nums">${c.score} / 100</strong>
          </div>
          <div class="rr-progress" style="margin-bottom:6px;">
            <div class="rr-progress-fill ${fillCls}" style="width:${Math.min(100, val)}%;"></div>
          </div>
          <div class="text-secondary" style="font-size:var(--text-xs);">${RR.escapeHtml(c.detail)}</div>
        </div>
      `;
    }).join('');
  }

  document.getElementById('hs-retry')?.addEventListener('click', loadHealthScore);
  await loadHealthScore();
});
