(() => {
  Api.request('/api/auth/config').then(cfg => {
    if (cfg.collegeName) document.getElementById('vCollegeName').textContent = cfg.collegeName;
  }).catch(() => {});

  async function runVerify(code) {
    const clean = (code || '').trim().toUpperCase();
    if (!clean) return;
    document.getElementById('certCodeInput').value = clean;
    const btn = document.getElementById('verifyBtn');
    btn.disabled = true;
    btn.textContent = 'Verifying...';

    try {
      const res = await Api.request(`/api/public/verify/${encodeURIComponent(clean)}`);
      const card = document.getElementById('verifyResultCard');
      const banner = document.getElementById('verifyBanner');
      const details = document.getElementById('verifyDetails');

      card.style.display = 'block';
      document.getElementById('verifyStatusHeading').textContent = res.verificationStatus;
      document.getElementById('verifyMessage').textContent = res.message || '';

      if (res.verificationStatus === 'VALID') {
        banner.className = 'verify-banner valid';
      } else if (res.verificationStatus === 'REVOKED') {
        banner.className = 'verify-banner revoked';
      } else {
        banner.className = 'verify-banner invalid';
      }

      if (res.certificateNumber) {
        details.innerHTML = `
          <div class="detail-item"><div class="lbl">Certificate Number</div><div class="val">${Api.esc(res.certificateNumber)}</div></div>
          <div class="detail-item"><div class="lbl">Certificate Type</div><div class="val">${Api.esc(res.certificateType)}</div></div>
          <div class="detail-item"><div class="lbl">Student Name</div><div class="val">${Api.esc(res.studentName)}</div></div>
          <div class="detail-item"><div class="lbl">Registration Number</div><div class="val">${Api.esc(res.registrationNumber)}</div></div>
          <div class="detail-item"><div class="lbl">Course</div><div class="val">${Api.esc(res.course)}</div></div>
          <div class="detail-item"><div class="lbl">Department</div><div class="val">${Api.esc(res.department)}</div></div>
          <div class="detail-item"><div class="lbl">College</div><div class="val">${Api.esc(res.collegeName)}</div></div>
          <div class="detail-item"><div class="lbl">Issue Date</div><div class="val">${Api.fmtDate(res.issueDate)}</div></div>
          <div class="detail-item"><div class="lbl">First Signatory</div><div class="val">${Api.esc(res.firstSignatoryName)} (${Api.esc(res.firstSignatoryDesignation)})</div></div>
          <div class="detail-item"><div class="lbl">Second Signatory</div><div class="val">${Api.esc(res.secondSignatoryName)} (${Api.esc(res.secondSignatoryDesignation)})</div></div>
          ${res.revokedAt ? `<div class="detail-item" style="grid-column:1/-1; border-color:var(--danger);"><div class="lbl">Revoked On</div><div class="val" style="color:var(--danger);">${Api.fmtDate(res.revokedAt)}</div></div>` : ''}
        `;
      } else {
        details.innerHTML = '';
      }
    } catch (err) {
      Api.toast(err.message, 'error');
    } finally {
      btn.disabled = false;
      btn.textContent = 'Verify Certificate';
    }
  }

  document.getElementById('verifyForm').addEventListener('submit', (e) => {
    e.preventDefault();
    runVerify(document.getElementById('certCodeInput').value);
  });

  const codeParam = new URLSearchParams(window.location.search).get('code');
  if (codeParam) runVerify(codeParam);
})();
