(function () {
  const { api, formatWon, formatDate, formatNumber, toast, describeSavings, getLedgerId, initContext } =
    window.MoneyLog;

  const now = new Date();
  let viewYear = now.getFullYear();
  let viewMonth = now.getMonth() + 1;
  let selectedDate = null;

  const monthLabel = document.getElementById('month-label');
  const calendarGrid = document.getElementById('calendar-grid');
  const dayTitle = document.getElementById('day-title');
  const dayList = document.getElementById('day-list');
  const dayEmpty = document.getElementById('day-empty');

  function ymQuery() {
    return `year=${viewYear}&month=${viewMonth}`;
  }

  function updateMonthLabel() {
    monthLabel.textContent = `${viewYear}년 ${viewMonth}월`;
  }

  function setSignedColor(el, value) {
    el.classList.remove('amount--income', 'amount--expense');
    if (value > 0) el.classList.add('amount--income');
    else if (value < 0) el.classList.add('amount--expense');
  }

  function shortWon(n) {
    const value = Number(n) || 0;
    if (Math.abs(value) >= 10000) {
      const man = value / 10000;
      const text = Number.isInteger(man) ? String(man) : man.toFixed(1);
      return text + '만';
    }
    return formatNumber(value);
  }

  function resetDayPanel() {
    selectedDate = null;
    dayTitle.textContent = '선택한 날짜';
    dayList.innerHTML = '';
    dayEmpty.hidden = false;
    dayEmpty.querySelector('.empty-state__title').textContent = '날짜를 선택하세요';
    dayEmpty.querySelector('.empty-state__desc').textContent =
      '달력에서 날짜를 누르면 그날 내역이 보입니다.';
  }

  async function loadSummary() {
    const ledgerId = getLedgerId();
    if (!ledgerId) return;

    const summary = await api(`/api/transactions/summary?ledgerId=${ledgerId}&${ymQuery()}`);
    const balanceEl = document.getElementById('summary-balance');
    const carryEl = document.getElementById('summary-carry');
    const incomeEl = document.getElementById('summary-income');
    const expenseEl = document.getElementById('summary-expense');
    const countEl = document.getElementById('summary-count');
    const metaEl = document.getElementById('summary-meta');

    setSignedColor(balanceEl, summary.balance);
    balanceEl.textContent = formatWon(summary.balance, true);

    setSignedColor(carryEl, summary.carryOver);
    carryEl.textContent = formatWon(summary.carryOver, true);

    incomeEl.textContent = '+' + formatWon(summary.income);
    expenseEl.textContent = summary.expense === 0 ? '-0원' : '-' + formatWon(summary.expense);
    countEl.textContent = summary.count + '건';
    metaEl.textContent =
      `이월 ${formatWon(summary.carryOver, true)} · 이번 달 ${formatWon(summary.monthNet, true)}`;

    renderFunSave(summary);
  }

  function renderFunSave(summary) {
    const box = document.getElementById('fun-save');
    const eyebrow = document.getElementById('fun-save-eyebrow');
    const title = document.getElementById('fun-save-title');
    const desc = document.getElementById('fun-save-desc');

    let amount = 0;
    let reason = '';

    if (summary.savedVsLastMonth > 0) {
      amount = summary.savedVsLastMonth;
      reason = '지난달보다 지출을 줄였어요';
    } else if (summary.monthNet > 0) {
      amount = summary.monthNet;
      reason = '이번 달 수입이 지출보다 많아요';
    }

    const analogy = describeSavings(amount);
    if (!analogy) {
      box.hidden = true;
      return;
    }

    box.hidden = false;
    eyebrow.textContent = '아끼기 성공';
    title.textContent = `${formatWon(amount)}이면 ${analogy.parts[0]} 살 만큼!`;
    desc.textContent = `${reason}. 대략 ${analogy.text} 정도 모은 셈이에요.`;
  }

  async function loadCalendar() {
    const ledgerId = getLedgerId();
    if (!ledgerId) return;

    const days = await api(`/api/transactions/calendar?ledgerId=${ledgerId}&${ymQuery()}`);
    calendarGrid.innerHTML = '';

    const firstDow = new Date(viewYear, viewMonth - 1, 1).getDay();
    for (let i = 0; i < firstDow; i++) {
      const empty = document.createElement('div');
      empty.className = 'cal-cell is-empty';
      calendarGrid.appendChild(empty);
    }

    const today = new Date();
    days.forEach((d) => {
      const date = d.date;
      const dayNum = Number(String(date).slice(8, 10));
      const dow = new Date(viewYear, viewMonth - 1, dayNum).getDay();

      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'cal-cell';
      btn.dataset.date = date;
      if (dow === 0) btn.classList.add('is-sun');
      if (dow === 6) btn.classList.add('is-sat');
      if (
        today.getFullYear() === viewYear &&
        today.getMonth() + 1 === viewMonth &&
        today.getDate() === dayNum
      ) {
        btn.classList.add('is-today');
      }
      if (selectedDate === date) btn.classList.add('is-selected');

      const dayEl = document.createElement('span');
      dayEl.className = 'cal-cell__day';
      dayEl.textContent = String(dayNum);
      btn.appendChild(dayEl);

      if (d.expense > 0) {
        const exp = document.createElement('span');
        exp.className = 'cal-cell__expense';
        exp.textContent = '-' + shortWon(d.expense);
        btn.appendChild(exp);
      }
      if (d.income > 0) {
        const inc = document.createElement('span');
        inc.className = 'cal-cell__income';
        inc.textContent = '+' + shortWon(d.income);
        btn.appendChild(inc);
      }

      btn.addEventListener('click', () => selectDay(date));
      calendarGrid.appendChild(btn);
    });
  }

  async function loadDayDetail(date) {
    const ledgerId = getLedgerId();
    if (!ledgerId || !date) return;

    dayTitle.textContent = formatDate(date);
    const items = await api(`/api/transactions/by-date?ledgerId=${ledgerId}&date=${date}`);
    dayList.innerHTML = '';

    if (!items.length) {
      dayEmpty.hidden = false;
      dayEmpty.querySelector('.empty-state__title').textContent = '이 날 내역이 없습니다';
      dayEmpty.querySelector('.empty-state__desc').textContent = '내역에서 추가해 보세요.';
      return;
    }

    dayEmpty.hidden = true;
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
      `;
      li.querySelector('.tx-item__title').textContent = tx.title;
      li.querySelector('.tx-item__meta').textContent = tx.category;
      li.querySelector('.amount').textContent = formatWon(signed, true);
      dayList.appendChild(li);
    });
  }

  async function selectDay(date) {
    selectedDate = date;
    await loadCalendar();
    await loadDayDetail(date);
  }

  async function loadRecent() {
    const ledgerId = getLedgerId();
    if (!ledgerId) return;

    const items = await api(`/api/transactions/recent?ledgerId=${ledgerId}&limit=5`);
    const listEl = document.getElementById('recent-list');
    const emptyEl = document.getElementById('recent-empty');
    listEl.innerHTML = '';

    if (!items.length) {
      emptyEl.hidden = false;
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
      `;
      li.querySelector('.tx-item__title').textContent = tx.title;
      li.querySelector('.tx-item__meta').textContent = `${tx.category} · ${formatDate(tx.date)}`;
      li.querySelector('.amount').textContent = formatWon(signed, true);
      listEl.appendChild(li);
    });
  }

  async function refresh() {
    updateMonthLabel();
    const monthPrefix = `${viewYear}-${String(viewMonth).padStart(2, '0')}`;
    if (selectedDate && !selectedDate.startsWith(monthPrefix)) {
      resetDayPanel();
    }
    await Promise.all([loadSummary(), loadCalendar(), loadRecent()]);
    if (selectedDate) {
      await loadDayDetail(selectedDate);
    }
  }

  document.getElementById('month-prev').addEventListener('click', () => {
    viewMonth -= 1;
    if (viewMonth < 1) {
      viewMonth = 12;
      viewYear -= 1;
    }
    refresh().catch((err) => toast(err.message, 'error'));
  });

  document.getElementById('month-next').addEventListener('click', () => {
    viewMonth += 1;
    if (viewMonth > 12) {
      viewMonth = 1;
      viewYear += 1;
    }
    refresh().catch((err) => toast(err.message, 'error'));
  });

  initContext()
    .then(refresh)
    .catch((err) => toast(err.message, 'error'));

  window.addEventListener('moneylog:contextchange', () => {
    refresh().catch((err) => toast(err.message, 'error'));
  });
})();
