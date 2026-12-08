window.RRComponents = window.RRComponents || {};

window.RRComponents.CategoryBreakdownCard = (() => {
  const formatINR = (val) =>
    window.RRComponents?.Formatters?.formatINRWhole
      ? window.RRComponents.Formatters.formatINRWhole(val)
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(val);

  const DEFAULT_CATEGORIES = [
    { name: 'Food', percent: 35, amount: 14000, color: '#3CC3DA' },
    { name: 'Rent', percent: 30, amount: 12000, color: '#2F6470' },
    { name: 'Transport', percent: 20, amount: 8000, color: '#1F8A68' },
    { name: 'Other', percent: 15, amount: 6000, color: '#F2A93B' }
  ];

  function create(categories = DEFAULT_CATEGORIES) {
    const card = document.createElement('article');
    card.className = 'rr-dp-card rr-dp-span-4';
    card.setAttribute('data-dp-card', 'categories');

    const total = categories.reduce((sum, c) => sum + c.amount, 0);

    card.innerHTML =
      '<div class="rr-dp-card-header">' +
        '<div>' +
          '<h3 class="rr-dp-card-title">Spending by category</h3>' +
          '<div class="rr-dp-card-sub">Monthly distribution</div>' +
        '</div>' +
        '<div class="rr-dp-card-amount">' + formatINR(total) + '</div>' +
      '</div>' +
      '<div class="rr-dp-card-body">' +
        '<div class="rr-dp-cat-list"></div>' +
      '</div>';

    const listEl = card.querySelector('.rr-dp-cat-list');

    const rowData = categories.map((cat) => {
      const row = document.createElement('div');
      row.className = 'rr-dp-cat-row';
      row.innerHTML =
        '<div class="rr-dp-cat-top">' +
          '<span class="rr-dp-cat-left">' +
            '<span class="rr-dp-cat-dot" style="background:' + cat.color + ';" aria-hidden="true"></span>' +
            '<span>' + cat.name + '</span>' +
          '</span>' +
          '<span class="rr-dp-cat-right">' +
            '<span class="rr-dp-cat-amount">' + formatINR(cat.amount) + '</span>' +
            '<span class="rr-dp-cat-pct">' + cat.percent + '%</span>' +
          '</span>' +
        '</div>' +
        '<div class="rr-dp-cat-track">' +
          '<div class="rr-dp-cat-fill" style="width:' + cat.percent + '%; background:' + cat.color + ';"></div>' +
        '</div>';
      listEl.appendChild(row);
      return { row, fill: row.querySelector('.rr-dp-cat-fill') };
    });

    function showInitial() {
      rowData.forEach(({ row, fill }) => {
        row.style.opacity = '0';
        row.style.transform = 'translate3d(0, 10px, 0)';
        fill.style.transform = 'scaleX(0)';
      });
    }

    function showFinal() {
      rowData.forEach(({ row, fill }) => {
        row.style.opacity = '1';
        row.style.transform = '';
        fill.style.transform = 'scaleX(1)';
      });
    }

    function play(gsap) {
      const tl = gsap.timeline();
      rowData.forEach(({ row, fill }, idx) => {
        const at = idx * 0.1;
        tl.to(row, {
          opacity: 1,
          y: 0,
          duration: 0.34,
          ease: 'power2.out',
          clearProps: 'transform'
        }, at)
        .to(fill, {
          scaleX: 1,
          duration: 0.48,
          ease: 'power2.out'
        }, at + 0.05);
      });
      return tl;
    }

    showInitial();

    return { element: card, play, showFinal };
  }

  return { create };
})();
