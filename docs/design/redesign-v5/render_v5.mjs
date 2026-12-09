// Why:  a screen is only usable by a child if it is usable in the browser — text that is cut off, a
//       14px tap target or a font that never loaded cannot be seen in the source. This measures them.
// What: opens every mockup at 360x760 in headless Chrome (taste-skill's own CDP driver), saves a 2x PNG
//       to shots/, and writes shots/measure.json with what check_v5.py tests.
// Result: one JSON record per screen; the PNGs the document shows.
// Changelog: 2026-10-31 — Created.
// Input: argv[2] = path to taste-skill's scripts/lib/cdp.mjs; the mockups/ folder beside this file.
// Output: shots/<slug>.png and shots/measure.json.
import { readdirSync, writeFileSync, mkdirSync } from 'node:fs';
import { join, dirname } from 'node:path';
import { fileURLToPath, pathToFileURL } from 'node:url';

const here = dirname(fileURLToPath(import.meta.url));
const { Browser } = await import(pathToFileURL(process.argv[2]).href);
const mockups = join(here, 'mockups'), shots = join(here, 'shots');
mkdirSync(shots, { recursive: true });

// runs inside the page: every measurement check_v5.py needs, nothing it does not
const MEASURE = () => {
  const lum = (c) => { const m = c.match(/[\d.]+/g).map(Number); const f = (v) => { v /= 255; return v <= .03928 ? v / 12.92 : ((v + .055) / 1.055) ** 2.4; };
    return .2126 * f(m[0]) + .7152 * f(m[1]) + .0722 * f(m[2]); };
  const bgOf = (el) => { for (let e = el; e; e = e.parentElement) { const b = getComputedStyle(e).backgroundColor; const a = b.match(/[\d.]+/g);
    if (a && (a.length < 4 || +a[3] > .5)) return b; } return 'rgb(255,255,255)'; };
  const body = document.querySelector('.body');
  const texts = [...document.querySelectorAll('.phone *')].filter((e) => [...e.childNodes].some((n) => n.nodeType === 3 && n.textContent.trim()));
  const sizes = texts.map((e) => ({ t: e.textContent.trim().slice(0, 40), px: parseFloat(getComputedStyle(e).fontSize), el: e }));
  const minText = sizes.reduce((a, b) => (b.px < a.px ? b : a), { px: 99 });
  const biggest = sizes.reduce((a, b) => (b.px > a.px ? b : a), { px: 0 });
  const lowContrast = texts.map((e) => { const s = getComputedStyle(e); const L1 = lum(s.color), L2 = lum(bgOf(e));
    const r = (Math.max(L1, L2) + .05) / (Math.min(L1, L2) + .05); return { t: e.textContent.trim().slice(0, 30), r: +r.toFixed(2) }; })
    .filter((x) => x.r < 4.5);
  const targets = [...document.querySelectorAll('button, a, .key, .chip, .sw')].map((e) => { const r = e.getBoundingClientRect();
    return { t: (e.textContent.trim() || e.getAttribute('aria-label') || e.className).slice(0, 30), w: Math.round(r.width), h: Math.round(r.height) }; })
    .filter((x) => x.h < 44 || x.w < 44);
  return {
    font: document.fonts.check('16px Roboto') && [...document.fonts].some((f) => f.family.includes('Roboto') && f.status === 'loaded'),
    h1: document.querySelectorAll('h1').length,
    filled: document.querySelectorAll('.btn.go, .btn.danger').length,
    overflow: body.scrollHeight - body.clientHeight,
    minText: { px: minText.px, t: minText.t },
    biggest: { px: biggest.px, t: biggest.t, inAnswer: !!(biggest.el && biggest.el.closest('.answer .big, h1')) },
    lowContrast, smallTargets: targets,
  };
};

const browser = await Browser.launch({ width: 360, height: 760 });
const out = {};
try {
  for (const f of readdirSync(mockups).filter((n) => n.endsWith('.html')).sort()) {
    const slug = f.replace(/\.html$/, '');
    const page = await browser.newPage({ width: 360, height: 760, dsf: 2 });
    await page.goto(pathToFileURL(join(mockups, f)).href, { settleMs: 400 });
    await page.eval('document.fonts.ready.then(() => true)');
    out[slug] = await page.eval(MEASURE);
    await page.screenshot({ path: join(shots, `${slug}.png`), format: 'png' });
    await page.close();
  }
} finally { await browser.close(); }
writeFileSync(join(shots, 'measure.json'), JSON.stringify(out, null, 1));
console.log(`measured ${Object.keys(out).length} screens`);
