window.RRShell = (() => {
  const NAV_ITEMS = [
    {
      href: '/dashboard.html',
      key: 'dashboard',
      label: 'Dashboard',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9" rx="1"/><rect x="14" y="3" width="7" height="5" rx="1"/><rect x="14" y="12" width="7" height="9" rx="1"/><rect x="3" y="16" width="7" height="5" rx="1"/></svg>'
    },
    {
      href: '/transactions.html',
      key: 'transactions',
      label: 'Transactions',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8 7h12m0 0-4-4m4 4-4 4m0 6H4m0 0 4 4m-4-4 4-4"/></svg>'
    },
    {
      href: '/budgets.html',
      key: 'budgets',
      label: 'Budgets',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12V7H5a2 2 0 0 1 0-4h14v4"/><path d="M3 5v14a2 2 0 0 0 2 2h16v-5"/><path d="M18 12a2 2 0 0 0 0 4h4v-4Z"/></svg>'
    },
    {
      href: '/goals.html',
      key: 'goals',
      label: 'Goals',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="5"/><circle cx="12" cy="12" r="1.5"/></svg>'
    },
    {
      href: '/recurring.html',
      key: 'recurring',
      label: 'Recurring',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12a9 9 0 1 1-2.64-6.36"/><polyline points="21 3 21 9 15 9"/></svg>'
    },
    {
      href: '/splits.html',
      key: 'splits',
      label: 'Split & IOUs',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>'
    },
    {
      href: '/analytics.html',
      key: 'analytics',
      label: 'Analytics',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M3 3v18h18"/><path d="m19 9-5 5-4-4-3 3"/></svg>'
    },
    {
      href: '/health-score.html',
      key: 'health-score',
      label: 'Health Score',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10Z"/></svg>'
    },
    {
      href: '/profile.html',
      key: 'profile',
      label: 'Profile',
      icon: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="4"/><path d="M4 20a8 8 0 0 1 16 0"/></svg>'
    }
  ];

  function render(activeKey, title, actionsHtml = '') {
    if (!document.querySelector('link[rel="icon"]')) {
      const iconLink = document.createElement('link');
      iconLink.rel = 'icon';
      iconLink.type = 'image/png';
      iconLink.href = '/images/rupeeroot-logo.png';
      document.head.appendChild(iconLink);
    }

    const sidebar = document.getElementById('rr-sidebar');
    const header = document.getElementById('rr-header');
    const backdrop = document.getElementById('rr-sidebar-backdrop');

    if (sidebar) {
      sidebar.innerHTML = `
        <div>
          <a href="/dashboard.html" class="rr-brand">
            <span class="rr-brand-mark" aria-hidden="true">
              <img src="/images/rupeeroot-logo.png" alt="RupeeRoot logo" class="rr-brand-logo" />
            </span>
            <span>RupeeRoot</span>
          </a>
          <nav class="rr-nav" aria-label="Main navigation">
            ${NAV_ITEMS.map((item) => `
              <a href="${item.href}" class="rr-nav-link ${item.key === activeKey ? 'active' : ''}">
                ${item.icon}
                <span>${item.label}</span>
              </a>
            `).join('')}
          </nav>
        </div>
        <div class="rr-sidebar-footer">
          <div class="rr-user-chip">
            <div class="rr-avatar" id="rr-user-avatar">RR</div>
            <div class="rr-user-meta">
              <div class="rr-user-name" id="rr-user-name">Loading...</div>
              <div class="rr-user-email" id="rr-user-email"></div>
            </div>
          </div>
          <button type="button" class="rr-btn rr-btn-secondary rr-btn-sm" id="rr-logout-btn">
            <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4"/><polyline points="16 17 21 12 16 7"/><line x1="21" y1="12" x2="9" y2="12"/></svg>
            Sign out
          </button>
          <a href="/" class="rr-btn rr-btn-ghost rr-btn-sm" style="justify-content:center;">&larr; Home Page</a>
        </div>
      `;
    }

    if (header) {
      header.innerHTML = `
        <div class="rr-header-top">
          <div class="rr-header-left">
            <button type="button" class="rr-btn rr-btn-ghost rr-btn-icon rr-menu-toggle" id="rr-menu-btn" aria-label="Open navigation">
              <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><line x1="3" y1="6" x2="21" y2="6"/><line x1="3" y1="12" x2="21" y2="12"/><line x1="3" y1="18" x2="21" y2="18"/></svg>
            </button>
            <div class="rr-history-nav" role="group" aria-label="Page navigation">
              <button type="button" class="rr-btn rr-history-btn" id="rr-nav-back" title="Go back" aria-label="Go back">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m15 18-6-6 6-6"/></svg>
              </button>
              <button type="button" class="rr-btn rr-history-btn" id="rr-nav-forward" title="Go forward" aria-label="Go forward">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.1" stroke-linecap="round" stroke-linejoin="round"><path d="m9 18 6-6-6-6"/></svg>
              </button>
              <a href="/" class="rr-btn rr-btn-secondary rr-btn-sm" id="rr-nav-home" title="Main Home Page" style="min-height:34px;">
                <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5 12 3l9 7.5"/><path d="M5 10v10a1 1 0 0 0 1 1h4v-6h4v6h4a1 1 0 0 0 1-1V10"/></svg>
                <span>Home</span>
              </a>
            </div>
            <h1 class="rr-page-title">${RR.escapeHtml(title)}</h1>
          </div>
          <div class="rr-landing-actions">
            <div class="rr-alert-wrap">
              <button type="button" class="rr-btn rr-btn-ghost rr-btn-icon" id="rr-alert-btn" aria-label="Notifications">
                <svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M18 8A6 6 0 0 0 6 8c0 7-3 9-3 9h18s-3-2-3-9"/><path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>
              </button>
              <span class="rr-alert-count" id="rr-alert-count" style="display:none;">0</span>
              <div class="rr-alert-popover" id="rr-alert-popover">
                <div style="font-size:var(--text-sm); font-weight:700; margin-bottom:var(--space-2);">Alerts</div>
                <div id="rr-alert-list" class="text-muted" style="font-size:var(--text-xs);">No active alerts</div>
              </div>
            </div>
            ${actionsHtml}
          </div>
        </div>
        <nav class="rr-header-tabs" aria-label="Module tabs">
          <a href="/" class="rr-header-tab">Home</a>
          ${NAV_ITEMS.map((item) => `
            <a href="${item.href}" class="rr-header-tab ${item.key === activeKey ? 'active' : ''}">${item.label}</a>
          `).join('')}
        </nav>
      `;
    }

    const menuBtn = document.getElementById('rr-menu-btn');
    const toggleSidebar = (open) => {
      sidebar?.classList.toggle('open', open);
      backdrop?.classList.toggle('open', open);
    };
    menuBtn?.addEventListener('click', () => toggleSidebar(!sidebar.classList.contains('open')));
    backdrop?.addEventListener('click', () => toggleSidebar(false));

    document.getElementById('rr-nav-back')?.addEventListener('click', () => {
      if (window.history.length > 1) {
        window.history.back();
      } else {
        window.location.href = activeKey === 'dashboard' ? '/' : '/dashboard.html';
      }
    });
    document.getElementById('rr-nav-forward')?.addEventListener('click', () => {
      window.history.forward();
    });

    document.getElementById('rr-logout-btn')?.addEventListener('click', async () => {
      try {
        await RR.api('/api/auth/logout', { method: 'POST', skipAuthRedirect: true });
      } catch (_) {
        // Proceed to home even if session already expired
      }
      window.location.href = '/';
    });

    const alertBtn = document.getElementById('rr-alert-btn');
    const alertPop = document.getElementById('rr-alert-popover');
    alertBtn?.addEventListener('click', (e) => {
      e.stopPropagation();
      alertPop?.classList.toggle('open');
    });
    document.addEventListener('click', (e) => {
      if (alertPop && !alertPop.contains(e.target) && e.target !== alertBtn) {
        alertPop.classList.remove('open');
      }
    });
  }

  async function loadAlerts() {
    try {
      const alerts = await RR.api('/api/alerts', { skipAuthRedirect: true });
      const countEl = document.getElementById('rr-alert-count');
      const listEl = document.getElementById('rr-alert-list');
      if (!alerts || !alerts.length) {
        if (countEl) countEl.style.display = 'none';
        if (listEl) listEl.innerHTML = '<div class="text-muted" style="padding:var(--space-2);">All clear—no budget warnings or bills due soon.</div>';
        return;
      }
      if (countEl) {
        countEl.textContent = String(alerts.length);
        countEl.style.display = 'inline-flex';
      }
      if (listEl) {
        listEl.innerHTML = alerts.map((a) => `
          <a href="${RR.escapeHtml(a.link)}" class="rr-alert-item ${RR.escapeHtml(a.severity)}">
            <div style="font-size:var(--text-xs); font-weight:700; color:var(--text-primary);">${RR.escapeHtml(a.title)}</div>
            <div style="font-size:var(--text-xs); color:var(--text-secondary);">${RR.escapeHtml(a.message)}</div>
          </a>
        `).join('');
      }
    } catch (_) {
      // Ignore if unauthenticated
    }
  }

  async function initAuth(activeKey, title, actionsHtml = '') {
    render(activeKey, title, actionsHtml);
    try {
      const user = await RR.api('/api/auth/me', { skipAuthRedirect: true });
      const nameEl = document.getElementById('rr-user-name');
      const emailEl = document.getElementById('rr-user-email');
      const avatarEl = document.getElementById('rr-user-avatar');
      if (nameEl) nameEl.textContent = user.fullName || 'RupeeRoot User';
      if (emailEl) emailEl.textContent = user.email || '';
      if (avatarEl && user.fullName) {
        const parts = user.fullName.trim().split(/\s+/);
        avatarEl.textContent = parts.slice(0, 2).map((p) => p[0].toUpperCase()).join('');
      }
      await loadAlerts();
      return user;
    } catch (err) {
      if (err.status === 401) {
        window.location.href = `/?auth=login&next=${encodeURIComponent(window.location.pathname)}`;
      } else {
        const nameEl = document.getElementById('rr-user-name');
        if (nameEl) nameEl.textContent = 'Preview Mode';
      }
      return null;
    }
  }

  return { render, initAuth };
})();
