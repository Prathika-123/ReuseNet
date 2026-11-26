const API = window.API_BASE ?? "http://localhost:8080";
const $ = (s) => document.querySelector(s);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const badge = (s) => `<span class="badge ${esc(s)}">${esc(s)}</span>`;
let session = JSON.parse(localStorage.getItem("session") || "null");
let timer = null;

/* ---------- API helper: every call goes through the gateway with the JWT ---------- */
async function api(path, method = "GET", body) {
  const res = await fetch(API + path, {
    method,
    headers: { "Content-Type": "application/json", ...(session ? { Authorization: "Bearer " + session.token } : {}) },
    body: body ? JSON.stringify(body) : undefined,
  });
  if (res.status === 401 && session) { logout(); throw new Error("Session expired, please log in again"); }
  const text = await res.text();
  let data = null;
  try { data = text ? JSON.parse(text) : null; } catch { /* not JSON */ }
  if (!res.ok) throw new Error((data && data.message) || `Request failed (${res.status})`);
  return data;
}

function flash(text, ok = true) {
  const m = $("#msg");
  m.textContent = text; m.className = ok ? "ok" : "err"; m.hidden = false;
  clearTimeout(flash.t); flash.t = setTimeout(() => (m.hidden = true), 4000);
}

/* ---------- Role views: html is rendered once, load() refreshes only the table bodies ---------- */
const facRows = (list, canEdit) => list.map((f) => {
  const pct = Math.min(100, Math.round((f.usedKg / f.capacityKg) * 100));
  return `<tr><td>${f.id}</td><td>${esc(f.name)}</td><td>${esc([...f.acceptedTypes].join(", "))}</td>
    <td><span class="bar"><i style="width:${pct}%"></i></span> ${f.usedKg}/${f.capacityKg} kg</td>
    <td>${f.operational ? "Open" : "Closed"}</td>
    <td>${canEdit ? `<button class="small ghost" data-act="toggle" data-id="${f.id}" data-val="${!f.operational}">${f.operational ? "Close" : "Open"}</button>` : ""}</td></tr>`;
}).join("");

const facTable = `<table><thead><tr><th>ID</th><th>Name</th><th>Accepts</th><th>Usage</th><th>Status</th><th></th></tr></thead><tbody id="facs"></tbody></table>`;
const reqRows = (list) => list.map((r) => `<tr><td>${r.id}</td><td>${esc(r.requester)}</td><td>${esc(r.wasteType)}</td><td>${r.quantityKg}</td><td>${esc(r.address)}</td><td>${badge(r.status)}</td></tr>`).join("");
const pickRows = (list, me) => list.map((p) => `<tr><td>${p.id}</td><td>${p.requestId}</td><td>${esc(p.wasteType)}</td><td>${p.quantityKg}</td><td>${esc(p.address)}</td><td>${esc(p.facilityName || "-")}</td><td>${badge(p.status)}</td>
  <td>${p.status === "ALLOCATED" ? `<button class="small" data-act="accept" data-id="${p.id}">Accept</button>` : ""}
      ${p.status === "ASSIGNED" && p.driver === me ? `<button class="small" data-act="collected" data-id="${p.id}">Mark collected</button>` : ""}</td></tr>`).join("");
const pickTable = `<table><thead><tr><th>ID</th><th>Request</th><th>Type</th><th>Kg</th><th>Address</th><th>Facility</th><th>Status</th><th></th></tr></thead><tbody id="picks"></tbody></table>`;
const reqTable = (withUser) => `<table><thead><tr><th>ID</th><th>By</th><th>Type</th><th>Kg</th><th>Address</th><th>Status</th></tr></thead><tbody id="reqs"></tbody></table>`;

const views = {
  CITIZEN: {
    html: `<div class="card"><h2>Request a pickup</h2>
      <form id="wasteForm"><div class="row">
        <select name="wasteType"><option>PLASTIC</option><option>ORGANIC</option><option>PAPER</option><option>GLASS</option><option>METAL</option><option>E_WASTE</option></select>
        <input name="quantityKg" type="number" min="1" step="any" placeholder="Quantity (kg)" required>
        <input name="address" placeholder="Address" required>
        <input name="latitude" type="number" step="any" value="12.9716" required>
        <input name="longitude" type="number" step="any" value="77.5946" required></div>
        <button>Submit request</button></form></div>
      <div class="card"><h2>My requests</h2>${reqTable()}</div>`,
    init() {
      $("#wasteForm").onsubmit = async (e) => {
        e.preventDefault();
        const f = Object.fromEntries(new FormData(e.target));
        try {
          await api("/api/waste/requests", "POST", { ...f, quantityKg: +f.quantityKg, latitude: +f.latitude, longitude: +f.longitude });
          e.target.reset(); flash("Request submitted"); this.load();
        } catch (err) { flash(err.message, false); }
      };
    },
    async load() { $("#reqs").innerHTML = reqRows(await api("/api/waste/requests")); },
  },
  DRIVER: {
    html: `<div class="card"><h2>Pickups</h2><p class="muted">Open pickups (ALLOCATED) and the ones you accepted.</p>${pickTable}</div>`,
    async load() { $("#picks").innerHTML = pickRows(await api("/api/collections/pickups"), session.username); },
  },
  FACILITY: {
    html: `<div class="card"><h2>Recycling centres</h2>${facTable}</div>`,
    async load() { $("#facs").innerHTML = facRows(await api("/api/facilities"), true); },
  },
  ADMIN: {
    html: `<div class="card"><h2>Recycling centres</h2>${facTable}</div>
      <div class="card"><h2>Pickups</h2>${pickTable}</div>
      <div class="card"><h2>Waste requests</h2>${reqTable()}</div>
      <p class="muted">Service health: <a id="adminLink" target="_blank" rel="noopener">Spring Boot Admin dashboard</a></p>`,
    init() { $("#adminLink").href = window.ADMIN_URL || "#"; },
    async load() {
      const [f, p, r] = await Promise.all([api("/api/facilities"), api("/api/collections/pickups"), api("/api/waste/requests")]);
      $("#facs").innerHTML = facRows(f, true); $("#picks").innerHTML = pickRows(p, session.username); $("#reqs").innerHTML = reqRows(r);
    },
  },
};

/* ---------- Session / navigation ---------- */
function setSession(s) {
  session = s;
  s ? localStorage.setItem("session", JSON.stringify(s)) : localStorage.removeItem("session");
  boot();
}
function logout() { setSession(null); }

function boot() {
  clearInterval(timer);
  $("#auth").hidden = !!session;
  $("#who").hidden = !session;
  if (!session) { $("#view").innerHTML = ""; return; }
  $("#whoText").textContent = `${session.username} (${session.role})`;
  const v = views[session.role];
  $("#view").innerHTML = v.html;
  v.init?.();
  const refresh = () => v.load().catch((e) => flash(e.message, false));
  refresh();
  timer = setInterval(refresh, 5000);
}

/* ---------- Events ---------- */
$("#logout").onclick = logout;

async function login(username, password) {
  const d = await api("/api/auth/login", "POST", { username, password });
  setSession({ token: d.token, role: d.role, username: d.username });
}
$("#loginForm").onsubmit = async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try { await login(f.username, f.password); } catch (err) { flash(err.message, false); }
};
$("#registerForm").onsubmit = async (e) => {
  e.preventDefault();
  const f = Object.fromEntries(new FormData(e.target));
  try { await api("/api/auth/register", "POST", f); await login(f.username, f.password); } catch (err) { flash(err.message, false); }
};

document.addEventListener("click", async (e) => {
  const b = e.target.closest("[data-act]");
  if (!b) return;
  const { act, id, val } = b.dataset;
  try {
    if (act === "accept") await api(`/api/collections/pickups/${id}/accept`, "PUT");
    if (act === "collected") await api(`/api/collections/pickups/${id}/collected`, "PUT");
    if (act === "toggle") await api(`/api/facilities/${id}/operational?value=${val}`, "PUT");
    flash("Done");
    await views[session.role].load();
  } catch (err) { flash(err.message, false); }
});

boot();
