/* ============================================================
   auth.js — session helpers, guards, toasts, formatters
   ============================================================ */

const Auth = (() => {
  const isLoggedIn = () => !!localStorage.getItem('accessToken');

  const getUser = () => {
    try { return JSON.parse(localStorage.getItem('user') || 'null'); }
    catch { return null; }
  };

  const isAdmin = () => { const u = getUser(); return u && u.role === 'ADMIN'; };

  const save = ({ accessToken, refreshToken, user }) => {
    localStorage.setItem('accessToken', accessToken);
    localStorage.setItem('refreshToken', refreshToken);
    if (user) localStorage.setItem('user', JSON.stringify(user));
  };

  const logout = () => { localStorage.clear(); window.location.href = '/login.html'; };

  const requireAuth = () => {
    if (!isLoggedIn()) { window.location.href = '/login.html'; return false; }
    return true;
  };

  const requireAdmin = () => {
    if (!requireAuth()) return false;
    if (!isAdmin()) { window.location.href = '/dashboard.html'; return false; }
    return true;
  };

  /* Render sidebar + topbar on every protected page */
  const initPage = (title, activeHref) => {
    if (!requireAuth()) return false;
    const user = getUser();

    /* topbar */
    const topTitle = document.getElementById('page-title');
    if (topTitle) topTitle.textContent = title;

    const avatar = document.getElementById('topbar-avatar');
    if (avatar && user) {
      avatar.textContent = (user.firstName[0] + user.lastName[0]).toUpperCase();
    }
    const topUser = document.getElementById('topbar-user');
    if (topUser && user) {
      topUser.textContent = `${user.firstName} ${user.lastName}`;
    }

    /* show admin nav item */
    const adminNav = document.getElementById('admin-nav');
    if (adminNav && isAdmin()) adminNav.classList.remove('d-none');

    /* highlight active link */
    document.querySelectorAll('.sidebar-nav .nav-link').forEach(a => {
      if (a.getAttribute('href') === activeHref) a.classList.add('active');
    });
    return true;
  };

  return { isLoggedIn, getUser, isAdmin, save, logout, requireAuth, requireAdmin, initPage };
})();

/* ── Toast ── */
function toast(msg, type = 'success') {
  let container = document.getElementById('toast-container');
  if (!container) {
    container = document.createElement('div');
    container.id = 'toast-container';
    document.body.appendChild(container);
  }
  const id = 'toast-' + Date.now();
  const bg = type === 'success' ? 'bg-success'
           : type === 'error'   ? 'bg-danger'
           : type === 'warn'    ? 'bg-warning text-dark'
           : 'bg-info';
  container.insertAdjacentHTML('beforeend', `
    <div id="${id}" class="toast align-items-center text-white ${bg} border-0 show" role="alert">
      <div class="d-flex">
        <div class="toast-body">${msg}</div>
        <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
      </div>
    </div>`);
  const el = document.getElementById(id);
  const t = new bootstrap.Toast(el, { delay: 4000 });
  t.show();
  el.addEventListener('hidden.bs.toast', () => el.remove());
}

/* ── Formatters ── */
function fmtCurrency(n, currency = 'USD') {
  return new Intl.NumberFormat('en-US', { style: 'currency', currency }).format(n ?? 0);
}

function fmtDate(s) {
  if (!s) return '—';
  return new Date(s).toLocaleString('en-US', {
    year: 'numeric', month: 'short', day: 'numeric',
    hour: '2-digit', minute: '2-digit',
  });
}

function fmtDateShort(s) {
  if (!s) return '—';
  return new Date(s).toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
}

function txIcon(type) {
  const map = { DEPOSIT: ['deposit', 'bi-arrow-down-circle-fill'], WITHDRAWAL: ['withdrawal', 'bi-arrow-up-circle-fill'], TRANSFER: ['transfer', 'bi-arrow-left-right'] };
  const [cls, icon] = map[type] || ['transfer', 'bi-arrow-left-right'];
  return `<div class="tx-icon ${cls}"><i class="bi ${icon}"></i></div>`;
}

function txAmountDisplay(tx, userAccountNumbers = []) {
  const isIncoming = tx.toAccount && userAccountNumbers.includes(tx.toAccount.accountNumber);
  const isOutgoing = tx.fromAccount && userAccountNumbers.includes(tx.fromAccount.accountNumber);
  if (tx.type === 'DEPOSIT') return `<span class="tx-amount in">+${fmtCurrency(tx.amount)}</span>`;
  if (tx.type === 'WITHDRAWAL') return `<span class="tx-amount out">-${fmtCurrency(tx.amount)}</span>`;
  if (isIncoming && !isOutgoing) return `<span class="tx-amount in">+${fmtCurrency(tx.amount)}</span>`;
  return `<span class="tx-amount out">-${fmtCurrency(tx.amount)}</span>`;
}

function statusBadge(status) {
  return `<span class="badge-status badge-${status.toLowerCase()}">${status}</span>`;
}

function typeBadge(type) {
  return `<span class="badge-status badge-${type === 'CHECKING' ? 'checking' : 'savings'}">${type}</span>`;
}

/* ── Sidebar toggle (mobile) ── */
function toggleSidebar() {
  document.getElementById('sidebar')?.classList.toggle('open');
}

/* ── Loading rows ── */
function loadingRow(cols) {
  return `<tr class="loading-row"><td colspan="${cols}"><div class="spinner-border spinner-border-sm text-secondary me-2"></div>Loading…</td></tr>`;
}

function emptyRow(cols, msg = 'No records found') {
  return `<tr><td colspan="${cols}"><div class="empty-state"><i class="bi bi-inbox"></i>${msg}</div></td></tr>`;
}

/* ── Pagination helpers ── */
function renderPagination(containerId, page, totalPages, onPage) {
  const el = document.getElementById(containerId);
  if (!el) return;
  let html = `<span>Page ${page + 1} of ${Math.max(totalPages, 1)}</span><div class="d-flex gap-2">`;
  html += `<button class="btn btn-sm btn-outline-secondary" ${page === 0 ? 'disabled' : ''} onclick="(${onPage.toString()})(${page - 1})"><i class="bi bi-chevron-left"></i></button>`;
  html += `<button class="btn btn-sm btn-outline-secondary" ${page >= totalPages - 1 ? 'disabled' : ''} onclick="(${onPage.toString()})(${page + 1})"><i class="bi bi-chevron-right"></i></button>`;
  html += '</div>';
  el.innerHTML = html;
}

/* ── Shared sidebar HTML ── */
function sidebarHtml() {
  return `
  <nav class="sidebar" id="sidebar">
    <a class="sidebar-brand" href="/dashboard.html"><i class="bi bi-bank2"></i>Digital Bank</a>
    <div class="sidebar-nav">
      <a class="nav-link" href="/dashboard.html"><i class="bi bi-grid-1x2-fill"></i>Dashboard</a>
      <a class="nav-link" href="/accounts.html"><i class="bi bi-credit-card-2-front-fill"></i>Accounts</a>
      <a class="nav-link" href="/transfer.html"><i class="bi bi-arrow-left-right"></i>Move Money</a>
      <a class="nav-link" href="/transactions.html"><i class="bi bi-clock-history"></i>Transactions</a>
      <a class="nav-link" href="/profile.html"><i class="bi bi-person-circle"></i>Profile</a>
      <a class="nav-link d-none" href="/admin.html" id="admin-nav"><i class="bi bi-shield-check"></i>Admin Panel</a>
    </div>
    <div class="sidebar-footer">
      <button class="btn btn-sm btn-outline-light w-100" onclick="Auth.logout()">
        <i class="bi bi-box-arrow-right"></i> Sign Out
      </button>
    </div>
  </nav>`;
}

function topbarHtml(pageTitle) {
  return `
  <div class="topbar">
    <button class="btn btn-sm btn-outline-secondary d-md-none me-2" onclick="toggleSidebar()">
      <i class="bi bi-list fs-5"></i>
    </button>
    <h1 class="topbar-title" id="page-title">${pageTitle}</h1>
    <div class="topbar-user">
      <div class="topbar-avatar" id="topbar-avatar"></div>
      <span id="topbar-user" class="d-none d-md-inline"></span>
    </div>
  </div>`;
}
