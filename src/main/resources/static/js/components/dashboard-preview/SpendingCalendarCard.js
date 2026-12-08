window.RRComponents = window.RRComponents || {};

window.RRComponents.SpendingCalendarCard = (() => {
  const formatINR = (val) =>
    window.RRComponents?.Formatters?.formatINRWhole
      ? window.RRComponents.Formatters.formatINRWhole(val)
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(val);

  const DOW = ['S', 'M', 'T', 'W', 'T', 'F', 'S'];

  // October starts on Tuesday (offset = 2)
  const DEFAULT_EVENTS = {
    1: { amount: 65000, income: true },
    3: { amount: 12000, income: false },
    6: { amount: 1850, income: false },
    10: { amount: 950, income: false },
    14: { amount: 3400, income: false },
    19: { amount: 2100, income: false },
    23: { amount: 1550, income: false },
    26: { amount: 1200, income: false },
    27: { amount: 2450, income: false }
  };

  function compactINR(amount) {
    if (amount >= 1000) {
      return '₹' + (amount / 1000).toFixed(amount % 1000 === 0 ? 0 : 1) + 'k';
    }
    return formatINR(amount);
  }

  function create(events = DEFAULT_EVENTS) {
    const card = document.createElement('article');
    card.className = 'rr-dp-card rr-dp-span-4';
    card.setAttribute('data-dp-card', 'calendar');

    const totalOutflow = Object.values(events)
      .filter((e) => !e.income)
      .reduce((sum, e) => sum + e.amount, 0);

    card.innerHTML =
      '<div class="rr-dp-card-header">' +
        '<div>' +
          '<h3 class="rr-dp-card-title">October calendar</h3>' +
          '<div class="rr-dp-card-sub">Daily cash flow highlights</div>' +
        '</div>' +
        '<div class="rr-dp-card-amount">' + formatINR(totalOutflow) + '</div>' +
      '</div>' +
      '<div class="rr-dp-card-body">' +
        '<div class="rr-dp-cal-grid"></div>' +
      '</div>';

    const gridEl = card.querySelector('.rr-dp-cal-grid');

    DOW.forEach((d) => {
      const h = document.createElement('div');
      h.className = 'rr-dp-cal-dow';
      h.textContent = d;
      gridEl.appendChild(h);
    });

    for (let i = 0; i < 2; i += 1) {
      const blank = document.createElement('div');
      blank.className = 'rr-dp-cal-cell rr-dp-cal-cell--empty';
      gridEl.appendChild(blank);
    }

    const activeCells = [];
    for (let day = 1; day <= 31; day += 1) {
      const ev = events[day];
      const cell = document.createElement('div');
      let cls = 'rr-dp-cal-cell';
      if (ev) {
        cls += ev.income ? ' rr-dp-cal-cell--income' : ' rr-dp-cal-cell--active';
        cell.title = 'Oct ' + day + ': ' + (ev.income ? '+' : '-') + formatINR(ev.amount);
        activeCells.push(cell);
      }
      cell.className = cls;
      cell.innerHTML =
        '<span class="rr-dp-cal-day">' + day + '</span>' +
        (ev ? '<span class="rr-dp-cal-amt">' + compactINR(ev.amount) + '</span>' : '');
      gridEl.appendChild(cell);
    }

    function showInitial() {
      activeCells.forEach((c) => {
        c.style.opacity = '0.3';
      });
    }

    function showFinal() {
      activeCells.forEach((c) => {
        c.style.opacity = '1';
      });
    }

    function play(gsap) {
      return gsap.to(activeCells, {
        opacity: 1,
        duration: 0.35,
        stagger: 0.05,
        ease: 'power2.out'
      });
    }

    showInitial();

    return { element: card, play, showFinal };
  }

  return { create };
})();
