const AdminApp = (() => {
  let reqPage = 0, stuPage = 0;
  let templatesCache = [];
  let activeRequestDetail = null;
  let recentRequestsCache = [];
  let monthlyChartData = [];
  let monthlyBarRects = [];

  const ICONS = {
    users: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>',
    fileText: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>',
    award: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"/></svg>',
    inbox: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="22 12 16 12 14 15 10 15 8 12 2 12"/><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/></svg>',
    eye: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/></svg>',
    pen: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>',
    penCheck: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/><path d="m15 5 4 4"/></svg>',
    checkCircle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="m9 12 2 2 4-4"/></svg>',
    chevronRight: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="9 18 15 12 9 6"/></svg>',
    xCircle: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><path d="m15 9-6 6"/><path d="m9 9 6 6"/></svg>',
    stamp: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M5 22h14"/><path d="M19.27 13.73A2.5 2.5 0 0 0 17.5 13h-11A2.5 2.5 0 0 0 4 15.5V17a1 1 0 0 0 1 1h14a1 1 0 0 0 1-1v-1.5c0-.66-.26-1.3-.73-1.77Z"/><path d="M14 13V8.5C14 7 15 7 15 5a3 3 0 0 0-3-3c-1.66 0-3 1-3 3s1 2 1 3.5V13"/></svg>'
  };

  function closeModal(id) { document.getElementById(id).classList.remove('open'); }
  function openModal(id) { document.getElementById(id).classList.add('open'); }

  function closeSidebar() {
    document.getElementById('sidebar').classList.remove('open');
    const ov = document.getElementById('sidebarOverlay');
    if (ov) ov.classList.remove('open');
  }

  function switchView(view) {
    document.querySelectorAll('.nav-item').forEach(b => b.classList.toggle('active', b.dataset.view === view));
    document.querySelectorAll('.view-section').forEach(s => s.classList.toggle('active', s.id === 'view-' + view));
    const meta = {
      dashboard: ['Dashboard', "Welcome back! Here's your certificate management overview."],
      requests: ['Certificate Requests', 'Review, edit content, assign signatories, and track every request.'],
      issued: ['Issued Certificates', 'Manage officially issued and revoked digital certificates.'],
      students: ['Student Management', 'Create, update, search, and control student portal accounts.'],
      templates: ['Certificate Templates', 'Browse all 15 read-only official college certificate templates.'],
      emails: ['Email Audit Logs', 'Delivery history, status tracking, and retry controls for sent emails.'],
      audit: ['Audit Logs', 'Chronological security and workflow audit trail.']
    };
    const [title, subtitle] = meta[view] || meta.dashboard;
    document.getElementById('pageTitle').textContent = title;
    const subEl = document.getElementById('pageSubtitle');
    if (subEl) subEl.textContent = subtitle;
    closeSidebar();

    if (view === 'dashboard') loadDashboard();
    else if (view === 'requests') loadRequests(0);
    else if (view === 'issued') loadIssued();
    else if (view === 'students') loadStudents(0);
    else if (view === 'templates') loadTemplates();
    else if (view === 'emails') loadEmails();
    else if (view === 'audit') loadAudit();
  }

  let reqGrid = null, issuedGrid = null, stuGrid = null, emailGrid = null, auditGrid = null;
  let pendingReqStatusFilter = null;

  function filterRequestsByStatus(status) {
    pendingReqStatusFilter = status || null;
    switchView('requests');
  }

  function formatStatusBadge(status) {
    const s = String(status || '');
    if (s === 'UNDER_REVIEW') return `<span class="badge badge-indigo">Under Review</span>`;
    if (s === 'AWAITING_SECOND_SIGNATURE') return `<span class="badge badge-orange">Awaiting 2nd Sig.</span>`;
    if (s === 'AWAITING_FIRST_SIGNATURE') return `<span class="badge badge-warn">Awaiting 1st Sig.</span>`;
    if (s === 'AWAITING_FINAL_ISSUANCE') return `<span class="badge badge-indigo">Awaiting Issuance</span>`;
    if (s === 'SUBMITTED') return `<span class="badge badge-info">Submitted</span>`;
    return Api.statusBadge(s);
  }

  // --- HiDPI Canvas Charts (Zero CDN, with hover tooltips) ---
  function prepCanvas(canvas) {
    const dpr = window.devicePixelRatio || 1;
    const rect = canvas.getBoundingClientRect();
    const w = Math.max(200, Math.round(rect.width));
    const h = Math.max(160, Math.round(rect.height));
    canvas.width = w * dpr;
    canvas.height = h * dpr;
    const ctx = canvas.getContext('2d');
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    return { ctx, w, h };
  }

  function drawMonthlyChart(data) {
    monthlyChartData = data || [];
    monthlyBarRects = [];
    const c = document.getElementById('chartMonthly');
    if (!c) return;
    const { ctx, w, h } = prepCanvas(c);
    ctx.clearRect(0, 0, w, h);

    if (!monthlyChartData.length) {
      ctx.fillStyle = '#94A3B8'; ctx.font = '13px -apple-system, Segoe UI, Arial'; ctx.textAlign = 'center';
      ctx.fillText('No monthly request data available yet', w / 2, h / 2);
      return;
    }

    const values = monthlyChartData.map(m => Number(m.requests || 0));
    const maxVal = Math.max(...values, 4);
    const padL = 38, padR = 16, padT = 20, padB = 38;
    const plotW = w - padL - padR, plotH = h - padT - padB;

    // Subtle horizontal grid lines
    ctx.strokeStyle = '#EEF2F7';
    ctx.lineWidth = 1;
    for (let i = 0; i <= 4; i++) {
      const y = padT + (plotH * i) / 4;
      ctx.beginPath(); ctx.moveTo(padL, y); ctx.lineTo(w - padR, y); ctx.stroke();
      ctx.fillStyle = '#94A3B8';
      ctx.font = '11px -apple-system, Segoe UI, Arial';
      ctx.textAlign = 'right';
      ctx.fillText(Math.round(maxVal * (1 - i / 4)), padL - 8, y + 4);
    }

    const slot = plotW / monthlyChartData.length;
    const barW = Math.min(44, Math.max(18, slot * 0.52));

    monthlyChartData.forEach((item, idx) => {
      const val = Number(item.requests || 0);
      const bh = val === 0 ? 3 : Math.max(6, (val / maxVal) * plotH);
      const x = padL + slot * idx + (slot - barW) / 2;
      const y = padT + plotH - bh;
      const r = Math.min(6, barW / 2, bh / 2);

      // Rounded top bar
      ctx.fillStyle = val === 0 ? '#E2E8F0' : '#3159D9';
      ctx.beginPath();
      ctx.moveTo(x, y + bh);
      ctx.lineTo(x, y + r);
      ctx.quadraticCurveTo(x, y, x + r, y);
      ctx.lineTo(x + barW - r, y);
      ctx.quadraticCurveTo(x + barW, y, x + barW, y + r);
      ctx.lineTo(x + barW, y + bh);
      ctx.closePath();
      ctx.fill();

      monthlyBarRects.push({ x, y, w: barW, h: bh, label: item.month, value: val });

      ctx.fillStyle = '#64748B';
      ctx.font = '11px -apple-system, Segoe UI, Arial';
      ctx.textAlign = 'center';
      ctx.fillText(item.month, x + barW / 2, padT + plotH + 20);
    });
  }

  function bindMonthlyTooltip() {
    const c = document.getElementById('chartMonthly');
    const tip = document.getElementById('monthlyTooltip');
    if (!c || !tip) return;
    c.addEventListener('mousemove', (e) => {
      const rect = c.getBoundingClientRect();
      const mx = e.clientX - rect.left;
      const my = e.clientY - rect.top;
      const hit = monthlyBarRects.find(b => mx >= b.x - 6 && mx <= b.x + b.w + 6 && my >= 0 && my <= rect.height);
      if (hit) {
        tip.textContent = `${hit.label}: ${hit.value} request${hit.value === 1 ? '' : 's'}`;
        tip.style.left = `${hit.x + hit.w / 2}px`;
        tip.style.top = `${Math.max(24, hit.y)}px`;
        tip.classList.add('visible');
      } else {
        tip.classList.remove('visible');
      }
    });
    c.addEventListener('mouseleave', () => tip.classList.remove('visible'));
  }

  function drawStatusDonut(statusItems) {
    const c = document.getElementById('chartStatus');
    const legendEl = document.getElementById('statusLegend');
    if (!c || !legendEl) return;

    const { ctx, w, h } = prepCanvas(c);
    ctx.clearRect(0, 0, w, h);

    const total = statusItems.reduce((sum, x) => sum + x.count, 0);
    const cx = w / 2, cy = h / 2;
    const outerR = Math.min(w, h) / 2 - 6;
    const innerR = outerR * 0.62;

    if (total === 0) {
      ctx.beginPath();
      ctx.arc(cx, cy, outerR, 0, Math.PI * 2);
      ctx.fillStyle = '#E8EDF5';
      ctx.fill();
      ctx.beginPath();
      ctx.arc(cx, cy, innerR, 0, Math.PI * 2);
      ctx.fillStyle = '#FFFFFF';
      ctx.fill();
      ctx.fillStyle = '#64748B';
      ctx.font = '600 13px -apple-system, Segoe UI, Arial';
      ctx.textAlign = 'center';
      ctx.fillText('0', cx, cy + 4);
    } else {
      let start = -Math.PI / 2;
      statusItems.forEach(item => {
        if (item.count <= 0) return;
        const slice = (item.count / total) * Math.PI * 2;
        ctx.beginPath();
        ctx.moveTo(cx, cy);
        ctx.arc(cx, cy, outerR, start, start + slice);
        ctx.closePath();
        ctx.fillStyle = item.color;
        ctx.fill();
        start += slice;
      });
      ctx.beginPath();
      ctx.arc(cx, cy, innerR, 0, Math.PI * 2);
      ctx.fillStyle = '#FFFFFF';
      ctx.fill();

      ctx.fillStyle = '#142B4F';
      ctx.font = '700 22px -apple-system, Segoe UI, Arial';
      ctx.textAlign = 'center';
      ctx.fillText(String(total), cx, cy + 3);
      ctx.fillStyle = '#64748B';
      ctx.font = '500 10.5px -apple-system, Segoe UI, Arial';
      ctx.fillText('TOTAL', cx, cy + 18);
    }

    legendEl.innerHTML = statusItems.map(item => `
      <li>
        <span class="legend-left">
          <span class="legend-dot" style="background:${item.color};"></span>
          <span>${Api.esc(item.label)}</span>
        </span>
        <span class="legend-count">${item.count}</span>
      </li>
    `).join('');
  }

  function renderRecentTable(rows) {
    const tbody = document.getElementById('recentRequestsBody');
    if (!tbody) return;
    if (!rows.length) {
      tbody.innerHTML = '<tr><td colspan="6" class="dash-state">No matching certificate requests found.</td></tr>';
      return;
    }
    tbody.innerHTML = rows.map(r => `
      <tr class="recent-row-clickable" onclick="AdminApp.openRequestDetail(${r.id})">
        <td><strong>${Api.esc(r.requestNumber)}</strong></td>
        <td>${Api.esc(r.studentName)}</td>
        <td>${Api.esc(r.certificateTypeName)}</td>
        <td>${Api.fmtDate(r.createdAt)}</td>
        <td>${formatStatusBadge(r.status)}</td>
        <td onclick="event.stopPropagation()">
          <button class="btn btn-outline btn-sm" onclick="AdminApp.openRequestDetail(${r.id})">View Details</button>
        </td>
      </tr>
    `).join('');
  }

  async function loadAttentionQueue() {
    const card = document.getElementById('attentionCard');
    const listEl = document.getElementById('attentionList');
    if (!card || !listEl) return;

    try {
      const [sub, rev, iss] = await Promise.all([
        Api.request('/api/admin/requests?status=SUBMITTED&size=4'),
        Api.request('/api/admin/requests?status=UNDER_REVIEW&size=4'),
        Api.request('/api/admin/requests?status=AWAITING_FINAL_ISSUANCE&size=4')
      ]);
      const items = [...(iss.content || []), ...(sub.content || []), ...(rev.content || [])].slice(0, 6);
      if (!items.length) {
        card.style.display = 'none';
        return;
      }
      card.style.display = 'block';
      listEl.innerHTML = items.map(r => `
        <div class="attention-item" onclick="AdminApp.openRequestDetail(${r.id})">
          <div class="attention-main">
            <span class="attention-req">${Api.esc(r.requestNumber)} &middot; ${Api.esc(r.studentName)}</span>
            <span class="attention-sub">${Api.esc(r.certificateTypeName)} &middot; Submitted ${Api.fmtDate(r.createdAt)}</span>
          </div>
          <div class="attention-right">
            ${formatStatusBadge(r.status)}
            <span style="color:#94A3B8;">${ICONS.chevronRight}</span>
          </div>
        </div>
      `).join('');
    } catch (_) {
      card.style.display = 'none';
    }
  }

  // --- Dashboard ---
  async function loadDashboard() {
    const errBox = document.getElementById('dashboardErrorBox');
    if (errBox) errBox.style.display = 'none';

    try {
      const d = await Api.request('/api/admin/dashboard');

      // 1. Update notification bell badge with actionable count
      const actionable = (d.pendingRequests || 0) + (d.underReviewRequests || 0) + (d.awaitingFinalIssuance || 0);
      const badge = document.getElementById('notifCountBadge');
      if (badge) {
        badge.textContent = actionable > 99 ? '99+' : String(actionable);
        badge.classList.toggle('hidden', actionable === 0);
      }

      // 2. Four Primary KPI Cards
      const primaryKpis = [
        { label: 'Total Students', value: d.totalStudents, icon: ICONS.users, color: 'blue' },
        { label: 'Total Requests', value: d.totalRequests, icon: ICONS.fileText, color: 'indigo' },
        { label: 'Pending Requests', value: d.pendingRequests, icon: ICONS.clock, color: 'amber' },
        { label: 'Issued Certificates', value: d.issuedCertificates, icon: ICONS.award, color: 'green' }
      ];
      document.getElementById('adminKpis').innerHTML = primaryKpis.map(k => `
        <div class="saas-kpi-card">
          <div class="saas-kpi-meta">
            <span class="saas-kpi-label">${Api.esc(k.label)}</span>
            <span class="saas-kpi-value">${Api.esc(k.value)}</span>
          </div>
          <div class="saas-kpi-icon ${k.color}">${k.icon}</div>
        </div>
      `).join('');

      // 3. Horizontal 5-Stage Workflow Pipeline (clickable, excludes rejected)
      const stages = [
        { cls: 'submitted', status: 'SUBMITTED', name: 'Submitted', count: d.pendingRequests || 0, icon: ICONS.inbox },
        { cls: 'review', status: 'UNDER_REVIEW', name: 'Under Review', count: d.underReviewRequests || 0, icon: ICONS.eye },
        { cls: 'sig1', status: 'AWAITING_FIRST_SIGNATURE', name: 'Awaiting First Signature', count: d.awaitingFirstSignature || 0, icon: ICONS.pen },
        { cls: 'sig2', status: 'AWAITING_SECOND_SIGNATURE', name: 'Awaiting Second Signature', count: d.awaitingSecondSignature || 0, icon: ICONS.penCheck },
        { cls: 'issued', status: 'ISSUED', name: 'Issued', count: d.issuedCertificates || 0, icon: ICONS.checkCircle }
      ];
      document.getElementById('workflowPipeline').innerHTML = stages.map((st, idx) => `
        <button type="button" class="wf-stage ${st.cls}" onclick="AdminApp.filterRequestsByStatus('${st.status}')">
          <div class="wf-stage-top">
            <span class="wf-icon">${st.icon}</span>
            <span class="wf-count">${st.count}</span>
          </div>
          <div class="wf-name">${Api.esc(st.name)}</div>
          <span class="wf-hint">View requests &rarr;</span>
        </button>
        ${idx < stages.length - 1 ? `<div class="wf-connector">${ICONS.chevronRight}</div>` : ''}
      `).join('');

      // 4. Analytics Charts (Monthly + Status Distribution)
      drawMonthlyChart(d.monthlyRequests || []);

      const statusItems = [
        { label: 'Submitted', count: d.pendingRequests || 0, color: '#2563EB' },
        { label: 'Under Review', count: d.underReviewRequests || 0, color: '#3159D9' },
        { label: 'Awaiting First Signature', count: d.awaitingFirstSignature || 0, color: '#D18B27' },
        { label: 'Awaiting Second Signature', count: d.awaitingSecondSignature || 0, color: '#EA580C' },
        { label: 'Awaiting Issuance', count: d.awaitingFinalIssuance || 0, color: '#6366F1' },
        { label: 'Issued', count: d.issuedCertificates || 0, color: '#21865A' },
        { label: 'Rejected', count: d.rejectedRequests || 0, color: '#D64545' }
      ];
      drawStatusDonut(statusItems);

      // 5. Processing Overview
      const avgDays = d.avgProcessingDays ?? 0;
      const avgHours = d.avgProcessingHours ?? 0;
      const avgText = `${avgDays} day${avgDays === 1 ? '' : 's'} ${avgHours} hr${avgHours === 1 ? '' : 's'}`;
      document.getElementById('processingOverview').innerHTML = `
        <div class="processing-card">
          <div class="proc-icon indigo">${ICONS.clock}</div>
          <div>
            <div class="proc-label">Average Processing Time</div>
            <div class="proc-value">${Api.esc(avgText)}</div>
            <div class="proc-note">From submission to final issuance</div>
          </div>
        </div>
        <div class="processing-card clickable" onclick="AdminApp.filterRequestsByStatus('AWAITING_FINAL_ISSUANCE')">
          <div class="proc-icon amber">${ICONS.stamp}</div>
          <div>
            <div class="proc-label">Awaiting Admin Issuance</div>
            <div class="proc-value">${Api.esc(d.awaitingFinalIssuance || 0)}</div>
            <div class="proc-note">Both signatures completed</div>
          </div>
        </div>
        <div class="processing-card clickable" onclick="AdminApp.filterRequestsByStatus('REJECTED_BY_ADMIN')">
          <div class="proc-icon danger">${ICONS.xCircle}</div>
          <div>
            <div class="proc-label">Rejected Requests</div>
            <div class="proc-value">${Api.esc(d.rejectedRequests || 0)}</div>
            <div class="proc-note">Tracked outside workflow pipeline</div>
          </div>
        </div>
      `;

      // 6. Recent Requests (latest 10)
      recentRequestsCache = d.recentRequests || [];
      renderRecentTable(recentRequestsCache);

      // 7. Quick Attention section
      loadAttentionQueue();
    } catch (err) {
      if (errBox) {
        errBox.textContent = 'Unable to load dashboard data: ' + err.message;
        errBox.style.display = 'block';
      }
      Api.toast(err.message, 'error');
    }
  }

  // --- Requests (DataGrid) ---
  function ensureReqGrid() {
    if (reqGrid) return reqGrid;
    reqGrid = DataGrid.create('requestsGrid', {
      exportName: 'Certificate_Requests',
      sheetName: 'Requests',
      searchPlaceholder: 'Search request #, student, reg no, type...',
      defaultPageSize: 10,
      defaultSortKey: 'createdAt',
      defaultSortDir: 'desc',
      emptyMessage: 'No matching certificate requests found.',
      onRowClick: (r) => openRequestDetail(r.id),
      columns: [
        { key: 'requestNumber', label: 'Request #', filter: { type: 'text' }, render: v => `<strong>${Api.esc(v)}</strong>` },
        { key: 'studentName', label: 'Student', filter: { type: 'text' } },
        { key: 'registrationNumber', label: 'Reg. No.', filter: { type: 'text' } },
        { key: 'certificateTypeName', label: 'Certificate Type', filter: { type: 'select' } },
        { key: 'createdAt', label: 'Submitted', sortType: 'date', filter: { type: 'date' }, render: v => Api.fmtDate(v) },
        {
          key: 'status', label: 'Status',
          filter: {
            type: 'select',
            options: [
              { value: 'SUBMITTED', label: 'Submitted' },
              { value: 'UNDER_REVIEW', label: 'Under Review' },
              { value: 'AWAITING_FIRST_SIGNATURE', label: 'Awaiting 1st Signature' },
              { value: 'AWAITING_SECOND_SIGNATURE', label: 'Awaiting 2nd Signature' },
              { value: 'AWAITING_FINAL_ISSUANCE', label: 'Awaiting Final Issuance' },
              { value: 'ISSUED', label: 'Issued' },
              { value: 'REJECTED_BY_FIRST_SIGNATORY', label: 'Rejected by 1st Signatory' },
              { value: 'REJECTED_BY_SECOND_SIGNATORY', label: 'Rejected by 2nd Signatory' },
              { value: 'REJECTED_BY_ADMIN', label: 'Rejected by Admin' },
              { value: 'CANCELLED', label: 'Cancelled' }
            ]
          },
          render: v => formatStatusBadge(v),
          formatExport: v => Api.fmtStatus(v)
        },
        {
          key: '_actions', label: 'Action', sortable: false, exportable: false, searchable: false,
          render: (_, r) => `<button class="btn btn-primary btn-sm" onclick="AdminApp.openRequestDetail(${r.id})">${r.status === 'SUBMITTED' ? 'Review' : 'Manage'}</button>`
        }
      ]
    });
    return reqGrid;
  }

  async function loadRequests() {
    const grid = ensureReqGrid();
    grid.setLoading(true);
    try {
      const rows = await Api.fetchAllPages('/api/admin/requests');
      grid.setData(rows, true);
      if (pendingReqStatusFilter !== null) {
        const st = pendingReqStatusFilter;
        pendingReqStatusFilter = null;
        grid.setFilter('status', st ? { op: 'equals', value: st } : null);
      }
    } catch (err) {
      grid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  async function openRequestDetail(id) {
    try {
      const r = await Api.request(`/api/admin/requests/${id}`);
      activeRequestDetail = r;
      document.getElementById('reqModalTitle').textContent = `Request ${r.requestNumber} — ${r.certificateTypeName}`;

      const s1 = r.signatories.find(s => s.signatoryOrder === 1) || {};
      const s2 = r.signatories.find(s => s.signatoryOrder === 2) || {};
      const canEdit = r.status === 'UNDER_REVIEW' && !r.contentLocked;

      let html = `
        <div style="display:flex; gap:10px; align-items:center; flex-wrap:wrap; margin-bottom:14px;">
          ${Api.statusBadge(r.status)}
          ${r.contentLocked ? '<span class="badge badge-danger">Content Version Locked (v' + r.contentVersion + ')</span>' : '<span class="badge badge-neutral">Version ' + r.contentVersion + '</span>'}
          <button class="btn btn-outline btn-sm" onclick="AdminApp.previewRequest(${r.id})">Preview Certificate</button>
        </div>
        ${r.rejected ? `<div class="alert alert-danger"><strong>Rejected by ${Api.esc(r.rejectedByName)} (${Api.esc(r.rejectedByRole)}):</strong> ${Api.esc(r.rejectionReason)}<br/><small>Rejected on ${Api.fmtDate(r.rejectedAt)}. This request is permanently read-only.</small></div>` : ''}

        <div class="detail-grid" style="margin-bottom:16px;">
          <div class="detail-item"><div class="lbl">Student</div><div class="val">${Api.esc(r.student.fullName)} (${Api.esc(r.student.registrationNumber)})</div></div>
          <div class="detail-item"><div class="lbl">Course &amp; Department</div><div class="val">${Api.esc(r.student.course)} — ${Api.esc(r.student.department)}</div></div>
          <div class="detail-item"><div class="lbl">Email / Mobile</div><div class="val">${Api.esc(r.student.email)} | ${Api.esc(r.student.mobileNumber || '—')}</div></div>
          <div class="detail-item"><div class="lbl">Academic / Admission Year</div><div class="val">${Api.esc(r.student.academicYear)} (${Api.esc(r.student.admissionYear)})</div></div>
        </div>

        ${r.fields.length ? `<div class="card" style="padding:14px; background:#f8fafc;">
          <h4 style="margin:0 0 8px;">Submitted Certificate Fields</h4>
          <div class="detail-grid">${r.fields.map(f => `<div class="detail-item"><div class="lbl">${Api.esc(f.label)}</div><div class="val">${Api.esc(f.value || '—')}</div></div>`).join('')}</div>
        </div>` : ''}

        <div class="card" style="padding:16px;">
          <h4 style="margin:0 0 12px;">Certificate Content &amp; Two Authorized Signatories</h4>
          ${r.status === 'SUBMITTED' ? '<div class="alert alert-warn">Click <strong>Start Review</strong> below before editing certificate content or assigning signature staff.</div>' : ''}
          <div class="form-group">
            <label>Heading</label>
            <input type="text" id="rvHeading" value="${Api.esc(r.customHeading)}" ${canEdit ? '' : 'disabled'}/>
          </div>
          <div class="form-group">
            <label>Certificate Body HTML (request-specific copy; original template untouched)</label>
            <textarea id="rvBody" rows="5" ${canEdit ? '' : 'disabled'}>${Api.esc(r.renderedBody)}</textarea>
          </div>
          <div class="form-group">
            <label>Footer Note</label>
            <input type="text" id="rvFooter" value="${Api.esc(r.customFooterNote || '')}" ${canEdit ? '' : 'disabled'}/>
          </div>
          <div class="form-group">
            <label>Admin Comments</label>
            <input type="text" id="rvComments" value="${Api.esc(r.adminComments || '')}" ${canEdit ? '' : 'disabled'}/>
          </div>
          <div class="form-row">
            <div style="background:#f8fafc; border:1px solid var(--border); border-radius:8px; padding:12px;">
              <h4 style="margin:0 0 8px; color:var(--navy);">First Signatory ${s1.decision ? Api.statusBadge(s1.decision) : ''}</h4>
              <div class="form-group"><label>Name *</label><input id="s1Name" value="${Api.esc(s1.signatoryName || '')}" ${canEdit ? '' : 'disabled'}/></div>
              <div class="form-group"><label>Designation *</label><input id="s1Desig" value="${Api.esc(s1.designation || '')}" ${canEdit ? '' : 'disabled'}/></div>
              <div class="form-group"><label>Email *</label><input type="email" id="s1Email" value="${Api.esc(s1.email || '')}" ${canEdit ? '' : 'disabled'}/></div>
            </div>
            <div style="background:#f8fafc; border:1px solid var(--border); border-radius:8px; padding:12px;">
              <h4 style="margin:0 0 8px; color:var(--navy);">Second Signatory ${s2.decision ? Api.statusBadge(s2.decision) : ''}</h4>
              <div class="form-group"><label>Name *</label><input id="s2Name" value="${Api.esc(s2.signatoryName || '')}" ${canEdit ? '' : 'disabled'}/></div>
              <div class="form-group"><label>Designation *</label><input id="s2Desig" value="${Api.esc(s2.designation || '')}" ${canEdit ? '' : 'disabled'}/></div>
              <div class="form-group"><label>Email *</label><input type="email" id="s2Email" value="${Api.esc(s2.email || '')}" ${canEdit ? '' : 'disabled'}/></div>
            </div>
          </div>
        </div>

        <div class="form-row">
          <div class="card" style="padding:14px;">
            <h4 style="margin:0 0 10px;">Request Communication Chat</h4>
            <div class="chat-box" id="adminChatBox">
              ${r.messages.length ? r.messages.map(m => `
                <div class="chat-msg ${m.systemMessage ? 'system' : (m.senderRole === 'ADMIN' ? 'admin' : 'student')}">
                  <div class="chat-meta">${Api.esc(m.senderName)} (${Api.esc(m.senderRole)}) • ${Api.fmtDate(m.createdAt)}</div>
                  <div>${Api.esc(m.messageBody)}</div>
                </div>
              `).join('') : '<div class="empty-state" style="padding:14px;">No messages yet.</div>'}
            </div>
            ${!r.rejected ? `
              <div style="display:flex; gap:8px;">
                <input id="adminChatInput" placeholder="Message student..."/>
                <button class="btn btn-primary btn-sm" onclick="AdminApp.sendChat(${r.id})">Send</button>
              </div>` : '<small style="color:var(--danger);">Chat is permanently read-only for rejected requests.</small>'}
          </div>

          <div class="card" style="padding:14px;">
            <h4 style="margin:0 0 10px;">Request Timeline</h4>
            <ul class="timeline">
              ${r.timeline.map(t => `
                <li class="${t.newStatus.includes('REJECT') ? 'rej' : ''}">
                  <div class="tl-title">${Api.esc(Api.fmtStatus(t.actionName))}</div>
                  <div class="tl-meta">${Api.esc(t.performedBy)} (${Api.esc(t.performedRole)}) • ${Api.fmtDate(t.createdAt)}</div>
                  ${t.comments ? `<div class="tl-note">${Api.esc(t.comments)}</div>` : ''}
                  ${t.rejectionReason ? `<div class="tl-note" style="color:var(--danger);">Reason: ${Api.esc(t.rejectionReason)}</div>` : ''}
                </li>
              `).join('')}
            </ul>
          </div>
        </div>
      `;
      document.getElementById('reqModalBody').innerHTML = html;

      // Footer actions strictly respecting workflow state
      let btns = `<button class="btn btn-outline" onclick="AdminApp.closeModal('requestDetailModal')">Close</button>`;
      if (r.status === 'SUBMITTED') {
        btns += `<button class="btn btn-danger" onclick="AdminApp.rejectByAdmin(${r.id})">Reject</button>`;
        btns += `<button class="btn btn-primary" onclick="AdminApp.startReview(${r.id})">Start Review</button>`;
      } else if (r.status === 'UNDER_REVIEW') {
        btns += `<button class="btn btn-danger" onclick="AdminApp.rejectByAdmin(${r.id})">Reject</button>`;
        btns += `<button class="btn btn-outline" onclick="AdminApp.saveContent(${r.id})">Save Content &amp; Signatories</button>`;
        btns += `<button class="btn btn-success" onclick="AdminApp.startWorkflow(${r.id})">Start Signing Workflow</button>`;
      } else if (r.status === 'AWAITING_FIRST_SIGNATURE' || r.status === 'AWAITING_SECOND_SIGNATURE') {
        btns += `<button class="btn btn-danger" onclick="AdminApp.cancelCycle(${r.id})">Cancel Signing Cycle</button>`;
      } else if (r.status === 'AWAITING_FINAL_ISSUANCE') {
        btns += `<button class="btn btn-danger" onclick="AdminApp.cancelCycle(${r.id})">Cancel</button>`;
        btns += `<button class="btn btn-success" onclick="AdminApp.issueCertificate(${r.id})">Issue Final Certificate</button>`;
      } else if (r.status === 'ISSUED' && r.issuedCertificate) {
        btns += `<a class="btn btn-primary" href="/api/admin/certificates/${r.issuedCertificate.id}/download">Download PDF</a>`;
      }
      document.getElementById('reqModalFooter').innerHTML = btns;
      openModal('requestDetailModal');
    } catch (err) {
      Api.toast(err.message, 'error');
    }
  }

  function readSignatories() {
    const s1 = {
      name: document.getElementById('s1Name').value.trim(),
      designation: document.getElementById('s1Desig').value.trim(),
      email: document.getElementById('s1Email').value.trim()
    };
    const s2 = {
      name: document.getElementById('s2Name').value.trim(),
      designation: document.getElementById('s2Desig').value.trim(),
      email: document.getElementById('s2Email').value.trim()
    };
    return { s1, s2 };
  }

  async function startReview(id) {
    try {
      await Api.request(`/api/admin/requests/${id}/review`, { method: 'POST' });
      Api.toast('Request moved to Under Review.', 'success');
      openRequestDetail(id);
      loadRequests(reqPage);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function saveContent(id) {
    const { s1, s2 } = readSignatories();
    try {
      await Api.request(`/api/admin/requests/${id}/content`, {
        method: 'PUT',
        body: {
          customHeading: document.getElementById('rvHeading').value.trim(),
          renderedBody: document.getElementById('rvBody').value,
          customFooterNote: document.getElementById('rvFooter').value.trim(),
          adminComments: document.getElementById('rvComments').value.trim(),
          firstSignatory: s1.name && s1.email ? s1 : null,
          secondSignatory: s2.name && s2.email ? s2 : null
        }
      });
      Api.toast('Content and signatory details saved.', 'success');
      openRequestDetail(id);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function startWorkflow(id) {
    const { s1, s2 } = readSignatories();
    if (!s1.name || !s1.designation || !s1.email || !s2.name || !s2.designation || !s2.email) {
      Api.toast('Please fill complete details for both signatories before starting workflow.', 'error');
      return;
    }
    if (!confirm('Save edits and email the FIRST signatory to start the sequential signing workflow?')) return;
    try {
      await saveContent(id);
      await Api.request(`/api/admin/requests/${id}/start-workflow`, {
        method: 'POST',
        body: {
          firstSignatory: s1,
          secondSignatory: s2,
          adminComments: document.getElementById('rvComments').value.trim()
        }
      });
      Api.toast('Signing workflow started! Email sent to First Signatory only.', 'success');
      openRequestDetail(id);
      loadDashboard();
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function rejectByAdmin(id) {
    const reason = prompt('Enter mandatory rejection reason:');
    if (!reason || !reason.trim()) return;
    try {
      await Api.request(`/api/admin/requests/${id}/reject`, { method: 'POST', body: { reason: reason.trim() } });
      Api.toast('Request rejected.', 'success');
      openRequestDetail(id);
      loadDashboard();
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function cancelCycle(id) {
    const reason = prompt('Enter reason for cancelling this signing cycle:');
    if (!reason || !reason.trim()) return;
    try {
      await Api.request(`/api/admin/requests/${id}/cancel-cycle`, { method: 'POST', body: { reason: reason.trim() } });
      Api.toast('Signing cycle cancelled.', 'success');
      openRequestDetail(id);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function issueCertificate(id) {
    if (!confirm('Issue the official final certificate, generate PDF and QR code, and notify the student?')) return;
    try {
      const cert = await Api.request(`/api/admin/requests/${id}/issue`, { method: 'POST' });
      Api.toast(`Certificate ${cert.certificateNumber} issued!`, 'success');
      openRequestDetail(id);
      loadDashboard();
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function sendChat(id) {
    const input = document.getElementById('adminChatInput');
    const msg = input.value.trim();
    if (!msg) return;
    try {
      await Api.request(`/api/admin/requests/${id}/messages`, { method: 'POST', body: { message: msg } });
      input.value = '';
      openRequestDetail(id);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function previewRequest(id) {
    try {
      const html = await Api.request(`/api/admin/requests/${id}/preview`);
      document.getElementById('previewModalTitle').textContent = 'Certificate Preview';
      document.getElementById('globalPreviewFrame').srcdoc = html;
      openModal('previewModal');
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Issued (DataGrid) ---
  function ensureIssuedGrid() {
    if (issuedGrid) return issuedGrid;
    issuedGrid = DataGrid.create('issuedGrid', {
      exportName: 'Issued_Certificates',
      sheetName: 'Issued',
      searchPlaceholder: 'Search certificate #, student, reg no, type...',
      defaultPageSize: 10,
      defaultSortKey: 'issuedAt',
      defaultSortDir: 'desc',
      emptyMessage: 'No certificates issued yet.',
      columns: [
        { key: 'certificateNumber', label: 'Certificate #', filter: { type: 'text' }, render: v => `<strong>${Api.esc(v)}</strong>` },
        { key: 'studentName', label: 'Student', filter: { type: 'text' } },
        { key: 'registrationNumber', label: 'Reg. No.', filter: { type: 'text' } },
        { key: 'certificateTypeName', label: 'Type', filter: { type: 'select' } },
        { key: 'issuedAt', label: 'Issued On', sortType: 'date', filter: { type: 'date' }, render: v => Api.fmtDate(v) },
        {
          key: 'status', label: 'Status',
          filter: { type: 'select', options: ['ISSUED', 'REVOKED'] },
          render: v => Api.statusBadge(v)
        },
        {
          key: '_actions', label: 'Actions', sortable: false, exportable: false, searchable: false,
          render: (_, c) => `<div style="display:flex; gap:6px; flex-wrap:wrap;">
            <a class="btn btn-outline btn-sm" href="/api/admin/certificates/${c.id}/download">PDF</a>
            <a class="btn btn-outline btn-sm" href="${Api.esc(c.verificationUrl)}" target="_blank">Verify ↗</a>
            ${c.status === 'ISSUED' ? `<button class="btn btn-danger btn-sm" onclick="AdminApp.revokeCert(${c.id})">Revoke</button>` : ''}
          </div>`
        }
      ]
    });
    return issuedGrid;
  }

  async function loadIssued() {
    const grid = ensureIssuedGrid();
    grid.setLoading(true);
    try {
      const list = await Api.request('/api/admin/certificates');
      grid.setData(list);
    } catch (err) {
      grid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  async function revokeCert(id) {
    const reason = prompt('Enter mandatory revocation reason:');
    if (!reason || !reason.trim()) return;
    try {
      await Api.request(`/api/admin/certificates/${id}/revoke`, { method: 'POST', body: { reason: reason.trim() } });
      Api.toast('Certificate revoked. Public QR verification now displays REVOKED.', 'success');
      loadIssued();
      loadDashboard();
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Students (DataGrid) ---
  function openCreateStudentModal() {
    document.getElementById('studentModalTitle').textContent = 'Create Student Account';
    document.getElementById('studentForm').reset();
    document.getElementById('stuEditId').value = '';
    document.getElementById('stuRegNo').disabled = false;
    document.getElementById('stuEmail').disabled = false;
    document.getElementById('stuTempPwdGroup').style.display = 'block';
    openModal('studentModal');
  }

  function ensureStuGrid() {
    if (stuGrid) return stuGrid;
    stuGrid = DataGrid.create('studentsGrid', {
      exportName: 'Students',
      sheetName: 'Students',
      searchPlaceholder: 'Search name, reg no, email, dept, course...',
      defaultPageSize: 10,
      defaultSortKey: 'createdAt',
      defaultSortDir: 'desc',
      emptyMessage: 'No students found. Click "+ Create Student Account" to add one.',
      actionsHtml: `<button type="button" class="btn btn-primary btn-sm" id="openCreateStudentBtn">+ Create Student Account</button>`,
      columns: [
        { key: 'registrationNumber', label: 'Reg. No.', filter: { type: 'text' }, render: v => `<strong>${Api.esc(v)}</strong>` },
        { key: 'fullName', label: 'Name', filter: { type: 'text' } },
        { key: 'email', label: 'Email', filter: { type: 'text' } },
        { key: 'department', label: 'Department', filter: { type: 'select' } },
        { key: 'course', label: 'Course', filter: { type: 'select' } },
        { key: 'academicYear', label: 'Year', filter: { type: 'select' } },
        { key: 'totalRequests', label: 'Requests', sortType: 'number', filter: { type: 'number' } },
        {
          key: 'statusLabel', label: 'Status',
          accessor: s => s.active ? 'ACTIVE' : 'INACTIVE',
          filter: { type: 'select', options: ['ACTIVE', 'INACTIVE'] },
          render: v => v === 'ACTIVE' ? '<span class="badge badge-success">ACTIVE</span>' : '<span class="badge badge-danger">INACTIVE</span>'
        },
        {
          key: '_actions', label: 'Actions', sortable: false, exportable: false, searchable: false,
          render: (_, s) => `<button class="btn btn-outline btn-sm" onclick='AdminApp.editStudent(${JSON.stringify(s).replace(/'/g, "&apos;")})'>Edit</button>`
        }
      ]
    });
    const createBtn = document.getElementById('openCreateStudentBtn');
    if (createBtn) createBtn.addEventListener('click', openCreateStudentModal);
    return stuGrid;
  }

  async function loadStudents() {
    const grid = ensureStuGrid();
    grid.setLoading(true);
    try {
      const rows = await Api.fetchAllPages('/api/admin/students');
      grid.setData(rows);
    } catch (err) {
      grid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  function editStudent(s) {
    document.getElementById('studentModalTitle').textContent = 'Update Student Profile';
    document.getElementById('stuEditId').value = s.id;
    document.getElementById('stuRegNo').value = s.registrationNumber;
    document.getElementById('stuRegNo').disabled = true;
    document.getElementById('stuEmail').value = s.email;
    document.getElementById('stuEmail').disabled = true;
    document.getElementById('stuFullName').value = s.fullName;
    document.getElementById('stuMobile').value = s.mobileNumber || '';
    document.getElementById('stuDept').value = s.department;
    document.getElementById('stuCourse').value = s.course;
    document.getElementById('stuYear').value = s.academicYear;
    document.getElementById('stuAdmYear').value = s.admissionYear;
    document.getElementById('stuTempPwdGroup').style.display = 'none';
    openModal('studentModal');
  }

  async function toggleStudent(id, activate) {
    try {
      await Api.request(`/api/admin/students/${id}/${activate ? 'activate' : 'deactivate'}`, { method: 'PATCH' });
      Api.toast(`Student ${activate ? 'activated' : 'deactivated'}.`, 'success');
      loadStudents(stuPage);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Templates (Read-only with Search & 5 Categories) ---
  const TPL_GROUPS = [
    { key: 'ALL', label: 'All' },
    { key: 'Academic', label: 'Academic' },
    { key: 'Student Status', label: 'Student Status' },
    { key: 'Conduct & Transfer', label: 'Conduct & Transfer' },
    { key: 'Administrative', label: 'Administrative' },
    { key: 'Internship', label: 'Internship' }
  ];

  const TPL_CODE_TO_GROUP = {
    COURSE_COMPLETION: 'Academic',
    ACADEMIC_PERFORMANCE: 'Academic',
    ATTENDANCE: 'Academic',
    MEDIUM_OF_INSTRUCTION: 'Academic',
    ENGLISH_PROFICIENCY: 'Academic',
    BONAFIDE: 'Student Status',
    COURSE_PURSUING: 'Student Status',
    STUDENT_ID: 'Student Status',
    CHARACTER: 'Conduct & Transfer',
    CONDUCT: 'Conduct & Transfer',
    TRANSFER: 'Conduct & Transfer',
    NO_DUE: 'Administrative',
    FEE_PAYMENT: 'Administrative',
    INTERNSHIP_PERMISSION: 'Internship',
    INTERNSHIP_COMPLETION: 'Internship'
  };

  const tplState = { search: '', category: 'ALL', bound: false };

  function resolveTplGroup(t) {
    return TPL_CODE_TO_GROUP[t.code] || t.category || 'Academic';
  }

  function renderTemplatesView() {
    const counts = { ALL: templatesCache.length };
    TPL_GROUPS.slice(1).forEach(g => { counts[g.key] = 0; });
    templatesCache.forEach(t => {
      const grp = resolveTplGroup(t);
      counts[grp] = (counts[grp] || 0) + 1;
    });

    const pillsEl = document.getElementById('tplPills');
    pillsEl.innerHTML = TPL_GROUPS.map(g => `
      <button type="button" class="cat-pill ${tplState.category === g.key ? 'active' : ''}" data-tcat="${Api.esc(g.key)}">
        <span>${Api.esc(g.label)}</span>
        <span class="cat-pill-count">${counts[g.key] || 0}</span>
      </button>
    `).join('');
    pillsEl.querySelectorAll('[data-tcat]').forEach(btn => {
      btn.addEventListener('click', () => {
        tplState.category = btn.dataset.tcat;
        renderTemplatesView();
      });
    });

    const q = tplState.search.trim().toLowerCase();
    const filtered = templatesCache.filter(t => {
      if (tplState.category !== 'ALL' && resolveTplGroup(t) !== tplState.category) return false;
      if (q) {
        let fieldNames = '';
        try { fieldNames = JSON.parse(t.fieldsSchemaJson).map(f => f.label).join(' '); } catch (_) {}
        const hay = `${t.name || ''} ${t.shortDescription || ''} ${resolveTplGroup(t)} ${fieldNames}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    document.getElementById('tplResultCount').textContent = `Showing ${filtered.length} of ${templatesCache.length} templates`;
    const hasFilter = tplState.category !== 'ALL' || q.length > 0;
    document.getElementById('tplClearFilters').style.display = hasFilter ? 'inline-flex' : 'none';

    const grid = document.getElementById('adminTemplatesGrid');
    if (!filtered.length) {
      grid.innerHTML = `<div class="card empty-state" style="grid-column:1/-1; padding:42px 16px;">No templates match your search or selected category.</div>`;
      return;
    }

    grid.innerHTML = filtered.map(t => {
      let fieldNames = '';
      try {
        fieldNames = JSON.parse(t.fieldsSchemaJson).map(f => f.label).join(', ');
      } catch (_) {}
      return `
        <div class="catalog-card">
          <div>
            <span class="cat-tag">${Api.esc(resolveTplGroup(t))} • Read-Only</span>
            <h4>${Api.esc(t.name)}</h4>
            <p>${Api.esc(t.shortDescription)}</p>
            <div style="font-size:0.76rem; color:#475569; margin-bottom:12px;"><strong>Fields:</strong> ${Api.esc(fieldNames)}</div>
          </div>
          <div class="catalog-actions">
            <button class="btn btn-outline btn-sm" onclick="AdminApp.previewTemplate(${t.typeId}, '${Api.esc(t.name)}')">Preview Template</button>
          </div>
        </div>
      `;
    }).join('');
  }

  function bindTemplateControls() {
    if (tplState.bound) return;
    tplState.bound = true;

    const searchEl = document.getElementById('tplSearch');
    const clearSearchEl = document.getElementById('tplSearchClear');
    searchEl.addEventListener('input', () => {
      tplState.search = searchEl.value;
      clearSearchEl.classList.toggle('visible', tplState.search.length > 0);
      renderTemplatesView();
    });
    clearSearchEl.addEventListener('click', () => {
      searchEl.value = '';
      tplState.search = '';
      clearSearchEl.classList.remove('visible');
      renderTemplatesView();
    });
    document.getElementById('tplClearFilters').addEventListener('click', () => {
      searchEl.value = '';
      tplState.search = '';
      tplState.category = 'ALL';
      clearSearchEl.classList.remove('visible');
      renderTemplatesView();
    });
  }

  async function loadTemplates() {
    bindTemplateControls();
    if (!templatesCache.length) {
      templatesCache = await Api.request('/api/admin/templates');
    }
    renderTemplatesView();
  }

  async function previewTemplate(typeId, name) {
    try {
      const html = await Api.request(`/api/admin/templates/${typeId}/preview`);
      document.getElementById('previewModalTitle').textContent = name + ' (Read-Only Template Preview)';
      document.getElementById('globalPreviewFrame').srcdoc = html;
      openModal('previewModal');
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Emails (Audit Logs DataGrid) ---
  function fmtCompactDate(iso) {
    if (!iso) return '—';
    const d = new Date(iso);
    if (isNaN(d.getTime())) return String(iso);
    const day = String(d.getDate()).padStart(2, '0');
    const mon = d.toLocaleString('en-US', { month: 'short' });
    const yr = d.getFullYear();
    const time = d.toLocaleString('en-US', { hour: '2-digit', minute: '2-digit', hour12: true });
    return `${day} ${mon} ${yr}, ${time}`;
  }

  function formatEmailStatusBadge(status) {
    const s = String(status || '').toUpperCase();
    if (s === 'DELIVERED') return `<span class="badge badge-delivered">DELIVERED</span>`;
    if (s === 'SENT') return `<span class="badge badge-success">SENT</span>`;
    if (s === 'FAILED' || s === 'BOUNCED') return `<span class="badge badge-danger">${Api.esc(s)}</span>`;
    if (s === 'PENDING') return `<span class="badge badge-warn">PENDING</span>`;
    return Api.statusBadge(s);
  }

  function copyText(text) {
    if (!text) return;
    if (navigator.clipboard && navigator.clipboard.writeText) {
      navigator.clipboard.writeText(text)
        .then(() => Api.toast('ID copied to clipboard', 'success'))
        .catch(() => fallbackCopy(text));
    } else {
      fallbackCopy(text);
    }
  }

  function fallbackCopy(text) {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.style.position = 'fixed';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.select();
    try { document.execCommand('copy'); Api.toast('ID copied to clipboard', 'success'); }
    catch (_) { Api.toast('Failed to copy ID', 'error'); }
    ta.remove();
  }

  function toggleEmailActionMenu(ev, id) {
    ev.stopPropagation();
    document.querySelectorAll('.ea-action-menu.open').forEach(m => {
      if (m.id !== `ea_menu_${id}`) m.classList.remove('open');
    });
    const menu = document.getElementById(`ea_menu_${id}`);
    if (menu) menu.classList.toggle('open');
  }

  function ensureEmailGrid() {
    if (emailGrid) return emailGrid;
    document.addEventListener('click', () => {
      document.querySelectorAll('.ea-action-menu.open').forEach(m => m.classList.remove('open'));
    });
    emailGrid = DataGrid.create('emailsGrid', {
      tableClass: 'email-audit-table',
      exportName: 'Email_Audit_Logs',
      sheetName: 'Email Logs',
      searchPlaceholder: 'Search recipient, subject, event, request #...',
      defaultPageSize: 10,
      defaultSortKey: 'createdAt',
      defaultSortDir: 'desc',
      emptyMessage: 'No email notifications recorded yet.',
      columns: [
        {
          key: 'createdAt', label: 'Date', width: '155px', minWidth: '155px',
          sortType: 'date', filter: { type: 'date' },
          render: v => `<span class="ea-date" title="${Api.esc(Api.fmtDate(v))}">${Api.esc(fmtCompactDate(v))}</span>`,
          formatExport: v => fmtCompactDate(v)
        },
        {
          key: 'recipientEmail', label: 'Recipient', width: '210px', minWidth: '210px',
          filter: { type: 'text' },
          render: v => `<span class="ea-ellipsis" title="${Api.esc(v || '')}">${Api.esc(v || '—')}</span>`
        },
        {
          key: 'subject', label: 'Subject', width: '230px', minWidth: '230px',
          filter: { type: 'text' },
          render: v => `<span class="ea-subject" title="${Api.esc(v || '')}">${Api.esc(v || '—')}</span>`
        },
        {
          key: 'eventType', label: 'Event', width: '190px', minWidth: '190px',
          filter: { type: 'select' },
          render: v => `<span class="ea-event-badge" title="${Api.esc(v || '')}">${Api.esc(Api.fmtStatus(v || ''))}</span>`,
          formatExport: v => v || ''
        },
        {
          key: 'status', label: 'Status', width: '100px', minWidth: '95px', align: 'center',
          filter: { type: 'select', options: ['SENT', 'DELIVERED', 'FAILED', 'BOUNCED', 'PENDING'] },
          render: v => formatEmailStatusBadge(v)
        },
        {
          key: 'retryCount', label: 'Retries', width: '80px', minWidth: '75px', align: 'center',
          sortType: 'number', filter: { type: 'number' },
          render: (v, e) => `<span class="ea-retries">${v} / ${e.maxRetries}</span>`,
          formatExport: (v, e) => `${v} / ${e.maxRetries}`
        },
        {
          key: 'detail', label: 'Error / ID', width: '180px', minWidth: '180px',
          accessor: e => e.lastError || e.providerMessageId || '',
          filter: { type: 'text' },
          render: (v, e) => {
            if (e.lastError) {
              return `<span class="ea-error-pill" title="${Api.esc(e.lastError)}">&#9888; ${Api.esc(e.lastError)}</span>`;
            }
            if (e.providerMessageId) {
              const full = String(e.providerMessageId);
              const short = full.length > 10 ? full.slice(0, 8) + '-…' : full;
              const safeAttr = full.replace(/'/g, "\\'");
              return `<span class="ea-id-wrap">
                <span class="ea-uuid" title="${Api.esc(full)}">${Api.esc(short)}</span>
                <button type="button" class="ea-copy-btn" title="Copy full ID" aria-label="Copy ID" onclick="event.stopPropagation(); AdminApp.copyText('${safeAttr}')">
                  <svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="9" y="9" width="13" height="13" rx="2"/><path d="M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1"/></svg>
                </button>
              </span>`;
            }
            return '—';
          },
          formatExport: (v, e) => e.lastError || e.providerMessageId || ''
        },
        {
          key: '_actions', label: 'Action', width: '75px', minWidth: '75px', align: 'center',
          sortable: false, exportable: false, searchable: false,
          render: (_, e) => {
            if (e.status !== 'FAILED' && e.status !== 'PENDING') return '';
            return `<div class="ea-action-wrap">
              <button type="button" class="ea-kebab-btn" title="Actions" aria-label="Actions" onclick="AdminApp.toggleEmailActionMenu(event, ${e.id})">&#8942;</button>
              <div class="ea-action-menu" id="ea_menu_${e.id}">
                <button type="button" onclick="AdminApp.retryEmail(${e.id})">Retry Email</button>
              </div>
            </div>`;
          }
        }
      ]
    });
    return emailGrid;
  }

  async function loadEmails() {
    const grid = ensureEmailGrid();
    grid.setLoading(true);
    try {
      const rows = await Api.fetchAllPages('/api/admin/emails/history');
      grid.setData(rows);
    } catch (err) {
      grid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  async function retryEmail(id) {
    try {
      const r = await Api.request(`/api/admin/emails/${id}/retry`, { method: 'POST' });
      Api.toast(`Retry finished with status: ${r.status}`, r.status === 'SENT' ? 'success' : 'error');
      loadEmails();
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Audit (DataGrid) ---
  function toTitleCase(str) {
    return String(str || '')
      .toLowerCase()
      .replace(/_/g, ' ')
      .replace(/\b\w/g, ch => ch.toUpperCase());
  }

  function formatRoleBadge(role) {
    const r = String(role || '').toUpperCase();
    if (r === 'ADMIN') return `<span class="badge sa-role-admin">ADMIN</span>`;
    if (r === 'SIGNATURE_STAFF') return `<span class="badge sa-role-staff">SIGNATURE STAFF</span>`;
    if (r === 'STUDENT') return `<span class="badge sa-role-student">STUDENT</span>`;
    return `<span class="badge sa-role-system">${Api.esc(r || 'SYSTEM')}</span>`;
  }

  function showFullAuditComment(encoded) {
    try {
      const text = decodeURIComponent(encoded);
      if (text) alert('Audit Comments / Reason:\n\n' + text);
    } catch (_) {}
  }

  function ensureAuditGrid() {
    if (auditGrid) return auditGrid;
    auditGrid = DataGrid.create('auditGrid', {
      tableClass: 'system-audit-table',
      exportName: 'System_Audit_Logs',
      sheetName: 'Audit Logs',
      searchPlaceholder: 'Search request #, action, user, comments...',
      defaultPageSize: 10,
      defaultSortKey: 'createdAt',
      defaultSortDir: 'desc',
      emptyMessage: 'No audit logs recorded yet.',
      columns: [
        {
          key: 'createdAt', label: 'Timestamp', width: '155px', minWidth: '155px',
          sortType: 'date', filter: { type: 'date' },
          render: v => `<span class="ea-date" title="${Api.esc(Api.fmtDate(v))}">${Api.esc(fmtCompactDate(v))}</span>`,
          formatExport: v => fmtCompactDate(v)
        },
        {
          key: 'requestNumber', label: 'Request #', width: '145px', minWidth: '145px',
          filter: { type: 'text' },
          render: v => v ? `<span class="ea-ellipsis" style="font-weight:600; color:#142B4F;" title="${Api.esc(v)}">${Api.esc(v)}</span>` : '—'
        },
        {
          key: 'actionName', label: 'Action', width: '150px', minWidth: '150px',
          filter: { type: 'select' },
          render: v => `<span class="sa-action" title="${Api.esc(toTitleCase(v))}">${Api.esc(toTitleCase(v))}</span>`,
          formatExport: v => toTitleCase(v)
        },
        {
          key: 'transition', label: 'Transition', width: '200px', minWidth: '200px',
          accessor: a => `${a.previousStatus || '—'} → ${a.newStatus || '—'}`,
          render: (_, a) => {
            const from = a.previousStatus || '—';
            const to = a.newStatus || '—';
            return `<div class="sa-transition" title="${Api.esc(from + ' → ' + to)}">
              <span class="sa-status-chip">${Api.esc(from)}</span>
              <span class="sa-arrow">&rarr;</span>
              <span class="sa-status-chip to">${Api.esc(to)}</span>
            </div>`;
          }
        },
        {
          key: 'performedBy', label: 'Performed By', width: '190px', minWidth: '190px',
          filter: { type: 'text' },
          render: v => `<span class="ea-ellipsis" title="${Api.esc(v || '')}">${Api.esc(v || '—')}</span>`
        },
        {
          key: 'userRole', label: 'Role', width: '145px', minWidth: '145px', align: 'center',
          filter: { type: 'select', options: ['ADMIN', 'SIGNATURE_STAFF', 'STUDENT', 'SYSTEM'] },
          render: v => formatRoleBadge(v)
        },
        {
          key: 'notes', label: 'Comments / Reason', width: '260px', minWidth: '260px',
          accessor: a => `${a.comments || ''}${a.rejectionReason ? (a.comments ? ' — Reason: ' : 'Reason: ') + a.rejectionReason : ''}`.trim(),
          filter: { type: 'text' },
          render: (full, a) => {
            if (!full) return '—';
            const enc = encodeURIComponent(full);
            return `<span class="sa-comments" title="${Api.esc(full)} (Click to view full)" onclick="event.stopPropagation(); AdminApp.showFullAuditComment('${enc}')">${Api.esc(a.comments || '')}${a.rejectionReason ? ` <span style="color:#D64545; font-weight:500;">${a.comments ? '— ' : ''}Reason: ${Api.esc(a.rejectionReason)}</span>` : ''}</span>`;
          },
          formatExport: full => full || ''
        }
      ]
    });
    return auditGrid;
  }

  async function loadAudit() {
    const grid = ensureAuditGrid();
    grid.setLoading(true);
    try {
      const rows = await Api.fetchAllPages('/api/admin/dashboard/audit-logs');
      grid.setData(rows);
    } catch (err) {
      grid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  function renderPagination(elId, pageObj, onPage) {
    const el = document.getElementById(elId);
    if (pageObj.totalPages <= 1) { el.innerHTML = ''; return; }
    el.innerHTML = `
      <span>Page ${pageObj.number + 1} of ${pageObj.totalPages} (${pageObj.totalElements} total)</span>
      <button class="btn btn-outline btn-sm" ${pageObj.first ? 'disabled' : ''} id="${elId}_prev">Prev</button>
      <button class="btn btn-outline btn-sm" ${pageObj.last ? 'disabled' : ''} id="${elId}_next">Next</button>
    `;
    const p = document.getElementById(elId + '_prev');
    const n = document.getElementById(elId + '_next');
    if (p) p.onclick = () => onPage(pageObj.number - 1);
    if (n) n.onclick = () => onPage(pageObj.number + 1);
  }

  async function init() {
    try {
      const me = await Api.request('/api/auth/me');
      if (me.role !== 'ADMIN') { window.location.href = '/login?denied=true'; return; }
      document.getElementById('adminName').textContent = me.fullName;
      document.getElementById('adminEmail').textContent = me.email;
    } catch (_) { window.location.href = '/login'; return; }

    Api.request('/api/auth/config').then(c => {
      if (c.collegeShortName) document.getElementById('sidebarCollege').textContent = c.collegeShortName + ' Certificates';
    }).catch(() => {});

    const dateEl = document.getElementById('headerDateText');
    if (dateEl) {
      dateEl.textContent = new Date().toLocaleDateString(undefined, {
        weekday: 'short', year: 'numeric', month: 'short', day: 'numeric'
      });
    }

    document.querySelectorAll('.nav-item').forEach(b => b.addEventListener('click', () => switchView(b.dataset.view)));
    const overlay = document.getElementById('sidebarOverlay');
    document.getElementById('menuToggle').addEventListener('click', () => {
      document.getElementById('sidebar').classList.toggle('open');
      if (overlay) overlay.classList.toggle('open');
    });
    if (overlay) overlay.addEventListener('click', closeSidebar);

    const bellBtn = document.getElementById('notifBellBtn');
    if (bellBtn) {
      bellBtn.addEventListener('click', () => {
        const card = document.getElementById('attentionCard');
        if (document.getElementById('view-dashboard').classList.contains('active') && card && card.style.display !== 'none') {
          card.scrollIntoView({ behavior: 'smooth', block: 'center' });
        } else {
          filterRequestsByStatus('SUBMITTED');
        }
      });
    }

    const refreshBtn = document.getElementById('refreshDashBtn');
    if (refreshBtn) refreshBtn.addEventListener('click', loadDashboard);

    const recentSearch = document.getElementById('recentSearchInput');
    if (recentSearch) {
      recentSearch.addEventListener('input', () => {
        const q = recentSearch.value.trim().toLowerCase();
        if (!q) {
          renderRecentTable(recentRequestsCache);
          return;
        }
        const filtered = recentRequestsCache.filter(r =>
          String(r.requestNumber || '').toLowerCase().includes(q) ||
          String(r.studentName || '').toLowerCase().includes(q) ||
          String(r.certificateTypeName || '').toLowerCase().includes(q) ||
          String(r.status || '').toLowerCase().includes(q)
        );
        renderRecentTable(filtered);
      });
    }

    bindMonthlyTooltip();
    let resizeTimer;
    window.addEventListener('resize', () => {
      clearTimeout(resizeTimer);
      resizeTimer = setTimeout(() => {
        if (document.getElementById('view-dashboard').classList.contains('active') && monthlyChartData.length) {
          drawMonthlyChart(monthlyChartData);
        }
      }, 150);
    });
    document.getElementById('logoutBtn').addEventListener('click', async () => {
      await Api.request('/api/auth/logout', { method: 'POST' });
      window.location.href = '/login';
    });

    document.getElementById('studentForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      const editId = document.getElementById('stuEditId').value;
      try {
        if (editId) {
          await Api.request(`/api/admin/students/${editId}`, {
            method: 'PUT',
            body: {
              fullName: document.getElementById('stuFullName').value.trim(),
              mobileNumber: document.getElementById('stuMobile').value.trim(),
              department: document.getElementById('stuDept').value.trim(),
              course: document.getElementById('stuCourse').value.trim(),
              academicYear: document.getElementById('stuYear').value.trim(),
              admissionYear: Number(document.getElementById('stuAdmYear').value)
            }
          });
          Api.toast('Student updated.', 'success');
        } else {
          await Api.request('/api/admin/students', {
            method: 'POST',
            body: {
              registrationNumber: document.getElementById('stuRegNo').value.trim(),
              fullName: document.getElementById('stuFullName').value.trim(),
              email: document.getElementById('stuEmail').value.trim(),
              mobileNumber: document.getElementById('stuMobile').value.trim(),
              department: document.getElementById('stuDept').value.trim(),
              course: document.getElementById('stuCourse').value.trim(),
              academicYear: document.getElementById('stuYear').value.trim(),
              admissionYear: Number(document.getElementById('stuAdmYear').value),
              temporaryPassword: document.getElementById('stuTempPwd').value.trim() || null
            }
          });
          Api.toast('Student account created & welcome email queued via Resend.', 'success');
        }
        closeModal('studentModal');
        loadStudents(stuPage);
        loadDashboard();
      } catch (err) { Api.toast(err.message, 'error'); }
    });

    await loadTemplates().catch(() => {});
    loadDashboard();
  }

  init();
  return {
    switchView, filterRequestsByStatus, closeModal, openRequestDetail, previewRequest, previewTemplate,
    startReview, saveContent, startWorkflow, rejectByAdmin, cancelCycle, issueCertificate,
    sendChat, revokeCert, editStudent, toggleStudent, retryEmail, copyText, toggleEmailActionMenu, showFullAuditComment
  };
})();
