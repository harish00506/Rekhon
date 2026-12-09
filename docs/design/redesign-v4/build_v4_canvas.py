#!/usr/bin/env python3
"""Build `v4-canvas.html` — every v4 screen on one surface, with the wires between them.

Why:  `v4-flow.html` argues the flow as a table and a drawn map; `v4-prototype.html` lets you
      walk it one screen at a time. Neither answers the question a reader asks first — *show me
      all of it at once, and show me what connects to what*. That is the prototype view of a
      design tool, and nothing in this folder had it.
What: the 34 mockups placed on a pannable, zoomable canvas in eight named groups, every one of
      the flow's routes drawn as a connector between two frames, and a selection that keeps only
      the routes touching one screen.
Result: `docs/design/redesign-v4/v4-canvas.html` — one self-contained file, no server, no network.

Changelog: 2026-10-24 — Created.

**The edges come from `build_v4_flow.py`**, exactly as the prototype's do, so this canvas cannot
draw a route the flow document does not list or miss one it does. What the canvas adds is
geometry — which group a screen sits in, and where each wire leaves and enters — and that lives
in `v4_canvas_geometry.py`. This file composes: it asks for the board and the wires, refuses the
build if a screen is unplaced, an edge resolves to nothing, or a frame would have no wire, and
otherwise inlines the mockups, both stylesheets and both scripts into one page.

Input:  the mockups, `v4-screens.css` and `canvas-src/` beside this script.
Output: the HTML; prints what it placed and drew. Exit 1 on any inconsistency.

    python3 docs/design/redesign-v4/build_v4_canvas.py
"""

from __future__ import annotations

import html
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_v4_flow import JOURNEYS, SCREENS  # noqa: E402
from build_v4_prototype import phone_markup  # noqa: E402
from v4_canvas_geometry import COLUMNS, GROUPS, PILLS, Board, Wires  # noqa: E402

DIR = Path(__file__).resolve().parent
SRC = DIR / "canvas-src"
OUT = DIR / "v4-canvas.html"


class Page:
    """Assembles the one output file.

    Why:    everything above produces a fragment; something has to decide the order they go in and
            inline the two stylesheets and the script so the result opens from a file path with no
            server and no network — the same promise the other files in this folder make.
    What:   the shell, the rail, the groups, the frames, the wires, and the data block.
    Result: `render()` returns the complete document.
    Input:  a Board and a Wires. Output: none; `render()` produces the string.
    Changelog: 2026-10-24 — Created.
    """

    def __init__(self, board: Board, wires: Wires) -> None:
        self.board, self.wires = board, wires

    def _rail(self) -> str:
        """The layers list, grouped the way the canvas is. Output: the rail's inner HTML."""
        out = []
        for name, _q, items, _cols in GROUPS:
            out.append(f"<h3>{html.escape(name)}</h3>")
            for key in items:
                if key is None:
                    continue
                title = PILLS[key][0] if key in PILLS else SCREENS[key][0]
                n = sum(1 for r in self.wires.rows
                        if not r["bad"] and key in (r["from"], r["to"]))
                out.append(f'<div class="it" data-key="{key}">{html.escape(title)}'
                           f'<em>{n}</em></div>')
        return "".join(out)

    def _frames(self) -> str:
        """Every group box and every frame. Output: the world's inner HTML, minus the wires."""
        out = []
        for b in self.board.boxes:
            out.append(f'<div class="group" style="left:{b["x"]}px;top:{b["y"]}px;'
                       f'width:{b["w"]}px;height:{b["h"]}px">'
                       f'<div class="gname"><b>{html.escape(b["name"])}</b> '
                       f'<i>{html.escape(b["question"])}</i></div></div>')
        for key, f in self.board.frames.items():
            title, where = PILLS.get(key) or SCREENS[key]
            body = (f'<div class="pillbody">{html.escape(title)}</div>' if key in PILLS
                    else phone_markup(key))
            out.append(
                f'<div class="frame" id="f-{key}" data-key="{key}" '
                f'style="left:{f["x"]}px;top:{f["y"]}px;width:{f["w"]}px;height:{f["h"]}px">'
                f'<div class="fname"><b>{html.escape(title)}</b> <i>{html.escape(where)}</i></div>'
                f'<div class="glass" style="width:{f["w"]}px;height:{f["h"]}px">{body}'
                f'<div class="num"></div><div class="hit"></div></div></div>')
        return "".join(out)

    def _data(self) -> str:
        """The JS data block. Output: a <script> body as a string."""
        frames = {}
        for key, f in self.board.frames.items():
            title, where = PILLS.get(key) or SCREENS[key]
            frames[key] = {"title": title, "where": where, "group": f["group"],
                           "x": f["x"], "y": f["y"], "w": f["w"], "h": f["h"]}
        edges = self.wires.data()
        index = {(e["from"], e["to"]): i for i, e in enumerate(edges)}
        journeys = []
        for title, steps, prose in JOURNEYS:
            keys = [s for s in steps if s and s in frames]
            found = [index[(a, b)] for a, b in zip(keys, keys[1:]) if (a, b) in index]
            journeys.append({"title": title, "steps": keys, "edges": found,
                             "prose": prose, "missing": max(0, len(keys) - 1 - len(found))})
        counts = {"screens": len(SCREENS), "edges": len(edges),
                  "drawn": sum(1 for e in edges if e["drawn"]),
                  "proposed": sum(1 for e in edges if not e["drawn"])}
        return ("const WORLD=" + json.dumps({"w": self.board.w, "h": self.board.h}) +
                ";\nconst FRAMES=" + json.dumps(frames) +
                ";\nconst EDGES=" + json.dumps(edges) +
                ";\nconst JOURNEYS=" + json.dumps(journeys) +
                ";\nconst COUNTS=" + json.dumps(counts) + ";")

    @staticmethod
    def _script() -> str:
        """The page's JavaScript, in the order the classes are constructed.

        Why:    the behaviour is split across two files to keep each one readable, and `App` in
                canvas.js constructs all three panel classes — so panels.js has to be inlined
                first. The order is here rather than implied by a directory listing.
        Result: one script body. Input: none. Output: a string.
        Changelog: 2026-10-24 — Created when canvas.js was split.
        """
        return "\n".join((SRC / name).read_text(encoding="utf-8")
                          for name in ("panels.js", "canvas.js"))

    def render(self) -> str:
        """The complete file. Input: none. Output: the HTML document as a string."""
        counts = json.loads(self._data().split("const COUNTS=")[1].rstrip(";"))
        return f"""<!doctype html>
<html lang="en" data-theme="light">
<head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>v4 &mdash; the whole app on one canvas</title>
<!-- Generated by build_v4_canvas.py from the edge list in build_v4_flow.py. Do not hand-edit:
     the wires are computed from the same table the flow document prints, and editing this file
     is how the two start disagreeing. -->
<style>
{(DIR / "v4-screens.css").read_text(encoding="utf-8")}
{(SRC / "canvas.css").read_text(encoding="utf-8")}
.pillbody {{
  width: 100%; height: 100%; display: flex; align-items: center; justify-content: center;
  background: #2f3a39; color: #dff3f2; border-radius: 10px; font-size: 20px; font-weight: 500;
  border: 2px dashed #5d6e6d; text-align: center; padding: 0 18px;
}}
</style></head>
<body>
<header class="bar">
  <h1>v4 &mdash; the instrument panel <span>&middot; {counts['screens']} screens,
    {counts['edges']} routes</span></h1>
  <input id="find" placeholder="Find a screen&hellip;" size="16">
  <div class="sp"></div>
  <div class="grp"><label>Wires</label>
    <div class="seg" id="filter">
      <button class="on" data-f="all">All</button>
      <button data-f="drawn">Drawn {counts['drawn']}</button>
      <button data-f="prop">Proposed {counts['proposed']}</button>
    </div>
    <button id="labels">Labels</button>
  </div>
  <div class="grp">
    <select id="jpick"></select>
    <button id="jprev" title="previous step">&larr;</button>
    <button id="jnext" title="next step">&rarr;</button>
  </div>
  <div class="grp">
    <button id="zout">&minus;</button><span class="zoom" id="zoom">100%</span>
    <button id="zin">+</button><button id="fit">Fit</button><button id="one">1:1</button>
  </div>
</header>
<nav id="rail">{self._rail()}</nav>
<main id="stage"><div id="world">{self._frames()}{self.wires.svg()}</div></main>
<aside id="insp"></aside>
<div id="map"><div class="in"></div></div>
<div id="legend">
  <span><i></i>drawn by a mockup</span><span><i class="p"></i>proposed, not drawn</span>
</div>
<script>
{self._data()}
{self._script()}
</script>
</body></html>
"""


def check(board: Board, wires: Wires) -> list[str]:
    """Everything that would make the canvas lie, as a list of complaints.

    Why:    a canvas that silently drops an arrow is worse than no canvas, because it looks
            complete. The three ways that can happen are all checkable.
    Result: an empty list when the canvas carries the whole flow. Input: the board and the wires.
    Output: a list of strings, one per problem.
    Changelog: 2026-10-24 — Created.
    """
    bad = []
    placed = [k for _n, _q, items, _c in GROUPS for k in items if k is not None]
    for key in SCREENS:
        if placed.count(key) != 1:
            bad.append(f"screen {key!r} appears {placed.count(key)} times in GROUPS, want 1")
    for key in placed:
        if key not in SCREENS and key not in PILLS:
            bad.append(f"GROUPS places {key!r}, which is neither a screen nor a pill")
    for row in wires.rows:
        if row["bad"]:
            bad.append(f"edge {row['bad'][0]!r} -> {row['bad'][1]!r} resolves to nothing on the canvas")
    touched = {k for r in wires.rows if not r["bad"] for k in (r["from"], r["to"])}
    for key in board.frames:
        if key not in touched:
            bad.append(f"{key!r} is on the canvas with no wire — it would read as unreachable")
    return bad


def build() -> int:
    """Write the file, after refusing to write a wrong one.

    Result: 0 and a summary, or 1 and the complaints. Input: none. Output: an exit code.
    Changelog: 2026-10-24 — Created.
    """
    board = Board()
    wires = Wires(board)
    problems = check(board, wires)
    if problems:
        print("v4-canvas: refusing to build —", file=sys.stderr)
        for p in problems:
            print(f"  · {p}", file=sys.stderr)
        return 1
    OUT.write_text(Page(board, wires).render(), encoding="utf-8")
    edges = wires.data()
    print(f"v4-canvas: {len(board.frames)} frames in {len(GROUPS)} groups, "
          f"{len(edges)} wires ({sum(1 for e in edges if e['drawn'])} drawn, "
          f"{sum(1 for e in edges if not e['drawn'])} proposed)")
    print(f"           canvas {board.w}x{board.h}px → {OUT.relative_to(DIR.parent.parent.parent)} "
          f"({OUT.stat().st_size // 1024} KB)")
    return 0


if __name__ == "__main__":
    sys.exit(build())
