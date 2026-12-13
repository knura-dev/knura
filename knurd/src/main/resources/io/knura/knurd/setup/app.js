// Knura setup page. Served by knurd on the admin port; talks only to knurd's admin API (docs/setup-api.md).
// No libraries and nothing from the internet. Every request carries X-Knura-Request: 1.
"use strict";
(function () {
const P = {
  home:'M4 10.5L12 4l8 6.5V19a1.5 1.5 0 0 1-1.5 1.5H15v-6H9v6H5.5A1.5 1.5 0 0 1 4 19z',
  tag:'M3.5 12V5.5a2 2 0 0 1 2-2H12l8.5 8.5-8.5 8.5zM8 8h.01',
  plug:'M9 2v6M15 2v6M6 8h12v4a6 6 0 0 1-12 0zM12 18v4',
  card:'M5 5h14a2.5 2.5 0 0 1 2.5 2.5v9A2.5 2.5 0 0 1 19 19H5a2.5 2.5 0 0 1-2.5-2.5v-9A2.5 2.5 0 0 1 5 5zM2.5 10h19',
  shield:'M12 3l7 3v5c0 4.5-3 8.2-7 10-4-1.8-7-5.5-7-10V6zM8.8 12l2.2 2.2 4.2-4.4',
  out:'M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M9 8l-4 4 4 4M5 12h10',
  bell:'M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9M10 20a2.2 2.2 0 0 0 4 0',
  sun:'M12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6L7 7M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8z',
  moon:'M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z',
  gear:'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z', chev:'M9 6l6 6-6 6', help:'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.6v.6M12 17h.01',
  plus:'M12 5v14M5 12h14', check:'M5 12.5l4.5 4.5L19 7.5', back:'M15 18l-6-6 6-6', x:'M6 6l12 12M18 6L6 18',
  phone:'M8.5 2h7A2.5 2.5 0 0 1 18 4.5v15a2.5 2.5 0 0 1-2.5 2.5h-7A2.5 2.5 0 0 1 6 19.5v-15A2.5 2.5 0 0 1 8.5 2zM11 18h2',
  house:'M3 11l9-7 9 7M5 10v10h14V10',
  link:'M10 14a3.5 3.5 0 0 0 5 0l3-3a3.5 3.5 0 0 0-5-5l-.5.5M14 10a3.5 3.5 0 0 0-5 0l-3 3a3.5 3.5 0 0 0 5 5l.5-.5',
  bolt:'M13 3L5 13.5h6L10 21l8-10.5h-6z', matter:'M12 3v6M12 15v6M3 12h6M15 12h6',
  key:'M8 11a4.5 4.5 0 1 0 0 9 4.5 4.5 0 0 0 0-9zM11.5 11.5L21 2M17 6l3 3M14.5 8.5l2 2',
  copy:'M9 9h11v11H9zM5 15H4V4h11v1', download:'M12 3v12M7 10l5 5 5-5M4 21h16',
  search:'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4',
  nfc:'M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17zM9 9.5a4 4 0 0 1 0 5M6.8 7.3a7 7 0 0 1 0 9.4',
  edit:'M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4',
  door:'M5 21V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16M3 21h18M15 12h.01',
  garage:'M3 21V9l9-5 9 5v12M7 21v-8h10v8M7 16h10',
  office:'M4 6h16v10H4zM9 20h6M12 16v4',
  pantry:'M5 3h14v18H5zM5 12h14M9 7.5h.01M9 16.5h.01',
  lamp:'M9 21h6M12 21v-6M7 9l5-6 5 6zM12 9v6',
  car:'M5 16h14l-1.5-6h-11zM7 16v3M17 16v3M7.5 13h.01M16.5 13h.01',
  bed:'M3 18V8M3 14h18v4M21 18v-6a2 2 0 0 0-2-2h-8v4',
  gate:'M4 21V5M20 21V5M4 9h16M4 15h16M9 9v6M15 9v6',
  mail:'M3 6h18v12H3zM3 7l9 6 9-6',
  lock:'M6 11h12v10H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3',
  eye:'M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z',
  eyeoff:'M3 3l18 18M10.6 5.1A10.6 10.6 0 0 1 12 5c6.4 0 10 7 10 7a17 17 0 0 1-3.2 4M6.6 6.6A17 17 0 0 0 2 12s3.6 7 10 7a10 10 0 0 0 5.4-1.6M9.9 9.9a3 3 0 0 0 4.2 4.2',
  finger:'M12 11v4M8.2 8.6A5 5 0 0 1 17 11.5v1.5a10 10 0 0 1-1 4.5M7 12v1a8 8 0 0 1-1.5 4.5M12 3a8 8 0 0 0-8 8v2M20 11.5V13M12 19a12 12 0 0 0 1-4',
  coffee:'M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 11h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3'
};
P.globe = 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9s-1.3 6.4-3.8 9c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z';
P.usb = 'M12 2v14M9 5l3-3 3 3M7 9v3l5 3 5-3V9M12 16a2.5 2.5 0 1 0 0 5 2.5 2.5 0 0 0 0-5z';
P.file = 'M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8zM14 3v5h5M9 13h6M9 17h4';
P.next = 'M9 18l6-6-6-6'; P.reset = 'M4 12a8 8 0 1 0 2.4-5.7M4 4v4h4';
P.kitchen = 'M7 3v8M5 3v4a2 2 0 0 0 4 0V3M7 11v10M17 3c-2 1.5-3 4-3 7h3v11';
P.sofa = 'M4 11V8a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v3M2 13a2 2 0 0 1 4 0v2h12v-2a2 2 0 0 1 4 0v5H2zM5 18v2M19 18v2';
P.box = 'M3 7l9-4 9 4v10l-9 4-9-4zM3 7l9 4 9-4M12 11v10';
P.info = 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v5M12 8h.01';
P.warn = 'M12 3L2 20h20zM12 10v4M12 17h.01';
P.web = 'M4 6h16v12H4zM4 9h16M8 13l-2 2 2 2M16 13l2 2-2 2';
P.ha = 'M12 3L3 11v10h18V11zM12 21v-6M12 15l-3-3M12 15l3-2.5';
P.restore = 'M3 12a9 9 0 1 0 3-6.7L3 8M3 3v5h5M12 8v4l3 2';
P.cloud = 'M7 18a4.5 4.5 0 0 1-.6-9A6 6 0 0 1 18 9.5a4 4 0 0 1-.5 8.5z';
P.terminal = 'M4 5h16v14H4zM8 10l2 2-2 2M12 14h4';
P.book = 'M4 4h6a2 2 0 0 1 2 2v14a2 2 0 0 0-2-2H4zM20 4h-6a2 2 0 0 0-2 2v14a2 2 0 0 1 2-2h6z';

const ico = (n, s = 20, w = 1.8) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${P[n] || P.info}"/></svg>`;
const MARK = (s = 30, anim = false) => `<svg class="${anim ? 'mk' : ''}" width="${s}" height="${s}" viewBox="0 0 32 32" role="img" aria-label="Knura"><rect x="2" y="2" width="28" height="28" rx="8" fill="none" stroke="var(--accent)" stroke-width="2.2"/><rect x="8.5" y="8.5" width="15" height="15" rx="4.5" fill="none" stroke="var(--accent)" stroke-width="2"/><rect x="12.75" y="12.75" width="6.5" height="6.5" rx="1.8" fill="var(--fg)"/></svg>`;
const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const DOCS = 'https://docs.knura.io';

const STEPS = ['Welcome', 'Recovery kit', 'Reach from phones', 'Phone or reader', 'First tag', 'First action', 'All set'];
const ICONS = [['door', 'Front door'], ['kitchen', 'Kitchen'], ['sofa', 'Living room'], ['bed', 'Bedroom'], ['garage', 'Garage'], ['office', 'Office'], ['pantry', 'Pantry'], ['car', 'Car'], ['box', 'Storage'], ['lamp', 'Lamp'], ['mail', 'Mailbox'], ['gate', 'Gate']];

// ---------- state ----------
let S = {
  screen: 'loading', start: 'new', session: null, settings: null, status: null, tags: [], connections: [], reach: null,
  name: '', pw: '', pw2: '', scode: '', showpw: false, busy: false, err: '',
  priorKit: null, words: [], fileDone: false, sheetDone: false, c2: '', c5: '', redoBackup: false,
  dev: null, phoneName: 'my-phone', pair: null, reachMode: 'ts', ts: null, haDo: 'notify', haLight: 'light.living_room', funnelFix: null, ownurl: '', tapIssue: null,
  tagSince: null, tag: null, tagname: 'Front door', tagicon: 'door', tapped: false,
  act: null, actUrl: '', secret: null, sub: null, connId: null, tested: false,
};
let timers = [], seen = new Set(), dir = 'fwd', lastKey = null;
const store = {
  get(k) { try { return localStorage.getItem('knura.setup.' + k); } catch (e) { return null; } },
  set(k, v) { try { localStorage.setItem('knura.setup.' + k, v); } catch (e) { /* private window */ } },
};
function an(key, cls = 'rise') { if (seen.has(key)) return ''; seen.add(key); return ' ' + cls; }
function later(fn, ms) { const t = setTimeout(fn, ms); timers.push(t); return t; }
function clearTimers() { timers.forEach(clearTimeout); timers = []; }
function toast(t) { const el = document.getElementById('toast'); el.innerHTML = ico('check', 14, 2.4) + esc(t); el.classList.add('show'); clearTimeout(toast.t); toast.t = setTimeout(() => el.classList.remove('show'), 3000); }

// ---------- API ----------
async function api(method, path, body) {
  const opts = { method, credentials: 'same-origin', headers: { 'X-Knura-Request': '1' } };
  if (body !== undefined) { opts.headers['Content-Type'] = 'application/json'; opts.body = JSON.stringify(body); }
  let r;
  try { r = await fetch(path, opts); } catch (e) { return { ok: false, status: 0, json: { detail: 'Knura isn’t answering. Is it still running?' } }; }
  let json = null;
  if ((r.headers.get('Content-Type') || '').includes('json')) { try { json = await r.json(); } catch (e) { /* empty */ } }
  if (r.status === 401 && typeof S.screen === 'number' && path !== '/v1/session' && path !== '/v1/password') { S.screen = 'signin'; render(); }
  return { ok: r.ok, status: r.status, json, res: r };
}
const why = r => (r.json && r.json.detail) ? (r.json.detail.charAt(0).toUpperCase() + r.json.detail.slice(1)).replace(/[.!?]*$/, '.') : 'Something went wrong (' + r.status + ').';

async function download(path, body, fallbackName) {
  const r = await api('POST', path, body);
  if (!r.ok) return r;
  const blob = await r.res.blob();
  const cd = r.res.headers.get('Content-Disposition') || '';
  const m = /filename="([^"]+)"/.exec(cd);
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob); a.download = m ? m[1] : fallbackName;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 30000);
  return { ok: true, name: a.download };
}

async function loadAll() {
  const [st, set, tg, cn] = await Promise.all([api('GET', '/v1/status'), api('GET', '/v1/settings'), api('GET', '/v1/tags'), api('GET', '/v1/connections')]);
  if (st.ok) S.status = st.json;
  if (set.ok) { S.settings = set.json; if (!S.name) S.name = set.json.name || 'Knura home'; }
  if (tg.ok) S.tags = tg.json.tags;
  if (cn.ok) S.connections = cn.json.connections;
}

function pick6() {
  const list = window.KNURA_WORDS, out = [], b = new Uint16Array(6);
  crypto.getRandomValues(b);
  for (let i = 0; i < 6; i++) out.push(list[b[i] & 2047]); // 65536 is a multiple of 2048, so every word is equally likely
  return out;
}
const backupDone = () => S.status && S.status.backup && S.status.backup.file && S.status.backup.sheet;
const day = iso => iso ? new Date(iso).toLocaleDateString() : '';

// The page shares the dashboard's light or dark choice (same address, so the same browser storage).
const curTheme = () => document.documentElement.dataset.theme || (matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark');
function setTheme(t) { document.documentElement.dataset.theme = t; try { localStorage.setItem('knura.dashboard.theme', t); } catch (e) { /* private window */ } }
try { const t = localStorage.getItem('knura.dashboard.theme'); if (t === 'light' || t === 'dark') document.documentElement.dataset.theme = t; } catch (e) { /* private window */ }

// An in-page question instead of the browser's confirm() box. onOk runs only when the person presses the main button.
function ask(title, body, okLabel, onOk) {
  const box = document.getElementById('dialog');
  box.innerHTML = `<div class="scrim" data-close="1"><div class="dlg" role="dialog" aria-modal="true" aria-labelledby="dlgt"><div class="b"><h3 id="dlgt">${esc(title)}</h3><p class="small fg2">${esc(body)}</p></div><div class="f"><button class="btn" data-close="1">Cancel</button><button class="btn primary" id="dlgok">${esc(okLabel)}</button></div></div></div>`;
  const back = document.activeElement;
  const close = () => { box.innerHTML = ''; if (back && back.focus) back.focus(); };
  box.querySelectorAll('[data-close]').forEach(el => el.addEventListener('click', e => { if (e.target === el) close(); }));
  document.getElementById('dlgok').onclick = () => { box.innerHTML = ''; onOk(); };
  document.getElementById('dlgok').focus();
}

// ---------- screens ----------
function opt(field, val, icon, title, sub, badge) {
  const on = S[field] === val;
  return `<button class="opt" role="radio" data-set="${field}" data-val="${val}" aria-checked="${on}"><span class="ic">${ico(icon, 16)}</span><span class="t"><b>${title}${badge ? ` <span class="pill">${badge}</span>` : ''}</b><span class="d">${sub}</span></span><span class="radio"></span></button>`;
}
const head = (n, title, lead) => `<div><div class="kick">Step ${n} of 7</div><h1>${title}</h1><p class="lead">${lead}</p></div>`;
const errLine = () => S.err ? `<p class="err" role="alert">${esc(S.err)}</p>` : '';

function hello() {
  return `<div class="center"><div class="card panel${an('hello', 'enter')}">
  <div>${MARK(32)}</div>
  <div><div class="kick">Knura on this computer</div><h1>Let’s set up Knura</h1><p class="lead">Knura checks every tap on your tags and makes things happen at home. This takes about 20 minutes, and you can stop and come back at any time.</p></div>
  <div class="stack" role="radiogroup" aria-label="How do you want to start?">
    ${opt('start', 'new', 'tag', 'Set up a new Knura', 'Start fresh with new tags.', 'Most people')}
    ${opt('start', 'restore', 'restore', 'Restore from a recovery kit', 'On a new computer, or after a crash.')}
    ${opt('start', 'hosted', 'cloud', 'I’d rather not keep a computer on', 'A hosted account checks taps for you.')}
  </div>
  ${S.start === 'restore' ? `<div class="note${an('rest')}">${ico('terminal', 16)}<div>Restoring from this page is coming soon. For now, stop Knura, then in an empty folder run <code>knurctl backup restore FILE</code> with your backup file, or <code>knurctl backup restore --sheet</code> with your recovery sheet. <a href="${DOCS}/home/keys-backup" target="_blank" rel="noopener">How to restore</a></div></div>` : ''}
  ${S.start === 'hosted' ? `<div class="note${an('host')}">${ico('cloud', 16)}<div>A hosted account needs no computer at home. <a href="${DOCS}/start-here/at-home-or-hosted" target="_blank" rel="noopener">At home or hosted?</a></div></div>` : ''}
  <div class="row"><button class="btn primary lg" data-act="begin" ${S.start === 'new' ? '' : 'disabled'}>Get started ${ico('next', 16, 2)}</button></div>
</div></div>`;
}

function signin() {
  return `<div class="center"><form id="signinForm" class="card panel${an('signin', 'enter')}" novalidate>
  <div>${MARK(32)}</div>
  <div><h1>Sign in to Knura</h1><p class="lead">Use the password you made when you set Knura up.</p></div>
  <div><label class="fl" for="spw">Password</label><input id="spw" class="in" type="password" data-in="pw" autocomplete="current-password" autofocus></div>
  ${errLine()}
  <div class="row"><button class="btn primary lg" type="submit" ${S.busy ? 'disabled' : ''}>${S.busy ? '<span class="spin"></span> ' : ''}Sign in</button></div>
  <p class="small muted">Forgot it? On the Knura computer, delete <code>knurd-admin-password</code> from the settings folder and open this page there to make a new one.</p>
</form></div>`;
}

function strength(p) {
  if (!p) return { w: 0, c: 'var(--track)', t: 'At least 8 characters.' };
  const s = Math.min(p.length, 16) / 16 * 70 + (/[0-9]/.test(p) ? 10 : 0) + (/[^A-Za-z0-9]/.test(p) ? 10 : 0) + (/[A-Z]/.test(p) && /[a-z]/.test(p) ? 10 : 0);
  if (p.length < 8) return { w: 20, c: 'var(--bad)', t: 'Too short. Use at least 8 characters.' };
  if (s < 60) return { w: s, c: 'var(--warn)', t: 'Okay. A longer one is better.' };
  return { w: Math.min(s, 100), c: 'var(--ok)', t: 'Strong.' };
}

function s1() {
  const needPw = !S.session.passwordSet, st = strength(S.pw);
  return `
${head(1, needPw ? 'Name your Knura and protect this page' : 'Name your Knura', 'The name shows in the Knura app on your phone.' + (needPw ? ' The password stops anyone else on your Wi-Fi from changing your settings.' : ''))}
<div class="panel pb stack">
<div><label class="fl" for="name">Name</label><input id="name" class="in" data-in="name" value="${esc(S.name)}" maxlength="40" autocomplete="off"><p class="help">Like “Our house” or “Lake cabin”.</p></div>
${needPw ? `<div class="g2">
  <div><label class="fl" for="pw">Password for this page</label><input id="pw" class="in" type="${S.showpw ? 'text' : 'password'}" data-in="pw" value="${esc(S.pw)}" autocomplete="new-password">
    <div class="meter"><div id="pwm" style="width:${st.w}%;background:${st.c}"></div></div><p id="pwt" class="help">${st.t}</p></div>
  <div><label class="fl" for="pw2">Type it again</label><input id="pw2" class="in" type="${S.showpw ? 'text' : 'password'}" data-in="pw2" value="${esc(S.pw2)}" autocomplete="new-password"><p id="pw2t" class="help" style="margin-top:18px">${S.pw2 ? (S.pw === S.pw2 ? 'Matches.' : 'Doesn’t match yet.') : '&nbsp;'}</p></div>
</div>
<div><button class="btn ghost" data-act="showpw" style="margin-left:-12px">${ico(S.showpw ? 'eyeoff' : 'eye', 16)} ${S.showpw ? 'Hide' : 'Show'} password</button></div>` : ''}
${needPw && S.session.needsSetupCode ? (S.session.setupCodeWaiting ? `<div><label class="fl" for="scode">Setup code</label><input id="scode" class="in mono" data-in="scode" value="${esc(S.scode)}" maxlength="20" autocomplete="off" spellcheck="false" placeholder="ABCD-EFGH-JKMN">
  <p class="help">You’re setting Knura up from another device, so it needs the setup code. It’s in Knura’s log, and in the file <code>knurd-setup-code</code> in Knura’s settings folder. On a Raspberry Pi: <code>sudo cat /var/lib/knura/knurd-setup-code</code></p></div>`
  : `<div class="note warn">${ico('warn', 16)}<div><b>Set the password on the Knura computer itself.</b> Open <code>http://127.0.0.1:8425/setup</code> there. Or restart Knura to get a setup code in its log.</div></div>`) : ''}
${errLine()}
</div>`;
}

function s2() {
  const prior = S.priorKit && !S.redoBackup;
  if (prior) return `
${head(2, 'Your recovery kit', 'Every tag is locked with a key that only this Knura has. You already have a copy of it.')}
<div class="panel list${an('prior')}"><div><span class="st ok">${ico('check', 12, 3)}</span><span class="t"><b>Backed up</b><span>Backup file made ${esc(day(S.status.backup.file))}, recovery sheet made ${esc(day(S.status.backup.sheet))}. Keep them somewhere other than this computer.</span></span><button class="btn" data-act="redo">${ico('reset', 14)} Make a new kit</button></div></div>`;
  const ok2 = S.c2.trim().toLowerCase() === S.words[1], ok5 = S.c5.trim().toLowerCase() === S.words[4];
  return `
${head(2, 'Save your recovery kit', 'Every tag is locked with a key that only this Knura has. If this computer breaks and there’s no copy, your tags can’t be used again. This kit is that copy.')}
<div class="note">${ico('key', 16)}<div><b>Your master key is ready.</b> It never leaves this computer except inside your locked backup and on the sheet you print.</div></div>
<div class="panel"><div class="ph"><h2 style="flex:1">1. Write down your passphrase</h2><button class="btn" data-act="newwords" ${S.fileDone ? 'disabled' : ''}>${ico('reset', 14)} New words</button></div>
  <div class="pb stack"><p class="small muted">It locks the backup file. Write these six words on paper now, in order. You’ll need them to restore.</p>
  <div class="words">${S.words.map((w, i) => `<div class="word"><i>${i + 1}</i>${esc(w)}</div>`).join('')}</div></div></div>
<div class="panel"><div class="ph"><h2>2. Keep two copies somewhere else</h2></div>
  <div class="copy2">
    <div><div><b style="font-weight:500">Backup file</b><p class="small muted">Locked with your passphrase. Copy it to a USB stick or to Google Drive or iCloud, not only this computer.</p></div>
      ${S.fileDone ? `<div class="done-line${an('fdone')}">${ico('check', 14, 2.4)} Downloaded <span class="mono muted s12">${esc(S.fileDone)}</span></div>`
      : `<button class="btn primary" data-act="savefile" ${S.busy ? 'disabled' : ''}>${S.busy === 'file' ? '<span class="spin"></span> Locking…' : ico('download', 14) + ' Download backup'}</button>`}</div>
    <div><div><b style="font-weight:500">Recovery sheet</b><p class="small muted">One page to print and keep with important papers.</p></div>
      ${S.sheetDone ? `<div class="done-line${an('sdone')}">${ico('check', 14, 2.4)} Downloaded. Open it, print it, then delete the file.</div>`
      : `<button class="btn" data-act="sheet" ${S.busy ? 'disabled' : ''}>${S.busy === 'sheet' ? '<span class="spin"></span>' : ico('file', 14)} Download recovery sheet</button>`}</div>
  </div></div>
<div class="panel"><div class="ph"><h2 style="flex:1">3. Check you wrote them down</h2><span class="small muted">Look at your paper, not the screen.</span></div>
  <div class="pb g2">
    <div><label class="fl" for="c2">Word 2</label><input id="c2" class="in mono${ok2 ? ' okk' : ''}" data-in="c2" value="${esc(S.c2)}" autocomplete="off" autocapitalize="off" spellcheck="false"></div>
    <div><label class="fl" for="c5">Word 5</label><input id="c5" class="in mono${ok5 ? ' okk' : ''}" data-in="c5" value="${esc(S.c5)}" autocomplete="off" autocapitalize="off" spellcheck="false"></div>
  </div></div>
${errLine()}`;
}

function tsRow(done, busy, title, sub, doneTxt, action) {
  return `<div><span class="st${done ? ' ok' : ''}">${done ? ico('check', 12, 3) : busy ? '<span class="spin" style="width:12px;height:12px"></span>' : ''}</span><span class="t"><b>${title}</b><span>${done ? doneTxt : sub}</span></span>${done ? '' : action}</div>`;
}
function s3() {
  const r = S.reach, live = r && r.reachable, t = S.ts;
  const installed = t && t.state !== 'NotInstalled', signed = t && t.state === 'Running', funnel = t && t.funnel;
  const saved = S.settings && S.settings.publicUrl;
  let tsBlock = '';
  if (S.reachMode === 'ts') {
    if (!t) tsBlock = `<div class="row small muted"><span class="spin"></span>Looking for Tailscale…</div>`;
    else {
      const signAct = t.loginUrl && /^https:\/\/login\.tailscale\.com\//.test(t.loginUrl)
        ? `<a class="btn primary" href="${esc(t.loginUrl)}" target="_blank" rel="noopener">Sign in</a>`
        : `<span class="small muted">Open the Tailscale app and sign in</span>`;
      const fix = S.funnelFix;
      tsBlock = `<div class="panel list">
  ${tsRow(installed, false, 'Install Tailscale', 'Download it, open it, and come back here. This page notices by itself.', 'Found Tailscale on this computer.', `<a class="btn primary" href="https://tailscale.com/download" target="_blank" rel="noopener">${ico('download', 14)} Download</a>`)}
  ${tsRow(signed, false, 'Sign in to Tailscale', 'Use Google, Microsoft, Apple or GitHub. It’s free for home use.', 'Signed in' + (t.dnsName ? ' as ' + esc(t.dnsName) : '') + '.', installed ? signAct : '')}
  ${tsRow(funnel, S.busy === 'funnel', 'Turn on public access', 'Tailscale Funnel shares only Knura’s tap page, never your settings.', 'On. Knura set it up for you.', `<button class="btn${signed ? ' primary' : ''}" data-act="funnel" ${signed && !S.busy ? '' : 'disabled'}>Turn on</button>`)}
</div>
${fix && !funnel ? `<div class="note warn${an('fix' + (fix.fixUrl || fix.fixCommand || fix.funnelDetail))}">${ico('info', 16)}<div style="flex:1">${fix.fixUrl && /^https:\/\//.test(fix.fixUrl)
  ? `<b>${esc(fix.funnelDetail || 'Tailscale needs your OK first')}.</b> <a href="${esc(fix.fixUrl)}" target="_blank" rel="noopener">Open this Tailscale page</a>, allow it, then press <b>Turn on</b> again.`
  : fix.fixCommand ? `<b>${esc(fix.funnelDetail)}.</b> Run this once in a terminal on this computer, then press <b>Turn on</b> again:<pre class="term">${esc(fix.fixCommand)}</pre>`
  : `<b>Tailscale said:</b> ${esc(fix.funnelDetail || 'no answer')}`}</div></div>` : ''}
${funnel && t.url && saved !== t.url ? `<div class="note${an('use')}">${ico('info', 16)}<div style="flex:1">Tailscale’s address is <b>${esc(t.url)}</b>${saved ? `, but Knura is set to use ${esc(saved)}` : ''}.</div><button class="btn primary" data-act="usets">Use it</button></div>` : ''}`;
    }
  } else {
    tsBlock = `<div class="panel pb"><label class="fl" for="ownurl">Your https address</label><div class="row"><input id="ownurl" class="in mono" data-in="ownurl" placeholder="https://knura.example.com" value="${esc(S.ownurl)}" autocomplete="off" spellcheck="false"><button class="btn primary" data-act="saveurl" ${S.busy ? 'disabled' : ''}>Save</button></div><p class="help">Forward it to this computer, port 8424, with a real HTTPS certificate.</p></div>`;
  }
  return `
${head(3, 'Let phones reach your Knura', 'Each tag holds a link. Wherever someone taps it, their phone needs to reach this computer through the internet. Tailscale does that for free, with nothing to change on your router.')}
<div class="panel route" aria-hidden="true"><span class="node">${ico('phone', 14)} Phone</span><span class="wire"></span>${r && r.resolverOwner ? `<span class="node">${ico('globe', 14)} tap.knura.io</span><span class="wire"></span>` : ''}<span class="node">${ico('house', 14)} ${esc(S.name || 'Knura')}</span></div>
<div class="g2" role="radiogroup" aria-label="How phones reach Knura">
  ${opt('reachMode', 'ts', 'globe', 'Use Tailscale', 'Free. This page walks you through it.', 'Recommended')}
  ${opt('reachMode', 'own', 'web', 'I have my own web address', 'For a domain with its own HTTPS setup.')}
</div>
${tsBlock}
${r && r.publicUrl ? `<div class="stack">
  <label class="fl" style="margin:0">Your Knura’s address</label>
  <div class="urlbox"><span class="u">${esc(r.publicUrl)}</span>${live ? `<span class="ans">${ico('check', 14, 2.4)}Answers</span>` : ''}</div>
  ${live ? `<div class="note ok${an('live')}">${ico('check', 16, 2.2)}<div><b>Your address answers.</b> Phones can reach your Knura. Tags you set up from now on use this address.${r.resolverOwner ? ' They use tap.knura.io links, so they keep working if Knura moves.' : ''}</div></div>`
    : `<div class="note warn">${ico('info', 16)}<div><b>Your address doesn’t answer yet.</b> A new Tailscale address can take up to 15 minutes. You can keep going and check again later.</div></div>`}
  ${r.restart ? `<p class="small muted">Saved. Restart Knura when you finish setup, so tap.knura.io and phone pairing use it too.</p>` : ''}
  <div><button class="btn" data-act="reach">${ico('reset', 14)} Check again</button></div>
</div>` : r ? `<p class="small muted">No address yet. You can skip this step and come back, but phones can’t tap your tags until it’s done.</p>` : ''}
${errLine()}`;
}

function s4() {
  const phones = (S.settings && S.settings.phones) || [];
  return `
${head(4, 'Choose how you’ll set up tags', 'Setting up a tag locks it to this Knura. You can do it with an Android phone or a USB NFC reader plugged into this computer.')}
<div class="g2" role="radiogroup" aria-label="How you’ll set up tags">
  ${opt('dev', 'phone', 'phone', 'My Android phone', 'Uses the phone’s own NFC. Nothing else to buy.', 'No extra hardware')}
  ${opt('dev', 'reader', 'usb', 'A USB reader', 'Like the ACS ACR122U, with knurctl.')}
</div>
${S.dev === 'phone' ? (phones.length ? `<div class="panel list${an('paired')}"><div><span class="st ok">${ico('check', 12, 3)}</span><span class="t"><b>${phones.map(esc).join(', ')} ${phones.length === 1 ? 'is' : 'are'} paired</b><span>This phone can set up tags with your Knura over your home Wi-Fi.</span></span></div></div>`
  : pairBox())
  : S.dev === 'reader' ? `<div class="note">${ico('usb', 16)}<div><b>Plug in your reader.</b> You’ll set each tag up with <code>knurctl provision</code> in your settings folder, then come back here.</div></div>`
  : `<p class="small muted">Using an iPhone? The iPhone app isn’t ready yet, so use a USB reader for now.</p>`}
${S.dev === 'phone' ? errLine() : ''}`;
}

function phoneSlug(v) {
  return String(v).toLowerCase().trim().replace(/[^a-z0-9_-]+/g, '-').replace(/^[-_]+|-+$/g, '').slice(0, 32);
}
function qrSvg(rows, label = 'Pairing code for the Knura app') {
  if (!Array.isArray(rows) || !rows.length || !rows.every(r => typeof r === 'string' && /^[01]+$/.test(r) && r.length === rows.length)) return '';
  const n = rows.length, q = 4;
  let d = '';
  rows.forEach((row, y) => { for (let x = 0; x < n; x++) if (row[x] === '1') d += `M${x + q} ${y + q}h1v1h-1z`; });
  return `<svg class="qr" viewBox="0 0 ${n + 2 * q} ${n + 2 * q}" shape-rendering="crispEdges" role="img" aria-label="${esc(label)}"><rect width="100%" height="100%" fill="#fff"/><path d="${d}" fill="#000"/></svg>`;
}
function pairBox() {
  const p = S.pair;
  if (!p) return `<div class="panel"><div class="ph"><h2>Pair your phone</h2></div><div class="pb stack">
    <ol class="steps">
      <li>Install the Knura app on your phone. <a href="${DOCS}/tags/set-up-with-phone" target="_blank" rel="noopener">Get the app</a></li>
      <li>Connect the phone to the same Wi-Fi as this computer.</li>
      <li>Name the phone, then show the pairing code.</li>
    </ol>
    <div class="row wrap" style="align-items:flex-end">
      <div style="flex:1;min-width:180px"><label class="fl" for="phoneName">Phone’s name</label><input id="phoneName" class="in" data-in="phoneName" value="${esc(S.phoneName)}" maxlength="32" autocomplete="off" placeholder="my-phone"></div>
      <button class="btn primary" data-act="pair"${S.busy ? ' disabled' : ''}>${S.busy === 'pair' ? '<span class="spin"></span> Getting ready' : ico('phone', 14) + ' Show pairing code'}</button>
    </div>
    <p class="small muted">The first time, Knura makes a security certificate and starts answering on your home Wi-Fi. That takes a few seconds.</p>
  </div></div>`;
  const others = (p.addresses || []).filter(a => a !== p.address);
  return `<div class="panel${an('pairqr')}"><div class="ph"><h2 style="flex:1">Scan this with the Knura app</h2><span class="row small muted" style="gap:8px"><span class="spin"></span>Waiting for the phone</span></div>
  <div class="pb qrbox">
    ${qrSvg(p.qr)}
    <div class="stack" style="flex:1;min-width:220px">
      <ol class="steps">
        <li>Open the Knura app and tap <b>Scan pairing code</b>.</li>
        <li>Point the camera at this code. The phone will be called <b>${esc(p.name)}</b>.</li>
      </ol>
      <p class="small muted">The code works once, for 15 minutes. It doesn’t contain a password, so a photo of it is useless once it’s used. This page notices by itself when the phone is paired.</p>
      <details><summary>The app says it can’t connect?</summary>
        <div class="stack small" style="gap:8px;margin-top:8px">
          <span class="muted">Check the phone is on the same Wi-Fi, not mobile data. The app connects to <code>${esc(p.url)}</code>.</span>
          ${p.firewall ? `<span class="muted">This computer’s firewall may be blocking it. Run this, then scan again:</span><div class="codeline"><code id="fwcmd">${esc(p.firewall)}</code><button class="btn" data-copy="fwcmd">${ico('copy', 14)} Copy</button></div>` : ''}
          ${others.length ? `<span class="muted">This computer has more than one network address. Try another:</span><div class="row wrap" style="gap:6px">${others.map(a => `<button class="btn" data-act="pairaddr" data-addr="${esc(a)}">${esc(a)}</button>`).join('')}</div>` : ''}
        </div>
      </details>
      <div><button class="btn" data-act="pair">${ico('reset', 14)} Make a new code</button></div>
    </div>
  </div></div>`;
}

async function pairPhone(address) {
  const name = phoneSlug(S.phoneName);
  if (!name) { S.err = 'Give the phone a name, like my-phone.'; render(); return; }
  S.busy = 'pair'; S.err = ''; render();
  const body = { name };
  if (address) body.address = address;
  const r = await api('POST', '/v1/phones/pair', body);
  S.busy = false;
  if (!r.ok) { S.err = why(r); S.pair = null; render(); return; }
  S.pair = r.json; render();
}

function s5() {
  const known = S.tags.filter(t => t.lastCounter != null);
  if (!S.tag) return `
${head(5, 'Add your first tag', 'Knura tags use NTAG 424 DNA chips. Every tap makes a new link that works only once, so a copied link is refused.')}
<div class="panel list">
  <div><span class="st">1</span><span class="t"><b>Set the tag up</b><span>${S.dev === 'reader' ? 'Put a blank tag on the reader and run <code>knurctl provision</code>. Got a tag with a claim card? Run <code>knurctl provision --from claim:YOUR-CODE</code> instead.' : 'In the Knura app, tap <b>Set up a tag</b> and hold a blank tag to the back of the phone. Got a tag with a claim card? Tap <b>Claim a tag</b> and scan the card.'}</span></span></div>
  <div><span class="st">2</span><span class="t"><b>Tap it with your phone</b><span>Like anyone would: unlock the phone and hold it to the tag. No app needed.</span></span></div>
</div>
${!(S.settings && S.settings.publicUrl) ? `<div class="note warn${an('noaddr')}">${ico('warn', 16)}<div style="flex:1"><b>This Knura has no web address yet.</b> A tag set up now gets a link only this computer can open, so a tap from a phone won’t arrive. To test anyway with a USB reader: put the tag on the reader, run <code>knurctl tap</code>, and open the link it prints in a browser on this computer.</div><button class="btn" data-go="3">Go to step 3</button></div>`
  : `<p class="small muted">Set a tag up before you added your address? Run <code>knurctl provision</code> on it again so it gets the new link.</p>`}
<div class="panel listen">
  <span class="ring">${ico('nfc', 24)}</span>
  <div><b style="font-weight:500">Waiting for a tap from a new tag</b><p class="small muted row" style="justify-content:center;gap:8px;margin-top:4px"><span class="spin"></span>This page notices by itself.</p>${S.reach && S.reach.publicUrl && !S.reach.reachable ? '<p class="small muted" style="margin-top:4px">Your address doesn’t answer yet (step 3), so the tap may not arrive.</p>' : ''}</div>
</div>
${S.tapIssue ? `<div class="note warn${an('issue' + S.tapIssue.time)}" role="status">${ico('info', 16)}<div>${TAP_ISSUES[S.tapIssue.status]}</div></div>` : ''}
${known.length ? `<div class="row wrap small muted" style="gap:8px">Or use a tag you already have: ${known.map(t => `<button class="btn" data-uid="${esc(t.uid)}">${esc(t.label || t.uid)}</button>`).join(' ')}</div>` : ''}`;
  return `
${head(5, S.tapped ? 'It works' : 'Name your tag', S.tapped ? 'Your Knura checked the tap and knew it was real.' : 'Give it a name and pick an icon.')}
${S.tapped ? `<div class="panel"><div class="listen" style="min-height:180px">
  <span class="yes${an('burst' + S.tag, 'pop')}">${ico('check', 30, 2.6)}</span>
  <div><b class="big">Tap verified</b><p class="mono s12 muted">${esc(S.tag)}</p></div></div>
  <div class="result small fg2">${ico('info', 16)}<span class="t">Try this: refresh the page on your phone. It says <b>Link already used</b>, because each tap’s link works once. That’s what stops copied links.</span></div></div>` : ''}
<div class="panel pb stack">
  <div><label class="fl" for="tagname">Name</label><input id="tagname" class="in" data-in="tagname" value="${esc(S.tagname)}" maxlength="40"></div>
  <div><label class="fl">Icon</label><div class="icons">${ICONS.map(([k, l]) => `<button data-icon="${k}" aria-pressed="${S.tagicon === k}" title="${l}">${ico(k, 18)}<span>${l.split(' ')[0]}</span></button>`).join('')}</div></div>
</div>
${errLine()}`;
}

const CHOICES = { start: ['new', 'restore', 'hosted'], dev: ['phone', 'reader'], act: ['ntfy', 'ha', 'matter', 'web', 'none'], reachMode: ['ts', 'own'], haDo: ['notify', 'light'] };
const TAP_ISSUES = {
  rejected: '<b>A tap arrived, but Knura couldn\u2019t check it.</b> The tag was set up with a different master key, maybe from an older Knura. Set it up again with <code>knurctl provision</code> (use <code>knurctl reset</code> first if it belongs to an old setup you still have).',
  replay: '<b>That link was already used.</b> Each tap makes a new link that works once. Tap the tag again instead of reloading the page on your phone.',
  malformed: '<b>Something opened your tap page with a broken link.</b> Tap the tag itself, not a copied link.',
};
const TYPE_OF = { ha: 'homeassistant', web: 'webhook', matter: 'matter', ntfy: 'ntfy' };
const ID_OF = { ha: 'home-assistant', web: 'web-service', matter: 'matter', ntfy: 'phone-alerts' };
function s6() {
  const tn = esc(S.tagname || 'your tag');
  return `
${head(6, `Make ${tn} do something`, 'Pick what happens when it’s tapped. You can add more later.')}
<div class="g2" role="radiogroup" aria-label="What happens on a tap">
  <div class="span2">${opt('act', 'ntfy', 'bell', 'Send me a phone alert', 'A notification on your phone with the free ntfy app. Nothing else to set up.', 'Easiest')}</div>
  ${opt('act', 'ha', 'ha', 'Home Assistant', 'Turn on lights, start a scene, send a notification.')}
  ${opt('act', 'matter', 'matter', 'Google Home, Apple Home or Alexa', 'Through the Knura Matter bridge.')}
  ${opt('act', 'web', 'web', 'A web service', 'IFTTT, Zapier, Node-RED or your own code.')}
  ${opt('act', 'none', 'x', 'Not now', 'The tag still checks taps.')}
</div>
${S.act && S.act !== 'none' ? actPanel() : ''}
${errLine()}
${S.act && S.act !== 'none' ? `<p class="small muted row" style="gap:8px;align-items:flex-start">${ico('lock', 14)}<span>Don’t use taps for locks, garage doors or alarms yet. A tap proves the tag is real, not who tapped it.</span></p>` : ''}`;
}
// The ntfy choice: nothing to type unless you run your own server. Subscribing is the only step.
function ntfyPanel() {
  const own = !/^https:\/\/ntfy\.sh\/?$/i.test(S.actUrl || 'https://ntfy.sh');
  if (!S.connId) return `
<div class="panel pb stack"><p class="small fg2" style="margin:0">Knura makes a private topic on ${own ? 'your ntfy server, <b>' + esc(bareUrl(S.actUrl)) + '</b>,' : '<b>ntfy.sh</b>, a free notification service,'} and sends it ${esc(S.tagname || 'your tag')}’s name and the time of each tap. Never its ID or tap link.</p>
  <details${own ? ' open' : ''}><summary class="small">Running your own ntfy server?</summary><div style="margin-top:8px"><label class="fl" for="actUrl">Its address</label><input id="actUrl" class="in mono" data-in="actUrl" placeholder="https://ntfy.sh" value="${esc(S.actUrl)}" spellcheck="false"><p class="help">Like http://192.168.1.20:2586. Leave it empty for ntfy.sh. More settings, like a locked topic, are on the dashboard.</p></div></details>
  <div class="row"><span class="sp"></span><button class="btn primary" data-act="connect" ${S.busy ? 'disabled' : ''}>${S.busy ? '<span class="spin"></span>' : ''} Make my topic</button></div></div>`;
  const sub = S.sub || {}, qr = qrSvg(sub.qr, 'Code for subscribing in the ntfy app');
  const other = sub.server && sub.server !== 'ntfy.sh';
  const now = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  const saved = S.connections.find(x => x.type === 'ntfy' && x.id === S.connId), look = (saved && saved.ntfy) || {};
  const said = String(look.message || '{name} was tapped at {time}').replace(/\{name\}/g, S.tagname || 'Kitchen').replace(/\{knot\}/g, 'kitchen').replace(/\{time\}/g, now).replace(/\{phone\}/g, 'a phone');
  const subscribe = S.secret ? `<div class="pb"><div class="row wrap" style="gap:16px;align-items:flex-start">${qr}
    <ol class="small fg2" style="flex:1 1 220px;min-width:0;margin:0;padding-left:20px;display:flex;flex-direction:column;gap:8px"><li>Install the free <b>ntfy</b> app on your phone (Android or iPhone).</li><li>On Android, scan this code with the camera. On iPhone, open the app, tap <b>+</b> and type the topic below${other ? ', with <b>Use another server</b> set to <span class="mono">' + esc(sub.server) + '</span>' : ''}.</li><li>Send a test below. Your phone should buzz in a few seconds.</li></ol></div>
    <div class="codebox" style="margin-top:12px"><pre id="topic">${esc(S.secret)}</pre><button class="btn" data-copy="topic">${ico('copy', 14)} Copy</button></div>
    <p class="help">Shown only now. Anyone who knows the topic can read your alerts, so keep it to yourself.</p></div>`
    : `<div class="pb stack"><p class="small fg2" style="margin:0">This phone alert already existed, so its topic was shown when you first made it, and phones you subscribed then still get alerts. Adding a new phone? Make a new topic and subscribe every phone to it.</p><div class="row"><button class="btn" data-act="newsecret" ${S.busy ? 'disabled' : ''}>${ico('reset', 14)} Make a new topic</button></div></div>`;
  return `
<div class="panel${an('connntfy')}">
  <div class="ph"><span class="st ok">${ico('check', 12, 3)}</span><div style="flex:1;min-width:180px"><h2>Subscribe on your phone</h2><p class="mono s12 muted" style="overflow-wrap:anywhere">${esc(bareUrl(S.actUrl || 'https://ntfy.sh'))}</p></div><span class="pill">${esc(S.tagname)} uses it</span></div>
  ${subscribe}
  <div class="pb"><div class="fl">What the alert says</div><div class="note">${ico('bell', 16)}<div><b>${esc(look.title || 'Knura')}</b><br><span class="small fg2">${esc(said)}</span></div></div><p class="help">Change the words, priority and icon later on the dashboard, under Actions.</p></div>
  <div class="result"><span style="color:${S.tested ? 'var(--ok)' : 'var(--muted)'};display:flex">${ico(S.tested ? 'check' : 'bolt', 16, 2)}</span><div class="t"><b>${S.tested ? 'Test alert sent' : 'Send a pretend tap to check it all works'}</b>${S.tested ? `<p class="small muted">Did your phone buzz? If not, check the topic in the ntfy app matches. Tap ${esc(S.tagname)} for real any time.</p>` : ''}</div>
  <button class="btn${S.tested ? '' : ' primary'}" data-act="test">${ico('bolt', 14)} ${S.tested ? 'Send another test' : 'Send a test'}</button></div>
</div>`;
}
const bareUrl = u => String(u || '').replace(/^https?:\/\//, '').replace(/\/$/, '');
function actPanel() {
  const a = S.act;
  if (a === 'ntfy') return ntfyPanel();
  const label = a === 'ha' ? 'Home Assistant’s address' : a === 'web' ? 'The service’s webhook address' : 'The Matter bridge’s address';
  const ph = a === 'ha' ? 'http://192.168.1.50:8123' : a === 'web' ? 'https://maker.ifttt.com/trigger/…' : 'http://127.0.0.1:5541/tap';
  const hint = a === 'ha' ? 'Use its IP address, not homeassistant.local. You’ll find it in Home Assistant under Settings → System → Network.'
    : a === 'web' ? 'It must start with https://.' : `The bridge runs on this computer. <a href="${DOCS}/actions/matter" target="_blank" rel="noopener">Set up the Matter bridge</a>`;
  if (!S.connId) return `
<div class="panel pb"><label class="fl" for="actUrl">${label}</label><div class="row"><input id="actUrl" class="in mono" data-in="actUrl" placeholder="${ph}" value="${esc(S.actUrl)}" spellcheck="false"><button class="btn primary" data-act="connect" ${S.busy ? 'disabled' : ''}>${S.busy ? '<span class="spin"></span>' : ''} Connect</button></div><p class="help">${hint}</p></div>`;
  const target = a === 'ha' ? 'Home Assistant' : a === 'matter' ? 'the Matter bridge' : 'your web service';
  let extra = '';
  if (a === 'ha') {
    const light = /^light\.[a-z0-9_]+$/.test(S.haLight.trim()) ? S.haLight.trim() : 'light.living_room';
    const alias = JSON.stringify((S.tagname || 'Knura tag') + ' tap from Knura');
    const doIt = S.haDo === 'light'
      ? `  - action: light.toggle\n    target:\n      entity_id: ${light}`
      : `  - action: persistent_notification.create\n    data:\n      title: Knura tap\n      message: "{{ trigger.json.data.name | default('A tag') }} was tapped"`;
    const yaml = `alias: ${alias}\ntriggers:\n  - trigger: webhook\n    webhook_id: ${S.secret || 'YOUR_EXISTING_WEBHOOK_ID'}\n    allowed_methods:\n      - POST\n    local_only: true\nactions:\n${doIt}`;
    extra = `<div class="pb stack">
  <div class="row wrap"><span class="small fg2">When it’s tapped:</span><div class="seg" role="group" aria-label="What should the tap do?">
    <button data-set="haDo" data-val="notify" aria-pressed="${S.haDo === 'notify'}">${ico('bell', 14)} Show a notification</button><button data-set="haDo" data-val="light" aria-pressed="${S.haDo === 'light'}">${ico('lamp', 14)} Turn a light on or off</button></div></div>
  ${S.haDo === 'light' ? `<div><label class="fl" for="haLight">The light’s entity id</label><input id="haLight" class="in mono" data-in="haLight" value="${esc(S.haLight)}" placeholder="light.living_room" autocomplete="off" spellcheck="false"><p class="help">Find it in Home Assistant under Settings → Devices &amp; services → Entities. It starts with <code>light.</code></p></div>` : ''}
  <p class="small fg2">${S.secret ? 'Knura made a secret webhook id for it, shown only now.' : 'This connection already existed, so its webhook id was shown when you first made it. Lost it? Press <b>Make a new webhook id</b> below.'} In Home Assistant, go to <b>Settings → Automations &amp; scenes → Create automation</b>, choose <b>Edit in YAML</b> from the ⋮ menu, and paste this. ${S.haDo === 'light' ? '' : 'The notification shows under the bell in Home Assistant’s sidebar.'}</p>
  <div class="codebox"><pre id="yaml">${esc(yaml)}</pre><button class="btn" data-copy="yaml" ${S.secret ? '' : 'disabled'}>${ico('copy', 14)} Copy</button></div>
  <div class="row wrap"><button class="btn${S.secret ? '' : ' primary'}" data-act="newsecret" ${S.busy ? 'disabled' : ''}>${ico('reset', 14)} Make a new webhook id</button>${/^https?:\/\//i.test(S.actUrl) ? `<a class="btn ghost" href="${esc(S.actUrl)}" target="_blank" rel="noopener">${ico('ha', 14)} Open Home Assistant</a>` : ''}</div>
</div>`;
  } else if (S.secret) {
    extra = `<div class="pb"><div class="note warn">${ico('key', 16)}<div style="flex:1"><b>Signing secret, shown once:</b> <span class="mono" id="sec" style="overflow-wrap:anywhere">${esc(S.secret)}</span><br>${a === 'matter' ? 'Put it in the Matter bridge’s settings.' : 'Only needed by services that check signatures. Most can ignore it.'}</div><button class="btn" data-copy="sec">${ico('copy', 14)} Copy</button></div></div>`;
  }
  return `
<div class="panel${an('conn' + a)}">
  <div class="ph"><span class="st ok">${ico('check', 12, 3)}</span><div style="flex:1;min-width:180px"><h2>Connected to ${target}</h2><p class="mono s12 muted" style="overflow-wrap:anywhere">${esc(S.actUrl)}</p></div><span class="pill">${esc(S.tagname)} uses it</span></div>
  ${extra}
  <div class="result"><span style="color:${S.tested ? 'var(--ok)' : 'var(--muted)'};display:flex">${ico(S.tested ? 'check' : 'bolt', 16, 2)}</span><div class="t"><b>${S.tested ? 'Sent to ' + target : 'Send a pretend tap to check it all works'}</b>${S.tested ? `<p class="small muted">${a === 'ha' ? (S.haDo === 'light' ? 'Did your light change?' : 'Check the bell in Home Assistant.') + ' If not, check the automation’s trace in Home Assistant.' : 'Check that it arrived.'} Tap ${esc(S.tagname)} for real any time.</p>` : ''}</div>
  <button class="btn${S.tested ? '' : ' primary'}" data-act="test">${ico('bolt', 14)} ${S.tested ? 'Send another test' : 'Send a test'}</button></div>
</div>`;
}

function s7() {
  const phones = (S.settings && S.settings.phones) || [], live = S.reach && S.reach.reachable;
  const named = S.tags.filter(t => t.lastCounter != null || t.label);
  const first = named[0];
  const items = [
    ['key', backupDone() ? 'Recovery kit saved' : 'No recovery kit yet', backupDone() ? 'Backup file and recovery sheet' : 'Make one in step 2', backupDone(), 2],
    ['globe', live ? 'Phones can reach your Knura' : 'Phones can’t reach your Knura yet', live ? S.reach.publicUrl : 'See step 3', live, 3],
    [S.dev === 'reader' ? 'usb' : 'phone', phones.length ? 'Phone paired' : S.dev === 'reader' ? 'USB reader' : 'No phone paired', phones.length ? phones.join(', ') : S.dev === 'reader' ? 'Set tags up with knurctl provision' : 'See step 4', phones.length > 0 || S.dev === 'reader', 4],
    [first && first.icon || 'tag', named.length + (named.length === 1 ? ' tag' : ' tags') + (first ? ' · ' + (first.label || first.uid) : ''), first && first.actions && first.actions.length ? 'Runs ' + first.actions.join(', ') : 'No action yet', named.length > 0, 5],
  ];
  return `
<div class="row" style="gap:16px;align-items:flex-start"><span class="yes pop" style="width:48px;height:48px">${ico('check', 24, 2.6)}</span><div><div class="kick">Step 7 of 7</div><h1>${esc(S.name || 'Knura')} is set up</h1><p class="lead">Knura keeps checking taps as long as it’s running on this computer.</p></div></div>
<div class="panel list">${items.map(([i, t, s, ok, step]) => `<div><span class="ic">${ico(P[i] ? i : 'tag', 16)}</span><span class="t"><b>${esc(t)}</b><span>${esc(s)}</span></span>${ok ? `<span class="pill"><span class="dot ok"></span>Done</span>` : `<button class="btn" data-go="${step}">Go to step ${step}</button>`}</div>`).join('')}</div>
<div class="note">${ico('info', 16)}<div>Taps only work while this computer is on and awake. If it sleeps, change that in its power settings.</div></div>
<div class="row wrap"><button class="btn primary lg" data-act="finish">Open the dashboard ${ico('next', 16, 2)}</button><button class="btn lg" data-act="another">${ico('plus', 16)} Add another tag</button></div>`;
}

// ---------- requirements ----------
function canNext() {
  switch (S.screen) {
    case 1: return S.name.trim() && (S.session.passwordSet || (S.pw.length >= 8 && S.pw === S.pw2 && (!S.session.needsSetupCode || (S.session.setupCodeWaiting && S.scode.replace(/[\s-]/g, '').length === 12))));
    case 2: return S.priorKit && !S.redoBackup || (S.fileDone && S.sheetDone && S.c2.trim().toLowerCase() === S.words[1] && S.c5.trim().toLowerCase() === S.words[4]);
    case 3: return !!S.reach;
    case 4: return S.dev === 'reader' || (S.dev === 'phone' && ((S.settings && S.settings.phones) || []).length > 0);
    case 5: return !!S.tag && S.tagname.trim();
    case 6: return S.act === 'none' || (S.connId && S.tested);
    default: return true;
  }
}
function whyNot() {
  switch (S.screen) {
    case 1: return S.session.passwordSet ? 'Add a name' : S.session.needsSetupCode && S.pw.length >= 8 && S.pw === S.pw2 ? 'Add the setup code' : 'Add a password to continue';
    case 2: return 'Download both copies and check two words';
    case 4: return S.dev ? 'Pair a phone to continue' : 'Pick one';
    case 5: return S.tag ? 'Add a name' : 'Tap a tag to continue';
    case 6: return S.act ? (S.connId ? 'Send a test to continue' : 'Connect it first') : 'Pick one, or Not now';
    default: return '';
  }
}

// ---------- render ----------
function render() {
  const app = document.getElementById('app');
  const key = S.screen + '|' + (S.tag ? 1 : 0);
  const changed = lastKey !== key;
  const ae = document.activeElement, focusId = ae && ae.id, sel = ae && ae.selectionStart;
  if (S.screen === 'loading') {
    app.innerHTML = topbar() + `<div class="layout"><nav class="rail" aria-hidden="true">${STEPS.map(() => '<div class="sk" style="height:20px;margin:8px"></div>').join('')}</nav><div class="main"><div class="page" aria-busy="true"><div class="sk" style="height:16px;width:90px"></div><div class="sk" style="height:28px;width:60%"></div><div class="sk" style="height:16px;width:80%"></div><div class="sk" style="height:180px"></div><span class="small muted">Connecting to Knura on this computer…</span></div></div></div>`;
  }
  else if (S.screen === 'error') { app.innerHTML = topbar() + `<div class="center"><div class="card panel"><div class="row" style="color:var(--warn)">${ico('warn', 20)}<h1 style="margin:0;font-size:20px;line-height:28px;color:var(--fg)">Knura isn’t answering</h1></div><p class="fg2">${esc(S.err)}</p><div class="row"><button class="btn primary" data-act="reload">${ico('reset', 14)} Try again</button></div></div></div>`; }
  else if (S.screen === 'hello') { app.innerHTML = topbar() + hello(); }
  else if (S.screen === 'signin') { app.innerHTML = topbar() + signin(); }
  else {
    const n = S.screen, body = [s1, s2, s3, s4, s5, s6, s7][n - 1]();
    const ok = canNext();
    app.innerHTML = topbar() + `<div class="layout">${rail()}<div class="main">${mbar()}<div class="page${changed ? ' enter' : ''}" id="card">${body}</div>
  ${n < 7 ? `<div class="bar"><div><button class="btn ghost" data-act="back" ${n === 1 ? 'disabled' : ''}>${ico('back', 14, 2)} Back</button><div class="sp"></div><span class="why" id="why" style="visibility:${ok ? 'hidden' : 'visible'}">${whyNot()}</span><button class="btn primary lg" id="next" data-act="next" ${ok && !S.busy ? '' : 'disabled'}>${S.screen === 3 && !(S.reach && S.reach.reachable) ? 'Skip for now' : 'Continue'} ${ico('next', 14, 2)}</button></div></div>` : ''}</div></div>`;
  }
  lastKey = key;
  if (changed) window.scrollTo({ top: 0 });
  if (focusId && !changed) { const el = document.getElementById(focusId); if (el) { el.focus(); try { el.setSelectionRange(sel, sel); } catch (e) { /* not text */ } } }
  const f = document.getElementById('signinForm'); if (f) f.onsubmit = e => { e.preventDefault(); doSignIn(); };
}
function topbar() {
  const inApp = typeof S.screen === 'number';
  return `<header class="top"><div class="brand">${MARK(24)} Knura <small>setup</small></div><span class="addr">${ico('lock', 12)} ${esc(location.host)}</span><div class="sp"></div>${inApp ? `<span class="saved">${ico('check', 14, 2.2)}<span>Saved on this computer</span></span>` : ''}<button class="btn icon ghost" data-act="theme" aria-label="Switch between light and dark" title="Light or dark">${ico(curTheme() === 'light' ? 'moon' : 'sun', 16)}</button>${inApp && S.session && S.session.signedIn ? `<button class="btn ghost signout" data-act="signout">${ico('out', 14)}<span>Sign out</span></button>` : ''}</header>`;
}
function rail() {
  const max = +(store.get('max') || 1);
  return `<nav class="rail" aria-label="Setup steps"><div class="h">Set up Knura</div>${STEPS.map((t, i) => {
    const n = i + 1, cur = S.screen === n;
    return `<button class="${cur ? 'on' : ''}${n < S.screen ? ' done' : ''}" data-go="${n}" ${n <= max && !cur ? '' : 'disabled'} ${cur ? 'aria-current="step"' : ''}><span class="n">${n < S.screen ? ico('check', 11, 3) : n}</span>${t}</button>`;
  }).join('')}<div class="foot"><span>You can close this page. Knura keeps your place.</span><a href="${DOCS}/home/setup-page" target="_blank" rel="noopener">${ico('book', 14)} Setup guide</a></div></nav>`;
}
function mbar() {
  return `<div class="mbar"><div class="row"><b>${STEPS[S.screen - 1]}</b><span class="muted">Step ${S.screen} of 7</span></div><div class="segs">${STEPS.map((_, i) => `<i class="${i + 1 < S.screen ? 'd' : i + 1 === S.screen ? 'c' : ''}"></i>`).join('')}</div></div>`;
}

// ---------- step changes ----------
function go(n) {
  clearTimers();
  dir = (typeof n === 'number' ? n : 0) < (typeof S.screen === 'number' ? S.screen : 0) ? 'back' : 'fwd';
  S.screen = n; S.err = '';
  if (typeof n === 'number') store.set('max', Math.max(+(store.get('max') || 1), n));
  onEnter(); render();
}
function onEnter() {
  if (S.screen === 6 && !S.tag) { S.screen = 5; } // after a reload: pick the tag again first
  if (S.screen === 2) { if (!S.words.length) S.words = pick6(); if (S.priorKit == null) S.priorKit = !!backupDone(); }
  if (S.screen === 3 || S.screen === 5 || S.screen === 7) checkReach();
  if (S.screen === 3) watchTailscale();
  if (S.screen === 4) watchPhones();
  if (S.screen === 5 && !S.tag) watchTaps();
  if (S.screen === 7) loadAll().then(render);
}
async function checkReach() {
  const r = await api('GET', '/v1/reach');
  if (r.ok) { S.reach = r.json; if (S.screen === 3 || S.screen === 7) render(); }
}
function watchTailscale() {
  const tick = async () => {
    if (S.screen !== 3) return;
    if (S.reachMode === 'ts' && !S.busy) {
      const r = await api('GET', '/v1/tailscale');
      if (r.ok && S.screen === 3) {
        const was = S.ts && S.ts.funnel;
        S.ts = r.json;
        if (r.json.funnel && r.json.url && !(S.settings && S.settings.publicUrl)) { await saveUrl(r.json.url); return later(tick, 5000); }
        if (r.json.funnel && !was) checkReach();
        render();
      }
    }
    later(tick, 5000);
  };
  tick();
}
async function saveUrl(url) {
  S.busy = true; S.err = ''; render();
  const r = await api('PUT', '/v1/settings', { publicUrl: url });
  S.busy = false;
  if (!r.ok) { S.err = why(r); render(); return; }
  S.settings = r.json; S.reach = null; render(); checkReach();
}
function watchPhones() {
  const tick = async () => {
    if (S.screen !== 4) return;
    if (S.dev === 'phone' && !((S.settings && S.settings.phones) || []).length) {
      const r = await api('GET', '/v1/settings');
      if (r.ok && r.json.phones.length) { S.settings = r.json; S.pair = null; render(); toast(r.json.phones[0] + ' is paired'); return; }
    }
    later(tick, 3000);
  };
  later(tick, 1500);
}
function watchTaps() {
  if (!S.tagSince) S.tagSince = new Date(Date.now() - 5000).toISOString();
  const tick = async () => {
    if (S.screen !== 5 || S.tag) return;
    const r = await api('GET', '/v1/taps?limit=20');
    if (r.ok) {
      const fresh = r.json.taps.filter(t => t.time >= S.tagSince);
      const hit = fresh.find(t => t.status === 'ok');
      if (hit) { S.tapIssue = null; chooseTag(hit.uid, true); return; }
      const bad = fresh.find(t => Object.prototype.hasOwnProperty.call(TAP_ISSUES, t.status));
      if (bad && (!S.tapIssue || S.tapIssue.time !== bad.time)) { S.tapIssue = { status: bad.status, time: String(bad.time) }; render(); }
    }
    later(tick, 2000);
  };
  tick();
}
function chooseTag(uid, tapped) {
  S.tag = uid; S.tapped = tapped;
  const t = S.tags.find(x => x.uid === uid);
  if (t && t.label) { S.tagname = t.label; S.tagicon = t.icon || S.tagicon; }
  render();
}

async function next() {
  if (!canNext() || S.busy) return;
  S.err = ''; S.busy = true; render();
  try {
    if (S.screen === 1) {
      if (!S.session.passwordSet) {
        const r = await api('POST', '/v1/password', S.session.needsSetupCode ? { password: S.pw, setupCode: S.scode } : { password: S.pw });
        if (!r.ok) { S.err = why(r); return; }
        S.session = { passwordSet: true, signedIn: true }; S.pw = S.pw2 = '';
      }
      const r = await api('PUT', '/v1/settings', { name: S.name.trim() });
      if (!r.ok) { S.err = why(r); return; }
      S.settings = r.json;
      await loadAll();
    }
    if (S.screen === 5) {
      const r = await api('PUT', '/v1/tags/' + S.tag, { label: S.tagname.trim(), icon: S.tagicon });
      if (!r.ok) { S.err = why(r); return; }
    }
    if (S.screen === 6) { await loadAll(); }
    S.busy = false;
    go(S.screen + 1);
    return;
  } finally {
    S.busy = false; render();
  }
}

async function doSignIn() {
  S.busy = true; S.err = ''; render();
  const r = await api('POST', '/v1/session', { password: S.pw });
  S.busy = false; S.pw = '';
  if (!r.ok) { S.err = r.status === 401 ? 'That password is wrong.' : why(r); render(); return; }
  S.session = { passwordSet: true, signedIn: true };
  await loadAll();
  go(resumeAt());
}
function resumeAt() {
  if (store.get('done')) return 7;
  return Math.min(Math.max(+(store.get('max') || 1), 1), 7);
}

async function connect() {
  const a = S.act, url = S.actUrl.trim();
  if (!url && a !== 'ntfy') { S.err = 'Add the address first.'; render(); return; }
  S.busy = true; S.err = ''; render();
  const id = ID_OF[a], type = TYPE_OF[a];
  const r = await api('PUT', `/v1/connections/${type}/${id}`, { url });
  if (!r.ok) { S.busy = false; S.err = why(r); render(); return; }
  S.secret = r.json.secret; S.sub = r.json.subscribe || null;
  if (a === 'ntfy' && !url) S.actUrl = 'https://ntfy.sh';
  const t = S.tags.find(x => x.uid === S.tag);
  const ids = Array.from(new Set([...(t && t.actions) || [], id]));
  const r2 = await api('PUT', `/v1/tags/${S.tag}/actions`, { actions: ids.join(',') });
  S.busy = false;
  if (!r2.ok) { S.err = why(r2); render(); return; }
  S.connId = id;
  render();
}

async function copyFrom(id) {
  const el = document.getElementById(id); if (!el) return;
  const text = el.textContent;
  try { await navigator.clipboard.writeText(text); toast('Copied'); }
  catch (e) { const r = document.createRange(); r.selectNodeContents(el); const s = getSelection(); s.removeAllRanges(); s.addRange(r); toast('Selected. Press Ctrl+C to copy.'); }
}

// ---------- events ----------
document.addEventListener('click', async e => {
  const t = e.target.closest('[data-act],[data-set],[data-go],[data-icon],[data-uid],[data-copy]');
  if (!t || t.disabled) return;
  if (t.dataset.set) {
    const f = t.dataset.set, v = CHOICES[f] && CHOICES[f].find(c => c === t.dataset.val);
    if (!v || S[f] === v) return;
    S[f] = v; S.err = '';
    if (f === 'act') { S.connId = null; S.secret = null; S.sub = null; S.tested = false; S.actUrl = ''; const c = S.connections.find(x => x.type === TYPE_OF[v] && x.id === ID_OF[v]); if (c) S.actUrl = c.url; }
    if (f === 'dev') { clearTimers(); watchPhones(); }
    render(); return;
  }
  if (t.dataset.go) { const n = Math.trunc(+t.dataset.go); if (n >= 1 && n <= 7) go(n); return; }
  if (t.dataset.uid) { const tag = S.tags.find(x => x.uid === t.dataset.uid); if (tag) chooseTag(tag.uid, false); return; }
  if (t.dataset.copy) { copyFrom(t.dataset.copy); return; }
  if (t.dataset.icon) {
    const pick = ICONS.find(x => x[0] === t.dataset.icon); // only our own icons, never text from the page
    if (!pick) return;
    if (ICONS.some(x => x[1] === S.tagname)) S.tagname = pick[1];
    S.tagicon = pick[0]; render(); return;
  }
  switch (t.dataset.act) {
    case 'begin': go(1); break;
    case 'next': next(); break;
    case 'back':
      if (S.screen === 5 && S.tag) { S.tag = null; S.tapped = false; S.tagSince = new Date().toISOString(); dir = 'back'; render(); watchTaps(); }
      else if (S.screen > 1) go(S.screen - 1);
      break;
    case 'showpw': S.showpw = !S.showpw; render(); break;
    case 'redo': ask('Make a new recovery kit?', 'You get new words, a new backup file and a new sheet. Your old kit still works with this Knura, so keep it until the new one is safe.', 'Make a new kit', () => { S.redoBackup = true; S.words = pick6(); render(); }); break;
    case 'theme': setTheme(curTheme() === 'light' ? 'dark' : 'light'); render(); break;
    case 'newwords': S.words = pick6(); S.c2 = S.c5 = ''; render(); break;
    case 'savefile': {
      S.busy = 'file'; S.err = ''; render();
      const r = await download('/v1/backup/file', { passphrase: S.words.join(' ') }, 'knura-backup.knurabackup');
      S.busy = false;
      if (!r.ok) S.err = why(r); else { S.fileDone = r.name; const st = await api('GET', '/v1/status'); if (st.ok) S.status = st.json; }
      render(); break;
    }
    case 'sheet': {
      S.busy = 'sheet'; render();
      const r = await download('/v1/backup/sheet', undefined, 'knura-recovery-sheet.html');
      S.busy = false;
      if (!r.ok) S.err = why(r); else { S.sheetDone = true; toast('Open the file, print it, then delete it'); const st = await api('GET', '/v1/status'); if (st.ok) S.status = st.json; }
      render(); break;
    }
    case 'reach': S.reach = null; render(); checkReach(); break;
    case 'funnel': {
      S.busy = 'funnel'; S.funnelFix = null; S.err = ''; render();
      const r = await api('POST', '/v1/tailscale/funnel');
      S.busy = false;
      if (!r.ok) { S.err = why(r); render(); break; }
      S.ts = r.json; S.funnelFix = r.json.funnel ? null : r.json;
      if (r.json.funnel) { const st = await api('GET', '/v1/settings'); if (st.ok) S.settings = st.json; S.reach = null; checkReach(); }
      render(); break;
    }
    case 'newsecret': {
      const nt = S.act === 'ntfy';
      if ((S.secret || nt) && !t.dataset.sure) { ask(nt ? 'Make a new topic?' : 'Make a new webhook id?', nt ? 'Phones subscribed to the old topic stop getting alerts until you subscribe them to the new one.' : 'The automation using the old one stops working until you paste the new one.', 'Make a new one', () => { t.dataset.sure = '1'; t.click(); }); break; }
      S.busy = true; S.err = ''; render();
      const r = await api('POST', `/v1/connections/${TYPE_OF[S.act]}/${S.connId}/secret`);
      S.busy = false;
      if (!r.ok) { S.err = why(r); render(); break; }
      S.secret = r.json.secret; S.sub = r.json.subscribe || null; S.tested = false; toast(nt ? 'New topic made. Subscribe your phones to it.' : 'New webhook id made. Copy the automation again.'); render(); break;
    }
    case 'usets': if (S.ts && S.ts.url) saveUrl(S.ts.url); break;
    case 'saveurl': if (S.ownurl.trim()) saveUrl(S.ownurl.trim()); else { S.err = 'Add the address first.'; render(); } break;
    case 'connect': connect(); break;
    case 'pair': pairPhone(S.pair ? S.pair.address : null); break;
    case 'pairaddr': {
      const a = S.pair && (S.pair.addresses || []).find(x => x === t.dataset.addr); // only addresses knurd listed
      if (a) pairPhone(a);
      break;
    }
    case 'test': {
      S.tested = false; render();
      const r = await api('POST', `/v1/tags/${S.tag}/test`);
      if (!r.ok) { S.err = why(r); render(); break; }
      if (!r.json.started) { S.err = 'Nothing ran. Check the connection and try again.'; render(); break; }
      later(() => { S.tested = true; render(); }, 600); break;
    }
    case 'another': S.tag = null; S.tapped = false; S.tagSince = null; S.tagname = 'Kitchen'; S.tagicon = 'kitchen'; S.act = null; S.connId = null; S.tested = false; store.set('done', ''); go(5); break;
    case 'finish': store.set('done', '1'); location.href = '/'; break;
    case 'signout': ask('Sign out?', 'Your progress is saved on this computer. Sign in again with your password to pick up where you left off.', 'Sign out', async () => { await api('DELETE', '/v1/session'); S.session.signedIn = false; S.screen = 'signin'; render(); }); break;
    case 'reload': location.reload(); break;
  }
});
document.addEventListener('input', e => {
  const t = e.target; if (!t.dataset || !t.dataset.in) return;
  const v = String(t.value);
  switch (t.dataset.in) { // the only fields a text box may set
    case 'name': S.name = v; break; case 'pw': S.pw = v; break; case 'pw2': S.pw2 = v; break;
    case 'c2': S.c2 = v; break; case 'c5': S.c5 = v; break;
    case 'tagname': S.tagname = v; break; case 'actUrl': S.actUrl = v; break; case 'ownurl': S.ownurl = v; break; case 'haLight': S.haLight = v; break;
    case 'phoneName': S.phoneName = v; break;
    case 'scode': S.scode = v; break;
    default: return;
  }
  if (t.dataset.in === 'haLight') { render(); return; } // the automation text follows what's typed
  if (t.dataset.in === 'pw' || t.dataset.in === 'pw2') {
    const st = strength(S.pw), m = document.getElementById('pwm'), pt = document.getElementById('pwt'), p2 = document.getElementById('pw2t');
    if (m) { m.style.width = st.w + '%'; m.style.background = st.c; }
    if (pt) pt.textContent = st.t;
    if (p2) p2.innerHTML = S.pw2 ? (S.pw === S.pw2 ? 'Matches' : 'Doesn’t match yet') : '&nbsp;';
  }
  if (t.dataset.in === 'c2') t.classList.toggle('okk', S.c2.trim().toLowerCase() === S.words[1]);
  if (t.dataset.in === 'c5') t.classList.toggle('okk', S.c5.trim().toLowerCase() === S.words[4]);
  const nb = document.getElementById('next');
  if (nb) { const ok = canNext(); nb.disabled = !ok || !!S.busy; const w = document.getElementById('why'); if (w) w.style.visibility = ok ? 'hidden' : 'visible'; }
});
document.addEventListener('keydown', e => {
  if (e.key === 'Escape' && document.getElementById('dialog').firstChild) { document.getElementById('dialog').innerHTML = ''; return; }
  if (e.key === 'Enter' && e.target.dataset && e.target.dataset.in && typeof S.screen === 'number') {
    if (e.target.id === 'haLight') return; if (e.target.id === 'phoneName') { pairPhone(null); return; } if (e.target.id === 'actUrl') connect(); else if (e.target.id === 'ownurl') { if (S.ownurl.trim()) saveUrl(S.ownurl.trim()); } else next();
  }
});

// ---------- start ----------
async function boot() {
  const r = await api('GET', '/v1/session');
  if (!r.ok) { S.screen = 'error'; S.err = r.status === 404 ? 'This Knura doesn’t have the setup page turned on.' : why(r); render(); return; }
  S.session = r.json;
  if (!r.json.passwordSet) { S.screen = 'hello'; render(); return; }
  if (!r.json.signedIn) {
    const probe = await api('GET', '/v1/settings'); // plaintext mode needs no sign-in
    if (!probe.ok) { S.screen = 'signin'; render(); return; }
  }
  await loadAll();
  go(resumeAt());
}
render();
boot();
})();
