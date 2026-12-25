(() => {
  const token = new URLSearchParams(window.location.search).get('token');
  const loadingBox = document.getElementById('loadingBox');
  const invalidBox = document.getElementById('invalidBox');
  const doneBox = document.getElementById('doneBox');
  const workspace = document.getElementById('signingWorkspace');

  let canvas, ctx, drawing = false, hasInk = false;
  let activeMethod = 'draw'; // 'draw' | 'upload'
  let uploadedPngDataUrl = null;
  const MAX_UPLOAD_BYTES = 2 * 1024 * 1024; // 2 MB

  function updateSignaturePreview() {
    const box = document.getElementById('sigPreviewBox');
    const img = document.getElementById('sigPreviewImg');
    const src = activeMethod === 'draw'
      ? (hasInk && canvas ? canvas.toDataURL('image/png') : null)
      : uploadedPngDataUrl;

    if (src) {
      img.src = src;
      box.style.display = 'block';
    } else {
      img.removeAttribute('src');
      box.style.display = 'none';
    }
  }

  function switchMethod(method) {
    activeMethod = method;
    const isDraw = method === 'draw';
    document.getElementById('tabDrawBtn').classList.toggle('active', isDraw);
    document.getElementById('tabDrawBtn').setAttribute('aria-selected', String(isDraw));
    document.getElementById('tabUploadBtn').classList.toggle('active', !isDraw);
    document.getElementById('tabUploadBtn').setAttribute('aria-selected', String(!isDraw));
    document.getElementById('drawPanel').style.display = isDraw ? 'block' : 'none';
    document.getElementById('uploadPanel').style.display = isDraw ? 'none' : 'block';
    updateSignaturePreview();
  }

  function showUploadError(msg) {
    const box = document.getElementById('uploadErrorBox');
    box.textContent = msg;
    box.style.display = 'block';
  }

  function clearUpload() {
    uploadedPngDataUrl = null;
    document.getElementById('sigFileInput').value = '';
    document.getElementById('uploadActionsRow').style.display = 'none';
    document.getElementById('uploadErrorBox').style.display = 'none';
    updateSignaturePreview();
  }

  function handleUploadedFile(file) {
    const errBox = document.getElementById('uploadErrorBox');
    errBox.style.display = 'none';
    if (!file) return;

    const isPngName = /\.png$/i.test(file.name || '');
    const isPngMime = !file.type || file.type === 'image/png';
    if (!isPngName && file.type !== 'image/png') {
      clearUpload();
      showUploadError('Unsupported file format. Please upload a valid PNG (.png) image.');
      return;
    }
    if (!isPngMime) {
      clearUpload();
      showUploadError('Only PNG images (image/png) are accepted.');
      return;
    }
    if (file.size < 50 || file.size > MAX_UPLOAD_BYTES) {
      clearUpload();
      showUploadError('File size must be between 50 bytes and 2 MB.');
      return;
    }

    // Verify 8-byte PNG magic header before reading data URL
    const headerReader = new FileReader();
    headerReader.onload = () => {
      const bytes = new Uint8Array(headerReader.result);
      const magic = [0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A];
      const validMagic = bytes.length >= 8 && magic.every((b, idx) => bytes[idx] === b);
      if (!validMagic) {
        clearUpload();
        showUploadError('The selected file is not a valid PNG image.');
        return;
      }

      const dataReader = new FileReader();
      dataReader.onload = () => {
        const dataUrl = String(dataReader.result || '');
        const probe = new Image();
        probe.onload = () => {
          if (probe.width < 10 || probe.height < 10) {
            clearUpload();
            showUploadError('Signature image is too small. Please upload a clearer PNG.');
            return;
          }
          uploadedPngDataUrl = dataUrl;
          document.getElementById('uploadFileName').textContent = `${file.name} (${Math.round(file.size / 1024)} KB · ${probe.width}×${probe.height}px)`;
          document.getElementById('uploadActionsRow').style.display = 'flex';
          updateSignaturePreview();
        };
        probe.onerror = () => {
          clearUpload();
          showUploadError('Unable to render the uploaded PNG image.');
        };
        probe.src = dataUrl;
      };
      dataReader.readAsDataURL(file);
    };
    headerReader.readAsArrayBuffer(file.slice(0, 8));
  }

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
    const end = () => {
      if (drawing) {
        drawing = false;
        updateSignaturePreview();
      }
    };

    canvas.addEventListener('mousedown', start);
    canvas.addEventListener('mousemove', move);
    window.addEventListener('mouseup', end);
    canvas.addEventListener('touchstart', start, { passive: false });
    canvas.addEventListener('touchmove', move, { passive: false });
    window.addEventListener('touchend', end);

    document.getElementById('clearSigBtn').addEventListener('click', () => {
      ctx.clearRect(0, 0, canvas.width, canvas.height);
      hasInk = false;
      updateSignaturePreview();
    });

    document.getElementById('tabDrawBtn').addEventListener('click', () => switchMethod('draw'));
    document.getElementById('tabUploadBtn').addEventListener('click', () => switchMethod('upload'));

    const dropZone = document.getElementById('uploadDropZone');
    const fileInput = document.getElementById('sigFileInput');
    dropZone.addEventListener('click', () => fileInput.click());
    dropZone.addEventListener('keydown', (e) => {
      if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); fileInput.click(); }
    });
    dropZone.addEventListener('dragover', (e) => { e.preventDefault(); dropZone.classList.add('dragover'); });
    dropZone.addEventListener('dragleave', () => dropZone.classList.remove('dragover'));
    dropZone.addEventListener('drop', (e) => {
      e.preventDefault();
      dropZone.classList.remove('dragover');
      if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files[0]) {
        handleUploadedFile(e.dataTransfer.files[0]);
      }
    });
    fileInput.addEventListener('change', () => {
      if (fileInput.files && fileInput.files[0]) handleUploadedFile(fileInput.files[0]);
    });
    document.getElementById('replaceSigBtn').addEventListener('click', () => fileInput.click());
    document.getElementById('removeSigBtn').addEventListener('click', clearUpload);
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
    const signatureDataUrl = activeMethod === 'draw'
      ? (hasInk ? canvas.toDataURL('image/png') : null)
      : uploadedPngDataUrl;

    if (!signatureDataUrl) {
      Api.toast(
        activeMethod === 'draw'
          ? 'Please draw your signature before approving.'
          : 'Please upload a valid PNG signature image before approving.',
        'error'
      );
      return;
    }
    if (!confirm('Are you sure you want to approve and permanently attach your signature?')) return;

    const btn = document.getElementById('approveBtn');
    btn.disabled = true;
    try {
      const res = await Api.request(`/api/signing/${encodeURIComponent(token)}/approve`, {
        method: 'POST',
        body: {
          signatureImageBase64: signatureDataUrl,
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
