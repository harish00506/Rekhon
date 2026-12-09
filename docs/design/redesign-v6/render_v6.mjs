// Why:  a mobile screen is only right if it is right in a browser at phone widths: text cut off, a
//       small tap target or a font that never loaded cannot be seen in the source. This measures them.
// What: opens every mockup at 360x760 and 390x844 in headless Chrome (taste-skill's CDP driver), saves
//       2x PNGs (shots/<slug>.png at 360, shots/390/<slug>.png at 390) and writes shots/measure.json.
// Result: one record per screen per width; the PNGs the document shows.
// Changelog: 2026-10-31 — Created from render_v5.mjs: two widths, axis text measured on its own.
// Input: argv[2] = path to taste-skill's scripts/lib/cdp.mjs; the mockups/ folder beside this file.
// Output: shots/*.png, shots/390/*.png, shots/measure.json ({"360": {slug: m}, "390": {slug: m}}).
import { readdirSync, writeFileSync, mkdirSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const { Browser } = await import(pathToFileURL(process.argv[2]).href);
const mockups = join(here, 'mockups'), shots = join(here, 'shots');
const SIZES = [{ w: 360, h: 760, dir: shots }, { w: 390, h: 844, dir: join(shots, '390') }];
SIZES.forEach((s) => mkdirSync(s.dir, { recursive: true }));

// runs inside the page: every measurement check_v6.py needs, nothing it does not
const MEASURE = () => {
  const lum = (c) => { const m = c.match(/[\d.]+/g).map(Number); const f = (v) => { v /= 255; return v <= .03928 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; };
    return .2126 * f(m[0]) + .7152 * f(m[1]) + .0722 * f(m[2]); };
  const bgOf = (el) => { for (let e = el; e; e = e.parentElement) { const b = getComputedStyle(e).backgroundColor; const a = b.match(/[\d.]+/g);
    if (a && (a.length < 4 || +a[3] > .5)) return b; } return 'rgb(255,255,255)'; };
  const body = document.querySelector('.body');
  const texts = [...document.querySelectorAll('.phone *')].filter((e) => [...e.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim()));
  const sizes = texts.map((e) => ({ t: e.textContent.trim().slice(0, 40), px: parseFloat(getComputedStyle(e).fontSize), el: e,
    axis: !!e.closest('.axis, .fc') }));
  const smallest = (list) => list.reduce((a, b) => (b.px < a.px ? b : a), { px: 99, t: '' });
  const minText = smallest(sizes.filter((s) => !s.axis)), minAxis = smallest(sizes.filter((s) => s.axis));
  const biggest = sizes.reduce((a, b) => (b.px > a.px ? b : a), { px: 0 });
  const lowContrast = texts.map((e) => { const s = getComputedStyle(e); const L1 = lum(s.color), L2 = lum(bgOf(e));
    const r = (Math.max(L1, L2) + .05) / (Math.min(L1, L2) + .05); return { t: e.textContent.trim().slice(0, 30), r: +r.toFixed(2) }; })
    .filter((x) => x.r < 4.5);
  const targets = [...document.querySelectorAll('button, a, .key, .chip, .sw, .radio')].map((e) => { const r = e.getBoundingClientRect();
    return { t: (e.textContent.trim() || e.getAttribute('aria-label') || e.className).slice(0, 30), w: Math.round(r.width), h: Math.round(r.height) }; })
    .filter((x) => x.h < 44 || x.w < 44);
  const wide = [...document.querySelectorAll('.phone *')].filter((e) => e.getBoundingClientRect().right > innerWidth + 0.5)
    .map((e) => e.className || e.tagName).slice(0, 5);
  return {
    font: [...document.fonts].some((f) => f.family.includes('Roboto') && f.status === 'loaded'),
    h1: document.querySelectorAll('h1').length,
    tabs: document.querySelectorAll('nav.tabs .tab').length,
    filled: document.querySelectorAll('.btn.go, .btn.danger').length,
    overflow: body.scrollHeight - body.clientHeight,
    wide,
    texts: texts.length,
    minText: { px: minText.px, t: minText.t }, minAxis: { px: minAxis.px, t: minAxis.t },
    biggest: { px: biggest.px, t: biggest.t, inAnswer: !!(biggest.el && biggest.el.closest('.answer .big, h1')) },
    lowContrast, smallTargets: targets,
  };
};

const out = {};
for (const size of SIZES) {
  const browser = await Browser.launch({ width: size.w, height: size.h });
  out[size.w] = {};
  try {
    for (const f of readdirSync(mockups).filter((n) => n.endsWith('.html')).sort()) {
      const slug = f.replace(/\.html$/, '');
      const page = await browser.newPage({ width: size.w, height: size.h, dsf: 2 });
      await page.goto(pathToFileURL(join(mockups, f)).href, { settleMs: 300 });
      await page.eval('document.fonts.ready.then(() => true)');
      out[size.w][slug] = await page.eval(MEASURE);
      await page.screenshot({ path: join(size.dir, `${slug}.png`), format: 'png' });
      await page.close();
    }
  } finally { await browser.close(); }
}
writeFileSync(join(shots, 'measure.json'), JSON.stringify(out, null, 1));
console.log(`measured ${Object.keys(out[360]).length} screens at ${SIZES.map((s) => s.w).join(' and ')}px`);
