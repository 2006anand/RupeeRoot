window.RR = (() => {
  const inrFormatter = new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 0,
    maximumFractionDigits: 2
  });

  const CATEGORIES = {
    INCOME: [
      'Salary',
      'Pocket Money',
      'Scholarship',
      'Freelancing',
      'Business',
      'Investment Returns',
      'Other'
    ],
    EXPENSE: [
      'Food',
      'Transportation',
      'Education',
      'Shopping',
      'Entertainment',
      'Healthcare',
      'Bills',
      'Rent',
      'Subscriptions',
      'Other'
    ]
  };

  const PAYMENT_METHODS = [
    { value: 'UPI', label: 'UPI' },
    { value: 'CASH', label: 'Cash' },
    { value: 'CARD', label: 'Card' },
    { value: 'BANK_TRANSFER', label: 'Bank Transfer' },
    { value: 'WALLET', label: 'Wallet' },
    { value: 'OTHER', label: 'Other' }
  ];

  const CHART_COLORS = [
    '#3CC3DA', '#2F6470', '#1F8A68', '#5ED3E6', '#F2A93B',
    '#E06D7A', '#7AB8C4', '#3D8FA1', '#95DCE8', '#527B85'
  ];

  function formatINR(value) {
    const num = Number(value ?? 0);
    return Number.isFinite(num) ? inrFormatter.format(num) : '₹0';
  }

  function escapeHtml(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function getCookie(name) {
    const prefix = name + '=';
    for (const part of document.cookie.split(';')) {
      const trimmed = part.trim();
      if (trimmed.startsWith(prefix)) {
        return decodeURIComponent(trimmed.slice(prefix.length));
      }
    }
    return '';
  }

  function ensureToastContainer() {
    let el = document.getElementById('rr-toast-container');
    if (!el) {
      el = document.createElement('div');
      el.id = 'rr-toast-container';
      el.className = 'rr-toast-container';
      el.setAttribute('aria-live', 'polite');
      document.body.appendChild(el);
    }
    return el;
  }

  function toast(message, type = 'info') {
    const container = ensureToastContainer();
    const item = document.createElement('div');
    item.className = `rr-toast ${type}`;
    item.textContent = message;
    container.appendChild(item);
    setTimeout(() => {
      item.remove();
    }, 4000);
  }

  function openModal(id) {
    const modal = document.getElementById(id);
    if (!modal) return;
    modal.classList.add('open');
    modal.setAttribute('aria-hidden', 'false');
  }

  function closeModal(id) {
    const modal = document.getElementById(id);
    if (!modal) return;
    modal.classList.remove('open');
    modal.setAttribute('aria-hidden', 'true');
  }

  document.addEventListener('click', (e) => {
    const closeBtn = e.target.closest('[data-close-modal]');
    if (closeBtn) {
      closeModal(closeBtn.getAttribute('data-close-modal'));
      return;
    }
    if (e.target.classList.contains('rr-modal-backdrop')) {
      e.target.classList.remove('open');
      e.target.setAttribute('aria-hidden', 'true');
    }
  });

  document.addEventListener('keydown', (e) => {
    if (e.key === 'Escape') {
      document.querySelectorAll('.rr-modal-backdrop.open').forEach((m) => {
        m.classList.remove('open');
        m.setAttribute('aria-hidden', 'true');
      });
    }
  });

  async function api(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = new Headers(options.headers || {});
    if (options.body && !(options.body instanceof FormData) && !headers.has('Content-Type')) {
      headers.set('Content-Type', 'application/json');
    }
    if (!['GET', 'HEAD', 'OPTIONS', 'TRACE'].includes(method)) {
      const xsrf = getCookie('XSRF-TOKEN');
      if (xsrf) headers.set('X-XSRF-TOKEN', xsrf);
    }

    const res = await fetch(url, {
      credentials: 'same-origin',
      ...options,
      method,
      headers
    });

    const contentType = res.headers.get('content-type') || '';
    const data = contentType.includes('application/json')
      ? await res.json().catch(() => null)
      : null;

    if (!res.ok) {
      if (res.status === 401 && !options.skipAuthRedirect) {
        window.location.href = `/?auth=login&next=${encodeURIComponent(window.location.pathname)}`;
      }
      const err = new Error(data?.message || `Request failed (${res.status})`);
      err.status = res.status;
      err.fieldErrors = data?.fieldErrors || {};
      throw err;
    }
    return data;
  }

  async function withSubmitLock(btn, fn) {
    if (!btn || btn.disabled) return;
    btn.disabled = true;
    try {
      return await fn();
    } finally {
      btn.disabled = false;
    }
  }

  function populateCategorySelect(selectEl, type, includeAll = false) {
    if (!selectEl) return;
    const list = type === 'ALL'
      ? [...new Set([...CATEGORIES.INCOME, ...CATEGORIES.EXPENSE])]
      : (CATEGORIES[type] || []);
    selectEl.innerHTML = (includeAll ? '<option value="">All Categories</option>' : '') +
      list.map((c) => `<option value="${escapeHtml(c)}">${escapeHtml(c)}</option>`).join('');
  }

  function populatePaymentSelect(selectEl, includeAll = false) {
    if (!selectEl) return;
    selectEl.innerHTML = (includeAll ? '<option value="">All Methods</option>' : '') +
      PAYMENT_METHODS.map((m) => `<option value="${m.value}">${escapeHtml(m.label)}</option>`).join('');
  }

  function todayISO() {
    const d = new Date();
    const offset = d.getTimezoneOffset();
    const local = new Date(d.getTime() - offset * 60000);
    return local.toISOString().slice(0, 10);
  }

  async function downloadCsv(url, filename = 'rupeeroot-transactions.csv') {
    const res = await fetch(url, {
      credentials: 'same-origin',
      headers: { Accept: 'text/csv,*/*' }
    });
    if (res.status === 401) {
      window.location.href = `/?auth=login&next=${encodeURIComponent(window.location.pathname)}`;
      return false;
    }
    if (!res.ok) {
      throw new Error(`Export failed (${res.status})`);
    }
    const blob = await res.blob();
    const objUrl = URL.createObjectURL(blob);
    const link = document.createElement('a');
    link.href = objUrl;
    link.download = filename;
    document.body.appendChild(link);
    link.click();
    link.remove();
    setTimeout(() => URL.revokeObjectURL(objUrl), 1000);
    toast('Transactions exported as CSV', 'success');
    return true;
  }

  return {
    CATEGORIES,
    PAYMENT_METHODS,
    CHART_COLORS,
    formatINR,
    escapeHtml,
    toast,
    openModal,
    closeModal,
    api,
    withSubmitLock,
    populateCategorySelect,
    populatePaymentSelect,
    todayISO,
    downloadCsv
  };
})();
