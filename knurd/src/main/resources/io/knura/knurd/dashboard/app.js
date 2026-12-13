// Knura dashboard. Served by knurd at / on the admin port; talks only to knurd's admin API (docs/setup-api.md).
// No libraries and nothing from the internet. Every request carries X-Knura-Request: 1.
"use strict";
(function () {
// ---------- icons ----------
const P = {
  home: 'M4 10.5L12 4l8 6.5V19a1.5 1.5 0 0 1-1.5 1.5H15v-6H9v6H5.5A1.5 1.5 0 0 1 4 19z',
  tag: 'M3.5 12V5.5a2 2 0 0 1 2-2H12l8.5 8.5-8.5 8.5zM8 8h.01',
  activity: 'M3 12h4l3-8 4 16 3-8h4',
  shield: 'M12 3l7 3v5c0 4.5-3 8.2-7 10-4-1.8-7-5.5-7-10V6zM8.8 12l2.2 2.2 4.2-4.4',
  out: 'M14 4h4a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2h-4M9 8l-4 4 4 4M5 12h10',
  bell: 'M6 9a6 6 0 0 1 12 0c0 6 2.5 7.5 2.5 7.5h-17S6 15 6 9zM10 20a2.2 2.2 0 0 0 4 0',
  sun: 'M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zM12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6L7 7M17 17l1.4 1.4M5.6 18.4L7 17M17 7l1.4-1.4',
  moon: 'M20 14.5A8 8 0 1 1 9.5 4a6.5 6.5 0 0 0 10.5 10.5z',
  gear: 'M12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6zM19.4 15a1.7 1.7 0 0 0 .3 1.8l.1.1a2 2 0 1 1-2.8 2.8l-.1-.1a1.7 1.7 0 0 0-1.8-.3 1.7 1.7 0 0 0-1 1.5V21a2 2 0 1 1-4 0v-.1a1.7 1.7 0 0 0-1.1-1.5 1.7 1.7 0 0 0-1.8.3l-.1.1a2 2 0 1 1-2.8-2.8l.1-.1a1.7 1.7 0 0 0 .3-1.8 1.7 1.7 0 0 0-1.5-1H3a2 2 0 1 1 0-4h.1a1.7 1.7 0 0 0 1.5-1.1 1.7 1.7 0 0 0-.3-1.8l-.1-.1a2 2 0 1 1 2.8-2.8l.1.1a1.7 1.7 0 0 0 1.8.3H9a1.7 1.7 0 0 0 1-1.5V3a2 2 0 1 1 4 0v.1a1.7 1.7 0 0 0 1 1.5 1.7 1.7 0 0 0 1.8-.3l.1-.1a2 2 0 1 1 2.8 2.8l-.1.1a1.7 1.7 0 0 0-.3 1.8V9a1.7 1.7 0 0 0 1.5 1H21a2 2 0 1 1 0 4h-.1a1.7 1.7 0 0 0-1.5 1z',
  chev: 'M9 6l6 6-6 6', down: 'M6 9l6 6 6-6', back: 'M15 18l-6-6 6-6', menu: 'M4 7h16M4 12h16M4 17h16',
  plus: 'M12 5v14M5 12h14', check: 'M5 12.5l4.5 4.5L19 7.5', x: 'M6 6l12 12M18 6L6 18',
  help: 'M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18zM9.5 9.5a2.5 2.5 0 1 1 3.5 2.3c-.6.3-1 .9-1 1.6v.6M12 17h.01',
  info: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM12 11v5M12 8h.01',
  phone: 'M8.5 2h7A2.5 2.5 0 0 1 18 4.5v15a2.5 2.5 0 0 1-2.5 2.5h-7A2.5 2.5 0 0 1 6 19.5v-15A2.5 2.5 0 0 1 8.5 2zM11 18.5h2',
  house: 'M3 11l9-7 9 7M5 10v10h14V10',
  link: 'M10 14a3.5 3.5 0 0 0 5 0l3-3a3.5 3.5 0 0 0-5-5l-.5.5M14 10a3.5 3.5 0 0 0-5 0l-3 3a3.5 3.5 0 0 0 5 5l.5-.5',
  bolt: 'M13 3L5 13.5h6L10 21l8-10.5h-6z', matter: 'M12 3v6M12 15v6M3 12h6M15 12h6',
  key: 'M8 11a4.5 4.5 0 1 0 0 9 4.5 4.5 0 0 0 0-9zM11.5 11.5L20 3M16.5 6.5l2.5 2.5M14 9l2 2',
  wifi: 'M2.5 9a14 14 0 0 1 19 0M5.5 12.5a9.5 9.5 0 0 1 13 0M8.8 16a5 5 0 0 1 6.4 0M12 19.5h.01',
  copy: 'M9 9h11v11H9zM5 15H4V4h11v1', download: 'M12 3v12M7 10l5 5 5-5M4 20h16',
  search: 'M11 4a7 7 0 1 0 0 14 7 7 0 0 0 0-14zM20 20l-4-4',
  nfc: 'M12 3.5a8.5 8.5 0 1 0 0 17 8.5 8.5 0 0 0 0-17zM9 9.5a3.5 3.5 0 0 1 0 5M12 7.5a6.5 6.5 0 0 1 0 9M15 9.5a3.5 3.5 0 0 1 0 5',
  edit: 'M4 20h4L19 9l-4-4L4 16zM13.5 6.5l4 4',
  eye: 'M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7S2 12 2 12zM12 9a3 3 0 1 0 0 6 3 3 0 0 0 0-6z',
  eyeoff: 'M3 3l18 18M10.6 5.1A10.6 10.6 0 0 1 12 5c6.4 0 10 7 10 7a17 17 0 0 1-3.2 4M6.6 6.6A17 17 0 0 0 2 12s3.6 7 10 7a10 10 0 0 0 5.4-1.6M9.9 9.9a3 3 0 0 0 4.2 4.2',
  usb: 'M12 2v14M9 5l3-3 3 3M8 10v2l4 3M16 8v3l-4 3M10 19a2 2 0 1 0 4 0 2 2 0 0 0-4 0',
  warn: 'M12 4l9 16H3zM12 10v4M12 17h.01',
  refresh: 'M20 12a8 8 0 1 1-2.4-5.7M20 4v4h-4',
  play: 'M7 5l12 7-12 7z',
  globe: 'M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18zM3 12h18M12 3c2.5 2.5 3.5 5.5 3.5 9s-1 6.5-3.5 9c-2.5-2.5-3.5-5.5-3.5-9s1-6.5 3.5-9z',
  server: 'M4 4h16v6H4zM4 14h16v6H4zM8 7h.01M8 17h.01',
  cpu: 'M7 7h10v10H7zM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4',
  term: 'M4 5h16v14H4zM7.5 10l2.5 2-2.5 2M12 14h4',
  ext: 'M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5',
  trash: 'M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6',
  reset: 'M4 12a8 8 0 1 0 2.4-5.7M4 4v4h4',
  print: 'M7 9V3h10v6M7 17H4v-7h16v7h-3M7 14h10v7H7z',
  folder: 'M3 6.5A1.5 1.5 0 0 1 4.5 5H9l2 2h8.5A1.5 1.5 0 0 1 21 8.5v9a1.5 1.5 0 0 1-1.5 1.5h-15A1.5 1.5 0 0 1 3 17.5z',
  token: 'M4 7h16v10H4zM8 12h.01M12 12h.01M16 12h.01',
  lock: 'M6 11h12v10H6zM8.5 11V8a3.5 3.5 0 0 1 7 0v3',
  sparkle: 'M12 3v4M12 17v4M3 12h4M17 12h4M6 6l2.5 2.5M15.5 15.5L18 18M6 18l2.5-2.5M15.5 8.5L18 6',
  wand: 'M4 20L15 9M14 4v2M19 9h2M17.5 6.5l1.5-1.5M10 4.5l.5 1.5M18 13l1.5.5',
  // tag icons
  door: 'M5 21V5a2 2 0 0 1 2-2h10a2 2 0 0 1 2 2v16M3 21h18M15 12h.01',
  garage: 'M3 21V9l9-5 9 5v12M7 21v-8h10v8M7 16h10',
  office: 'M4 6h16v10H4zM9 20h6M12 16v4',
  pantry: 'M5 3h14v18H5zM5 12h14M9 7.5h.01M9 16.5h.01',
  lamp: 'M9 21h6M12 21v-6M7 9l5-6 5 6zM12 9v6',
  car: 'M5 16h14l-1.5-6h-11zM7 16v3M17 16v3M7.5 13h.01M16.5 13h.01',
  bed: 'M3 18V8M3 14h18v4M21 18v-6a2 2 0 0 0-2-2h-8v4',
  gate: 'M4 21V5M20 21V5M4 9h16M4 15h16M9 9v6M15 9v6',
  mail: 'M3 6h18v12H3zM3 7l9 6 9-6',
  coffee: 'M4 9h13v5a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5zM17 11h1.5a2.5 2.5 0 0 1 0 5H17M8 3v3M12 3v3',
  kitchen: 'M7 3v8M5 3v4a2 2 0 0 0 4 0V3M7 11v10M17 3c-2 1.5-3 4-3 7h3v11',
  sofa: 'M4 11V8a2 2 0 0 1 2-2h12a2 2 0 0 1 2 2v3M2 13a2 2 0 0 1 4 0v2h12v-2a2 2 0 0 1 4 0v5H2zM5 18v2M19 18v2',
  box: 'M3 7l9-4 9 4v10l-9 4-9-4zM3 7l9 4 9-4M12 11v10'
};
const ico = (n, s = 16, w = 1.75) => `<svg width="${s}" height="${s}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${w}" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="${P[n] || P.tag}"/></svg>`;
const MARK = (s = 24) => `<svg width="${s}" height="${s}" viewBox="0 0 32 32" role="img" aria-label="Knura"><rect x="2" y="2" width="28" height="28" rx="8" fill="none" stroke="var(--accent)" stroke-width="2.2"/><rect x="8.5" y="8.5" width="15" height="15" rx="4.5" fill="none" stroke="var(--accent)" stroke-width="2"/><rect x="12.75" y="12.75" width="6.5" height="6.5" rx="1.8" fill="var(--s-core,var(--fg))"/><path d="M3.2 7.6C3.2 4.9 5 3.2 7.6 3.2h16.8c2.6 0 4.4 1.7 4.4 4.4c-1.4.9-2.4.2-3.4-.4c-1.1.9-2.3 1.1-3.4.2c-1.2 1-2.6 1-3.8 0c-1.3 1-2.6.9-3.8 0c-1.2 1-2.6 1-3.8 0c-1.1.9-2.4.9-3.5-.1c-1 .7-2 1.1-2.9.3z" fill="var(--s-cap,transparent)"/></svg>`;
const esc = s => String(s == null ? '' : s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const $ = id => document.getElementById(id);
// The same icons the setup page offers, plus a few more. Only these names ever reach the page.
const ICONS = [['door', 'Front door'], ['kitchen', 'Kitchen'], ['sofa', 'Living room'], ['bed', 'Bedroom'], ['garage', 'Garage'], ['office', 'Office'], ['pantry', 'Pantry'], ['car', 'Car'], ['box', 'Storage'], ['lamp', 'Lamp'], ['mail', 'Mailbox'], ['gate', 'Gate'], ['coffee', 'Coffee'], ['lock', 'Lock'], ['house', 'House']];
const iconOf = t => (t && ICONS.some(x => x[0] === t.icon)) ? t.icon : 'tag';

// ---------- state ----------
const S = {
  screen: 'loading', session: null, status: null, settings: null, tags: [], conns: [], taps: [], days: null, reach: null, lan: null, tokens: null,
  range: '7', words: null, ppSaved: false, logs: null, logFilter: 'all', logQ: '', logLive: true, q: '', tagSort: 'last',
  tapRes: 'all', tapTag: 'all', tapPage: 1, showAll: false, authErr: '', busy: false, pair: null, drawer: false
};
const store = { get(k) { try { return localStorage.getItem('knura.dashboard.' + k); } catch (e) { return null; } }, set(k, v) { try { if (v == null) localStorage.removeItem('knura.dashboard.' + k); else localStorage.setItem('knura.dashboard.' + k, v); } catch (e) { /* private window */ } } };
// Light or dark: saved on this browser (the setup page reads the same setting), or follows the device.
const themePref = () => { const t = store.get('theme'); return t === 'light' || t === 'dark' ? t : 'system'; };
const curTheme = () => document.documentElement.dataset.theme || (matchMedia('(prefers-color-scheme: light)').matches ? 'light' : 'dark');
function setTheme(t) {
  if (t === 'light' || t === 'dark') { document.documentElement.dataset.theme = t; store.set('theme', t); }
  else { delete document.documentElement.dataset.theme; store.set('theme', null); }
}
{ const t = themePref(); if (t !== 'system') document.documentElement.dataset.theme = t; }
// Themes (themes.js): an everyday look, its accent, and holiday themes by date. Saved on this
// browser like light and dark. Holidays by date are on unless turned off.
const TH = window.KnuraThemes;
const lookPrefs = () => ({ look: store.get('look') || 'default', accent: store.get('accent') || 'orange', dynamic: store.get('holidays') !== 'off' });
const applyLook = () => TH && TH.apply(lookPrefs());
applyLook();

// ---------- API ----------
async function api(method, path, body) {
  const opts = { method, credentials: 'same-origin', headers: { 'X-Knura-Request': '1' } };
  if (body !== undefined) { opts.headers['Content-Type'] = 'application/json'; opts.body = JSON.stringify(body); }
  let r;
  try { r = await fetch(path, opts); } catch (e) { return { ok: false, status: 0, json: { detail: 'Knura isn’t answering. Is it still running?' } }; }
  let json = null;
  if ((r.headers.get('Content-Type') || '').includes('json')) { try { json = await r.json(); } catch (e) { /* empty */ } }
  if (r.status === 401 && S.screen !== 'signin' && path !== '/v1/session' && path !== '/v1/password') { closeLayer(); S.screen = 'signin'; render(); }
  return { ok: r.ok, status: r.status, json };
}
const why = r => (r.json && r.json.detail) ? r.json.detail.charAt(0).toUpperCase() + r.json.detail.slice(1) + (/[.!?]$/.test(r.json.detail) ? '' : '.') : 'Something went wrong (' + r.status + ').';

const DAYS = 60; // enough to compare the last 30 days with the 30 before
async function loadAll() {
  const [st, set, tg, cn, tp, dy] = await Promise.all([api('GET', '/v1/status'), api('GET', '/v1/settings'), api('GET', '/v1/tags'),
    api('GET', '/v1/connections'), api('GET', '/v1/taps?limit=1000'), api('GET', '/v1/taps/days?days=' + DAYS)]);
  if (st.ok) S.status = st.json;
  if (set.ok) S.settings = set.json;
  if (tg.ok) S.tags = tg.json.tags;
  if (cn.ok) S.conns = cn.json.connections;
  if (tp.ok) S.taps = tp.json.taps;
  if (dy.ok) S.days = dy.json;
  const tk = await api('GET', '/v1/tokens');
  S.tokens = tk.ok && Array.isArray(tk.json.tokens) ? tk.json.tokens.filter(t => typeof t === 'string') : null;
  const od = await api('GET', '/v1/settings/other-devices');
  S.lan = od.ok ? od.json : null;
  if (route() === 'logs') await loadLogs();
}
async function loadReach() {
  const r = await api('GET', '/v1/reach');
  S.reach = r.ok ? r.json : { reachable: false, detail: why(r) };
  if (S.screen === 'app' && !layerOpen()) render();
}

// ---------- words ----------
const plural = (n, w, ws) => n + ' ' + (n === 1 ? w : (ws || w + 's'));
const tagName = t => t ? (t.label || 'Tag ' + t.uid.slice(-4)) : 'Unknown tag';
const tagByUid = uid => S.tags.find(t => t.uid === uid);
const phones = () => (S.settings && S.settings.phones) || [];
const homeName = () => (S.settings && S.settings.name) || (S.status && S.status.name) || 'Knura';
const RESULT = { ok: ['ok', 'Genuine'], replay: ['bad', 'Copied link'], rejected: ['bad', 'Not genuine'], refused: ['warn', 'Not allowed'], malformed: ['warn', 'Broken link'] };
const resultOf = s => RESULT[Object.keys(RESULT).find(k => k === s)] || ['', String(s)];
const result = s => { const [tone, word] = resultOf(s); return `<span class="st ${tone === 'bad' ? 'bad' : ''}"><i class="dot ${tone}"></i>${esc(word)}</span>`; };
const good = e => e.status === 'ok';
const tapWhat = e => e.status === 'ok' ? (e.actions ? 'Ran ' + plural(e.actions, 'action') : 'No actions to run')
  : e.status === 'refused' ? (e.tapper ? 'This phone isn’t allowed to use the tag. Nothing ran.' : 'Tapped without the Knura app, and the tag only works for your phones. Nothing ran.')
  : e.status === 'replay' ? 'Someone reused an old tap. Nothing ran.' : e.status === 'rejected' ? 'The signature didn’t match. Nothing ran.' : 'The link was broken or cut short. Nothing ran.';
const tapPhone = e => e.tapper ? esc(e.tapper.phone) + (e.tapper.confirmed ? '' : ' <span class="muted">(unconfirmed)</span>') : '<span class="muted">Without the app</span>';
const t0 = e => Date.parse(e.time);
const D = 86400000;
const startOfDay = t => { const d = new Date(t); d.setHours(0, 0, 0, 0); return d.getTime(); };
function ago(iso) {
  if (!iso) return 'never';
  const s = Math.max(0, (Date.now() - (typeof iso === 'number' ? iso : Date.parse(iso))) / 1000);
  if (s < 60) return 'just now';
  if (s < 3600) return Math.floor(s / 60) + ' min ago';
  if (s < 86400) return Math.floor(s / 3600) + ' h ago';
  if (s < 172800) return 'yesterday';
  return Math.floor(s / 86400) + ' days ago';
}
function when(iso) {
  const t = typeof iso === 'number' ? iso : Date.parse(iso);
  if (!t) return 'Never';
  const s = (Date.now() - t) / 1000, d = new Date(t), tm = d.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  if (s >= 0 && s < 60) return 'Just now';
  if (s >= 0 && s < 3600) return Math.floor(s / 60) + ' min ago';
  if (startOfDay(t) === startOfDay(Date.now())) return 'Today, ' + tm;
  if (startOfDay(t) === startOfDay(Date.now() - D)) return 'Yesterday, ' + tm;
  if (s < 6 * 86400) return d.toLocaleDateString([], { weekday: 'short' }) + ', ' + tm;
  return d.toLocaleDateString([], { month: 'short', day: 'numeric' }) + ', ' + tm;
}
const small = () => window.innerWidth <= 560;
function whenShort(iso) {
  const t = Date.parse(iso), d = new Date(t);
  if (Date.now() - t < 3600e3) return Math.max(1, Math.floor((Date.now() - t) / 60e3)) + ' min';
  if (startOfDay(t) === startOfDay(Date.now())) return d.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  if (startOfDay(t) === startOfDay(Date.now() - D)) return 'Yesterday';
  return (d.getMonth() + 1) + '/' + d.getDate();
}
const whenT = iso => small() ? whenShort(iso) : when(iso);
const shortDate = iso => new Date(iso).toLocaleDateString([], { month: 'short', day: 'numeric' });
function uptime(sec) {
  if (sec < 3600) return plural(Math.max(1, Math.floor(sec / 60)), 'minute');
  if (sec < 172800) return plural(Math.floor(sec / 3600), 'hour');
  return plural(Math.floor(sec / 86400), 'day');
}
const sum = a => a.reduce((x, y) => x + y, 0);
const bare = u => String(u || '').replace(/^https?:\/\//, '');

// ---------- actions (connectors) ----------
const KINDS = { homeassistant: ['Home Assistant', 'house'], matter: ['Matter bridge', 'matter'], webhook: ['Webhook', 'link'], ntfy: ['Phone alert (ntfy)', 'bell'] };
const kindOf = c => KINDS[Object.keys(KINDS).find(k => k === c.type)] || ['Action', 'bolt']; // only our own type names reach the page
const slug = v => String(v).toLowerCase().trim().replace(/[^a-z0-9_-]+/g, '-').replace(/^[-_]+|[-_]+$/g, '').slice(0, 32);
const connBy = (type, id) => S.conns.find(c => c.type === type && c.id === id);
// knurgN reports Java's names for network errors; say them in words.
const plain = d => !d ? '' : /ConnectTimeout|HttpTimeout|timed out/i.test(d) ? 'no answer in time. Is the address right, and is it running?'
  : /ConnectException|refused/i.test(d) ? 'the connection was refused. Is it running?'
  : /UnknownHost|UnresolvedAddress/i.test(d) ? 'that address doesn’t exist' : d;
const OUTCOME = { delivered: 'Delivered', refused: 'Refused', expired: 'Didn’t get through', failed: 'Didn’t get through' };
function connState(c) {
  const l = c.last;
  if (!l) return ['', 'Not used yet', 'No tap or test since Knura started'];
  const ok = l.result === 'delivered';
  const word = (l.test ? 'Test ' : 'Tap ') + (OUTCOME[Object.keys(OUTCOME).find(k => k === l.result)] || 'ended').toLowerCase();
  return ok ? ['ok', 'Working', word + ' ' + ago(l.time)] : ['bad', 'Not answering', word + ' ' + ago(l.time) + (l.detail ? ': ' + plain(l.detail) : '')];
}
const badConns = () => S.conns.filter(c => connState(c)[0] === 'bad');

// ---------- health checks ----------
const OLD_BACKUP_DAYS = 90;
function checks() {
  const st = S.status || {}, out = [];
  out.push({ tone: 'ok', t: 'Knura is running', s: 'Up ' + uptime(st.uptimeSeconds || 0) + ' · checking taps on this computer' });
  const r = S.reach;
  if (!r) out.push({ tone: '', t: 'Checking whether phones can reach this computer…', s: 'This takes a few seconds' });
  else if (!r.publicUrl) out.push({ tone: 'bad', t: 'Phones can’t reach this computer yet', s: 'There’s no public address, so taps away from this computer have nowhere to go.', fix: ['/setup', 'Set up an address'] });
  else if (r.restart) out.push({ tone: 'warn', t: 'Restart Knura to use the new address', s: 'The address changed to ' + bare(r.publicUrl) + '. Phone pairing and tap.knura.io use the old one until Knura restarts.' });
  else if (r.reachable) out.push({ tone: 'ok', t: 'Phones can reach this computer', s: bare(r.publicUrl) + ' answers' });
  else out.push({ tone: 'bad', t: 'Phones can’t reach this computer', s: bare(r.publicUrl) + ' didn’t answer (' + (r.detail || 'no answer') + '). If you use Tailscale, check that it’s running.', fix: ['recheck', 'Check again'] });
  if (st.resolverOwner) out.push({ tone: 'ok', t: 'tap.knura.io forwards your taps', s: 'Tags made with the tap.knura.io link reach you here' });
  const used = S.tags.filter(t => t.actions && t.actions.length).length, bad = badConns();
  if (!S.conns.length) out.push({ tone: 'warn', t: 'No actions yet', s: 'Taps are checked, but nothing happens when a tag is tapped.', fix: ['#actions', 'Add an action'] });
  else if (bad.length) out.push({ tone: 'bad', t: bad.map(c => c.id).join(', ') + (bad.length === 1 ? ' isn’t answering' : ' aren’t answering'), s: connState(bad[0])[2], fix: ['#actions', 'See actions'] });
  else out.push({ tone: 'ok', t: plural(S.conns.length, 'action') + ' ready', s: S.conns.map(c => c.id).join(', ') + ' · used by ' + plural(used, 'tag') });
  if (st.backup) {
    const b = st.backup, last = [b.file, b.sheet].filter(Boolean).sort().pop(), days = b.file ? Math.floor((Date.now() - Date.parse(b.file)) / D) : 0;
    if (!last) out.push({ tone: 'bad', t: 'Your master key has no backup', s: 'Every tag’s keys come from it. If this computer dies without a backup, your tags stop working.', fix: ['#backup', 'Make a backup'] });
    else if (!b.file) out.push({ tone: 'warn', t: 'Only a recovery sheet so far', s: 'Printed ' + ago(b.sheet) + '. A backup file also keeps your tags’ names and actions.', fix: ['#backup', 'Make a backup file'] });
    else if (days > OLD_BACKUP_DAYS) out.push({ tone: 'warn', t: 'Your backup is ' + days + ' days old', s: 'Names, actions and settings changed since then may be missing from it.', fix: ['#backup', 'Make a fresh one'] });
    else out.push({ tone: 'ok', t: 'Your master key is backed up', s: 'Backup file made ' + ago(b.file) + (b.sheet ? ' · recovery sheet printed ' + ago(b.sheet) : '') });
  }
  if (S.settings && S.settings.codeClone) out.push({ tone: 'bad', t: 'Your settings are inside the code folder', s: 'Deleting ' + S.settings.codeClone + ' to download Knura again would delete your master key too. Move the settings folder somewhere else.', fix: ['#backup', 'How to fix it'] });
  const ph = phones();
  out.push(ph.length ? { tone: 'ok', t: ph.length === 1 ? 'A phone is paired' : ph.length + ' phones are paired', s: ph.join(', ') + ' can add tags' }
    : { tone: '', t: 'No phone paired', s: 'Add tags with a USB reader and knurctl, or pair a phone.', fix: ['#phones', 'Pair a phone'] });
  const rank = { bad: 0, warn: 1, '': 2, ok: 3 };
  return out.sort((a, b) => rank[a.tone] - rank[b.tone]);
}
const needs = () => checks().filter(c => c.tone === 'warn' || c.tone === 'bad');
const fixBtn = (c, primary) => !c.fix ? '' : /^[/#]/.test(c.fix[0]) ? `<a class="btn sm${primary ? ' p' : ''}" href="${c.fix[0]}">${c.fix[1]}</a>` : `<button class="btn sm${primary ? ' p' : ''}" data-act="${c.fix[0]}">${c.fix[1]}</button>`;

// ---------- time ranges and charts ----------
const RANGES = [['today', 'Today'], ['7', '7 days'], ['14', '14 days'], ['30', '30 days']];
const rangeWord = r => ({ today: 'today', 7: 'the last 7 days', 14: 'the last 14 days', 30: 'the last 30 days', all: 'everything kept' })[r];
const dayList = () => (S.days && Array.isArray(S.days.days)) ? S.days.days : [];
function inRange(list, range) {
  if (range === 'all') return list;
  const since = range === 'today' ? startOfDay(Date.now()) : startOfDay(Date.now() - (+range - 1) * D);
  return list.filter(e => t0(e) >= since);
}
// Genuine and stopped taps in the range and in the one before it, for the numbers on Home.
function counts(range) {
  if (range === 'today') {
    const s = startOfDay(Date.now()), y = s - D, now = Date.now() - D;
    return { ok: S.taps.filter(e => good(e) && t0(e) >= s).length, stopped: S.taps.filter(e => !good(e) && t0(e) >= s).length,
      before: S.taps.filter(e => good(e) && t0(e) >= y && t0(e) <= now).length, vs: 'vs yesterday by now' };
  }
  const n = +range, d = dayList(), part = d.slice(-n), prev = d.length >= 2 * n ? d.slice(-2 * n, -n) : [];
  return { ok: sum(part.map(x => x.ok)), stopped: sum(part.map(x => x.stopped)), before: sum(prev.map(x => x.ok)), vs: 'vs the ' + n + ' days before' };
}
function buckets(range) {
  if (range === 'today') {
    const s = startOfDay(Date.now()), h = new Date().getHours(), all = new Array(24).fill(0), bad = new Array(24).fill(0);
    S.taps.forEach(e => { if (t0(e) >= s) { const i = new Date(t0(e)).getHours(); all[i]++; if (!good(e)) bad[i]++; } });
    const lab = i => new Date(2000, 0, 1, i).toLocaleTimeString([], { hour: 'numeric' });
    return { all, bad, labels: all.map((_, i) => i % 6 === 0 ? lab(i) : ''), tip: i => lab(i), future: h + 1, partial: h };
  }
  const n = +range, part = dayList().slice(-n);
  const all = part.map(x => x.ok + x.stopped), bad = part.map(x => x.stopped), every = n <= 7 ? 1 : n <= 14 ? 2 : 5;
  const md = iso => { const d = new Date(iso + 'T12:00:00'); return (d.getMonth() + 1) + '/' + d.getDate(); };
  return { all, bad, labels: part.map((x, i) => (part.length - 1 - i) % every === 0 ? md(x.day) : ''), future: part.length, partial: part.length - 1,
    tip: i => new Date(part[i].day + 'T12:00:00').toLocaleDateString([], { weekday: 'short', month: 'numeric', day: 'numeric' }) + (i === part.length - 1 ? ' (today, so far)' : '') };
}
const charts = new Map();
let ro;
function nice(m) {
  m = Math.max(4, m); const raw = m / 2, mag = Math.pow(10, Math.floor(Math.log10(raw)));
  for (const k of [1, 1.5, 2, 2.5, 3, 4, 5, 6, 8, 10]) { const v = k * mag; if (v >= raw && Number.isInteger(v)) return v; }
  return Math.ceil(raw);
}
// Bars of every tap, with the stopped part in red; today's bar is outlined because the day isn't over.
function drawChart(el) {
  const c = charts.get(el.id); if (!c) return;
  const W = el.clientWidth, H = el.clientHeight; if (W < 40) return;
  const { all, bad, labels, partial, future } = c, n = all.length, L = 28, B = H - 22, T = 14, step = nice(Math.max(0, ...all)), max = step * 2, nar = W < 520;
  const bw = (W - L) / Math.max(1, n), w = Math.max(2, Math.min(40, bw * .56)), vals = bw > 26;
  let s = `<svg viewBox="0 0 ${W} ${H}" role="img" aria-label="${esc(c.label)}">`;
  for (const v of [0, step, max]) { const y = B - (B - T) * v / max; s += `<line x1="${L}" x2="${W}" y1="${y}" y2="${y}" stroke="var(--line)"${v ? ' stroke-dasharray="2 4"' : ''}/><text x="${L - 8}" y="${y + 4}" text-anchor="end" fill="var(--muted)" font-size="11">${v}</text>`; }
  all.forEach((v, i) => {
    if (i >= future) return;
    const x = L + i * bw + (bw - w) / 2, h = (B - T) * v / max, hb = (B - T) * bad[i] / max, part = i === partial;
    s += `<g><title>${esc(c.tip ? c.tip(i) : labels[i])}: ${plural(v, 'tap')}${bad[i] ? ', ' + bad[i] + ' stopped' : ''}</title>`;
    s += part ? `<rect x="${x + .5}" y="${B - h + .5}" width="${w - 1}" height="${Math.max(0, h - 1)}" rx="2" fill="none" stroke="var(--bar)" stroke-dasharray="3 3"/>`
      : `<rect x="${x}" y="${B - h}" width="${w}" height="${h}" rx="2" fill="var(--bar)"/>`;
    if (bad[i]) s += `<rect x="${x}" y="${B - h}" width="${w}" height="${Math.max(hb, 3)}" rx="2" fill="var(--bad)"/>`;
    if (vals && v) s += `<text x="${x + w / 2}" y="${B - h - 6}" text-anchor="middle" fill="var(--fg2)" font-size="11">${v}</text>`;
    s += '</g>';
    if (labels[i] && (!nar || n <= 7 || (n - 1 - i) % (n > 14 ? 10 : 4) === 0)) s += `<text x="${x + w / 2}" y="${H - 4}" text-anchor="middle" fill="var(--muted)" font-size="11">${esc(labels[i])}</text>`;
  });
  el.innerHTML = s + '</svg>';
}
function mountCharts() {
  if (!ro && window.ResizeObserver) ro = new ResizeObserver(es => es.forEach(e => drawChart(e.target)));
  if (ro) ro.disconnect();
  for (const id of charts.keys()) { const el = $(id); if (el) { if (ro) ro.observe(el); drawChart(el); } }
}
const spark = vals => { const m = Math.max(1, ...vals), w = 4, g = 2; return `<svg width="${vals.length * (w + g)}" height="20" aria-hidden="true">${vals.map((v, i) => `<rect x="${i * (w + g)}" y="${20 - Math.max(1, 18 * v / m)}" width="${w}" height="${Math.max(1, 18 * v / m)}" rx="1" fill="${i === vals.length - 1 ? 'var(--muted)' : 'var(--bar)'}"/>`).join('')}</svg>`; };
const tagDays = (t, n) => { const d = S.days && S.days.tags && S.days.tags[t.uid]; return d ? d.slice(-n) : new Array(n).fill(0); };
const lastTapOf = uid => S.taps.find(e => e.uid === uid);

// ---------- layer: toasts, dialogs, the side sheet, popovers ----------
function toast(msg) {
  const box = $('toasts'); if (!box) return;
  const t = document.createElement('div'); t.className = 'toast'; t.innerHTML = ico('check', 16, 2.2) + '<span></span>';
  t.querySelector('span').textContent = msg; box.appendChild(t);
  while (box.children.length > 3) box.firstChild.remove();
  setTimeout(() => t.remove(), 3600);
}
const layer = () => $('modal-root');
const layerOpen = () => !!layer().firstChild;
let layerBack = null;
function closeLayer() { layer().innerHTML = ''; if (layerBack && document.contains(layerBack)) layerBack.focus(); layerBack = null; }
function openLayer(html) {
  if (!layerOpen()) layerBack = document.activeElement;
  layer().innerHTML = html;
}
const dh = t => `<div class="dh"><h2>${t}</h2><button type="button" class="ib" data-close aria-label="Close">${ico('x')}</button></div>`;
/** An in-page dialog. Clicking outside it, Escape or a [data-close] button closes it. */
function dialog(html, opts = {}) {
  openLayer(`<div class="scrim" data-scrim><div class="dialog${opts.wide ? ' wide' : ''}" role="dialog" aria-modal="true">${html}</div></div>`);
  const box = layer().querySelector('.dialog');
  opts.mount && opts.mount(box);
  const f = box.querySelector('input:not([readonly]),.btn.p,.btn.danger') || box.querySelector('button'); f && f.focus();
  return box;
}
/** Instead of the browser's confirm(): a dialog with Cancel and one button that does it. */
function confirmBox(title, text, label, fn, danger = true) {
  const box = dialog(`${dh(esc(title))}<div class="db"><p>${text}</p></div><div class="df"><button class="btn" data-close>Cancel</button><button class="btn ${danger ? 'danger solid' : 'p'}" data-ok>${esc(label)}</button></div>`);
  box.querySelector('[data-ok]').addEventListener('click', () => { closeLayer(); fn(); });
}
function popover(anchor, html) {
  const r = anchor.getBoundingClientRect(), right = r.left > window.innerWidth / 2;
  openLayer(`<div class="scrim clear" data-scrim></div><div class="pop" role="dialog" aria-label="Notifications" style="top:${Math.round(r.bottom + 6)}px;${right ? 'right:' + Math.round(Math.max(16, window.innerWidth - r.right)) : 'left:' + Math.round(Math.max(16, r.left))}px">${html}</div>`);
}
function copy(text, what) { try { navigator.clipboard.writeText(text).then(() => toast(what + ' copied'), () => toast('Couldn’t copy. Select it and copy it yourself.')); } catch (e) { toast('Couldn’t copy. Select it and copy it yourself.'); } }
function save(name, text, type) {
  const a = document.createElement('a');
  a.href = URL.createObjectURL(new Blob([text], { type })); a.download = name;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 30000);
  toast('Downloaded ' + name);
}

// ---------- notifications ----------
// What needs a look, plus taps that were stopped in the last week. "Mark all read" is kept on this browser:
// read stopped taps leave the list, and problems that were already listed stop lighting the bell
// (they stay listed until they are fixed, and light it again if they come back).
const readAt = () => +(store.get('readAt') || 0);
// Numbers are left out so "Your backup is 31 days old" is the same problem the next day.
const noteKey = c => String(c.t).replace(/\d+/g, '#');
const readNeeds = () => { try { const v = JSON.parse(store.get('readNeeds') || '[]'); return Array.isArray(v) ? v : []; } catch (e) { return []; } };
const stoppedRecent = () => S.taps.filter(e => !good(e) && t0(e) > Date.now() - 7 * D && t0(e) > readAt()).slice(0, 6);
const newNeeds = () => { const r = readNeeds(); return needs().filter(c => !r.includes(noteKey(c))); };
const unread = () => newNeeds().length + stoppedRecent().length;
function markAllRead() {
  store.set('readAt', String(Date.now()));
  const n = needs().map(noteKey);
  store.set('readNeeds', n.length ? JSON.stringify(n) : null);
}
function notesPop(btn) {
  const n = needs(), st = stoppedRecent(), r = readNeeds();
  popover(btn, `<div class="ph"><h2>Notifications</h2>${unread() ? '<button class="btn sm ghost r" data-act="read-all">Mark all read</button>' : ''}</div>
    ${n.map(c => `<a class="note" href="${c.fix && /^#/.test(c.fix[0]) ? c.fix[0] : '#home'}" data-close><i class="dot ${c.tone}"></i><div><p style="${r.includes(noteKey(c)) ? '' : 'font-weight:500'}">${esc(c.t)}</p><small>${esc(c.s)}${r.includes(noteKey(c)) ? ' · Stays here until it’s fixed' : ''}</small></div></a>`).join('')}
    ${st.map(e => `<button class="note" style="border:0;background:none;text-align:left;border-top:1px solid var(--line)" data-tap="${S.taps.indexOf(e)}"><i class="dot ${resultOf(e.status)[0]}"></i><div><p style="font-weight:500">${esc(resultOf(e.status)[1])} on ${esc(tagName(tagByUid(e.uid) || (e.uid ? { uid: e.uid } : null)))}</p><small>${esc(when(e.time))}</small></div></button>`).join('')}
    ${n.length || st.length ? '' : '<div class="empty">You’re all caught up.</div>'}`);
}

// ---------- shell ----------
const NAV = [['home', 'home', 'Home'], ['tags', 'tag', 'Tags'], ['taps', 'activity', 'Taps'], ['actions', 'bolt', 'Actions'], ['phones', 'phone', 'Phones and readers']];
const NAV2 = [['backup', 'key', 'Keys and backup'], ['logs', 'term', 'Logs'], ['config', 'gear', 'Settings']];
const TITLES = { home: 'Home', tags: 'Tags', taps: 'Taps', actions: 'Actions', phones: 'Phones and readers', backup: 'Keys and backup', logs: 'Logs', config: 'Settings' };
const crumb = (...parts) => `<span class="hide-sm" style="display:flex;gap:6px"><span>${esc(homeName())}</span><span>/</span></span>` + parts.map((p, i, a) => i === a.length - 1 ? `<b>${p}</b>` : `<span>${p}</span><span>/</span>`).join('');
function rangeSeg(withAll) {
  return `<div class="seg" role="group" aria-label="Time range">${RANGES.concat(withAll ? [['all', 'All']] : []).map(([k, l]) => `<button data-range="${k}" aria-pressed="${S.range === k}"${k === '30' || k === 'all' ? ' class="hide-sm"' : ''}>${l}</button>`).join('')}</div>`;
}
function backupDot() {
  const b = S.status && S.status.backup;
  if (!b) return '';
  return !b.file && !b.sheet ? '<i class="dot bad"></i>' : !b.file || (Date.now() - Date.parse(b.file)) / D > OLD_BACKUP_DAYS ? '<i class="dot warn"></i>' : '';
}
function shell(sec, crumbs, body, opts = {}) {
  const n = needs(), un = unread(), light = curTheme() === 'light';
  const item = ([r, i, l]) => `<a class="nav" href="#${r}"${sec === r ? ' aria-current="page"' : ''}>${ico(i)}${l}${r === 'tags' ? `<em class="ct">${S.tags.length}</em>` : ''}${r === 'actions' && badConns().length ? '<i class="dot bad"></i>' : ''}${r === 'backup' ? backupDot() : ''}</a>`;
  const c = TH && TH.current();
  return `<div class="app${S.drawer ? ' open' : ''}"><aside aria-label="Main">
    <a class="ws" href="#home">${MARK(24)}<span style="flex:1;min-width:0"><b>${esc(homeName())}</b><small><i class="dot ${n.some(x => x.tone === 'bad') ? 'bad' : n.length ? 'warn' : 'ok'}"></i><span class="mono" style="font-size:11px">${esc(location.host)}</span></small></span></a>
    <button class="search" data-act="cmd">${ico('search', 14)}Search or jump to<kbd>${/Mac|iPhone|iPad/.test(navigator.platform) ? '⌘' : 'Ctrl '}K</kbd></button>
    ${NAV.map(item).join('')}<div class="navh">This computer</div>${NAV2.map(item).join('')}
    <div class="side-foot"><a class="nav" href="https://docs.knura.io/home/dashboard" target="_blank" rel="noreferrer">${ico('help')}Help and docs</a>
      ${S.session && S.session.signedIn ? `<button class="nav" style="border:0;background:none;width:100%;cursor:pointer" data-act="signout">${ico('out')}Sign out</button>` : ''}</div>
  </aside>${S.drawer ? '<div class="drawer-scrim" data-act="drawer"></div>' : ''}
  <main><div class="top"><button class="ib menu-btn" data-act="drawer" aria-label="Open menu" aria-expanded="${S.drawer}">${ico('menu', 18)}</button>
    <nav class="crumb" aria-label="Breadcrumb">${crumbs}</nav><span class="sp"></span>
    ${c && c.season ? `<a class="season hide-sm" href="#config" title="Change in Settings">${esc(c.season.name)}</a>` : ''}
    ${opts.range ? rangeSeg(opts.range === 'all') : ''}
    <button class="ib b" data-act="theme" aria-label="Switch to ${light ? 'dark' : 'light'} mode" title="Switch to ${light ? 'dark' : 'light'} mode">${ico(light ? 'moon' : 'sun')}</button>
    <button class="ib b" data-act="notes" aria-label="Notifications${un ? ', ' + un + ' to look at' : ''}">${ico('bell')}${un ? '<i class="badge"></i>' : ''}</button>
  </div><div class="content" id="content">${TH ? TH.strip() : ''}${body}</div></main></div>`;
}
const head = (title, sub, buttons = '') => `<div class="head"><div><h1>${title}</h1>${sub ? `<div class="sub">${sub}</div>` : ''}</div>${buttons}</div>`;

// ---------- sign in ----------
function vSignin() {
  const light = curTheme() === 'light';
  return `<div class="auth"><div class="box"><div class="logo">${MARK(28)}Knura<span class="sp"></span><button class="ib b" data-act="theme" aria-label="Switch to ${light ? 'dark' : 'light'} mode">${ico(light ? 'moon' : 'sun')}</button></div>
    <h1>Sign in</h1><div class="sub">to ${esc(homeName())} on <span class="mono">${esc(location.host)}</span></div>
    <form data-form="signin" novalidate>
      ${S.authErr ? `<div class="err" role="alert">${ico('shield', 16)}<span>${esc(S.authErr)}</span></div>` : ''}
      <div class="field"><label for="pw">Page password</label><div class="inwrap" style="position:relative"><input class="in" id="pw" type="password" autocomplete="current-password" style="padding-left:10px;padding-right:36px"><button type="button" class="ib" data-act="eye" data-for="pw" aria-label="Show password">${ico('eye')}</button></div><span class="hint">The one you made during setup</span></div>
      <button class="btn p full"${S.busy ? ' disabled' : ''}>${S.busy ? 'Signing in…' : 'Sign in'}</button>
    </form>
    <p class="foot">Forgot it? On the Knura computer, delete <b class="mono">knurd-admin-password</b> from the settings folder, then open this page there to make a new one.</p></div></div>`;
}

// ---------- home ----------
function tapTable(list, o = {}) {
  if (!list.length) return `<div class="empty"><b>${o.empty || 'No taps here'}</b>Taps show up a moment after someone taps a tag.</div>`;
  return `<div class="tw"><table class="num"><thead><tr>${o.tag !== false ? '<th>Tag</th>' : ''}<th>Result</th><th class="hide-md">What happened</th><th class="hide-sm">Phone</th>${o.counter ? '<th class="hide-sm">Tap #</th>' : ''}<th class="r">When</th></tr></thead><tbody>${list.map(e => {
    const t = e.uid && tagByUid(e.uid);
    return `<tr class="link" data-tap="${S.taps.indexOf(e)}" tabindex="0">${o.tag !== false ? `<td><div class="tn"><span class="ti">${ico(iconOf(t), 14)}</span>${e.uid ? esc(tagName(t || { uid: e.uid })) : '<span class="muted">Unknown</span>'}</div></td>` : ''}<td>${result(e.status)}</td><td class="hide-md ${good(e) ? 'soft' : ''}" style="${good(e) ? '' : 'color:var(--bad)'}">${esc(tapWhat(e))}</td><td class="soft hide-sm">${tapPhone(e)}</td>${o.counter ? `<td class="mono muted hide-sm">${e.uid ? '#' + esc(e.counter) : '–'}</td>` : ''}<td class="r muted">${esc(whenT(e.time))}</td></tr>`;
  }).join('')}</tbody></table></div>`;
}
function vHome() {
  const st = S.status || {}, k = counts(S.range), cs = checks(), n = cs.filter(c => c.tone === 'bad' || c.tone === 'warn');
  const tone = n.some(c => c.tone === 'bad') ? 'bad' : n.length ? 'warn' : 'ok', diff = k.ok - k.before, pct = k.before ? Math.round(diff / k.before * 100) : 0;
  charts.set('ch-home', Object.assign(buckets(S.range), { label: 'Taps per ' + (S.range === 'today' ? 'hour' : 'day') }));
  const bad = badConns(), answering = S.conns.length - bad.length, lastStop = S.taps.find(e => !good(e) && inRange([e], S.range).length);
  const shown = S.tags.slice().sort((a, b) => (lastTapOf(b.uid) ? t0(lastTapOf(b.uid)) : 0) - (lastTapOf(a.uid) ? t0(lastTapOf(a.uid)) : 0)).slice(0, 5);
  const greet = (TH && TH.greeting()) || (new Date().getHours() < 12 ? 'Good morning' : new Date().getHours() < 17 ? 'Good afternoon' : 'Good evening');
  const body = `${head(esc(greet), 'Knura on ' + esc(location.host) + ', up ' + uptime(st.uptimeSeconds || 0), `<button class="btn p" data-act="add-tag">${ico('plus', 14, 2)}Add a tag</button>`)}
  <div class="stack">
  <section class="panel hero" aria-label="Status"><span class="big ${tone}">${ico(tone === 'ok' ? 'check' : 'warn', 20, 2)}</span><span class="t"><b>${n.length ? plural(n.length, 'thing') + ' need' + (n.length === 1 ? 's' : '') + ' a look' : 'Everything is working'}</b><small>${n.length ? esc(n.map(c => c.t).join(' · ')) : 'Taps are checked on this computer and your actions are answering.'}</small></span>${n[0] ? fixBtn(n[0], true) : ''}</section>
  <div class="kpis num">
    <div class="kpi"><div class="l">Genuine taps</div><div class="v">${k.ok}</div><div class="d">${k.before ? `${diff < 0 ? '↓' : '↑'} ${Math.abs(pct)}% ${k.vs}` : 'In ' + rangeWord(S.range)}</div></div>
    <div class="kpi"><div class="l">Stopped</div><div class="v">${k.stopped}${k.stopped ? '<i class="dot bad lg"></i>' : ''}</div><div class="d">${lastStop ? esc(resultOf(lastStop.status)[1] + ' on ' + tagName(tagByUid(lastStop.uid) || (lastStop.uid ? { uid: lastStop.uid } : null))) : 'No copied or forged taps'}</div></div>
    <div class="kpi"><div class="l">Tags</div><div class="v">${S.tags.length}</div><div class="d">${plural(S.tags.filter(t => t.actions && t.actions.length).length, 'runs', 'run')} an action</div></div>
    <div class="kpi"><div class="l">Actions answering</div><div class="v">${answering} <small>of ${S.conns.length}</small>${bad.length ? '<i class="dot bad lg"></i>' : ''}</div><div class="d">${S.conns.length ? esc(bad.map(c => c.id).join(', ') || 'All delivered last time') : 'None added yet'}</div></div>
  </div>
  <div class="g2">
    <div class="stack">
      <section class="panel"><div class="ph"><h2>Taps per ${S.range === 'today' ? 'hour' : 'day'}</h2><div class="r legend"><span><i class="sq" style="background:var(--bar)"></i>Genuine</span><span><i class="sq" style="background:var(--bad)"></i>Stopped</span></div></div><div class="chart" id="ch-home"></div></section>
      <section class="panel"><div class="ph"><h2>Recent taps</h2><a class="lk r" href="#taps">View all ${ico('chev', 14)}</a></div>${tapTable(S.taps.slice(0, 6), { empty: 'No taps yet' })}</section>
    </div>
    <div class="stack">
      <section class="panel" aria-labelledby="hc"><div class="ph"><h2 id="hc">Health checks</h2><div class="r"><button class="btn sm" data-act="recheck">${ico('refresh', 14)}Check again</button></div></div>
        <div class="list checks">${cs.map(c => `<div class="row"><i class="dot ${c.tone}"></i><span class="t"><b>${esc(c.t)}</b><small>${esc(c.s)}</small></span>${fixBtn(c)}</div>`).join('')}</div></section>
      <section class="panel"><div class="ph"><h2>Your tags</h2><a class="lk r" href="#tags">All ${S.tags.length} ${ico('chev', 14)}</a></div>
        ${shown.length ? `<div class="list">${shown.map(t => { const l = lastTapOf(t.uid); return `<a class="row" href="#tag-${t.uid}" style="min-height:52px;padding:8px 16px"><span class="ti">${ico(iconOf(t))}</span><span class="t"><b>${esc(tagName(t))}</b><small>${l ? esc(when(l.time)) : 'No taps yet'}</small></span>${spark(tagDays(t, 7))}</a>`; }).join('')}</div>`
          : `<div class="empty"><b>No tags yet</b>Add your first tag with the Knura app or a USB reader.<br><button class="btn sm p" data-act="add-tag">${ico('plus', 14, 2)}Add a tag</button></div>`}</section>
    </div>
  </div></div>`;
  return shell('home', crumb('Home'), body, { range: true });
}

// ---------- tags ----------
const whoMode = t => !t.who || t.who === 'anyone' ? 'anyone' : t.who === 'phones' ? 'phones' : 'some';
const WHO = { anyone: 'Anyone', phones: 'My phones', some: 'Only some phones' };
function vTags() {
  const q = S.q.toLowerCase(), lt = t => { const l = lastTapOf(t.uid); return l ? t0(l) : 0; };
  let list = S.tags.filter(t => !q || tagName(t).toLowerCase().includes(q) || t.uid.toLowerCase().includes(q));
  list = list.slice().sort(S.tagSort === 'name' ? (a, b) => tagName(a).localeCompare(tagName(b)) : S.tagSort === 'taps' ? (a, b) => sum(tagDays(b, 7)) - sum(tagDays(a, 7)) : (a, b) => lt(b) - lt(a));
  const bad = new Set(badConns().map(c => c.id));
  const body = `${head('Tags', plural(S.tags.length, 'tag') + ' with keys from this computer’s master key', `<button class="btn p" data-act="add-tag">${ico('plus', 14, 2)}Add a tag</button>`)}
  <section class="panel"><div class="ph"><div class="inwrap">${ico('search', 14)}<input class="in" id="q" placeholder="Search by name or UID" value="${esc(S.q)}" autocomplete="off" aria-label="Search tags"></div>
    <div class="r"><select class="in" id="tagsort" aria-label="Sort">${[['last', 'Last tap'], ['taps', 'Most taps'], ['name', 'Name']].map(([v, l]) => `<option value="${v}"${S.tagSort === v ? ' selected' : ''}>${l}</option>`).join('')}</select></div></div>
  ${list.length ? `<div class="tw"><table class="num"><thead><tr><th>Tag</th><th class="hide-md">UID</th><th class="hide-sm">Runs</th><th class="hide-md">Who can use it</th><th>Last 7 days</th><th class="r">Last tap</th></tr></thead><tbody>${list.map(t => {
    const d = tagDays(t, 7), l = lastTapOf(t.uid), acts = t.actions || [];
    return `<tr class="link" data-go="#tag-${t.uid}" tabindex="0"><td><div class="tn"><span class="ti">${ico(iconOf(t), 14)}</span><a href="#tag-${t.uid}">${esc(tagName(t))}</a></div></td><td class="mono muted hide-md">${t.uid}</td><td class="soft hide-sm">${acts.length ? acts.map(a => bad.has(a) ? `<span style="color:var(--bad)">${esc(a)}</span>` : esc(a)).join(', ') : '<span class="muted">Nothing yet</span>'}</td><td class="soft hide-md">${WHO[whoMode(t)]}</td><td class="sparkc"><span style="display:inline-flex;align-items:center;gap:8px">${spark(d)}<span class="muted">${sum(d)}</span></span></td><td class="r muted">${l ? esc(whenT(l.time)) : 'Never'}</td></tr>`;
  }).join('')}</tbody></table></div>`
    : S.tags.length ? `<div class="empty"><b>No tags match “${esc(S.q)}”</b><button class="btn sm ghost" data-act="clear-q">Clear the search</button></div>`
    : `<div class="empty"><b>No tags yet</b>Add one with the Knura app or a USB reader.<br><button class="btn sm p" data-act="add-tag">${ico('plus', 14, 2)}Add a tag</button></div>`}
  </section>`;
  return shell('tags', crumb('Tags'), body);
}
function vTag(uid) {
  const t = tagByUid(uid);
  if (!t) return shell('tags', crumb('<a href="#tags">Tags</a>', 'Not found'), `<div class="panel empty"><b>Knura doesn’t know a tag with the UID <span class="mono">${esc(uid)}</span></b><a class="btn sm" href="#tags">See all tags</a></div>`);
  const hist = S.taps.filter(e => e.uid === t.uid), d = tagDays(t, 14), days = dayList().slice(-14);
  const stopped = days.map(x => hist.filter(e => !good(e) && localDay(e.time) === x.day).length);
  charts.set('ch-tag', { all: d.map((v, i) => v + (stopped[i] || 0)), bad: stopped, label: 'Taps per day, last 14 days', future: d.length, partial: d.length - 1,
    labels: days.map((x, i) => (days.length - 1 - i) % 2 === 0 ? (new Date(x.day + 'T12:00:00').getMonth() + 1) + '/' + new Date(x.day + 'T12:00:00').getDate() : ''),
    tip: i => days[i] ? new Date(days[i].day + 'T12:00:00').toLocaleDateString([], { weekday: 'short', month: 'numeric', day: 'numeric' }) : '' });
  const on = t.actions || [], mode = whoMode(t), some = mode === 'some' ? t.who.split(',') : [], ph = phones();
  const row = c => { const [k, i] = kindOf(c), [tone, word] = connState(c), o = on.includes(c.id); return `<div class="setrow"><span class="ti">${ico(i, 14)}</span><span class="t"><b class="mono" style="font-size:13px">${esc(c.id)}</b><small style="display:flex;align-items:center;gap:6px">${k} · <i class="dot ${tone}"></i>${word}</small></span><button class="sw" role="switch" aria-checked="${o}" aria-label="${esc(c.id)} for ${esc(tagName(t))}" data-toggle="${esc(c.id)}"></button></div>`; };
  const opt = (v, title, sub, extra = '') => `<label><input type="radio" name="who" value="${v}"${mode === v ? ' checked' : ''}><span style="flex:1;min-width:0"><b>${title}</b><small>${sub}</small>${extra}</span></label>`;
  const gone = some.filter(n => !ph.includes(n));
  const body = `<a class="btn sm ghost" href="#tags" style="margin:-4px 0 12px -8px">${ico('back', 14)}All tags</a>
  <div class="head" style="align-items:center"><span class="ti lg">${ico(iconOf(t), 22, 1.6)}</span><div class="grow"><div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap"><h1>${esc(tagName(t))}</h1><span class="badge2 ok">${ico('check', 11, 3)}Signed tag</span></div>
    <div class="sub"><span class="mono">${t.uid}</span> · ${t.lastCounter != null ? 'tapped ' + plural(t.lastCounter, 'time') : 'not tapped yet'}</div></div>
    <button class="btn" data-act="rename">${ico('edit', 14)}Rename</button><button class="btn" data-act="icon">Change icon</button></div>
  <div class="stack">
  <div class="kpis k3 num"><div class="kpi"><div class="l">Genuine taps this week</div><div class="v">${sum(tagDays(t, 7))}</div></div><div class="kpi"><div class="l">The tag’s own count</div><div class="v"><span class="mono" style="font-size:22px">#${t.lastCounter == null ? 0 : esc(t.lastCounter)}</span></div></div><div class="kpi"><div class="l">Copied or forged, stopped</div><div class="v">${hist.filter(e => !good(e)).length}</div></div></div>
  <div class="g2">
    <section class="panel"><div class="ph"><h2>Taps per day</h2><span class="muted r s12">Last 14 days</span></div><div class="chart" id="ch-tag"></div></section>
    <section class="panel" aria-labelledby="when"><div class="ph"><h2 id="when">When it’s tapped</h2><span class="muted r s12" id="saved">Runs on this computer</span></div>
      ${S.conns.map(row).join('') || `<div class="empty"><b>No actions yet</b>Connect Home Assistant, Matter or a webhook, then choose here what this tag does.<br><a class="btn sm" href="#actions">Add an action</a></div>`}
      <div class="bt" style="padding:12px 16px;display:flex;gap:8px;align-items:center;flex-wrap:wrap"><button class="btn sm" data-act="test-tag"${on.length ? '' : ' disabled'}>${ico('play', 12)}Test these actions</button><a class="soft s12" href="#actions" style="display:inline-flex;gap:6px;align-items:center;margin-left:auto">${ico('plus', 14)}Add an action</a></div>
      <p class="muted s12" style="padding:0 16px 12px">A test runs the actions that are on, as if the tag were tapped, with tap number 0. It isn’t counted as a tap.</p></section>
  </div>
  <section class="panel" aria-labelledby="who"><div class="ph"><h2 id="who">Who can use this tag</h2><span class="muted s12 r" id="whosaved">Other taps are still checked and listed, but nothing runs</span></div>
    <div class="radio" role="radiogroup" aria-labelledby="who">${opt('anyone', 'Anyone with the tag', 'Any genuine tap runs the actions, from any phone, with or without the Knura app')}${opt('phones', 'My phones', 'Only phones paired here, tapping with the Knura app')}
    ${opt('some', 'Only these phones', ph.length ? 'Pick which paired phones can use it' : 'Pair a phone first, then pick it here', ph.length ? `<span class="chips">${ph.map((p, i) => `<button type="button" class="chip" data-whophone="${i}" aria-pressed="${some.includes(p)}"${mode === 'some' ? '' : ' disabled'}>${ico('phone', 12)}${esc(p)}</button>`).join('')}</span>` : '')}</div>
    <p class="foot-note">${mode === 'anyone' ? 'Taps from a browser still have to be genuine: a copied link never works twice.' : 'A tap from a browser runs nothing and shows an <b>Open in Knura</b> button, which sends the tap from the app instead. Phones that aren’t allowed are turned away. Needs the Knura app 0.10 or later.'}${gone.length ? ' Also listed, but not paired now: <span class="mono">' + esc(gone.join(', ')) + '</span>.' : ''}</p></section>
  <section class="panel"><div class="ph"><h2>Tap history</h2><span class="muted s12">${plural(hist.length, 'tap')}</span><div class="r"><button class="btn sm" data-act="dl-csv-tag"${hist.length ? '' : ' disabled'}>${ico('download', 14)}Download CSV</button></div></div>
    ${tapTable(hist.slice(0, S.showAll ? 300 : 10), { tag: false, counter: true, empty: 'No taps yet. Hold a phone to the tag to try it.' })}${hist.length > 10 && !S.showAll ? `<div class="more"><button class="btn sm ghost" data-act="more">Show all ${hist.length} taps</button></div>` : ''}</section>
  </div>`;
  return shell('tags', crumb('<a href="#tags">Tags</a>', esc(tagName(t))), body);
}
const localDay = iso => { const d = new Date(iso); return d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0'); };
async function setWho(t, who) {
  const r = await api('PUT', '/v1/tags/' + t.uid + '/who', { who });
  if (!r.ok) { toast(why(r)); return render(); }
  t.who = r.json.who; render();
  const s = $('whosaved'); if (s) { s.textContent = 'Saved'; s.style.color = 'var(--ok)'; }
}
function tapSheet(e) {
  if (!e) return;
  const t = e.uid && tagByUid(e.uid), name = tagName(t || (e.uid ? { uid: e.uid } : null));
  const rows = [['When', new Date(e.time).toLocaleString([], { dateStyle: 'medium', timeStyle: 'medium' })], ['Tag', name], ['UID', e.uid || 'Unknown'], ['Result', resultOf(e.status)[1]], ['Tap #', e.uid ? '#' + e.counter : '–'],
    ['Phone', e.tapper ? e.tapper.phone + (e.tapper.confirmed ? ', signed by the app' : ', not confirmed') : 'Tapped without the Knura app']];
  const whyText = { replay: 'This tap number was already used, so someone is reusing an old link. Nothing ran.', rejected: 'The signature didn’t match this tag’s keys, so the link was made up. Nothing ran.',
    refused: 'The tag is genuine, but ' + name + ' only runs for some phones. Change that on the tag’s page.', malformed: 'The link was broken or cut short, so Knura couldn’t check it. Nothing ran.' }[Object.keys(RESULT).find(k => k === e.status)];
  openLayer(`<div class="scrim side" data-scrim><div class="sheet" role="dialog" aria-modal="true" aria-label="Tap details">
    <div class="ph" style="min-height:56px"><span class="ti">${ico(iconOf(t), 14)}</span><h2 style="flex:1;min-width:0">${esc(name)}${e.uid ? ', tap #' + esc(e.counter) : ''}</h2><button class="ib" data-close aria-label="Close">${ico('x')}</button></div>
    <dl class="kv">${rows.map(([k, v]) => `<dt>${k}</dt><dd class="${/UID|Tap #/.test(k) ? 'mono' : ''}">${esc(v)}</dd>`).join('')}</dl>
    <div class="pb bt"><p>${esc(whyText || tapWhat(e))}</p></div>
    ${e.uid && t ? `<div class="pb bt"><a class="btn sm" href="#tag-${e.uid}" data-close>Open ${esc(name)}</a></div>` : ''}</div></div>`);
  const c = layer().querySelector('[data-close]'); c && c.focus();
}

// ---------- taps ----------
function tapRows() {
  return inRange(S.taps, S.range).filter(e => (S.tapRes === 'all' || (S.tapRes === 'ok') === good(e)) && (S.tapTag === 'all' || e.uid === S.tapTag));
}
function vTaps() {
  const rows = tapRows(), per = 25, pages = Math.max(1, Math.ceil(rows.length / per));
  S.tapPage = Math.min(Math.max(1, S.tapPage), pages);
  const body = `${head('Taps', 'Every tap in ' + rangeWord(S.range) + ', newest first. Stopped taps never run your actions.', `<button class="btn" data-act="dl-csv"${rows.length ? '' : ' disabled'}>${ico('download', 14)}CSV</button><button class="btn" data-act="dl-json"${rows.length ? '' : ' disabled'}>${ico('download', 14)}JSON</button>`)}
  <section class="panel"><div class="ph"><div class="seg" role="group" aria-label="Result">${[['all', 'All'], ['ok', 'Genuine'], ['stopped', 'Stopped']].map(([k, l]) => `<button data-res="${k}" aria-pressed="${S.tapRes === k}">${l}</button>`).join('')}</div>
    <select class="in" id="tt" aria-label="Tag"><option value="all">All tags</option>${S.tags.map(t => `<option value="${t.uid}"${S.tapTag === t.uid ? ' selected' : ''}>${esc(tagName(t))}</option>`).join('')}</select>
    <span class="muted r num s12">${plural(rows.length, 'tap')}</span></div>
    ${tapTable(rows.slice((S.tapPage - 1) * per, S.tapPage * per), { counter: true, empty: 'No taps match these filters' })}
    ${pages > 1 ? `<div class="more" style="justify-content:space-between"><button class="btn sm" data-page="${S.tapPage - 1}"${S.tapPage === 1 ? ' disabled' : ''}>${ico('back', 14)}Newer</button><span class="muted num s12">Page ${S.tapPage} of ${pages}</span><button class="btn sm" data-page="${S.tapPage + 1}"${S.tapPage === pages ? ' disabled' : ''}>Older${ico('chev', 14)}</button></div>` : ''}
  </section>
  <p class="page-note" style="margin-top:12px">${S.taps.length >= 1000 ? 'This page shows the newest 1,000 taps. ' : ''}Knura keeps a year of taps on this computer, in <span class="mono">knurd-taps.log</span> in the settings folder.</p>`;
  return shell('taps', crumb('Taps'), body, { range: 'all' });
}
function csvOf(rows) {
  const q = v => /[",\n]/.test(v) ? '"' + v.replace(/"/g, '""') + '"' : v;
  return 'time,tag,uid,result,tap,actions,phone\n' + rows.map(e => [e.time, q(e.uid ? tagName(tagByUid(e.uid) || { uid: e.uid }) : ''), e.uid || '', e.status, e.uid ? e.counter : '', e.actions, q(e.tapper ? e.tapper.phone : '')].join(',')).join('\n') + '\n';
}

// ---------- actions ----------
function vActions() {
  const used = c => (c.usedBy || []).map(u => tagName(tagByUid(u) || { uid: u })), bad = badConns();
  const body = `${head('Actions', 'What a genuine tap does. Actions run on this computer, inside your home network.', `<button class="btn p" data-act="add-conn">${ico('plus', 14, 2)}Add an action</button>`)}
  <div class="stack">
  <section class="panel"><div class="flow"><span class="s"><span class="ti">${ico('nfc', 14)}</span>A tag is tapped</span><span class="arr">${ico('chev', 14)}</span><span class="s"><span class="ti">${MARK(14)}</span>This computer checks it’s genuine</span><span class="arr">${ico('chev', 14)}</span><span class="s"><span class="ti">${ico('bolt', 14)}</span>Its actions run here</span><span class="muted s12" style="margin-left:auto">Home Assistant, Matter, a webhook or a phone alert</span></div></section>
  ${bad.length ? `<div class="callout bad"><span class="ti" style="color:var(--bad)">${ico('warn')}</span><div><b>${esc(bad.map(c => c.id).join(', '))} ${bad.length === 1 ? 'isn’t' : 'aren’t'} answering</b><p>${esc(connState(bad[0])[2])}. Check it’s on and its address hasn’t changed, then send a test.</p></div><button class="btn sm r2" data-act="log-for" data-i="${S.conns.indexOf(bad[0])}">See it in the log</button></div>` : ''}
  <section class="panel">${S.conns.length ? `<div class="tw"><table><thead><tr><th>Action</th><th class="hide-md">Address</th><th class="hide-sm">Used by</th><th>Status</th><th></th></tr></thead><tbody>${S.conns.map((c, i) => {
    const [k, ic] = kindOf(c), u = used(c), [tone, word, sub] = connState(c);
    return `<tr><td><div class="tn"><span class="ti">${ico(ic, 14)}</span><span><span class="mono" style="font-size:13px;display:block">${esc(c.id)}</span><small class="muted s12" style="font-weight:400">${k}${S.settings && S.settings.alerts && S.settings.alerts.connector === c.id ? ' · also security alerts' : ''}</small></span></div></td><td class="mono muted hide-md">${esc(c.type === 'ntfy' ? bare(c.url) : c.url || '')}</td><td class="soft hide-sm wrap">${u.length ? esc(u.join(', ')) : '<span class="muted">No tags yet</span>'}</td>
      <td class="wrap" style="min-width:150px"><span class="st ${tone === 'bad' ? 'bad' : ''}"><i class="dot ${tone}"></i>${word}</span><small class="muted s12" style="display:block">${esc(sub)}</small></td>
      <td class="r"><button class="btn sm${tone === 'bad' ? '' : ' ghost'}" data-conn="${i}" data-do="test">${ico('play', 12)}Test</button><button class="btn sm ghost" data-conn="${i}" data-do="edit">Edit</button><button class="ib" data-conn="${i}" data-do="remove" aria-label="Remove ${esc(c.id)}">${ico('trash', 15)}</button></td></tr>`;
  }).join('')}</tbody></table></div>`
    : `<div class="empty"><b>No actions yet</b>Add Home Assistant, a Matter bridge, a webhook or a phone alert, then turn it on for a tag.<br><button class="btn sm p" data-act="add-conn">${ico('plus', 14, 2)}Add an action</button></div>`}</section>
  <p class="page-note">Choose which tags run which actions on each tag’s page. A test sends a pretend tap (tap number 0) that only that action gets. Actions are kept in <span class="mono">knurgn.properties</span> on this computer, and their secrets in <span class="mono">knurgn-secrets.properties</span>.</p>
  </div>`;
  return shell('actions', crumb('Actions'), body);
}
function haYaml(secret, tag) {
  return `alias: ${JSON.stringify((tag || 'Knura tag') + ' tap from Knura')}\ntriggers:\n  - trigger: webhook\n    webhook_id: ${secret || 'YOUR_WEBHOOK_ID'}\n    allowed_methods:\n      - POST\n    local_only: true\nactions:\n  - action: persistent_notification.create\n    data:\n      title: Knura tap\n      message: "{{ trigger.json.data.name | default('A tag') }} was tapped"`;
}
const CONN_FORM = {
  homeassistant: { title: 'Home Assistant', id: 'home-assistant', label: 'Home Assistant’s address', ph: 'http://192.168.1.50:8123', hint: 'Use its IP address, not homeassistant.local. It’s in Home Assistant under Settings → System → Network.' },
  matter: { title: 'Matter bridge', id: 'matter', label: 'The Matter bridge’s address', ph: 'http://127.0.0.1:5541/tap', hint: 'The bridge runs on this computer and puts your tags in Apple Home, Google Home or Alexa as buttons.' },
  webhook: { title: 'webhook', id: 'web-service', label: 'The service’s webhook address', ph: 'https://maker.ifttt.com/trigger/…', hint: 'Works with IFTTT, Zapier, n8n, Node-RED or your own code. It must start with https://. Each tap is sent as signed JSON.' },
  ntfy: { title: 'a phone alert', id: 'phone-alerts', label: 'ntfy server', ph: 'https://ntfy.sh', hint: 'ntfy.sh is free. Running your own? Use its address, like http://192.168.1.20:2586' }
};
// ntfy: what an alert looks like. The icon is an ntfy tag, which the app shows as an emoji.
const NTFY_DEF = { title: 'Knura', message: '{name} was tapped at {time}', priority: 'default', tags: 'bell' };
const NTFY_PRIO = [['min', 'Lowest, no sound'], ['low', 'Low'], ['default', 'Normal'], ['high', 'High'], ['urgent', 'Urgent, long buzz']];
const NTFY_ICONS = [['bell', 'Bell', '🔔'], ['dog', 'Dog', '🐶'], ['seedling', 'Plant', '🌱'], ['mailbox', 'Mailbox', '📫'], ['coffee', 'Coffee', '☕'], ['house', 'House', '🏠'], ['package', 'Package', '📦'], ['pill', 'Pill', '💊']];
const ntfyLook = c => ({ ...NTFY_DEF, ...((c && c.ntfy) || {}) });
function ntfyFill(t) {
  const now = new Date().toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
  return String(t).replace(/\{name\}/g, 'Pantry').replace(/\{knot\}/g, 'pantry').replace(/\{time\}/g, now).replace(/\{phone\}/g, phones()[0] || 'a phone');
}
function ntfyCard(title, message, tags, prio) {
  const em = (NTFY_ICONS.find(x => x[0] === tags) || [])[2] || '';
  const p = prio === 'urgent' || prio === 'high' ? ' · ' + prio : '';
  return `<div class="nt-card"><span class="src"><i></i>ntfy · now${p}</span><b>${esc((em ? em + ' ' : '') + (ntfyFill(title) || 'Knura'))}</b><span>${esc(ntfyFill(message))}</span></div>`;
}
function ntfyFields(c) {
  const v = ntfyLook(c), tok = c && c.ntfy && c.ntfy.token === 'saved';
  return `<div class="field"><label for="cu">ntfy server</label><input class="in mono" id="cu" value="${esc(c ? c.url : 'https://ntfy.sh')}" autocomplete="off" spellcheck="false"><span class="hint">${CONN_FORM.ntfy.hint}</span></div>
    <div class="field"><label for="ct">Topic</label><input class="in mono" id="ct" placeholder="${c ? 'Saved and hidden. Leave empty to keep it' : 'Leave empty for a new random one'}" maxlength="64" autocomplete="off" spellcheck="false"><span class="hint">Works like a password: anyone who knows it can read your alerts. Knura makes a long random one for you.</span></div>
    <details class="tok"${tok ? ' open' : ''}><summary>Locked topic? Add an access token</summary><div class="field" style="margin-top:8px"><input class="in mono" id="tk" placeholder="${tok ? 'A token is saved. Type a new one to change it' : 'tk_…'}" maxlength="70" autocomplete="off" spellcheck="false" aria-label="Access token">
      ${tok ? '<label class="s12" style="display:flex;gap:6px;align-items:center"><input type="checkbox" id="tkx"> Remove the saved token</label>' : ''}<span class="hint">For your own ntfy server or a paid ntfy.sh account. Kept in the secrets file, never shown again.</span></div></details>
    <div class="field"><label for="cti">Title</label><input class="in" id="cti" value="${esc(v.title)}" maxlength="80" data-pv></div>
    <div class="field"><label for="cm">Message</label><input class="in" id="cm" value="${esc(v.message)}" maxlength="200" data-pv><div class="chips">${['{name}', '{time}', '{phone}', '{knot}'].map(x => `<button type="button" class="chip" data-ins="${x}">${x}</button>`).join('')}</div><span class="hint">{name} is the tag’s name, {phone} the paired phone that tapped</span></div>
    <div class="g2f"><div class="field"><label for="cp">Priority</label><select class="in" id="cp" data-pv>${NTFY_PRIO.map(([k, l]) => `<option value="${k}"${v.priority === k ? ' selected' : ''}>${l}</option>`).join('')}</select></div>
    <div class="field"><label for="cg">Icon</label><select class="in" id="cg" data-pv>${NTFY_ICONS.map(([k, l]) => `<option value="${k}"${v.tags === k ? ' selected' : ''}>${l}</option>`).join('')}${NTFY_ICONS.some(x => x[0] === v.tags) ? '' : `<option value="${esc(v.tags)}" selected>${esc(v.tags)}</option>`}</select></div></div>
    <div class="nt-pv" aria-live="polite"><span class="lbl">On your phone</span><div id="pv">${ntfyCard(v.title, v.message, v.tags, v.priority)}</div><span class="lbl">Example for a tag called Pantry. Alerts carry the name, time and phone, never the tag’s ID or tap link.</span></div>`;
}
function ntfyPreview() {
  const pv = $('pv'); if (!pv) return;
  pv.innerHTML = ntfyCard($('cti').value, $('cm').value, $('cg').value, $('cp').value);
}
function connForm(type, c) {
  const f = CONN_FORM[Object.keys(CONN_FORM).find(k => k === type)];
  if (!f) return '';
  return `<form data-mform="conn" data-type="${type}">${dh(c ? 'Edit ' + esc(c.id) : 'Add ' + (type === 'webhook' ? 'a ' : '') + f.title)}<div class="db">
    <div class="field"><label for="cn">Name</label><input class="in mono" id="cn" maxlength="32" value="${esc(c ? c.id : f.id)}"${c ? ' readonly' : ''} autocomplete="off" spellcheck="false"></div>
    ${type === 'ntfy' ? ntfyFields(c) : `<div class="field"><label for="cu">${f.label}</label><input class="in mono" id="cu" value="${esc(c ? c.url : '')}" placeholder="${f.ph}" autocomplete="off" spellcheck="false"><span class="hint">${f.hint}</span></div>`}
    <div class="err" id="cerr" role="alert" hidden></div>
    ${c ? `<div class="callout" style="background:var(--panel2)"><div><b style="font-weight:500">${LOST[type][0]}</b><p class="s12">${LOST[type][1]}</p></div><button type="button" class="btn sm r2" data-act="new-secret">${ico('reset', 14)}Make a new one</button></div>` : ''}
    </div><div class="df"><button type="button" class="btn" data-close>Cancel</button><button class="btn p">${c ? 'Save' : type === 'ntfy' ? 'Add and subscribe' : 'Add'}</button></div></form>`;
}
const LOST = {
  homeassistant: ['Lost the webhook id?', 'Make a new one, then paste the automation into Home Assistant again. The old id stops working.'],
  matter: ['Lost the signing secret?', 'Make a new one, then give it to the service again. The old one stops working.'],
  webhook: ['Lost the signing secret?', 'Make a new one, then give it to the service again. The old one stops working.'],
  ntfy: ['Need to subscribe another phone?', 'The topic stays hidden, so make a new one and subscribe every phone to it again. The old topic stops getting alerts.']
};
let editing = null;
function addConnModal() {
  editing = null;
  dialog(`${dh('Add an action')}<div class="db"><div class="kinds two">
    <button class="kind" data-kind="homeassistant"><span class="ti">${ico('house', 14)}</span><b>Home Assistant</b><small>Run an automation when a tag is tapped</small></button>
    <button class="kind" data-kind="matter"><span class="ti">${ico('matter', 14)}</span><b>Matter</b><small>Tags as buttons in Apple Home or Google Home</small></button>
    <button class="kind" data-kind="webhook"><span class="ti">${ico('link', 14)}</span><b>Webhook</b><small>Send each tap to another service</small></button>
    <button class="kind" data-kind="ntfy"><span class="ti">${ico('bell', 14)}</span><b>Phone alert</b><small>A notification on your phone, with the free ntfy app</small></button></div></div>`, { wide: true });
}
// After adding (or making a new secret): what to do with the secret, shown only now.
function secretModal(c, secret, sub) {
  if (c.type === 'ntfy') return subscribeModal(c, secret, sub);
  if (c.type === 'homeassistant') {
    const yaml = haYaml(secret);
    return dialog(`${dh('Add this automation in Home Assistant')}<div class="db">
      <p>Knura made a secret webhook id for <span class="mono">${esc(c.id)}</span>, shown only now. In Home Assistant, go to <b>Settings → Automations & scenes → Create automation</b>, choose <b>Edit in YAML</b> from the ⋮ menu, and paste this. Change the action to whatever the tap should do.</p>
      <pre class="code pre" style="margin:0">${esc(yaml)}</pre></div>
      <div class="df"><button class="btn" data-copy-text="yaml">${ico('copy', 14)}Copy</button><button class="btn p" data-close>Done</button></div>`, { wide: true, mount: box => box.querySelector('[data-copy-text]').addEventListener('click', () => copy(yaml, 'Automation')) });
  }
  dialog(`${dh('Signing secret')}<div class="db"><p>Shown only now. ${c.type === 'matter' ? 'Put it in the Matter bridge’s settings.' : 'Only needed by services that check signatures. Most can ignore it.'}</p>
    <div class="code"><span>${esc(secret)}</span></div></div>
    <div class="df"><button class="btn" data-copy-text="s">${ico('copy', 14)}Copy</button><button class="btn p" data-close>Done</button></div>`, { mount: box => box.querySelector('[data-copy-text]').addEventListener('click', () => copy(secret, 'Secret')) });
}
// ntfy: subscribe on the phone. The topic is shown only now, like other secrets.
function subscribeModal(c, topic, sub) {
  sub = sub || {};
  const other = sub.server && sub.server !== 'ntfy.sh', qr = qrSvg(sub.qr, 'Code for subscribing in the ntfy app', 148);
  dialog(`${dh('Subscribe on your phone')}<div class="db"><div style="display:flex;gap:16px;align-items:flex-start;flex-wrap:wrap">${qr ? `<div class="qr" style="flex:none">${qr}</div>` : ''}
    <ol style="flex:1 1 220px;min-width:0"><li>Install the free <b>ntfy</b> app on your phone (Android or iPhone).</li><li>On Android, scan this code with the camera. On iPhone, open the app, tap <b>+</b> and type the topic below${other ? ', with <b>Use another server</b> set to <span class="mono">' + esc(sub.server) + '</span>' : ''}.</li><li>Send a test. Your phone should buzz in a few seconds.</li></ol></div>
    <div class="code"><span>${esc(topic)}</span><button class="ib" data-copy-text="topic" aria-label="Copy the topic">${ico('copy', 14)}</button></div>
    <p class="s12 muted" style="margin:0">Shown only now. Anyone who knows the topic can read your alerts, so keep it to yourself.</p></div>
    <div class="df"><button class="btn" data-act="test-new" style="margin-right:auto">${ico('play', 12)}Send a test</button><button class="btn p" data-close>Done</button></div>`, { wide: true, mount: box => {
    box.querySelector('[data-copy-text]').addEventListener('click', () => copy(topic, 'Topic'));
    box.querySelector('[data-act="test-new"]').addEventListener('click', e => { e.stopPropagation(); testConn(c); });
  } });
}
async function testConn(c) {
  toast('Sending a test to ' + c.id + '…');
  const r = await api('POST', `/v1/connections/${c.type}/${c.id}/test`);
  if (!r.ok) return toast(why(r));
  const cn = await api('GET', '/v1/connections'); if (cn.ok) S.conns = cn.json.connections;
  render();
  toast(r.json.result === 'delivered' ? c.id + ' got the test' + (c.type === 'homeassistant' ? '. Check Home Assistant.' : c.type === 'ntfy' ? '. Did your phone buzz?' : '.') : c.id + ' didn’t get it' + (r.json.detail ? ': ' + plain(r.json.detail) : ''));
}
function removeConn(c) {
  if ((c.usedBy || []).length) {
    return dialog(`${dh('Turn it off first')}<div class="db"><p><span class="mono">${esc(c.id)}</span> is still on for ${esc(c.usedBy.map(u => tagName(tagByUid(u) || { uid: u })).join(', '))}. Turn it off on ${c.usedBy.length === 1 ? 'that tag’s page' : 'those tags’ pages'}, then remove it.</p></div><div class="df"><button class="btn p" data-close>OK</button></div>`);
  }
  confirmBox('Remove ' + c.id + '?', 'Its address and secret are deleted from this computer.', 'Remove', async () => {
    const r = await api('DELETE', `/v1/connections/${c.type}/${c.id}`);
    if (!r.ok) return toast(why(r));
    S.conns = S.conns.filter(x => x !== c); render(); toast('Removed ' + c.id);
  });
}

// ---------- add a tag ----------
function addTagModal(way) {
  const ph = phones();
  if (!way) {
    return dialog(`${dh('Add a tag')}<div class="db"><p>The tag gets its own keys from this computer’s master key. Use a blank NTAG 424 DNA tag.</p><div class="kinds two">
      <button class="kind" data-way="phone"><span class="ti">${ico('phone', 14)}</span><b>With the Knura app</b><small>${ph.length ? 'On ' + esc(ph.join(', ')) : 'Pair a phone first'}</small></button>
      <button class="kind" data-way="usb"><span class="ti">${ico('usb', 14)}</span><b>With a USB reader</b><small>Plugged into this computer</small></button></div></div>`, { wide: true });
  }
  if (way === 'phone' && ph.length) {
    return dialog(`${dh('Add a tag with the app')}<div class="db"><ol><li>Open the Knura app on <span class="mono">${esc(ph[0])}</span>.</li><li>Tap <b>Add a tag</b> and hold a blank tag to the back of the phone.</li><li>Keep it still until the app says it’s done.</li><li>Tap it once. It shows up here under Tags, ready to name.</li></ol></div><div class="df"><button class="btn p" data-close>Done</button></div>`);
  }
  if (way === 'phone') {
    return dialog(`${dh('Pair a phone first')}<div class="db"><p>The Knura app sets tags up for this computer once it’s paired. Pairing takes a minute.</p></div><div class="df"><button class="btn" data-close>Close</button><a class="btn p" href="#phones" data-close>Pair a phone</a></div>`);
  }
  dialog(`${dh('Add a tag with a USB reader')}<div class="db"><p>Plug in the reader, then run this in a terminal, in Knura’s settings folder. Put a blank tag on the reader when it asks.</p><div class="code"><span><span class="p">$</span> knurctl provision</span><button class="ib" data-copy-text="prov" aria-label="Copy">${ico('copy', 14)}</button></div><p>Tap it once afterwards and it shows up here under Tags, ready to name.</p></div><div class="df"><button class="btn p" data-close>Done</button></div>`,
    { mount: box => box.querySelector('[data-copy-text]').addEventListener('click', () => copy('knurctl provision', 'Command')) });
}

// ---------- phones and readers ----------
function qrSvg(rows, label = 'Pairing code for the Knura app', size = 184) {
  if (!Array.isArray(rows) || !rows.length || !rows.every(r => typeof r === 'string' && /^[01]+$/.test(r) && r.length === rows.length)) return '';
  const n = rows.length, q = 2;
  let d = '';
  rows.forEach((row, y) => { for (let x = 0; x < n; x++) if (row[x] === '1') d += `M${x + q} ${y + q}h1v1h-1z`; });
  return `<svg viewBox="0 0 ${n + 2 * q} ${n + 2 * q}" width="${size}" height="${size}" shape-rendering="crispEdges" role="img" aria-label="${esc(label)}"><rect width="100%" height="100%" fill="#fff"/><path d="${d}" fill="#000"/></svg>`;
}
function vPhones() {
  const ph = phones(), p = S.pair, others = p ? (p.addresses || []).filter(a => a !== p.address) : [];
  const body = `${head('Phones and readers', 'Add tags and check taps with the Knura app, or with a USB reader at this computer', `<button class="btn p" data-act="pair-focus">${ico('plus', 14, 2)}Pair a phone</button>`)}
  <div class="stack">
  <section class="panel"><div class="ph"><h2>Phones</h2><span class="muted s12">${plural(ph.length, 'phone')}</span></div>
    ${ph.length ? `<div class="tw"><table><thead><tr><th>Name</th><th>Status</th><th class="hide-sm">Can add tags</th><th></th></tr></thead><tbody>${ph.map((x, i) => `<tr><td><div class="tn"><span class="ti">${ico('phone', 14)}</span><span class="mono" style="font-size:13px">${esc(x)}</span></div></td><td><span class="st"><i class="dot ok"></i>Paired</span></td><td class="soft hide-sm">Yes</td><td class="r"><button class="btn sm ghost" data-phone="${i}">Remove</button></td></tr>`).join('')}</tbody></table></div>`
      : `<div class="empty"><b>No phones yet</b>Pair one to add tags with the Knura app.</div>`}
    <p class="foot-note">A removed phone can’t reach this Knura or add tags any more. Tags it added keep working.</p></section>
  <div class="g2e">
    <section class="panel" aria-labelledby="pp"><div class="ph"><h2 id="pp">Pair a phone</h2>${p ? '<span class="st r"><span class="livedot"></span>Waiting for the phone</span>' : ''}</div>
      ${p ? `<div class="pb pair"><div class="qr">${qrSvg(p.qr)}</div><div>
          <p>In the Knura app, tap <b>Scan pairing code</b> and point the camera at this. The phone will be called <span class="mono">${esc(p.name)}</span>. This page notices by itself.</p>
          <p class="muted s12">The code works once, for 15 minutes. The phone must be on the same Wi-Fi as this computer: the app connects to <span class="mono">${esc(p.url || '')}</span>.</p>
          ${p.firewall ? `<p class="muted s12">The app can’t connect? This computer’s firewall may be blocking it. Run this, then scan again:</p><div class="code"><span>${esc(p.firewall)}</span></div>` : ''}
          ${others.length ? `<p class="muted s12">This computer has more than one network address. If the app can’t connect, try another:</p><div style="display:flex;flex-wrap:wrap;gap:6px">${others.map((a, i) => `<button class="btn sm" data-addr="${i}">${esc(a)}</button>`).join('')}</div>` : ''}
          <div><button class="btn sm" data-act="pair-cancel">Cancel</button></div></div></div>`
      : `<form class="pb" data-form="pair" style="display:flex;flex-direction:column;gap:12px"><div class="field"><label for="pn">New phone’s name</label><div style="display:flex;gap:8px;flex-wrap:wrap"><input class="in mono" id="pn" maxlength="32" placeholder="my-phone" autocomplete="off" spellcheck="false" style="flex:1 1 160px"><button class="btn p"${S.busy === 'pair' ? ' disabled' : ''}>${S.busy === 'pair' ? 'Getting ready…' : 'Show pairing code'}</button></div>
          <span class="hint">The first time, Knura makes a security certificate and starts answering on your home Wi-Fi. That takes a few seconds.</span></div></form>`}
    </section>
    <section class="panel"><div class="ph"><h2>USB readers</h2><span class="muted s12">For adding tags at this computer</span></div>
      <div class="list"><div class="row"><span class="ti">${ico('usb', 14)}</span><span class="t" style="white-space:normal"><span class="soft">Knura works with the ACR122U and other PC/SC readers. Plug one in, open a terminal in Knura’s settings folder, and use <span class="mono">knurctl</span>.</span></span></div></div>
      <dl class="kv bt"><dt class="mono">knurctl provision</dt><dd>Set up a blank tag on the reader</dd><dt class="mono">knurctl tap</dt><dd>Check a tag: prints the link it makes</dd><dt class="mono">knurctl info</dt><dd>Show what’s on a tag</dd></dl></section>
  </div></div>`;
  return shell('phones', crumb('Phones and readers'), body);
}
let pairT;
function watchPair() {
  clearTimeout(pairT);
  const tick = async () => {
    if (!S.pair) return;
    const r = await api('GET', '/v1/settings');
    if (r.ok && (r.json.phones || []).includes(S.pair.name)) { const n = S.pair.name; S.pair = null; S.settings = r.json; render(); toast(n + ' is paired'); return; }
    pairT = setTimeout(tick, 3000);
  };
  pairT = setTimeout(tick, 3000);
}
async function pairPhone(name, address) {
  if (!name) return toast('Give the phone a name, like my-phone.');
  S.busy = 'pair'; render();
  const body = { name }; if (address) body.address = address;
  const r = await api('POST', '/v1/phones/pair', body);
  S.busy = false;
  if (!r.ok) { S.pair = null; render(); return toast(why(r)); }
  S.pair = r.json; render(); watchPair();
}
function removePhone(name) {
  confirmBox('Remove ' + name + '?', 'It can’t reach this Knura or add tags any more. Tags it added keep working.', 'Remove', async () => {
    const r = await api('DELETE', '/v1/phones/' + encodeURIComponent(name));
    if (!r.ok) return toast(why(r));
    const st = await api('GET', '/v1/settings'); if (st.ok) S.settings = st.json;
    render(); toast('Removed ' + name);
  });
}

// ---------- keys and backup ----------
function pick6() {
  const list = window.KNURA_WORDS, out = [], b = new Uint16Array(6);
  if (!Array.isArray(list) || list.length < 2048) return null;
  crypto.getRandomValues(b);
  for (let i = 0; i < 6; i++) out.push(list[b[i] & 2047]); // 65536 is a multiple of 2048, so every word is equally likely
  return out;
}
// A download from knurd: the file is named by knurd's Content-Disposition when it gives one.
async function download(path, body, fallbackName) {
  let res;
  try {
    res = await fetch(path, { method: 'POST', credentials: 'same-origin', headers: { 'X-Knura-Request': '1', 'Content-Type': 'application/json' }, body: JSON.stringify(body || {}) });
  } catch (e) { return { ok: false, status: 0, json: { detail: 'Knura isn’t answering. Is it still running?' } }; }
  if (!res.ok) {
    let json = null; try { json = await res.json(); } catch (e) { /* empty */ }
    // A backup is the master key itself, so knurd asks for the password again if you signed in a while ago.
    if (res.status === 401) { closeLayer(); S.authErr = (json && json.detail) ? json.detail.charAt(0).toUpperCase() + json.detail.slice(1) + '.' : ''; S.screen = 'signin'; render(); }
    return { ok: false, status: res.status, json };
  }
  const blob = await res.blob(), m = /filename="([^"]+)"/.exec(res.headers.get('Content-Disposition') || '');
  const a = document.createElement('a');
  a.href = URL.createObjectURL(blob); a.download = m ? m[1] : fallbackName;
  document.body.appendChild(a); a.click(); a.remove();
  setTimeout(() => URL.revokeObjectURL(a.href), 30000);
  return { ok: true, name: a.download };
}
function backupState() {
  const b = (S.status && S.status.backup) || null;
  if (!b) return { tone: '', h: 'This Knura has no master key here', p: 'Backups are for the master key every tag’s keys come from. This Knura doesn’t keep one in its settings folder.' };
  const days = b.file ? (Date.now() - Date.parse(b.file)) / D : null;
  if (!b.file && !b.sheet) return { tone: 'bad', h: 'Your master key has no backup', p: 'If this computer dies or its folder is deleted, your tags stop working for good. Make a backup file now, and keep it somewhere else.' };
  if (!b.file) return { tone: 'warn', h: 'You have a recovery sheet, but no backup file', p: 'The sheet brings back the master key. A backup file also keeps your tags’ names, actions and settings.' };
  if (days > OLD_BACKUP_DAYS) return { tone: 'warn', h: 'Your backup is ' + Math.floor(days) + ' days old', p: 'It still brings back your master key, but names, actions and settings changed since then may be missing. Make a fresh one.' };
  return { tone: 'ok', h: 'Your master key is backed up', p: 'Backup file made ' + ago(b.file) + (b.sheet ? ', recovery sheet printed ' + ago(b.sheet) : '') + '. This is how you get your tags’ keys back if the computer dies.' };
}
function vBackup() {
  const st = backupState(), b = (S.status && S.status.backup) || {}, w = S.words, set = S.settings || {}, can = !!(S.status && S.status.backup);
  const body = `${head('Keys and backup', 'Every tag’s keys come from the master key on this computer')}
  <div class="stack">
  ${set.codeClone ? `<div class="callout bad"><span class="ti" style="color:var(--bad)">${ico('warn')}</span><div><b>Your settings are inside the code folder</b><p>The settings folder <span class="mono">${esc(set.folder)}</span> is inside <span class="mono">${esc(set.codeClone)}</span>, where Knura’s code was downloaded. Deleting that folder to download Knura again deletes your master key too. Stop Knura, move the settings folder somewhere else (like <span class="mono">~/knura-home</span>), and start Knura with <span class="mono">knurd --home</span> and the new folder.</p></div></div>` : ''}
  <section class="panel hero"><span class="big ${st.tone}">${ico('key', 20, 1.9)}</span><span class="t"><b>${st.h}</b><small>${st.p}</small></span>${(st.tone === 'bad' || st.tone === 'warn') && !w && can ? `<button class="btn p" data-act="start-backup">${ico('download', 14)}Make a backup file</button>` : ''}</section>
  <div class="g3">
    <section class="panel"><div class="ph"><h2>Backup file</h2><span class="muted r s12">${b.file ? 'Last made ' + esc(shortDate(b.file)) : 'None yet'}</span></div>
      <div class="pb stack" style="gap:12px"><p>An encrypted copy of the settings folder: master key, tags’ names and actions, and settings. Locked with a passphrase. Save it off this computer, for example to a USB stick or your cloud drive.</p>
      ${w ? `<div><div class="fl" style="margin-bottom:6px">Your passphrase</div><div class="words">${w.map((x, i) => `<span><i>${i + 1}</i>${esc(x)}</span>`).join('')}</div></div>
        <div style="display:flex;gap:8px;flex-wrap:wrap"><button class="btn sm" data-act="new-words">${ico('refresh', 14)}Suggest others</button><button class="btn sm" data-act="copy-words">${ico('copy', 14)}Copy</button></div>
        <label class="check"><input type="checkbox" id="saved-pp"${S.ppSaved ? ' checked' : ''}>I’ve saved the passphrase in my password manager</label>
        <div style="display:flex;gap:8px;flex-wrap:wrap"><button class="btn p" data-act="dl-backup"${S.ppSaved && S.busy !== 'file' ? '' : ' disabled'}>${ico('download', 14)}${S.busy === 'file' ? 'Making it…' : 'Download backup file'}</button><button class="btn ghost" data-act="backup-cancel">Cancel</button></div>`
        : `<div><button class="btn${st.tone === 'ok' ? ' p' : ''}" data-act="start-backup"${can ? '' : ' disabled'}>${ico('download', 14)}Make a backup file</button></div>`}</div></section>
    <section class="panel"><div class="ph"><h2>Recovery sheet</h2><span class="muted r s12">${b.sheet ? 'Printed ' + esc(shortDate(b.sheet)) : 'Not printed yet'}</span></div>
      <div class="pb stack" style="gap:12px"><p>One page with your master key written out, to keep with your important papers. It doesn’t change when you add tags, so you only need a new one with a new master key. Print it, then delete the file.</p>
      <div><button class="btn" data-act="sheet"${can ? '' : ' disabled'}>${ico('print', 14)}${S.busy === 'sheet' ? 'Making it…' : 'Download the sheet to print'}</button></div></div></section>
    <section class="panel"><div class="ph"><h2>Restore from a backup</h2></div>
      <div class="pb"><p>On a new computer, or after something went wrong. Stop Knura, then run this with the backup file. It asks for the passphrase and puts everything back in the folder you give it.</p>
      <div class="code"><span>knurctl backup restore knura-backup.knurabackup --to ~/knura-home</span><button class="ib" data-act="copy-restore" aria-label="Copy">${ico('copy', 14)}</button></div>
      <p class="muted s12">Only have the sheet? Use <span class="mono">--sheet</span> instead of the file and type its lines. Check a backup file still opens with <span class="mono">knurctl backup verify FILE</span>.</p></div></section>
  </div>
  ${set.folder ? `<section class="panel"><div class="setrow"><span class="ti">${ico('folder', 14)}</span><span class="t"><b>Settings folder</b><small class="mono">${esc(set.folder)}</small></span>${set.codeClone ? '<span class="st bad"><i class="dot bad"></i>Inside the code folder</span>' : '<span class="st"><i class="dot ok"></i>Outside the code folder</span>'}</div></section>` : ''}
  </div>`;
  return shell('backup', crumb('Keys and backup'), body);
}

// ---------- logs ----------
const LEVELS = [['error', 'Only problems'], ['warn', 'Problems and warnings'], ['info', 'Normal'], ['debug', 'Everything']];
const LINE = /^(\S+) (\S+) (ERROR|WARN|INFO|DEBUG|TRACE)\b\s*(.*)$/;
const lineLevel = l => { const m = LINE.exec(l) || /^(ERROR|WARN|INFO|DEBUG|TRACE)\b/.exec(l); return m ? (m[3] || m[1]) : ''; };
// For a bug report: tag UIDs, addresses and long secrets are hidden, so it's safe to post.
const scrub = l => l.replace(/\b[0-9A-F]{14}\b/g, '<tag>').replace(/https?:\/\/[^\s"']+/g, '<address>')
  .replace(/\b\d{1,3}(\.\d{1,3}){3}\b/g, '<ip>').replace(/[A-Za-z0-9_-]{32,}/g, '<secret>');
function logLines(lv = S.logFilter) {
  const q = S.logQ.toLowerCase();
  return (S.logs ? S.logs.lines : []).filter(l => {
    const v = lineLevel(l);
    if (lv === 'warn' && v !== 'WARN' && v !== 'ERROR') return false;
    if (lv === 'error' && v !== 'ERROR') return false;
    return !q || l.toLowerCase().includes(q);
  });
}
function hl(s) {
  const q = S.logQ; s = String(s);
  if (!q) return esc(s);
  const i = s.toLowerCase().indexOf(q.toLowerCase());
  return i < 0 ? esc(s) : esc(s.slice(0, i)) + '<mark>' + esc(s.slice(i, i + q.length)) + '</mark>' + esc(s.slice(i + q.length));
}
function logLine(l) {
  const m = LINE.exec(l);
  if (!m) return `<div class="ln plain"><span class="msg">${hl(l)}</span></div>`;
  const dm = /^\d{4}-(\d\d)-(\d\d)$/.exec(m[1]), tm = m[2].replace(/[.,]\d+$/, '');
  return `<div class="ln ${m[3]}"><span class="ts">${dm ? `<span class="d">${dm[1]}/${dm[2]} </span>` : ''}${esc(tm)}</span><span class="lv">${m[3]}</span><span class="msg">${hl(m[4])}</span></div>`;
}
function vLogs() {
  const L = S.logs, lines = logLines(), all = L ? L.lines : [];
  const nW = all.filter(l => lineLevel(l) === 'WARN').length, nE = all.filter(l => lineLevel(l) === 'ERROR').length;
  const lvName = (LEVELS.find(x => x[0] === (S.settings && S.settings.logLevel)) || [0, 'Normal'])[1];
  const body = !L ? `${head('Logs', 'Reading the log…')}<div class="panel" style="padding:16px"><div class="sk" style="height:240px"></div></div>`
    : !L.file ? `${head('Logs', 'What knurd is doing')}<div class="panel empty"><b>knurd isn’t writing a log file</b>Add <span class="mono">log.file=logs/knurd.log</span> to knurd.properties and restart Knura.</div>`
    : `${head('Logs', 'What knurd is doing, from <span class="mono">' + esc(L.file) + '</span>', `<button class="btn" data-act="copy-logs">${ico('copy', 14)}Copy for a bug report</button><button class="btn" data-act="dl-logs">${ico('download', 14)}Download</button>`)}
  <section class="panel"><div class="ph"><div class="seg" role="group" aria-label="Level"><button data-lv="all" aria-pressed="${S.logFilter === 'all'}">Everything</button><button data-lv="warn" aria-pressed="${S.logFilter === 'warn'}">Warnings <span class="muted">${nW + nE}</span></button><button data-lv="error" aria-pressed="${S.logFilter === 'error'}">Errors <span class="muted">${nE}</span></button></div>
    <div class="inwrap">${ico('search', 14)}<input class="in" id="lq" placeholder="Search the log" value="${esc(S.logQ)}" autocomplete="off" aria-label="Search the log"></div>
    <div class="r"><span class="st" style="gap:8px">${S.logLive ? '<span class="livedot"></span>' : ''}Follow</span><button class="sw" role="switch" aria-checked="${S.logLive}" aria-label="Follow new lines" data-act="log-live"></button></div></div>
    <div class="term" id="logbox" role="log" aria-label="knurd log">${lines.map(logLine).join('') || '<div class="empty">No lines match.</div>'}</div>
    <div class="more" style="justify-content:space-between;flex-wrap:wrap"><span class="muted num s12">${plural(lines.length, 'line')} shown of the last ${all.length} · newest at the bottom</span><span class="muted s12">Detail: ${lvName} · <a class="u" href="#config">Change</a></span></div></section>
  <p class="page-note" style="margin-top:12px">Keys, tokens and passwords are never written to the log. “Copy for a bug report” also hides tag UIDs, addresses and IPs, so it’s safe to post.</p>`;
  return shell('logs', crumb('Logs'), body);
}
async function loadLogs() {
  const r = await api('GET', '/v1/logs?lines=1000');
  S.logs = r.ok ? r.json : { file: null, lines: [] };
}
let logT;
function followLogs() {
  clearTimeout(logT);
  if (!S.logLive) return;
  logT = setTimeout(async () => {
    if (!S.logLive || route() !== 'logs') return;
    const box = $('logbox'), atEnd = box && box.scrollTop + box.clientHeight >= box.scrollHeight - 40, a = document.activeElement;
    if (!(a && a.id === 'lq') && !layerOpen()) {
      await loadLogs(); render();
      const nb = $('logbox'); if (nb && atEnd) nb.scrollTop = nb.scrollHeight;
    }
    followLogs();
  }, 3000);
}

// ---------- settings ----------
function fingerprintPairs(f) { // the certificate's SHA-256 fingerprint in pairs, as browsers show it: AB:12:...
  const hex = typeof f === 'string' ? f.replace(/[^0-9a-f]/gi, '').toUpperCase() : '';
  return hex.length === 64 ? hex.match(/../g) : null;
}
const onThisComputer = () => /^(127\.0\.0\.1|localhost|\[::1\])$/.test(location.hostname);
function lanRows() {
  const l = S.lan;
  if (!l) return '';
  const urls = Array.isArray(l.urls) ? l.urls.filter(u => typeof u === 'string' && /^https:\/\/[0-9a-z.:\[\]-]+$/i.test(u)) : [];
  const on = l.on === true && urls.length > 0;
  const headRow = `<div class="setrow"><span class="ti">${ico('wifi', 14)}</span><span class="t"><b>Open this dashboard from other devices</b><small>${on ? 'On your home Wi-Fi at <span class="mono">' + esc(urls[0]) + '</span>' : 'Off. Only this computer can open it.'}</small></span><button class="sw" role="switch" aria-checked="${on}" aria-label="Open this dashboard from other devices" data-act="lan"></button></div>`;
  if (!on) return headRow;
  const fp = fingerprintPairs(l.fingerprint), qr = onThisComputer() ? qrSvg(l.qr, 'Code for opening this page on a phone', 128) : '';
  return headRow + `<div class="pb bt pair">${qr ? `<div class="qr">${qr}</div>` : ''}<div>
    <p>On a phone or another computer on the same Wi-Fi, open <span class="mono">${esc(urls[0])}</span>${urls.length > 1 ? ' (or ' + urls.slice(1).map(u => '<span class="mono">' + esc(u) + '</span>').join(', ') + ')' : ''} and sign in with the page password.${qr ? ' Or scan this with the phone’s camera.' : ''}</p>
    <p class="muted s12">The first time, the browser warns that the connection isn’t private, because this computer made its own certificate. Before you continue, open the certificate details from the warning and check that its <b>SHA-256 fingerprint</b> starts like this. If it doesn’t, stop: you’re not talking to your Knura.</p>
    ${fp ? `<div class="code" aria-label="Certificate fingerprint"><span><b>${fp.slice(0, 8).join(':')}</b>:${fp.slice(8).join(':')}</span></div>` : ''}
    ${l.firewall ? `<p class="muted s12">Page doesn’t load? This computer’s firewall may block it. Run <span class="mono">${esc(l.firewall)}</span></p>` : ''}
    <p class="muted s12">Only devices on your home network can open it. Phones away from home still can’t.</p></div></div>`;
}
function appearance() {
  if (!TH) return '';
  const p = lookPrefs(), cur = TH.current(), st = TH.status(), mode = themePref();
  const PV = { default: ['#0B0E13', '#F28C3A'], midnight: ['#000', '#E07F33'], mono: ['#141416', '#E8EDF3'], custom: ['linear-gradient(120deg,#F2C14E,#FF7EB6,#A98BFF,#5B9CFF)', '#fff'],
    halloween: ['#0B0912', '#FF9A3D'], thanksgiving: ['#0F0B08', '#E3B04B'], christmas: ['#080D0C', '#4FB58A'], newyear: ['#070A14', '#F2D27A'], valentine: ['#0F0A0E', '#FF8FC0'], july4: ['#070B16', '#5B85F0'] };
  const card = (id, name, note) => `<button type="button" class="look" data-act="look" data-look="${id}" aria-pressed="${p.look === id}"><span class="pv" style="background:${PV[id][0]}"><i style="background:${PV[id][1]}"></i></span><b>${esc(name)}</b><small>${esc(note)}</small></button>`;
  const shown = cur.season && cur.auto ? `${cur.season.name} is on until ${cur.until.toLocaleDateString([], { month: 'short', day: 'numeric' })}. Your pick comes back after.` : '';
  return `<section class="panel" aria-labelledby="ap"><div class="ph"><h2 id="ap">Appearance</h2><span class="muted s12">Saved on this browser</span></div>
    <div class="setrow"><span class="ti">${ico(curTheme() === 'light' ? 'sun' : 'moon', 14)}</span><span class="t"><b>Light or dark</b><small>${p.look === 'midnight' ? 'Midnight is always dark' : 'The setup page follows this too'}</small></span>
      <div class="seg" role="group" aria-label="Light or dark">${[['dark', 'Dark'], ['light', 'Light'], ['system', 'Match my device']].map(([k, l]) => `<button data-act="mode" data-mode="${k}" aria-pressed="${mode === k}"${p.look === 'midnight' ? ' disabled' : ''}>${l}</button>`).join('')}</div></div>
    <div class="looks bt" role="group" aria-label="Theme">${TH.LOOKS.map(l => card(l.id, l.name, l.note)).join('')}</div>
    ${p.look === 'custom' ? `<div class="accents" role="group" aria-label="Accent color">${TH.ACCENTS.map(([id, n, c]) => `<button type="button" data-act="accent" data-accent="${id}" style="background:${c}" aria-label="${n}" title="${n}" aria-pressed="${p.accent === id}"></button>`).join('')}</div>` : ''}
    <div class="setrow bt"><span class="ti">${ico('sparkle', 14)}</span><span class="t"><b>Holiday themes by date</b><small>${esc(p.dynamic ? (shown || st.text) : 'Off. Pick a holiday below to keep it on any time.')}</small></span><button class="sw" role="switch" aria-checked="${p.dynamic}" aria-label="Holiday themes by date" data-act="holidays"></button></div>
    <div class="looks h" role="group" aria-label="Holiday themes">${TH.HOLIDAYS.map(h => card(h.id, h.name, TH.windowText(h))).join('')}</div>
    <p class="foot-note">Picking a holiday keeps it on all year. With holiday themes by date on, the holiday of the day shows instead.</p></section>`;
}
// Security and health alerts: knurd's own alerts, sent through one of the phone alert (ntfy) actions.
const ALERT_EVENTS = [['rejected', 'A tap fails checking', 'Wrong key, so it may be a copied or fake tag'], ['replayed', 'An old tap link is opened again', 'Often a phone reopening an old tab, sometimes a copied link'],
  ['restarted', 'Knura starts', 'So you notice a crash or a reboot'], ['backup', 'The master key has no backup', 'Once a week until there is one']];
function alertsPanel() {
  const nt = S.conns.filter(c => c.type === 'ntfy'), a = (S.settings && S.settings.alerts) || { connector: null, events: [] };
  const to = nt.find(c => c.id === a.connector) ? a.connector : '';
  return `<section class="panel"><div class="ph"><h2>Security alerts</h2><span class="muted s12 r">Sent to your phone with ntfy</span></div>
    ${nt.length ? `<div class="setrow"><span class="ti">${ico('bell', 14)}</span><span class="t"><b>Send alerts to</b><small>One of your phone alert actions</small></span><select class="in" id="alertto" aria-label="Send security alerts to"><option value="">Off</option>${nt.map(c => `<option value="${esc(c.id)}"${to === c.id ? ' selected' : ''}>${esc(c.id)}</option>`).join('')}</select></div>
    ${to ? ALERT_EVENTS.map(([k, l, d]) => `<div class="setrow"><span class="t"><b style="font-weight:400">${l}</b><small>${d}</small></span><button class="sw" role="switch" aria-checked="${(a.events || []).includes(k)}" aria-label="${l}" data-act="alert-ev" data-ev="${k}"></button></div>`).join('')
      + `<div class="setrow"><span class="t"><small>At most one alert per kind (and tag) every 10 minutes, and 20 an hour, so nobody can flood your phone with bad links. Alerts never include a tag’s ID or tap links.</small></span><button class="btn sm" data-act="test-alert">${ico('play', 12)}Send a test</button></div>` : ''}`
    : `<div class="setrow"><span class="ti">${ico('bell', 14)}</span><span class="t"><b>Get a buzz when something looks wrong</b><small>Add a phone alert action first, then choose it here</small></span><button class="btn sm" data-act="add-ntfy">${ico('plus', 14)}Add a phone alert</button></div>`}</section>`;
}
async function putAlerts(body, done) {
  const r = await api('PUT', '/v1/settings', body);
  if (!r.ok) { toast(why(r)); return render(); }
  S.settings = r.json; render(); toast(done);
}
function vConfig() {
  const st = S.status || {}, set = S.settings || {}, addr = (S.reach && S.reach.publicUrl) || st.publicUrl;
  const body = `${head('Settings', 'For Knura on <span class="mono">' + esc(location.host) + '</span>')}
  <div class="stack" style="max-width:820px">
  <section class="panel"><div class="ph"><h2>This Knura</h2></div>
    <div class="setrow"><span class="ti">${ico('home', 14)}</span><span class="t"><b>${esc(homeName())}</b><small>Shown on this page, in setup and in the Knura app</small></span><button class="btn sm" data-act="rename-home">Rename</button></div>
    <div class="setrow"><span class="ti">${ico('cpu', 14)}</span><span class="t"><b>Running</b><small>Up ${uptime(st.uptimeSeconds || 0)}${set.folder ? ' · settings in <span class="mono">' + esc(set.folder) + '</span>' : ''}</small></span>${set.codeClone ? '<a class="st bad" href="#backup"><i class="dot bad"></i>Inside the code folder</a>' : '<span class="st"><i class="dot ok"></i>Running</span>'}</div></section>
  <section class="panel"><div class="ph"><h2>How taps reach this computer</h2></div>
    <div class="setrow"><span class="ti">${ico('globe', 14)}</span><span class="t"><b>Public address</b><small>${addr ? '<span class="mono">' + esc(bare(addr)) + '</span>' : 'Not set, so phones can’t reach this computer yet'}</small></span><button class="btn sm" data-act="change-url">Change</button></div>
    <div class="setrow"><span class="ti">${ico('nfc', 14)}</span><span class="t"><b>tap.knura.io forwarding</b><small>${st.resolverOwner ? 'Tags with the tap.knura.io link reach you here' : 'Not used'}</small></span>${st.resolverOwner ? '<span class="st"><i class="dot ok"></i>Forwarding</span>' : ''}</div>
    ${lanRows()}</section>
  ${alertsPanel()}
  <section class="panel"><div class="ph"><h2>Sign-in</h2></div>
    <div class="setrow"><span class="ti">${ico('lock', 14)}</span><span class="t"><b>Page password</b><small>For this dashboard and the setup page</small></span><button class="btn sm" data-act="change-pw">Change</button></div>
    <div class="setrow"><span class="ti">${ico('token', 14)}</span><span class="t"><b>Access tokens</b><small>${S.tokens ? (S.tokens.length ? 'For knurctl and paired phones: ' + S.tokens.map(t => '<span class="mono">' + esc(t) + '</span>').join(', ') : 'No tokens yet') : 'Tokens let knurctl and the Knura app in'}</small></span><span class="muted s12">Add with <span class="mono">knurctl admin token add</span></span></div></section>
  <section class="panel"><div class="ph"><h2>Logs</h2></div>
    <div class="setrow"><span class="ti">${ico('term', 14)}</span><span class="t"><b>Detail level</b><small>How much knurd writes to its log. “Everything” helps with a bug report, but makes the log grow fast.</small></span><select class="in" id="ll" aria-label="Log detail level">${LEVELS.map(([v, l]) => `<option value="${v}"${set.logLevel === v ? ' selected' : ''}>${l}</option>`).join('')}</select></div>
    <div class="setrow"><span class="ti">${ico('folder', 14)}</span><span class="t"><b>Log file</b><small>What knurd has been doing</small></span><a class="btn sm" href="#logs">Open logs</a></div></section>
  ${appearance()}
  <section class="panel">
    <div class="setrow"><span class="ti">${ico('wand', 14)}</span><span class="t"><b>Run the setup wizard again</b><small>The address, Tailscale, phones and actions, step by step</small></span><a class="btn sm" href="/setup">Open setup</a></div>
    <div class="setrow"><span class="ti">${ico('help', 14)}</span><span class="t"><b>Help</b><small>docs.knura.io</small></span><a class="btn sm" href="https://docs.knura.io/home/dashboard" target="_blank" rel="noreferrer">${ico('ext', 14)}Open docs</a></div>
    ${S.session && S.session.signedIn ? `<div class="setrow"><span class="ti">${ico('out', 14)}</span><span class="t"><b>Sign out</b><small>Signs this browser out</small></span><button class="btn sm" data-act="signout">Sign out</button></div>` : ''}</section>
  </div>`;
  return shell('config', crumb('Settings'), body);
}

// ---------- command palette ----------
let cmdSel = 0;
function cmdPalette() {
  const items = NAV.concat(NAV2).map(([r, i, l]) => ({ g: 'Pages', i, l, go: '#' + r }))
    .concat(S.tags.map(t => ({ g: 'Tags', i: iconOf(t), l: tagName(t), go: '#tag-' + t.uid, s: t.uid.slice(-4) })))
    .concat([{ g: 'Do', i: 'plus', l: 'Add a tag', act: 'add-tag' }, { g: 'Do', i: 'phone', l: 'Pair a phone', go: '#phones', act: 'pair-focus' }, { g: 'Do', i: 'bolt', l: 'Add an action', act: 'add-conn' },
      { g: 'Do', i: 'key', l: 'Make a backup file', go: '#backup', act: 'start-backup' }, { g: 'Do', i: curTheme() === 'light' ? 'moon' : 'sun', l: 'Switch to ' + (curTheme() === 'light' ? 'dark' : 'light') + ' mode', act: 'theme' }]);
  openLayer(`<div class="scrim" data-scrim><div class="cmd" role="dialog" aria-modal="true" aria-label="Search or jump to"><input id="cmdq" placeholder="Search pages, tags and things to do" autocomplete="off" aria-label="Search" aria-controls="cmdi"><div class="items" id="cmdi" role="listbox"></div></div></div>`);
  const q = $('cmdq'); let shown = []; cmdSel = 0;
  const draw = () => {
    const s = q.value.toLowerCase(); let g = '';
    shown = items.filter(x => !s || x.l.toLowerCase().includes(s) || (x.s || '').toLowerCase().includes(s));
    cmdSel = Math.min(cmdSel, Math.max(0, shown.length - 1));
    $('cmdi').innerHTML = shown.map((x, i) => (x.g !== g ? `<div class="grp">${g = x.g}</div>` : '') + `<div class="it" role="option" data-i="${i}" aria-selected="${i === cmdSel}">${ico(x.i, 15)}${esc(x.l)}${x.s ? `<small class="mono">…${esc(x.s)}</small>` : ''}</div>`).join('') || '<div class="empty">Nothing matches.</div>';
  };
  const run = x => { if (!x) return; closeLayer(); if (x.go) location.hash = x.go; if (x.act) setTimeout(() => act(x.act), x.go ? 60 : 0); };
  q.addEventListener('input', () => { cmdSel = 0; draw(); });
  q.addEventListener('keydown', e => {
    if (e.key === 'ArrowDown') { cmdSel = Math.min(shown.length - 1, cmdSel + 1); draw(); e.preventDefault(); }
    else if (e.key === 'ArrowUp') { cmdSel = Math.max(0, cmdSel - 1); draw(); e.preventDefault(); }
    else if (e.key === 'Enter') run(shown[cmdSel]);
  });
  $('cmdi').addEventListener('click', e => { const it = e.target.closest('[data-i]'); if (it) run(shown[+it.dataset.i]); });
  draw(); q.focus();
}

// ---------- router ----------
const route = () => { const h = location.hash.slice(1); return h.startsWith('tag-') ? 'tag' : h; };
let pollT;
function loadingFrame() {
  return `<div class="app"><aside aria-label="Main"><div class="ws">${MARK(24)}<span style="flex:1"><span class="sk" style="display:block;height:12px;width:90px"></span></span></div>${'<div class="sk" style="height:20px;margin:6px 8px"></div>'.repeat(6)}</aside>
    <main><div class="top"><span class="sk" style="height:12px;width:140px"></span></div><div class="content"><div class="head"><div><div class="sk" style="height:24px;width:180px"></div><div class="sk" style="height:14px;width:260px;margin-top:8px"></div></div></div>
    <div class="kpis">${'<div class="kpi"><div class="sk" style="height:12px;width:60px"></div><div class="sk" style="height:26px;width:80px;margin-top:10px"></div><div class="sk" style="height:12px;width:140px;margin-top:8px"></div></div>'.repeat(4)}</div>
    <div class="panel" style="margin-top:16px;padding:16px"><div class="sk" style="height:200px"></div></div></div></main></div>`;
}
function render() {
  const root = $('app');
  charts.clear();
  if (S.screen === 'loading') { root.innerHTML = loadingFrame(); return; }
  if (S.screen === 'error') { root.innerHTML = `<div class="auth"><div class="box"><div class="logo">${MARK(28)}Knura</div><h1>Can’t open the dashboard</h1><p class="sub" style="margin:8px 0 20px">${esc(S.err)}</p><button class="btn p" data-act="reload">Try again</button></div></div>`; return; }
  if (S.screen === 'signin') { root.innerHTML = vSignin(); const p = $('pw'); p && p.focus(); return; }
  const h = location.hash.slice(1);
  document.title = homeName() + ' · Knura';
  const a = document.activeElement, keep = a && a.id && (a.tagName === 'INPUT' || a.tagName === 'SELECT') ? a.id : null, pos = keep && a.tagName === 'INPUT' ? a.selectionStart : null;
  const uid = h.startsWith('tag-') && /^[0-9A-Fa-f]{14}$/.test(h.slice(4)) ? h.slice(4).toUpperCase() : null;
  root.innerHTML = h.startsWith('tag-') ? vTag(uid || '') : viewFor(h)();
  mountCharts();
  if (keep) { const el = $(keep); if (el) { el.focus(); if (pos != null && el.setSelectionRange) el.setSelectionRange(pos, pos); } }
}
// A plain switch, not a lookup by the page address, so an address like #constructor can't pick
// something that isn't a page.
function viewFor(r) {
  switch (r) {
    case 'tags': return vTags;
    case 'taps': return vTaps;
    case 'actions': return vActions;
    case 'phones': return vPhones;
    case 'backup': return vBackup;
    case 'logs': return vLogs;
    case 'config': return vConfig;
    default: return vHome;
  }
}
let lastRoute = '', wasSmall = small();
window.addEventListener('resize', () => { if (small() !== wasSmall) { wasSmall = small(); if (S.screen === 'app') render(); } });
window.addEventListener('hashchange', () => {
  if (S.screen !== 'app') return;
  if (location.hash !== lastRoute) { S.showAll = false; S.drawer = false; S.tapPage = 1; closeLayer(); window.scrollTo(0, 0); }
  lastRoute = location.hash; render();
  if (route() === 'logs') { loadLogs().then(() => { if (route() === 'logs') { render(); const nb = $('logbox'); if (nb) nb.scrollTop = nb.scrollHeight; followLogs(); } }); }
});
// Taps arrive while the page is open: check every 15 seconds, without disturbing typing or a dialog.
function poll() {
  clearInterval(pollT);
  pollT = setInterval(async () => {
    if (S.screen !== 'app' || document.hidden || layerOpen()) return;
    const a = document.activeElement;
    if (a && (a.tagName === 'INPUT' || a.tagName === 'SELECT')) return;
    const before = S.taps.length && S.taps[0].time;
    const [tp, tg, st, dy, cn] = await Promise.all([api('GET', '/v1/taps?limit=1000'), api('GET', '/v1/tags'), api('GET', '/v1/status'), api('GET', '/v1/taps/days?days=' + DAYS), api('GET', '/v1/connections')]);
    if (cn.ok) S.conns = cn.json.connections;
    if (tp.ok) S.taps = tp.json.taps;
    if (tg.ok) S.tags = tg.json.tags;
    if (st.ok) S.status = st.json;
    if (dy.ok) S.days = dy.json;
    if (S.screen === 'app' && !layerOpen()) {
      const y = window.scrollY; render(); window.scrollTo(0, y);
      if (S.taps.length && S.taps[0].time !== before && before) { const e = S.taps[0]; toast((good(e) ? 'New tap: ' : 'Stopped a tap: ') + tagName(tagByUid(e.uid) || (e.uid ? { uid: e.uid } : null))); }
    }
  }, 15000);
}

// ---------- events ----------
const curTag = () => { const h = location.hash.slice(1); return h.startsWith('tag-') ? tagByUid(h.slice(4).toUpperCase()) || null : null; };
async function putLabel(t, label, icon) {
  const r = await api('PUT', '/v1/tags/' + t.uid, { label: label || '', icon: icon || '' });
  if (!r.ok) { toast(why(r)); return false; }
  t.label = label || null; t.icon = icon || null; return true;
}
async function setLan(on) {
  if (on) toast('Turning it on. The first time, Knura makes a certificate, which takes a few seconds.');
  const r = await api('PUT', '/v1/settings/other-devices', { on });
  if (!r.ok) return toast(why(r));
  S.lan = r.json; render();
  toast(on ? 'Other devices on your Wi-Fi can open this page now' : 'Only this computer can open this page now');
}
// Things that can start from a button, the command palette or a keyboard shortcut.
async function act(what, b) {
  const t = curTag();
  switch (what) {
    case 'drawer': S.drawer = !S.drawer; return render();
    case 'cmd': return cmdPalette();
    case 'notes': return b ? notesPop(b) : undefined;
    case 'read-all': markAllRead(); closeLayer(); toast('All caught up'); return render();
    case 'eye': { const i = $(b.dataset.for), show = i.type === 'password'; i.type = show ? 'text' : 'password'; b.innerHTML = ico(show ? 'eyeoff' : 'eye'); b.setAttribute('aria-label', show ? 'Hide password' : 'Show password'); return; }
    case 'theme': setTheme(curTheme() === 'dark' ? 'light' : 'dark'); return render();
    case 'mode': { const m = ['dark', 'light', 'system'].find(x => x === b.dataset.mode); if (m) setTheme(m); return render(); }
    case 'look': { const id = b.dataset.look; if (!(TH.LOOKS.some(l => l.id === id) || TH.HOLIDAYS.some(h => h.id === id))) return; store.set('look', id); applyLook(); render(); return toast('Theme changed'); }
    case 'accent': { const id = b.dataset.accent; if (!TH.ACCENTS.some(a => a[0] === id)) return; store.set('accent', id); applyLook(); return render(); }
    case 'holidays': store.set('holidays', lookPrefs().dynamic ? 'off' : 'on'); applyLook(); render(); return toast(lookPrefs().dynamic ? 'Holiday themes on' : 'Holiday themes off');
    case 'lan': {
      const on = !(S.lan && S.lan.on === true);
      if (!on && !onThisComputer()) return confirmBox('Turn it off?', 'This browser isn’t on the Knura computer, so the page will stop working here. You can turn it back on from the Knura computer.', 'Turn off', () => setLan(false));
      return setLan(on);
    }
    case 'reload': location.reload(); return;
    case 'recheck': S.reach = null; render(); await Promise.all([loadAll(), loadReach()]); render(); return toast('Checked again just now');
    case 'add-tag': return addTagModal();
    case 'add-conn': return addConnModal();
    case 'add-ntfy': { editing = null; const box = dialog('', { wide: true }); box.innerHTML = connForm('ntfy'); const i = box.querySelector('#cn'); i && i.focus(); return; }
    case 'alert-ev': {
      const k = ALERT_EVENTS.map(x => x[0]).find(x => x === b.dataset.ev); if (!k) return;
      const cur = ((S.settings && S.settings.alerts) || {}).events || [], on = !cur.includes(k);
      const next = ALERT_EVENTS.map(x => x[0]).filter(x => x === k ? on : cur.includes(x));
      return putAlerts({ alertsEvents: next.length ? next.join(',') : 'none' }, (on ? 'Turned on: ' : 'Turned off: ') + ALERT_EVENTS.find(x => x[0] === k)[1]);
    }
    case 'test-alert': {
      toast('Sending a test alert…');
      const r = await api('POST', '/v1/alerts/test');
      if (!r.ok) return toast(why(r));
      return toast(r.json.result === 'delivered' ? 'Test alert sent. Did your phone buzz?' : 'It didn’t get through' + (r.json.detail ? ': ' + plain(r.json.detail) : ''));
    }
    case 'clear-q': S.q = ''; return render();
    case 'more': S.showAll = true; return render();
    case 'pair-focus': { if (route() !== 'phones') { location.hash = '#phones'; return; } const i = $('pn'); if (i) { i.scrollIntoView({ block: 'center' }); i.focus(); } return; }
    case 'pair-cancel': S.pair = null; clearTimeout(pairT); return render();
    case 'start-backup': S.words = pick6(); S.ppSaved = false; if (!S.words) toast('The word list didn’t load. Reload the page.'); return render();
    case 'new-words': S.words = pick6(); S.ppSaved = false; return render();
    case 'copy-words': return S.words && copy(S.words.join(' '), 'Passphrase');
    case 'copy-restore': return copy('knurctl backup restore knura-backup.knurabackup --to ~/knura-home', 'Command');
    case 'backup-cancel': S.words = null; S.ppSaved = false; return render();
    case 'dl-backup': {
      if (!S.words || !S.ppSaved) return;
      S.busy = 'file'; render();
      const r = await download('/v1/backup/file', { passphrase: S.words.join(' ') }, 'knura-backup.knurabackup');
      S.busy = false;
      if (!r.ok) { render(); return toast(why(r)); }
      S.words = null; S.ppSaved = false;
      const st = await api('GET', '/v1/status'); if (st.ok) S.status = st.json;
      render(); return toast('Saved ' + r.name + '. Move it off this computer.');
    }
    case 'sheet': {
      S.busy = 'sheet'; render();
      const r = await download('/v1/backup/sheet', undefined, 'knura-recovery-sheet.html');
      S.busy = false;
      if (!r.ok) { render(); return toast(why(r)); }
      const st = await api('GET', '/v1/status'); if (st.ok) S.status = st.json;
      render(); return toast('Open the file, print it, then delete it');
    }
    case 'log-live': S.logLive = !S.logLive; render(); return followLogs();
    case 'log-for': { const c = S.conns[Math.trunc(+b.dataset.i)]; if (!c) return; S.logQ = c.id; S.logFilter = 'all'; location.hash = '#logs'; return; }
    case 'copy-logs': return copy(logLines().map(scrub).join('\n'), 'Log');
    case 'dl-logs': return save('knurd-log.txt', logLines().join('\n') + '\n', 'text/plain');
    case 'dl-csv': return save('knura-taps.csv', csvOf(tapRows()), 'text/csv');
    case 'dl-csv-tag': return t && save('knura-taps-' + t.uid + '.csv', csvOf(S.taps.filter(e => e.uid === t.uid)), 'text/csv');
    case 'dl-json': return save('knura-taps.json', JSON.stringify(tapRows().map(e => ({ time: e.time, tag: e.uid ? (tagByUid(e.uid) || {}).label || null : null, uid: e.uid, result: e.status, tap: e.uid ? e.counter : null, actions: e.actions, phone: e.tapper ? e.tapper.phone : null })), null, 2), 'application/json');
    case 'test-tag': {
      if (!t) return;
      const r = await api('POST', '/v1/tags/' + t.uid + '/test');
      return toast(r.ok ? (r.json.started ? 'Test sent to ' + (t.actions || []).join(', ') + '. Check that it arrived.' : 'Nothing to run: turn an action on first.') : why(r));
    }
    case 'rename':
      if (!t) return;
      return dialog(`<form data-mform="rename">${dh('Rename tag')}<div class="db"><div class="field"><label for="nn">Name</label><input class="in" id="nn" maxlength="40" value="${esc(t.label || '')}" placeholder="Living room lights"><span class="hint">Taps carry this name to your actions, and the Knura app shows it.</span></div></div><div class="df"><button type="button" class="btn" data-close>Cancel</button><button class="btn p">Save</button></div></form>`);
    case 'icon':
      if (!t) return;
      return dialog(`${dh('Choose an icon')}<div class="db"><div class="icons">${ICONS.map(([o, l]) => `<button aria-label="${l}" title="${l}" aria-pressed="${t.icon === o}" data-pick="${o}">${ico(o, 20)}</button>`).join('')}</div></div>`, { wide: true });
    case 'change-url':
      return dialog(`<form data-mform="url">${dh('Public address')}<div class="db"><div class="field"><label for="pu">The https address phones use to reach this computer</label><input class="in mono" id="pu" value="${esc((S.settings && S.settings.publicUrl) || '')}" placeholder="https://my-computer.tail1234.ts.net" autocomplete="off" spellcheck="false"><span class="hint">Using Tailscale? The setup wizard can set it up for you. New tags get links to this address, and Knura uses it fully after a restart.</span></div><div class="err" id="uerr" role="alert" hidden></div></div>
        <div class="df"><a class="btn ghost" href="/setup" style="margin-right:auto">Set up with Tailscale</a><button type="button" class="btn" data-close>Cancel</button><button class="btn p">Save</button></div></form>`, { wide: true });
    case 'rename-home':
      return dialog(`<form data-mform="home">${dh('Rename')}<div class="db"><div class="field"><label for="hn">Name</label><input class="in" id="hn" maxlength="60" value="${esc(homeName())}"><span class="hint">Shown on this page, in setup and in the Knura app.</span></div></div><div class="df"><button type="button" class="btn" data-close>Cancel</button><button class="btn p">Save</button></div></form>`);
    case 'change-pw':
      return dialog(`<form data-mform="pw">${dh('Change page password')}<div class="db"><div class="field"><label for="p0">Current password</label><input class="in" id="p0" type="password" autocomplete="current-password"></div><div class="field"><label for="p1">New password</label><input class="in" id="p1" type="password" autocomplete="new-password" placeholder="At least 8 characters"><span class="hint">Every other browser is signed out.</span></div><div class="err" id="pwerr" role="alert" hidden></div></div><div class="df"><button type="button" class="btn" data-close>Cancel</button><button class="btn p">Change password</button></div></form>`);
    case 'new-secret': {
      const c = editing; if (!c) return;
      return confirmBox('Make a new one?', 'Whatever uses the old one stops working until you update it.', 'Make a new one', async () => {
        const r = await api('POST', `/v1/connections/${c.type}/${c.id}/secret`);
        if (!r.ok) return toast(why(r));
        secretModal(c, r.json.secret, r.json.subscribe);
      });
    }
    case 'signout': await api('DELETE', '/v1/session'); S.session.signedIn = false; S.screen = 'signin'; clearInterval(pollT); render(); return;
  }
}
document.addEventListener('click', async e => {
  // the layer first: close buttons, clicks outside a dialog, and its own choices
  const inLayer = layer().contains(e.target);
  if (inLayer) {
    if (e.target.matches('[data-scrim]')) return closeLayer();
    const close = e.target.closest('[data-close]');
    if (close) { closeLayer(); return; }
    const way = e.target.closest('[data-way]'); if (way) return addTagModal(way.dataset.way === 'phone' ? 'phone' : 'usb');
    const ins = e.target.closest('[data-ins]');
    if (ins) { const m = $('cm'), x = ['{name}', '{time}', '{phone}', '{knot}'].find(v => v === ins.dataset.ins); if (m && x) { m.value = (m.value + (/\s$|^$/.test(m.value) ? '' : ' ') + x).slice(0, 200); m.focus(); ntfyPreview(); } return; }
    const kind = e.target.closest('[data-kind]'); if (kind) { const box = layer().querySelector('.dialog'); box.innerHTML = connForm(kind.dataset.kind); const i = box.querySelector('#cu'); i && i.focus(); return; }
    const pick = e.target.closest('[data-pick]');
    if (pick) { const t = curTag(), p = ICONS.find(x => x[0] === pick.dataset.pick); if (t && p && await putLabel(t, t.label, p[0])) { closeLayer(); render(); toast('Icon changed'); } return; }
  }
  const b = e.target.closest('[data-act],[data-range],[data-toggle],[data-res],[data-conn],[data-phone],[data-addr],[data-lv],[data-whophone],[data-page],[data-tap],[data-go]');
  if (!b) return;
  const t = curTag();
  if (b.dataset.tap !== undefined) { const tap = S.taps[Math.trunc(+b.dataset.tap)]; return tapSheet(tap); }
  if (b.dataset.go) { if (e.target.closest('a')) return; location.hash = /^#tag-[0-9A-F]{14}$/.test(b.dataset.go) ? b.dataset.go : '#tags'; return; }
  if (b.dataset.conn) {
    const c = S.conns[Math.trunc(+b.dataset.conn)]; if (!c) return; // only connectors knurd listed
    const what = ['test', 'edit', 'remove'].find(x => x === b.dataset.do);
    if (what === 'edit') { editing = c; return dialog(connForm(c.type, c), { wide: c.type === 'ntfy' }); }
    return what === 'test' ? testConn(c) : what === 'remove' ? removeConn(c) : undefined;
  }
  if (b.dataset.phone) { const n = phones()[Math.trunc(+b.dataset.phone)]; return n ? removePhone(n) : undefined; }
  if (b.dataset.addr) { const a = S.pair && (S.pair.addresses || []).filter(x => x !== S.pair.address)[Math.trunc(+b.dataset.addr)]; return a ? pairPhone(S.pair.name, a) : undefined; }
  if (b.dataset.range) { S.range = RANGES.concat([['all']]).map(x => x[0]).find(x => x === b.dataset.range) || '7'; S.tapPage = 1; return render(); }
  if (b.dataset.lv) { S.logFilter = ['all', 'warn', 'error'].find(x => x === b.dataset.lv) || 'all'; return render(); }
  if (b.dataset.res) { S.tapRes = ['all', 'ok', 'stopped'].find(x => x === b.dataset.res) || 'all'; S.tapPage = 1; return render(); }
  if (b.dataset.page) { S.tapPage = Math.trunc(+b.dataset.page) || 1; render(); return window.scrollTo(0, 0); }
  if (b.dataset.whophone && t) {
    const n = phones()[Math.trunc(+b.dataset.whophone)]; if (!n) return;
    const cur = whoMode(t) === 'some' ? t.who.split(',') : [];
    const next = cur.includes(n) ? cur.filter(x => x !== n) : cur.concat(n);
    if (!next.length) return toast('Pick at least one phone, or choose My phones.');
    return setWho(t, next.join(','));
  }
  if (b.dataset.toggle && t) {
    const c = S.conns.find(x => x.id === b.dataset.toggle); if (!c) return; // only connectors knurd listed
    const id = c.id, cur = t.actions || [];
    const next = cur.includes(id) ? cur.filter(x => x !== id) : cur.concat(id);
    b.setAttribute('aria-checked', String(!cur.includes(id)));
    const r = await api('PUT', '/v1/tags/' + t.uid + '/actions', { actions: next.join(',') });
    if (!r.ok) { toast(why(r)); return render(); }
    t.actions = r.json.actions; render();
    const s = $('saved'); if (s) { s.textContent = 'Saved'; s.style.color = 'var(--ok)'; }
    return;
  }
  if (b.dataset.act) return act(b.dataset.act, b);
});
document.addEventListener('keydown', e => {
  if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k' && S.screen === 'app') { e.preventDefault(); return layerOpen() ? closeLayer() : cmdPalette(); }
  if (e.key === 'Escape') { if (layerOpen()) closeLayer(); else if (S.drawer) { S.drawer = false; render(); } return; }
  if (e.key === 'Enter' && e.target.matches && e.target.matches('tr[data-tap],tr[data-go]')) e.target.click();
});
document.addEventListener('change', async e => {
  const id = e.target.id, t = curTag();
  if (id === 'tt') { const tag = tagByUid(e.target.value); S.tapTag = tag ? tag.uid : 'all'; S.tapPage = 1; return render(); }
  if (id === 'alertto') {
    const c = S.conns.find(x => x.type === 'ntfy' && x.id === e.target.value);
    return putAlerts({ alertsConnector: c ? c.id : '' }, c ? 'Security alerts go to ' + c.id : 'Security alerts are off');
  }
  if (id === 'tagsort') { S.tagSort = ['last', 'taps', 'name'].find(x => x === e.target.value) || 'last'; return render(); }
  if (id === 'saved-pp') { S.ppSaved = e.target.checked; return render(); }
  if (e.target.name === 'who' && t) {
    const k = ['anyone', 'phones', 'some'].find(x => x === e.target.value); if (!k) return;
    if (k === 'some') { if (!phones().length) { toast('Pair a phone first, then pick it here.'); return render(); } return setWho(t, phones().join(',')); }
    return setWho(t, k);
  }
  if (id === 'll') {
    const v = LEVELS.find(x => x[0] === e.target.value); if (!v) return;
    const r = await api('PUT', '/v1/settings', { logLevel: v[0] });
    if (!r.ok) { toast(why(r)); return render(); }
    S.settings = r.json; render(); return toast('Log detail: ' + v[1]);
  }
});
document.addEventListener('input', e => {
  if (e.target.id === 'lq') { S.logQ = e.target.value; return render(); }
  if (e.target.id === 'q') { S.q = e.target.value; return render(); }
  if (e.target.matches && e.target.matches('[data-pv]')) return ntfyPreview();
});
document.addEventListener('submit', async e => {
  e.preventDefault();
  const f = e.target.dataset.form, m = e.target.dataset.mform, t = curTag();
  if (f === 'signin') {
    const pw = $('pw').value;
    if (!pw) { S.authErr = 'Enter your page password.'; return render(); }
    S.busy = true; render();
    const r = await api('POST', '/v1/session', { password: pw });
    S.busy = false;
    if (!r.ok) { S.authErr = r.status === 401 ? 'That password is wrong.' : why(r); return render(); }
    S.authErr = ''; S.session.signedIn = true; return start();
  }
  if (f === 'pair') return pairPhone(slug($('pn').value));
  if (m === 'rename' && t) {
    const v = $('nn').value.trim();
    if (await putLabel(t, v, t.icon)) { closeLayer(); render(); toast(v ? 'Saved. Taps now carry the name ' + v + '.' : 'Name cleared'); }
    return;
  }
  if (m === 'conn') {
    const type = Object.keys(CONN_FORM).find(k => k === e.target.dataset.type); if (!type) return;
    const id = slug($('cn').value), url = $('cu').value.trim(), err = $('cerr');
    const fail = msg => { err.hidden = false; err.textContent = msg; };
    if (!id) return fail('Give it a name, like living-room.');
    if (!url && type !== 'ntfy') return fail('Add the address first.');
    const existing = connBy(type, id), isEdit = $('cn').readOnly;
    if (existing && !isEdit) return fail('There’s already an action called ' + id + '. Pick another name.');
    const body = { url };
    if (type === 'ntfy') {
      const topic = $('ct').value.trim(), token = $('tk').value.trim(), drop = $('tkx') && $('tkx').checked;
      if (topic && !/^[A-Za-z0-9_-]{16,64}$/.test(topic) && !token) return fail('A topic is 16 to 64 letters, digits, - or _. Leave it empty for a random one.');
      if (token && !/^tk_[A-Za-z0-9]{8,64}$/.test(token)) return fail('An ntfy access token starts with tk_.');
      const look = { title: $('cti').value.trim(), message: $('cm').value.trim(), priority: $('cp').value, tags: $('cg').value };
      Object.keys(look).forEach(k => { body[k] = look[k] === NTFY_DEF[k] ? '' : look[k]; }); // the default needs no line in the file
      if (topic) body.topic = topic;
      if (token) body.token = token; else if (drop) body.token = '';
    }
    const r = await api('PUT', `/v1/connections/${type}/${id}`, body);
    if (!r.ok) return fail(why(r));
    const cn = await api('GET', '/v1/connections'); if (cn.ok) S.conns = cn.json.connections;
    closeLayer(); render();
    const c = connBy(type, id) || { type, id };
    if (r.json.secret) return secretModal(c, r.json.secret, r.json.subscribe);
    return toast('Saved ' + id);
  }
  if (m === 'url') {
    const r = await api('PUT', '/v1/settings', { publicUrl: $('pu').value.trim() });
    if (!r.ok) { const el = $('uerr'); el.hidden = false; el.textContent = why(r); return; }
    S.settings = r.json; closeLayer(); S.reach = null; render(); loadReach(); return toast('Saved. Restart Knura to use it everywhere.');
  }
  if (m === 'home') {
    const r = await api('PUT', '/v1/settings', { name: $('hn').value.trim() });
    if (!r.ok) return toast(why(r));
    S.settings = r.json; closeLayer(); render(); return toast('Renamed');
  }
  if (m === 'pw') {
    const r = await api('POST', '/v1/password', { current: $('p0').value, password: $('p1').value });
    if (!r.ok) { const el = $('pwerr'); el.hidden = false; el.textContent = r.status === 401 ? 'The current password is wrong.' : why(r); return; }
    closeLayer(); return toast('Password changed. Other browsers are signed out.');
  }
});

// ---------- start ----------
async function start() {
  S.screen = 'loading'; render();
  await loadAll();
  S.screen = 'app'; lastRoute = location.hash; render(); poll();
  if (route() === 'logs') { const nb = $('logbox'); if (nb) nb.scrollTop = nb.scrollHeight; followLogs(); }
  loadReach();
}
async function boot() {
  const r = await api('GET', '/v1/session');
  if (!r.ok) { S.screen = 'error'; S.err = r.status === 404 ? 'This Knura doesn’t have the dashboard turned on. Set admin.listen.port in knurd.properties.' : why(r); render(); return; }
  S.session = r.json;
  if (!r.json.passwordSet) { location.replace('/setup'); return; }
  if (!r.json.signedIn) {
    const probe = await api('GET', '/v1/settings'); // plaintext mode needs no sign-in
    if (!probe.ok) { S.screen = 'signin'; render(); return; }
  }
  await start();
}
boot();
})();
