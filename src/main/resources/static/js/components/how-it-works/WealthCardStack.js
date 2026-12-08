window.RRComponents = window.RRComponents || {};

window.RRComponents.WealthCardStack = (() => {
  const { formatINRWhole, clamp01, easeOutCubic } = window.RRComponents.Formatters;

  const DEFAULT_ACCOUNTS = [
    {
      id: 'savings',
      name: 'Savings',
      subtitle: 'Emergency & Mutual Funds',
      tag: 'Auto-synced',
      amount: 1250000,
      modifier: 'rr-wealth-card--savings',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="M19 5c-1.5 0-2.8 1.4-3 2-3.5-1.5-11-.3-11 5 0 1.8 0 3 2 4.5V20h4v-2h3v2h4v-4c1-.5 1.7-1 2-2h2v-4h-2c0-1-.5-1.5-1-2V5z"/><path d="M2 9v1c0 1.1.9 2 2 2h1"/></svg>'
    },
    {
      id: 'bank',
      name: 'Bank',
      subtitle: 'HDFC & SBI Salary A/C',
      tag: 'UPI linked',
      amount: 640000,
      modifier: 'rr-wealth-card--bank',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="5" width="20" height="14" rx="2"/><line x1="2" y1="10" x2="22" y2="10"/></svg>'
    },
    {
      id: 'cash',
      name: 'Cash',
      subtitle: 'Wallet & Petty Cash Reserve',
      tag: 'Instant',
      amount: 35000,
      modifier: 'rr-wealth-card--cash',
      icon: '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><rect x="2" y="6" width="20" height="12" rx="2"/><circle cx="12" cy="12" r="2.5"/></svg>'
    }
  ];

  // Staggered progress windows so cards slide in sequentially
  const WINDOWS = [
    [0.02, 0.34],
    [0.34, 0.66],
    [0.66, 0.98]
  ];

  function create(accounts = DEFAULT_ACCOUNTS) {
    const root = document.createElement('div');
    root.className = 'rr-wealth-widget';

    const header = document.createElement('div');
    header.className = 'rr-wealth-header';
    header.innerHTML =
      '<div class="rr-wealth-label">Total Wealth</div>' +
      '<div class="rr-wealth-total tabular-nums">' + formatINRWhole(0) + '</div>';
    root.appendChild(header);

    const totalEl = header.querySelector('.rr-wealth-total');

    const stage = document.createElement('div');
    stage.className = 'rr-wealth-cards-stage';

    const cardEls = accounts.map((acc) => {
      const card = document.createElement('div');
      card.className = 'rr-wealth-card ' + acc.modifier;
      card.innerHTML =
        '<div class="rr-wealth-card-head">' +
          '<span class="rr-wealth-card-title-wrap">' +
            '<span class="rr-wealth-card-icon" aria-hidden="true">' + acc.icon + '</span>' +
            '<span>' + acc.name + '</span>' +
          '</span>' +
          '<span class="rr-wealth-card-amount tabular-nums">' + formatINRWhole(acc.amount) + '</span>' +
        '</div>' +
        '<div class="rr-wealth-card-meta">' +
          '<span>' + acc.subtitle + '</span>' +
          '<span>' + acc.tag + '</span>' +
        '</div>';
      stage.appendChild(card);
      return card;
    });

    root.appendChild(stage);

    function setProgress(rawProgress) {
      const p = clamp01(rawProgress);
      let runningTotal = 0;

      accounts.forEach((acc, idx) => {
        const [start, end] = WINDOWS[idx];
        const local = clamp01((p - start) / (end - start));
        const eased = easeOutCubic(local);
        const card = cardEls[idx];
        const yOffset = (1 - eased) * 44;
        // Become fully opaque before reaching the card behind it so text never bleeds through
        const opacity = clamp01(local * 3.5);
        card.style.transform = 'translate3d(0, ' + yOffset.toFixed(2) + 'px, 0)';
        card.style.opacity = opacity.toFixed(3);

        runningTotal += acc.amount * eased;
      });

      totalEl.textContent = formatINRWhole(runningTotal);
    }

    setProgress(0);

    return {
      element: root,
      setProgress
    };
  }

  return { create };
})();
