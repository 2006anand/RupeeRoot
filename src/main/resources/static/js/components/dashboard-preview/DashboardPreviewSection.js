window.RRComponents = window.RRComponents || {};

window.RRComponents.DashboardPreviewSection = (() => {
  const {
    TrendLineCard,
    ProgressRingsCard,
    RecentTransactionsCard,
    SpendingCalendarCard,
    CategoryBreakdownCard
  } = window.RRComponents;

  function mount(sectionEl) {
    if (!sectionEl) return null;

    sectionEl.className = 'rr-dp-section';
    sectionEl.innerHTML =
      '<div class="rr-dp-heading">' +
        '<h2>Your money at a glance</h2>' +
        '<p>Track cash flow trends, budget utilization, and daily spending habits in one clear view.</p>' +
      '</div>' +
      '<div class="rr-dp-grid"></div>';

    const gridEl = sectionEl.querySelector('.rr-dp-grid');

    const trendCard = TrendLineCard.create();
    const ringsCard = ProgressRingsCard.create();
    const txCard = RecentTransactionsCard.create();
    const calCard = SpendingCalendarCard.create();
    const catCard = CategoryBreakdownCard.create();

    const widgets = [trendCard, ringsCard, txCard, calCard, catCard];
    const cardEls = widgets.map((w) => {
      gridEl.appendChild(w.element);
      return w.element;
    });

    const hasGsap = typeof window.gsap !== 'undefined' && typeof window.ScrollTrigger !== 'undefined';

    if (!hasGsap) {
      widgets.forEach((w) => w.showFinal());
      return { widgets };
    }

    const { gsap, ScrollTrigger } = window;
    gsap.registerPlugin(ScrollTrigger);

    const mm = gsap.matchMedia();

    // Respect reduced motion by displaying the final completed state immediately
    mm.add('(prefers-reduced-motion: reduce)', () => {
      cardEls.forEach((el) => gsap.set(el, { opacity: 1, y: 0, clearProps: 'transform' }));
      widgets.forEach((w) => w.showFinal());
    });

    mm.add('(prefers-reduced-motion: no-preference)', () => {
      gsap.set(cardEls, { opacity: 0, y: 40 });

      const trigger = ScrollTrigger.create({
        trigger: gridEl,
        start: 'top 82%',
        once: true,
        onEnter: () => {
          cardEls.forEach((el, idx) => {
            gsap.to(el, {
              opacity: 1,
              y: 0,
              duration: 0.55,
              delay: idx * 0.12,
              ease: 'power2.out',
              clearProps: 'transform'
            });
          });

          // Internal chart & row animations synchronized cleanly with their card reveal
          gsap.delayedCall(0.16, () => trendCard.play(gsap));
          gsap.delayedCall(0.24, () => ringsCard.play(gsap));
          gsap.delayedCall(0.32, () => txCard.play(gsap));
          gsap.delayedCall(0.42, () => calCard.play(gsap));
          gsap.delayedCall(0.50, () => catCard.play(gsap));
        }
      });

      ScrollTrigger.refresh();

      return () => {
        trigger.kill();
      };
    });

    return { widgets, mm };
  }

  return { mount };
})();
