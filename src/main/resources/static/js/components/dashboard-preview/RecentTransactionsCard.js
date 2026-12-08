window.RRComponents = window.RRComponents || {};

window.RRComponents.RecentTransactionsCard = (() => {
  const formatINR = (val) =>
    window.RRComponents?.Formatters?.formatINRWhole
      ? window.RRComponents.Formatters.formatINRWhole(val)
      : new Intl.NumberFormat('en-IN', { style: 'currency', currency: 'INR', maximumFractionDigits: 0 }).format(val);

  const DEFAULT_ITEMS = [
    { name: 'Salary Credit', meta: 'Bank Transfer • Oct 28', amount: 65000, income: true },
    { name: 'FreshMart Groceries', meta: 'UPI • Oct 27', amount: 2450, income: false },
    { name: 'City Metro Pass', meta: 'UPI • Oct 26', amount: 1200, income: false },
    { name: 'House Rent', meta: 'Bank Transfer • Oct 25', amount: 12000, income: false }
  ];

  function create(items = DEFAULT_ITEMS) {
    const card = document.createElement('article');
    card.className = 'rr-dp-card rr-dp-span-4';
    card.setAttribute('data-dp-card', 'transactions');

    card.innerHTML =
      '<div class="rr-dp-card-header">' +
        '<div>' +
          '<h3 class="rr-dp-card-title">Recent transactions</h3>' +
          '<div class="rr-dp-card-sub">Latest ledger activity</div>' +
        '</div>' +
        '<div class="rr-dp-card-amount text-income">+' + formatINR(49350) + '</div>' +
      '</div>' +
      '<div class="rr-dp-card-body">' +
        '<div class="rr-dp-tx-list"></div>' +
      '</div>';

    const listEl = card.querySelector('.rr-dp-tx-list');

    const rowEls = items.map((item) => {
      const row = document.createElement('div');
      row.className = 'rr-dp-tx-row';
      const sign = item.income ? '+' : '-';
      const iconCls = item.income ? 'rr-dp-tx-icon rr-dp-tx-icon--in' : 'rr-dp-tx-icon rr-dp-tx-icon--out';
      const amtCls = item.income ? 'rr-dp-tx-amount text-income' : 'rr-dp-tx-amount text-expense';
      const svgIcon = item.income
        ? '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 19V5"/><path d="m5 12 7-7 7 7"/></svg>'
        : '<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14"/><path d="m19 12-7 7-7-7"/></svg>';

      row.innerHTML =
        '<div class="rr-dp-tx-left">' +
          '<span class="' + iconCls + '" aria-hidden="true">' + svgIcon + '</span>' +
          '<div style="min-width:0;">' +
            '<div class="rr-dp-tx-name">' + item.name + '</div>' +
            '<div class="rr-dp-tx-meta">' + item.meta + '</div>' +
          '</div>' +
        '</div>' +
        '<div class="' + amtCls + '">' + sign + formatINR(item.amount) + '</div>';
      listEl.appendChild(row);
      return row;
    });

    function showInitial() {
      rowEls.forEach((row) => {
        row.style.opacity = '0';
        row.style.transform = 'translate3d(0, 10px, 0)';
      });
    }

    function showFinal() {
      rowEls.forEach((row) => {
        row.style.opacity = '1';
        row.style.transform = '';
      });
    }

    function play(gsap) {
      return gsap.to(rowEls, {
        opacity: 1,
        y: 0,
        duration: 0.35,
        stagger: 0.1,
        ease: 'power2.out',
        clearProps: 'transform'
      });
    }

    showInitial();

    return { element: card, play, showFinal };
  }

  return { create };
})();
