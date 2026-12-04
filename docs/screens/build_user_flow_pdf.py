#!/usr/bin/env python3
"""Build `USER_FLOW.pdf` from `USER_FLOW.md`, and draw its map from the table in it.

Why:  somebody who has never opened this app needs to know which screen leads to which. That is
      knowledge the navigation graph already holds — `CfoRoute.kt` and `CfoNavHost.kt` — but a
      sealed interface is not something you hand to a tester, a reviewer or anyone being shown the
      app. The document exists so that map is readable; this script exists so the *picture* of it
      cannot disagree with the *table* of it. The table is the source, the diagram is derived, and
      the build fails rather than printing a map that no longer matches.
What: a parser for the document's map table, an SVG drawn from those rows, and Chrome in headless
      mode to print the whole document. The Markdown renderer is imported from
      `build_screens_pdf.py` rather than copied — one renderer, two documents.
Result: `docs/screens/flow/map.svg` and `docs/screens/USER_FLOW.pdf`, from one command.
Changelog:
  2026-10-17 — Created, when the user flow was asked for as its own document.

Input:  `USER_FLOW.md` beside this script, the PNG baselines it references, and nothing else.
Output: the SVG and the PDF; prints the page count, the size and what it checked. Exit code 1 when
        the table and the document's sections disagree, or when a tool is missing.

Requires `magick` (ImageMagick 7) and `google-chrome`, exactly as `build_screens_pdf.py` does.
Nothing in Gradle or CI runs this.

    python3 docs/screens/build_user_flow_pdf.py
"""

from __future__ import annotations

import html
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path

from build_screens_pdf import MarkdownPage, Thumbnails

HERE = Path(__file__).resolve().parent
SOURCE = HERE / "USER_FLOW.md"
OUTPUT = HERE / "USER_FLOW.pdf"
MAP = HERE / "flow" / "map.svg"

# The two rows of the map table that are not screens: one is how a session begins, the other is a
# button that floats above the graph rather than living in it.
PSEUDO = ("Open the app", "The + button")
# The spine every session walks before it reaches the hub.
SPINE = ("Open the app", "App lock", "Onboarding", "Dashboard")
HUB = "Dashboard"
CAPTURE_ROOT = "The + button"


class MapTable:
    """The map table in `USER_FLOW.md`, parsed and sorted into the shapes the drawing needs.

    Why:  a diagram drawn by hand drifts from the prose beside it the first time a route changes —
          this repository has found that failure mode in five other places, which is why the
          picture here is generated. Parsing the table also makes the document checkable: a screen
          with a section and no row is unreachable, and a row naming a screen with no section is a
          row about something that does not exist.
    What: the rows, the node set, and five buckets — the entry spine, the hub's own destinations,
          the children hanging off those, the capture lane behind the **+** button, and the
          sideways links that break the tree.
    Result: `edges` covered exactly once by the five buckets, or a `ValueError` saying why not.
    Changelog: 2026-10-17 — Created for `USER_FLOW.md`.
    """

    ROW = re.compile(r"^\|(?P<frm>[^|]+)\|(?P<tap>[^|]+)\|(?P<to>[^|]+)\|\s*$")

    def __init__(self, source: Path) -> None:
        """Input: [source] — the Markdown document. Output: none; raises on a broken table."""
        self.source = source
        self.text = source.read_text(encoding="utf-8")
        self.edges = self._rows()
        self.sections = self._sections()
        self._check()
        self.spine = [e for e in self.edges if e[0] in SPINE and e[2] in SPINE]
        self.capture = self._capture()
        captured = {e[2] for e in self.capture}
        self.hub = [
            e for e in self.edges
            if e[0] == HUB and e[2] not in SPINE and e[2] not in captured
        ]
        self.level1 = list(dict.fromkeys(e[2] for e in self.hub))
        self.children = [
            e for e in self.edges
            if e[0] in self.level1 and e[2] not in self.level1 and e[2] not in SPINE
            and e[2] not in captured
        ]
        accounted = {id(e) for e in self.spine + self.capture + self.hub + self.children}
        self.sideways = [e for e in self.edges if id(e) not in accounted]

    def _rows(self) -> list[tuple[str, str, str]]:
        """Read the table that follows the `## The map` heading.

        Result: (from, tap, to) per row, in document order, with the header and the alignment row
                dropped. Input: none. Output: the list.
        """
        body = self.text.split("## The map", 1)
        if len(body) != 2:
            raise ValueError("USER_FLOW.md has no '## The map' section")
        rows: list[tuple[str, str, str]] = []
        for line in body[1].splitlines():
            if not line.startswith("|"):
                if rows:                      # the table has ended
                    break
                continue
            match = self.ROW.match(line)
            if match is None:
                continue
            cells = [match.group(g).strip() for g in ("frm", "tap", "to")]
            if cells[0] == "From" or set("".join(cells)) <= set("-: "):
                continue
            rows.append((cells[0], cells[1], cells[2]))
        if not rows:
            raise ValueError("the map table is empty")
        return rows

    def _sections(self) -> list[str]:
        """Result: the screen names the document has a section for, in order, as `## 7 · Name`."""
        return re.findall(r"^## \d+ · (.+)$", self.text, re.MULTILINE)

    def _check(self) -> None:
        """Fail when the table and the sections disagree.

        Why:    these are the two failures that make the document wrong rather than untidy: a
                screen nothing routes to, and a route to a screen that is not written up. Both are
                silent in a Markdown file and obvious here.
        Result: returns, or raises `ValueError` naming the screens. Input: none. Output: none.
        """
        nodes = {e[0] for e in self.edges} | {e[2] for e in self.edges}
        screens = nodes - set(PSEUDO)
        documented = set(self.sections)
        if screens - documented:
            raise ValueError(f"routed to but never written up: {sorted(screens - documented)}")
        if documented - screens:
            raise ValueError(f"written up but unreachable: {sorted(documented - screens)}")

    def _capture(self) -> list[tuple[str, str, str]]:
        """Result: the **+** button's edges and everything downstream of it, as a lane."""
        lane = [e for e in self.edges if e[0] == CAPTURE_ROOT]
        front = {e[2] for e in lane}
        return lane + [e for e in self.edges if e[0] in front]

    def child_map(self) -> dict[str, list[tuple[str, str]]]:
        """Result: for each of the hub's destinations, the (name, tap) pairs hanging off it."""
        out: dict[str, list[tuple[str, str]]] = {n: [] for n in self.level1}
        for frm, tap, to in self.children:
            out.setdefault(frm, []).append((to, tap))
        return out

    def summary(self) -> str:
        """Result: one line saying what was parsed, for the build log."""
        return (
            f"{len(self.edges)} rows · {len(self.sections)} screens · "
            f"spine {len(self.spine)} · hub {len(self.hub)} · children {len(self.children)} · "
            f"capture {len(self.capture)} · sideways {len(self.sideways)}"
        )


class MapDrawing:
    """The map table, drawn as one portrait SVG.

    Why:  a graph-drawing library would lay 27 nodes out by force and produce something nobody can
          follow; the shape of this app is known — a spine into a hub, a shelf of twelve, a few
          leaves, and one lane that floats above all of it — so the drawing states that shape
          instead of discovering it. Every box and every arrow comes from a row of the table.
    What: five bands, top to bottom: how a session starts, the hub and its twelve destinations
          with their leaves nested, the capture lane, the sideways links, and a footer.
    Result: an SVG string, written to `flow/map.svg`.
    Changelog: 2026-10-17 — Created for `USER_FLOW.md`.
    """

    W = 1000
    INK = "#15201d"
    TEAL = "#0b4f45"
    RULE = "#b9ccc7"
    FILL = "#eef3f1"
    HEAD = "#e4efec"
    MUTED = "#4d6660"

    def __init__(self, table: MapTable) -> None:
        """Input: [table] — the parsed map. Output: none."""
        self.table = table
        self.parts: list[str] = []
        self.y = 0

    # — drawing primitives ————————————————————————————————————————————————

    def box(self, x: int, y: int, w: int, h: int, fill: str = "#ffffff", dash: str = "") -> None:
        """Result: a rounded rectangle is added. Input: position, size, fill, optional dash."""
        stroke = f' stroke-dasharray="{dash}"' if dash else ""
        self.parts.append(
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="9" fill="{fill}" '
            f'stroke="{self.RULE}" stroke-width="1.4"{stroke}/>'
        )

    def text(
        self, x: int, y: int, body: str, size: int = 17,
        weight: str = "normal", fill: str | None = None, anchor: str = "start",
    ) -> None:
        """Result: one line of text is added. Input: position, string, and type settings."""
        self.parts.append(
            f'<text x="{x}" y="{y}" font-family="DejaVu Sans, sans-serif" font-size="{size}" '
            f'font-weight="{weight}" fill="{fill or self.INK}" text-anchor="{anchor}">'
            f"{html.escape(body)}</text>"
        )

    def arrow(self, x1: int, y1: int, x2: int, y2: int, dash: str = "") -> None:
        """Result: a straight arrow is added. Input: the two ends, and an optional dash pattern."""
        stroke = f' stroke-dasharray="{dash}"' if dash else ""
        self.parts.append(
            f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{self.TEAL}" '
            f'stroke-width="1.8" marker-end="url(#tip)"{stroke}/>'
        )

    # — bands ——————————————————————————————————————————————————————————————

    def band_title(self, label: str) -> None:
        """Result: a small all-caps band heading is added and `y` advances past it."""
        self.y += 34
        self.text(0, self.y, label.upper(), size=14, weight="bold", fill=self.MUTED)
        self.y += 12

    def entry(self) -> None:
        """Draw the spine: how a session starts, and the one way back into onboarding.

        Why:    the first thing a stranger asks is "what do I see when I open it?", and the answer
                depends on whether a profile exists. Both paths are rows in the table, so both are
                drawn — the straight chain for a first run, the curve above it for every launch
                after, and the dashed curve below for the only way back into onboarding.
        Result: the band is drawn. Input: none. Output: none.
        """
        self.band_title("how a session starts")
        top = self.y + 76          # room for the curve that arcs above the row
        # Only the spine the table actually has: drawing a fixed four would let the picture claim
        # a screen the rows no longer mention, which is the one thing this generator exists to stop.
        present = {e[0] for e in self.table.spine} | {e[2] for e in self.table.spine}
        names = [n for n in SPINE if n in present]
        width, gap = 212, 50
        xs = [i * (width + gap) for i in range(len(names))]
        for name, bx in zip(names, xs):
            fill = self.HEAD if name == HUB else (self.FILL if name in PSEUDO else "#ffffff")
            self.box(bx, top, width, 52, fill=fill)
            self.text(bx + width // 2, top + 33, name, size=18, weight="bold", anchor="middle")
        for i in range(len(names) - 1):
            self.arrow(xs[i] + width + 5, top + 26, xs[i + 1] - 7, top + 26)

        if "Onboarding" not in names:        # no first-run step, so neither curve has anything to say
            self.y = top + 90
            return
        lock, dash = xs[names.index("App lock")] + width // 2, xs[names.index(HUB)] + width // 2
        self.parts.append(
            f'<path d="M {lock} {top - 2} C {lock + 40} {top - 66}, {dash - 40} {top - 66}, '
            f'{dash} {top - 4}" fill="none" stroke="{self.TEAL}" stroke-width="1.8" '
            f'marker-end="url(#tip)"/>'
        )
        self.text((lock + dash) // 2, top - 54, "every launch after the first",
                  size=14, fill=self.TEAL, anchor="middle")
        onb = xs[names.index("Onboarding")] + width // 2
        self.parts.append(
            f'<path d="M {dash} {top + 54} C {dash - 40} {top + 106}, {onb + 40} {top + 106}, '
            f'{onb} {top + 56}" fill="none" stroke="{self.MUTED}" stroke-width="1.6" '
            f'stroke-dasharray="5 4" marker-end="url(#tipGrey)"/>'
        )
        self.text((onb + dash) // 2, top + 132, "Exit demo, on the sample-data banner",
                  size=14, fill=self.MUTED, anchor="middle")

        notes = [
            "The lock appears only if a PIN is set. It is drawn over whatever is behind it, so "
            "unlocking lands you there — not on a screen of its own.",
            "Onboarding is the first screen on a fresh install only. Finish it, or take the "
            "sample data, and the app opens on the dashboard from then on.",
            "The widget and every notification open the app, not a screen: they all land on the "
            "dashboard.",
        ]
        for row, note in enumerate(notes):
            self.text(0, top + 168 + 22 * row, "\u00b7 " + note, size=14, fill=self.MUTED)
        self.y = top + 168 + 22 * len(notes)

    def hub(self) -> None:
        """Draw the hub and its twelve destinations, with each one's leaves nested inside it.

        Why:    twelve equally weighted links is the honest shape of the dashboard today, and the
                drawing should say so rather than flatter it — finding 6 in the document is about
                exactly this. Nesting the leaves inside their parent is what keeps a reader from
                having to trace twelve lines across a page, and pairing the columns row by row
                keeps the reading order left-to-right rather than down one side.
        Result: the band is drawn. Input: none. Output: none.
        """
        self.band_title(f"the hub — {len(self.table.level1)} destinations, one tap each")
        top = self.y + 10
        self.box(0, top, self.W, 48, fill=self.HEAD)
        self.text(16, top + 31, "Dashboard", size=19, weight="bold", fill=self.TEAL)
        self.text(
            self.W - 16, top + 31,
            "the screen the app opens on — everything below is one tap from here",
            size=14, fill=self.MUTED, anchor="end",
        )
        children = self.table.child_map()
        taps = {e[2]: e[1] for e in self.table.hub}
        col_w = (self.W - 40) // 2
        names = self.table.level1
        y = top + 68
        for index in range(0, len(names), 2):
            pair = names[index:index + 2]
            height = max(56 + 22 * len(children.get(n, [])) for n in pair)
            for column, name in enumerate(pair):
                x = column * (col_w + 40)
                self.box(x, y, col_w, height)
                self.text(x + 14, y + 26, name, size=17, weight="bold")
                self.text(x + 14, y + 45, self.clean(taps.get(name, "")), size=13, fill=self.MUTED)
                for row, (kid, tap) in enumerate(children.get(name, [])):
                    base = y + 68 + 22 * row
                    self.text(x + 28, base, f"\u21b3 {kid}", size=14, fill=self.TEAL)
                    self.text(x + col_w - 14, base, self.clean(tap), size=12.5,
                              fill=self.MUTED, anchor="end")
            y += height + 14
        self.y = y - 8

    def lane(self) -> None:
        """Draw the capture lane — the **+** button and the two screens behind it.

        Why:    the button is not on any screen: it floats over all of them, so a tree drawn from
                the hub cannot hold it. Giving it its own lane is the honest way to say "from
                anywhere", and it puts the two automated ways of capturing a payment where a
                reader can see that neither has an entry of its own.
        Result: the band is drawn. Input: none. Output: none.
        """
        self.band_title("the + button — from every screen")
        top = self.y + 10
        lane = self.table.capture
        front = next((e[2] for e in lane if e[0] == CAPTURE_ROOT), "Add transaction")
        leaves = [(e[2], e[1]) for e in lane if e[0] == front]
        height = max(74, 24 + 32 * len(leaves))
        self.box(0, top, self.W, height, fill=self.FILL, dash="7 5")
        middle = top + height // 2
        self.text(18, middle - 6, CAPTURE_ROOT, size=17, weight="bold")
        self.text(18, middle + 14, "floats over every screen except onboarding", size=13, fill=self.MUTED)
        self.text(18, middle + 32, "and the capture form itself", size=13, fill=self.MUTED)
        self.box(330, middle - 20, 220, 40, fill="#ffffff")
        self.text(344, middle + 6, front, size=17, weight="bold")
        self.arrow(300, middle, 322, middle)
        for row, (leaf, tap) in enumerate(leaves):
            y = top + 16 + 32 * row
            self.box(620, y, 380, 26, fill="#ffffff")
            self.text(634, y + 18, leaf, size=14, weight="bold")
            self.text(986, y + 18, self.clean(tap), size=12.5, fill=self.MUTED, anchor="end")
            self.arrow(558, middle, 612, y + 13)
        self.y = top + height + 6

    def sideways(self) -> None:
        """Draw the links that break the tree — a screen reaching another screen of its own rank.

        Why:    these three rows are the app's only sideways navigation, and they are the part of
                the design that works best: the link hangs off the step that needs it. A tree
                drawing would hide them, so they get their own band and a dashed arrow.
        Result: the band is drawn. Input: none. Output: none.
        """
        rows = self.table.sideways
        if not rows:
            return
        self.band_title("sideways — a screen that opens another screen of the same rank")
        top = self.y + 10
        height = 16 + 28 * len(rows)
        self.box(0, top, self.W, height, fill="#ffffff", dash="7 5")
        for row, (frm, tap, to) in enumerate(rows):
            y = top + 30 + 28 * row
            self.text(18, y, frm, size=15, weight="bold")
            self.text(300, y, "⇢", size=16, fill=self.MUTED)
            self.text(330, y, to, size=15, weight="bold", fill=self.TEAL)
            self.text(520, y, self.clean(tap), size=13, fill=self.MUTED)
        self.y = top + height + 6

    def footer(self) -> None:
        """Result: the closing line is added — what the picture is, and what drew it."""
        self.y += 36
        screens = len(self.table.sections)
        self.text(
            0, self.y,
            f"{screens} screens. Every box is a place you can be; every arrow is something you tap. "
            "Drawn from the table that follows.",
            size=14, fill=self.MUTED,
        )
        self.y += 10

    @staticmethod
    def clean(tap: str) -> str:
        """Result: a tap label with the Markdown bold marks stripped, for use as SVG text."""
        return re.sub(r"\*\*([^*]+)\*\*", r"\1", tap)

    def render(self) -> str:
        """Draw every band and close the SVG.

        Result: the SVG source. Input: none. Output: a string.
        """
        self.entry()
        self.hub()
        self.lane()
        self.sideways()
        self.footer()
        height = self.y + 10
        head = (
            f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.W} {height}" '
            f'width="{self.W}" height="{height}">'
            "<defs>"
            f'<marker id="tip" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" '
            f'markerHeight="7" orient="auto-start-reverse">'
            f'<path d="M 0 1 L 9 5 L 0 9 z" fill="{self.TEAL}"/></marker>'
            f'<marker id="tipGrey" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" '
            f'markerHeight="7" orient="auto-start-reverse">'
            f'<path d="M 0 1 L 9 5 L 0 9 z" fill="{self.MUTED}"/></marker>'
            "</defs>"
            f'<rect width="{self.W}" height="{height}" fill="#ffffff"/>'
        )
        return head + "".join(self.parts) + "</svg>"


STYLE = """
@page { size: A4; margin: 13mm 13mm 15mm; }
* { box-sizing: border-box; }
body {
  font-family: "DejaVu Serif", Georgia, serif; font-size: 10pt; line-height: 1.45;
  color: #15201d; margin: 0;
}
h1 { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 22pt; margin: 0 0 6pt; color: #0b4f45; }
h2 {
  font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 13pt; color: #0b4f45;
  margin: 0 0 5pt; padding-bottom: 3pt; border-bottom: 1.5pt solid #0b4f45; break-after: avoid;
}
h3 { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 10.5pt; margin: 9pt 0 3pt; break-after: avoid; }
p { margin: 0 0 5pt; orphans: 3; widows: 3; }
ul { margin: 0 0 8pt 14pt; padding: 0; }
li { margin-bottom: 3pt; }
code { font-family: "DejaVu Sans Mono", monospace; font-size: 8.4pt; background: #eef3f1; padding: 0 2px; }
pre { background: #eef3f1; padding: 7pt; font-size: 8pt; break-inside: avoid; }
pre code { background: none; padding: 0; }
table { border-collapse: collapse; width: 100%; margin: 0 0 9pt; font-size: 8.4pt; }
th, td { border: 0.5pt solid #b9ccc7; padding: 3.2pt 5pt; text-align: left; vertical-align: top; }
th { background: #e4efec; font-family: "DejaVu Sans", Helvetica, sans-serif; }
tr { break-inside: avoid; }
figure { margin: 0; }

/* A screen's page is a card: the render floated at the left, the prose flowing beside it. Three
   fit a page, which is what lets a reader compare a screen with the one before it. */
section.screen { padding: 7pt 0 2pt; border-top: 0.6pt solid #cfdedb; }
/* Only a screen's card is held together: the prose sections and the map are longer than a page
   between them, and telling the printer not to break those just pushes white space around. */
section.screen:has(.shots img[src$=".png"]) { break-inside: avoid; }
section.screen::after { content: ""; display: block; clear: both; }
section.screen:first-of-type { border-top: none; }
.shots { float: left; width: 40mm; margin: 0 6mm 3pt 0; }
.shots figure { text-align: center; }
.shots img { width: 40mm; border: 0.5pt solid #c8d8d4; }
.shots figcaption {
  font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7pt; color: #4d6660; margin-top: 2.5pt;
}
/* The map is the one picture that needs a page of its own. */
section.screen:has(.shots img[src$=".svg"]) { break-before: page; }
section.screen .shots:has(img[src$=".svg"]) { float: none; width: 100%; margin: 6pt 0 0; break-inside: avoid; }
/* The map is taller than it is wide, so it is fitted to the page rather than to the column —
   a full-width SVG of this shape would be taller than A4 and print as a blank page. */
.shots img[src$=".svg"] { width: auto; max-width: 100%; max-height: 243mm; border: none; }

/* A journey: the screens in the order a person meets them, with arrows between. */
.journey { display: flex; align-items: flex-start; gap: 3pt; margin: 5pt 0 7pt; break-inside: avoid; }
.journey .step { width: 25mm; text-align: center; }
.journey .step img { width: 25mm; border: 0.5pt solid #c8d8d4; }
.journey .step figcaption {
  font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 6.6pt; color: #4d6660; margin-top: 2pt;
}
.journey .note {
  font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7.4pt; color: #4d6660;
  background: #eef3f1; border: 0.5pt solid #c8d8d4; border-radius: 3pt; padding: 4pt 3pt; margin-top: 14mm;
}
.journey .arrow {
  font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 13pt; color: #0b4f45; margin-top: 16mm;
}
.cover { break-after: page; padding-top: 44mm; }
.cover h1 { font-size: 30pt; border: none; }
.cover .sub { font-size: 12pt; color: #37514b; margin-top: 8pt; }
.cover .meta { margin-top: 18mm; font-size: 9pt; color: #4d6660; }
"""

COVER = (
    '<section class="cover"><h1>Who goes where</h1>'
    '<p class="sub">Every screen in AI Personal CFO, how a person reaches it, '
    "and where they can go next.</p>"
    '<p class="meta">Written for somebody who has never opened the app. Every arrow is read off '
    "the navigation graph in <code>:app</code>; every tap is quoted from the app's own strings; "
    "every picture is a screenshot baseline the build checks (ADR-0082). The map is drawn from the "
    "table in the document, so the two cannot disagree.<br>"
    "Rebuild with <code>python3 docs/screens/build_user_flow_pdf.py</code>.</p></section>"
)


def build() -> int:
    """Check the document, draw the map, print the PDF.

    Result: 0 on success; 1 when the table disagrees with the sections, a tool is missing, or
            Chrome fails. Input: none. Output: an exit code, `flow/map.svg` and `USER_FLOW.pdf`.
    """
    if not SOURCE.exists():
        print(f"missing {SOURCE}", file=sys.stderr)
        return 1
    for tool in ("magick", "google-chrome"):
        if shutil.which(tool) is None:
            print(f"{tool} is not installed — see this script's docstring", file=sys.stderr)
            return 1

    try:
        table = MapTable(SOURCE)
    except ValueError as error:
        print(f"USER_FLOW.md: {error}", file=sys.stderr)
        return 1
    print(f"checked {table.summary()}")

    MAP.parent.mkdir(parents=True, exist_ok=True)
    MAP.write_text(MapDrawing(table).render(), encoding="utf-8")
    print(f"drew   {MAP.relative_to(HERE.parent.parent)}")

    with tempfile.TemporaryDirectory(prefix="cfo-user-flow-") as tmp:
        workdir = Path(tmp)
        body = MarkdownPage(SOURCE, Thumbnails(workdir)).render()
        page = (
            "<!doctype html><html><head><meta charset='utf-8'>"
            "<title>Who goes where — AI Personal CFO</title>"
            f"<style>{STYLE}</style></head><body>{COVER}{body}</body></html>"
        )
        html_path = workdir / "user-flow.html"
        html_path.write_text(page, encoding="utf-8")
        result = subprocess.run(
            [
                "google-chrome",
                "--headless=new",
                "--disable-gpu",
                "--no-sandbox",
                "--virtual-time-budget=20000",
                "--no-pdf-header-footer",
                f"--print-to-pdf={OUTPUT}",
                html_path.as_uri(),
            ],
            capture_output=True,
            text=True,
        )
        if result.returncode != 0 or not OUTPUT.exists():
            print(result.stderr.strip()[-2000:], file=sys.stderr)
            return 1

    size_mb = OUTPUT.stat().st_size / (1024 * 1024)
    raw = OUTPUT.read_bytes()
    pages = raw.count(b"/Type /Page\n") or raw.count(b"/Type/Page")
    print(f"wrote  {OUTPUT}  ({size_mb:.1f} MB, ~{pages} pages)")
    return 0


if __name__ == "__main__":
    raise SystemExit(build())
