document.addEventListener('DOMContentLoaded', async () => {
  await RRShell.initAuth(
    'transactions',
    'Transactions',
    '<button type="button" class="rr-btn rr-btn-secondary rr-btn-sm" id="btn-export-csv">Export CSV</button>' +
    '<button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="btn-new-tx">+ Add Transaction</button>'
  );

  const fSearch = document.getElementById('f-search');
  const fType = document.getElementById('f-type');
  const fCat = document.getElementById('f-category');
  const fMethod = document.getElementById('f-method');
  const fStart = document.getElementById('f-start');
  const fEnd = document.getElementById('f-end');
  const fSort = document.getElementById('f-sort');

  const txType = document.getElementById('tx-type');
  const txCat = document.getElementById('tx-category');
  const txMethod = document.getElementById('tx-method');

  RR.populateCategorySelect(fCat, 'ALL', true);
  RR.populatePaymentSelect(fMethod, true);
  RR.populateCategorySelect(txCat, 'EXPENSE');
  RR.populatePaymentSelect(txMethod);

  let currentPage = 0;
  let deleteId = null;

  function openCreate() {
    document.getElementById('tx-id').value = '';
    document.getElementById('tx-modal-title').textContent = 'Add Transaction';
    document.getElementById('tx-form').reset();
    txType.value = 'EXPENSE';
    RR.populateCategorySelect(txCat, 'EXPENSE');
    document.getElementById('tx-date').value = RR.todayISO();
    RR.openModal('tx-modal');
  }

  txType.addEventListener('change', () => RR.populateCategorySelect(txCat, txType.value));
  document.getElementById('btn-new-tx')?.addEventListener('click', openCreate);
  document.getElementById('empty-add-tx')?.addEventListener('click', openCreate);
  document.getElementById('btn-export-csv')?.addEventListener('click', () => {
    const btn = document.getElementById('btn-export-csv');
    const params = new URLSearchParams();
    if (fSearch.value.trim()) params.set('search', fSearch.value.trim());
    if (fType.value) params.set('type', fType.value);
    if (fCat.value) params.set('category', fCat.value);
    if (fMethod.value) params.set('paymentMethod', fMethod.value);
    if (fStart.value) params.set('startDate', fStart.value);
    if (fEnd.value) params.set('endDate', fEnd.value);
    const qs = params.toString();
    RR.withSubmitLock(btn, async () => {
      try {
        await RR.downloadCsv(`/api/transactions/export${qs ? '?' + qs : ''}`);
      } catch (err) {
        RR.toast(err.message || 'CSV export failed', 'error');
      }
    });
  });

  async function loadTransactions() {
    const params = new URLSearchParams({ page: currentPage, size: 10, sort: fSort.value });
    if (fSearch.value.trim()) params.set('search', fSearch.value.trim());
    if (fType.value) params.set('type', fType.value);
    if (fCat.value) params.set('category', fCat.value);
    if (fMethod.value) params.set('paymentMethod', fMethod.value);
    if (fStart.value) params.set('startDate', fStart.value);
    if (fEnd.value) params.set('endDate', fEnd.value);

    try {
      const data = await RR.api(`/api/transactions?${params.toString()}`, { skipAuthRedirect: true });
      renderTable(data);
    } catch (_) {
      // Static preview keeps empty state cleanly
    }
  }

  function renderTable(pageData) {
    const box = document.getElementById('tx-table-container');
    const pag = document.getElementById('tx-pagination');
    const items = pageData?.content || [];
    if (!items.length) {
      pag.style.display = 'none';
      box.innerHTML = `
        <div class="rr-empty-state">
          <h3>No matching transactions</h3>
          <p>Try adjusting your filters or add a new transaction.</p>
          <button type="button" class="rr-btn rr-btn-primary rr-btn-sm" id="empty-add-inline">Add transaction</button>
        </div>`;
      document.getElementById('empty-add-inline')?.addEventListener('click', openCreate);
      return;
    }

    box.innerHTML = `
      <div class="rr-table-wrap">
        <table class="rr-table">
          <thead>
            <tr>
              <th>Date</th>
              <th>Type</th>
              <th>Category</th>
              <th>Method</th>
              <th>Description</th>
              <th class="num">Amount</th>
              <th style="text-align:right;">Actions</th>
            </tr>
          </thead>
          <tbody>
            ${items.map((t) => `
              <tr>
                <td>${RR.escapeHtml(t.transactionDate)}</td>
                <td><span class="rr-badge ${t.type === 'INCOME' ? 'rr-badge-income' : 'rr-badge-expense'}">${RR.escapeHtml(t.type)}</span></td>
                <td>${RR.escapeHtml(t.category)}</td>
                <td>${RR.escapeHtml(t.paymentMethod)}</td>
                <td>${RR.escapeHtml(t.description || '-')}</td>
                <td class="num ${t.type === 'INCOME' ? 'text-income' : 'text-expense'}">${t.type === 'INCOME' ? '+' : '-'}${RR.formatINR(t.amount)}</td>
                <td style="text-align:right; white-space:nowrap;">
                  <button type="button" class="rr-btn rr-btn-ghost rr-btn-sm btn-edit-tx" data-id="${t.id}">Edit</button>
                  <button type="button" class="rr-btn rr-btn-danger rr-btn-sm btn-del-tx" data-id="${t.id}">Delete</button>
                </td>
              </tr>
            `).join('')}
          </tbody>
        </table>
      </div>
    `;

    pag.style.display = 'flex';
    const totalPages = pageData.totalPages || 1;
    document.getElementById('tx-page-info').textContent = `Page ${(pageData.number || 0) + 1} of ${totalPages} (${pageData.totalElements || items.length} records)`;
    document.getElementById('tx-prev').disabled = pageData.first;
    document.getElementById('tx-next').disabled = pageData.last;

    box.querySelectorAll('.btn-edit-tx').forEach((btn) => {
      btn.addEventListener('click', () => {
        const tx = items.find((i) => String(i.id) === btn.dataset.id);
        if (!tx) return;
        document.getElementById('tx-id').value = tx.id;
        document.getElementById('tx-modal-title').textContent = 'Edit Transaction';
        txType.value = tx.type;
        RR.populateCategorySelect(txCat, tx.type);
        txCat.value = tx.category;
        txMethod.value = tx.paymentMethod;
        document.getElementById('tx-amount').value = tx.amount;
        document.getElementById('tx-date').value = tx.transactionDate;
        document.getElementById('tx-desc').value = tx.description || '';
        RR.openModal('tx-modal');
      });
    });

    box.querySelectorAll('.btn-del-tx').forEach((btn) => {
      btn.addEventListener('click', () => {
        deleteId = btn.dataset.id;
        RR.openModal('tx-delete-modal');
      });
    });
  }

  [fType, fCat, fMethod, fStart, fEnd, fSort].forEach((el) => {
    el?.addEventListener('change', () => { currentPage = 0; loadTransactions(); });
  });
  let searchTimer;
  fSearch?.addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => { currentPage = 0; loadTransactions(); }, 250);
  });

  document.getElementById('f-reset')?.addEventListener('click', () => {
    [fSearch, fType, fCat, fMethod, fStart, fEnd].forEach((el) => { el.value = ''; });
    fSort.value = 'transactionDate,desc';
    currentPage = 0;
    loadTransactions();
  });

  document.getElementById('tx-prev')?.addEventListener('click', () => {
    if (currentPage > 0) { currentPage--; loadTransactions(); }
  });
  document.getElementById('tx-next')?.addEventListener('click', () => {
    currentPage++;
    loadTransactions();
  });

  document.getElementById('tx-form')?.addEventListener('submit', async (e) => {
    e.preventDefault();
    const id = document.getElementById('tx-id').value;
    const btn = document.getElementById('tx-submit');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(id ? `/api/transactions/${id}` : '/api/transactions', {
          method: id ? 'PUT' : 'POST',
          body: JSON.stringify({
            type: txType.value,
            amount: document.getElementById('tx-amount').value,
            category: txCat.value,
            paymentMethod: txMethod.value,
            transactionDate: document.getElementById('tx-date').value,
            description: document.getElementById('tx-desc').value.trim()
          })
        });
        RR.closeModal('tx-modal');
        RR.toast(id ? 'Transaction updated' : 'Transaction added', 'success');
        await loadTransactions();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  document.getElementById('tx-confirm-delete')?.addEventListener('click', async () => {
    if (!deleteId) return;
    const btn = document.getElementById('tx-confirm-delete');
    await RR.withSubmitLock(btn, async () => {
      try {
        await RR.api(`/api/transactions/${deleteId}`, { method: 'DELETE' });
        RR.closeModal('tx-delete-modal');
        deleteId = null;
        RR.toast('Transaction deleted', 'success');
        await loadTransactions();
      } catch (err) {
        RR.toast(err.message, 'error');
      }
    });
  });

  await loadTransactions();

  if (new URLSearchParams(window.location.search).get('export') === '1') {
    window.history.replaceState({}, '', '/transactions.html');
    try {
      await RR.downloadCsv('/api/transactions/export');
    } catch (err) {
      RR.toast(err.message || 'CSV export failed', 'error');
    }
  }
});
