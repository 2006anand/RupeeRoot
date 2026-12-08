window.RRComponents = window.RRComponents || {};

window.RRComponents.ProgressRingsCard = (() => {
  const formatINR = (val) =>
    window.RRComponents?.Formatters?.formatINRWhole
      ? window.RRComponents.Formatters.formatINRWhole(val)
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(val);

  const DEFAULT_RINGS = [
    {
      id: 'income',
      label: 'Income',
      subtitle: 'Of ₹1,00,000 target',
      amount: 80000,
      percent: 80,
      color: '#2575DC'
    },
    {
      id: 'expenses',
      label: 'Expenses',
      subtitle: 'Of ₹80,000 budget',
      amount: 36000,
      percent: 45,
      color: '#F06459'
    }
  ];

  const SVG_NS = 'http://www.w3.org/2000/svg';
  const RADIUS = 30;
  const CIRCUMFERENCE = 2 * Math.PI * RADIUS;

  function create(rings = DEFAULT_RINGS) {
    const card = document.createElement('article');
    card.className = 'rr-dp-card rr-dp-span-4';
    card.setAttribute('data-dp-card', 'rings');

    card.innerHTML =
      '<div class="rr-dp-card-header">' +
        '<div>' +
          '<h3 class="rr-dp-card-title">Income &amp; Expenses</h3>' +
          '<div class="rr-dp-card-sub">Monthly goal &amp; limit progress</div>' +
        '</div>' +
        '<div class="rr-dp-card-amount">' + formatINR(80000 - 36000) + '</div>' +
      '</div>' +
      '<div class="rr-dp-card-body">' +
        '<div class="rr-dp-rings-list"></div>' +
      '</div>';

    const listEl = card.querySelector('.rr-dp-rings-list');

    const items = rings.map((r) => {
      const row = document.createElement('div');
      row.className = 'rr-dp-ring-row';

      const box = document.createElement('div');
      box.className = 'rr-dp-ring-box';

      const svg = document.createElementNS(SVG_NS, 'svg');
      svg.setAttribute('viewBox', '0 0 72 72');
      svg.setAttribute('class', 'rr-dp-ring-svg');

      const track = document.createElementNS(SVG_NS, 'circle');
      track.setAttribute('cx', '36');
      track.setAttribute('cy', '36');
      track.setAttribute('r', String(RADIUS));
      track.setAttribute('class', 'rr-dp-ring-track');

      const arc = document.createElementNS(SVG_NS, 'circle');
      arc.setAttribute('cx', '36');
      arc.setAttribute('cy', '36');
      arc.setAttribute('r', String(RADIUS));
      arc.setAttribute('class', 'rr-dp-ring-arc');
      arc.setAttribute('stroke', r.color);
      arc.setAttribute('transform', 'rotate(-90 36 36)');
      arc.setAttribute('stroke-dasharray', CIRCUMFERENCE.toFixed(2) + ' ' + CIRCUMFERENCE.toFixed(2));
      arc.setAttribute('stroke-dashoffset', CIRCUMFERENCE.toFixed(2));

      svg.appendChild(track);
      svg.appendChild(arc);

      const pctEl = document.createElement('div');
      pctEl.className = 'rr-dp-ring-pct';
      pctEl.textContent = '0%';

      box.appendChild(svg);
      box.appendChild(pctEl);

      const meta = document.createElement('div');
      meta.className = 'rr-dp-ring-meta';
      meta.innerHTML =
        '<div class="rr-dp-ring-title">' + r.label + '</div>' +
        '<div class="rr-dp-ring-sub">' + r.subtitle + '</div>';

      const valEl = document.createElement('div');
      valEl.className = 'rr-dp-ring-val';
      valEl.textContent = formatINR(r.amount);

      row.appendChild(box);
      row.appendChild(meta);
      row.appendChild(valEl);
      listEl.appendChild(row);

      return { cfg: r, arc, pctEl };
    });

    function setProgress(ratio) {
      items.forEach(({ cfg, arc, pctEl }) => {
        const curPct = cfg.percent * ratio;
        const offset = CIRCUMFERENCE * (1 - curPct / 100);
        arc.style.strokeDashoffset = offset.toFixed(2);
        pctEl.textContent = Math.round(curPct) + '%';
      });
    }

    function showFinal() {
      setProgress(1);
    }

    function play(gsap) {
      const proxy = { ratio: 0 };
      setProgress(0);
      return gsap.to(proxy, {
        ratio: 1,
        duration: 1.2,
        ease: 'power2.out',
        onUpdate: () => setProgress(proxy.ratio)
      });
    }

    setProgress(0);

    return { element: card, play, showFinal };
  }

  return { create };
})();
