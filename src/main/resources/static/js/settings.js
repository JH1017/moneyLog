(function () {
  const { api, toast, confirm, initContext, getUserId, getSessionUser } = window.MoneyLog;

  const categoryForm = document.getElementById('category-form');
  const profileForm = document.getElementById('profile-form');
  const userForm = document.getElementById('user-form');
  const ledgerForm = document.getElementById('ledger-form');
  const expenseList = document.getElementById('expense-list');
  const incomeList = document.getElementById('income-list');
  const expenseEmpty = document.getElementById('expense-empty');
  const incomeEmpty = document.getElementById('income-empty');
  const userList = document.getElementById('user-list');
  const ledgerList = document.getElementById('ledger-list');
  const userSection = document.getElementById('user-section');

  let currentUser = null;
  let contextApi = null;

  function isSuperAdmin(user) {
    return !!(user && user.superAdmin);
  }

  function renderGroup(items, listEl, emptyEl) {
    listEl.innerHTML = '';
    if (!items.length) {
      emptyEl.hidden = false;
      return;
    }
    emptyEl.hidden = true;
    items.forEach((cat) => {
      const li = document.createElement('li');
      li.className = 'category-item';
      li.innerHTML = `
        <p class="category-item__name"></p>
        <button type="button" class="btn btn--small btn--danger" data-delete>삭제</button>
      `;
      li.querySelector('.category-item__name').textContent = cat.name;
      li.querySelector('[data-delete]').addEventListener('click', () => removeCategory(cat.id, cat.name));
      listEl.appendChild(li);
    });
  }

  async function loadCategories() {
    const items = await api('/api/categories');
    renderGroup(items.filter((c) => c.type === 'EXPENSE'), expenseList, expenseEmpty);
    renderGroup(items.filter((c) => c.type === 'INCOME'), incomeList, incomeEmpty);
  }

  async function loadProfile() {
    currentUser = await api('/api/auth/me');
    localStorage.setItem('moneylog.user', JSON.stringify(currentUser));

    document.getElementById('profile-login-id').value = currentUser.loginId || '(숨김 계정)';
    document.getElementById('profile-name').value = currentUser.name || '';
    document.getElementById('profile-password').value = '';

    const nameEl = document.getElementById('context-user-name');
    if (nameEl) {
      const badge = currentUser.superAdmin
        ? '슈퍼관리자'
        : currentUser.role === 'ADMIN'
          ? '관리자'
          : '멤버';
      nameEl.textContent = `${currentUser.name} · ${badge}`;
    }
  }

  async function loadUsers() {
    currentUser = getSessionUser() || (await api('/api/auth/me'));
    const superAdmin = isSuperAdmin(currentUser);

    userSection.hidden = !superAdmin;
    if (!superAdmin) {
      userList.innerHTML = '';
      return;
    }

    const users = await api('/api/users');
    userList.innerHTML = '';
    users.forEach((u) => {
      const li = document.createElement('li');
      li.className = 'category-item';
      li.innerHTML = `
        <div>
          <p class="category-item__name"></p>
          <p class="item-meta"></p>
        </div>
        <button type="button" class="btn btn--small btn--danger" data-delete>삭제</button>
      `;
      li.querySelector('.category-item__name').textContent = u.name;
      li.querySelector('.item-meta').textContent =
        `${u.role === 'ADMIN' ? '관리자' : '멤버'} · 아이디 ${u.loginId || '-'}`;
      const del = li.querySelector('[data-delete]');
      del.disabled = u.id === getUserId();
      del.addEventListener('click', () => removeUser(u.id, u.name));
      userList.appendChild(li);
    });
  }

  async function loadLedgers() {
    const ledgers = await api('/api/ledgers');
    let nameById = {};
    try {
      if (isSuperAdmin(getSessionUser())) {
        const users = await api('/api/users');
        nameById = Object.fromEntries(users.map((u) => [u.id, u.name]));
      }
    } catch (_) {
      // ignore
    }

    ledgerList.innerHTML = '';
    ledgers.forEach((l) => {
      const li = document.createElement('li');
      li.className = 'category-item';
      const scope = l.visibility === 'PUBLIC'
        ? '공통 (PUBLIC)'
        : `개인 (PRIVATE)${nameById[l.ownerUserId] ? ` · ${nameById[l.ownerUserId]}` : ''}`;
      li.innerHTML = `
        <div>
          <p class="category-item__name"></p>
          <p class="item-meta"></p>
        </div>
        <button type="button" class="btn btn--small btn--danger" data-delete>삭제</button>
      `;
      li.querySelector('.category-item__name').textContent = l.name;
      li.querySelector('.item-meta').textContent = scope;
      li.querySelector('[data-delete]').addEventListener('click', () => removeLedger(l.id, l.name));
      ledgerList.appendChild(li);
    });
  }

  async function removeCategory(id, name) {
    const ok = await confirm(`"${name}" 카테고리를 삭제할까요?`, {
      title: '카테고리 삭제',
      confirmText: '삭제',
    });
    if (!ok) return;
    try {
      await api(`/api/categories/${id}`, { method: 'DELETE' });
      toast('삭제했습니다.', 'success');
      await loadCategories();
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  async function removeUser(id, name) {
    const ok = await confirm(`"${name}" 사용자를 삭제할까요?`, {
      title: '사용자 삭제',
      confirmText: '삭제',
    });
    if (!ok) return;
    try {
      await api(`/api/users/${id}`, { method: 'DELETE' });
      toast('삭제했습니다.', 'success');
      await loadUsers();
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  async function removeLedger(id, name) {
    const ok = await confirm(`"${name}" 가계부를 삭제할까요?`, {
      title: '가계부 삭제',
      confirmText: '삭제',
    });
    if (!ok) return;
    try {
      await api(`/api/ledgers/${id}`, { method: 'DELETE' });
      toast('삭제했습니다.', 'success');
      if (contextApi && contextApi.refreshLedgers) {
        await contextApi.refreshLedgers(null);
      }
      await loadLedgers();
      window.dispatchEvent(new CustomEvent('moneylog:contextchange'));
    } catch (err) {
      toast(err.message, 'error');
    }
  }

  profileForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = new FormData(profileForm);
    const body = {
      name: String(data.get('name') || '').trim(),
    };
    const password = String(data.get('password') || '');
    if (password) body.password = password;

    try {
      const updated = await api('/api/users/me', {
        method: 'PUT',
        body: JSON.stringify(body),
      });
      localStorage.setItem('moneylog.user', JSON.stringify(updated));
      toast('내 정보를 저장했습니다.', 'success');
      await loadProfile();
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  categoryForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = new FormData(categoryForm);
    try {
      await api('/api/categories', {
        method: 'POST',
        body: JSON.stringify({
          type: data.get('type'),
          name: String(data.get('name') || '').trim(),
        }),
      });
      categoryForm.reset();
      document.getElementById('cat-type-expense').checked = true;
      toast('카테고리를 추가했습니다.', 'success');
      await loadCategories();
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  userForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = new FormData(userForm);
    try {
      await api('/api/users', {
        method: 'POST',
        body: JSON.stringify({
          name: String(data.get('name') || '').trim(),
          loginId: String(data.get('loginId') || '').trim(),
          password: String(data.get('password') || ''),
          role: data.get('role'),
        }),
      });
      userForm.reset();
      toast('사용자를 추가했습니다.', 'success');
      await loadUsers();
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  ledgerForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = new FormData(ledgerForm);
    try {
      await api('/api/ledgers', {
        method: 'POST',
        body: JSON.stringify({
          name: String(data.get('name') || '').trim(),
          visibility: data.get('visibility'),
        }),
      });
      ledgerForm.reset();
      toast('가계부를 추가했습니다.', 'success');
      if (contextApi && contextApi.refreshLedgers) {
        await contextApi.refreshLedgers(null);
      }
      await loadLedgers();
    } catch (err) {
      toast(err.message, 'error');
    }
  });

  async function refreshAll() {
    await loadProfile();
    await Promise.all([loadUsers(), loadLedgers(), loadCategories()]);
  }

  initContext()
    .then(async (ctx) => {
      contextApi = ctx;
      await refreshAll();
    })
    .catch((err) => toast(err.message, 'error'));

  window.addEventListener('moneylog:contextchange', () => {
    refreshAll().catch((err) => toast(err.message, 'error'));
  });
})();
