/*
 * Jingle story video engine, shared by the styles (trendy, elegant, food).
 * The app writes data.js (window.D) next to the page: the shop's words, when each line is said, and the photos.
 * Each style draws a frame for any time t with R(t); the app calls R(t) frame by frame and records the page.
 *
 * D = { name, phone, dur, latin, parts:[{id, text, start, end}], tags:{pain1, pain2}, items:[], badge, badgeSub, photos:[url] }
 * part ids, in order: hook, pain1, pain2, turn, shop, items, offer, cta (only hook, shop and cta are sure to be there)
 */
const D = window.D;
const $ = id => document.getElementById(id);
const cl = (x, a = 0, b = 1) => Math.max(a, Math.min(b, x));
const io = x => { x = cl(x); return x < .5 ? 2 * x * x : 1 - Math.pow(-2 * x + 2, 2) / 2; };
const ob = (x, k = 1.6) => { x = cl(x); const c3 = k + 1; return 1 + c3 * Math.pow(x - 1, 3) + k * Math.pow(x - 1, 2); };
const win = (t, a, b, f = .25) => cl((t - a) / f) * cl((b - t) / f);
const esc = s => String(s == null ? "" : s).replace(/[&<>"]/g, c => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" }[c]));

// ---- the lines, and when each word is said (spread over the line by its length) ----
const P = {};
D.parts.forEach(p => {
  P[p.id] = p;
  const ws = String(p.text).split(/\s+/).filter(Boolean), tot = ws.reduce((x, w) => x + w.length + 1, 0) || 1;
  let acc = p.start;
  p.words = ws.map(w => { const r = [w, acc]; acc += (p.end - p.start) * (w.length + 1) / tot; return r; });
});

// ---- scenes: one per part (the two problems share one), each lasting until the next starts ----
const SEGS = (() => {
  const L = [];
  for (const k of ["hook", "pain", "turn", "shop", "items", "offer", "cta"]) {
    const p = k === "pain" ? (P.pain1 || P.pain2) : P[k];
    if (p) L.push({ k, a: p.start });
  }
  L.forEach((s, i) => { s.a = i === 0 ? 0 : Math.max(0, s.a - .12); });
  L.forEach((s, i) => { s.b = i < L.length - 1 ? L[i + 1].a : D.dur; });
  return L;
})();
const seg = t => SEGS.find(s => t >= s.a && t < s.b) || SEGS[SEGS.length - 1];
const segOf = k => SEGS.find(s => s.k === k);

// ---- photos: their own first, then the free ones; any missing one repeats the first ----
const PHOTOS = (D.photos && D.photos.length ? D.photos : []);
const photo = i => PHOTOS.length ? PHOTOS[i % PHOTOS.length] : "";
function bgOf(el, url) { const u = url ? `url("${url}")` : "none"; if (el.dataset.u !== u) { el.style.backgroundImage = u; el.dataset.u = u; } }

/** Makes the text as big as fits in its box (from [max] down to [min] px). */
function fit(el, max, min = 18) {
  let s = max; el.style.fontSize = s + "px";
  while (s > min && (el.scrollHeight > el.clientHeight + 2 || el.scrollWidth > el.clientWidth + 2)) { s -= 2; el.style.fontSize = s + "px"; }
  return s;
}

// ---- captions: the line being said, word by word ----
// mode "pop": words appear one by one (the said word in colour); "line": the whole line, the said word in colour
function caption(t, el, mode = "pop", hide = false) {
  const p = hide ? null : D.parts.find(x => t >= x.start - .05 && t < x.end + .35);
  if (!p) { el.style.opacity = 0; el.dataset.k = ""; return; }
  if (el.dataset.k !== p.id) { el.dataset.k = p.id; el.innerHTML = p.words.map(w => `<span class="w">${esc(w[0])}</span>`).join(" "); }
  el.style.opacity = 1;
  [...el.querySelectorAll(".w")].forEach((s, i) => {
    const ws = p.words[i][1], on = t >= ws, act = on && (i === p.words.length - 1 || t < p.words[i + 1][1]);
    s.classList.toggle("on", act);
    if (mode === "pop") { s.style.display = on ? "inline-block" : "none"; s.style.transform = `scale(${on ? .6 + .4 * ob((t - ws) / .22) : .6})`; }
  });
}

// ---- sound effects: the app mixes these in at these times ----
function cues() {
  const c = [];
  const at = k => segOf(k) ? segOf(k).a : null;
  if (P.pain1) c.push([P.pain1.start + .5, "pop"]);
  if (P.pain2) c.push([P.pain2.start + .5, "pop"]);
  if (at("turn") != null) c.push([at("turn"), "whoosh"]);
  if (at("shop") != null) c.push([at("shop"), "whoosh"]);
  if (at("items") != null) c.push([at("items") + .1, "pop"]);
  if (at("offer") != null && D.badge) c.push([at("offer") + .15, "cash_ding"]);
  if (at("cta") != null) c.push([at("cta"), "chime"]);
  return c.filter(x => x[0] >= 0 && x[0] < D.dur);
}

// ---- small seeded random, so every frame of the same video is the same ----
// ---- the mix: every video gets its own number, which picks colours, fonts and moves inside the style ----
const MIX = Math.abs(Math.floor(Number(D.mix) || 0)) % 1000003;
let _seed = 7 + (MIX % 997); const rnd = () => { _seed = (_seed * 9301 + 49297) % 233280; return _seed / 233280; };
/** One of [list], chosen by the mix. [salt] keeps different choices (colours, fonts, moves) independent. */
const pick = (list, salt = 0) => list[Math.floor(MIX / [1, 7, 31, 113, 389][salt % 5]) % list.length];
/** Sets the style's colour slots (--a, --b...) from one theme */
function theme(t) { for (const k in t) document.documentElement.style.setProperty("--" + k, t[k]); return t; }

// ---- ready: fonts loaded and photos decoded (the app waits for this before the first frame) ----
window.READY = false;
Promise.all([document.fonts ? document.fonts.ready : Promise.resolve(),
  ...PHOTOS.map(u => new Promise(r => { const im = new Image(); im.onload = im.onerror = r; im.src = u; }))])
  .then(() => setTimeout(() => { try { R(0); } catch (e) { } window.READY = true; }, 60));
