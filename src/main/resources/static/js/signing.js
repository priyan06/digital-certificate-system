(() => {
  const token = new URLSearchParams(window.location.search).get('token');
  const loadingBox = document.getElementById('loadingBox');
  const invalidBox = document.getElementById('invalidBox');
  const doneBox = document.getElementById('doneBox');
  const workspace = document.getElementById('signingWorkspace');

  let canvas, ctx, drawing = false, hasInk = false;

  function showInvalid(reason) {
    loadingBox.style.display = 'none';
    workspace.style.display = 'none';
    invalidBox.style.display = 'block';
    document.getElementById('invalidReason').textContent = reason;
  }

  function showDone(heading, message, ok) {
    workspace.style.display = 'none';
    doneBox.style.display = 'block';
    const banner = document.getElementById('doneBanner');
    banner.className = 'verify-banner ' + (ok ? 'valid' : 'revoked');
    document.getElementById('doneHeading').textContent = heading;
    document.getElementById('doneMessage').textContent = message;
  }

  function initPad() {
    canvas = document.getElementById('signatureCanvas');
    ctx = canvas.getContext('2d');
    ctx.strokeStyle = '#0f2547';
    ctx.lineWidth = 2.4;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';

    const getPos = (e) => {
      const rect = canvas.getBoundingClientRect();
      const clientX = e.touches ? e.touches[0].clientX : e.clientX;
      const clientY = e.touches ? e.touches[0].clientY : e.clientY;
      return {
        x: (clientX - rect.left) * (canvas.width / rect.width),
        y: (clientY - rect.top) * (canvas.height / rect.height)
      };
    };

    const start = (e) => {
      e.preventDefault();
      drawing = true;
      const p = getPos(e);
      ctx.beginPath();
      ctx.moveTo(p.x, p.y);
    };
    const move = (e) => {
      if (!drawing) return;
      e.preventDefault();
      const p = getPos(e);
      ctx.lineTo(p.x, p.y);
      ctx.stroke();
      hasInk = true;
    };
    const end = () => { drawing = false; };

    canvas.addEventListener('mousedown', start);
    canvas.addEventListener('mousemove', move);
    window.addEventListener('mouseup', end);
    canvas.addEventListener('touchstart', start, { passive: false });
    canvas.addEventListener('touchmove', move, { passive: false });
    window.addEventListener('touchend', end);

    document.getElementById('clearSigBtn').addEventListener('click', () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      hasInk = false;
    });
  }

  async function init() {
    if (!token) {
      showInvalid('Missing signing token. Please open the exact link sent to your email.');
      return;
    }
    try {
      await Api.ensureCsrf();
      const data = await Api.request(`/api/signing/${encodeURIComponent(token)}`);
      if (data.collegeName) document.getElementById('signCollegeName').textContent = data.collegeName;
      if (data.collegeAddress) document.getElementById('signCollegeAddress').textContent = data.collegeAddress;

      if (!data.valid) {
        showInvalid(data.invalidReason || 'This signing link is invalid or expired.');
        return;
      }

      document.getElementById('signOrderBadge').textContent = `Signatory ${data.signatoryOrder} of 2`;
      document.getElementById('signExpiresAt').textContent = Api.fmtDate(data.expiresAt);
      document.getElementById('signDetailsGrid').innerHTML = `
        <div class="detail-item"><div class="lbl">Request Number</div><div class="val">${Api.esc(data.requestNumber)}</div></div>
        <div class="detail-item"><div class="lbl">Certificate Type</div><div class="val">${Api.esc(data.certificateTypeName)}</div></div>
        <div class="detail-item"><div class="lbl">Student Name</div><div class="val">${Api.esc(data.studentName)}</div></div>
        <div class="detail-item"><div class="lbl">Registration No.</div><div class="val">${Api.esc(data.registrationNumber)}</div></div>
        <div class="detail-item"><div class="lbl">Course / Department</div><div class="val">${Api.esc(data.course)} — ${Api.esc(data.department)}</div></div>
        <div class="detail-item"><div class="lbl">Your Signatory Identity</div><div class="val">${Api.esc(data.signatoryName)} (${Api.esc(data.designation)})</div></div>
      `;

      const frame = document.getElementById('signPreviewFrame');
      frame.srcdoc = data.certificatePreviewHtml;

      loadingBox.style.display = 'none';
      workspace.style.display = 'block';
      initPad();
    } catch (err) {
      showInvalid(err.message);
    }
  }

  document.getElementById('approveBtn').addEventListener('click', async () => {
    if (!hasInk) {
      Api.toast('Please draw your signature before approving.', 'error');
      return;
    }
    if (!confirm('Are you sure you want to approve and permanently attach your signature?')) return;

    const btn = document.getElementById('approveBtn');
    btn.disabled = true;
    try {
      const res = await Api.request(`/api/signing/${encodeURIComponent(token)}/approve`, {
        method: 'POST',
        body: {
          signatureImageBase64: canvas.toDataURL('image/png'),
          comments: document.getElementById('signComments').value.trim()
        }
      });
      showDone('Signature Approved & Recorded', res.message, true);
    } catch (err) {
      Api.toast(err.message, 'error');
      btn.disabled = false;
    }
  });

  document.getElementById('openRejectBtn').addEventListener('click', () => {
    document.getElementById('rejectPanel').style.display = 'block';
  });
  document.getElementById('cancelRejectBtn').addEventListener('click', () => {
    document.getElementById('rejectPanel').style.display = 'none';
  });
  document.getElementById('confirmRejectBtn').addEventListener('click', async () => {
    const reason = document.getElementById('rejectReason').value.trim();
    if (!reason) {
      Api.toast('Rejection reason is mandatory.', 'error');
      return;
    }
    if (!confirm('Confirm rejection? This will immediately terminate the workflow.')) return;

    try {
      const res = await Api.request(`/api/signing/${encodeURIComponent(token)}/reject`, {
        method: 'POST',
        body: { reason }
      });
      showDone('Certificate Rejected', res.message, false);
    } catch (err) {
      Api.toast(err.message, 'error');
    }
  });

  init();
})();
