window.RRComponents = window.RRComponents || {};

window.RRComponents.ExpenseDonutChart = (() => {
  const { formatINRWhole, clamp01 } = window.RRComponents.Formatters;

  const DEFAULT_CATEGORIES = [
    {
      id: 'home',
      name: 'Home',
      amount: 18000,
      percent: 45,
      color: '#8D5B3C',
      iconBg: 'rgba(141, 91, 60, 0.14)',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#8D5B3C" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m3 9 9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"/><polyline points="9 22 9 12 15 12 15 22"/></svg>'
    },
    {
      id: 'groceries',
      name: 'Groceries',
      amount: 10000,
      percent: 25,
      color: '#E67E22',
      iconBg: 'rgba(230, 126, 34, 0.14)',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#E67E22" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><circle cx="9" cy="21" r="1"/><circle cx="20" cy="21" r="1"/><path d="M1 1h4l2.68 13.39a2 2 0 0 0 2 1.61h9.72a2 2 0 0 0 2-1.61L23 6H6"/></svg>'
    },
    {
      id: 'transport',
      name: 'Transport',
      amount: 6000,
      percent: 15,
      color: '#2575DC',
      iconBg: 'rgba(37, 117, 220, 0.14)',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#2575DC" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M5 17h14v-6l-2-5H7L5 11z"/><circle cx="7.5" cy="17.5" r="1.5"/><circle cx="16.5" cy="17.5" r="1.5"/></svg>'
    },
    {
      id: 'shopping',
      name: 'Shopping',
      amount: 6000,
      percent: 15,
      color: '#7C4DFF',
      iconBg: 'rgba(124, 77, 255, 0.14)',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="#7C4DFF" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M6 2 3 6v14a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2V6l-3-4z"/><line x1="3" y1="6" x2="21" y2="6"/><path d="M16 10a4 4 0 0 1-8 0"/></svg>'
    }
  ];

  const SVG_NS = 'http://www.w3.org/2000/svg';
  const RADIUS = 74;
  const CIRCUMFERENCE = 2 * Math.PI * RADIUS;

  function create(categories = DEFAULT_CATEGORIES) {
    const root = document.createElement('div');
    root.className = 'rr-donut-widget';

    const donutWrap = document.createElement('div');
    donutWrap.className = 'rr-donut-wrap';

    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('viewBox', '0 0 200 200');
    svg.setAttribute('class', 'rr-donut-svg');
    svg.setAttribute('role', 'img');
    svg.setAttribute('aria-label', 'Expense breakdown donut chart totaling ₹40,000');

    const track = document.createElementNS(SVG_NS, 'circle');
    track.setAttribute('cx', '100');
    track.setAttribute('cy', '100');
    track.setAttribute('r', String(RADIUS));
    track.setAttribute('class', 'rr-donut-track');
    svg.appendChild(track);

    const grandTotal = categories.reduce((sum, item) => sum + item.amount, 0);
    let cumulativeFraction = 0;

    const segments = categories.map((item) => {
      const weight = item.amount / grandTotal;
      const startFrac = cumulativeFraction;
      const endFrac = startFrac + weight;
      cumulativeFraction = endFrac;

      const startAngleDeg = -90 + startFrac * 360;
      const circle = document.createElementNS(SVG_NS, 'circle');
      circle.setAttribute('cx', '100');
      circle.setAttribute('cy', '100');
      circle.setAttribute('r', String(RADIUS));
      circle.setAttribute('class', 'rr-donut-segment');
      circle.setAttribute('stroke', item.color);
      circle.setAttribute('stroke-dasharray', CIRCUMFERENCE.toFixed(3) + ' ' + CIRCUMFERENCE.toFixed(3));
      circle.setAttribute('stroke-dashoffset', CIRCUMFERENCE.toFixed(3));
      circle.setAttribute('transform', 'rotate(' + startAngleDeg.toFixed(2) + ' 100 100)');
      svg.appendChild(circle);

      return {
        item,
        weight,
        startFrac,
        endFrac,
        circle
      };
    });

    const center = document.createElement('div');
    center.className = 'rr-donut-center';
    center.innerHTML =
      '<div class="rr-donut-center-label">Total Spend</div>' +
      '<div class="rr-donut-center-total tabular-nums">' + formatINRWhole(0) + '</div>';
    const centerTotalEl = center.querySelector('.rr-donut-center-total');

    donutWrap.appendChild(svg);
    donutWrap.appendChild(center);
    root.appendChild(donutWrap);

    const legendCard = document.createElement('div');
    legendCard.className = 'rr-donut-legend-card';

    const rowEls = categories.map((item) => {
      const row = document.createElement('div');
      row.className = 'rr-donut-legend-row';
      row.innerHTML =
        '<span class="rr-donut-legend-icon" style="background:' + item.iconBg + ';" aria-hidden="true">' + item.icon + '</span>' +
        '<span class="rr-donut-legend-name">' + item.name + '</span>' +
        '<span class="rr-donut-legend-amount tabular-nums">' + formatINRWhole(item.amount) + '</span>' +
        '<span class="rr-donut-legend-pct tabular-nums">' + item.percent + '%</span>';
      legendCard.appendChild(row);
      return row;
    });

    root.appendChild(legendCard);

    function setProgress(rawProgress) {
      const p = clamp01(rawProgress);
      let drawnAmount = 0;

      segments.forEach((seg, idx) => {
        const local = clamp01((p - seg.startFrac) / seg.weight);
        // Add tiny 0.3px overlap only once drawn past zero so segment boundaries stay crisp
        const targetArc = seg.weight * CIRCUMFERENCE;
        const drawnArc = local * targetArc;
        const offset = CIRCUMFERENCE - drawnArc;

        seg.circle.style.strokeDashoffset = offset.toFixed(3);

        // Legend row fades from 0.25 to 1.0 cleanly as its segment draws
        const rowOpacity = 0.25 + clamp01(local * 1.35) * 0.75;
        rowEls[idx].style.opacity = rowOpacity.toFixed(3);

        drawnAmount += seg.item.amount * local;
      });

      centerTotalEl.textContent = formatINRWhole(drawnAmount);
    }

    setProgress(0);

    return {
      element: root,
      setProgress
    };
  }

  return { create };
})();
