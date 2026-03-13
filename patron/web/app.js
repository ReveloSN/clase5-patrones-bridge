const deviceTable = document.getElementById("deviceTable");
const connectionStatus = document.getElementById("connectionStatus");
const policyStatus = document.getElementById("policyStatus");
const consoleSelect = document.getElementById("consoleSelect");
const connectionSelect = document.getElementById("connectionSelect");
const log = document.getElementById("log");
const alertsContainer = document.getElementById("alerts");
const autoCycles = document.getElementById("autoCycles");
const autoInterval = document.getElementById("autoInterval");
const autoToggle = document.getElementById("autoToggle");
const autoStatus = document.getElementById("autoStatus");

let selectedDeviceId = null;
let logCursor = 0;
let alertCursor = 0;
let autoTimer = null;
let remainingCycles = 0;

function formBody(data) {
  const params = new URLSearchParams();
  Object.entries(data).forEach(([key, value]) => params.append(key, value));
  return params.toString();
}

async function apiGet(path) {
  const res = await fetch(path);
  if (!res.ok) {
    throw new Error(`Request failed: ${res.status}`);
  }
  return res.json();
}

async function apiPost(path, data) {
  const res = await fetch(path, {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: formBody(data),
  });
  if (!res.ok) {
    throw new Error(`Request failed: ${res.status}`);
  }
  return res.json();
}

function renderDevices(devices) {
  deviceTable.innerHTML = "";
  devices.forEach((device) => {
    const row = document.createElement("tr");
    row.dataset.deviceId = device.id;
    row.innerHTML = `
      <td>${device.id}</td>
      <td>${device.type}</td>
      <td>${device.patient}</td>
      <td>${device.device}</td>
    `;
    row.addEventListener("click", () => {
      document.querySelectorAll(".device-table tbody tr").forEach((tr) => tr.classList.remove("selected"));
      row.classList.add("selected");
      selectedDeviceId = device.id;
    });
    deviceTable.appendChild(row);
  });
}

function appendLog(message) {
  const entry = document.createElement("div");
  entry.textContent = message;
  log.appendChild(entry);
  log.scrollTop = log.scrollHeight;
}

function renderAlert(alert) {
  const card = document.createElement("div");
  card.className = `alert ${alert.level === "CRITICAL" ? "critical" : ""}`;
  card.innerHTML = `
    <div class="title">${alert.level}</div>
    <div>${alert.message}</div>
    <div class="muted">${alert.timestamp}</div>
  `;
  alertsContainer.prepend(card);
}

async function loadDevices() {
  const data = await apiGet("/api/devices");
  renderDevices(data.devices);
}

async function loadStatus() {
  const data = await apiGet("/api/status");
  connectionStatus.textContent = `${data.connection} (${data.connected ? "Connected" : "Disconnected"})`;
  policyStatus.textContent = data.policy;
  if (data.consoleType) {
    consoleSelect.value = data.consoleType;
  }
  if (data.connectionType) {
    connectionSelect.value = data.connectionType;
  }
}

async function pollLogs() {
  const data = await apiGet(`/api/logs?since=${logCursor}`);
  data.entries.forEach((entry) => appendLog(entry.message));
  logCursor = data.lastId;
}

async function pollAlerts() {
  const data = await apiGet(`/api/alerts?since=${alertCursor}`);
  data.alerts.forEach((alert) => renderAlert(alert));
  alertCursor = data.lastId;
}

async function applyConfiguration() {
  await apiPost("/api/config", {
    consoleType: consoleSelect.value,
    connectionType: connectionSelect.value,
  });
  alertsContainer.innerHTML = "";
  log.innerHTML = "";
  logCursor = 0;
  alertCursor = 0;
  await loadStatus();
}

async function toggleConnection() {
  await apiPost("/api/connect", { action: "toggle" });
  await loadStatus();
}

async function monitorSelected() {
  if (!selectedDeviceId) {
    alert("Select a device first.");
    return;
  }
  await apiPost("/api/monitor", { deviceId: selectedDeviceId });
}

async function monitorAll() {
  await apiPost("/api/monitor", { mode: "all" });
}

function toggleAutoMonitor() {
  if (autoTimer) {
    clearInterval(autoTimer);
    autoTimer = null;
    autoToggle.textContent = "Start";
    autoStatus.textContent = "Idle";
    return;
  }
  remainingCycles = Number(autoCycles.value);
  const intervalSeconds = Number(autoInterval.value);
  autoStatus.textContent = `Running (${remainingCycles} left)`;
  autoToggle.textContent = "Stop";
  autoTimer = setInterval(async () => {
    await monitorAll();
    remainingCycles -= 1;
    autoStatus.textContent = remainingCycles > 0 ? `Running (${remainingCycles} left)` : "Done";
    if (remainingCycles <= 0) {
      clearInterval(autoTimer);
      autoTimer = null;
      autoToggle.textContent = "Start";
    }
  }, intervalSeconds * 1000);
}

document.getElementById("refreshDevices").addEventListener("click", loadDevices);
document.getElementById("refreshAlerts").addEventListener("click", () => {
  alertsContainer.innerHTML = "";
  alertCursor = 0;
  pollAlerts();
});
document.getElementById("applyConfig").addEventListener("click", applyConfiguration);
document.getElementById("toggleConnection").addEventListener("click", toggleConnection);
document.getElementById("monitorSelected").addEventListener("click", monitorSelected);
document.getElementById("monitorAll").addEventListener("click", monitorAll);
document.getElementById("autoToggle").addEventListener("click", toggleAutoMonitor);
document.getElementById("clearLog").addEventListener("click", () => {
  log.innerHTML = "";
  logCursor = 0;
});

loadDevices();
loadStatus();
pollLogs();
pollAlerts();
setInterval(() => {
  loadStatus();
  pollLogs();
  pollAlerts();
}, 2000);
