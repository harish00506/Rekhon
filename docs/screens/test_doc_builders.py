#!/usr/bin/env python3
"""Tests for the two document builders in this directory.

Why:  `build_user_flow_pdf.py` claims something strong — that the map picture cannot disagree with
      the map table, because a disagreement fails the build. A claim like that is worth exactly as
      much as the check behind it, so the check is tested here: a screen routed to but never
      written up, and a screen written up but routed to by nothing, must both raise. The rest of
      these cover the two pieces of `build_screens_pdf.py` that `USER_FLOW.md` added — journey
      strips and wrapped list items — because `SCREENS.md` does not exercise either.
What: plain `unittest`, no dependencies, no network, no Chrome. Documents are built in a temporary
      directory so nothing here touches the real ones.
Result: `python3 -m unittest discover docs/screens` passes, or names what broke.
Changelog: 2026-10-17 — Created with the user-flow document.

Input:  none. Output: an exit code.

    python3 docs/screens/test_doc_builders.py
"""

from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from build_screens_pdf import MarkdownPage, Thumbnails  # noqa: E402
from build_user_flow_pdf import MapDrawing, MapTable  # noqa: E402

# A map small enough to read in one glance and shaped like the real one: a spine, a hub with two
# destinations, one leaf, the floating button, and one sideways link.
DOCUMENT = """# Test

## The map

| From | What the user taps | To |
|------|--------------------|----|
| Open the app | the launcher icon | App lock |
| App lock | the PIN | Dashboard |
| Dashboard | **Your accounts** | Accounts |
| Dashboard | **Settings** | Settings |
| Accounts | **Edit account** | Account editor |
| The + button | the **+** button | Add transaction |
| Add transaction | **Scan a receipt** | Receipt review |
| Settings | **Back to your accounts** | Accounts |

## 1 · App lock

## 2 · Dashboard

## 3 · Accounts

## 4 · Settings

## 5 · Account editor

## 6 · Add transaction

## 7 · Receipt review
"""


def write(text: str) -> Path:
    """Result: [text] written to a new temporary Markdown file, whose path is returned."""
    handle = tempfile.NamedTemporaryFile("w", suffix=".md", delete=False, encoding="utf-8")
    handle.write(text)
    handle.close()
    return Path(handle.name)


class MapTableTest(unittest.TestCase):
    """The parser and, more importantly, the check that makes the document trustworthy."""

    def setUp(self) -> None:
        """Input: none. Output: none — parses the sample document for each test."""
        self.table = MapTable(write(DOCUMENT))

    def test_reads_every_row_once(self) -> None:
        """Result: all eight rows are parsed, header and alignment row dropped."""
        self.assertEqual(len(self.table.edges), 8)
        self.assertEqual(self.table.edges[0], ("Open the app", "the launcher icon", "App lock"))

    def test_every_edge_lands_in_exactly_one_bucket(self) -> None:
        """Why: an edge in no bucket is an arrow the drawing silently omits."""
        buckets = (
            self.table.spine + self.table.hub + self.table.children
            + self.table.capture + self.table.sideways
        )
        self.assertEqual(len(buckets), len(self.table.edges))
        self.assertEqual({id(e) for e in buckets}, {id(e) for e in self.table.edges})

    def test_sorts_the_edges_by_what_they_are(self) -> None:
        """Result: the spine, the hub's own links, a leaf, the capture lane and one sideways link."""
        self.assertEqual(self.table.level1, ["Accounts", "Settings"])
        self.assertEqual([e[2] for e in self.table.children], ["Account editor"])
        self.assertEqual([e[2] for e in self.table.capture], ["Add transaction", "Receipt review"])
        self.assertEqual(self.table.sideways, [("Settings", "**Back to your accounts**", "Accounts")])

    def test_rejects_a_screen_with_no_section(self) -> None:
        """Why: a route to a screen nobody wrote up is the document's first failure mode."""
        broken = DOCUMENT.replace("## 7 · Receipt review\n", "")
        with self.assertRaises(ValueError) as caught:
            MapTable(write(broken))
        self.assertIn("Receipt review", str(caught.exception))

    def test_rejects_a_section_nothing_routes_to(self) -> None:
        """Why: a screen with a page and no way in is the document's second failure mode."""
        broken = DOCUMENT + "\n## 8 · Orphan\n"
        with self.assertRaises(ValueError) as caught:
            MapTable(write(broken))
        self.assertIn("Orphan", str(caught.exception))

    def test_rejects_a_document_with_no_map(self) -> None:
        """Result: a clear error rather than an empty picture."""
        with self.assertRaises(ValueError):
            MapTable(write("# Test\n\n## Something else\n"))


class MapDrawingTest(unittest.TestCase):
    """The drawing — checked for the things a reader would notice, not for pixels."""

    def setUp(self) -> None:
        """Input: none. Output: none — draws the sample map once."""
        self.svg = MapDrawing(MapTable(write(DOCUMENT))).render()

    def test_every_screen_is_named_in_the_picture(self) -> None:
        """Why: a box missing from the drawing is exactly the drift this generator exists to stop."""
        for name in ("App lock", "Dashboard", "Accounts", "Settings", "Account editor",
                     "Add transaction", "Receipt review"):
            drawn = f">{name}<" in self.svg or f">\u21b3 {name}<" in self.svg
            self.assertTrue(drawn, f"{name} is missing from the map")

    def test_is_a_closed_svg_with_its_arrowheads(self) -> None:
        """Result: a document Chrome can print, with both markers defined."""
        self.assertTrue(self.svg.startswith("<svg "))
        self.assertTrue(self.svg.endswith("</svg>"))
        self.assertIn('id="tip"', self.svg)
        self.assertIn('id="tipGrey"', self.svg)

    def test_draws_only_the_spine_the_table_has(self) -> None:
        """Why: the sample map has no onboarding row, so the picture must not invent the box."""
        self.assertNotIn(">Onboarding<", self.svg)
        self.assertNotIn("Exit demo", self.svg)

    def test_strips_the_bold_marks_from_a_tap_label(self) -> None:
        """Why: `**Settings**` is Markdown; SVG text would print the asterisks."""
        self.assertIn(">Settings<", self.svg)
        self.assertNotIn("**", self.svg)


class RendererTest(unittest.TestCase):
    """The two additions `USER_FLOW.md` needed from the shared Markdown renderer."""

    def page(self, text: str) -> str:
        """Result: [text] rendered to HTML by the shared renderer. Input: the Markdown."""
        source = write(text)
        with tempfile.TemporaryDirectory() as tmp:
            return MarkdownPage(source, Thumbnails(Path(tmp))).render()

    def test_a_journey_step_with_no_picture_still_appears(self) -> None:
        """Why: "the app closes" is a step on a real path and has no screen to show."""
        html = self.page("## J\n\n*Flow:* [Missing](nowhere.png) > the app closes\n")
        self.assertIn('class="journey"', html)
        self.assertIn("the app closes", html)
        self.assertIn("Missing", html)

    def test_a_journey_puts_an_arrow_between_steps(self) -> None:
        """Result: two steps, one arrow — not an arrow after the last step."""
        html = self.page("## J\n\n*Flow:* one > two > three\n")
        self.assertEqual(html.count('class="arrow"'), 2)

    def test_a_wrapped_list_item_stays_one_item(self) -> None:
        """Why: a wrapped bullet used to lose its marker, and any bold straddling the break."""
        html = self.page("## L\n\n- **A tap** is quoted in bold, like\n  **Your budgets**, above.\n")
        self.assertEqual(html.count("<li>"), 1)
        self.assertEqual(html.count("<strong>"), 2)
        self.assertNotIn("<p>", html)

    def test_two_bullets_stay_two_items(self) -> None:
        """Result: the continuation rule does not swallow the next bullet."""
        html = self.page("## L\n\n- one\n- two\n")
        self.assertEqual(html.count("<li>"), 2)


if __name__ == "__main__":
    unittest.main(verbosity=2)
