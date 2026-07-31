(function () {
  const { api, toast, setToken, getToken } = window.MoneyLog;

  if (getToken()) {
    window.location.replace('/index.html');
    return;
  }

  let mode = 'login';
  const form = document.getElementById('login-form');
  const nameField = document.getElementById('name-field');
  const nameInput = document.getElementById('login-name');
  const titleEl = document.getElementById('auth-title');
  const descEl = document.getElementById('auth-desc');
  const submitBtn = document.getElementById('auth-submit');

  function setMode(next) {
    mode = next;
    document.querySelectorAll('.auth-tab').forEach((tab) => {
      tab.classList.toggle('is-active', tab.dataset.mode === mode);
    });

    const isRegister = mode === 'register';
    nameField.hidden = !isRegister;
    nameInput.required = isRegister;
    if (!isRegister) {
      nameInput.value = '';
    }
    titleEl.textContent = isRegister ? '회원가입' : '로그인';
    descEl.textContent = isRegister
      ? '이름과 아이디를 정해 간단히 가입하세요.'
      : '아이디와 비밀번호로 로그인하세요.';
    submitBtn.textContent = isRegister ? '가입하기' : '로그인';
    nameInput.autocomplete = isRegister ? 'name' : 'off';
    document.getElementById('login-password').autocomplete = isRegister
      ? 'new-password'
      : 'current-password';
  }

  setMode('login');

  document.querySelectorAll('.auth-tab').forEach((tab) => {
    tab.addEventListener('click', () => setMode(tab.dataset.mode));
  });

  form.addEventListener('submit', async (e) => {
    e.preventDefault();
    const data = new FormData(form);
    const loginId = String(data.get('loginId') || '').trim();
    const password = String(data.get('password') || '');

    try {
      let result;
      if (mode === 'register') {
        result = await api('/api/auth/register', {
          method: 'POST',
          body: JSON.stringify({
            name: String(data.get('name') || '').trim(),
            loginId,
            password,
          }),
          skipAuth: true,
        });
        toast('회원가입이 완료되었습니다.', 'success');
      } else {
        result = await api('/api/auth/login', {
          method: 'POST',
          body: JSON.stringify({ loginId, password }),
          skipAuth: true,
        });
        toast('로그인했습니다.', 'success');
      }

      setToken(result.token);
      localStorage.setItem('moneylog.user', JSON.stringify(result.user));
      localStorage.removeItem('moneylog.ledgerId');
      window.location.replace('/index.html');
    } catch (err) {
      toast(err.message, 'error');
    }
  });
})();
