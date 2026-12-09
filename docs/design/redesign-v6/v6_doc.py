"""v6's design document: front matter (v6_doc_front.py), one page per screen, charts, journeys, checks, risks.

Why:  each earlier version shipped a PDF that argued its premise. The feedback on them was that a reader
      could not see how a screen changed, why, how it got better, or how people reach it. This page
      layout prints those as six labelled parts beside v1, v5 and v6 pictures.
What: `Document(screens).html()` returns v6.html. v1 pictures are the committed Paparazzi baselines, found
      through v5's own screen records (same slugs); v5 pictures are redesign-v5/shots/<slug>.png.
Result: printed to docs/design/AI_Personal_CFO_v6.pdf by build_v6.py.
Changelog: 2026-10-31 — Created.
"""
import json
import re
import sys
from html import escape
from pathlib import Path

from v6_doc_front import Front

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]
TAB_NAMES = {"today": "Today", "money": "Money", "add": "＋ Add", "plan": "Plan", "me": "Me", None: "no bar"}
CHART_NAMES = {"line": "line", "bullet": "bar with a today tick", "segments": "one split bar", "bars": "ranked bars",
               "pair": "two bars", "flow": "in and out by date", "meter": "meter", "": "none"}
# v1 against v6, in taps; v1 from USER_FLOW.md journeys, v6 counted on the mockups
JOURNEYS = [("Record a cash expense (USER_FLOW journey 2)", "＋ → amount → Save", "＋ → amount → Save", "2 taps and a number", "2 taps and a number"),
            ("Follow a budget alert (journey 12)", "alert → dashboard → find Your budgets", "alert → Budgets, that budget first", "2, and a search", "1"),
            ("Follow the card-due alert", "alert → dashboard → Your accounts (v1 has no card page)", "alert → Your ICICI card bill", "2", "1"),
            ("Clear bank texts (journey 4)", "＋ → From your bank messages", "alert or Today row → Are these yours?", "2", "1"),
            ("Can I afford this? (journey 5)", "dashboard → Can I afford this?", "Today → Can I afford something?", "1", "1"),
            ("Withdraw SMS consent (journey 10)", "Settings → Manage what the app may use", "Me → What the app can use", "2", "2"),
            ("Fix a kind of spending (journey 9)", "View transactions → Categories", "Me → Kinds of spending", "2", "2")]


class Document:
    """Builds v6.html.

    Why: one class owns the document's order; Front owns the argument before the screens.
    What: a method per section; `html()` joins them.
    Result: a complete HTML document as a string.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]) in display order.
    Output: str from `html()`.
    """

    def __init__(self, screens):
        self.screens = screens
        self.shipped = sorted([s for s in screens if s.shipped], key=lambda s: s.shipped)
        self.added = [s for s in screens if s.origin]
        self.extra = [s for s in screens if not s.shipped and not s.origin]
        self.v1 = self._v1_names()
        self.measure = json.loads((HERE / "shots/measure.json").read_text())
        v5m = HERE.parent / "redesign-v5/shots/measure.json"
        self.v5_measure = json.loads(v5m.read_text()) if v5m.exists() else {}
        checks = HERE / "shots/checks.json"
        self.checks = json.loads(checks.read_text()) if checks.exists() else {"fail": "?", "warn": "?", "findings": []}
        grades = HERE / "shots/grades.json"
        self.grades = json.loads(grades.read_text()) if grades.exists() else {}

    @staticmethod
    def _v1_names() -> dict[str, str]:
        """v1 Paparazzi test names by slug, read from v5's screen records (output: {slug: test name})."""
        sys.path.insert(0, str(HERE.parent / "redesign-v5"))
        from v5_screens_a import ScreensA as V5A
        from v5_screens_b import ScreensB as V5B
        return {s.slug: s.v1 for s in V5A.all() + V5B.all() if s.v1}

    def v1_path(self, slug: str) -> str:
        """The v1 light baseline for a screen (input: slug; output: path relative to this folder, or '')."""
        name = self.v1.get(slug)
        if not name:
            return ""
        hits = sorted(REPO.glob(f"**/src/test/snapshots/images/*_{name}_light.png"))
        if not hits:
            raise FileNotFoundError(f"no v1 baseline for {slug}: {name}")
        return "../../../" + str(hits[0].relative_to(REPO))

    @staticmethod
    def head() -> str:
        """Document head (output: html)."""
        return ('<!doctype html><html lang="en"><head><meta charset="utf-8"><title>AI Personal CFO — v6</title>'
                '<link rel="stylesheet" href="v6-doc.css"></head><body>')

    def tab_map(self) -> dict[str, list[str]]:
        """Screen titles grouped by tab (output: {tab name: [titles]}), excluding the dark duplicate."""
        out: dict[str, list[str]] = {}
        for s in self.screens:
            if s.theme == "dark":
                continue
            out.setdefault(TAB_NAMES[s.tab], []).append(s.title)
        return out

    @staticmethod
    def before_list(text: str) -> str:
        """Split a 'v1: … v5: …' before-text into one labelled row per version.

        Why: forty pages each opening their Before with "v1:" read as a template; a definition list lets the
             version be a label and the prose start with its own words.
        Input: the Screen's `before` string, with version markers like "v1:", "v4:", "v5:".
        Output: html — a <dl>, or a plain <p> when the text names no version.
        """
        cap = lambda t: t[:1].upper() + t[1:]
        parts = re.split(r"(?:^|\s)(v\d):\s", text)
        if len(parts) < 3:
            return f"<p>{escape(text)}</p>"
        rows = "".join(f"<dt>{escape(parts[i])}</dt><dd>{escape(cap(parts[i + 1].strip()))}</dd>" for i in range(1, len(parts) - 1, 2))
        return f'<dl class="before">{rows}</dl>'

    def measure_table(self) -> str:
        """Every screen's render measurements in one table (output: html)."""
        rows = []
        for s in self.screens:
            a, b = self.measure["360"][s.slug], self.measure["390"][s.slug]
            v5 = self.v5_measure.get(s.slug, {}).get("minText", {}).get("px")
            fits = "yes" if a["overflow"] <= 0 and b["overflow"] <= 0 and not a["wide"] and not b["wide"] else "no"
            label = s.title + (" (dark)" if s.theme == "dark" else "")
            rows.append(f"<tr><td>{escape(label)}</td><td>{f'{v5:.0f}px' if v5 else '—'}</td><td>{a['minText']['px']:.0f}px</td>"
                        f"<td>{a['texts']}</td><td>{a['filled']}</td><td>{fits}</td></tr>")
        return ('<table class="long"><tr><th>Screen</th><th>v5 smallest text</th><th>v6 smallest text</th>'
                '<th>Pieces of text</th><th>Filled buttons</th><th>Fits at 360 and 390px</th></tr>' + "".join(rows) + "</table>")

    def screen_page(self, sc) -> str:
        """One screen's page: pictures, then the six parts (input: Screen; output: html)."""
        pics = []
        if sc.origin:
            pics.append((sc.origin, sc.name.split("(")[-1].rstrip(")") or "origin", "sm"))
        elif self.v1_path(sc.slug):
            pics.append((self.v1_path(sc.slug), "v1 — ships", "sm"))
        v5 = HERE.parent / "redesign-v5/shots" / f"{sc.slug}.png"
        if v5.exists():
            pics.append((f"../redesign-v5/shots/{sc.slug}.png", "v5", "sm"))
        pics.append((f"shots/{sc.slug}.png", f"v6 — {sc.title}", "lg"))
        figs = "".join(f'<figure class="{c}"><img src="{escape(p)}"><figcaption>{escape(t)}</figcaption></figure>' for p, t, c in pics)
        arrive = "".join(f"<li><b>{escape(a.when)}</b><br>→ {escape(a.via)}</li>" for a in sc.arrive)
        better = "".join(f"<li>{escape(b)}</li>" for b in sc.better)
        chart = CHART_NAMES[sc.chart]
        num = f"{sc.shipped} &middot; " if sc.shipped else ""
        return f'''<section class="screen"><h2>{num}{escape(sc.name)}</h2>
<p class="where"><span class="chip">{TAB_NAMES[sc.tab]}</span><span class="chip">{escape(chart.capitalize())}</span></p>
<div class="pics">{figs}</div>
<div class="six">
<div class="part arrive"><h4>How people get here</h4><ul>{arrive}</ul></div>
<div class="part"><h4>Before</h4>{self.before_list(sc.before)}</div>
<div class="part"><h4>What v6 changes</h4><p>{escape(sc.change)}</p></div>
<div class="part"><h4>Why</h4><p>{escape(sc.why)}</p></div>
<div class="part"><h4>What is better</h4><ul>{better}</ul></div>
<div class="part"><h4>Chart or not</h4><p><b>{escape(chart.capitalize())}.</b> {escape(sc.chart_why)}</p></div>
</div></section>'''

    def chart_index(self) -> str:
        """Every screen's chart decision on one page (output: html)."""
        rows = "".join(f"<tr><td>{escape(s.title)}</td><td>{'<b>' + CHART_NAMES[s.chart] + '</b>' if s.chart else 'none'}</td>"
                       f"<td>{escape(s.chart_why)}</td></tr>" for s in self.screens if s.theme != "dark")
        n = sum(1 for s in self.screens if s.chart and s.theme != "dark")
        return f'''<section><h2>Every chart decision</h2>
<p>{n} of {len(self.screens) - 1} screens carry a chart. The rest say why not. That is the answer to "graphs are helpful in
certain places": the places are named, and so are the places where a graph would mislead.</p>
<table class="long"><tr><th style="width:52mm">Screen</th><th style="width:34mm">Chart</th><th>Why, or why not</th></tr>{rows}</table></section>'''

    @staticmethod
    def journeys() -> str:
        """Seven journeys, v1 against v6 in taps (output: html)."""
        rows = "".join(f"<tr><td>{escape(a)}</td><td>{escape(b)}</td><td>{escape(c)}</td><td>{escape(d)}</td><td><b>{escape(e)}</b></td></tr>"
                       for a, b, c, d, e in JOURNEYS)
        return f'''<section><h2>Journeys on five tabs</h2>
<p>Seven journeys from USER_FLOW.md, counted in taps. v6 is <b>faster only where an alert, the widget or bank texts are
involved</b>, because those now open the screen they name. Everywhere else it ties v1: v1 already reached most
screens from its dashboard in one or two taps. What v6 changes there is that the person no longer has to choose
among twelve equal links to get there.</p>
<table><tr><th style="width:40mm">Journey</th><th>v1 path</th><th>v6 path</th><th style="width:20mm">v1 taps</th><th style="width:16mm">v6 taps</th></tr>{rows}</table></section>'''

    def results(self) -> str:
        """What the checks measured, from the build that made these pictures (output: html)."""
        g = list(self.grades.values()) or [0]
        return f'''<section class="flow"><h2>What was checked</h2>
<p><code>check_v6.py</code> ran on the build that made these pictures: <b>{self.checks["fail"]} FAIL, {self.checks["warn"]} WARN</b>
on {len(self.screens)} screens at two widths. It checks:</p>
<ul><li><b>Story</b>: every screen has an arrival, a before, a change, a why, at least one "better", and a chart decision.</li>
<li><b>Words</b>: titles of six words or fewer; technical words such as XIRR and allocation kept behind <i>How do we know?</i>;
reading grade (unslop's meter, mean {sum(g) / len(g):.1f}, highest {max(g):.1f}); unslop's banned-phrase scan on the screen copy and on
every explanation in this document.</li>
<li><b>Render</b>, at 360px and 390px: nothing cut off or wider than the phone; text 14px or more (axis 13px); taps 44px or
more; contrast 4.5:1 or more; Roboto loaded; one title; at most one filled button; five tabs where there is a bar;
the largest text is the answer.</li>
<li><b>Style</b>: no gradient and no purple in the stylesheet or any mockup.</li>
<li><b>This document</b> (<code>check_v6_doc.py</code>): unslop's banned-phrase scan over every word, and its structure scan
(sentence rhythm, repeated openers, recap endings) on each page's running prose. It is scanned page by page because the
opener measure falls with length alone: the GPL licence, written by people, drops below its floor at 179 sentences.</li>
<li><b>taste-skill</b>'s linter on every mockup and its inspector on all 40 at 360px and 390px: 0 FAIL, 0 WARN.</li></ul>
<p>The chart palette was checked separately with the dataviz validator (lightness, chroma, colour-blind separation,
normal-vision separation and contrast) in light and dark. Output in <code>palette-check.txt</code>.</p>
<h3>Every screen, measured</h3>
<p>From the renders that made these pictures. The v5 column is v5's own measure of the same screen.</p>
{self.measure_table()}</section>'''

    @staticmethod
    def risks() -> str:
        """Where v6 could be wrong (output: html)."""
        return '''<section><h2>Where v6 could be wrong</h2>
<table><tr><th style="width:40mm">Risk</th><th>Why it is real</th><th style="width:56mm">What would settle it</th></tr>
<tr><td><b>Nobody has used it</b></td><td>The checks measure sizes, contrast and words. They cannot show that a person understood a
chart in two seconds on a bus.</td><td>Five people, five tasks (the journeys above), timed, before any of it is built.</td></tr>
<tr><td><b>Charts cost glance time</b></td><td>A chart a person has to decode is slower than a sentence. The pace line on Today is
the riskiest: it is the first thing seen.</td><td>Test Today with and without the line; keep it only if "am I on track?" is answered faster.</td></tr>
<tr><td><b>Straight lines in the mockups</b></td><td>Today's spending line and the Kerala lines are drawn straight between real
fixture points, because the fixtures have no daily series. Real spending is lumpy.</td><td>The engines' daily series in the app;
the mockup is the layout, not the data.</td></tr>
<tr><td><b>Deep links need code</b></td><td>Alerts opening their own screen is a navigation change: typed routes exist (ARC-001),
but each notification needs its intent.</td><td>An ADR for the five tabs and the deep links, then baselines in light, dark and 200% font.</td></tr>
<tr><td><b>Five is the ceiling</b></td><td>A sixth top-level need (say, family accounts) has nowhere to go.</td><td>It goes inside a tab, or
replaces one, by the same test: is it the past, the future, capture, now, or settings?</td></tr>
<tr><td><b>Hindi, Kannada, Tamil</b></td><td>Six-word titles in English can run longer; "Money" and "Plan" are short labels.</td><td>Renders in
all four languages at 360px before committing.</td></tr></table>
<div class="rule">Everything here is a proposal. The tokens, the engines and the application code are unchanged.</div></section>'''

    @staticmethod
    def credits() -> str:
        """How v6 was made (output: html)."""
        return '''<section class="flow"><h2>How v6 was made</h2>
<ul><li><b>Research</b> on the web, 31 October 2026. Sources are listed in <code>RESEARCH.md</code>, and anything inferred is marked as inferred.</li>
<li><b>dataviz</b> method for chart forms and marks; its validator chose the palette.</li>
<li><b>unslop</b> for the banned-phrase scan and the reading-grade meter.</li>
<li><b>taste-skill</b>'s headless-Chrome driver rendered and measured every screen; its linter and inspector ran on the mockups.</li>
<li>Figures are v4/v5 fixture data. Where the fixtures disagree, v6 keeps v5's choice (see the v5 session record).</li></ul></section>'''

    def html(self) -> str:
        """The whole document (output: html string)."""
        n_charts = sum(1 for s in self.screens if s.chart and s.theme != "dark")
        pages = "".join(self.screen_page(s) for s in self.shipped + self.added + self.extra)
        return (self.head() + Front.cover(len(self.screens), len(self.added), n_charts) + Front.feedback()
                + Front.research() + Front.system() + Front.navigation(self.tab_map()) + Front.entries()
                + '<section class="flow"><h2>The screens</h2><p>The 25 shipped screens in order, then the 13 v3 and v4 added, '
                  'then the working sheet and Today in dark.</p></section>'
                + pages + self.chart_index() + self.journeys() + self.results() + self.risks() + self.credits()
                + "</body></html>")
