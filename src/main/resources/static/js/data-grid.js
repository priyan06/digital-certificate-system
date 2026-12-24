/**
 * Reusable DataGrid component for SXIT Certificates (Admin & Student modules).
 * Features:
 *  - Pagination (default 10; options: 10, 25, 50, 100; First/Prev/Pages/Next/Last; "Showing X–Y of Z records")
 *  - Column filtering (text: contains/startsWith/equals, date range, select dropdown, number: eq/gt/lt)
 *  - Global search with clear button
 *  - Ascending / Descending / Clear sorting with visual indicators
 *  - Export dropdown: Excel (.xlsx, pure-JS OOXML ZIP with zero CDN deps) & CSV (.csv, RFC-4180 UTF-8 BOM)
 *  - Exports ALL filtered & sorted records across all pages
 */
const DataGrid = (() => {
  const DEFAULT_PAGE_SIZES = [10, 25, 50, 100];

  function esc(v) {
    return String(v ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function xmlEsc(v) {
    return String(v ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&apos;')
      .replace(/[\x00-\x08\x0B\x0C\x0E-\x1F]/g, '');
  }

  function fmtDateExport(val) {
    if (!val) return '';
    const d = new Date(val);
    if (isNaN(d.getTime())) return String(val);
    return d.toLocaleString('en-IN', {
      year: 'numeric', month: '2-digit', day: '2-digit',
      hour: '2-digit', minute: '2-digit'
    });
  }

  function todayIso() {
    const d = new Date();
    const m = String(d.getMonth() + 1).padStart(2, '0');
    const day = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${m}-${day}`;
  }

  // --- Minimal pure-JS CRC32 & uncompressed ZIP builder for standards-compliant .xlsx ---
  const CRC_TABLE = (() => {
    const t = new Uint32Array(256);
    for (let i = 0; i < 256; i++) {
      let c = i;
      for (let k = 0; k < 8; k++) c = (c & 1) ? (0xEDB88320 ^ (c >>> 1)) : (c >>> 1);
      t[i] = c >>> 0;
    }
    return t;
  })();

  function crc32(bytes) {
    let crc = 0xFFFFFFFF;
    for (let i = 0; i < bytes.length; i++) {
      crc = CRC_TABLE[(crc ^ bytes[i]) & 0xFF] ^ (crc >>> 8);
    }
    return (crc ^ 0xFFFFFFFF) >>> 0;
  }

  function buildZipBlob(files) {
    const enc = new TextEncoder();
    const localParts = [];
    const centralParts = [];
    let offset = 0;

    for (const file of files) {
      const nameBytes = enc.encode(file.name);
      const dataBytes = enc.encode(file.content);
      const crc = crc32(dataBytes);

      const lh = new DataView(new ArrayBuffer(30));
      lh.setUint32(0, 0x04034b50, true);
      lh.setUint16(4, 20, true);
      lh.setUint16(6, 0, true);
      lh.setUint16(8, 0, true); // STORE
      lh.setUint16(10, 0, true);
      lh.setUint16(12, 0x5421, true);
      lh.setUint32(14, crc, true);
      lh.setUint32(18, dataBytes.length, true);
      lh.setUint32(22, dataBytes.length, true);
      lh.setUint16(26, nameBytes.length, true);
      lh.setUint16(28, 0, true);
      localParts.push(new Uint8Array(lh.buffer), nameBytes, dataBytes);

      const ch = new DataView(new ArrayBuffer(46));
      ch.setUint32(0, 0x02014b50, true);
      ch.setUint16(4, 20, true);
      ch.setUint16(6, 20, true);
      ch.setUint16(8, 0, true);
      ch.setUint16(10, 0, true);
      ch.setUint16(12, 0, true);
      ch.setUint16(14, 0x5421, true);
      ch.setUint32(16, crc, true);
      ch.setUint32(20, dataBytes.length, true);
      ch.setUint32(24, dataBytes.length, true);
      ch.setUint16(28, nameBytes.length, true);
      ch.setUint16(30, 0, true);
      ch.setUint16(32, 0, true);
      ch.setUint16(34, 0, true);
      ch.setUint16(36, 0, true);
      ch.setUint32(38, 0, true);
      ch.setUint32(42, offset, true);
      centralParts.push(new Uint8Array(ch.buffer), nameBytes);

      offset += 30 + nameBytes.length + dataBytes.length;
    }

    const centralSize = centralParts.reduce((s, p) => s + p.length, 0);
    const eocd = new DataView(new ArrayBuffer(22));
    eocd.setUint32(0, 0x06054b50, true);
    eocd.setUint16(4, 0, true);
    eocd.setUint16(6, 0, true);
    eocd.setUint16(8, files.length, true);
    eocd.setUint16(10, files.length, true);
    eocd.setUint32(12, centralSize, true);
    eocd.setUint32(16, offset, true);
    eocd.setUint16(20, 0, true);

    return new Blob([...localParts, ...centralParts, new Uint8Array(eocd.buffer)], {
      type: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'
    });
  }

  function colLetter(idx) {
    let s = '';
    let n = idx + 1;
    while (n > 0) {
      const rem = (n - 1) % 26;
      s = String.fromCharCode(65 + rem) + s;
      n = Math.floor((n - 1) / 26);
    }
    return s;
  }

  function downloadBlob(blob, filename) {
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    setTimeout(() => { a.remove(); URL.revokeObjectURL(url); }, 100);
  }

  function exportCsv(headers, rows, filename) {
    const escapeCell = (v) => {
      const s = String(v ?? '');
      if (/[",\r\n]/.test(s)) return '"' + s.replace(/"/g, '""') + '"';
      return s;
    };
    const lines = [
      headers.map(escapeCell).join(','),
      ...rows.map(r => r.map(escapeCell).join(','))
    ];
    const blob = new Blob(['\uFEFF' + lines.join('\r\n')], { type: 'text/csv;charset=utf-8;' });
    downloadBlob(blob, filename);
  }

  function exportXlsx(headers, rows, sheetName, filename) {
    const safeSheet = String(sheetName || 'Data').replace(/[\\\/\?\*\[\]:]/g, '').slice(0, 31) || 'Data';
    let sheetXml = `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
      `<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>`;

    // Header row (styled bold)
    sheetXml += `<row r="1">` + headers.map((h, ci) =>
      `<c r="${colLetter(ci)}1" t="inlineStr" s="1"><is><t>${xmlEsc(h)}</t></is></c>`
    ).join('') + `</row>`;

    rows.forEach((r, ri) => {
      const rn = ri + 2;
      sheetXml += `<row r="${rn}">` + r.map((val, ci) => {
        const ref = `${colLetter(ci)}${rn}`;
        if (typeof val === 'number' && Number.isFinite(val)) {
          return `<c r="${ref}"><v>${val}</v></c>`;
        }
        return `<c r="${ref}" t="inlineStr"><is><t>${xmlEsc(val)}</t></is></c>`;
      }).join('') + `</row>`;
    });

    sheetXml += `</sheetData></worksheet>`;

    const files = [
      {
        name: '[Content_Types].xml',
        content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
          `<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">` +
          `<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>` +
          `<Default Extension="xml" ContentType="application/xml"/>` +
          `<Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>` +
          `<Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>` +
          `<Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>` +
          `</Types>`
      },
      {
        name: '_rels/.rels',
        content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
          `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
          `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>` +
          `</Relationships>`
      },
      {
        name: 'xl/workbook.xml',
        content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
          `<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">` +
          `<sheets><sheet name="${xmlEsc(safeSheet)}" sheetId="1" r:id="rId1"/></sheets></workbook>`
      },
      {
        name: 'xl/_rels/workbook.xml.rels',
        content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
          `<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">` +
          `<Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>` +
          `<Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>` +
          `</Relationships>`
      },
      {
        name: 'xl/styles.xml',
        content: `<?xml version="1.0" encoding="UTF-8" standalone="yes"?>` +
          `<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">` +
          `<fonts count="2"><font><sz val="11"/><name val="Calibri"/></font><font><b/><sz val="11"/><color rgb="FF142B4F"/><name val="Calibri"/></font></fonts>` +
          `<fills count="3"><fill><patternFill patternType="none"/></fill><fill><patternFill patternType="gray125"/></fill><fill><patternFill patternType="solid"><fgColor rgb="FFEAF1FE"/></patternFill></fill></fills>` +
          `<borders count="1"><border/></borders>` +
          `<cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>` +
          `<cellXfs count="2"><xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/><xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/></cellXfs>` +
          `</styleSheet>`
      },
      { name: 'xl/worksheets/sheet1.xml', content: sheetXml }
    ];

    downloadBlob(buildZipBlob(files), filename);
  }

  function create(containerId, config) {
    const rootEl = typeof containerId === 'string' ? document.getElementById(containerId) : containerId;
    if (!rootEl) return null;

    const uid = 'dg_' + Math.random().toString(36).slice(2, 9);
    const columns = config.columns || [];
    const exportName = config.exportName || 'Export';
    const sheetName = config.sheetName || exportName;
    const emptyMessage = config.emptyMessage || 'No matching records found.';
    const pageSizes = config.pageSizes || DEFAULT_PAGE_SIZES;

    const state = {
      rawData: [],
      filteredData: [],
      search: '',
      filters: {}, // key -> { op, value, from, to }
      sortKey: config.defaultSortKey || null,
      sortDir: config.defaultSortDir || null, // 'asc' | 'desc' | null
      page: 1,
      pageSize: config.defaultPageSize || 10,
      loading: false
    };

    const filterableCols = columns.filter(c => c.filter);

    rootEl.innerHTML = `
      <div class="dg-root" id="${uid}">
        <div class="dg-toolbar">
          <div class="dg-toolbar-left">
            <div class="dg-search-wrap">
              <svg class="dg-search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
              <input type="text" class="dg-search-input" id="${uid}_search" placeholder="${esc(config.searchPlaceholder || 'Search all columns...')}"/>
              <button type="button" class="dg-search-clear" id="${uid}_searchClear" title="Clear search">&times;</button>
            </div>
            ${filterableCols.length ? `
              <button type="button" class="btn btn-outline btn-sm" id="${uid}_filterToggle">
                Filters <span class="dg-filter-badge" id="${uid}_filterCount" style="display:none;">0</span>
              </button>
              <button type="button" class="btn btn-outline btn-sm" id="${uid}_clearAll" style="display:none;">Clear Filters</button>
            ` : ''}
          </div>
          <div class="dg-toolbar-right">
            <span id="${uid}_extraActions"></span>
            <div class="dg-export-wrap">
              <button type="button" class="btn btn-outline btn-sm" id="${uid}_exportBtn">
                Export &#9662;
              </button>
              <div class="dg-export-menu" id="${uid}_exportMenu">
                <button type="button" class="dg-export-item" data-fmt="xlsx">Export to Excel (.xlsx)</button>
                <button type="button" class="dg-export-item" data-fmt="csv">Export to CSV (.csv)</button>
              </div>
            </div>
          </div>
        </div>

        <div class="dg-chips" id="${uid}_chips" style="display:none;"></div>

        ${filterableCols.length ? `
          <div class="dg-filter-panel" id="${uid}_filterPanel">
            <div class="dg-filter-grid" id="${uid}_filterGrid"></div>
            <div class="dg-filter-actions">
              <button type="button" class="btn btn-outline btn-sm" id="${uid}_panelClear">Reset Filters</button>
              <button type="button" class="btn btn-primary btn-sm" id="${uid}_panelApply">Apply Filters</button>
            </div>
          </div>
        ` : ''}

        <div class="dg-table-wrap">
          <table class="dg-table ${esc(config.tableClass || '')}">
            <thead id="${uid}_thead"></thead>
            <tbody id="${uid}_tbody"></tbody>
          </table>
        </div>

        <div class="dg-footer">
          <div class="dg-footer-left">
            <label class="dg-pagesize-wrap">
              <span>Rows per page:</span>
              <select class="dg-pagesize-select" id="${uid}_pageSize">
                ${pageSizes.map(sz => `<option value="${sz}" ${sz === state.pageSize ? 'selected' : ''}>${sz}</option>`).join('')}
              </select>
            </label>
            <span id="${uid}_info">Showing 0–0 of 0 records</span>
          </div>
          <div class="dg-pager" id="${uid}_pager"></div>
        </div>
      </div>
    `;

    // Inject custom action buttons if provided
    if (config.actionsHtml) {
      document.getElementById(`${uid}_extraActions`).innerHTML = config.actionsHtml;
    }

    function getRawVal(row, col) {
      if (typeof col.accessor === 'function') return col.accessor(row);
      return row ? row[col.key] : undefined;
    }

    function getFilterOptions(col) {
      if (col.filter && Array.isArray(col.filter.options)) return col.filter.options;
      const set = new Set();
      state.rawData.forEach(r => {
        const v = getRawVal(r, col);
        if (v !== null && v !== undefined && String(v).trim() !== '') set.add(String(v));
      });
      return [...set].sort();
    }

    function renderFilterPanel() {
      if (!filterableCols.length) return;
      const grid = document.getElementById(`${uid}_filterGrid`);
      grid.innerHTML = filterableCols.map(col => {
        const f = col.filter;
        const cur = state.filters[col.key] || {};
        if (f.type === 'select') {
          const opts = getFilterOptions(col).map(o => {
            const val = typeof o === 'object' ? o.value : o;
            const lbl = typeof o === 'object' ? o.label : o;
            return `<option value="${esc(val)}" ${String(cur.value || '') === String(val) ? 'selected' : ''}>${esc(lbl)}</option>`;
          }).join('');
          return `
            <div class="dg-filter-field">
              <label>${esc(col.label)}</label>
              <select data-fkey="${esc(col.key)}" data-ftype="select">
                <option value="">All</option>${opts}
              </select>
            </div>`;
        }
        if (f.type === 'date') {
          return `
            <div class="dg-filter-field">
              <label>${esc(col.label)} (Range)</label>
              <div class="dg-date-range">
                <input type="date" data-fkey="${esc(col.key)}" data-ftype="date" data-dpart="from" value="${esc(cur.from || '')}" title="From"/>
                <input type="date" data-fkey="${esc(col.key)}" data-ftype="date" data-dpart="to" value="${esc(cur.to || '')}" title="To"/>
              </div>
            </div>`;
        }
        if (f.type === 'number') {
          const op = cur.op || 'eq';
          return `
            <div class="dg-filter-field">
              <label>${esc(col.label)}</label>
              <div class="dg-filter-combo">
                <select class="dg-op" data-fkey="${esc(col.key)}" data-opfor="1">
                  <option value="eq" ${op === 'eq' ? 'selected' : ''}>Equals</option>
                  <option value="gt" ${op === 'gt' ? 'selected' : ''}>&gt; Greater</option>
                  <option value="lt" ${op === 'lt' ? 'selected' : ''}>&lt; Less</option>
                </select>
                <input type="number" step="any" data-fkey="${esc(col.key)}" data-ftype="number" value="${esc(cur.value ?? '')}" placeholder="Value"/>
              </div>
            </div>`;
        }
        // text
        const op = cur.op || 'contains';
        return `
          <div class="dg-filter-field">
            <label>${esc(col.label)}</label>
            <div class="dg-filter-combo">
              <select class="dg-op" data-fkey="${esc(col.key)}" data-opfor="1">
                <option value="contains" ${op === 'contains' ? 'selected' : ''}>Contains</option>
                <option value="startsWith" ${op === 'startsWith' ? 'selected' : ''}>Starts with</option>
                <option value="equals" ${op === 'equals' ? 'selected' : ''}>Equals</option>
              </select>
              <input type="text" data-fkey="${esc(col.key)}" data-ftype="text" value="${esc(cur.value || '')}" placeholder="Filter..."/>
            </div>
          </div>`;
      }).join('');
    }

    function readFilterPanel() {
      if (!filterableCols.length) return;
      const panel = document.getElementById(`${uid}_filterPanel`);
      const next = {};
      filterableCols.forEach(col => {
        const f = col.filter;
        if (f.type === 'date') {
          const fromEl = panel.querySelector(`[data-fkey="${col.key}"][data-dpart="from"]`);
          const toEl = panel.querySelector(`[data-fkey="${col.key}"][data-dpart="to"]`);
          const from = fromEl ? fromEl.value : '';
          const to = toEl ? toEl.value : '';
          if (from || to) next[col.key] = { from, to };
        } else {
          const valEl = panel.querySelector(`[data-fkey="${col.key}"][data-ftype]`);
          const opEl = panel.querySelector(`[data-fkey="${col.key}"][data-opfor="1"]`);
          const val = valEl ? valEl.value.trim() : '';
          if (val !== '') {
            next[col.key] = { op: opEl ? opEl.value : (f.type === 'select' ? 'equals' : 'contains'), value: val };
          }
        }
      });
      state.filters = next;
      state.page = 1;
      applyAndRender();
    }

    function clearAllFilters(keepSearch = false) {
      state.filters = {};
      if (!keepSearch) {
        state.search = '';
        const s = document.getElementById(`${uid}_search`);
        if (s) s.value = '';
        const sc = document.getElementById(`${uid}_searchClear`);
        if (sc) sc.classList.remove('visible');
      }
      state.page = 1;
      renderFilterPanel();
      applyAndRender();
    }

    function applyFilterAndSort() {
      const q = state.search.trim().toLowerCase();
      let list = state.rawData.filter(row => {
        // Global search
        if (q) {
          const hit = columns.some(col => {
            if (col.searchable === false) return false;
            const raw = getRawVal(row, col);
            if (raw === null || raw === undefined) return false;
            const str = col.formatExport ? String(col.formatExport(raw, row)) : String(raw);
            return str.toLowerCase().includes(q) || String(raw).toLowerCase().includes(q);
          });
          if (!hit) return false;
        }
        // Individual column filters
        for (const col of filterableCols) {
          const fstate = state.filters[col.key];
          if (!fstate) continue;
          const raw = getRawVal(row, col);
          if (col.filter.type === 'date') {
            if (!raw) return false;
            const dt = new Date(raw);
            if (isNaN(dt.getTime())) return false;
            if (fstate.from && dt < new Date(fstate.from + 'T00:00:00')) return false;
            if (fstate.to && dt > new Date(fstate.to + 'T23:59:59.999')) return false;
          } else if (col.filter.type === 'number') {
            const num = Number(raw);
            const target = Number(fstate.value);
            if (isNaN(num) || isNaN(target)) return false;
            if (fstate.op === 'gt' && !(num > target)) return false;
            if (fstate.op === 'lt' && !(num < target)) return false;
            if (fstate.op === 'eq' && num !== target) return false;
          } else if (col.filter.type === 'select') {
            if (String(raw ?? '').toLowerCase() !== String(fstate.value).toLowerCase()) return false;
          } else {
            const s = String(raw ?? '').toLowerCase();
            const t = String(fstate.value).toLowerCase();
            if (fstate.op === 'startsWith' && !s.startsWith(t)) return false;
            if (fstate.op === 'equals' && s !== t) return false;
            if (fstate.op === 'contains' && !s.includes(t)) return false;
          }
        }
        return true;
      });

      // Sorting
      if (state.sortKey && state.sortDir) {
        const col = columns.find(c => c.key === state.sortKey);
        if (col) {
          const mult = state.sortDir === 'desc' ? -1 : 1;
          list = [...list].sort((a, b) => {
            const va = getRawVal(a, col);
            const vb = getRawVal(b, col);
            if (va == null && vb == null) return 0;
            if (va == null) return 1;
            if (vb == null) return -1;
            if (col.sortType === 'number') return (Number(va) - Number(vb)) * mult;
            if (col.sortType === 'date') return (new Date(va).getTime() - new Date(vb).getTime()) * mult;
            return String(va).localeCompare(String(vb), undefined, { numeric: true, sensitivity: 'base' }) * mult;
          });
        }
      }

      state.filteredData = list;
    }

    function renderChips() {
      const chipsEl = document.getElementById(`${uid}_chips`);
      const countEl = document.getElementById(`${uid}_filterCount`);
      const clearEl = document.getElementById(`${uid}_clearAll`);
      const entries = Object.entries(state.filters);

      if (countEl) {
        countEl.textContent = entries.length;
        countEl.style.display = entries.length ? 'inline-flex' : 'none';
      }
      if (clearEl) clearEl.style.display = entries.length ? 'inline-flex' : 'none';

      if (!entries.length) {
        chipsEl.style.display = 'none';
        chipsEl.innerHTML = '';
        return;
      }

      chipsEl.style.display = 'flex';
      chipsEl.innerHTML = entries.map(([key, f]) => {
        const col = columns.find(c => c.key === key);
        const lbl = col ? col.label : key;
        const txt = f.from || f.to
          ? `${f.from || '…'} to ${f.to || '…'}`
          : `${f.op === 'gt' ? '>' : f.op === 'lt' ? '<' : f.op === 'startsWith' ? 'starts with' : f.op === 'equals' ? '=' : 'contains'} "${f.value}"`;
        return `<span class="dg-chip">${esc(lbl)}: ${esc(txt)} <button type="button" data-rmfilter="${esc(key)}" title="Remove filter">&times;</button></span>`;
      }).join('');

      chipsEl.querySelectorAll('[data-rmfilter]').forEach(btn => {
        btn.addEventListener('click', () => {
          delete state.filters[btn.dataset.rmfilter];
          state.page = 1;
          renderFilterPanel();
          applyAndRender();
        });
      });
    }

    function renderTable() {
      const thead = document.getElementById(`${uid}_thead`);
      const tbody = document.getElementById(`${uid}_tbody`);

      thead.innerHTML = `<tr>${columns.map(col => {
        const sortable = col.sortable !== false && col.exportable !== 'none' && col.key !== '_actions';
        const isSorted = state.sortKey === col.key && state.sortDir;
        const ind = isSorted ? (state.sortDir === 'asc' ? '▲' : '▼') : (sortable ? '⇅' : '');
        const styles = [];
        if (col.width) styles.push(`width:${col.width}`);
        if (col.minWidth) styles.push(`min-width:${col.minWidth}`);
        if (col.align) styles.push(`text-align:${col.align}`);
        return `<th class="${sortable ? 'sortable' : ''} ${isSorted ? 'sorted' : ''}" style="${styles.join(';')}" data-sort="${sortable ? esc(col.key) : ''}">${esc(col.label)}${ind ? `<span class="dg-sort-ind">${ind}</span>` : ''}</th>`;
      }).join('')}</tr>`;

      thead.querySelectorAll('th.sortable').forEach(th => {
        th.addEventListener('click', () => {
          const key = th.dataset.sort;
          if (state.sortKey !== key) { state.sortKey = key; state.sortDir = 'asc'; }
          else if (state.sortDir === 'asc') { state.sortDir = 'desc'; }
          else { state.sortKey = null; state.sortDir = null; }
          state.page = 1;
          applyAndRender();
        });
      });

      if (state.loading) {
        tbody.innerHTML = `<tr><td colspan="${columns.length}" class="dg-empty">Loading records...</td></tr>`;
        return;
      }

      const total = state.filteredData.length;
      const totalPages = Math.max(1, Math.ceil(total / state.pageSize));
      if (state.page > totalPages) state.page = totalPages;

      const startIdx = (state.page - 1) * state.pageSize;
      const pageRows = state.filteredData.slice(startIdx, startIdx + state.pageSize);

      if (!pageRows.length) {
        tbody.innerHTML = `<tr><td colspan="${columns.length}" class="dg-empty">${esc(emptyMessage)}</td></tr>`;
      } else {
        tbody.innerHTML = pageRows.map((row, idx) => `
          <tr class="${config.onRowClick ? 'dg-clickable' : ''}" data-rowidx="${startIdx + idx}">
            ${columns.map(col => {
              const tdStyle = col.align ? `text-align:${col.align};` : '';
              return `<td style="${tdStyle}">${col.render ? col.render(getRawVal(row, col), row) : esc(getRawVal(row, col) ?? '—')}</td>`;
            }).join('')}
          </tr>
        `).join('');

        if (config.onRowClick) {
          tbody.querySelectorAll('tr.dg-clickable').forEach(tr => {
            tr.addEventListener('click', (e) => {
              if (e.target.closest('button, a, input, select')) return;
              const row = state.filteredData[Number(tr.dataset.rowidx)];
              if (row) config.onRowClick(row);
            });
          });
        }
      }

      // Export button state
      const expBtn = document.getElementById(`${uid}_exportBtn`);
      if (expBtn) expBtn.disabled = total === 0;

      // Footer info & pagination controls
      const infoEl = document.getElementById(`${uid}_info`);
      if (total === 0) {
        infoEl.textContent = 'Showing 0–0 of 0 records';
      } else {
        infoEl.textContent = `Showing ${startIdx + 1}–${Math.min(startIdx + state.pageSize, total)} of ${total} records`;
      }

      const pager = document.getElementById(`${uid}_pager`);
      const pages = buildPageWindow(state.page, totalPages);
      pager.innerHTML = `
        <button type="button" class="dg-page-btn" data-pg="1" ${state.page <= 1 ? 'disabled' : ''} title="First page">&laquo;</button>
        <button type="button" class="dg-page-btn" data-pg="${state.page - 1}" ${state.page <= 1 ? 'disabled' : ''} title="Previous page">&lsaquo;</button>
        ${pages.map(p => p === '…'
          ? `<span class="dg-page-ellipsis">&hellip;</span>`
          : `<button type="button" class="dg-page-btn ${p === state.page ? 'active' : ''}" data-pg="${p}">${p}</button>`
        ).join('')}
        <button type="button" class="dg-page-btn" data-pg="${state.page + 1}" ${state.page >= totalPages ? 'disabled' : ''} title="Next page">&rsaquo;</button>
        <button type="button" class="dg-page-btn" data-pg="${totalPages}" ${state.page >= totalPages ? 'disabled' : ''} title="Last page">&raquo;</button>
      `;
      pager.querySelectorAll('button[data-pg]').forEach(btn => {
        btn.addEventListener('click', () => {
          const target = Number(btn.dataset.pg);
          if (target >= 1 && target <= totalPages && target !== state.page) {
            state.page = target;
            renderTable();
          }
        });
      });
    }

    function buildPageWindow(current, total) {
      if (total <= 7) return Array.from({ length: total }, (_, i) => i + 1);
      const list = [1];
      if (current > 3) list.push('…');
      for (let i = Math.max(2, current - 1); i <= Math.min(total - 1, current + 1); i++) list.push(i);
      if (current < total - 2) list.push('…');
      list.push(total);
      return list;
    }

    function applyAndRender() {
      applyFilterAndSort();
      renderChips();
      renderTable();
    }

    function runExport(fmt) {
      const exportCols = columns.filter(c => c.exportable !== false && c.key !== '_actions');
      if (!state.filteredData.length) {
        Api.toast('No matching records to export.', 'error');
        return;
      }
      try {
        const headers = exportCols.map(c => c.label);
        const rows = state.filteredData.map(row => exportCols.map(col => {
          const raw = getRawVal(row, col);
          if (col.formatExport) return col.formatExport(raw, row);
          if (col.sortType === 'date') return fmtDateExport(raw);
          if (col.sortType === 'number' && raw !== null && raw !== undefined && raw !== '') return Number(raw);
          return raw ?? '';
        }));
        const filename = `${exportName}_${todayIso()}.${fmt}`;
        if (fmt === 'csv') exportCsv(headers, rows, filename);
        else exportXlsx(headers, rows, sheetName, filename);
        Api.toast(`Exported ${rows.length} record${rows.length === 1 ? '' : 's'} to ${filename}`, 'success');
      } catch (err) {
        Api.toast('Export failed: ' + err.message, 'error');
      }
    }

    // Wire events
    const searchEl = document.getElementById(`${uid}_search`);
    const clearSearchEl = document.getElementById(`${uid}_searchClear`);
    searchEl.addEventListener('input', () => {
      state.search = searchEl.value;
      clearSearchEl.classList.toggle('visible', state.search.length > 0);
      state.page = 1;
      applyAndRender();
    });
    clearSearchEl.addEventListener('click', () => {
      searchEl.value = '';
      state.search = '';
      clearSearchEl.classList.remove('visible');
      state.page = 1;
      applyAndRender();
    });

    if (filterableCols.length) {
      const toggle = document.getElementById(`${uid}_filterToggle`);
      const panel = document.getElementById(`${uid}_filterPanel`);
      toggle.addEventListener('click', () => {
        if (!panel.classList.contains('open')) renderFilterPanel();
        panel.classList.toggle('open');
      });
      document.getElementById(`${uid}_panelApply`).addEventListener('click', readFilterPanel);
      document.getElementById(`${uid}_panelClear`).addEventListener('click', () => clearAllFilters(true));
      document.getElementById(`${uid}_clearAll`).addEventListener('click', () => clearAllFilters(false));
    }

    document.getElementById(`${uid}_pageSize`).addEventListener('change', (e) => {
      state.pageSize = Number(e.target.value) || 10;
      state.page = 1;
      renderTable();
    });

    const expBtn = document.getElementById(`${uid}_exportBtn`);
    const expMenu = document.getElementById(`${uid}_exportMenu`);
    expBtn.addEventListener('click', (e) => {
      e.stopPropagation();
      expMenu.classList.toggle('open');
    });
    expMenu.querySelectorAll('[data-fmt]').forEach(btn => {
      btn.addEventListener('click', () => {
        expMenu.classList.remove('open');
        runExport(btn.dataset.fmt);
      });
    });
    document.addEventListener('click', () => expMenu.classList.remove('open'));

    applyAndRender();

    return {
      setLoading(flag) {
        state.loading = !!flag;
        renderTable();
      },
      setData(rows, resetPage = false) {
        state.rawData = Array.isArray(rows) ? rows : [];
        state.loading = false;
        if (resetPage) state.page = 1;
        applyAndRender();
      },
      setFilter(key, filterObj) {
        if (!filterObj) delete state.filters[key];
        else state.filters[key] = filterObj;
        state.page = 1;
        renderFilterPanel();
        applyAndRender();
      },
      clearFilters() {
        clearAllFilters(false);
      },
      getFilteredData() {
        return state.filteredData;
      }
    };
  }

  return { create, exportCsv, exportXlsx, todayIso, fmtDateExport };
})();
