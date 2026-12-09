#!/usr/bin/env python3
"""The vocabulary and the geometry of `v4-canvas.html`: what goes where, and how a wire gets there.

Why:  placing 36 nodes and routing 61 connectors is a different job from assembling an HTML file,
      and holding both in `build_v4_canvas.py` put that file over this project's 500-line limit.
      The seam is real: nothing here knows what HTML is, and nothing in the builder knows what a
      bezier is.
What: the group table and the layout constants, the two helpers that resolve an edge's prose
      endpoints, `Board` (frames and group boxes as absolute rectangles) and `Wires` (a side per
      end, anchors fanned along it, and the SVG layer).
Result: the builder imports all of it and composes the page.
Changelog: 2026-10-24 — Split out of build_v4_canvas.py.

Input:  `build_v4_flow.EDGES` and `SCREENS`, which stay the single source of the flow.
Output: none at import — the two classes are constructed by `build_v4_canvas.build()`.
"""

from __future__ import annotations

import html
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from build_v4_flow import EDGES, SCREENS, TABS  # noqa: E402


TITLE_TO_KEY = {title: key for key, (title, _) in SCREENS.items()}
TAB_ROOT = {tab: root for tab, root, _q, _inside in TABS}

# The two sources in the edge list that are not screens: an app being opened, and a button that
# lives on top of whatever screen you are on. Both get a node, because a route drawn from nowhere
# is not a route.
PILLS = {
    "_entry": ("Open the app", "the icon, the widget, or a notification"),
    "_plus": ("The + button", "on top of every tab"),
}
PILL_OF_TITLE = {"Open the app": "_entry", "The + button": "_plus"}

# The canvas is laid out in columns of groups, left to right, each group a grid of frames.
# (name, the question the group answers, the frames in reading order, columns)
# `None` is a deliberate hole in the grid, so a pill can have its row to itself.
#
# Why columns of groups rather than one strip: eight groups side by side make a canvas twice as
# wide as it is tall, and a screen is not. Stacking the four short groups in pairs squares the
# canvas up, so fitting the whole thing leaves the frames noticeably larger.
COLUMNS = [
    [("Getting in", "before the tabs exist", ["_entry", "lock", "onboarding"], 1),
     ("Home tab", "What needs me today?", ["home", "watchlist"], 1)],
    [("The + button", "the one control on every tab",
      ["_plus", None, "quickactions", "add", "receipt", "sms"], 2)],
    [("Money tab", "What do I have, and where did it go?",
      ["accounts", "account", "accountEditor", "txns", "categories", "holdings",
       "performance", "allocation", "opportunity", "vehicles"], 3)],
    [("Everywhere", "the top bar, from any tab", ["search", "alerts", "ask"], 1)],
    [("Plan tab", "What am I doing about it?",
      ["budgets", "goals", "goalDetail", "emergency", "order", "simulators", "advisor"], 3)],
    [("Reports tab", "Show me the record.", ["reports", "analysis"], 1),
     ("You tab", "What may it do, and what does it know?",
      ["settings", "consents", "erase", "help"], 2)],
]

GROUPS = [g for column in COLUMNS for g in column]

FW, FH = 360, 760          # a mockup, at the size it was drawn
PILL_W, PILL_H = 300, 96   # a node that is not a screen
GAP_X, GAP_Y = 60, 118     # between frames; the vertical gap carries the frame's name
PAD, TITLE_H = 34, 92      # inside a group box, and the band the top row's frame names need
GAP_G, MARGIN = 150, 150   # between groups (a group's name hangs in this gap), and around the canvas


def resolve(title: str) -> str | None:
    """Turn an edge endpoint's prose name into the key of a node on this canvas.

    Why:    the flow table names a source three different ways — by screen title, by the tab whose
            segment strip carries the tap ("Plan"), and by something that is not a screen at all
            ("The + button"). A canvas has to put an arrow somewhere for all three.
    Result: the node key, or None when nothing on the canvas can carry the edge — which the build
            treats as a failure rather than dropping the arrow.
    Input:  [title] — the `from` or `to` of an edge, as the flow document writes it.
    Output: a key into FRAMES, or None.
    Changelog: 2026-10-24 — Created.
    """
    if title in TITLE_TO_KEY:
        return TITLE_TO_KEY[title]
    if title in PILL_OF_TITLE:
        return PILL_OF_TITLE[title]
    return TAB_ROOT.get(title)


def plain(markup: str) -> str:
    """Strip the flow document's inline HTML out of a tap label.

    Why:    the labels are written for a printed table, with <b> and entities. A wire's label is
            SVG text, which has neither.
    Result: the same words as plain characters. Input: [markup]. Output: a string.
    Changelog: 2026-10-24 — Created.
    """
    return html.unescape(re.sub(r"<[^>]+>", "", markup)).strip()

class Board:
    """Where every frame sits on the canvas.

    Why:    an automatic graph layout of 34 phone frames produces something no one can read; the
            app's own structure — five tabs, a gate in front of them, a button over all of them —
            is a better layout than any force-directed one, and it is already written down.
    What:   turns COLUMNS into absolute rectangles for each group box and each frame, with rows
            sized to the tallest thing in them so a pill does not reserve a phone's height.
    Result: `frames` and `boxes`, both in canvas pixels, and the world's total size.
    Input:  none — it reads GROUPS and the geometry constants.
    Output: none; it fills its own attributes.
    Changelog: 2026-10-24 — Created.
    """

    def __init__(self) -> None:
        self.frames: dict[str, dict] = {}
        self.boxes: list[dict] = []
        self._place()

    def _place(self) -> None:
        """Walk the columns left to right and the groups in each one top to bottom.

        Why:    a group's width is set by its column count and its height by its rows, so both
                are known before anything is drawn; the only decision left is where each group
                starts, and that is this method.
        Result: `frames`, `boxes` and the world's size. Input/Output: none.
        """
        x = MARGIN
        for column in COLUMNS:
            width = max(cols * FW + (cols - 1) * GAP_X + 2 * PAD for _n, _q, _i, cols in column)
            y = MARGIN
            for name, question, items, cols in column:
                rows = [items[i:i + cols] for i in range(0, len(items), cols)]
                heights = [max(self._size(k)[1] for k in row) for row in rows]
                height = sum(heights) + (len(rows) - 1) * GAP_Y + PAD * 2 + TITLE_H
                self.boxes.append({"name": name, "question": question,
                                   "x": x, "y": y, "w": width, "h": height})
                fy = y + TITLE_H + PAD
                for row, row_h in zip(rows, heights):
                    for col, key in enumerate(row):
                        if key is None:
                            continue
                        w, h = self._size(key)
                        self.frames[key] = {"x": x + PAD + col * (FW + GAP_X), "y": fy,
                                            "w": w, "h": h, "group": name}
                    fy += row_h + GAP_Y
                y += height + GAP_G
            x += width + GAP_G
        self.w = x - GAP_G + MARGIN
        self.h = max(box["y"] + box["h"] for box in self.boxes) + MARGIN

    @staticmethod
    def _size(key: str | None) -> tuple[int, int]:
        """A node's drawn size. Input: [key]. Output: (width, height) in canvas pixels."""
        if key is None:
            return (FW, 0)
        return (PILL_W, PILL_H) if key in PILLS else (FW, FH)


class Wires:
    """Every route in the flow, as a connector between two frames.

    Why:    the point of the canvas is the arrows; drawn badly they are worse than the table they
            replace. Two things make them readable: each one leaves the side of the frame that
            faces its target, and the several arrows leaving one side are fanned out along it
            rather than stacked on one point.
    What:   picks a side per end, spaces the anchors, and emits one SVG group per edge carrying a
            curve, an arrowhead, an origin dot, a fat invisible grab path and a label.
    Result: `svg()` returns the whole wire layer; `data()` returns what the page's JS needs.
    Input:  a Board, for the rectangles.
    Output: none; the two methods above produce the output.
    Changelog: 2026-10-24 — Created.
    """

    def __init__(self, board: Board) -> None:
        self.board = board
        self.rows = self._sides()
        self._anchors()

    def _sides(self) -> list[dict]:
        """Resolve every edge and choose which side of each frame it uses.

        Why:    a wire that leaves the left side to reach something on the right crosses its own
                frame. The decision is just geometry, so it is made once, here.
        Result: one dict per edge, with its two keys and two sides.
        Input:  none. Output: the list; raises SystemExit through the caller's check instead of
                guessing when an endpoint cannot be resolved.
        """
        rows = []
        for i, (frm, tap, to, drawn) in enumerate(EDGES):
            a, b = resolve(frm), resolve(to)
            if a is None or b is None or a not in self.board.frames or b not in self.board.frames:
                rows.append({"i": i, "from": a, "to": b, "bad": (frm, to)})
                continue
            ra, rb = self.board.frames[a], self.board.frames[b]
            dx = (rb["x"] + rb["w"] / 2) - (ra["x"] + ra["w"] / 2)
            if abs(dx) > 240:
                out_side, in_side = ("r", "l") if dx > 0 else ("l", "r")
            else:
                down = (rb["y"] + rb["h"] / 2) > (ra["y"] + ra["h"] / 2)
                out_side, in_side = ("b", "t") if down else ("t", "b")
            rows.append({"i": i, "from": a, "to": b, "tap": plain(tap), "raw": tap,
                         "drawn": drawn, "out": out_side, "in": in_side, "bad": None})
        return rows

    def _anchors(self) -> None:
        """Fan the wires sharing a side out along it, in the order their other end lies.

        Why:    six edges leaving Home's right side from one point is a bundle, not six routes.
        Result: every row gains `p0` and `p1`, the two end points. Input/Output: none.
        """
        for end, side_key in (("from", "out"), ("to", "in")):
            groups: dict[tuple[str, str], list[dict]] = {}
            for row in self.rows:
                if row["bad"]:
                    continue
                groups.setdefault((row[end], row[side_key]), []).append(row)
            for (key, side), members in groups.items():
                far = "to" if end == "from" else "from"
                axis = "y" if side in "lr" else "x"
                members.sort(key=lambda r: self.board.frames[r[far]][axis])
                for n, row in enumerate(members):
                    t = (n + 1) / (len(members) + 1)
                    row["p0" if end == "from" else "p1"] = self._point(key, side, t)

    def _point(self, key: str, side: str, t: float) -> tuple[float, float]:
        """A point a fraction [t] along one side of frame [key]. Output: (x, y)."""
        r = self.board.frames[key]
        if side == "r":
            return (r["x"] + r["w"], r["y"] + r["h"] * t)
        if side == "l":
            return (r["x"], r["y"] + r["h"] * t)
        if side == "b":
            return (r["x"] + r["w"] * t, r["y"] + r["h"])
        return (r["x"] + r["w"] * t, r["y"])

    @staticmethod
    def _curve(p0, p1, out_side, in_side) -> tuple[str, tuple[float, float]]:
        """A cubic bezier leaving and entering perpendicular to the two sides.

        Why:    a straight line between two frame edges enters at whatever angle the geometry
                gives and reads as a crossing rather than a connection; leaving perpendicular is
                what makes a connector look attached.
        Result: the `d` attribute and the curve's midpoint, where the label goes.
        Input:  the two points and the two sides. Output: (path, (mx, my)).
        """
        (x0, y0), (x1, y1) = p0, p1
        pull = max(70.0, min(300.0, (abs(x1 - x0) + abs(y1 - y0)) * 0.35))
        push = {"r": (pull, 0), "l": (-pull, 0), "b": (0, pull), "t": (0, -pull)}
        c0 = (x0 + push[out_side][0], y0 + push[out_side][1])
        c1 = (x1 - push[in_side][0], y1 - push[in_side][1])
        mid = ((x0 + 3 * c0[0] + 3 * c1[0] + x1) / 8, (y0 + 3 * c0[1] + 3 * c1[1] + y1) / 8)
        return (f"M{x0:.1f} {y0:.1f}C{c0[0]:.1f} {c0[1]:.1f} {c1[0]:.1f} {c1[1]:.1f} "
                f"{x1:.1f} {y1:.1f}"), mid

    @staticmethod
    def _head_angle(in_side: str) -> int:
        """Which way the arrowhead points, given the side the curve arrives on.

        Why:    the head is drawn once at the origin pointing along +x and then rotated, because
                it also has to be counter-scaled at every zoom, and one transform can do both.
        Result: degrees. Input: [in_side] — l, r, t or b. Output: an int.
        """
        return {"l": 0, "r": 180, "t": 90, "b": 270}[in_side]

    def svg(self) -> str:
        """The whole wire layer. Input: none. Output: the <svg> element as a string."""
        parts = [f'<svg id="wires" width="{self.board.w}" height="{self.board.h}" '
                 f'viewBox="0 0 {self.board.w} {self.board.h}">']
        for row in self.rows:
            if row["bad"]:
                continue
            d, (mx, my) = self._curve(row["p0"], row["p1"], row["out"], row["in"])
            label = row["tap"] if len(row["tap"]) <= 54 else row["tap"][:52] + "…"
            width = len(label) * 7.1 + 18
            (x0, y0), (x1, y1) = row["p0"], row["p1"]
            parts.append(
                f'<g class="edge{"" if row["drawn"] else " prop"}" data-i="{row["i"]}">'
                f'<path class="grab" d="{d}"/>'
                f'<path class="halo" d="{d}" vector-effect="non-scaling-stroke"/>'
                f'<path class="w" d="{d}" vector-effect="non-scaling-stroke"/>'
                f'<g class="cap" style="--x:{x1:.1f};--y:{y1:.1f};'
                f'--r:{self._head_angle(row["in"])}deg">'
                f'<path class="head" d="M0 0L-11 6L-11 -6Z"/></g>'
                f'<g class="cap" style="--x:{x0:.1f};--y:{y0:.1f};--r:0deg">'
                f'<circle class="dot" r="4.5"/></g>'
                f'<g class="tip" style="--x:{mx:.1f};--y:{my:.1f};--r:0deg">'
                f'<rect x="{-width / 2:.1f}" y="-13" width="{width:.1f}" height="26"/>'
                f'<text x="0" y="4.5" text-anchor="middle">{html.escape(label)}</text>'
                f'</g></g>')
        parts.append("</svg>")
        return "".join(parts)

    def data(self) -> list[dict]:
        """The edge list the page's JS filters and lists. Output: one dict per drawn edge."""
        return [{"from": r["from"], "to": r["to"], "tap": r["raw"], "drawn": r["drawn"]}
                for r in self.rows if not r["bad"]]
