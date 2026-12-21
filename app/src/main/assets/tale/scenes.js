/*
 * Scene designs shared by every style, chosen per video by the AI director (D.scenes = {open, middle, offer, end}).
 * "own" (or nothing) keeps the style's own design for that scene. Each chosen design is drawn on its own full-screen
 * layer, in the style's colours (window.LOOK, set by the style page), on top of the style's own scene.
 *   open:   type | notify | split            (the first line)
 *   middle: chat | list | think | split      (pain1 and pain2: problems, wishes, reasons, or before/after, by D.kind)
 *   offer:  tag | coupon | stamp             (the price or deal)
 *   end:    ribbon                           (the last card)
 */
(function () {
  const SC = D.scenes || {}, L = window.LOOK || { a: "#FF3D8B", b: "#FFC94D", ink: "#1B1020", paper: "#FFFFFF", head: "P" };
  const KIND = D.kind || "problem", HEAD = `${L.head || "P"},HD,sans-serif`, CAPS = L.caps && D.latin ? "uppercase" : "none";
  const used = ["open", "middle", "offer", "end"].filter(k => SC[k] && SC[k] !== "own" && SC[k] !== "zoom");
  if (!used.length) return;
  const root = document.createElement("div"); root.style.cssText = "position:absolute;left:0;top:0;width:720px;height:1280px;z-index:60;pointer-events:none";
  document.body.appendChild(root);
  const el = (css, html = "", parent = root) => { const d = document.createElement("div"); d.style.cssText = css; d.innerHTML = html; parent.appendChild(d); return d; };
  const layer = () => el("position:absolute;left:0;top:0;width:720px;height:1280px;overflow:hidden;display:none");
  const photoBox = (parent, css, i) => { const d = el("position:absolute;background-size:cover;background-position:center;" + css, "", parent); bgOf(d, photo(i)); return d; };
  const txt = id => (P[id] ? P[id].text : "");
  const glow = L.glow ? `text-shadow:0 0 6px #fff,0 0 18px ${L.a},0 0 40px ${L.a};` : "";
  const WA = `<svg width="40" height="40" viewBox="0 0 24 24"><path fill="#06301a" d="M12 2a10 10 0 0 0-8.6 15.1L2 22l5-1.3A10 10 0 1 0 12 2zm0 18.2c-1.6 0-3.1-.4-4.4-1.2l-.3-.2-3 .8.8-2.9-.2-.3A8.2 8.2 0 1 1 12 20.2z"/></svg>`;
  const fade = (lay, lt, dur, f = .2) => { const o = win(lt, 0, dur, f); lay.style.opacity = o; lay.style.display = o > 0 ? "" : "none"; };
  const tie = []; // things to size once the fonts are in

  // ---------------- open ----------------
  let O = null;
  if (SC.open === "type") {
    const lay = layer(); photoBox(lay, "left:0;top:0;width:720px;height:1280px;filter:brightness(.42) saturate(.9)", 0);
    const t = el(`position:absolute;left:60px;top:380px;width:600px;height:520px;display:flex;align-items:center;justify-content:center;text-align:center;font-family:${HEAD};text-transform:${CAPS};color:#fff;line-height:1.08;${glow}`, "", lay);
    const bar = el(`position:absolute;left:310px;top:930px;width:100px;height:8px;border-radius:4px;background:${L.b}`, "", lay);
    const full = txt("hook"); t.textContent = full; tie.push(() => fit(t, 96, 40));
    O = (lt, dur, tt) => { const n = Math.floor(cl((lt - .15) / Math.max(.6, (P.hook.end - P.hook.start) * .8)) * full.length);
      t.innerHTML = esc(full.slice(0, n)) + `<span style="opacity:${Math.floor(tt * 3) % 2 ? 1 : 0};color:${L.b}">|</span>`; bar.style.transform = `scaleX(${io((lt - .3) / .6)})`; return lay; };
  } else if (SC.open === "notify") {
    const lay = layer(); photoBox(lay, "left:-40px;top:-40px;width:800px;height:1360px;filter:blur(6px) brightness(.55)", 0);
    const card = el(`position:absolute;left:40px;top:170px;width:640px;background:rgba(255,255,255,.94);border-radius:34px;padding:26px 28px;box-shadow:0 30px 60px rgba(0,0,0,.4);color:#111`,
      `<div style="display:flex;align-items:center;gap:16px;font-size:26px;color:#555"><div style="width:56px;height:56px;border-radius:14px;background:${L.a};color:#fff;font-family:P,HD,sans-serif;font-weight:700;font-size:26px;display:flex;align-items:center;justify-content:center">${esc((D.name || "J").slice(0, 1).toUpperCase())}</div>
       <b style="font-family:P,HD,sans-serif;font-weight:700;color:#111;flex:1;white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(D.name || "")}</b><span>now</span></div>
       <div class="nt" style="margin-top:16px;height:200px;font-family:P,HD,sans-serif;font-weight:700;line-height:1.2;display:flex;align-items:center"></div>`, lay);
    const nt = card.querySelector(".nt"); nt.textContent = txt("hook"); tie.push(() => fit(nt, 56, 28));
    const ph = photoBox(lay, "left:120px;top:560px;width:480px;height:600px;border-radius:30px;box-shadow:0 30px 60px rgba(0,0,0,.45)", 0);
    O = (lt) => { card.style.transform = `translateY(${(1 - ob(lt / .45)) * -500}px)`; ph.style.transform = `translateY(${(1 - io((lt - .3) / .6)) * 900}px)`; return lay; };
  } else if (SC.open === "split") {
    const lay = layer(); const ph = photoBox(lay, "left:0;top:0;width:720px;height:700px", 0);
    const box = el(`position:absolute;left:0;top:640px;width:720px;height:640px;background:${L.a};transform-origin:bottom`, "", lay);
    const t = el(`position:absolute;left:60px;top:120px;width:600px;height:400px;display:flex;align-items:center;font-family:${HEAD};text-transform:${CAPS};color:#fff;line-height:1.05`, "", box);
    t.textContent = txt("hook"); tie.push(() => fit(t, 100, 40));
    const tick = el(`position:absolute;left:60px;top:80px;width:120px;height:10px;border-radius:5px;background:${L.b}`, "", box);
    O = (lt) => { ph.style.transform = `scale(${1.12 - lt * .03})`; box.style.transform = `scaleY(${io(lt / .45)})`; t.style.opacity = cl((lt - .3) / .3); t.style.transform = `translateX(${(1 - io((lt - .3) / .5)) * -60}px)`; tick.style.transform = `scaleX(${io((lt - .5) / .4)})`; return lay; };
  }

  // ---------------- middle (pain1, pain2) ----------------
  let M = null;
  const mark = KIND === "problem" || KIND === "beforeafter" ? "x" : KIND === "reasons" ? "n" : "v";
  const lines = ["pain1", "pain2"].filter(k => P[k]);
  if (SC.middle === "chat") {
    const lay = layer(); el(`position:absolute;left:0;top:0;width:720px;height:1280px;background:${L.dark ? "#0b141a" : "#ECE5DD"}`, "", lay);
    el(`position:absolute;left:0;top:0;width:720px;height:150px;background:${L.ink};display:flex;align-items:center;gap:18px;padding:40px 30px 0;color:#fff;font-family:P,HD,sans-serif;font-weight:700;font-size:30px`,
      `<div style="width:64px;height:64px;border-radius:50%;background:${L.a};display:flex;align-items:center;justify-content:center;font-size:28px">${esc((D.name || "J").slice(0, 1).toUpperCase())}</div><span style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(D.name || "")}</span>`, lay);
    const bubbles = lines.map((k, i) => { const b = el(`position:absolute;left:40px;top:${280 + i * 330}px;max-width:600px;padding:30px 36px;border-radius:8px 34px 34px 34px;background:${L.dark ? "#1f2c34" : "#fff"};color:${L.dark ? "#fff" : "#111"};font-family:P,HD,sans-serif;font-weight:700;line-height:1.2;box-shadow:0 4px 0 rgba(0,0,0,.08)`, "", lay);
      const s = el("height:auto", "", b); s.textContent = P[k].text; s.style.fontSize = "54px"; return b; });
    const typing = el(`position:absolute;left:40px;width:130px;height:64px;border-radius:32px;background:${L.dark ? "#1f2c34" : "#fff"};display:flex;align-items:center;justify-content:center;gap:10px`,
      "<i></i><i></i><i></i>".replace(/<i><\/i>/g, `<i style="width:14px;height:14px;border-radius:50%;background:#999;display:block"></i>`), lay);
    const dots = [...typing.children];
    M = (lt, dur, t) => { let showT = -1;
      lines.forEach((k, i) => { const a = P[k].start, b = bubbles[i]; const on = t >= a + .15; b.style.display = on ? "" : "none"; b.style.transform = `scale(${.6 + .4 * ob((t - a - .15) / .3)})`; b.style.transformOrigin = "left top"; if (!on && t >= a - .6) showT = i; });
      typing.style.display = showT >= 0 ? "" : "none"; if (showT >= 0) typing.style.top = (280 + showT * 330) + "px";
      dots.forEach((d, i) => d.style.transform = `translateY(${Math.sin(t * 10 - i) * 6}px)`); return lay; };
  } else if (SC.middle === "list") {
    const lay = layer(); el(`position:absolute;left:0;top:0;width:720px;height:1280px;background:${L.paper || "#fff"}`, "", lay);
    photoBox(lay, "left:0;top:0;width:720px;height:1280px;opacity:.12", 1);
    const head = { x: "Sound familiar?", v: "What you want", n: "Why people choose us" }[mark];
    if (D.latin) el(`position:absolute;left:60px;top:260px;width:600px;font-family:${HEAD};text-transform:${CAPS};font-size:64px;color:${L.ink};line-height:1.1`, esc(head), lay);
    const rows = lines.map((k, i) => { const r = el(`position:absolute;left:50px;top:${430 + i * 250}px;width:620px;height:210px;border-radius:26px;background:#fff;box-shadow:0 14px 34px rgba(0,0,0,.12);display:flex;align-items:center;gap:22px;padding:0 28px;color:#111`, "", lay);
      const ic = el(`width:84px;height:84px;border-radius:50%;flex:none;display:flex;align-items:center;justify-content:center;font-family:P,HD,sans-serif;font-weight:700;font-size:34px;color:#fff;background:${mark === "x" ? "#E5484D" : L.a}`,
        mark === "x" ? `<svg width="34" height="34" viewBox="0 0 24 24"><path d="M6 6l12 12M18 6L6 18" stroke="#fff" stroke-width="3.4" stroke-linecap="round"/></svg>` : mark === "n" ? String(i + 1) : `<svg width="36" height="36" viewBox="0 0 24 24"><path d="M5 12.5l4.5 4.5L19 7.5" stroke="#fff" stroke-width="3.4" fill="none" stroke-linecap="round"/></svg>`, r);
      const s = el("flex:1;height:180px;display:flex;align-items:center;font-family:P,HD,sans-serif;font-weight:700;line-height:1.2", "", r); s.textContent = P[k].text; tie.push(() => fit(s, 54, 26)); return [r, ic]; });
    M = (lt, dur, t) => { rows.forEach(([r, ic], i) => { const a = P[lines[i]].start; r.style.opacity = cl((t - a) / .25); r.style.transform = `translateX(${(1 - io((t - a) / .4)) * 80}px)`; ic.style.transform = `scale(${ob((t - a - .35) / .3)})`; }); return lay; };
  } else if (SC.middle === "think") {
    const lay = layer(); const ph = photoBox(lay, "left:0;top:0;width:720px;height:1280px;filter:brightness(.6)", 1);
    const clouds = lines.map((k, i) => { const c = el(`position:absolute;left:${i ? 150 : 60}px;top:${i ? 640 : 300}px;width:510px;min-height:190px;padding:34px 40px;border-radius:120px;background:#fff;color:#111;box-shadow:0 20px 50px rgba(0,0,0,.35);display:flex;align-items:center;justify-content:center;text-align:center`, "", lay);
      const s = el("width:100%;height:140px;display:flex;align-items:center;justify-content:center;font-family:P,HD,sans-serif;font-weight:700;line-height:1.2", "", c); s.textContent = P[k].text; tie.push(() => fit(s, 54, 26));
      [[i ? 110 : 420, i ? 870 : 520, 46], [i ? 80 : 470, i ? 940 : 590, 28], [i ? 60 : 500, i ? 990 : 640, 16]].forEach(([x, y, r]) => el(`position:absolute;left:${x}px;top:${y}px;width:${r}px;height:${r}px;border-radius:50%;background:#fff`, "", c.parentNode === lay ? lay : lay).dataset.of = i);
      return c; });
    const puffs = [...lay.querySelectorAll("[data-of]")];
    M = (lt, dur, t) => { ph.style.transform = `scale(${1.08 + lt * .02})`;
      clouds.forEach((c, i) => { const a = P[lines[i]].start; c.style.transform = `scale(${ob((t - a) / .4)})`; });
      puffs.forEach(p => { const i = +p.dataset.of, a = P[lines[i]] ? P[lines[i]].start : 99; p.style.opacity = cl((t - a + .3) / .2); }); return lay; };
  } else if (SC.middle === "split") {
    const lay = layer(); const top = photoBox(lay, "left:0;top:0;width:720px;height:640px;filter:grayscale(1) brightness(.75)", 1);
    const bot = photoBox(lay, "left:0;top:640px;width:720px;height:640px;filter:saturate(1.3)", 2);
    el(`position:absolute;left:0;top:632px;width:720px;height:16px;background:${L.b}`, "", lay);
    const lab = (y, w, c) => el(`position:absolute;left:40px;top:${y}px;padding:10px 26px;border-radius:12px;background:${c};color:#fff;font-family:${HEAD};text-transform:${CAPS};font-size:40px`, w, lay);
    const b1 = D.latin ? lab(60, mark === "x" ? "Before" : "1", "#444") : null, b2 = D.latin ? lab(700, mark === "x" ? "After" : "2", L.a) : null;
    const cap = (y) => { const d = el(`position:absolute;left:40px;top:${y}px;width:640px;height:200px;display:flex;align-items:flex-end;font-family:P,HD,sans-serif;font-weight:700;color:#fff;line-height:1.15;text-shadow:0 4px 14px rgba(0,0,0,.8)`, "", lay); return d; };
    const c1 = cap(400), c2 = cap(1040); c1.textContent = txt(lines[0]); c2.textContent = txt(lines[1] || lines[0]); tie.push(() => { fit(c1, 52, 26); fit(c2, 52, 26); });
    M = (lt, dur, t) => { const a2 = lines[1] ? P[lines[1]].start : 99; bot.style.clipPath = `inset(0 ${(1 - io((t - a2 + .1) / .45)) * 100}% 0 0)`; c2.style.opacity = cl((t - a2) / .3); if (b2) b2.style.opacity = cl((t - a2) / .3); top.style.transform = `scale(${1.05 + (t % 10) * .005})`; return lay; };
  }

  // ---------------- offer ----------------
  let F = null;
  const big = D.badge || txt("offer"), small = D.badge ? D.badgeSub || "" : "";
  if (SC.offer === "tag") {
    const lay = layer(); photoBox(lay, "left:0;top:0;width:720px;height:1280px;filter:brightness(.4)", 2);
    const sw = el("position:absolute;left:360px;top:0;width:0;height:0", "", lay);
    el(`position:absolute;left:-2px;top:0;width:4px;height:330px;background:${L.b}`, "", sw);
    const tag = el(`position:absolute;left:-230px;top:320px;width:460px;height:560px;background:${L.b};clip-path:polygon(50% 0,100% 18%,100% 100%,0 100%,0 18%);display:flex;flex-direction:column;align-items:center;justify-content:center;padding:150px 40px 40px;color:${L.ink}`, "", sw);
    el(`position:absolute;left:205px;top:70px;width:50px;height:50px;border-radius:50%;background:rgba(0,0,0,.35)`, "", tag);
    const b = el(`width:380px;height:240px;display:flex;align-items:center;justify-content:center;text-align:center;font-family:${HEAD};text-transform:${CAPS};line-height:1`, "", tag); b.textContent = big; tie.push(() => fit(b, D.badge ? 150 : 64, 30));
    if (small) el(`margin-top:12px;font-family:P,HD,sans-serif;font-weight:700;font-size:32px;text-align:center`, esc(small), tag);
    sw.style.transformOrigin = "0 0";
    F = (lt) => { const s = lt - .1; sw.style.transform = `translateY(${(1 - ob(s / .45)) * -900}px) rotate(${Math.sin(s * 5) * 14 * Math.exp(-s * 1.6)}deg)`; return lay; };
  } else if (SC.offer === "coupon") {
    const lay = layer(); el(`position:absolute;left:0;top:0;width:720px;height:1280px;background:${L.a}`, "", lay);
    el("position:absolute;left:0;top:0;width:720px;height:1280px;background:repeating-linear-gradient(-30deg,rgba(255,255,255,.08) 0 40px,transparent 40px 80px)", "", lay);
    const cp = el(`position:absolute;left:50px;top:400px;width:620px;height:380px;background:#fff;border-radius:26px;display:flex;color:${L.ink};box-shadow:0 30px 60px rgba(0,0,0,.35)`, "", lay);
    const stub = el(`width:140px;border-right:5px dashed ${L.a};display:flex;align-items:center;justify-content:center;font-family:${HEAD};font-size:44px;letter-spacing:4px;writing-mode:vertical-rl;transform:rotate(180deg);color:${L.a}`, D.latin ? "OFFER" : "", cp);
    const main = el("flex:1;display:flex;flex-direction:column;align-items:center;justify-content:center;padding:20px 30px;text-align:center", "", cp);
    const b = el(`width:420px;height:220px;display:flex;align-items:center;justify-content:center;font-family:${HEAD};text-transform:${CAPS};line-height:1;color:${L.a}`, "", main); b.textContent = big; tie.push(() => fit(b, D.badge ? 140 : 60, 28));
    if (small) el(`font-family:P,HD,sans-serif;font-weight:700;font-size:32px`, esc(small), main);
    [[-24], [596]].forEach(([x]) => el(`position:absolute;left:${x + 130}px;top:-24px;width:48px;height:48px;border-radius:50%;background:${L.a}`, "", cp));
    const sc = el(`position:absolute;left:150px;top:350px;font-size:60px;color:#fff`, "✂", lay);
    F = (lt) => { cp.style.transform = `translateY(${(1 - ob(lt / .45)) * 900}px) rotate(${(1 - io(lt / .6)) * -8}deg)`; sc.style.transform = `translateY(${io((lt - .7) / 1) * 420}px) rotate(90deg)`; sc.style.opacity = cl((lt - .6) / .2) * (1 - cl((lt - 1.7) / .2)); return lay; };
  } else if (SC.offer === "stamp") {
    const lay = layer(); el(`position:absolute;left:0;top:0;width:720px;height:1280px;background:${L.paper || "#fff"}`, "", lay);
    photoBox(lay, "left:60px;top:160px;width:600px;height:420px;border-radius:24px", 2);
    const st = el(`position:absolute;left:110px;top:560px;width:500px;height:360px;border:12px solid ${L.a};border-radius:30px;display:flex;flex-direction:column;align-items:center;justify-content:center;color:${L.a};background:rgba(255,255,255,.85);text-align:center;padding:20px`, "", lay);
    const b = el(`width:440px;height:220px;display:flex;align-items:center;justify-content:center;font-family:${HEAD};text-transform:${CAPS};line-height:1`, "", st); b.textContent = big; tie.push(() => fit(b, D.badge ? 140 : 60, 28));
    if (small) el(`font-family:P,HD,sans-serif;font-weight:700;font-size:30px;letter-spacing:3px;text-transform:${CAPS}`, esc(small), st);
    F = (lt) => { const s = lt - .35; st.style.opacity = cl(s / .04); st.style.transform = `rotate(-9deg) scale(${s < 0 ? 2.4 : 1 + Math.max(0, 1 - s / .14) * 1.4})`; lay.style.transform = s > 0 && s < .25 ? `translate(${Math.sin(s * 90) * 8}px,${Math.cos(s * 80) * 6}px)` : ""; return lay; };
  }

  // ---------------- end ----------------
  let E = null;
  if (SC.end === "ribbon") {
    const lay = layer(); el(`position:absolute;left:0;top:0;width:720px;height:1280px;background:radial-gradient(circle at 50% 30%,${L.a},${L.ink} 85%)`, "", lay);
    const ph = photoBox(lay, `left:160px;top:120px;width:400px;height:400px;border-radius:50%;border:12px solid ${L.b};box-shadow:0 24px 60px rgba(0,0,0,.45)`, 0);
    const rb = el(`position:absolute;left:30px;top:520px;width:660px;height:150px;background:${L.b};clip-path:polygon(0 0,100% 0,94% 50%,100% 100%,0 100%,6% 50%);display:flex;align-items:center;justify-content:center;padding:0 80px`, "", lay);
    const nm = el(`width:100%;height:120px;display:flex;align-items:center;justify-content:center;text-align:center;font-family:${HEAD};text-transform:${CAPS};color:${L.ink};line-height:1`, "", rb); nm.textContent = D.name || ""; tie.push(() => fit(nm, 76, 30));
    const ct = el(`position:absolute;left:60px;top:720px;width:600px;height:110px;display:flex;align-items:center;justify-content:center;text-align:center;font-family:P,HD,sans-serif;font-weight:700;color:#fff;line-height:1.2`, "", lay); ct.textContent = txt("cta"); tie.push(() => fit(ct, 42, 24));
    const wa = el(`position:absolute;left:0;width:720px;top:880px;text-align:center`, `<div style="display:inline-flex;align-items:center;gap:14px;padding:22px 42px;border-radius:99px;background:#25D366;color:#06301a;font-family:P,HD,sans-serif;font-size:34px;font-weight:700">${WA}<span>${esc(D.phone ? "WhatsApp " + D.phone : "WhatsApp")}</span></div>`, lay);
    if (D.mark) el(`position:absolute;left:0;width:720px;bottom:30px;text-align:center;font-family:P,HD,sans-serif;font-size:20px;color:rgba(255,255,255,.6)`, "Made with Jingle", lay);
    E = (lt, dur, t) => { ph.style.transform = `scale(${ob(lt / .5)}) rotate(${Math.sin(t * 1.5) * 3}deg)`; rb.style.transform = `scaleX(${io((lt - .25) / .4)})`; ct.style.opacity = cl((lt - .5) / .4); wa.firstChild.style.transform = `scale(${cl((lt - .7) / .3) * (1 + .05 * Math.sin(t * 6))})`; return lay; };
  }

  // ---------------- run with the style: after the style draws a frame, the chosen designs draw over it ----------------
  let sized = false;
  const own = window.R;
  window.R = function (t) {
    own(t);
    if (!sized) { tie.forEach(f => f()); sized = true; }
    const S = seg(t), k = S.k, lt = t - S.a, dur = S.b - S.a;
    const runs = [[O, "hook"], [M, "pain"], [F, "offer"], [E, "cta"]];
    for (const [f, key] of runs) { if (!f) continue; const lay = f(k === key ? lt : 0, dur, t);
      if (k === key) fade(lay, lt, dur, key === "cta" ? .3 : .18); else { lay.style.display = "none"; } }
  };
})();
