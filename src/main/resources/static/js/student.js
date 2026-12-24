const StudentApp = (() => {
  let profile = null;
  let catalog = [];
  let activeTemplate = null;

  function openModal(id) { document.getElementById(id).classList.add('open'); }
  function closeModal(id) { document.getElementById(id).classList.remove('open'); }

  const ICONS = {
    fileText: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"/><polyline points="14 2 14 8 20 8"/><line x1="16" y1="13" x2="8" y2="13"/><line x1="16" y1="17" x2="8" y2="17"/></svg>',
    clock: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>',
    alert: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/><line x1="12" y1="8" x2="12" y2="12"/><line x1="12" y1="16" x2="12.01" y2="16"/></svg>',
    award: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="8" r="6"/><path d="M15.477 12.89 17 22l-5-3-5 3 1.523-9.11"/></svg>',
    inbox: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><polyline points="22 12 16 12 14 15 10 15 8 12 2 12"/><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/></svg>',
    eye: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M2 12s3-7 10-7 10 7 10 7-3 7-10 7-10-7-10-7Z"/><circle cx="12" cy="12" r="3"/></svg>',
    pen: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.12 2.12 0 0 1 3 3L7.5 19l-4 1 1-4Z"/></svg>',
    penCheck: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 3a2.85 2.83 0 1 1 4 4L7.5 20.5 2 22l1.5-5.5Z"/><path d="m15 5 4 4"/></svg>',
    check: '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"><polyline points="20 6 9 17 4 12"/></svg>'
  };

  let allStudentRequests = [];

  function closeSidebar() {
    document.getElementById('sidebar').classList.remove('open');
    const ov = document.getElementById('sidebarOverlay');
    if (ov) ov.classList.remove('open');
  }

  function switchView(view) {
    document.querySelectorAll('.nav-item').forEach(b => b.classList.toggle('active', b.dataset.view === view));
    document.querySelectorAll('.view-section').forEach(s => s.classList.toggle('active', s.id === 'view-' + view));
    const nameGreeting = profile && profile.fullName ? `Welcome back, ${profile.fullName}!` : 'Welcome back!';
    const meta = {
      dashboard: ['Dashboard', `${nameGreeting} Track your certificate requests and downloads.`],
      catalog: ['Certificate Catalog (15)', 'Browse and request official college certificates.'],
      requests: ['My Requests', 'Track, search, filter, and export all your certificate requests.'],
      issued: ['Issued Certificates', 'Preview, verify, and download your officially issued PDFs.'],
      rejected: ['Rejected Requests', 'Read-only history of rejected requests and rejection reasons.'],
      profile: ['My Profile & Password', 'Review your academic details and update your account security.']
    };
    const [title, sub] = meta[view] || meta.dashboard;
    document.getElementById('pageTitle').textContent = title;
    const subEl = document.getElementById('pageSubtitle');
    if (subEl) subEl.textContent = sub;
    closeSidebar();

    if (view === 'dashboard') loadDashboard();
    else if (view === 'catalog') loadCatalog();
    else if (view === 'requests') loadRequests();
    else if (view === 'issued') loadIssued();
    else if (view === 'rejected') loadRejected();
    else if (view === 'profile') loadProfile();
  }

  function renderProgressTracker(req) {
    const body = document.getElementById('stuProgressBody');
    const metaEl = document.getElementById('stuProgressMeta');
    const viewBtn = document.getElementById('stuProgressViewBtn');
    if (!body) return;

    if (!req) {
      metaEl.textContent = 'Submit a certificate request to track its approval stages here';
      viewBtn.style.display = 'none';
      body.innerHTML = `<div class="empty-state" style="padding:20px;">No active certificate requests yet. <button type="button" class="stu-update-link" onclick="StudentApp.switchView('catalog')">Request your first certificate &rarr;</button></div>`;
      return;
    }

    metaEl.textContent = `${req.requestNumber} · ${req.certificateTypeName}`;
    viewBtn.style.display = 'inline-flex';
    viewBtn.onclick = () => openDetail(req.id);

    const status = String(req.status || '');
    if (status.includes('REJECT') || status === 'CANCELLED') {
      const label = Api.fmtStatus(status);
      body.innerHTML = `
        <div class="alert alert-danger" style="margin-bottom:0; display:flex; align-items:center; justify-content:space-between; gap:12px; flex-wrap:wrap;">
          <div>
            <strong>${Api.esc(label)}:</strong> This request did not complete the approval workflow and is now closed.
          </div>
          <button type="button" class="btn btn-outline btn-sm" onclick="StudentApp.openDetail(${req.id})">View Reason</button>
        </div>`;
      return;
    }

    // Strict mapping to actual backend status (never implies unreached stage)
    const stageMap = {
      SUBMITTED: 0,
      UNDER_REVIEW: 1,
      AWAITING_FIRST_SIGNATURE: 2,
      AWAITING_SECOND_SIGNATURE: 3,
      AWAITING_FINAL_ISSUANCE: 4, // both signatures completed; awaiting final issue
      ISSUED: 5
    };
    const pos = stageMap[status] ?? 0;

    const stages = [
      { label: 'Submitted', icon: ICONS.inbox },
      { label: 'Under Review', icon: ICONS.eye },
      { label: 'First Signature', icon: ICONS.pen },
      { label: 'Second Signature', icon: ICONS.penCheck },
      { label: 'Issued', icon: ICONS.award }
    ];

    body.innerHTML = `<div class="stu-pipeline">${stages.map((st, idx) => {
      let cls = '';
      let stateText = 'Upcoming';
      let iconHtml = st.icon;
      if (status === 'ISSUED' || idx < pos) {
        cls = 'done';
        stateText = 'Completed';
        iconHtml = ICONS.check;
      } else if (idx === pos) {
        cls = 'active';
        stateText = status === 'AWAITING_FINAL_ISSUANCE' ? 'Awaiting Issue' : 'In Progress';
      }
      const lineDone = (status === 'ISSUED' || idx < pos) ? 'done' : '';
      return `
        <div class="stu-step ${cls}">
          <div class="stu-step-circle">${iconHtml}</div>
          <div class="stu-step-label">${Api.esc(st.label)}</div>
          <div class="stu-step-state">${stateText}</div>
        </div>
        ${idx < stages.length - 1 ? `<div class="stu-step-line ${lineDone}"></div>` : ''}
      `;
    }).join('')}</div>`;
  }

  function formatUpdateMessage(eventType, obj, req) {
    if (eventType === 'MESSAGE') {
      return `Admin message: "${obj.messageBody.length > 90 ? obj.messageBody.slice(0, 89) + '…' : obj.messageBody}"`;
    }
    const act = String(obj.actionName || '');
    if (act === 'FIRST_SIGNATURE_APPROVED') return 'First signatory approved your certificate request.';
    if (act === 'SECOND_SIGNATURE_APPROVED') return 'Second signatory approved — awaiting final issuance.';
    if (act === 'CERTIFICATE_ISSUED') return 'Certificate successfully issued and ready to download.';
    if (act.includes('REJECT')) {
      return obj.rejectionReason
        ? `Request rejected: ${obj.rejectionReason}`
        : `Request rejected (${Api.fmtStatus(act)}).`;
    }
    if (act === 'ADMIN_REVIEW_STARTED') return 'Administrator started reviewing your request.';
    if (act === 'SIGNING_WORKFLOW_STARTED') return 'Sent to first authorized signatory for signature.';
    return obj.comments || Api.fmtStatus(act);
  }

  async function loadDashboard() {
    const errBox = document.getElementById('stuDashError');
    if (errBox) errBox.style.display = 'none';

    try {
      const [d, allReqs] = await Promise.all([
        Api.request('/api/student/dashboard'),
        Api.request('/api/student/requests')
      ]);
      allStudentRequests = Array.isArray(allReqs) ? allReqs : [];

      // Non-overlapping counts from real backend statuses
      const inProgressStatuses = new Set([
        'SUBMITTED', 'UNDER_REVIEW',
        'AWAITING_FIRST_SIGNATURE', 'AWAITING_SECOND_SIGNATURE', 'AWAITING_FINAL_ISSUANCE'
      ]);
      const inProgressCount = allStudentRequests.filter(r => inProgressStatuses.has(r.status)).length;

      // Inspect details of latest 5 requests to build Action Required count + Recent Updates feed
      const detailCandidates = allStudentRequests.slice(0, 5);
      const details = await Promise.all(
        detailCandidates.map(r => Api.request(`/api/student/requests/${r.id}`).catch(() => null))
      );

      let actionRequiredCount = 0;
      const updates = [];

      details.forEach(det => {
        if (!det) return;
        // Action Required: open request where latest non-system chat message is from ADMIN
        if (!det.readOnly && Array.isArray(det.messages)) {
          const humanMsgs = det.messages.filter(m => !m.systemMessage);
          if (humanMsgs.length && humanMsgs[humanMsgs.length - 1].senderRole === 'ADMIN') {
            actionRequiredCount++;
          }
          humanMsgs.filter(m => m.senderRole === 'ADMIN').forEach(m => {
            updates.push({
              requestId: det.id,
              requestNumber: det.requestNumber,
              tone: 'warning',
              message: formatUpdateMessage('MESSAGE', m, det),
              createdAt: m.createdAt
            });
          });
        }
        // Key timeline events
        if (Array.isArray(det.timeline)) {
          det.timeline.forEach(t => {
            const interesting = [
              'ADMIN_REVIEW_STARTED', 'SIGNING_WORKFLOW_STARTED',
              'FIRST_SIGNATURE_APPROVED', 'SECOND_SIGNATURE_APPROVED',
              'CERTIFICATE_ISSUED', 'FIRST_SIGNATURE_REJECTED',
              'SECOND_SIGNATURE_REJECTED', 'REJECTED_BY_ADMIN'
            ].includes(t.actionName);
            if (!interesting) return;
            let tone = '';
            if (t.actionName === 'CERTIFICATE_ISSUED' || t.actionName.includes('APPROVED')) tone = 'success';
            else if (t.actionName.includes('REJECT')) tone = 'danger';
            updates.push({
              requestId: det.id,
              requestNumber: det.requestNumber,
              tone,
              message: formatUpdateMessage('TIMELINE', t, det),
              createdAt: t.createdAt
            });
          });
        }
      });

      updates.sort((a, b) => new Date(b.createdAt) - new Date(a.createdAt));
      const latestUpdates = updates.slice(0, 5);

      // Update notification bell badge
      const notifBadge = document.getElementById('stuNotifBadge');
      if (notifBadge) {
        const badgeCount = actionRequiredCount > 0 ? actionRequiredCount : 0;
        notifBadge.textContent = badgeCount > 99 ? '99+' : String(badgeCount);
        notifBadge.classList.toggle('hidden', badgeCount === 0);
      }

      // 4 Primary KPI Cards (no double-counting; no separate Approved/Rejected cards)
      const kpis = [
        { label: 'Total Requests', value: allStudentRequests.length, hint: 'All submitted requests', icon: ICONS.fileText, color: 'blue' },
        { label: 'In Progress', value: inProgressCount, hint: 'Review & signature stages', icon: ICONS.clock, color: 'indigo' },
        { label: 'Action Required', value: actionRequiredCount, hint: 'Awaiting your reply', icon: ICONS.alert, color: 'amber' },
        { label: 'Issued Certificates', value: d.issuedCertificates || 0, hint: 'Ready for download', icon: ICONS.award, color: 'green' }
      ];
      document.getElementById('studentKpis').innerHTML = kpis.map(k => `
        <div class="stu-kpi-card">
          <div>
            <div class="stu-kpi-label">${Api.esc(k.label)}</div>
            <div class="stu-kpi-value">${Api.esc(k.value)}</div>
            <div class="stu-kpi-hint">${Api.esc(k.hint)}</div>
          </div>
          <div class="stu-kpi-icon ${k.color}">${k.icon}</div>
        </div>
      `).join('');

      // Progress selector & tracker (defaults to latest active request, else latest request)
      const sel = document.getElementById('stuProgressSelect');
      if (allStudentRequests.length > 0) {
        sel.style.display = allStudentRequests.length > 1 ? 'inline-block' : 'none';
        sel.innerHTML = allStudentRequests.slice(0, 10).map(r =>
          `<option value="${r.id}">${Api.esc(r.requestNumber)} — ${Api.esc(r.certificateTypeName)}</option>`
        ).join('');
        const defaultReq = allStudentRequests.find(r => inProgressStatuses.has(r.status)) || allStudentRequests[0];
        sel.value = String(defaultReq.id);
        renderProgressTracker(defaultReq);
      } else {
        sel.style.display = 'none';
        renderProgressTracker(null);
      }

      // Recent Certificate Requests (latest 5)
      const recent5 = (d.recentRequests && d.recentRequests.length ? d.recentRequests : allStudentRequests).slice(0, 5);
      const tbody = document.getElementById('stuRecentBody');
      if (!recent5.length) {
        tbody.innerHTML = '<tr><td colspan="5" class="empty-state">No requests submitted yet. Visit the Certificate Catalog to get started.</td></tr>';
      } else {
        tbody.innerHTML = recent5.map(r => `
          <tr class="stu-recent-row" onclick="StudentApp.openDetail(${r.id})">
            <td><strong>${Api.esc(r.requestNumber)}</strong></td>
            <td>${Api.esc(r.certificateTypeName)}</td>
            <td>${Api.fmtDate(r.createdAt)}</td>
            <td>${Api.statusBadge(r.status)}</td>
            <td onclick="event.stopPropagation()"><button class="btn btn-outline btn-sm" onclick="StudentApp.openDetail(${r.id})">View Details</button></td>
          </tr>
        `).join('');
      }

      // Recent Updates (latest 5)
      const updatesList = document.getElementById('stuUpdatesList');
      if (!latestUpdates.length) {
        updatesList.innerHTML = '<div class="empty-state" style="padding:20px;">No recent updates yet.</div>';
      } else {
        updatesList.innerHTML = latestUpdates.map(u => `
          <div class="stu-update-item">
            <span class="stu-update-dot ${u.tone}"></span>
            <div class="stu-update-body">
              <div class="stu-update-msg">${Api.esc(u.message)}</div>
              <div class="stu-update-meta">
                <span><strong>${Api.esc(u.requestNumber)}</strong> · ${Api.fmtDate(u.createdAt)}</span>
                <button type="button" class="stu-update-link" onclick="StudentApp.openDetail(${u.requestId})">View Details</button>
              </div>
            </div>
          </div>
        `).join('');
      }
    } catch (err) {
      if (errBox) {
        errBox.textContent = 'Unable to load dashboard: ' + err.message;
        errBox.style.display = 'block';
      }
      Api.toast(err.message, 'error');
    }
  }

  // --- Certificate Catalog (Search & 5 Categories) ---
  const CATALOG_GROUPS = [
    { key: 'ALL', label: 'All' },
    { key: 'Academic', label: 'Academic' },
    { key: 'Student Status', label: 'Student Status' },
    { key: 'Conduct & Transfer', label: 'Conduct & Transfer' },
    { key: 'Administrative', label: 'Administrative' },
    { key: 'Internship', label: 'Internship' }
  ];

  const CODE_TO_GROUP = {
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

  const catState = { search: '', category: 'ALL', bound: false };

  function resolveCatalogGroup(t) {
    return CODE_TO_GROUP[t.code] || t.category || 'Academic';
  }

  function renderCatalogView() {
    const counts = { ALL: catalog.length };
    CATALOG_GROUPS.slice(1).forEach(g => { counts[g.key] = 0; });
    catalog.forEach(t => {
      const grp = resolveCatalogGroup(t);
      counts[grp] = (counts[grp] || 0) + 1;
    });

    const pillsEl = document.getElementById('catPills');
    pillsEl.innerHTML = CATALOG_GROUPS.map(g => `
      <button type="button" class="cat-pill ${catState.category === g.key ? 'active' : ''}" data-cat="${Api.esc(g.key)}">
        <span>${Api.esc(g.label)}</span>
        <span class="cat-pill-count">${counts[g.key] || 0}</span>
      </button>
    `).join('');
    pillsEl.querySelectorAll('[data-cat]').forEach(btn => {
      btn.addEventListener('click', () => {
        catState.category = btn.dataset.cat;
        renderCatalogView();
      });
    });

    const q = catState.search.trim().toLowerCase();
    const filtered = catalog.filter(t => {
      if (catState.category !== 'ALL' && resolveCatalogGroup(t) !== catState.category) return false;
      if (q) {
        const hay = `${t.name || ''} ${t.shortDescription || ''} ${resolveCatalogGroup(t)}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });

    document.getElementById('catResultCount').textContent = `Showing ${filtered.length} of ${catalog.length} certificates`;
    const hasFilter = catState.category !== 'ALL' || q.length > 0;
    document.getElementById('catClearFilters').style.display = hasFilter ? 'inline-flex' : 'none';

    const grid = document.getElementById('stuCatalogGrid');
    if (!filtered.length) {
      grid.innerHTML = `<div class="card empty-state" style="grid-column:1/-1; padding:42px 16px;">No certificates match your search or selected category.</div>`;
      return;
    }

    grid.innerHTML = filtered.map(t => `
      <div class="catalog-card">
        <div>
          <span class="cat-tag">${Api.esc(resolveCatalogGroup(t))}</span>
          <h4>${Api.esc(t.name)}</h4>
          <p>${Api.esc(t.shortDescription)}</p>
        </div>
        <div class="catalog-actions">
          <button class="btn btn-outline btn-sm" onclick="StudentApp.previewTemplate(${t.typeId})">Preview</button>
          <button class="btn btn-primary btn-sm" onclick="StudentApp.openRequestForm(${t.typeId})">Request Certificate</button>
        </div>
      </div>
    `).join('');
  }

  function bindCatalogControls() {
    if (catState.bound) return;
    catState.bound = true;

    const searchEl = document.getElementById('catSearch');
    const clearSearchEl = document.getElementById('catSearchClear');
    searchEl.addEventListener('input', () => {
      catState.search = searchEl.value;
      clearSearchEl.classList.toggle('visible', catState.search.length > 0);
      renderCatalogView();
    });
    clearSearchEl.addEventListener('click', () => {
      searchEl.value = '';
      catState.search = '';
      clearSearchEl.classList.remove('visible');
      renderCatalogView();
    });
    document.getElementById('catClearFilters').addEventListener('click', () => {
      searchEl.value = '';
      catState.search = '';
      catState.category = 'ALL';
      clearSearchEl.classList.remove('visible');
      renderCatalogView();
    });
  }

  async function loadCatalog() {
    bindCatalogControls();
    if (!catalog.length) catalog = await Api.request('/api/student/templates');
    renderCatalogView();
  }

  async function previewTemplate(typeId) {
    try {
      const html = await Api.request('/api/student/templates/preview', {
        method: 'POST',
        body: { certificateTypeId: typeId, fields: {} }
      });
      const t = catalog.find(x => x.typeId === typeId);
      document.getElementById('previewModalTitle').textContent = (t ? t.name : 'Certificate') + ' Preview';
      document.getElementById('globalPreviewFrame').srcdoc = html;
      openModal('previewModal');
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  function openRequestForm(typeId) {
    const t = catalog.find(x => x.typeId === typeId);
    if (!t || !profile) return;
    activeTemplate = t;
    document.getElementById('rfModalTitle').textContent = `Request: ${t.name}`;
    document.getElementById('rfTypeId').value = t.typeId;
    document.getElementById('rfPreviewWrap').style.display = 'none';

    document.getElementById('rfStudentInfo').innerHTML = `
      <div class="detail-item"><div class="lbl">Student Name</div><div class="val">${Api.esc(profile.fullName)}</div></div>
      <div class="detail-item"><div class="lbl">Registration No.</div><div class="val">${Api.esc(profile.registrationNumber)}</div></div>
      <div class="detail-item"><div class="lbl">Course / Department</div><div class="val">${Api.esc(profile.course)} — ${Api.esc(profile.department)}</div></div>
      <div class="detail-item"><div class="lbl">Academic / Admission Year</div><div class="val">${Api.esc(profile.academicYear)} (${Api.esc(profile.admissionYear)})</div></div>
    `;

    let schema = [];
    try { schema = JSON.parse(t.fieldsSchemaJson); } catch (_) {}
    document.getElementById('rfDynamicFields').innerHTML = schema.map(f => {
      const reqAttr = f.required ? 'required' : '';
      const star = f.required ? ' *' : '';
      if (f.type === 'textarea') {
        return `<div class="form-group"><label>${Api.esc(f.label)}${star}</label><textarea name="${Api.esc(f.key)}" placeholder="${Api.esc(f.placeholder || '')}" ${reqAttr}></textarea></div>`;
      }
      if (f.type === 'select') {
        const opts = (f.options || []).map(o => `<option value="${Api.esc(o)}">${Api.esc(o)}</option>`).join('');
        return `<div class="form-group"><label>${Api.esc(f.label)}${star}</label><select name="${Api.esc(f.key)}" ${reqAttr}><option value="">Select...</option>${opts}</select></div>`;
      }
      return `<div class="form-group"><label>${Api.esc(f.label)}${star}</label><input type="${Api.esc(f.type || 'text')}" name="${Api.esc(f.key)}" placeholder="${Api.esc(f.placeholder || '')}" ${reqAttr} step="any"/></div>`;
    }).join('');
    openModal('requestFormModal');
  }

  function collectFormFields() {
    const data = {};
    const form = document.getElementById('submitReqForm');
    new FormData(form).forEach((val, key) => { data[key] = String(val).trim(); });
    return data;
  }

  let stuReqGrid = null, stuRejGrid = null;

  function buildStudentReqGrid(containerId, exportName, emptyMsg) {
    return DataGrid.create(containerId, {
      exportName,
      sheetName: exportName,
      searchPlaceholder: 'Search request #, certificate type, status...',
      defaultPageSize: 10,
      defaultSortKey: 'createdAt',
      defaultSortDir: 'desc',
      emptyMessage: emptyMsg,
      onRowClick: (r) => openDetail(r.id),
      columns: [
        { key: 'requestNumber', label: 'Request #', filter: { type: 'text' }, render: v => `<strong>${Api.esc(v)}</strong>` },
        { key: 'certificateTypeName', label: 'Certificate Type', filter: { type: 'select' } },
        { key: 'createdAt', label: 'Submitted', sortType: 'date', filter: { type: 'date' }, render: v => Api.fmtDate(v) },
        {
          key: 'status', label: 'Status',
          filter: { type: 'select' },
          render: v => Api.statusBadge(v),
          formatExport: v => Api.fmtStatus(v)
        },
        {
          key: '_actions', label: 'Action', sortable: false, exportable: false, searchable: false,
          render: (_, r) => `<button class="btn btn-primary btn-sm" onclick="StudentApp.openDetail(${r.id})">View Details</button>`
        }
      ]
    });
  }

  async function loadRequests() {
    if (!stuReqGrid) stuReqGrid = buildStudentReqGrid('stuRequestsGrid', 'My_Certificate_Requests', 'You have not submitted any certificate requests yet.');
    stuReqGrid.setLoading(true);
    try {
      const list = await Api.request('/api/student/requests');
      stuReqGrid.setData(list);
    } catch (err) {
      stuReqGrid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  async function loadRejected() {
    if (!stuRejGrid) stuRejGrid = buildStudentReqGrid('stuRejectedGrid', 'Rejected_Requests', 'No rejected requests.');
    stuRejGrid.setLoading(true);
    try {
      const list = await Api.request('/api/student/requests');
      stuRejGrid.setData(list.filter(r => r.status.includes('REJECT')));
    } catch (err) {
      stuRejGrid.setData([]);
      Api.toast(err.message, 'error');
    }
  }

  function renderReqRows(tbodyId, rows, emptyMsg) {
    const tbody = document.getElementById(tbodyId);
    if (!rows.length) {
      tbody.innerHTML = `<tr><td colspan="5" class="empty-state">${emptyMsg}</td></tr>`;
      return;
    }
    tbody.innerHTML = rows.map(r => `
      <tr>
        <td><strong>${Api.esc(r.requestNumber)}</strong></td>
        <td>${Api.esc(r.certificateTypeName)}</td>
        <td>${Api.fmtDate(r.createdAt)}</td>
        <td>${Api.statusBadge(r.status)}</td>
        <td><button class="btn btn-primary btn-sm" onclick="StudentApp.openDetail(${r.id})">View Details</button></td>
      </tr>
    `).join('');
  }

  async function openDetail(id) {
    try {
      const r = await Api.request(`/api/student/requests/${id}`);
      document.getElementById('stuReqModalTitle').textContent = `${r.requestNumber} — ${r.certificateTypeName}`;

      const sigProgress = r.signatories.length ? r.signatories.map(s => `
        <div class="detail-item">
          <div class="lbl">Signatory ${s.signatoryOrder}</div>
          <div class="val">${Api.esc(s.signatoryName)} (${Api.esc(s.designation)})</div>
          <div style="margin-top:4px;">${Api.statusBadge(s.decision)} ${s.decidedAt ? `<small>${Api.fmtDate(s.decidedAt)}</small>` : ''}</div>
        </div>
      `).join('') : '<div class="empty-state" style="padding:12px;">Signatories have not been assigned yet.</div>';

      document.getElementById('stuReqModalBody').innerHTML = `
        <div style="display:flex; gap:10px; align-items:center; flex-wrap:wrap; margin-bottom:14px;">
          ${Api.statusBadge(r.status)}
          <button class="btn btn-outline btn-sm" onclick="StudentApp.previewRequest(${r.id})">Preview Certificate</button>
          ${r.issuedCertificate ? `<a class="btn btn-success btn-sm" href="/api/student/certificates/${r.issuedCertificate.id}/download">Download PDF</a>` : ''}
        </div>
        ${r.rejected ? `<div class="alert alert-danger"><strong>Request Rejected</strong> by ${Api.esc(r.rejectedByName)} (${Api.esc(r.rejectedByRole)}) on ${Api.fmtDate(r.rejectedAt)}.<br/><strong>Reason:</strong> ${Api.esc(r.rejectionReason)}<br/><small>This request is permanently read-only. You may submit a new request from the Catalog.</small></div>` : ''}
        ${r.adminComments ? `<div class="alert alert-info"><strong>Administrator Note:</strong> ${Api.esc(r.adminComments)}</div>` : ''}

        <div class="card" style="padding:14px;">
          <h4 style="margin:0 0 10px;">Signature Progress</h4>
          <div class="detail-grid">${sigProgress}</div>
        </div>

        <div class="form-row">
          <div class="card" style="padding:14px;">
            <h4 style="margin:0 0 10px;">Communication History</h4>
            <div class="chat-box">
              ${r.messages.length ? r.messages.map(m => `
                <div class="chat-msg ${m.systemMessage ? 'system' : (m.senderRole === 'ADMIN' ? 'admin' : 'student')}">
                  <div class="chat-meta">${Api.esc(m.senderName)} (${Api.esc(m.senderRole)}) • ${Api.fmtDate(m.createdAt)}</div>
                  <div>${Api.esc(m.messageBody)}</div>
                </div>
              `).join('') : '<div class="empty-state" style="padding:14px;">No messages yet.</div>'}
            </div>
            ${!r.readOnly ? `
              <div style="display:flex; gap:8px;">
                <input id="stuChatInput" placeholder="Reply to administrator..."/>
                <button class="btn btn-primary btn-sm" onclick="StudentApp.sendChat(${r.id})">Send</button>
              </div>` : '<small style="color:var(--danger);">Rejected requests are read-only. Replies are disabled.</small>'}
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
      document.getElementById('stuReqModalFooter').innerHTML =
        `<button class="btn btn-outline" onclick="StudentApp.closeModal('stuReqDetailModal')">Close</button>`;
      openModal('stuReqDetailModal');
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function sendChat(id) {
    const input = document.getElementById('stuChatInput');
    const msg = input.value.trim();
    if (!msg) return;
    try {
      await Api.request(`/api/student/requests/${id}/messages`, { method: 'POST', body: { message: msg } });
      input.value = '';
      openDetail(id);
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  async function previewRequest(id) {
    try {
      const html = await Api.request(`/api/student/requests/${id}/preview`);
      document.getElementById('previewModalTitle').textContent = 'Certificate Preview';
      document.getElementById('globalPreviewFrame').srcdoc = html;
      openModal('previewModal');
    } catch (err) { Api.toast(err.message, 'error'); }
  }

  // --- Issued Certificates Gallery (Search, Filter, Sort, Pagination, Export, Skeleton) ---
  const icState = {
    raw: [],
    filtered: [],
    search: '',
    fromDate: '',
    toDate: '',
    status: '',
    sortKey: 'issuedAt',
    sortDir: 'desc',
    page: 1,
    pageSize: 10,
    bound: false
  };

  function showIssuedSkeletons() {
    const grid = document.getElementById('stuIssuedGrid');
    grid.innerHTML = Array.from({ length: 6 }, () => `
      <div class="issued-cert-card" style="pointer-events:none;">
        <div class="ic-top"><div class="ic-skel" style="width:120px;height:22px;"></div><div class="ic-skel" style="width:62px;height:20px;"></div></div>
        <div class="ic-skel" style="width:78%;height:18px;margin-bottom:10px;"></div>
        <div class="ic-skel" style="width:65%;height:12px;margin-bottom:6px;"></div>
        <div class="ic-skel" style="width:82%;height:12px;margin-bottom:14px;"></div>
        <div class="ic-qr-wrap"><div class="ic-skel" style="width:104px;height:104px;"></div></div>
        <div class="ic-actions"><div class="ic-skel" style="height:30px;"></div><div class="ic-skel" style="height:30px;"></div><div class="ic-skel" style="height:30px;"></div></div>
      </div>
    `).join('');
  }

  function applyIssuedFiltersAndRender() {
    const q = icState.search.trim().toLowerCase();
    let rows = icState.raw.filter(c => {
      if (q) {
        const hay = `${c.certificateNumber || ''} ${c.certificateTypeName || ''} ${c.studentName || ''} ${c.registrationNumber || ''}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      if (icState.status && String(c.status || '').toUpperCase() !== icState.status) return false;
      if (icState.fromDate || icState.toDate) {
        const dt = new Date(c.issuedAt);
        if (isNaN(dt.getTime())) return false;
        if (icState.fromDate && dt < new Date(icState.fromDate + 'T00:00:00')) return false;
        if (icState.toDate && dt > new Date(icState.toDate + 'T23:59:59.999')) return false;
      }
      return true;
    });

    const mult = icState.sortDir === 'desc' ? -1 : 1;
    rows = [...rows].sort((a, b) => {
      if (icState.sortKey === 'issuedAt') {
        return (new Date(a.issuedAt).getTime() - new Date(b.issuedAt).getTime()) * mult;
      }
      return String(a[icState.sortKey] || '').localeCompare(String(b[icState.sortKey] || ''), undefined, { numeric: true, sensitivity: 'base' }) * mult;
    });

    icState.filtered = rows;

    const filterCount = (icState.fromDate || icState.toDate ? 1 : 0) + (icState.status ? 1 : 0);
    const badge = document.getElementById('icFilterCount');
    const clearBtn = document.getElementById('icClearFilters');
    if (badge) { badge.textContent = filterCount; badge.style.display = filterCount ? 'inline-flex' : 'none'; }
    if (clearBtn) clearBtn.style.display = filterCount ? 'inline-flex' : 'none';

    const grid = document.getElementById('stuIssuedGrid');
    const total = rows.length;
    const totalPages = Math.max(1, Math.ceil(total / icState.pageSize));
    if (icState.page > totalPages) icState.page = totalPages;

    if (!icState.raw.length) {
      grid.innerHTML = '<div class="empty-state" style="grid-column:1/-1; padding:42px 16px;">No certificates have been issued to you yet. Once your request receives both signatures and is issued, it will appear here.</div>';
    } else if (!total) {
      grid.innerHTML = '<div class="empty-state" style="grid-column:1/-1; padding:42px 16px;">No issued certificates match your current search or filter criteria.</div>';
    } else {
      const start = (icState.page - 1) * icState.pageSize;
      const slice = rows.slice(start, start + icState.pageSize);
      grid.innerHTML = slice.map(c => `
        <article class="issued-cert-card">
          <div class="ic-top">
            <span class="ic-number" title="${Api.esc(c.certificateNumber)}">${Api.esc(c.certificateNumber)}</span>
            ${Api.statusBadge(c.status)}
          </div>
          <h4 class="ic-title" title="${Api.esc(c.certificateTypeName)}">${Api.esc(c.certificateTypeName)}</h4>
          <div class="ic-meta">
            <div class="ic-meta-row" title="Issued on ${Api.esc(Api.fmtDate(c.issuedAt))}"><strong>Issued:</strong> ${Api.esc(Api.fmtDate(c.issuedAt))}</div>
            <div class="ic-meta-row" title="Signatories: ${Api.esc(c.firstSignatoryName)} &amp; ${Api.esc(c.secondSignatoryName)}"><strong>Signatories:</strong> ${Api.esc(c.firstSignatoryName)} &amp; ${Api.esc(c.secondSignatoryName)}</div>
          </div>
          <div class="ic-qr-wrap">
            ${c.qrDataUri ? `<img src="${c.qrDataUri}" alt="QR Code for ${Api.esc(c.certificateNumber)}" loading="lazy"/>` : `<div class="ic-qr-placeholder">No QR</div>`}
          </div>
          <div class="ic-actions">
            <button type="button" class="btn btn-outline btn-sm" onclick="StudentApp.previewRequest(${c.requestId})">Preview</button>
            <a class="btn btn-success btn-sm" href="/api/student/certificates/${c.id}/download">Download PDF</a>
            <a class="btn btn-outline btn-sm" href="${Api.esc(c.verificationUrl)}" target="_blank">Verify</a>
          </div>
        </article>
      `).join('');
    }

    // Footer range & pager
    const infoEl = document.getElementById('icInfo');
    if (total === 0) infoEl.textContent = 'Showing 0–0 of 0 certificates';
    else {
      const start = (icState.page - 1) * icState.pageSize;
      infoEl.textContent = `Showing ${start + 1}–${Math.min(start + icState.pageSize, total)} of ${total} certificates`;
    }

    const pager = document.getElementById('icPager');
    const pages = (() => {
      if (totalPages <= 7) return Array.from({ length: totalPages }, (_, i) => i + 1);
      const arr = [1];
      if (icState.page > 3) arr.push('…');
      for (let i = Math.max(2, icState.page - 1); i <= Math.min(totalPages - 1, icState.page + 1); i++) arr.push(i);
      if (icState.page < totalPages - 2) arr.push('…');
      arr.push(totalPages);
      return arr;
    })();
    pager.innerHTML = `
      <button type="button" class="dg-page-btn" data-icpg="1" ${icState.page <= 1 ? 'disabled' : ''} title="First page">&laquo;</button>
      <button type="button" class="dg-page-btn" data-icpg="${icState.page - 1}" ${icState.page <= 1 ? 'disabled' : ''} title="Previous page">&lsaquo;</button>
      ${pages.map(p => p === '…'
        ? `<span class="dg-page-ellipsis">&hellip;</span>`
        : `<button type="button" class="dg-page-btn ${p === icState.page ? 'active' : ''}" data-icpg="${p}">${p}</button>`
      ).join('')}
      <button type="button" class="dg-page-btn" data-icpg="${icState.page + 1}" ${icState.page >= totalPages ? 'disabled' : ''} title="Next page">&rsaquo;</button>
      <button type="button" class="dg-page-btn" data-icpg="${totalPages}" ${icState.page >= totalPages ? 'disabled' : ''} title="Last page">&raquo;</button>
    `;
    pager.querySelectorAll('[data-icpg]').forEach(btn => {
      btn.addEventListener('click', () => {
        const target = Number(btn.dataset.icpg);
        if (target >= 1 && target <= totalPages && target !== icState.page) {
          icState.page = target;
          applyIssuedFiltersAndRender();
        }
      });
    });
  }

  function exportIssued(fmt) {
    if (!icState.filtered.length) { Api.toast('No matching certificates to export.', 'error'); return; }
    try {
      const headers = ['Certificate Number', 'Certificate Type', 'Student Name', 'Registration No.', 'Issue Date', 'Status', 'First Signatory', 'Second Signatory', 'Verification URL'];
      const rows = icState.filtered.map(c => [
        c.certificateNumber || '',
        c.certificateTypeName || '',
        c.studentName || '',
        c.registrationNumber || '',
        DataGrid.fmtDateExport(c.issuedAt),
        c.status || '',
        `${c.firstSignatoryName || ''}${c.firstSignatoryDesignation ? ' (' + c.firstSignatoryDesignation + ')' : ''}`,
        `${c.secondSignatoryName || ''}${c.secondSignatoryDesignation ? ' (' + c.secondSignatoryDesignation + ')' : ''}`,
        c.verificationUrl || ''
      ]);
      const filename = `Issued_Certificates_${DataGrid.todayIso()}.${fmt}`;
      if (fmt === 'csv') DataGrid.exportCsv(headers, rows, filename);
      else DataGrid.exportXlsx(headers, rows, 'Issued Certificates', filename);
      Api.toast(`Exported ${rows.length} certificate${rows.length === 1 ? '' : 's'} to ${filename}`, 'success');
    } catch (err) {
      Api.toast('Export failed: ' + err.message, 'error');
    }
  }

  function bindIssuedControls() {
    if (icState.bound) return;
    icState.bound = true;

    const searchEl = document.getElementById('icSearch');
    const clearSearchEl = document.getElementById('icSearchClear');
    searchEl.addEventListener('input', () => {
      icState.search = searchEl.value;
      clearSearchEl.classList.toggle('visible', icState.search.length > 0);
      icState.page = 1;
      applyIssuedFiltersAndRender();
    });
    clearSearchEl.addEventListener('click', () => {
      searchEl.value = '';
      icState.search = '';
      clearSearchEl.classList.remove('visible');
      icState.page = 1;
      applyIssuedFiltersAndRender();
    });

    const panel = document.getElementById('icFilterPanel');
    document.getElementById('icFilterToggle').addEventListener('click', () => panel.classList.toggle('open'));
    document.getElementById('icPanelApply').addEventListener('click', () => {
      icState.fromDate = document.getElementById('icFromDate').value;
      icState.toDate = document.getElementById('icToDate').value;
      icState.status = document.getElementById('icStatusFilter').value;
      icState.page = 1;
      applyIssuedFiltersAndRender();
    });
    const resetFilters = () => {
      document.getElementById('icFromDate').value = '';
      document.getElementById('icToDate').value = '';
      document.getElementById('icStatusFilter').value = '';
      icState.fromDate = ''; icState.toDate = ''; icState.status = '';
      icState.page = 1;
      applyIssuedFiltersAndRender();
    };
    document.getElementById('icPanelReset').addEventListener('click', resetFilters);
    document.getElementById('icClearFilters').addEventListener('click', resetFilters);

    document.getElementById('icSortSelect').addEventListener('change', (e) => {
      const [k, d] = e.target.value.split(':');
      icState.sortKey = k; icState.sortDir = d;
      icState.page = 1;
      applyIssuedFiltersAndRender();
    });

    document.getElementById('icPageSize').addEventListener('change', (e) => {
      icState.pageSize = Number(e.target.value) || 10;
      icState.page = 1;
      applyIssuedFiltersAndRender();
    });
  }

  async function loadIssued() {
    bindIssuedControls();
    const errBox = document.getElementById('icErrorBox');
    if (errBox) errBox.style.display = 'none';
    showIssuedSkeletons();
    try {
      const list = await Api.request('/api/student/certificates');
      icState.raw = Array.isArray(list) ? list : [];
      applyIssuedFiltersAndRender();
    } catch (err) {
      icState.raw = [];
      applyIssuedFiltersAndRender();
      if (errBox) { errBox.textContent = 'Failed to load issued certificates: ' + err.message; errBox.style.display = 'block'; }
      Api.toast(err.message, 'error');
    }
  }

  async function loadProfile() {
    profile = await Api.request('/api/student/profile');
    document.getElementById('studentName').textContent = profile.fullName;
    document.getElementById('studentEmail').textContent = profile.email;
    document.getElementById('pfRegNo').value = profile.registrationNumber;
    document.getElementById('pfEmail').value = profile.email;
    document.getElementById('pfName').value = profile.fullName;
    document.getElementById('pfMobile').value = profile.mobileNumber || '';
    document.getElementById('pfDept').value = profile.department;
    document.getElementById('pfCourse').value = profile.course;
    document.getElementById('pfYear').value = profile.academicYear;
    document.getElementById('pfAdmYear').value = profile.admissionYear;
  }

  async function init() {
    try {
      const me = await Api.request('/api/auth/me');
      if (me.role !== 'STUDENT') { window.location.href = '/login?denied=true'; return; }
      await loadProfile();
    } catch (_) { window.location.href = '/login'; return; }

    Api.request('/api/auth/config').then(c => {
      if (c.collegeShortName) document.getElementById('sidebarCollege').textContent = c.collegeShortName + ' Certificates';
    }).catch(() => {});

    const dateEl = document.getElementById('stuHeaderDate');
    if (dateEl) {
      dateEl.textContent = new Date().toLocaleDateString(undefined, {
        weekday: 'short', year: 'numeric', month: 'short', day: 'numeric'
      });
    }
    if (profile && profile.fullName) {
      const subEl = document.getElementById('pageSubtitle');
      if (subEl) subEl.textContent = `Welcome back, ${profile.fullName}! Track your certificate requests and downloads.`;
    }

    document.querySelectorAll('.nav-item').forEach(b => b.addEventListener('click', () => switchView(b.dataset.view)));
    const overlay = document.getElementById('sidebarOverlay');
    document.getElementById('menuToggle').addEventListener('click', () => {
      document.getElementById('sidebar').classList.toggle('open');
      if (overlay) overlay.classList.toggle('open');
    });
    if (overlay) overlay.addEventListener('click', closeSidebar);

    const notifBtn = document.getElementById('stuNotifBtn');
    if (notifBtn) {
      notifBtn.addEventListener('click', () => {
        const card = document.getElementById('stuUpdatesCard');
        if (document.getElementById('view-dashboard').classList.contains('active') && card) {
          card.scrollIntoView({ behavior: 'smooth', block: 'center' });
        } else {
          switchView('dashboard');
        }
      });
    }

    const progSel = document.getElementById('stuProgressSelect');
    if (progSel) {
      progSel.addEventListener('change', () => {
        const chosen = allStudentRequests.find(r => String(r.id) === progSel.value);
        if (chosen) renderProgressTracker(chosen);
      });
    }
    document.getElementById('logoutBtn').addEventListener('click', async () => {
      await Api.request('/api/auth/logout', { method: 'POST' });
      window.location.href = '/login';
    });

    document.getElementById('rfPreviewBtn').addEventListener('click', async () => {
      try {
        const html = await Api.request('/api/student/templates/preview', {
          method: 'POST',
          body: { certificateTypeId: Number(document.getElementById('rfTypeId').value), fields: collectFormFields() }
        });
        document.getElementById('rfPreviewFrame').srcdoc = html;
        document.getElementById('rfPreviewWrap').style.display = 'block';
      } catch (err) { Api.toast(err.message, 'error'); }
    });

    document.getElementById('rfSubmitBtn').addEventListener('click', async () => {
      const form = document.getElementById('submitReqForm');
      if (!form.reportValidity()) return;
      const btn = document.getElementById('rfSubmitBtn');
      btn.disabled = true;
      try {
        const res = await Api.request('/api/student/requests', {
          method: 'POST',
          body: { certificateTypeId: Number(document.getElementById('rfTypeId').value), fields: collectFormFields() }
        });
        Api.toast(`Request ${res.requestNumber} submitted successfully!`, 'success');
        closeModal('requestFormModal');
        switchView('requests');
      } catch (err) { Api.toast(err.message, 'error'); }
      finally { btn.disabled = false; }
    });

    document.getElementById('profileForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await Api.request('/api/student/profile', {
          method: 'PUT',
          body: { fullName: document.getElementById('pfName').value.trim(), mobileNumber: document.getElementById('pfMobile').value.trim() }
        });
        await loadProfile();
        Api.toast('Profile updated successfully.', 'success');
      } catch (err) { Api.toast(err.message, 'error'); }
    });

    document.getElementById('changePwdForm').addEventListener('submit', async (e) => {
      e.preventDefault();
      try {
        await Api.request('/api/auth/change-password', {
          method: 'POST',
          body: { currentPassword: document.getElementById('cpCurrent').value, newPassword: document.getElementById('cpNew').value }
        });
        document.getElementById('changePwdForm').reset();
        Api.toast('Password changed successfully.', 'success');
      } catch (err) { Api.toast(err.message, 'error'); }
    });

    loadDashboard();
  }

  init();
  return { switchView, closeModal, previewTemplate, openRequestForm, openDetail, previewRequest, sendChat };
})();
