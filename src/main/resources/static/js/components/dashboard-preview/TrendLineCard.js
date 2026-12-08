window.RRComponents = window.RRComponents || {};

window.RRComponents.TrendLineCard = (() => {
  const formatINR = (val) =>
    window.RRComponents?.Formatters?.formatINRWhole
      ? window.RRComponents.Formatters.formatINRWhole(val)
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(val);

  const DEFAULT_DATA = [
    { month: 'Apr', value: 12000 },
    { month: 'May', value: 15000 },
    { month: 'Jun', value: 14000 },
    { month: 'Jul', value: 22000 },
    { month: 'Aug', value: 26000 },
    { month: 'Sep', value: 24000 },
    { month: 'Oct', value: 28000 }
  ];

  const SVG_NS = 'http://www.w3.org/2000/svg';

  function create(data = DEFAULT_DATA) {
    const card = document.createElement('article');
    card.className = 'rr-dp-card rr-dp-span-8';
    card.setAttribute('data-dp-card', 'trend');

    const latest = data[data.length - 1];
    card.innerHTML =
      '<div class="rr-dp-card-header">' +
        '<div>' +
          '<h3 class="rr-dp-card-title">Monthly trend</h3>' +
          '<div class="rr-dp-card-sub">Net monthly savings &bull; Apr to Oct</div>' +
        '</div>' +
        '<div style="text-align:right;">' +
          '<div class="rr-dp-card-amount">' + formatINR(latest.value) + '</div>' +
          '<span class="rr-dp-card-badge rr-dp-card-badge--up" style="margin-top:4px;">+133% vs Apr</span>' +
        '</div>' +
      '</div>' +
      '<div class="rr-dp-card-body">' +
        '<div class="rr-dp-chart-wrap"></div>' +
      '</div>';

    const wrap = card.querySelector('.rr-dp-chart-wrap');
    const W = 640;
    const H = 220;
    const padL = 56;
    const padR = 20;
    const padT = 18;
    const padB = 28;
    const plotW = W - padL - padR;
    const plotH = H - padT - padB;
    const maxY = 30000;

    const svg = document.createElementNS(SVG_NS, 'svg');
    svg.setAttribute('viewBox', '0 0 ' + W + ' ' + H);
    svg.setAttribute('class', 'rr-dp-trend-svg');
    svg.setAttribute('role', 'img');
    svg.setAttribute('aria-label', 'Monthly savings trend from April ₹12,000 to October ₹28,000');

    const defs = document.createElementNS(SVG_NS, 'defs');
    defs.innerHTML =
      '<linearGradient id="rr-dp-area-grad" x1="0" y1="0" x2="0" y2="1">' +
        '<stop offset="0%" stop-color="#3CC3DA" stop-opacity="0.28" />' +
        '<stop offset="100%" stop-color="#3CC3DA" stop-opacity="0.0" />' +
      '</linearGradient>';
    svg.appendChild(defs);

    [0, 10000, 20000, 30000].forEach((tick) => {
      const y = padT + plotH - (tick / maxY) * plotH;
      const line = document.createElementNS(SVG_NS, 'line');
      line.setAttribute('x1', String(padL));
      line.setAttribute('x2', String(W - padR));
      line.setAttribute('y1', y.toFixed(1));
      line.setAttribute('y2', y.toFixed(1));
      line.setAttribute('class', 'rr-dp-gridline');
      svg.appendChild(line);

      const label = document.createElementNS(SVG_NS, 'text');
      label.setAttribute('x', String(padL - 10));
      label.setAttribute('y', (y + 4).toFixed(1));
      label.setAttribute('text-anchor', 'end');
      label.setAttribute('class', 'rr-dp-axis-label');
      label.textContent = formatINR(tick);
      svg.appendChild(label);
    });

    const coords = data.map((d, idx) => {
      const x = padL + (idx / (data.length - 1)) * plotW;
      const y = padT + plotH - (d.value / maxY) * plotH;
      return { x, y, month: d.month, value: d.value };
    });

    const lineD = coords.map((pt, i) => (i === 0 ? 'M ' : 'L ') + pt.x.toFixed(1) + ' ' + pt.y.toFixed(1)).join(' ');
    const areaD =
      lineD +
      ' L ' + coords[coords.length - 1].x.toFixed(1) + ' ' + (padT + plotH) +
      ' L ' + coords[0].x.toFixed(1) + ' ' + (padT + plotH) + ' Z';

    const areaPath = document.createElementNS(SVG_NS, 'path');
    areaPath.setAttribute('d', areaD);
    areaPath.setAttribute('fill', 'url(#rr-dp-area-grad)');
    areaPath.setAttribute('class', 'rr-dp-trend-area');
    svg.appendChild(areaPath);

    const linePath = document.createElementNS(SVG_NS, 'path');
    linePath.setAttribute('d', lineD);
    linePath.setAttribute('class', 'rr-dp-trend-line');
    svg.appendChild(linePath);

    const totalLength = 920; // safe fallback if rendered before layout; computed dynamically in prepare()
    linePath.style.strokeDasharray = String(totalLength);
    linePath.style.strokeDashoffset = String(totalLength);

    const pointEls = coords.map((pt) => {
      const c = document.createElementNS(SVG_NS, 'circle');
      c.setAttribute('cx', pt.x.toFixed(1));
      c.setAttribute('cy', pt.y.toFixed(1));
      c.setAttribute('r', '5');
      c.setAttribute('class', 'rr-dp-trend-point');
      const title = document.createElementNS(SVG_NS, 'title');
      title.textContent = pt.month + ': ' + formatINR(pt.value);
      c.appendChild(title);
      svg.appendChild(c);

      const xLbl = document.createElementNS(SVG_NS, 'text');
      xLbl.setAttribute('x', pt.x.toFixed(1));
      xLbl.setAttribute('y', String(H - 6));
      xLbl.setAttribute('text-anchor', 'middle');
      xLbl.setAttribute('class', 'rr-dp-axis-label');
      xLbl.textContent = pt.month;
      svg.appendChild(xLbl);

      return c;
    });

    wrap.appendChild(svg);

    function getExactLength() {
      try {
        const len = linePath.getTotalLength();
        return len > 0 ? len : totalLength;
      } catch (_) {
        return totalLength;
      }
    }

    function showInitial() {
      const len = getExactLength();
      linePath.style.strokeDasharray = len.toFixed(2);
      linePath.style.strokeDashoffset = len.toFixed(2);
      areaPath.style.opacity = '0';
      pointEls.forEach((p) => {
        p.style.opacity = '0';
        p.setAttribute('r', '0');
      });
    }

    function showFinal() {
      const len = getExactLength();
      linePath.style.strokeDasharray = len.toFixed(2);
      linePath.style.strokeDashoffset = '0';
      areaPath.style.opacity = '1';
      pointEls.forEach((p) => {
        p.style.opacity = '1';
        p.setAttribute('r', '5');
      });
    }

    function play(gsap) {
      const len = getExactLength();
      linePath.style.strokeDasharray = len.toFixed(2);
      linePath.style.strokeDashoffset = len.toFixed(2);

      const tl = gsap.timeline();
      tl.to(linePath, {
        strokeDashoffset: 0,
        duration: 1.5,
        ease: 'power2.out'
      })
      .to(areaPath, {
        opacity: 1,
        duration: 0.6,
        ease: 'power1.out'
      }, 0.75)
      .fromTo(pointEls, {
        opacity: 0,
        attr: { r: 0 }
      }, {
        opacity: 1,
        attr: { r: 5 },
        duration: 0.28,
        stagger: 0.055,
        ease: 'back.out(2)'
      }, 1.5);
      return tl;
    }

    showInitial();

    return { element: card, play, showFinal };
  }

  return { create };
})();
