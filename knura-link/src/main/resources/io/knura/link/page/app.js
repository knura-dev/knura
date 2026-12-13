// knura-link's setup page: pair, add what taps can do, try a tap; then the home link's status.
// Everything it shows comes from knura-link's own /api on this computer. Tokens and secrets are
// never sent back to the page, except a new signing secret once, right after it is made.
"use strict";
(() => {
  const STEPS = ["Pair with your account", "Add what taps can do", "Try a tap"];
  const KIND = { homeassistant: "Home Assistant", matter: "Matter bridge", webhook: "Webhook", ntfy: "Phone alert" };
  const BLURB = { homeassistant: "Start an automation", matter: "Apple Home, Google Home, Alexa", webhook: "Zapier, Sheets, your own server", ntfy: "A notification on your phone, with ntfy" };
  const ICON = {
    homeassistant: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M3 11l9-7 9 7v9a1 1 0 0 1-1 1h-5v-6H9v6H4a1 1 0 0 1-1-1z"/></svg>',
    matter: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><circle cx="12" cy="12" r="3"/><path d="M12 3v4M12 17v4M3 12h4M17 12h4"/></svg>',
    webhook: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M10 14a4 4 0 0 0 5.7 0l3-3a4 4 0 0 0-5.7-5.7l-1 1M14 10a4 4 0 0 0-5.7 0l-3 3a4 4 0 0 0 5.7 5.7l1-1"/></svg>',
    ntfy: '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M6 8a6 6 0 0 1 12 0c0 7 3 9 3 9H3s3-2 3-9M10.3 21a1.94 1.94 0 0 0 3.4 0"/></svg>'
  };
  const DEF = {
    homeassistant: { id: "living-room", url: "", hookid: "" },
    matter: { id: "matter-home", url: "http://127.0.0.1:5541/tap" },
    webhook: { id: "", url: "" },
    ntfy: { id: "phone-alerts", url: "https://ntfy.sh" }
  };
  const DOCS = "https://docs.knura.io";

  const s = {
    st: null, view: null, step: 0, code: "", busy: "", err: "", add: "homeassistant", form: { ...DEF.homeassistant },
    found: null, test: {}, secret: null, tab: "home", lines: [], tapsAtStart: null, repair: "", signedOut: false
  };
  const $ = q => document.querySelector(q);
  const esc = v => String(v == null ? "" : v).replace(/[&<>"']/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[c]);

  async function api(method, path, body) {
    const r = await fetch(path, {
      method, credentials: "same-origin",
      headers: { "X-Knura-Request": "1", ...(body ? { "Content-Type": "application/json" } : {}) },
      body: body ? JSON.stringify(body) : undefined
    });
    let data = {};
    try { data = await r.json(); } catch (e) { /* empty answer */ }
    if (r.status === 401) { s.signedOut = true; render(); }
    if (!r.ok) throw new Error(data.error || "knura-link answered " + r.status);
    return data;
  }

  // ---- time ----
  const clock = t => new Date(t).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
  function when(t) {
    const d = new Date(t), now = new Date();
    const day = d.toDateString() === now.toDateString() ? "" :
      new Date(now - 864e5).toDateString() === d.toDateString() ? "Yesterday " : d.toLocaleDateString([], { month: "short", day: "numeric" }) + " ";
    return day + clock(t);
  }
  function span(t) {
    const m = Math.max(0, Math.round((Date.now() - new Date(t)) / 60000));
    if (m < 1) return "just now";
    if (m < 60) return m + " min";
    const h = Math.floor(m / 60);
    if (h < 24) return h + " h " + (m % 60) + " min";
    const d = Math.floor(h / 24);
    return d + (d === 1 ? " day " : " days ") + (h % 24) + " h";
  }

  // ---- shared bits ----
  function pill() {
    const st = s.st, p = $("#conn");
    if (!st) { p.innerHTML = '<i class="dot"></i>Loading'; return; }
    const map = {
      unpaired: ["", "Not paired"], connecting: ["warn", "Connecting"], connected: ["ok", "Connected"],
      offline: ["bad", "Disconnected"], refused: ["bad", "Refused"]
    };
    const [dot, text] = map[st.state] || ["", st.state];
    p.innerHTML = `<i class="dot ${dot}"></i>${text}`;
  }
  const foot = () => `<div class="foot">knura-link ${esc(s.st.version)} · settings in <span class="mono">${esc(s.st.folder)}</span></div>`;
  const server = () => s.st.server || "your account";

  function conRow(c) {
    const t = s.test[c.id];
    const last = c.last && !t ? `<div>Last ${c.last.test ? "test" : "action"} ${when(c.last.time)}: ${c.last.outcome === "delivered" ? "answered" : esc(c.last.outcome)}${c.last.detail ? " (" + esc(c.last.detail) + ")" : ""}</div>` : "";
    const res = t && !t.run ? `<div class="check ${t.ok ? "ok" : "bad"}" style="margin-top:4px">${t.ok ? "✓" : "✕"} ${esc(t.msg)}</div>` : "";
    const offered = s.st.paired && !(s.st.offered || []).includes(c.id) ? `<div>Not offered to the dashboard (dashboard.connectors)</div>` : "";
    return `<div class="cn"><span class="opt ic" style="padding:0;width:32px;height:32px;display:grid;place-items:center;cursor:default">${ICON[c.type]}</span>
      <div class="meta"><b>${esc(c.id)}</b><div>${KIND[c.type]} · ${esc(c.url)}</div>${offered}${last}${res}</div>
      <button class="btn" data-test="${esc(c.id)}" ${t && t.run ? "disabled" : ""}>${t && t.run ? '<i class="spin"></i>Sending' : "Send a test"}</button>
      <button class="btn ghost" data-del="${esc(c.id)}" aria-label="Remove ${esc(c.id)}">Remove</button></div>`;
  }

  function errLine() { return s.err ? `<p class="err" role="alert">${esc(s.err)}</p>` : ""; }

  // ---- the setup steps ----
  function stepPair() {
    const st = s.st, paired = st.paired;
    const valid = s.code.startsWith("knura://link?");
    return `<h1>Pair with your account</h1><p class="lead">On your account's dashboard, open <b>Connections</b>, then <b>Home links</b>, and press <b>Add home link</b>. Paste the code it shows here. It's shown once and works once.</p>
    <div class="card"><label class="fl" for="code" style="margin-top:0">Pairing code</label>
    <textarea class="in ${paired ? "okk" : ""}" id="code" spellcheck="false" autocomplete="off" placeholder="knura://link?url=…" ${paired ? "disabled" : ""}>${paired ? "" : esc(s.code)}</textarea>
    <div id="code-msg">${codeMsg(paired)}</div>
    ${errLine()}
    <div class="row wrap" style="margin-top:12px"><span class="sp"></span>
    ${paired ? `<span class="check ok" style="margin:0">✓ Paired</span>` : `<button class="btn" id="pair" ${valid && !s.busy ? "" : "disabled"}>${s.busy === "pair" ? '<i class="spin"></i>Pairing…' : "Pair"}</button>`}</div>
    ${paired ? `<div class="check ok">✓ Paired with ${esc(server())}, account <span class="mono">${esc(st.owner)}</span></div>
      <div class="check ${st.state === "connected" ? "ok" : st.state === "connecting" ? "" : "bad"}">${st.state === "connected" ? "✓ Connected; waiting for taps" : st.state === "connecting" ? '<i class="spin"></i>Connecting…' : "✕ " + esc(st.why || "Not connected yet")}</div>` : ""}</div>
    <p class="note">Rather type it? <code>knura-link pair</code> works in a terminal too.</p>`;
  }

  function codeMsg(paired) {
    return s.code && !s.code.startsWith("knura://link?") && !paired ? `<p class="err">That isn't a home link code. It starts with knura://link?</p>`
      : `<p class="help">The code holds this home link's login, so it's saved in a file only you can read.</p>`;
  }
  function hookMsg() {
    const h = s.form.hookid;
    return h && !/^[A-Za-z0-9_-]{32,128}$/.test(h) ? `<p class="err">Webhook IDs here are 32 to 128 letters, digits, '_' or '-'; ${h.length} characters so far. Press Make one for a safe ID.</p>`
      : `<p class="help">In Home Assistant: Settings, Automations, new automation, trigger <b>Webhook</b>, paste this ID, and leave "Only accessible from the local network" on.</p>`;
  }

  function stepConnect() {
    const f = s.form, k = s.add, cons = s.st.connectors;
    const fields = k === "homeassistant" ? `<label class="fl" for="f-url">Home Assistant's address</label>
      <div class="row"><input class="in" id="f-url" value="${esc(f.url)}" placeholder="http://192.168.1.50:8123" autocomplete="off"><button class="btn" id="find" ${s.busy === "find" ? "disabled" : ""}>${s.busy === "find" ? '<i class="spin"></i>Looking' : "Find it"}</button></div>
      ${s.found === true ? `<p class="help" style="color:var(--ok)">✓ Found Home Assistant at ${esc(f.url)}</p>` : s.found === false ? `<p class="help">Couldn't find it at the usual addresses. Type its address, like http://192.168.1.50:8123.</p>` : `<p class="help">Usually its IP address and port 8123.</p>`}
      <label class="fl" for="f-hook">Webhook ID from your automation</label>
      <div class="row"><input class="in mono" id="f-hook" value="${esc(f.hookid)}" placeholder="32 to 128 letters and digits" autocomplete="off"><button class="btn" id="mk">Make one</button></div>
      <div id="hook-msg">${hookMsg()}</div>
      <div class="card sunk" style="margin:14px 0 0"><div class="row wrap"><div style="flex:1;min-width:200px"><h2>Example automations</h2><p class="help" style="margin-top:2px">Ready-made Home Assistant automations to copy from docs.knura.io. Put the webhook ID above where the example asks for it.</p></div><a class="btn" href="${DOCS}/reference/home-assistant-automations" target="_blank" rel="noopener noreferrer">Open the examples</a></div></div>`
      : k === "matter" ? `<label class="fl" for="f-url">Matter bridge address</label><input class="in" id="f-url" value="${esc(f.url)}" autocomplete="off">
      <p class="help">knurgn-matter on this computer. A shared secret is made for you; copy it into knurgn-matter's settings.</p>
      <div class="card sunk" style="margin:14px 0 0"><div class="row wrap"><div style="flex:1;min-width:200px"><h2>Matter bridge guide</h2><p class="help" style="margin-top:2px">Setting up knurgn-matter and adding its sensors to Apple Home, Google Home or Alexa, with an example settings file.</p></div><div class="row wrap" style="gap:8px"><a class="btn" href="${DOCS}/actions/matter" target="_blank" rel="noopener noreferrer">Open the guide</a><a class="btn ghost" href="${DOCS}/reference/knurgn-matter-properties" target="_blank" rel="noopener noreferrer">Example settings</a></div></div></div>`
      : k === "ntfy" ? `<label class="fl" for="f-url">ntfy server</label><input class="in" id="f-url" value="${esc(f.url)}" autocomplete="off">
      <p class="help">ntfy.sh is free. A long random topic is made for you; subscribe to it in the ntfy app on your phone. Alerts carry the tag's name and the time, never its ID or tap link.</p>
      <div class="card sunk" style="margin:14px 0 0"><div class="row wrap"><div style="flex:1;min-width:200px"><h2>Phone alerts guide</h2><p class="help" style="margin-top:2px">Changing the title, message, priority and icon, locked topics, and running your own ntfy server.</p></div><a class="btn" href="${DOCS}/actions/ntfy" target="_blank" rel="noopener noreferrer">Open the guide</a></div></div>`
      : `<label class="fl" for="f-url">Address to POST to</label><input class="in" id="f-url" value="${esc(f.url)}" placeholder="https://hooks.example.com/knura" autocomplete="off">
      <p class="help">https:// for anything outside your home. Each tap is signed the Standard Webhooks way; a <span class="mono">whsec_</span> secret is made for you.</p>
      <div class="card sunk" style="margin:14px 0 0"><div class="row wrap"><div style="flex:1;min-width:200px"><h2>Webhook examples</h2><p class="help" style="margin-top:2px">What each tap sends, and example code for checking the signature on your server.</p></div><div class="row wrap" style="gap:8px"><a class="btn" href="${DOCS}/actions/webhooks" target="_blank" rel="noopener noreferrer">Open the guide</a><a class="btn ghost" href="${DOCS}/actions/check-a-webhook-signature" target="_blank" rel="noopener noreferrer">Check a signature</a></div></div></div>`;
    const ntfy = s.secret && s.secret.type === "ntfy";
    const secret = s.secret ? `<div class="card" style="border-color:var(--ok)"><h2>${ntfy ? "Subscribe to " + esc(s.secret.id) + "'s topic now" : "Copy " + esc(s.secret.id) + "'s signing secret now"}</h2>
      <p class="help">${ntfy ? "In the ntfy app, tap +, and type this topic. Anyone who knows it can read your alerts, so keep it to yourself." : s.secret.type === "matter" ? "Put it in knurgn-matter's settings." : "Your server uses it to check each tap's signature."} It's saved on this computer, but this page won't show it again.</p>
      <div class="secret"><code id="secret-text">${esc(s.secret.value)}</code><button class="btn" id="copy-secret">Copy</button><button class="btn ghost" id="done-secret">Done</button></div></div>` : "";
    return `<h1>Add what taps can do</h1><p class="lead">A <b>connector</b> is something a verified tap can start. Add one or more; then on your dashboard, each tag's <b>When it's tapped</b> lists them by name.</p>
    ${secret}
    ${cons.length ? `<div class="card">${cons.map(conRow).join("")}</div>` : ""}
    <div class="card"><h2 style="margin-bottom:12px">${cons.length ? "Add another" : "Add a connector"}</h2>
    <div class="opts" role="group" aria-label="Kind">${Object.keys(KIND).map(x => `<button class="opt" data-kind="${x}" aria-pressed="${x === k}"><span class="ic">${ICON[x]}</span><b>${KIND[x]}</b><span>${BLURB[x]}</span></button>`).join("")}</div>
    <label class="fl" for="f-id">Name</label><input class="in mono" id="f-id" value="${esc(f.id)}" placeholder="kitchen" autocomplete="off"><p class="help">Lowercase letters, digits and dashes. This is the name the dashboard shows.</p>
    ${fields}
    ${errLine()}
    <div class="row" style="margin-top:14px"><span class="sp"></span><button class="btn" id="addc" ${okForm() && !s.busy ? "" : "disabled"}>${s.busy === "add" ? '<i class="spin"></i>Adding' : "Add " + KIND[k]}</button></div></div>`;
  }
  function okForm() {
    const f = s.form;
    if (!/^[a-z0-9][a-z0-9-]{0,63}$/.test(f.id || "") || s.st.connectors.some(c => c.id === f.id)) return false;
    if (!f.url) return false;
    if (s.add === "homeassistant") return /^[A-Za-z0-9_-]{32,128}$/.test(f.hookid || "");
    return true;
  }

  function term(lines) {
    return `<div class="term" id="term">${lines.map(l => {
      const cls = / ERROR /.test(l) ? "b" : / WARN /.test(l) ? "w" : /\bconnected to\b|answered|delivered/.test(l) ? "g" : "";
      return cls ? `<span class="${cls}">${esc(l)}</span>` : esc(l);
    }).join("\n") || "No log lines yet."}</div>`;
  }

  function stepTap() {
    const st = s.st, ids = st.connectors.map(c => c.id).join(", ") || "your connectors";
    const tapped = s.tapsAtStart != null && st.tapCount > s.tapsAtStart;
    return `<h1>Try a tap</h1><p class="lead">The last step happens on your dashboard: open a tag, and under <b>When it's tapped</b> switch on <b>${esc(ids)}</b>. Then tap that tag with your phone.</p>
    <div class="card"><div class="row"><h2 style="flex:1">${tapped ? "Got your tap" : "Waiting for a tap"}</h2>${tapped ? '<span class="pill"><i class="dot ok"></i>Received</span>' : '<i class="spin"></i>'}</div>
    ${term(s.lines.slice(-8))}</div>
    <div class="card sunk"><h2>This computer</h2><table style="margin-top:10px"><tr><td class="muted">Settings</td><td class="mono">${esc(st.folder)}</td></tr><tr><td class="muted">Setup page</td><td class="mono">${esc(st.page)}</td></tr><tr><td class="muted">Open ports</td><td>None. It dials out.</td></tr></table>
    <p class="help">The home link only works while knura-link runs. To open this page again later, run <code>knura-link open</code>.</p></div>`;
  }

  // ---- after setup ----
  function status() {
    const st = s.st;
    const tabs = [["home", "Status"], ["cons", "Connectors"], ["logs", "Logs"], ["set", "Settings"]];
    let body = "";
    if (s.tab === "home") {
      const down = st.state === "offline" || st.state === "refused";
      const banner = down ? `<div class="card" style="border-color:var(--bad)"><div class="row"><i class="dot bad"></i><h2 style="flex:1">${st.state === "refused" ? esc(server()) + " refused this home link" : "Can't reach " + esc(server())}</h2><button class="btn" id="retry">Try now</button></div>
        <p class="help">${st.state === "refused" ? "It may have been removed on the dashboard. Pair it again in Settings with a new code." : (st.why ? esc(st.why[0].toUpperCase() + st.why.slice(1)) + " at " : "Lost the connection at ") + clock(st.since) + ". It keeps trying by itself. Taps made meanwhile are not run later. Check this computer's internet connection."}</p></div>` : "";
      const conn = st.state === "connected" ? ["Connected", "for " + span(st.since)] : st.state === "connecting" ? ["Connecting", "since " + clock(st.since)] : st.state === "unpaired" ? ["Not paired", "pair in Settings"] : ["Offline", "since " + clock(st.since)];
      const rows = st.taps.map(t => {
        const ran = Object.keys(t.results);
        const bad = ran.filter(id => t.results[id].outcome !== "delivered");
        const result = !ran.length ? `<span class="pill"><i class="dot"></i>Nothing ran</span>`
          : bad.length ? `<span class="pill"><i class="dot bad"></i>${esc(bad.join(", "))} ${esc(t.results[bad[0]].outcome)}</span>` : `<span class="pill"><i class="dot ok"></i>Done</span>`;
        return `<tr><td>${when(t.time)}</td><td>${esc(t.name || t.uid)}</td><td>${esc(ran.join(", ") || "–")}</td><td>${result}</td></tr>`;
      }).join("");
      body = `${banner}<div class="stat"><div class="card"><b>${conn[0]}</b><span>${conn[1]}</span></div><div class="card"><b>${st.tapCount}</b><span>taps since it started</span></div><div class="card"><b>${st.connectors.length}</b><span>connectors</span></div><div class="card"><b>${st.failedCount}</b><span>failed actions since it started</span></div></div>
      <div class="card"><h2 style="margin-bottom:10px">Recent taps</h2>${rows ? `<div class="scroll"><table><tr><th>When</th><th>Tag</th><th>Ran</th><th>Result</th></tr>${rows}</table></div>` : `<p class="help">No taps since knura-link started ${when(st.started)}.</p>`}</div>`;
    }
    if (s.tab === "cons") body = `${s.st.connectors.length ? `<div class="card">${s.st.connectors.map(conRow).join("")}</div>` : `<div class="card"><p class="help">No connectors yet.</p></div>`}${errLine()}<button class="btn" id="addmore">Add a connector</button>`;
    if (s.tab === "logs") body = `<div class="card"><div class="row"><h2 style="flex:1">Logs</h2><button class="btn" id="copy-logs">Copy</button></div>${term(s.lines)}<p class="help">The latest ${s.lines.length} lines since knura-link started. Tokens and secrets are hidden.</p></div>`;
    if (s.tab === "set") body = `<div class="card"><table>${st.paired ? `<tr><td class="muted">Account</td><td class="mono">${esc(st.owner)}</td></tr><tr><td class="muted">Server</td><td class="mono">${esc(server())}</td></tr>` : `<tr><td class="muted">Account</td><td>Not paired</td></tr>`}
      <tr><td class="muted">Settings</td><td class="mono">${esc(st.folder)}</td></tr><tr><td class="muted">Version</td><td>${esc(st.version)}</td></tr></table></div>
      <div class="card"><h2>Pair again</h2><p class="help">Use a new code from the dashboard, for example after removing this home link there. Your connectors stay.</p>
      <textarea class="in" id="repair" spellcheck="false" autocomplete="off" placeholder="knura://link?url=…" style="margin-top:10px">${esc(s.repair)}</textarea>${errLine()}
      <button class="btn" id="repair-go" style="margin-top:10px" ${s.repair.startsWith("knura://link?") && !s.busy ? "" : "disabled"}>${s.busy === "pair" ? '<i class="spin"></i>Pairing…' : "Pair with this code"}</button></div>
      ${st.paired ? `<div class="card"><h2>Unpair</h2><p class="help">Deletes this computer's login. Remove the home link on the dashboard too. Your connectors stay.</p><button class="btn danger" id="unpair" style="margin-top:10px">Unpair this computer</button></div>` : ""}`;
    return `<h1>Home link</h1><p class="lead">Runs your connectors for taps that ${esc(server())} has already verified.</p><div class="tabs" role="tablist">${tabs.map(([k, t]) => `<button role="tab" data-tab="${k}" aria-selected="${s.tab === k}">${t}</button>`).join("")}</div>${body}`;
  }

  function signedOut() {
    return `<h1>Open this page from knura-link</h1><p class="lead">For safety, this page only works in a browser knura-link signed in. On this computer, run:</p>
    <div class="card"><div class="term">knura-link open</div><p class="help">It opens this page, signed in. Each time knura-link restarts, it needs a new sign-in.</p></div>`;
  }

  // ---- drawing ----
  function render() {
    const keep = document.activeElement && document.activeElement.id;
    const pos = keep && document.activeElement.selectionStart;
    pill();
    if (s.signedOut || !s.st) {
      $("#rail").innerHTML = "";
      $("#main").innerHTML = s.signedOut ? signedOut() : `<p class="help"><i class="spin"></i></p>`;
      $("#bar").hidden = true; $(".prog").style.visibility = "hidden";
      return;
    }
    $("#addr").textContent = s.st.page.replace(/^http:\/\//, "").replace(/\/$/, "");
    if (s.view === "stat") {
      $("#rail").innerHTML = `<div class="h">Home link</div>${[["home", "Status"], ["cons", "Connectors"], ["logs", "Logs"], ["set", "Settings"]].map(([k, t]) => `<button class="${s.tab === k ? "on" : ""}" data-tab="${k}">${t}</button>`).join("")}${foot()}`;
      $("#main").innerHTML = status(); $("#bar").hidden = true; $(".prog").style.visibility = "hidden";
    } else {
      $("#bar").hidden = false; $(".prog").style.visibility = "";
      $("#rail").innerHTML = `<div class="h">Set up your home link</div>` + STEPS.map((t, i) =>
        `<button class="${i === s.step ? "on" : ""} ${i < s.step ? "done" : ""}" data-go="${i}" ${i <= s.step ? "" : "disabled"} ${i === s.step ? 'aria-current="step"' : ""}><span class="n">${i < s.step ? "✓" : i + 1}</span>${t}</button>`).join("") + foot();
      $("#progbar").style.width = ((s.step + 1) / STEPS.length * 100) + "%";
      $("#main").innerHTML = [stepPair, stepConnect, stepTap][s.step]();
      $("#back").style.visibility = s.step === 0 ? "hidden" : "";
      const tapped = s.tapsAtStart != null && s.st.tapCount > s.tapsAtStart;
      const can = [s.st.paired, s.st.connectors.length > 0, true][s.step];
      $("#next").disabled = !can;
      $("#next").textContent = s.step === 2 ? (tapped ? "Open status page" : "Skip for now") : "Continue";
      $("#hint").textContent = can ? "" : ["Pair first", "Add one connector"][s.step];
    }
    const t = $("#term"); if (t) t.scrollTop = t.scrollHeight;
    if (keep) {
      const el = document.getElementById(keep);
      if (el && el.tagName !== "BUTTON") { el.focus(); if (pos != null && el.setSelectionRange) try { el.setSelectionRange(pos, pos); } catch (e) { /* not a text field */ } }
    }
  }

  let pressing = false;
  document.addEventListener("pointerdown", () => { pressing = true; });
  document.addEventListener("pointerup", () => { setTimeout(() => { pressing = false; }, 0); });

  async function refresh() {
    try {
      s.st = await api("GET", "/api/status");
      if (s.view === "stat" && s.tab === "logs" || s.view === "wiz" && s.step === 2) s.lines = (await api("GET", "/api/logs")).lines;
      s.signedOut = false;
    } catch (e) { if (!s.signedOut) console.warn(e.message); return; }
    if (s.view == null) {
      s.view = s.st.paired && s.st.connectors.length ? "stat" : "wiz";
      if (s.st.paired) s.step = 1;
    }
    // Don't redraw under someone typing.
    const a = document.activeElement;
    if (pressing || a && (a.tagName === "INPUT" || a.tagName === "TEXTAREA")) { pill(); return; }
    render();
  }

  // ---- actions ----
  async function act(name, fn) {
    s.busy = name; s.err = ""; render();
    try { await fn(); } catch (e) { s.err = e.message; }
    s.busy = ""; await refresh(); render();
  }

  function confirmBox(title, text, yes, onYes) {
    $("#dialog").innerHTML = `<div class="dialog" role="dialog" aria-modal="true" aria-labelledby="dlg-t"><div class="card"><h2 id="dlg-t">${esc(title)}</h2><p class="help">${esc(text)}</p>
      <div class="row" style="margin-top:14px"><span class="sp"></span><button class="btn ghost" id="dlg-no">Cancel</button><button class="btn danger" id="dlg-yes">${esc(yes)}</button></div></div></div>`;
    $("#dlg-no").onclick = () => { $("#dialog").innerHTML = ""; };
    $("#dlg-yes").onclick = () => { $("#dialog").innerHTML = ""; onYes(); };
    $("#dlg-no").focus();
  }

  function copy(text, button) {
    navigator.clipboard.writeText(text).then(() => { button.textContent = "Copied"; }, () => { button.textContent = "Select and copy"; });
  }

  document.addEventListener("input", e => {
    const id = e.target.id;
    if (id === "code") { s.code = e.target.value.trim(); const b = $("#pair"); if (b) b.disabled = !s.code.startsWith("knura://link?"); $("#code-msg").innerHTML = codeMsg(false); return; }
    if (id === "repair") { s.repair = e.target.value.trim(); const b = $("#repair-go"); if (b) b.disabled = !s.repair.startsWith("knura://link?"); return; }
    const m = { "f-id": "id", "f-url": "url", "f-hook": "hookid" }[id];
    if (m) {
      s.form[m] = e.target.value.trim();
      if (m === "url") s.found = null;
      if (m === "hookid") $("#hook-msg").innerHTML = hookMsg();
      const b = $("#addc"); if (b) b.disabled = !okForm();
    }
  });

  document.addEventListener("click", e => {
    const t = e.target.closest("button"); if (!t) return;
    if (t.dataset.go) { s.step = +t.dataset.go; s.err = ""; render(); return; }
    if (t.dataset.tab) { s.tab = t.dataset.tab; s.err = ""; render(); refresh(); return; }
    if (t.dataset.kind) { s.add = t.dataset.kind; s.form = { ...DEF[s.add] }; s.found = null; s.err = ""; render(); return; }
    if (t.dataset.test) {
      const id = t.dataset.test; s.test[id] = { run: true }; render();
      api("POST", "/api/connectors/" + encodeURIComponent(id) + "/test").then(r => {
        s.test[id] = r.result === "delivered" ? { ok: true, msg: "Answered" + (r.detail ? " (" + r.detail + ")" : "") + ". Check that it did what you expect." }
          : { ok: false, msg: (r.result === "refused" ? "Refused" : "Didn't answer") + (r.detail ? ": " + r.detail : "") + ". Is it on, and is the address right?" };
      }, err => { s.test[id] = { ok: false, msg: err.message }; }).then(() => refresh());
      return;
    }
    if (t.dataset.del) {
      const id = t.dataset.del;
      confirmBox("Remove " + id + "?", "Taps stop running it, and its secret is deleted from this computer. Take it off your tags on the dashboard too.", "Remove",
        () => act("del", () => api("DELETE", "/api/connectors/" + encodeURIComponent(id)).then(() => { delete s.test[id]; })));
      return;
    }
    switch (t.id) {
      case "pair": act("pair", async () => { await api("POST", "/api/pair", { code: s.code }); s.code = ""; }); break;
      case "repair-go": act("pair", async () => { await api("POST", "/api/pair", { code: s.repair }); s.repair = ""; s.tab = "home"; }); break;
      case "unpair": confirmBox("Unpair this computer?", "It deletes this computer's login, so taps stop reaching it. Your connectors stay, ready for a new code.", "Unpair",
        () => act("unpair", () => api("POST", "/api/unpair"))); break;
      case "retry": act("retry", () => api("POST", "/api/reconnect")); break;
      case "find": act("find", async () => { const r = await api("POST", "/api/find-home-assistant"); if (r.url) { s.form.url = r.url; s.found = true; } else s.found = false; }); break;
      case "mk": s.form.hookid = "knura-" + Array.from(crypto.getRandomValues(new Uint8Array(16)), b => b.toString(16).padStart(2, "0")).join(""); render(); break;
      case "addc": {
        const f = s.form, type = s.add;
        let url = f.url;
        if (!/^[a-z]+:\/\//i.test(url)) url = (type === "webhook" || type === "ntfy" ? "https://" : "http://") + url;
        act("add", async () => {
          const r = await api("POST", "/api/connectors", { type, id: f.id, url, secret: type === "homeassistant" ? f.hookid : null });
          s.secret = type !== "homeassistant" && r.secret ? { id: f.id, type, value: r.secret } : null;
          s.form = { ...DEF[type], id: "" }; s.found = null;
        });
        break;
      }
      case "copy-secret": copy(s.secret.value, t); break;
      case "done-secret": s.secret = null; render(); break;
      case "copy-logs": copy(s.lines.join("\n"), t); break;
      case "addmore": s.view = "wiz"; s.step = 1; s.err = ""; render(); scrollTo(0, 0); break;
      case "next":
        s.err = "";
        if (s.step < 2) { s.step++; if (s.step === 2) s.tapsAtStart = s.st.tapCount; refresh(); }
        else { s.view = "stat"; s.tab = "home"; }
        render(); scrollTo(0, 0); break;
      case "back": if (s.step > 0) { s.step--; s.err = ""; render(); } break;
    }
  });
  document.addEventListener("keydown", e => { if (e.key === "Escape" && $("#dialog").innerHTML) $("#dialog").innerHTML = ""; });

  s.view = null;
  refresh();
  setInterval(() => { if (!document.hidden && !s.busy) refresh(); }, 2500);
})();
