"""One method per band of the case study: the markup that arranges the content.

Why:  the page is sixteen arguments in sequence, and each one wants a different shape — cards for
      the problem, a four-up for the comparison, a strip for a journey, a grid for the plate of
      screens. Putting all sixteen in the composer would make one unreadable function; putting them
      here makes each one readable on its own.
What: `Sections`, whose every public method returns the HTML of one band. It owns no state beyond
      the image bank and the flow data, so a band can be read without reading the ones around it.
Result: `build_case_study.py` lists the bands in order and joins them.
Changelog: 2026-10-24 — Created.
"""

from __future__ import annotations

import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE.parent / "redesign-v4"))

import case_study_content as C                                      # noqa: E402
import build_v4_flow as F                                           # noqa: E402
from v4_canvas_geometry import plain, resolve                       # noqa: E402

SHOTS = "docs/design/redesign-v4/shots"
V2 = "docs/design/redesign/shots"
V3 = "docs/design/redesign-v3/shots"
BASE = "feature/{m}/src/test/snapshots/images/com.aicfo.feature.{m}_{t}_light.png"

# The four journeys walked in full, by the name `build_v4_flow` gives them.
WALKED = ("Record what you just spent", "Clear a week of bank alerts",
          "Find out where the money went", "Decide what to do with the spare")

# (the screen, the three lower versions, the question the comparison settles)
QUADS = [
    ("home", BASE.format(m="dashboard", t="DashboardScreenshotTest_loaded"),
     f"{V2}/today.png", f"{V3}/now.png",
     "The home screen. v1 is a shelf of twelve links; each proposal replaces it with a different "
     "answer to <i>what should this lead with?</i>"),
    ("accounts", BASE.format(m="accounts", t="AccountsScreenshotTest_loaded"),
     f"{V2}/money.png", f"{V3}/ledger.png",
     "Accounts. The same eleven account types, asked to scan rather than to be read."),
]


class Sections:
    """Builds every band of the document from the content module and the flow data.

    Why:  every band needs the same two things — pictures, and the edge table — and passing both
          into sixteen free functions is noise.
    What: a renderer. Each method returns a complete `<section>`; none of them writes a file.
    Result: `"".join(s.problem(), s.people(), …)` is the document's body.
    Changelog: 2026-10-24 — Created.

    Input:  bank — an `ImageBank` to inline pictures with. canvas_png — the photographed canvas,
            or None when Chrome was unavailable (the band then omits the plate rather than failing).
    Output: no return; every method yields markup.
    """

    def __init__(self, bank, canvas_png: Path | None = None) -> None:
        self.bank = bank
        self.canvas_png = canvas_png
        self.taps = self._tap_table()

    # ---- helpers -------------------------------------------------------------------------------

    @staticmethod
    def _tap_table() -> dict[tuple[str, str], tuple[str, bool]]:
        """Index the edge table by (from, to) so a journey step can name what is tapped.

        Why:  a journey in `build_v4_flow` is a list of screens. What the user taps between two of
              them is already written down, once, in the edge table — so it is read from there
              rather than restated here, where it could drift.
        What: resolves both endpoints of every edge to a screen key and keeps the label.
        Result: a dict from a screen pair to (the tap, whether a mockup draws it).
        Changelog: 2026-10-24 — Created.

        Input:  none; reads `build_v4_flow.EDGES`.
        Output: dict[(str, str), (str, bool)] — one entry per edge that resolves at both ends.
        """
        table: dict[tuple[str, str], tuple[str, bool]] = {}
        for src, tap, dst, drawn in F.EDGES:
            a, b = resolve(src), resolve(dst)
            if a and b and (a, b) not in table:
                table[(a, b)] = (plain(tap), drawn)
        return table

    def _device(self, path: str, width: int, cls: str = "", fluid: bool = False) -> str:
        """Wrap one screenshot in the phone frame, at the width the layout gives it.

        Why:  the frame is `width: fit-content`, so without an explicit width it takes the
              picture's own pixel width — which is twice the display size, for sharpness. The
              width therefore has to be stated, not merely encoded at.
        What: encodes at twice `width` and sets `width` on the frame, unless the caller says a
              stylesheet already owns that (`fluid`), as it does in the hero, the gallery, a
              journey strip and a quad.
        Result: a `<div class="device">` holding one `<img>`.
        Changelog: 2026-10-24 — Created.

        Input:  path — repository-relative. width — the display width in CSS pixels.
                cls — extra classes. fluid — True when the stylesheet sets the width.
        Output: str — the framed picture's markup.
        """
        style = "" if fluid else f' style="width:{width}px"'
        uri = self.bank.uri(path, width)
        return f'<div class="device {cls}"{style}><img src="{uri}" alt="" loading="lazy"></div>'

    def _figure(self, path: str, width: int, caption: str, cls: str = "",
                fluid: bool = False) -> str:
        """A framed screenshot with its caption underneath."""
        return (f'<figure>{self._device(path, width, cls, fluid)}'
                f'<figcaption>{caption}</figcaption></figure>')

    @staticmethod
    def _head(num: str, eyebrow: str, title: str, lead: str) -> str:
        """The three-line opening every band shares: a numbered eyebrow, a headline, a lead."""
        return (f'<p class="eyebrow">{num} &mdash; {eyebrow}</p><h2>{title}</h2>'
                f'<p class="lead">{lead}</p>')

    # ---- the bands -----------------------------------------------------------------------------

    def cover(self) -> str:
        """The cover: the name, the claim, the facts of the project, and three screens."""
        meta = "".join(f"<div><dt>{k}</dt><dd>{v}</dd></div>" for k, v in C.META)
        hero = "".join(self._device(f"{SHOTS}/{s}.png", w, "lift", fluid=True)
                       for s, w in (("accounts", 212), ("home", 266), ("analysis", 212)))
        return (
            '<header class="cover" id="cover"><div class="inner">'
            '<p class="kicker">UX case study &middot; 2026 &middot; Android</p>'
            f'<h1>{C.PRODUCT} &mdash; making <em>all&nbsp;of&nbsp;it</em> legible at once</h1>'
            f'<p class="sub">{C.SUBTITLE}</p>'
            f'<dl class="meta">{meta}</dl></div>'
            f'<div class="hero"><div class="hero-row">{hero}</div></div></header>'
        )

    def overview(self) -> str:
        """The band that states the product in one sentence and then counts it."""
        stats = "".join(f'<div><div class="v">{v}</div><div class="k">{k}</div></div>'
                        for v, k in C.STATS)
        return (
            '<section class="band tint" id="overview"><div class="inner">'
            '<p class="eyebrow">00 &mdash; In one sentence</p>'
            '<p class="statement">An offline-first personal finance app for Indian money that '
            '<b>shows the working behind every figure</b> &mdash; and a four-version redesign to make '
            'the whole of it readable in one sitting.</p>'
            '<p class="attrib">Solo project &middot; design, architecture and engineering</p>'
            f'<div class="stats">{stats}</div></div></section>'
        )

    def problem(self) -> str:
        """Five failures, then the cost of the workarounds people use instead."""
        cards = "".join(
            f'<div class="card flag"><span class="n">{n}</span><h3>{t}</h3><p>{b}</p></div>'
            for n, t, b in C.PROBLEMS)
        rows = "".join(f"<tr><td>{a}</td><td>{b}</td></tr>" for a, b in C.COSTS)
        return (
            '<section class="band" id="problem"><div class="inner">'
            + self._head("01", "The problem", "Ledgers answer what happened. Nobody is asking that.",
                         C.PROBLEM_LEAD)
            + f'<div class="grid g3">{cards}</div>'
            '<hr class="hr"><h3>What people do instead, and what it costs them</h3>'
            f'<table><thead><tr><th>Today&rsquo;s workaround</th><th>What it costs</th></tr></thead>'
            f'<tbody>{rows}</tbody></table></div></section>'
        )

    def people(self) -> str:
        """The four personas, as cards that end on the sentence each one would say."""
        cards = []
        for initial, name, role, rank, rows, moment in C.PERSONAS:
            fields = "".join(f"<div><dt>{k}</dt><dd>{v}</dd></div>" for k, v in rows)
            cards.append(
                f'<div class="persona"><div class="top"><span class="rank">{rank}</span>'
                f'<div class="who"><div class="av">{initial}</div>'
                f'<div><b>{name}</b><span>{role}</span></div></div></div>'
                f'<dl>{fields}<div class="moment"><dt>The moment it works</dt>'
                f'<dd>&ldquo;{moment}&rdquo;</dd></div></dl></div>')
        return (
            '<section class="band tint" id="people"><div class="inner">'
            + self._head("02", "Who it is for", "Four people, and one of them does not trust apps like this.",
                         "Two primary, two secondary. The fourth is the one that sets the hardest "
                         "constraint: she will not hand her data to a server, which is why the default "
                         "is not &ldquo;cloud with an offline mode&rdquo; but the other way round.")
            + f'<div class="grid g4">{"".join(cards)}</div></div></section>'
        )

    def rules(self) -> str:
        """The band of constraints — set before the first screen, enforced by the build."""
        cards = "".join(
            f'<div class="card"><span class="n">{i}</span><h3>{t}</h3><p>{b}</p></div>'
            for i, t, b in C.RULES)
        return (
            '<section class="band night" id="rules"><div class="inner">'
            + self._head("03", "Constraints", "Six rules the build will not let me break.", C.RULES_LEAD)
            + f'<div class="grid g3">{cards}</div></div></section>'
        )

    def audit(self) -> str:
        """The audit of the shipped app: its map, and the six things reading the map turned up."""
        rows = "".join(
            f"<tr><td>{i}</td><td>{t}</td></tr>" for i, t in (
                ("1", "All three notifications open the app, not the screen they are about. A budget "
                 "alert names a destination and then makes the reader go and find it."),
                ("2", "The home-screen widget opens the launcher intent, so it too lands on the "
                 "dashboard rather than the figure it was showing."),
                ("3", "The category editor is reachable only from the transaction list &mdash; and "
                 "Settings is where a first-time user will look."),
                ("4", "Receipt review and bank-alert drafts can only be reached <i>through the typed "
                 "capture form</i>. Both are first-class ways to capture; neither has a first-class "
                 "entry."),
                ("5", "The <b>+</b> button floats over every screen but two &mdash; including "
                 "<i>Erase everything</i>, the consents page and the assistant."),
                ("6", "The dashboard carries <b>twelve navigation links in one stack</b>: a row of "
                 "equally weighted destinations that tells a newcomer nothing about which one they "
                 "need."),
            ))
        return (
            '<section class="band" id="audit"><div class="inner">'
            + self._head("04", "The audit", "I mapped the app I had already built, and it read badly.",
                         C.AUDIT_LEAD)
            + '<div class="grid g2-1">'
            + self._figure(BASE.format(m="dashboard", t="DashboardScreenshotTest_loaded"), 320,
                           "<b>Finding 6, and what you cannot see in it.</b> The shipped dashboard, "
                           "as the build renders it. One of its twelve navigation links is visible "
                           "&mdash; <i>See the full order</i>. The other eleven are below this fold, "
                           "in one stack, each as loud as the last. It is a committed render the "
                           "build checks, not a sketch of what I remember.")
            + f'<div><table class="lite"><thead><tr><th>#</th><th>What reading the graph turned up'
            f'</th></tr></thead><tbody>{rows}</tbody></table></div></div>'
            + '<div class="plate">' + self.bank.svg("docs/screens/flow/map.svg")
            + '<div class="cap"><b>All 25 shipped screens and every arrow between them.</b> '
              'The picture is drawn from the route table, so the two cannot disagree &mdash; and a '
              'screen that loses its last incoming row shows up as unreachable.</div></div>'
            '</div></section>'
        )

    def three(self) -> str:
        """Three proposals, the ladder between them, and one screen in all four versions."""
        rows = "".join(
            f'<tr><td>{v}</td><td>{p}</td><td>{h}</td><td>{w}</td><td class="num">{s}</td></tr>'
            for v, p, h, w, s in C.LADDER)
        key, v1, v2, v3, cap = QUADS[0]
        quad = "".join((
            self._figure(v1, 230, "v1 &mdash; shipped", "plain", fluid=True),
            self._figure(v2, 230, "v2 &mdash; one answer", "plain", fluid=True),
            self._figure(v3, 230, "v3 &mdash; forward ledger", "plain", fluid=True),
            f'<figure class="win">{self._device(f"{SHOTS}/{key}.png", 350, fluid=True)}'
            f'<figcaption>v4 &mdash; the instrument panel</figcaption></figure>',
        ))
        return (
            '<section class="band tint" id="three"><div class="inner">'
            + self._head("05", "Three ways out", "So I drew three, and made them argue.", C.LADDER_LEAD)
            + '<table><thead><tr><th>Version</th><th>Premise</th><th>Home leads with</th>'
            f'<th>Best for</th><th>Screens</th></tr></thead><tbody>{rows}</tbody></table>'
            f'<div class="quad">{quad}</div>'
            f'<p class="lead" style="margin-top:28px">{cap}</p></div></section>'
        )

    def direction(self) -> str:
        """The chosen direction: what it borrows, what it refuses, and the five rules it adds."""
        borrowed = "".join(f'<div class="card"><span class="n">BORROWED</span><h3>{a}</h3><p>{b}</p>'
                           '</div>' for a, b in C.BORROWED)
        refused = "".join(f"<tr><td>{a}</td><td>{b}</td></tr>" for a, b in C.REFUSED)
        rules = "".join(f"<tr><td>{a}</td><td>{b}</td></tr>" for a, b in C.V4_RULES)
        dark = "".join(self._figure(f"{SHOTS}/{s}.png", 350, c, "fill", fluid=True) for s, c in (
            ("home-dark", "<b>Home, dark.</b> A KPI block, its window, a chart, and a watchlist the "
                          "user chose &mdash; not one the app picked."),
            ("performance-dark", "<b>Portfolio.</b> Value, XIRR, a range control, and a sparkline per "
                                 "row. Figures right, names left."),
            ("analysis-dark", "<b>Where it went.</b> The chart marks the festival week, and every "
                              "share of it opens the ledger behind it."),
        ))
        return (
            '<section class="band night" id="direction"><div class="inner">'
            + self._head("06", "The direction", "An instrument its owner learns to read.", C.DIRECTION_LEAD)
            + f'<div class="grid g3">{borrowed}</div>'
            '<hr class="hr"><h3>And four things those same apps do that this one will not</h3>'
            f'<table class="lite"><tbody>{refused}</tbody></table></div></section>'
            # a second band rather than a longer one: a dark ground that breaks across a printed
            # page loses its background on the second half, so each night band has to fit a page
            '<section class="band night" id="v4rules"><div class="inner">'
            + self._head("06 &middot; continued", "The direction",
                         "Five rules v4 adds to the design language.",
                         "The design language settles the colours, the spacing and the voice. These "
                         "five settle what a <i>figure</i> owes the person reading it &mdash; and "
                         "they are what makes the density legible rather than merely dense.")
            + f'<table class="lite"><tbody>{rules}</tbody></table>'
            f'<div class="grid g3">{dark}</div></div></section>'
        )

    def system(self) -> str:
        """The tokens and the type scale — the same ones the application already ships."""
        sw = "".join(
            f'<div class="sw"><div class="chip" style="background:{v}"></div>'
            f'<div class="meta"><b>{n.replace("--", "")}</b><code>{v}</code></div></div>'
            for n, v, _ in C.TOKENS)
        rows = "".join(f'<tr><td>{n}</td><td>{d}</td></tr>' for n, _, d in C.TOKENS)
        spec = "".join(
            f'<div><div class="label">{r}</div><div class="sample">{s}'
            f'<div style="font-family:var(--mono);font-size:11px;color:var(--ink-3);margin-top:6px">'
            f'{m}</div></div></div>' for r, s, m in C.TYPE_SPEC)
        return (
            '<section class="band" id="system"><div class="inner">'
            + self._head("07", "The system", "One palette, four versions, and no new colours.",
                         C.SYSTEM_LEAD)
            + f'<div class="swatches">{sw}</div>'
            f'<table class="lite"><thead><tr><th>Token</th><th>What it is for</th></tr></thead>'
            f'<tbody>{rows}</tbody></table>'
            '<hr class="hr"><h3>The five things a screen is made of</h3>'
            f'<div class="specimen">{spec}</div></div></section>'
        )

    def ia(self) -> str:
        """The information architecture: five tabs, each a question, and what hangs off each."""
        cards = []
        for title, root, question, extra in F.TABS:
            inside = [F.SCREENS[root][0]] + [F.SCREENS[k][0] for k in extra]
            cards.append(
                f'<div class="card"><span class="n">{title.upper()}</span>'
                f'<h3>{question}</h3><p>{" &middot; ".join(inside)}</p></div>')
        key, v1, v2, v3, cap = QUADS[1]
        quad = "".join((
            self._figure(v1, 230, "v1 &mdash; shipped", "plain", fluid=True),
            self._figure(v2, 230, "v2", "plain", fluid=True),
            self._figure(v3, 230, "v3", "plain", fluid=True),
            f'<figure class="win">{self._device(f"{SHOTS}/{key}.png", 350, fluid=True)}'
            f'<figcaption>v4 &mdash; chosen</figcaption></figure>',
        ))
        return (
            '<section class="band tint" id="ia"><div class="inner">'
            + self._head("08", "Architecture", "Five tabs, and each one is a question.", C.IA_LEAD)
            + f'<div class="grid g3">{"".join(cards)}</div>'
            f'<div class="quad">{quad}</div>'
            f'<p class="lead" style="margin-top:28px">{cap}</p></div></section>'
        )

    def flow(self) -> str:
        """The edge table, counted — and the canvas that was built to read it whole."""
        drawn = sum(1 for *_, d in F.EDGES if d)
        plate = ""
        if self.canvas_png:
            plate = (
                '<div class="plate"><img src="'
                + self.bank.uri(str(self.canvas_png), 1180) + '" alt="">'
                '<div class="cap"><b>All 34 screens and all 66 routes, in one field of view.</b> '
                'Solid wires are drawn by a mockup; dashed ones are proposed by the flow document. '
                'Click a frame in the real thing and only its connections remain, each named by what '
                'the user taps to travel it.</div></div>')
        return (
            '<section class="band night" id="flow"><div class="inner">'
            + self._head("09", "The flow", "66 routes, written down once.", C.FLOW_LEAD)
            + '<div class="stats">'
            f'<div><div class="v">{len(F.EDGES)}</div><div class="k">routes between the 34 screens</div></div>'
            f'<div><div class="v">{drawn}</div><div class="k">drawn &mdash; a mockup shows the thing you tap</div></div>'
            f'<div><div class="v">{len(F.EDGES) - drawn}</div><div class="k">proposed &mdash; the flow document fills the gap</div></div>'
            f'<div><div class="v">{len(F.JOURNEYS)}</div><div class="k">journeys walked end to end</div></div>'
            '</div></div></section>'
            '<section class="band night" id="canvas"><div class="inner">'
            + self._head("09 &middot; continued", "The flow", "All of it, at once.", C.CANVAS_LEAD)
            + plate + '</div></section>'
        )

    def journeys(self) -> str:
        """Four of the ten journeys, walked screen by screen with the tap between each pair."""
        by_name = {name: (steps, prose) for name, steps, prose in F.JOURNEYS}
        out = []
        for i, name in enumerate(WALKED, 1):
            if name not in by_name:
                continue        # check() reports it; rendering is not the place to raise
            steps, prose = by_name[name]
            keys = [k for k in steps if k]
            path = []
            for n, key in enumerate(keys):
                title, where = F.SCREENS[key]
                if n:
                    tap, drawn = self.taps.get((keys[n - 1], key), ("", True))
                    mark = "" if drawn else " <i>(proposed)</i>"
                    path.append(f'<div class="arrow">&rarr;<em>{tap}{mark}</em></div>')
                path.append(
                    f'<div class="step">{self._device(f"{SHOTS}/{key}.png", 184, fluid=True)}'
                    f'<b>{title}</b><span>{where}</span></div>')
            out.append(
                f'<div class="journey"><h3><span class="c">{i:02d}</span>{name}</h3>'
                f'<p>{prose}</p><div class="path">{"".join(path)}</div></div>')
        return (
            '<section class="band" id="journeys"><div class="inner">'
            + self._head("10", "Journeys", "Not whether a screen exists. Whether the sequence is short.",
                         C.JOURNEY_LEAD)
            + "".join(out) + '</div></section>'
        )

    def screens(self) -> str:
        """The plate: all 34 screens at once, in the order the architecture places them."""
        tiles = "".join(
            f'<div class="shot">{self._device(f"{SHOTS}/{k}.png", 190, fluid=True)}'
            f'<b>{t}</b><span>{w}</span></div>' for k, (t, w) in F.SCREENS.items())
        return (
            '<section class="band tint" id="screens"><div class="inner">'
            + self._head("11", "Every screen", "All 34, on one plate.",
                         "Rendered from the mockups&rsquo; own markup at 2&times;, so a figure and its "
                         "picture cannot disagree. Four of them also exist in dark. Twenty-five answer "
                         "a screen the app already ships; nine are screens the category taught users "
                         "to expect and this app did not have.")
            + f'<div class="gallery">{tiles}</div></div></section>'
        )

    def open_questions(self) -> str:
        """The six findings answered, and the nine questions still open."""
        fixed = sum(1 for *_, d in F.FIXES if d)
        fixes = "".join(
            f'<tr><td>{t}</td><td>{b}</td><td class="num">{"drawn" if d else "proposed"}</td></tr>'
            for t, b, d in F.FIXES)
        gaps = "".join(
            f'<div class="gap"><b>{t}</b><p>{b}</p><p class="fix">{fix}</p></div>'
            for t, b, fix in F.GAPS)
        return (
            '<section class="band" id="open"><div class="inner">'
            + self._head("12", "What it fixes, what it has not",
                         "Nine questions the design has not answered.", C.OPEN_LEAD)
            + f'<h3>The six findings from the audit, answered &mdash; {fixed} of them drawn</h3>'
            '<table class="lite"><thead><tr><th>The finding</th><th>What v4 does about it</th>'
            f'<th>Status</th></tr></thead><tbody>{fixes}</tbody></table>'
            f'<hr class="hr"><h3>And the {len(F.GAPS)} it leaves open</h3>{gaps}</div></section>'
        )

    def honest(self) -> str:
        """Why these documents cannot drift from each other."""
        cards = "".join(f'<div class="card"><h3>{t}</h3><p>{b}</p></div>' for t, b in C.HONESTY)
        return (
            '<section class="band night" id="honest"><div class="inner">'
            + self._head("13", "How it stays true", "Four artefacts, one source, and builders that refuse.",
                         C.HONEST_LEAD)
            + f'<div class="grid g2">{cards}</div></div></section>'
        )

    def close(self) -> str:
        """The closing: what adopting this would cost, and where to open the real thing."""
        asks = "".join(f'<a href="../redesign-v4/{f}" target="_blank"><span class="f">{f}</span>'
                       f'<b>{t}</b><span>{b}</span></a>' if f.endswith("html") else
                       f'<a href="../{f}" target="_blank"><span class="f">{f}</span>'
                       f'<b>{t}</b><span>{b}</span></a>' for f, t, b in C.ASKS)
        return (
            '<section class="band night tight" id="close"><div class="inner">'
            '<p class="eyebrow">14 &mdash; Where it stands</p>'
            f'<p class="statement">{C.CLOSING}</p>'
            f'<div class="asks">{asks}</div></div></section>'
        )
