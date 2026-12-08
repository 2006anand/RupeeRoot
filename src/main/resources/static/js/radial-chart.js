window.RRRadialExpenseChart = (() => {
  const PALETTE = [
    '#2F6470',
    '#1F8A68',
    '#3CC3DA',
    '#E08E26',
    '#C94A5A',
    '#2589A8',
    '#3D8FA1',
    '#4E9F76',
    '#D46A4C',
    '#6E98A2'
  ];

  const PERIOD_LABELS = {
    WEEKLY: 'Last 7 days',
    MONTHLY: 'This month',
    QUARTERLY: 'This quarter',
    BIANNUAL: 'Last 6 months',
    ANNUAL: 'This year'
  };

  function polarToCartesian(cx, cy, r, angleDeg) {
    const rad = ((angleDeg - 90) * Math.PI) / 180;
    return {
      x: cx + r * Math.cos(rad),
      y: cy + r * Math.sin(rad)
    };
  }

  function donutWedgePath(cx, cy, rInner, rOuter, startAngle, endAngle) {
    const sweep = endAngle - startAngle;
    if (sweep <= 0.1) return '';
    const clampedSweep = Math.min(sweep, 359.4);
    const adjEnd = startAngle + clampedSweep;
    const p1 = polarToCartesian(cx, cy, rOuter, startAngle);
    const p2 = polarToCartesian(cx, cy, rOuter, adjEnd);
    const p3 = polarToCartesian(cx, cy, rInner, adjEnd);
    const p4 = polarToCartesian(cx, cy, rInner, startAngle);
    const largeArc = clampedSweep > 180 ? 1 : 0;

    return [
      `M ${p1.x.toFixed(2)} ${p1.y.toFixed(2)}`,
      `A ${rOuter.toFixed(2)} ${rOuter.toFixed(2)} 0 ${largeArc} 1 ${p2.x.toFixed(2)} ${p2.y.toFixed(2)}`,
      `L ${p3.x.toFixed(2)} ${p3.y.toFixed(2)}`,
      `A ${rInner.toFixed(2)} ${rInner.toFixed(2)} 0 ${largeArc} 0 ${p4.x.toFixed(2)} ${p4.y.toFixed(2)}`,
      'Z'
    ].join(' ');
  }

  function mount(containerId, options = {}) {
    const root = document.getElementById(containerId);
    if (!root) return null;

    let currentPeriod = options.defaultPeriod || 'MONTHLY';
    let animFrame = null;

    root.innerHTML = `
      <div class="rr-card-header" style="margin-bottom: var(--space-4);">
        <div>
          <h2 class="rr-card-title">Expense Breakdown</h2>
          <div class="text-muted" id="${containerId}-range" style="font-size: var(--text-xs); margin-top: 2px;">All 10 expense categories</div>
        </div>
        <div class="rr-period-tabs" role="tablist" aria-label="Expense timeframe">
          <button type="button" class="rr-period-tab" data-period="WEEKLY">Weekly</button>
          <button type="button" class="rr-period-tab active" data-period="MONTHLY">Monthly</button>
          <button type="button" class="rr-period-tab" data-period="QUARTERLY">Quarterly</button>
          <button type="button" class="rr-period-tab" data-period="BIANNUAL">Bi-Annual</button>
          <button type="button" class="rr-period-tab" data-period="ANNUAL">Annual</button>
        </div>
      </div>

      <div class="rr-radial-layout">
        <div class="rr-radial-stage" id="${containerId}-stage"></div>
        <div class="rr-breakdown-grid" id="${containerId}-list"></div>
      </div>
    `;

    const tabs = root.querySelectorAll('.rr-period-tab');
    tabs.forEach((btn) => {
      btn.addEventListener('click', () => {
        const next = btn.getAttribute('data-period');
        if (next === currentPeriod) return;
        currentPeriod = next;
        tabs.forEach((b) => b.classList.toggle('active', b === btn));
        load(currentPeriod);
      });
    });

    async function load(period = currentPeriod) {
      try {
        const data = await RR.api(`/api/analytics/expense-breakdown?period=${period}&includeAll=true`, {
          skipAuthRedirect: true
        });
        render(data);
      } catch (_) {
        renderEmpty(period);
      }
    }

    function renderEmpty(period) {
      const rangeEl = document.getElementById(`${containerId}-range`);
      const stageEl = document.getElementById(`${containerId}-stage`);
      const listEl = document.getElementById(`${containerId}-list`);
      if (rangeEl) rangeEl.textContent = `${PERIOD_LABELS[period] || ''} • All 10 expense categories`;
      if (stageEl) {
        stageEl.innerHTML = `
          <div class="rr-empty-state" style="padding: var(--space-6) var(--space-3);">
            <h3>No expenses in this period</h3>
            <p style="margin-bottom:0;">Add an expense to see the animated radial percentage chart.</p>
          </div>`;
      }
      if (listEl) {
        const cats = [...RR.CATEGORIES.EXPENSE].sort();
        listEl.innerHTML = cats.map((cat) => `
          <div class="rr-breakdown-item zero-cat">
            <div class="rr-cat-left">
              <span class="rr-cat-dot" style="background: var(--border-strong);"></span>
              <span class="rr-cat-name">${RR.escapeHtml(cat)}</span>
            </div>
            <div class="rr-cat-right">
              <div class="rr-cat-amt">&#8377;0</div>
              <div class="rr-cat-pct">0.00%</div>
            </div>
          </div>
        `).join('');
      }
    }

    function render(data) {
      const rangeEl = document.getElementById(`${containerId}-range`);
      const stageEl = document.getElementById(`${containerId}-stage`);
      const listEl = document.getElementById(`${containerId}-list`);

      const categories = data?.categories || [];
      const totalExpenses = Number(data?.totalExpenses || 0);
      if (rangeEl && data?.startDate && data?.endDate) {
        rangeEl.textContent = `${PERIOD_LABELS[data.period] || ''} (${data.startDate} to ${data.endDate})`;
      }

      const active = categories.filter((c) => Number(c.total) > 0);

      // Render all 10 expense fields in the right-hand grid
      if (listEl) {
        listEl.innerHTML = categories.map((c, idx) => {
          const isZero = Number(c.total) <= 0;
          const color = isZero ? 'var(--border-strong)' : PALETTE[idx % PALETTE.length];
          const pctText = `${Number(c.percentage ?? 0).toFixed(2)}%`;
          return `
            <div class="rr-breakdown-item ${isZero ? 'zero-cat' : 'active-cat'}" data-cat="${RR.escapeHtml(c.category)}">
              <div class="rr-cat-left">
                <span class="rr-cat-dot" style="background:${color};"></span>
                <span class="rr-cat-name">${RR.escapeHtml(c.category)}</span>
              </div>
              <div class="rr-cat-right">
                <div class="rr-cat-amt">${RR.formatINR(c.total)}</div>
                <div class="rr-cat-pct">${pctText}</div>
              </div>
            </div>
          `;
        }).join('');
      }

      if (!active.length || totalExpenses <= 0) {
        if (stageEl) {
          stageEl.innerHTML = `
            <div class="rr-empty-state" style="padding: var(--space-6) var(--space-3);">
              <h3>No expenses in this period</h3>
              <p style="margin-bottom:0;">No spending recorded between ${RR.escapeHtml(data?.startDate || '')} and ${RR.escapeHtml(data?.endDate || '')}.</p>
            </div>`;
        }
        return;
      }

      // Compute variable-radius exploded donut geometry using pure server totals/percentages
      const maxTotal = Math.max(...active.map((a) => Number(a.total)));
      const cx = 160;
      const cy = 160;
      const rInner = 48;
      const rMinOuter = 88;
      const rMaxOuter = 142;
      const gapDeg = active.length > 1 ? 3.2 : 0;
      const usableDeg = 360 - gapDeg * active.length;

      let cursorDeg = 0;
      const slices = active.map((c, idx) => {
        const ratio = Number(c.total) / totalExpenses;
        const sweep = Math.max(4, ratio * usableDeg);
        const start = cursorDeg;
        const end = start + sweep;
        cursorDeg = end + gapDeg;

        const magRatio = maxTotal > 0 ? Number(c.total) / maxTotal : 1;
        const rOuter = rMinOuter + Math.sqrt(magRatio) * (rMaxOuter - rMinOuter);

        return {
          category: c.category,
          total: c.total,
          percentage: Number(c.percentage ?? 0).toFixed(2),
          color: PALETTE[idx % PALETTE.length],
          start,
          end,
          mid: (start + end) / 2,
          rOuter
        };
      });

      if (!stageEl) return;
      stageEl.innerHTML = `
        <svg class="rr-radial-svg" viewBox="0 0 320 320" role="img" aria-label="Expense breakdown radial chart">
          <defs>
            <filter id="${containerId}-shadow" x="-20%" y="-20%" width="140%" height="140%">
              <feDropShadow dx="0" dy="3" stdDeviation="4" flood-color="#2F6470" flood-opacity="0.16" />
            </filter>
          </defs>
          <g id="${containerId}-wedges"></g>
          <circle cx="${cx}" cy="${cy}" r="${rInner}" fill="#FFFFFF" filter="url(#${containerId}-shadow)"></circle>
          <text x="${cx}" y="${cy - 8}" text-anchor="middle" fill="#6E98A2" font-size="10" font-weight="700" letter-spacing="0.06em">TOTAL</text>
          <text x="${cx}" y="${cy + 14}" text-anchor="middle" fill="#2F6470" font-size="15" font-weight="800">${RR.escapeHtml(RR.formatINR(totalExpenses))}</text>
        </svg>
      `;

      const wedgesGroup = document.getElementById(`${containerId}-wedges`);
      if (animFrame) cancelAnimationFrame(animFrame);

      const duration = 650;
      const startTime = performance.now();

      function drawFrame(now) {
        const t = Math.min(1, (now - startTime) / duration);
        const ease = 1 - Math.pow(1 - t, 3);

        wedgesGroup.innerHTML = slices.map((s) => {
          const curEnd = s.start + (s.end - s.start) * ease;
          const curOuter = rInner + (s.rOuter - rInner) * ease;
          const d = donutWedgePath(cx, cy, rInner + 2, curOuter, s.start, curEnd);
          const showLabel = t > 0.75 && (s.end - s.start) >= 24;
          const labelPos = polarToCartesian(cx, cy, (rInner + s.rOuter) / 2 + 4, s.mid);
          return `
            <g class="rr-radial-wedge" data-cat="${RR.escapeHtml(s.category)}">
              <path d="${d}" fill="${s.color}"></path>
              ${showLabel ? `<text x="${labelPos.x.toFixed(1)}" y="${labelPos.y.toFixed(1)}" text-anchor="middle" dominant-baseline="middle" fill="#FFFFFF" font-size="11" font-weight="700">${Math.round(Number(s.percentage))}%</text>` : ''}
              <title>${RR.escapeHtml(s.category)}: ${RR.escapeHtml(RR.formatINR(s.total))} (${s.percentage}%)</title>
            </g>
          `;
        }).join('');

        if (t < 1) {
          animFrame = requestAnimationFrame(drawFrame);
        } else {
          bindInteractions();
        }
      }

      function bindInteractions() {
        const wedgeEls = root.querySelectorAll('.rr-radial-wedge');
        const itemEls = root.querySelectorAll('.rr-breakdown-item.active-cat');
        const setHighlight = (cat) => {
          wedgeEls.forEach((w) => {
            const match = w.getAttribute('data-cat') === cat;
            w.classList.toggle('highlighted', Boolean(cat) && match);
            w.classList.toggle('dimmed', Boolean(cat) && !match);
          });
          itemEls.forEach((it) => {
            it.classList.toggle('highlighted', Boolean(cat) && it.getAttribute('data-cat') === cat);
          });
        };
        wedgeEls.forEach((w) => {
          w.addEventListener('mouseenter', () => setHighlight(w.getAttribute('data-cat')));
          w.addEventListener('mouseleave', () => setHighlight(null));
        });
        itemEls.forEach((it) => {
          it.addEventListener('mouseenter', () => setHighlight(it.getAttribute('data-cat')));
          it.addEventListener('mouseleave', () => setHighlight(null));
        });
      }

      animFrame = requestAnimationFrame(drawFrame);
    }

    return {
      load,
      getPeriod: () => currentPeriod
    };
  }

  return { mount };
})();
