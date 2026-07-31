(function () {
  const TOKEN_KEY = 'moneylog.token';
  const USER_KEY = 'moneylog.user';
  const LEDGER_KEY = 'moneylog.ledgerId';

  const path = window.location.pathname.replace(/\/$/, '') || '/';
  const file = path.split('/').pop() || 'index.html';
  const isLoginPage = file === 'login.html';

  document.querySelectorAll('[data-nav]').forEach((link) => {
    const href = link.getAttribute('href') || '';
    const target = href.split('/').pop();
    const isHome =
      (file === '' || file === 'index.html' || file === '/') &&
      (target === 'index.html' || target === '/' || target === '');
    const isMatch = target === file;

    if (isHome || isMatch) {
      link.classList.add('is-active');
      link.setAttribute('aria-current', 'page');
    }
  });

  function getToken() {
    return localStorage.getItem(TOKEN_KEY);
  }

  function setToken(token) {
    localStorage.setItem(TOKEN_KEY, token);
  }

  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
    localStorage.removeItem(LEDGER_KEY);
  }

  function getSessionUser() {
    try {
      return JSON.parse(localStorage.getItem(USER_KEY) || 'null');
    } catch {
      return null;
    }
  }

  function setSessionUser(user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function getUserId() {
    const user = getSessionUser();
    return user && user.id != null ? Number(user.id) : null;
  }

  function getLedgerId() {
    const v = localStorage.getItem(LEDGER_KEY);
    return v ? Number(v) : null;
  }

  function setLedgerId(id) {
    localStorage.setItem(LEDGER_KEY, String(id));
  }

  function formatWon(n, withSign) {
    const value = Number(n) || 0;
    const abs = Math.abs(value).toLocaleString('ko-KR') + '원';
    if (withSign) {
      if (value > 0) return '+' + abs;
      if (value < 0) return '-' + abs;
      return abs;
    }
    if (value < 0) return '-' + abs;
    return abs;
  }

  function formatNumber(n) {
    const value = Number(n) || 0;
    return value.toLocaleString('ko-KR');
  }

  function parseAmount(text) {
    const digits = String(text || '').replace(/[^\d]/g, '');
    if (!digits) return 0;
    return Number(digits);
  }

  function formatDate(iso) {
    if (!iso) return '';
    const d = new Date(iso + 'T00:00:00');
    return d.toLocaleDateString('ko-KR', {
      year: 'numeric',
      month: 'long',
      day: 'numeric',
    });
  }

  async function api(url, options = {}) {
    const headers = {
      'Content-Type': 'application/json',
      ...(options.headers || {}),
    };
    const token = getToken();
    if (token && !options.skipAuth) {
      headers['X-Auth-Token'] = token;
    }

    const { skipAuth, ...fetchOptions } = options;
    const res = await fetch(url, { ...fetchOptions, headers });
    if (res.status === 204) return null;
    const data = await res.json().catch(() => ({}));
    if (!res.ok) {
      if (res.status === 401 && !isLoginPage && !options.skipAuth) {
        clearSession();
        window.location.replace('/login.html');
        throw new Error(data.message || '로그인이 필요합니다.');
      }
      const message =
        data.message ||
        (typeof data.error === 'string' ? data.error : null) ||
        `요청에 실패했습니다. (${res.status})`;
      throw new Error(message);
    }
    return data;
  }

  function ensureToastStack() {
    let stack = document.querySelector('.toast-stack');
    if (!stack) {
      stack = document.createElement('div');
      stack.className = 'toast-stack';
      document.body.appendChild(stack);
    }
    return stack;
  }

  function toast(message, type = 'info') {
    const stack = ensureToastStack();
    const el = document.createElement('div');
    el.className = `toast toast--${type}`;
    const icons = { success: '✓', error: '!', info: 'i' };
    el.innerHTML = `
      <span class="toast__icon" aria-hidden="true"></span>
      <span class="toast__body"></span>
    `;
    el.querySelector('.toast__icon').textContent = icons[type] || icons.info;
    el.querySelector('.toast__body').textContent = message;
    stack.appendChild(el);
    requestAnimationFrame(() => el.classList.add('is-visible'));

    const hide = () => {
      el.classList.add('is-leaving');
      el.classList.remove('is-visible');
      setTimeout(() => el.remove(), 220);
    };
    setTimeout(hide, type === 'error' ? 3200 : 2200);
  }

  function openDialog({ title, message, eyebrow, confirmText, cancelText, danger }) {
    return new Promise((resolve) => {
      const overlay = document.createElement('div');
      overlay.className = 'ml-overlay';
      overlay.innerHTML = `
        <div class="ml-dialog ${danger ? 'ml-dialog--danger' : ''}" role="dialog" aria-modal="true">
          <p class="ml-dialog__eyebrow"></p>
          <h3 class="ml-dialog__title"></h3>
          <p class="ml-dialog__message"></p>
          <div class="ml-dialog__actions"></div>
        </div>
      `;

      const dialog = overlay.querySelector('.ml-dialog');
      overlay.querySelector('.ml-dialog__eyebrow').textContent = eyebrow || 'MoneyLog';
      overlay.querySelector('.ml-dialog__title').textContent = title || '알림';
      overlay.querySelector('.ml-dialog__message').textContent = message || '';

      const actions = overlay.querySelector('.ml-dialog__actions');
      const close = (result) => {
        overlay.classList.remove('is-open');
        setTimeout(() => {
          overlay.remove();
          resolve(result);
        }, 180);
      };

      if (cancelText) {
        const cancelBtn = document.createElement('button');
        cancelBtn.type = 'button';
        cancelBtn.className = 'btn btn--ghost';
        cancelBtn.textContent = cancelText;
        cancelBtn.addEventListener('click', () => close(false));
        actions.appendChild(cancelBtn);
      }

      const okBtn = document.createElement('button');
      okBtn.type = 'button';
      okBtn.className = danger ? 'btn btn--danger btn--dialog-danger' : 'btn';
      okBtn.textContent = confirmText || '확인';
      okBtn.addEventListener('click', () => close(true));
      actions.appendChild(okBtn);

      overlay.addEventListener('click', (e) => {
        if (e.target === overlay && cancelText) close(false);
      });

      const onKey = (e) => {
        if (e.key === 'Escape' && cancelText) {
          document.removeEventListener('keydown', onKey);
          close(false);
        }
        if (e.key === 'Enter') {
          document.removeEventListener('keydown', onKey);
          close(true);
        }
      };
      document.addEventListener('keydown', onKey);

      document.body.appendChild(overlay);
      requestAnimationFrame(() => overlay.classList.add('is-open'));
      okBtn.focus();
    });
  }

  function alert(message, options = {}) {
    return openDialog({
      title: options.title || '알림',
      message,
      eyebrow: options.eyebrow || '안내',
      confirmText: options.confirmText || '확인',
      danger: !!options.danger,
    });
  }

  function confirm(message, options = {}) {
    return openDialog({
      title: options.title || '확인',
      message,
      eyebrow: options.eyebrow || '확인이 필요해요',
      confirmText: options.confirmText || '확인',
      cancelText: options.cancelText || '취소',
      danger: options.danger !== false,
    });
  }

  const FUN_ITEMS = [
    { name: '소고기 등심 1인분', price: 20000 },
    { name: '치킨 한 마리', price: 22000 },
    { name: '영화 티켓', price: 15000 },
    { name: '넷플릭스 한 달', price: 17000 },
    { name: '배달 떡볶이 세트', price: 12000 },
    { name: '편의점 도시락', price: 5500 },
    { name: '아메리카노', price: 4500 },
    { name: '버스·지하철 10회', price: 14000 },
    { name: '빵 하나 + 음료', price: 7000 },
    { name: '아이스크림', price: 3000 },
    { name: '츄파춥스', price: 500 },
  ];

  function describeSavings(amount) {
    let remain = Math.floor(Number(amount) || 0);
    if (remain < 500) return null;

    const picked = [];
    const items = [...FUN_ITEMS].sort((a, b) => b.price - a.price);

    for (const item of items) {
      if (picked.length >= 3) break;
      const count = Math.floor(remain / item.price);
      if (count <= 0) continue;
      const use = Math.min(count, 5);
      picked.push({ name: item.name, count: use, price: item.price });
      remain -= use * item.price;
    }

    if (!picked.length) return null;

    const parts = picked.map((p) => (p.count > 1 ? `${p.name} ${p.count}개` : p.name));
    return {
      parts,
      text: parts.join(' · '),
      leftover: remain,
    };
  }

  function ensureContextUi() {
    const sidebar = document.querySelector('.sidebar');
    if (!sidebar || document.querySelector('.app-context')) return;

    const box = document.createElement('div');
    box.className = 'app-context';
    box.innerHTML = `
      <div class="app-context__user">
        <span class="app-context__label">로그인</span>
        <strong id="context-user-name">-</strong>
        <button type="button" class="btn btn--ghost btn--small" id="logout-btn">로그아웃</button>
      </div>
      <label class="app-context__field">
        <span>가계부</span>
        <select id="context-ledger"></select>
      </label>
    `;
    const nav = sidebar.querySelector('.nav');
    if (nav) sidebar.insertBefore(box, nav);
    else sidebar.appendChild(box);
  }

  async function logout() {
    try {
      await api('/api/auth/logout', { method: 'POST' });
    } catch (_) {
      // ignore
    }
    clearSession();
    window.location.replace('/login.html');
  }

  async function initContext() {
    if (isLoginPage) return null;

    if (!getToken()) {
      window.location.replace('/login.html');
      return null;
    }

    ensureContextUi();
    const ledgerSelect = document.getElementById('context-ledger');
    const nameEl = document.getElementById('context-user-name');
    const logoutBtn = document.getElementById('logout-btn');
    if (!ledgerSelect) return null;

    let me;
    try {
      me = await api('/api/auth/me');
      setSessionUser(me);
    } catch (err) {
      clearSession();
      window.location.replace('/login.html');
      return null;
    }

    if (nameEl) {
      const badge = me.superAdmin ? '슈퍼관리자' : me.role === 'ADMIN' ? '관리자' : '멤버';
      nameEl.textContent = `${me.name} · ${badge}`;
    }
    if (logoutBtn && !logoutBtn.dataset.bound) {
      logoutBtn.dataset.bound = '1';
      logoutBtn.addEventListener('click', () => logout());
    }

    async function refreshLedgers(keepId) {
      const ledgers = await api('/api/ledgers');
      ledgerSelect.innerHTML = '';
      ledgers.forEach((l) => {
        const opt = document.createElement('option');
        opt.value = l.id;
        const tag = l.visibility === 'PUBLIC' ? '공통' : '개인';
        opt.textContent = `${l.name} (${tag})`;
        ledgerSelect.appendChild(opt);
      });

      let ledgerId = keepId || getLedgerId();
      if (!ledgers.some((l) => l.id === ledgerId)) {
        const preferred = ledgers.find((l) => l.visibility === 'PUBLIC') || ledgers[0];
        ledgerId = preferred ? preferred.id : null;
      }
      if (ledgerId) {
        setLedgerId(ledgerId);
        ledgerSelect.value = String(ledgerId);
      }
      return ledgers;
    }

    await refreshLedgers();

    if (!ledgerSelect.dataset.bound) {
      ledgerSelect.dataset.bound = '1';
      ledgerSelect.addEventListener('change', () => {
        setLedgerId(Number(ledgerSelect.value));
        window.dispatchEvent(new CustomEvent('moneylog:contextchange'));
      });
    }

    return {
      userId: me.id,
      ledgerId: getLedgerId(),
      user: me,
      refreshLedgers,
      logout,
    };
  }

  window.MoneyLog = {
    formatWon,
    formatNumber,
    parseAmount,
    formatDate,
    api,
    toast,
    alert,
    confirm,
    describeSavings,
    getToken,
    setToken,
    clearSession,
    getSessionUser,
    getUserId,
    getLedgerId,
    setLedgerId,
    initContext,
    logout,
  };
})();