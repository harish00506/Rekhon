"""Tests for v5's builders and its child test.

Why:  the child test is what the build loop stops on; if it can pass a bad screen, every "0 FAIL" it
      printed means nothing. These pin each rule to a case that must fail and a case that must pass.
What: plain `unittest` (the repo's convention for doc builders, see docs/screens/test_doc_builders.py),
      no Chrome, no network. Covers Parts, the Screen data, ChildTest and Document.
Result: `python3 -m unittest discover docs/design/redesign-v5` passes, or names what broke.
Changelog: 2026-10-31 — Created.
"""
import re
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))

from check_v5 import MAX_TITLE_WORDS, ChildTest  # noqa: E402
from v5_doc import Document  # noqa: E402
from v5_parts import Parts  # noqa: E402
from v5_screen import Screen  # noqa: E402
from v5_screens_a import ScreensA  # noqa: E402
from v5_screens_b import ScreensB  # noqa: E402
from v5_screens_c import ScreensC  # noqa: E402

ALL = ScreensA.all() + ScreensB.all() + ScreensC.all()
UNSLOP = Path.home() / ".claude/skills/unslop/scripts"
CLEAN = {"font": True, "h1": 1, "filled": 1, "overflow": 0, "minText": {"px": 14, "t": ""},
         "biggest": {"px": 36, "t": "₹1", "inAnswer": True}, "lowContrast": [], "smallTargets": []}


def screen(title="How much?", body="<p>You can spend this.</p>", slug="x", v1="DashboardScreenshotTest_loaded"):
    """A minimal Screen for rule tests (input: overrides; output: Screen)."""
    return Screen(slug, 1, "Dashboard", title, "today", body, "c", "r", v1)


class PartsTest(unittest.TestCase):
    """Every component keeps the rule it exists to enforce."""

    def test_mark_always_has_a_shape_and_a_word(self):
        for kind, word in [("fine", "Fine"), ("careful", "Careful"), ("stop", "Stop"), ("wait", "Waiting")]:
            with self.subTest(kind=kind):
                html = Parts.mark(kind)
                self.assertIn("<svg", html)
                self.assertIn(word, html)

    def test_mark_escapes_a_custom_word(self):
        self.assertIn("&lt;late&gt;", Parts.mark("careful", "<late>"))

    def test_mark_rejects_an_unknown_kind(self):
        with self.assertRaises(KeyError):
            Parts.mark("green")

    def test_jar_level_is_clamped(self):
        body_h = round(44 * 1.2) - 11
        for level, expected in [(-1, 0.0), (0, 0.0), (0.5, 0.5), (1, 1.0), (7, 1.0)]:
            with self.subTest(level=level):
                fill = float(re.findall(r'height="([\d.]+)" fill="currentColor"', Parts.jar_svg(level))[-1])
                self.assertAlmostEqual(fill, body_h * expected, delta=0.1)

    def test_keypad_has_twelve_named_buttons(self):
        html = Parts.keypad(("x", "Left"), ("y", "Right"))
        self.assertEqual(html.count("<button"), 12)
        for name in ("Left", "Right", "Keypad"):
            self.assertIn(f'aria-label="{name}"', html)

    def test_row_tints_letters_but_not_icons(self):
        self.assertIn('class="who k-safety"', Parts.row("S", "Salary", kind="safety"))
        self.assertIn("plain", Parts.row(Parts.icon("lock"), "Lock"))

    def test_row_without_a_lead_has_no_avatar(self):
        self.assertNotIn("who", Parts.row("", "Bank"))

    def test_tabs_mark_exactly_one_current(self):
        self.assertEqual(Parts.tabs("jars").count('aria-current="page"'), 1)

    def test_phone_without_tab_has_no_tab_bar(self):
        self.assertNotIn('class="tabs"', Parts.phone("t", "", None))

    def test_phone_dark_sets_the_theme(self):
        self.assertIn('data-theme="dark"', Parts.phone("t", "", "today", "dark"))


class ScreensTest(unittest.TestCase):
    """Coverage and the rules a screen's own data must meet."""

    def test_every_shipped_screen_answered_once(self):
        self.assertEqual(sorted(s.shipped for s in ALL if s.shipped), list(range(1, 26)))

    def test_slugs_are_unique(self):
        self.assertEqual(len({s.slug for s in ALL}), len(ALL))

    def test_titles_within_limit(self):
        for sc in ALL:
            with self.subTest(sc.slug):
                self.assertLessEqual(len(re.findall(r"[\w']+", sc.title)), MAX_TITLE_WORDS)

    def test_every_v3_and_v4_extra_screen_is_answered(self):
        here = Path(__file__).resolve().parent
        extra = {"redesign-v4": {"account", "alerts", "analysis", "help", "performance", "quickactions", "reports",
                                 "search", "watchlist"},
                 "redesign-v3": {"ahead", "empty", "settled", "snooze"}}
        origins = {s.origin for s in ALL if s.origin}
        for folder, names in extra.items():
            for n in names:
                with self.subTest(n):
                    self.assertIn(f"../{folder}/shots/{n}.png", origins)
                    self.assertTrue((here / f"../{folder}/shots/{n}.png").exists())

    def test_kerala_saved_amount_is_one_value(self):
        for body in (ScreensB.goals().body, ScreensA.today().body):
            self.assertIn("₹1,50,000", body)

    def test_one_filled_button_per_screen_in_source(self):
        for sc in ALL:
            with self.subTest(sc.slug):
                self.assertLessEqual(len(re.findall(r'class="btn (go|danger)"', sc.body)), 1)


class ChildTestTest(unittest.TestCase):
    """Each rule fails the case it is for and passes a clean one."""

    def run_on(self, sc, measure=CLEAN):
        t = ChildTest([sc], {sc.slug: measure}, UNSLOP)
        t.run()
        return t

    def test_clean_screen_passes(self):
        self.assertTrue(self.run_on(screen()).ok)

    def test_long_title_fails(self):
        self.assertFalse(self.run_on(screen(title="How much money can I spend this month?")).ok)

    def test_finance_words_fail(self):
        for word in ("EMI", "XIRR", "allocation", "ledger"):
            with self.subTest(word):
                self.assertFalse(self.run_on(screen(body=f"<p>Your {word} is due.</p>")).ok)

    def test_finance_word_allowed_on_the_working_sheet(self):
        self.assertTrue(self.run_on(screen(body="<p>Your EMI is due.</p>", slug="why")).ok)

    def test_a_word_containing_apr_is_not_flagged(self):
        self.assertTrue(self.run_on(screen(body="<p>We approve it.</p>")).ok)

    def test_each_render_rule_fails(self):
        bad = {"font": False, "h1": 2, "filled": 2, "overflow": 8, "minText": {"px": 12, "t": "x"},
               "biggest": {"px": 40, "t": "1", "inAnswer": False}, "lowContrast": [{"t": "x", "r": 3.1}],
               "smallTargets": [{"t": "x", "w": 52, "h": 32}]}
        for key, value in bad.items():
            with self.subTest(key):
                self.assertFalse(self.run_on(screen(), {**CLEAN, key: value}).ok)

    def test_unrendered_screen_fails(self):
        t = ChildTest([screen()], {}, UNSLOP)
        t.run()
        self.assertFalse(t.ok)

    def test_long_sentence_warns_but_does_not_fail(self):
        t = self.run_on(screen(body="<p>" + " ".join(["word"] * 20) + ".</p>"))
        self.assertTrue(t.ok)
        self.assertTrue(any(f[0] == "WARN" for f in t.findings))

    def test_visible_text_drops_svg(self):
        self.assertNotIn("path", ChildTest.visible_text('<p>Hi<svg><path d="M0"/></svg></p>'))


class DocumentTest(unittest.TestCase):
    """The document finds v1–v4 for every shipped screen."""

    def test_lower_versions_cover_every_shipped_screen(self):
        lower = Document._lower_versions()
        for sc in (s for s in ALL if s.shipped):
            with self.subTest(sc.shipped_name):
                self.assertEqual(len(lower[sc.shipped_name]), 4)

    def test_v1_baselines_exist(self):
        doc = Document.__new__(Document)
        for sc in (s for s in ALL if s.shipped):
            with self.subTest(sc.slug):
                self.assertTrue((Path(__file__).resolve().parent / doc.v1_path(sc)).exists())

    def test_missing_v1_is_an_error(self):
        with self.assertRaises(FileNotFoundError):
            Document.__new__(Document).v1_path(screen(v1="NoSuchTest_x"))


if __name__ == "__main__":
    unittest.main()
