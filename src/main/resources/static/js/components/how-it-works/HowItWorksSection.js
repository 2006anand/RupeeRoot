window.RRComponents = window.RRComponents || {};

window.RRComponents.HowItWorksSection = (() => {
  const { WealthCardStack, ExpenseDonutChart } = window.RRComponents;

  const STEPS = [
    {
      num: '01 / 02',
      heading: 'Bring your money together',
      description: 'See your savings, salary bank accounts, and cash reserves stack cleanly into one total balance.'
    },
    {
      num: '02 / 02',
      heading: 'Every expense finds its place',
      description: 'Watch monthly expenses roll into Home, Groceries, Transport, and Shopping categories automatically.'
    }
  ];

  function createStepCard(step, index) {
    const card = document.createElement('article');
    card.className = 'rr-hiw-card';
    card.setAttribute('data-step-index', String(index));
    card.innerHTML =
      '<div class="rr-hiw-blob rr-hiw-blob-a" aria-hidden="true"></div>' +
      '<div class="rr-hiw-blob rr-hiw-blob-b" aria-hidden="true"></div>' +
      '<div class="rr-hiw-blob rr-hiw-blob-c" aria-hidden="true"></div>' +
      '<div class="rr-hiw-card-head">' +
        '<span class="rr-hiw-step-num">' + step.num + '</span>' +
        '<h3>' + step.heading + '</h3>' +
        '<p class="rr-hiw-step-desc">' + step.description + '</p>' +
      '</div>' +
      '<div class="rr-hiw-card-body"></div>';
    return card;
  }

  function mount(sectionEl) {
    if (!sectionEl) return null;

    sectionEl.className = 'rr-hiw-section';
    sectionEl.innerHTML =
      '<div class="rr-section-heading">' +
        '<h2>How RupeeRoot works</h2>' +
        '<p class="text-secondary" style="margin:0;">Two visual views side by side — track total wealth and break down every expense.</p>' +
      '</div>' +
      '<div class="rr-hiw-grid"></div>';

    const gridEl = sectionEl.querySelector('.rr-hiw-grid');

    const wealthStack = WealthCardStack.create();
    const expenseDonut = ExpenseDonutChart.create();
    const visuals = [wealthStack, expenseDonut];

    const cardEls = STEPS.map((step, idx) => {
      const card = createStepCard(step, idx);
      card.querySelector('.rr-hiw-card-body').appendChild(visuals[idx].element);
      gridEl.appendChild(card);
      return card;
    });

    const hasGsap = typeof window.gsap !== 'undefined' && typeof window.ScrollTrigger !== 'undefined';

    if (!hasGsap) {
      wealthStack.setProgress(1);
      expenseDonut.setProgress(1);
      return { wealthStack, expenseDonut };
    }

    const { gsap, ScrollTrigger } = window;
    gsap.registerPlugin(ScrollTrigger);

    const mm = gsap.matchMedia();

    // 1. Reduced motion: show final completed state immediately
    mm.add('(prefers-reduced-motion: reduce)', () => {
      wealthStack.setProgress(1);
      expenseDonut.setProgress(1);
    });

    // 2. Desktop (>= 768px): compact side-by-side cards animate together smoothly on view (and replay on re-entry)
    mm.add('(min-width: 768px) and (prefers-reduced-motion: no-preference)', () => {
      const proxies = [{ p: 0 }, { p: 0 }];
      wealthStack.setProgress(0);
      expenseDonut.setProgress(0);

      const st = ScrollTrigger.create({
        trigger: gridEl,
        start: 'top 80%',
        end: 'bottom 15%',
        onEnter: () => {
          visuals.forEach((vis, idx) => {
            gsap.killTweensOf(proxies[idx]);
            gsap.to(proxies[idx], {
              p: 1,
              duration: 1.35,
              delay: idx * 0.18,
              ease: 'power2.out',
              onUpdate: () => vis.setProgress(proxies[idx].p)
            });
          });
        },
        onLeaveBack: () => {
          visuals.forEach((vis, idx) => {
            gsap.killTweensOf(proxies[idx]);
            gsap.to(proxies[idx], {
              p: 0,
              duration: 0.45,
              ease: 'power2.inOut',
              onUpdate: () => vis.setProgress(proxies[idx].p)
            });
          });
        }
      });

      ScrollTrigger.refresh();

      return () => {
        proxies.forEach((pr) => gsap.killTweensOf(pr));
        st.kill();
      };
    });

    // 3. Mobile (< 768px): stacked cards play once as each card enters the viewport
    mm.add('(max-width: 767px) and (prefers-reduced-motion: no-preference)', () => {
      const proxies = [{ p: 0 }, { p: 0 }];
      wealthStack.setProgress(0);
      expenseDonut.setProgress(0);

      const triggers = visuals.map((vis, idx) =>
        ScrollTrigger.create({
          trigger: cardEls[idx],
          start: 'top 82%',
          once: true,
          onEnter: () => {
            gsap.to(proxies[idx], {
              p: 1,
              duration: 1.35,
              ease: 'power2.out',
              onUpdate: () => vis.setProgress(proxies[idx].p)
            });
          }
        })
      );

      ScrollTrigger.refresh();

      return () => {
        proxies.forEach((pr) => gsap.killTweensOf(pr));
        triggers.forEach((t) => t.kill());
      };
    });

    return { wealthStack, expenseDonut, mm };
  }

  return { mount };
})();
