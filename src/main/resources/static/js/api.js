/* ============================================================
   api.js — REST client with automatic JWT refresh
   ============================================================ */

const API = (() => {
  const BASE = '/v1';

  async function request(method, path, body = null, retry = true) {
    const headers = { 'Content-Type': 'application/json' };
    const token = localStorage.getItem('accessToken');
    if (token) headers['Authorization'] = `Bearer ${token}`;

    const opts = { method, headers };
    if (body) opts.body = JSON.stringify(body);

    let res = await fetch(`${BASE}${path}`, opts);

    if (res.status === 401 && retry) {
      const ok = await _refresh();
      if (ok) {
        headers['Authorization'] = `Bearer ${localStorage.getItem('accessToken')}`;
        res = await fetch(`${BASE}${path}`, { ...opts, headers });
      } else {
        Auth.logout();
        return null;
      }
    }
    return res;
  }

  async function _refresh() {
    const rt = localStorage.getItem('refreshToken');
    if (!rt) return false;
    try {
      const res = await fetch(`${BASE}/auth/refresh-token`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ refreshToken: rt }),
      });
      if (!res.ok) return false;
      const d = await res.json();
      localStorage.setItem('accessToken', d.data.accessToken);
      localStorage.setItem('refreshToken', d.data.refreshToken);
      return true;
    } catch { return false; }
  }

  /* ── Auth ── */
  const login    = (email, password)   => request('POST', '/auth/login',         { email, password });
  const register = (data)              => request('POST', '/auth/register',       data);
  const refresh  = (refreshToken)      => request('POST', '/auth/refresh-token',  { refreshToken }, false);

  /* ── Accounts ── */
  const getAccounts    = ()               => request('GET',   '/accounts');
  const getAccount     = (num)            => request('GET',   `/accounts/${num}`);
  const createAccount  = (accountType)    => request('POST',  '/accounts', { accountType, currency: 'USD' });
  const deactivateAcct = (num)            => request('PATCH', `/accounts/${num}/deactivate`);

  /* ── Transactions ── */
  const getTransactions = (num, page = 0, size = 15) =>
    request('GET', `/transactions/account/${num}?page=${page}&size=${size}`);
  const getTransaction  = (ref)  => request('GET',  `/transactions/${ref}`);
  const transfer        = (data) => request('POST', '/transactions/transfer',  data);
  const deposit         = (data) => request('POST', '/transactions/deposit',   data);
  const withdraw        = (data) => request('POST', '/transactions/withdraw',  data);

  /* ── User profile ── */
  const getProfile    = ()     => request('GET', '/users/me');
  const updateProfile = (data) => request('PUT', '/users/me', data);

  /* ── Admin ── */
  const getStats      = ()                      => request('GET',   '/admin/stats');
  const getUsers      = (page = 0, size = 15)   => request('GET',   `/admin/users?page=${page}&size=${size}`);
  const enableUser    = (id)                    => request('PATCH', `/admin/users/${id}/enable`);
  const disableUser   = (id)                    => request('PATCH', `/admin/users/${id}/disable`);
  const getAllTxns     = (page = 0, size = 15)   => request('GET',   `/admin/transactions?page=${page}&size=${size}`);
  const getFraudAlerts = (unresolved = false, page = 0, size = 15) =>
    request('GET', `/admin/fraud-alerts?unresolvedOnly=${unresolved}&page=${page}&size=${size}`);
  const resolveAlert  = (id)  => request('PATCH', `/admin/fraud-alerts/${id}/resolve`);
  const adminDeactivate = (num) => request('PATCH', `/admin/accounts/${num}/deactivate`);

  return {
    login, register, refresh,
    getAccounts, getAccount, createAccount, deactivateAcct,
    getTransactions, getTransaction, transfer, deposit, withdraw,
    getProfile, updateProfile,
    getStats, getUsers, enableUser, disableUser,
    getAllTxns, getFraudAlerts, resolveAlert, adminDeactivate,
  };
})();
