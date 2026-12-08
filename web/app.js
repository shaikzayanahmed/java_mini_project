const toastEl = document.getElementById('toast');
let toastTimer = null;
let selectedBayId = null;
let latestStatus = null;
let scene3d = null;

function showToast(message, isOk) {
  toastEl.textContent = message;
  toastEl.className = 'toast ' + (isOk ? 'ok' : 'err');
  if (toastTimer) clearTimeout(toastTimer);
  toastTimer = setTimeout(() => {
    toastEl.className = 'toast hidden';
  }, 4500);
}

function switchTab(tabName) {
  document.querySelectorAll('.tab-btn').forEach(btn => {
    btn.classList.toggle('active', btn.dataset.tab === tabName);
  });
  document.querySelectorAll('.tab-panel').forEach(panel => {
    panel.classList.toggle('active', panel.id === 'tab-' + tabName);
  });
  if (tabName === '3d' && scene3d) {
    setTimeout(() => scene3d.handleResize(), 50);
  }
}

document.querySelectorAll('.tab-btn').forEach(btn => {
  btn.addEventListener('click', () => switchTab(btn.dataset.tab));
});

async function postForm(url, data) {
  const body = new URLSearchParams(data).toString();
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/x-www-form-urlencoded' },
    body
  });
  return res.json();
}

async function fetchStatus() {
  try {
    const res = await fetch('/api/status');
    const data = await res.json();
    latestStatus = data;
    renderStatus(data);
    if (scene3d) {
      scene3d.updateFromStatus(data);
    }
  } catch (err) {
    console.error('Status fetch failed:', err);
  }
}

function renderStatus(data) {
  document.getElementById('currentLoad').textContent = data.currentLoadKw.toFixed(1);
  document.getElementById('maxLoad').textContent = data.maxGridCapacityKw.toFixed(1);
  document.getElementById('totalRevenue').textContent = data.totalRevenue.toFixed(2);
  document.getElementById('availableLoadText').textContent = data.availableKw.toFixed(1) + ' kW available';

  const pct = Math.min(100, (data.currentLoadKw / data.maxGridCapacityKw) * 100);
  document.getElementById('gridProgress').style.width = pct.toFixed(1) + '%';

  const offPeakBtn = document.getElementById('offPeakBtn');
  offPeakBtn.textContent = 'Off-Peak: ' + (data.offPeakMode ? 'ON (15% Off)' : 'OFF');
  offPeakBtn.classList.toggle('active', data.offPeakMode);

  const simStatus = document.getElementById('simStatus');
  simStatus.textContent = data.simulationRunning
    ? 'Concurrent threads running...'
    : 'Simulation idle • Ready for Rush-Hour or Peak-Load test';

  renderStations(data.stations);
  renderReceipts(data.receipts);
  renderLogs(data.logs);
  refreshInspector();
}

function findBayInStatus(bayId) {
  if (!latestStatus || !bayId) return null;
  for (const st of latestStatus.stations) {
    for (const b of st.bays) {
      if (b.bayId === bayId) return b;
    }
  }
  return null;
}

function refreshInspector() {
  const bar = document.getElementById('bayInspector');
  if (!selectedBayId) return;
  const bay = findBayInStatus(selectedBayId);
  if (!bay) return;

  if (bay.occupied && bay.session) {
    const s = bay.session;
    bar.innerHTML = `
      <div>
        <strong>${bay.bayId}</strong> (${bay.chargerType}) &bull;
        Charging <strong>${s.vehicleId}</strong> (${s.category}, ${s.batteryPercent}% SoC) at <strong>${s.allocatedKw} kW</strong>
      </div>
      <button class="btn btn-danger" id="inspectorStopBtn">Unplug &amp; Bill ${bay.bayId}</button>
    `;
    document.getElementById('inspectorStopBtn').addEventListener('click', () => stopBay(bay.bayId));
  } else {
    bar.innerHTML = `
      <div>
        <strong>${bay.bayId}</strong> (${bay.chargerType}) &bull;
        <span style="color:#10b981;">Available</span> (${bay.connector}, $${bay.ratePerKwh.toFixed(2)}/kWh)
      </div>
      <button class="btn btn-primary" id="inspectorPlugBtn">Plug In Vehicle at ${bay.bayId}</button>
    `;
    document.getElementById('inspectorPlugBtn').addEventListener('click', () => selectBayForPlugIn(bay.bayId));
  }
}

function renderStations(stations) {
  const container = document.getElementById('stationsContainer');
  container.innerHTML = '';

  stations.forEach(station => {
    const card = document.createElement('div');
    card.className = 'station-card';
    const freeCount = station.bays.filter(b => !b.occupied).length;

    card.innerHTML = `
      <div class="station-header">
        <span>${station.name}</span>
        <span class="subtitle">${freeCount} / ${station.bays.length} free</span>
      </div>
      <div class="bays-grid"></div>
    `;

    const grid = card.querySelector('.bays-grid');
    station.bays.forEach(bay => {
      const box = document.createElement('div');
      box.className = 'bay-box' + (bay.occupied ? ' occupied' : '');

      if (bay.occupied && bay.session) {
        const s = bay.session;
        box.innerHTML = `
          <div class="bay-top">
            <span>${bay.bayId} (${bay.connector})</span>
            <span class="badge badge-busy">BUSY</span>
          </div>
          <div>${bay.chargerType}</div>
          <div><strong>${s.vehicleId}</strong> &bull; ${s.batteryPercent}% SoC</div>
          <div>Draw: <strong>${s.allocatedKw} kW</strong></div>
          <button class="btn btn-danger btn-small" data-stop="${bay.bayId}">Unplug &amp; Bill</button>
        `;
        box.querySelector('[data-stop]').addEventListener('click', () => stopBay(bay.bayId));
      } else {
        box.innerHTML = `
          <div class="bay-top">
            <span>${bay.bayId} (${bay.connector})</span>
            <span class="badge badge-free">FREE</span>
          </div>
          <div>${bay.chargerType}</div>
          <div class="subtitle">$${bay.ratePerKwh.toFixed(2)}/kWh</div>
          <button class="btn btn-secondary btn-small" data-plug="${bay.bayId}">Plug In Here</button>
        `;
        box.querySelector('[data-plug]').addEventListener('click', () => selectBayForPlugIn(bay.bayId));
      }
      grid.appendChild(box);
    });

    container.appendChild(card);
  });
}

function selectBayForPlugIn(bayId) {
  document.getElementById('bayIdInput').value = bayId;
  switchTab('plugin');
}

function renderReceipts(receipts) {
  const tbody = document.getElementById('receiptsBody');
  if (!receipts || receipts.length === 0) {
    tbody.innerHTML = '<tr><td colspan="6" class="empty-cell">No completed sessions yet.</td></tr>';
    return;
  }
  tbody.innerHTML = receipts.map(r => `
    <tr>
      <td>${r.sessionId}</td>
      <td>${r.bayId}</td>
      <td>${r.vehicleId} (${r.category})</td>
      <td>${r.kwhDelivered} kWh</td>
      <td><strong>${r.finalCost}</strong>${r.offPeak ? ' <small>(Off-Peak)</small>' : ''}</td>
      <td>+${r.loyaltyPoints}</td>
    </tr>
  `).join('');
}

function renderLogs(logs) {
  const container = document.getElementById('logsContainer');
  container.innerHTML = logs.map(line => {
    let cls = '';
    if (line.includes('[ERROR]') || line.includes('[SIM-ERR]')) cls = 'log-err';
    else if (line.includes('[WARN]')) cls = 'log-warn';
    else if (line.includes('[SIM]')) cls = 'log-sim';
    else if (line.includes('[RECEIPT]')) cls = 'log-receipt';
    return `<div class="${cls}">${escapeHtml(line)}</div>`;
  }).join('');
}

function escapeHtml(str) {
  return str.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}

async function stopBay(bayId) {
  const res = await postForm('/api/stop', { bayId });
  showToast(res.message, res.ok);
  fetchStatus();
}

async function runPeakSimulation() {
  const res = await postForm('/api/simulate-peak', {});
  showToast(res.message, res.ok);
  fetchStatus();
}

document.getElementById('chargeForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  const formData = new FormData(e.target);
  const payload = Object.fromEntries(formData.entries());
  const res = await postForm('/api/charge', payload);
  showToast(res.message, res.ok);
  if (res.ok) {
    document.getElementById('bayIdInput').value = '';
    switchTab('3d');
  }
  fetchStatus();
});

document.getElementById('simulateBtn').addEventListener('click', async () => {
  const res = await postForm('/api/simulate', {});
  showToast(res.message, res.ok);
  fetchStatus();
});

document.getElementById('peakDemoBtn').addEventListener('click', runPeakSimulation);
document.getElementById('simulatePeakBtn2').addEventListener('click', runPeakSimulation);

document.getElementById('offPeakBtn').addEventListener('click', async () => {
  const res = await postForm('/api/offpeak', {});
  showToast(res.message, res.ok);
  fetchStatus();
});

// Initialize 3D Station dynamically so UI controls still work even if WebGL/CDN fails
const container3d = document.getElementById('scene3dContainer');
import('./scene3d.js')
  .then(({ EvStation3D }) => {
    scene3d = new EvStation3D(container3d, (bayData) => {
      selectedBayId = bayData.bayId;
      refreshInspector();
    });
    if (latestStatus) {
      scene3d.updateFromStatus(latestStatus);
    }
  })
  .catch((err) => {
    console.warn('3D scene fallback:', err);
    container3d.innerHTML =
      '<div style="padding:32px;color:#94a3b8;">3D view unavailable (' +
      escapeHtml(err.message) +
      '). Use the 2D Bays tab!</div>';
  });

fetchStatus();
setInterval(fetchStatus, 1000);
