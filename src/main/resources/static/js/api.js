const Api = (() => {
  function getCookie(name) {
    const match = document.cookie.match(new RegExp('(?:^|; )' + name + '=([^;]*)'));
    return match ? decodeURIComponent(match[1]) : null;
  }

  async function ensureCsrf() {
    if (!getCookie('XSRF-TOKEN')) {
      try {
        await fetch('/api/auth/csrf', { credentials: 'same-origin' });
      } catch (_) {}
    }
  }

  async function request(url, options = {}) {
    const method = (options.method || 'GET').toUpperCase();
    const headers = Object.assign({}, options.headers || {});
    if (options.body && !(options.body instanceof FormData) && !headers['Content-Type']) {
      headers['Content-Type'] = 'application/json';
    }
    if (!['GET', 'HEAD', 'OPTIONS'].includes(method)) {
      await ensureCsrf();
      const token = getCookie('XSRF-TOKEN');
      if (token) headers['X-XSRF-TOKEN'] = token;
    }

    const res = await fetch(url, {
      ...options,
      method,
      headers,
      credentials: 'same-origin',
      body: options.body && typeof options.body !== 'string' && !(options.body instanceof FormData)
        ? JSON.stringify(options.body)
        : options.body
    });

    const contentType = res.headers.get('content-type') || '';
    if (!res.ok) {
      let msg = `Request failed (${res.status})`;
      if (contentType.includes('application/json')) {
        const data = await res.json().catch(() => null);
        if (data) {
          msg = data.message || msg;
          if (data.details && typeof data.details === 'object') {
            const extra = Object.values(data.details).join('; ');
            if (extra) msg += ': ' + extra;
          }
        }
      }
      const err = new Error(msg);
      err.status = res.status;
      throw err;
    }
    if (contentType.includes('application/json')) return res.json();
    return res.text();
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function toast(message, type = 'info') {
    let box = document.querySelector('.toast-container');
    if (!box) {
      box = document.createElement('div');
      box.className = 'toast-container';
      document.body.appendChild(box);
    }
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    box.appendChild(el);
    setTimeout(() => el.remove(), 4200);
  }

  function fmtDate(iso) {
    if (!iso) return '—';
    return new Date(iso).toLocaleString(undefined, {
      year: 'numeric', month: 'short', day: '2-digit',
      hour: '2-digit', minute: '2-digit'
    });
  }

  function fmtStatus(status) {
    return String(status || '').replace(/_/g, ' ');
  }

  function statusBadge(status) {
    const s = String(status || '');
    let cls = 'badge-neutral';
    if (s === 'ISSUED' || s === 'VALID' || s === 'DELIVERED' || s === 'SENT' || s === 'APPROVED') cls = 'badge-success';
    else if (s.includes('REJECT') || s === 'REVOKED' || s === 'FAILED' || s === 'BOUNCED' || s === 'CANCELLED') cls = 'badge-danger';
    else if (s.includes('AWAITING') || s === 'UNDER_REVIEW' || s === 'PENDING') cls = 'badge-warn';
    else if (s === 'SUBMITTED') cls = 'badge-info';
    return `<span class="badge ${cls}">${esc(fmtStatus(s))}</span>`;
  }

  async function fetchAllPages(url, pageSize = 100) {
    const sep = url.includes('?') ? '&' : '?';
    const first = await request(`${url}${sep}page=0&size=${pageSize}`);
    if (Array.isArray(first)) return first;
    const all = [...(first.content || [])];
    const totalPages = first.totalPages || 1;
    for (let p = 1; p < totalPages && p < 50; p++) {
      const next = await request(`${url}${sep}page=${p}&size=${pageSize}`);
      all.push(...(next.content || []));
    }
    return all;
  }

  return { request, fetchAllPages, ensureCsrf, esc, toast, fmtDate, fmtStatus, statusBadge };
})();
