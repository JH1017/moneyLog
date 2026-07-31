(function () {
  const {
    api,
    formatWon,
    formatDate,
    formatNumber,
    parseAmount,
    toast,
    confirm,
    getLedgerId,
    initContext,
  } = window.MoneyLog;

  const form = document.getElementById('tx-form');
  const searchForm = document.getElementById('search-form');
  const listEl = document.getElementById('tx-list');
  const emptyEl = document.getElementById('tx-empty');
  const searchCount = document.getElementById('search-count');
  const dateInput = document.getElementById('date');
  const amountInput = document.getElementById('amount');
  const categorySelect = document.getElementById('category');
  const categoryHint = document.getElementById('category-hint');
  const searchCategory = document.getElementById('search-category');

  dateInput.value = new Date().toISOString().slice(0, 10);

  function getAmount() {
    return parseAmount(amountInput.value);
  }

  function setAmount(value) {
    const n = Math.max(0, Math.floor(Number(value) || 0));
    amountInput.value = n === 0 ? '' : formatNumber(n);
  }

  function selectedType() {
    const checked = form.querySelector('input[name="type"]:checked');
    return checked ? checked.value : 'EXPENSE';
  }

  function buildSearchQuery() {
    const data = new FormData(searchForm);
    const params = new URLSearchParams();
    const q = String(data.get('q') || '').trim();
    const type = String(data.get('type') || '');
    const category = String(data.get('category') || '');
    const from = String(data.get('from') || '');
    const to = String(data.get('to') || '');

    if (q) params.set('q', q);
    if (type) params.set('type', type);
    if (category) params.set('category', category);
    if (from) params.set('from', from);
    if (to) params.set('to', to);
    return params;
  }

  function hasActiveFilters() {
    return [...buildSearchQuery().keys()].length > 0;
  }

  async function loadCategories() {
    const type = selectedType();
    const items = await api(`/api/categories?type=${type}`);
    const previous = categorySelect.value;
    categorySelect.innerHTML = '<option value="">선택하세요</option>';

    items.forEach((cat) => {
      const option = document.createElement('option');
      option.value = cat.name;
      option.textContent = cat.name;
      categorySelect.appendChild(option);
    });

    if ([...categorySelect.options].some((o) => o.value === previous)) {
      categorySelect.value = previous;
    }

    categoryHint.hidden = items.length > 0;
  }

  async function loadSearchCategories() {
    const items = await api('/api/categories');
    const previous = searchCategory.value;
    searchCategory.innerHTML = '<option value="">전체</option>';
    items.forEach((cat) => {
      const option = document.createElement('option');
      option.value = cat.name;
      option.textContent = `${cat.name} (${cat.type === 'INCOME' ? '수입' : '지출'})`;
      searchCategory.appendChild(option);
    });
    if ([...searchCategory.options].some((o) => o.value === previous)) {
      searchCategory.value = previous;
    }
  }

  async function loadList() {
    const ledgerId = getLedgerId();
    if (!ledgerId) return;

    const params = buildSearchQuery();
    params.set('ledgerId', String(ledgerId));
    const items = await api(`/api/transactions?${params.toString()}`);
    listEl.innerHTML = '';

    const filtering = hasActiveFilters();
    searchCount.textContent = filtering ? `${items.length}건 찾음` : `전체 ${items.length}건`;

    if (!items.length) {
      emptyEl.hidden = false;
      emptyEl.querySelector('.empty-state__title').textContent = filtering
        ? '검색 결과가 없습니다'
        : '아직 내역이 없습니다';
      emptyEl.querySelector('.empty-state__desc').textContent = filtering
        ? '조건을 바꿔서 다시 검색해 보세요.'
        : '위에서 첫 수입·지출을 추가해 보세요.';
      return;
    }

    emptyEl.hidden = true;
    items.forEach((tx) => {
      const li = document.createElement('li');
      li.className = 'tx-item';
      const signed = tx.type === 'INCOME' ? tx.amount : -tx.amount;
      const amountClass = tx.type === 'INCOME' ? 'amount amount--income' : 'amount amount--expense';

      li.innerHTML = `
        <div>
          <p class="tx-item__title"></p>
          <p class="tx-item__meta"></p>
        </div>
        <span class="${amountClass}"></span>
        <div class="tx-item__actions">
          <button type="button" class="btn btn--small btn--danger" data-delete>삭제</button>
        </div>
      `;

      li.querySelector('.tx-item__title').textContent = tx.title;
      li.querySelector('.tx-item__meta').textContent = `${tx.category} · ${formatDate(tx.date)}`;
      li.querySelector('.amount').textContent = formatWon(signed, true);
      li.querySelector('[data-delete]').addEventListener('click', () => remove(tx.id));
      listEl.appendChild(li);
    });
  }

  async function remove(id) {
    const ok = await confirm('이 내역을 삭제할까요?', {
      title: '내역 삭제',
      confirmText: '삭제',
    });
    if (!ok) return;
    try {
      await api(`/api/transactions/${id}`, { method: 'DELETE' });
      toast('삭제했습니다.', 'success');
      await loadList();
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  amountInput.addEventListener('input', () => {
    const cursor = amountInput.selectionStart ?? amountInput.value.length;
    const before = amountInput.value.slice(0, cursor);
    const digitsBeforeCursor = before.replace(/[^\d]/g, '').length;

    const raw = amountInput.value.replace(/[^\d]/g, '').slice(0, 12);
    if (!raw) {
      amountInput.value = '';
      return;
    }

    const formatted = formatNumber(Number(raw));
    amountInput.value = formatted;

    let pos = 0;
    let seen = 0;
    while (pos < formatted.length && seen < digitsBeforeCursor) {
      if (/\d/.test(formatted[pos])) seen += 1;
      pos += 1;
    }
    amountInput.setSelectionRange(pos, pos);
  });

  document.querySelectorAll('.amount-chip[data-add]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const add = Number(btn.dataset.add) || 0;
      setAmount(getAmount() + add);
      amountInput.focus();
    });
  });

  document.querySelector('[data-clear]')?.addEventListener('click', () => {
    setAmount(0);
    amountInput.focus();
  });

  form.querySelectorAll('input[name="type"]').forEach((input) => {
    input.addEventListener('change', () => {
      loadCategories().catch((err) => toast(err.message, 'error'));
    });
  });

  form.addEventListener('reset', () => {
    setTimeout(() => {
      dateInput.value = new Date().toISOString().slice(0, 10);
      setAmount(0);
      loadCategories().catch((err) => toast(err.message, 'error'));
    }, 0);
  });

  searchForm.addEventListener('submit', (e) => {
    e.preventDefault();
    loadList().catch((err) => toast(err.message, 'error'));
  });

  document.getElementById('search-reset').addEventListener('click', () => {
    searchForm.reset();
    loadList().catch((err) => toast(err.message, 'error'));
  });

  // live search on keyword (debounce)
  let searchTimer = null;
  document.getElementById('search-q').addEventListener('input', () => {
    clearTimeout(searchTimer);
    searchTimer = setTimeout(() => {
      loadList().catch((err) => toast(err.message, 'error'));
    }, 250);
  });

  ['search-type', 'search-category', 'search-from', 'search-to'].forEach((id) => {
    document.getElementById(id).addEventListener('change', () => {
      loadList().catch((err) => toast(err.message, 'error'));
    });
  });

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const ledgerId = getLedgerId();
    if (!ledgerId) {
      toast('가계부를 선택해 주세요.', 'error');
      return;
    }

    const data = new FormData(form);
    const category = String(data.get('category') || '').trim();
    const amount = getAmount();

    if (!amount || amount < 1) {
      toast('금액을 입력해 주세요.', 'error');
      amountInput.focus();
      return;
    }
    if (!category) {
      toast('카테고리를 선택해 주세요.', 'error');
      return;
    }

    const body = {
      ledgerId,
      type: data.get('type'),
      amount,
      title: String(data.get('title') || '').trim(),
      category,
      date: data.get('date'),
    };

    try {
      await api('/api/transactions', {
        method: 'POST',
        body: JSON.stringify(body),
      });
      form.reset();
      dateInput.value = new Date().toISOString().slice(0, 10);
      document.getElementById('type-expense').checked = true;
      setAmount(0);
      toast('저장했습니다.', 'success');
      await Promise.all([loadCategories(), loadSearchCategories(), loadList()]);
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  async function refresh() {
    await Promise.all([loadCategories(), loadSearchCategories(), loadList()]);
  }

  initContext()
    .then(refresh)
    .catch((err) => toast(err.message, 'error'));

  window.addEventListener('moneylog:contextchange', () => {
    refresh().catch((err) => toast(err.message, 'error'));
  });
})();
