#!/usr/bin/env python3
"""Build `v4-prototype.html` — the v4 flow you can actually walk, in one file.

Why:  `v4-flow.html` argues the flow on paper; a reader still cannot tell whether three taps feels
      like three taps. The 34 mockups already exist as real markup, so the honest way to test the
      navigation is to wire them together and walk it — per-tab stacks, a back button, the tab bar,
      the quick-action sheet, the lot. It is also the fastest way to find a route that reads fine
      in a table and feels wrong in the hand.
What: every light mockup's `.phone` block inlined into one document with the shared stylesheet, a
      router with one stack per tab, hotspots bound from the same edge list the flow document
      draws its map from, and an inspector naming every way in and out of the screen you are on.
Result: `docs/design/redesign-v4/v4-prototype.html` — one self-contained file, no server, no
      network. Open it in a browser.
Changelog: 2026-10-17 — Created.

**The edges come from `build_v4_flow.py`**, so the prototype cannot offer a route the document
does not list, and a route marked *proposed* there is dashed here and labelled as not drawn. What
this file adds is `HOOKS`: which element on the screen carries each edge, since a table cannot say
that. An edge with no hook is still reachable — from the inspector, which is the honest place for
a route the design has not drawn yet.

Input:  the mockups beside this script. Output: the HTML; prints what it wired. Exit 1 if a hook
        names an edge that does not exist.

    python3 docs/design/redesign-v4/build_v4_prototype.py
"""

from __future__ import annotations

import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_v4_flow import EDGES, JOURNEYS, SCREENS, TABS  # noqa: E402

DIR = Path(__file__).resolve().parent
OUT = DIR / "v4-prototype.html"

TITLE_TO_KEY = {title: key for key, (title, _) in SCREENS.items()}

# The glyphs the mockups use in their top bar, and what each one is.
TOOLS = {"&#9906;": "search", "&#9873;": "alerts", "&#9881;": "settings",
         "&#8942;": "more", "&#9783;": "view"}

# Which element on the source screen carries each edge. `tap` narrows it when two edges share a
# source and a target — onboarding reaches Home two ways, and they are different buttons.
# kind: row (a list row), tile (a sheet's action), hdr (a list header's action), chip (a
# segment or filter), stick (a bottom button), tool (an icon or word in the top bar),
# keypad, text (anything else).
# An edge with no entry here has no drawn element to hang on; the inspector carries it instead.
HOOKS = [
 ("lock", "home", None, "keypad", ""),
 ("onboarding", "home", "Start", "stick", "Start"),
 ("onboarding", "home", "Sample data", "stick", "Sample data"),
 ("home", "search", None, "tool", "search"),
 ("home", "alerts", None, "tool", "alerts"),
 ("home", "settings", None, "tool", "settings"),
 ("home", "watchlist", None, "hdr", "Edit"),
 ("home", "account", None, "row", "ICICI card"),
 ("home", "budgets", None, "row", "Dining out"),
 ("home", "emergency", None, "row", "Emergency fund"),
 ("home", "holdings", None, "row", "Index SIP"),
 ("accounts", "search", None, "tool", "search"),
 ("reports", "search", None, "tool", "search"),
 ("accounts", "account", None, "row", "ICICI card"),
 ("accounts", "holdings", None, "row", "Zerodha"),
 ("accounts", "txns", None, "tool", "more"),
 ("accounts", "performance", None, "chip", "Investments"),
 ("accounts", "vehicles", None, "chip", "Assets"),
 ("account", "accountEditor", None, "stick", "Edit"),
 ("account", "txns", None, "row", "Third Wave Coffee"),
 ("txns", "categories", None, "tool", "view"),
 ("performance", "holdings", None, "row", "Parag Parikh"),
 ("performance", "allocation", None, "row", "Sovereign Gold"),
 ("budgets", "goals", None, "chip", "Goals"),
 ("budgets", "emergency", None, "chip", "Emergency"),
 ("budgets", "order", None, "chip", "Order"),
 ("budgets", "simulators", None, "chip", "Simulators"),
 ("goals", "goalDetail", None, "row", "Kerala trip"),
 ("order", "accounts", None, "row", "High-interest debt"),
 ("order", "emergency", None, "row", "Finish the emergency fund"),
 ("order", "goals", None, "row", "taxable"),
 ("reports", "analysis", None, "row", "Need / want / invest"),
 ("settings", "alerts", None, "row", "Alerts"),
 ("settings", "consents", None, "row", "What this app may use"),
 ("settings", "erase", None, "row", "Erase everything"),
 ("alerts", "settings", None, "tool", "Settings"),
 ("alerts", "sms", None, "row", "bank alerts read"),
 ("alerts", "account", None, "row", "ICICI card due"),
 ("add", "receipt", None, "tool", "Scan"),
 ("add", "home", None, "stick", "Save"),
 ("sms", "txns", None, "row", "Confirm"),
 ("analysis", "txns", None, "row", "Dining out"),
 ("quickactions", "add", None, "tile", "Add an expense"),
 ("quickactions", "receipt", None, "tile", "Scan a receipt"),
 ("quickactions", "sms", None, "tile", "Confirm bank alerts"),
 ("quickactions", "advisor", None, "tile", "Can I afford"),
 ("quickactions", "goals", None, "tile", "Add a goal"),
 ("quickactions", "vehicles", None, "tile", "Log a reading"),
 ("sms", "consents", None, "tool", "Settings"),
 ("search", "txns", None, "row", "See all 14"),
 ("search", "budgets", None, "row", "Dining out"),
 ("search", "help", None, "row", "read my bank messages"),
 ("search", "categories", None, "row", "Merchant rule"),
]

# An overflow icon stands for a menu, and a menu is where two of v4's unanswered routes belong.
MENUS = {"accounts": {"more": [("txns", "Transactions"), ("accountEditor", "Add account")]}}

# Routes the design states and never drew an element for. The prototype adds one, dashed and
# labelled, rather than leaving the route reachable only from the panel beside the phone — a flow
# you cannot walk is not a flow. Each entry says where the element goes and what it reads.
# kind: tool (into the top bar), chip (onto a segment strip), listrow (appended to a list).
PROPOSALS = [
 ("budgets", "search", "tool", "", "\u29ba", "search is drawn on three tabs of five"),
 ("settings", "search", "tool", "", "\u29ba", "search is drawn on three tabs of five"),
 ("budgets", "advisor", "chip", "", "Afford", "a sixth segment, so the advisor has a home"),
 ("settings", "help", "listrow", "Erase everything", "How this works",
  "the promises, and how to check each one"),
 ("search", "ask", "listrow", "help", "Ask this instead",
  "the one route that would give the assistant a way in"),
 ("performance", "opportunity", "listrow", "Sovereign Gold",
  "Nifty BeES \u00b7 not held", "scored for today \u2014 a holding you do not own yet"),
 ("advisor", "ask", "listrow", "Debt, cash flow, upcoming claims", "Ask about this",
  "the same verdict in words, carrying the checks it used"),
 ("consents", "alerts", "listrow", "Crash reports", "See what you would stop receiving",
  "the inbox is where a consent's consequence is visible before you mute it"),
]

TAB_ROOT = {tab: root for tab, root, _q, _inside in TABS}

# Which tab a screen belongs to, so the bar can stay honest about where you are.
TAB_OF: dict[str, str] = {}
for _tab, _root, _q, _inside in TABS:
    TAB_OF[_root] = _tab
    for _k in _inside:
        TAB_OF[_k] = _tab


def sources(frm: str) -> list[str]:
    """Which screen an edge actually leaves from.

    Why:    the flow table names some sources by tab — "Plan", because the segment strip belongs
            to the tab rather than to one screen. A prototype has to bind a click to a real
            element, so a tab name resolves to the screen that tab opens on.
    Result: the screen keys. Input: [frm] — an edge's source. Output: a list, empty for the two
            sources that are not screens at all (opening the app, and the + button).
    """
    if frm in TAB_ROOT:
        return [TAB_ROOT[frm]]
    if frm in TITLE_TO_KEY:
        return [TITLE_TO_KEY[frm]]
    return []


def phone_markup(key: str) -> str:
    """Pull one mockup's phone out of its file and make its top bar bindable.

    Why:    the mockups put every top-bar icon in one span, which is fine on paper and useless
            when each icon has to be a different route. Splitting them is the only change this
            script makes to the markup — everything else is the mockup as it was drawn.
    Result: the `.phone` block as HTML. Input: [key] — the mockup's basename. Output: a string.
    """
    source = (DIR / "mockups" / f"{key}.html").read_text(encoding="utf-8")
    start = source.index('<div class="phone">')
    end = source.rindex("</div>") + len("</div>")
    markup = source[start:end]

    def split_tools(match: re.Match[str]) -> str:
        inner = match.group(1)
        parts = [p.strip() for p in inner.split("&nbsp;") if p.strip()]
        spans = []
        for part in parts:
            name = TOOLS.get(part, re.sub(r"<[^>]+>", "", part).split("&middot;")[0].strip())
            spans.append(f'<span class="tool" data-tool="{html.escape(name)}">{part}</span>')
        return '<span class="tools">' + "".join(spans) + "</span>"

    return re.sub(r'<span class="tools">(.*?)</span>', split_tools, markup, flags=re.S)


def hooks_for(key: str) -> list[dict]:
    """Every outgoing edge of [key], with the element that carries it where one exists.

    Why:    the inspector lists the ways out whether or not the design drew them, and the router
            needs a target for each. An edge with no hook is still a route — it is just one you
            can only take from the panel, which is exactly what "proposed" means.
    Result: a list of dicts for the page's JS. Input: [key] — the screen. Output: the list.
    """
    out = []
    for frm, tap, to, drawn in EDGES:
        if key not in sources(frm) or to not in TITLE_TO_KEY:
            continue
        target = TITLE_TO_KEY[to]
        plain = re.sub(r"<[^>]+>", "", tap)
        hook = next(
            (h for h in HOOKS
             if h[0] == key and h[1] == target and (h[2] is None or h[2] in plain)),
            None,
        )
        out.append({"to": target, "tap": plain, "drawn": drawn,
                    "kind": hook[3] if hook else "", "text": hook[4] if hook else ""})
    return out


def check() -> list[str]:
    """Result: every hook that names an edge the flow document does not have — a build failure."""
    edges = {(s, TITLE_TO_KEY.get(t)) for f, _tap, t, _d in EDGES for s in sources(f)}
    return [f"{h[0]} -> {h[1]}" for h in HOOKS if (h[0], h[1]) not in edges]


PAGE_CSS = """
:root { color-scheme: light; }
body { margin: 0; font-family: "DejaVu Sans", Helvetica, Arial, sans-serif; background: #eef1f0;
  color: #15201d; }
header { display: flex; align-items: center; gap: 14px; padding: 10px 16px; background: #00494e;
  color: #e8f1ef; flex-wrap: wrap; }
header h1 { font-size: 15px; margin: 0; font-weight: 600; }
header .sub { font-size: 12px; opacity: .78; }
header .spacer { flex: 1; }
header button, header select { font: inherit; font-size: 12px; padding: 4px 9px; border-radius: 5px;
  border: 1px solid #4b7c7c; background: #0d5a5e; color: #e8f1ef; cursor: pointer; }
header button:hover { background: #126a6e; }
header button[disabled] { opacity: .4; cursor: default; }
main { display: grid; grid-template-columns: 210px 1fr 320px; gap: 16px; padding: 16px;
  align-items: start; }
.panel { background: #fff; border: 1px solid #d3e0dd; border-radius: 9px; padding: 11px 13px; }
.panel h2 { font-size: 11px; letter-spacing: .5px; text-transform: uppercase; color: #4e6160;
  margin: 0 0 7px; }
.panel h3 { font-size: 11px; margin: 11px 0 4px; color: #00494e; }
.rail div { font-size: 12px; padding: 3px 5px; border-radius: 4px; cursor: pointer; color: #26403c; }
.rail div:hover { background: #eef3f2; }
.rail div.on { background: #00696e; color: #fff; }
.stage { display: flex; justify-content: center; }
.frame { background: #fff; border: 1px solid #c8d8d4; border-radius: 22px; padding: 9px;
  box-shadow: 0 6px 22px rgba(0,0,0,.09); position: relative; }
.screen { display: none; }
.screen.on { display: block; }
.hot { cursor: pointer; outline: 1.5px solid transparent; border-radius: 5px; }
.hot:hover { outline-color: #00696e; background: rgba(0,105,110,.07); }
.hot.prop:hover { outline-style: dashed; outline-color: #8a5000; background: rgba(138,80,0,.07); }
body.show-hot .hot { outline-color: rgba(0,105,110,.5); }
body.show-hot .hot.prop { outline-color: rgba(138,80,0,.55); outline-style: dashed; }
.plus { position: absolute; right: 20px; bottom: 74px; width: 46px; height: 46px; border-radius: 50%;
  background: #00696e; color: #fff; font-size: 25px; line-height: 44px; text-align: center;
  cursor: pointer; border: 2px dashed #8a5000; user-select: none; }
/* A sixth segment does not fit the strip v4 drew for five, so the strip wraps here. The
   alternative — a chip you can only reach by scrolling — is a route nobody would find. */
.chips { flex-wrap: wrap; row-gap: 5px; }
.menu { display: none; position: absolute; right: 10px; top: 34px; z-index: 5; background: #fff;
  border: 1px dashed #d9b47e; border-radius: 7px; box-shadow: 0 5px 16px rgba(0,0,0,.14);
  min-width: 132px; overflow: hidden; }
.menu.open { display: block; }
.menu div { font-size: 12px; padding: 7px 11px; cursor: pointer; color: #26403c; }
.menu div:hover { background: #fdf7ef; }
.nav-top { position: relative; }
.r.added .vals .mut, .tool.added { color: #8a5000; }
header .seg { font-size: 12px; opacity: .85; display: flex; align-items: center; gap: 6px; }
header .seg button { padding: 3px 8px; }
header .seg button.on { background: #e8f1ef; color: #00494e; border-color: #e8f1ef; }
.ways div { font-size: 12px; padding: 5px 7px; border: 1px solid #d3e0dd; border-radius: 6px;
  margin-bottom: 5px; cursor: pointer; line-height: 1.35; }
.ways div:hover { border-color: #00696e; background: #f3f7f6; }
.ways div.prop { border-style: dashed; border-color: #d9b47e; background: #fdf7ef; }
.ways b { color: #00494e; }
.ways .tap { color: #4e6160; }
.ins { font-size: 12px; color: #4e6160; line-height: 1.4; }
.crumbs { font-size: 11px; color: #4e6160; word-spacing: 2px; }
.tag { font-size: 9.5px; padding: 0 4px; border-radius: 3px; margin-left: 4px; white-space: nowrap; }
.tag.d { background: #e7efed; color: #00494e; }
.tag.p { background: #fbeedd; color: #8a5000; }
.note { font-size: 11px; color: #4e6160; margin-top: 9px; line-height: 1.45; }
.jrn { font-size: 12px; }
.jrn .step { padding: 3px 0; color: #4e6160; }
.jrn .step.now { color: #00494e; font-weight: 600; }
"""

PAGE_JS = """
const S = SCREENS_DATA, H = HOOKS_DATA, J = JOURNEYS_DATA, TABOF = TAB_OF_DATA,
      ROOTS = TAB_ROOTS_DATA, MENUS = MENUS_DATA, PROPOSALS = PROPOSALS_DATA;
let stacks = {}, tab = null, pre = null, journey = null, jstep = 0;

function el(key) { return document.getElementById('s-' + key); }

// The six routes v4 states and never drew. Adding the element is the only way the flow can be
// walked; dashing and labelling it is how the prototype stays honest about who drew it.
function addProposals() {
  for (const [key, to, kind, near, label, note] of PROPOSALS) {
    const root = el(key); if (!root) continue;
    const has = (e, s) => (e.textContent || '').replace(/\\s+/g, ' ').includes(s);
    let node;
    if (kind === 'tool') {
      node = document.createElement('span');
      node.className = 'tool'; node.dataset.tool = to; node.textContent = label;
      (root.querySelector('.tools') || root.querySelector('.nav-top')).appendChild(node);
    } else if (kind === 'chip') {
      node = document.createElement('span');
      node.textContent = label;
      root.querySelector('.chips').appendChild(node);
    } else {
      const anchor = [...root.querySelectorAll('.r')].find(e => has(e, near));
      const list = anchor ? anchor.parentNode : root.querySelector('.list');
      node = document.createElement('div');
      node.className = 'r';
      node.innerHTML = '<div class="nm"><b>' + label + '</b><span>' + note +
        '</span></div><div class="vals"><span class="mut">proposed</span></div>';
      list.appendChild(node);
    }
    node.classList.add('hot', 'prop', 'added');
    node.title = note + '  (proposed — the prototype adds this; no v4 mockup draws it)';
    node.addEventListener('click', e => { e.stopPropagation(); go(to); });
    (H[key] || []).filter(h => h.to === to).forEach(h => h.added = true);
  }
}

// An overflow icon is a menu, not a route. Two of v4's open questions live behind this one.
function menuFor(root, key, tool, icon) {
  const items = (MENUS[key] || {})[tool]; if (!items) return false;
  const box = document.createElement('div');
  box.className = 'menu';
  for (const [to, label] of items) {
    const row = document.createElement('div');
    row.textContent = label;
    row.onclick = e => { e.stopPropagation(); box.classList.remove('open'); go(to); };
    box.appendChild(row);
  }
  icon.parentNode.appendChild(box);
  icon.classList.add('hot', 'prop');
  icon.title = 'the overflow menu — what is in it is proposed, not drawn';
  icon.addEventListener('click', e => { e.stopPropagation(); box.classList.toggle('open'); });
  document.addEventListener('click', () => box.classList.remove('open'));
  return true;
}

function bind() {
  addProposals();
  for (const key in H) {
    const root = el(key); if (!root) continue;
    for (const tool in (MENUS[key] || {})) {
      const icon = [...root.querySelectorAll('.tools .tool')].find(e => e.dataset.tool === tool);
      if (icon && menuFor(root, key, tool, icon))
        (H[key] || []).filter(h => (MENUS[key][tool] || []).some(i => i[0] === h.to))
          .forEach(h => h.menu = true);
    }
    for (const h of H[key]) {
      if (h.menu) continue;
      if (!h.kind) continue;
      const target = find(root, h);
      if (!target) { h.missed = true; continue; }
      target.classList.add('hot');
      if (!h.drawn) target.classList.add('prop');
      target.title = h.tap + (h.drawn ? '' : '  (proposed — not drawn in any mockup)');
      target.addEventListener('click', e => { e.stopPropagation(); go(h.to); });
    }
    if (key === 'quickactions') {
      const page = root.querySelector('.page');
      page.classList.add('hot');
      page.title = 'tap beside the sheet to dismiss it';
      page.addEventListener('click', e => { if (!e.target.closest('.sheet')) goBack(); });
    }
    const back = root.querySelector('.back');
    if (back) { back.classList.add('hot'); back.addEventListener('click', goBack); }
    root.querySelectorAll('.tabs span').forEach((s, i) => {
      s.classList.add('hot');
      s.addEventListener('click', () => switchTab(Object.keys(ROOTS)[i]));
    });
  }
}

function find(root, h) {
  const has = (e, t) => (e.textContent || '').replace(/\\s+/g, ' ').includes(t);
  if (h.kind === 'tool')
    return [...root.querySelectorAll('.tools .tool')]
      .find(e => e.dataset.tool === h.text || has(e, h.text));
  if (h.kind === 'row') return [...root.querySelectorAll('.r')].find(e => has(e, h.text));
  if (h.kind === 'tile') return [...root.querySelectorAll('.tile')].find(e => has(e, h.text));
  if (h.kind === 'hdr') return [...root.querySelectorAll('.hdr span')].find(e => has(e, h.text));
  if (h.kind === 'chip') return [...root.querySelectorAll('.chips span')].find(e => has(e, h.text));
  if (h.kind === 'stick') return [...root.querySelectorAll('.stick .btn')].find(e => has(e, h.text));
  if (h.kind === 'keypad') return root.querySelector('.keypad');
  return [...root.querySelectorAll('*')].reverse().find(e => has(e, h.text));
}

function current() { return pre ? pre : stacks[tab][stacks[tab].length - 1]; }

function go(key) {
  if (pre) { pre = null; tab = tab || 'Home'; }
  if (TABOF[key] && ROOTS[TABOF[key]] === key) return switchTab(TABOF[key]);
  stacks[tab].push(key);
  draw();
}

function goBack() {
  if (pre) return;
  if (stacks[tab].length > 1) stacks[tab].pop();
  draw();
}

function switchTab(name) { pre = null; tab = name; draw(); }

function reset(how) {
  stacks = {}; for (const t in ROOTS) stacks[t] = [ROOTS[t]];
  tab = 'Home'; journey = null;
  // A first run has no PIN, so it has no lock: it opens on the three questions.
  pre = how === 'first' ? 'onboarding' : 'lock';
  document.getElementById('asnew').classList.toggle('on', how === 'first');
  document.getElementById('asret').classList.toggle('on', how !== 'first');
  draw();
}

function draw() {
  const key = current();
  document.querySelectorAll('.screen').forEach(s => s.classList.remove('on'));
  el(key).classList.add('on');
  document.querySelectorAll('.rail div').forEach(d =>
    d.classList.toggle('on', d.dataset.key === key));
  // The bar highlights the tab you are in, not the one the mockup was drawn with.
  const idx = Object.keys(ROOTS).indexOf(tab);
  el(key).querySelectorAll('.tabs span').forEach((s, i) => s.classList.toggle('on', i === idx));
  // Suppressed on the capture screens, which is v1's rule rather than anything v4 states — the
  // design never drew the button, so where it disappears is a proposal too.
  const noPlus = ['add', 'receipt', 'sms', 'quickactions'].includes(key);
  document.getElementById('plus').style.display = (pre || noPlus) ? 'none' : 'block';
  document.getElementById('now').textContent = S[key].title;
  document.getElementById('where').textContent = S[key].where;
  document.getElementById('crumbs').textContent =
    pre ? 'before the shell' : stacks[tab].map(k => S[k].title).join('  ›  ');
  document.getElementById('back').disabled = pre || stacks[tab].length < 2;
  // The bar is drawn on nine screens of 34. Where it is missing, say so rather than let the
  // walker assume they could have switched tabs from here.
  const bar = el(key).querySelector('.tabs');
  document.getElementById('nobar').style.display = (bar || pre) ? 'none' : 'block';
  ways(key);
  jdraw();
}

function ways(key) {
  const box = document.getElementById('ways');
  const rows = (H[key] || []);
  box.innerHTML = rows.length ? '' : '<div class="ins">Nowhere new. Back is the only way out.</div>';
  for (const h of rows) {
    const d = document.createElement('div');
    if (!h.drawn) d.className = 'prop';
    d.innerHTML = '<b>' + S[h.to].title + '</b>' +
      '<span class="tag ' + (h.drawn ? 'd' : 'p') + '">' + (h.drawn ? 'drawn' : 'proposed') +
      '</span><br><span class="tap">' + h.tap +
      ((key === 'lock' && h.to === 'onboarding') ? ' — from “Open as: first run”, above' :
       h.added ? ' — the prototype adds this element' :
       h.menu ? ' — in the overflow menu' :
       (h.kind && !h.missed) ? '' : ' — from this panel only') + '</span>';
    d.onclick = () => go(h.to);
    box.appendChild(d);
  }
}

function jdraw() {
  const box = document.getElementById('jsteps');
  if (!journey) { box.innerHTML = '<div class="ins">Pick a journey to walk it step by step.</div>'; return; }
  box.innerHTML = '';
  J[journey].steps.forEach((k, i) => {
    const d = document.createElement('div');
    d.className = 'step' + (i === jstep ? ' now' : '');
    d.textContent = (i + 1) + '. ' + (k ? S[k].title : 'the app closes');
    box.appendChild(d);
  });
  const p = document.createElement('div');
  p.className = 'ins'; p.style.marginTop = '7px'; p.innerHTML = J[journey].prose;
  box.appendChild(p);
}

function jpick(i) {
  journey = i === '' ? null : +i; jstep = 0;
  if (journey !== null) { jump(J[journey].steps[0]); }
  jdraw();
}

function jnext(d) {
  if (journey === null) return;
  jstep = Math.max(0, Math.min(J[journey].steps.length - 1, jstep + d));
  const k = J[journey].steps[jstep];
  if (k) jump(k); else jdraw();
}

function jump(key) {
  // A journey may start anywhere, so it places the screen rather than walking to it.
  pre = (key === 'lock' || key === 'onboarding') ? key : null;
  if (!pre) { tab = TABOF[key] || tab || 'Home'; stacks[tab] = [ROOTS[tab]];
              if (key !== ROOTS[tab]) stacks[tab].push(key); }
  draw();
}

document.addEventListener('DOMContentLoaded', () => {
  bind();
  document.getElementById('back').onclick = goBack;
  document.getElementById('asret').onclick = () => reset('returning');
  document.getElementById('asnew').onclick = () => reset('first');
  document.getElementById('hot').onclick = () => document.body.classList.toggle('show-hot');
  document.getElementById('jsel').onchange = e => jpick(e.target.value);
  document.getElementById('jprev').onclick = () => jnext(-1);
  document.getElementById('jnext').onclick = () => jnext(1);
  const plus = document.getElementById('plus');
  let held = false, timer = null;
  const press = () => { held = false; timer = setTimeout(() => { held = true; go('quickactions'); }, 400); };
  const release = () => { clearTimeout(timer); if (!held) go('add'); };
  plus.addEventListener('mousedown', press);
  plus.addEventListener('mouseup', release);
  plus.addEventListener('mouseleave', () => clearTimeout(timer));
  document.querySelectorAll('.rail div').forEach(d => d.onclick = () => jump(d.dataset.key));
  reset('returning');
});
"""


def build() -> int:
    """Assemble the prototype into one file.

    Result: 0, or 1 when a hook names an edge the flow document does not have. Input: none.
            Output: `v4-prototype.html`, and a line saying what was wired.
    """
    stray = check()
    if stray:
        print("hooks with no edge in build_v4_flow.py: " + ", ".join(stray), file=sys.stderr)
        return 1

    keys = [k for k in SCREENS if (DIR / "mockups" / f"{k}.html").exists()]
    missing = [k for k in SCREENS if k not in keys]
    hooks = {k: hooks_for(k) for k in keys}
    routes = sum(len(hooks[k]) for k in keys)
    added = {(s, to) for s, to, *_rest in PROPOSALS}
    menued = {(s, to) for s, tools in MENUS.items() for items in tools.values()
              for to, _label in items}
    served = {"element": 0, "added": 0, "menu": 0, "header": 0, "nothing": []}
    for key in keys:
        for h in hooks[key]:
            pair = (key, h["to"])
            if pair in added:
                served["added"] += 1
            elif pair in menued:
                served["menu"] += 1
            elif h["kind"]:
                served["element"] += 1
            elif pair == ("lock", "onboarding"):
                served["header"] += 1
            else:
                served["nothing"].append(f"{key} -> {h['to']}")
    if served["nothing"]:
        print("routes with nothing to click: " + ", ".join(served["nothing"]), file=sys.stderr)
        return 1
    wired = served["element"] + served["added"] + served["menu"]

    css = (DIR / "v4-screens.css").read_text(encoding="utf-8")
    rail = []
    for tab, root, _q, inside in TABS:
        rail.append(f"<h3>{tab}</h3>")
        for key in [root] + inside:
            rail.append(f'<div data-key="{key}">{SCREENS[key][0]}</div>')
    rail.append("<h3>Off the tabs</h3>")
    for key in keys:
        if key not in TAB_OF:
            rail.append(f'<div data-key="{key}">{SCREENS[key][0]}</div>')

    screens = "\n".join(
        f'<div class="screen" id="s-{k}">{phone_markup(k)}</div>' for k in keys)

    data = {
        "SCREENS_DATA": "{" + ",".join(
            f'"{k}":{{"title":{to_js(SCREENS[k][0])},"where":{to_js(SCREENS[k][1])}}}'
            for k in keys) + "}",
        "HOOKS_DATA": "{" + ",".join(
            f'"{k}":[' + ",".join(
                f'{{"to":"{h["to"]}","tap":{to_js(h["tap"])},"drawn":{str(h["drawn"]).lower()},'
                f'"kind":"{h["kind"]}","text":{to_js(h["text"])}}}' for h in hooks[k]) + "]"
            for k in keys) + "}",
        "JOURNEYS_DATA": "[" + ",".join(
            f'{{"title":{to_js(t)},"steps":[' +
            ",".join("null" if s is None else f'"{s}"' for s in steps) +
            f"],\"prose\":{to_js(prose)}}}" for t, steps, prose in JOURNEYS) + "]",
        "TAB_OF_DATA": "{" + ",".join(f'"{k}":"{v}"' for k, v in TAB_OF.items()) + "}",
        "TAB_ROOTS_DATA": "{" + ",".join(f'"{t}":"{r}"' for t, r, _q, _i in TABS) + "}",
        "MENUS_DATA": "{" + ",".join(
            f'"{s}":{{' + ",".join(
                f'"{tool}":[' + ",".join(f'["{to}",{to_js(label)}]' for to, label in items) + "]"
                for tool, items in tools.items()) + "}" for s, tools in MENUS.items()) + "}",
        "PROPOSALS_DATA": "[" + ",".join(
            f'["{s}","{to}","{kind}",{to_js(near)},{to_js(label)},{to_js(note)}]'
            for s, to, kind, near, label, note in PROPOSALS) + "]",
    }
    script = PAGE_JS
    for name, value in data.items():
        script = script.replace(name, value)

    options = "".join(f'<option value="{i}">{i + 1} · {t}</option>'
                      for i, (t, _s, _p) in enumerate(JOURNEYS))

    page = f"""<!doctype html>
<html lang="en" data-theme="light">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>AI Personal CFO — v4, walked</title>
<!--
  Why:  v4-flow.html argues the navigation on paper. This walks it: the same 34 mockups, wired
        together with one stack per tab, so a route can be felt rather than read.
  What: every light mockup inlined, hotspots bound from the edge list in build_v4_flow.py, an
        inspector naming every way in and out, and the ten journeys as a step-through.
  Result: one self-contained file. No server, no network, nothing uploaded.
  Changelog: 2026-10-17 — Created. Generated by build_v4_prototype.py; do not hand-edit.
-->
<style>
{css}
{PAGE_CSS}
</style>
</head>
<body>
<header>
  <h1>v4, walked</h1>
  <span class="sub">{len(keys)} screens &middot; {routes} routes, all of them clickable &middot;
    {served['element']} on an element v4 drew, {routes - served['element']} the prototype had to
    add &middot; dashed means the design never drew it</span>
  <span class="spacer"></span>
  <button id="back">&larr; Back</button>
  <button id="hot">Show hotspots</button>
  <span class="seg">Open as
    <button id="asret" class="on">returning</button><button id="asnew">first run</button></span>
  <select id="jsel"><option value="">Walk a journey&hellip;</option>{options}</select>
  <button id="jprev">&lsaquo;</button><button id="jnext">&rsaquo;</button>
</header>
<main>
  <div class="panel rail">{''.join(rail)}</div>
  <div class="stage"><div class="frame">{screens}<div class="plus" id="plus">+</div></div></div>
  <div class="panel">
    <h2>You are on</h2>
    <div style="font-size:15px;color:#00494e;font-weight:600" id="now"></div>
    <div class="ins" id="where"></div>
    <h3>How you got here</h3>
    <div class="crumbs" id="crumbs"></div>
    <div class="ins" id="nobar" style="display:none;margin-top:6px;color:#8a5000">
      <b>No tab bar on this screen.</b> v4 draws it on nine screens of 34 — the five roots plus
      Transactions, Goals, Analysis and the assistant. From here, Back is the only way to another
      tab.</div>
    <h3>Ways out</h3>
    <div class="ways" id="ways"></div>
    <h3>Walk a journey</h3>
    <div class="jrn" id="jsteps"></div>
    <p class="note"><b>The + is dashed on purpose.</b> v4's quick-action sheet says
      &ldquo;long-press the + on any screen&rdquo;, and no v4 mockup draws a +. Tap it to capture,
      hold it for the sheet; it is hidden on the four capture screens. All of that is proposed
      &mdash; the only thing v4 states is the long press.<br><br>
      Every figure here is invented demo data. Nothing on this page leaves it.</p>
  </div>
</main>
<script>{script}</script>
</body>
</html>"""
    OUT.write_text(page, encoding="utf-8")
    print(f"wrote {OUT}")
    print(f"  {len(keys)} screens · {routes} routes, every one of them clickable:")
    print(f"    {served['element']} on an element v4 drew · {served['added']} on one the prototype "
          f"adds · {served['menu']} in the overflow menu · {served['header']} from the header"
          + (f" · no mockup for: {missing}" if missing else ""))
    return 0


def to_js(value: str) -> str:
    """Result: [value] as a JavaScript string literal, safe inside a <script> block."""
    return ("\"" + value.replace("\\", "\\\\").replace('"', '\\"')
            .replace("\n", " ").replace("</", "<\\/") + "\"")


if __name__ == "__main__":
    raise SystemExit(build())
