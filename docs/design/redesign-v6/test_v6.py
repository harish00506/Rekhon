"""Tests for v6's builders and its checks.

Why:  check_v6.py is what the build loop stops on. If it can pass a bad screen, every "0 FAIL" it prints
      means nothing. These pin each rule to a case that must fail and a case that must pass, and the
      builders to the rules they exist to enforce.
What: plain `unittest` (the repo's convention for doc builders), no Chrome, no network. The two tests that
      call unslop's scripts skip if the skill is not installed.
Result: `python3 -m unittest discover docs/design/redesign-v6` passes, or names what broke.
Changelog: 2026-10-31 — Created.
"""
import re
import sys
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

from build_v6 import screens  # noqa: E402
from check_v6 import CHARTS, MAX_TITLE_WORDS, Checks  # noqa: E402
from v6_charts import Charts  # noqa: E402
from v6_doc_front import BARS, ENTRIES, Front  # noqa: E402
from v6_parts import TABS, Parts  # noqa: E402
from v6_screen import Arrival, Screen  # noqa: E402

ALL = screens()
UNSLOP = Path.home() / ".claude/skills/unslop/scripts"
CLEAN = {"font": True, "h1": 1, "tabs": 5, "filled": 1, "overflow": 0, "wide": [], "texts": 20,
         "minText": {"px": 14, "t": ""}, "minAxis": {"px": 13, "t": ""},
         "biggest": {"px": 40, "t": "₹1", "inAnswer": True}, "lowContrast": [], "smallTargets": []}


def screen(**kw) -> Screen:
    """A complete, valid Screen for rule tests (input: field overrides; output: Screen)."""
    base = dict(slug="x", shipped=1, name="Dashboard", title="How much?", tab="today", body="<p>You can spend this.</p>",
                arrive=(Arrival("Morning", "launcher"),), before="b", change="c", why="w", better=("one",),
                chart="", chart_why="none needed")
    base.update(kw)
    return Screen(**base)


def checks(measure=None, **kw) -> Checks:
    """A Checks over one screen with given render measures (input: measure overrides, Screen overrides)."""
    m = dict(CLEAN, **(measure or {}))
    sc = screen(**kw)
    return Checks([sc], {"360": {sc.slug: m}, "390": {sc.slug: m}}, UNSLOP)


def fails(c: Checks) -> list[str]:
    """FAIL messages only (input: Checks after a run step; output: list[str])."""
    return [m for lvl, _, m in c.findings if lvl == "FAIL"]


class PartsTest(unittest.TestCase):
    """Every component keeps the rule it exists to enforce."""

    def test_mark_always_has_a_shape_and_a_word(self):
        for kind, word in [("fine", "Fine"), ("careful", "Careful"), ("stop", "Stop"), ("wait", "Waiting")]:
            with self.subTest(kind=kind):
                html = Parts.mark(kind)
                self.assertIn("<svg", html)
                self.assertIn(word, html)

    def test_mark_escapes_a_custom_word_and_rejects_an_unknown_kind(self):
        self.assertIn("&lt;late&gt;", Parts.mark("careful", "<late>"))
        with self.assertRaises(KeyError):
            Parts.mark("green")

    def test_tab_bar_has_five_places_with_add_in_the_centre(self):
        html = Parts.tabs("money")
        self.assertEqual(len(re.findall(r'class="tab[ "]', html)), 5)
        self.assertEqual([t[0] for t in TABS][2], "add")
        self.assertEqual(html.count('aria-current="page"'), 1)

    def test_phone_without_a_tab_has_no_bar(self):
        self.assertNotIn("<nav", Parts.phone("t", "<p>x</p>", None))
        self.assertIn("<nav", Parts.phone("t", "<p>x</p>", "today"))

    def test_dark_theme_is_an_attribute(self):
        self.assertIn('data-theme="dark"', Parts.phone("t", "", None, "dark"))
        self.assertNotIn("data-theme", Parts.phone("t", "", None))

    def test_came_escapes_text(self):
        self.assertIn("&lt;b&gt;", Parts.came("<b>"))

    def test_answer_without_why_has_no_link(self):
        self.assertNotIn('class="why"', Parts.answer("₹1", "x", why=""))
        self.assertIn('class="why"', Parts.answer("₹1", "x"))

    def test_keypad_has_twelve_buttons(self):
        self.assertEqual(Parts.keypad((".", "Dot"), ("x", "Del")).count("<button"), 12)

    def test_chips_mark_exactly_one_pressed(self):
        html = Parts.chips(["a", "b", "c"], on=1)
        self.assertEqual(html.count('aria-pressed="true"'), 1)


class ChartsTest(unittest.TestCase):
    """Charts carry an accessible sentence and keep their marks inside their box."""

    def test_every_chart_has_an_accessible_name(self):
        cases = [Charts.pace(10, 20, 5, 30, [], [], "pace"), Charts.segments([("a", .5, "spend"), ("b", .5, "bills")], "seg"),
                 Charts.ranked([("a", "₹1", 1, "")], "rank"), Charts.pair(("a", "1", 1, "spend"), ("b", "2", .5, "bills"), "pair"),
                 Charts.flow([("1", 1), ("2", -.5)], "flow"), Charts.line([[1, 2]], ["spend"], "line"),
                 Charts.meter("bills", .3, "meter"), Charts.bullet("spend", .4, label="bullet")]
        for html in cases:
            with self.subTest(html=html[:30]):
                self.assertRegex(html, r'aria-label="[^"]+"')

    def test_bullet_clamps_and_marks_overshoot(self):
        self.assertIn("width:100%", Charts.bullet("spend", 7))
        self.assertIn("width:0%", Charts.bullet("spend", -1))
        self.assertIn(" over", Charts.bullet("spend", .5, .4, 1.2))
        self.assertNotIn(" over", Charts.bullet("spend", .5, .4, .9))

    def test_segments_put_shares_in_the_legend_not_the_blocks(self):
        html = Charts.segments([("Funds", .75, "safety"), ("Gold", .25, "bills")], "x")
        self.assertIn("Funds <b>75%</b>", html)
        self.assertNotRegex(html, r'class="seg[^"]*"[^>]*>\d')

    def test_segments_skip_a_zero_part(self):
        self.assertEqual(Charts.segments([("a", 1, "spend"), ("b", 0, "bills")], "x").count('class="seg '), 1)

    def test_line_marks_only_the_first_series_end(self):
        self.assertEqual(Charts.line([[1, 2], [2, 3]], ["spend", "bills"], "x").count('class="dot'), 1)

    def test_flow_halves_share_one_scale(self):
        html = Charts.flow([("in", 1.0), ("out", -0.5)], "x")
        self.assertEqual(re.findall(r'class="(?:up|dn)" style="height:(\d+)px"', html), ["60", "30", "60", "30"])

    def test_flow_puts_in_above_and_out_below(self):
        html = Charts.flow([("in", 1.0), ("out", -0.5)], "x")
        inflow, outflow = re.findall(r'<div class="up"[^>]*>(.*?)</div><div class="dn"[^>]*>(.*?)</div>', html)
        self.assertTrue(inflow[0] and not inflow[1])
        self.assertTrue(outflow[1] and not outflow[0])


class ScreensTest(unittest.TestCase):
    """The screen data covers what v6 claims to cover."""

    def test_forty_screens_with_unique_slugs(self):
        self.assertEqual(len(ALL), 40)
        self.assertEqual(len({s.slug for s in ALL}), 40)

    def test_all_25_shipped_screens_once(self):
        self.assertEqual(sorted(s.shipped for s in ALL if s.shipped), list(range(1, 26)))

    def test_thirteen_v3_v4_screens_point_at_a_real_render(self):
        added = [s for s in ALL if s.origin]
        self.assertEqual(len(added), 13)
        for s in added:
            with self.subTest(s=s.slug):
                self.assertTrue((HERE / s.origin).exists(), s.origin)

    def test_no_tab_holds_more_than_ten_screens(self):
        for tab in ("today", "money", "add", "plan", "me"):
            with self.subTest(tab=tab):
                self.assertLessEqual(sum(1 for s in ALL if s.tab == tab and s.theme == "light"), 10)

    def test_every_chart_kind_is_known(self):
        self.assertTrue(all(s.chart in CHARTS for s in ALL))


class StoryTest(unittest.TestCase):
    """The rule the feedback asked for: every screen explains itself."""

    def test_a_complete_screen_passes(self):
        c = checks()
        c.check_story(c.screens[0])
        self.assertEqual(fails(c), [])

    def test_each_missing_part_fails(self):
        for field, empty in [("arrive", ()), ("before", ""), ("change", " "), ("why", ""), ("better", ()), ("chart_why", "")]:
            with self.subTest(field=field):
                c = checks(**{field: empty})
                c.check_story(c.screens[0])
                self.assertTrue(fails(c), field)

    def test_unknown_chart_and_tab_fail(self):
        for kw in ({"chart": "donut"}, {"tab": "jars"}):
            with self.subTest(kw=kw):
                c = checks(**kw)
                c.check_story(c.screens[0])
                self.assertTrue(fails(c))


class RenderTest(unittest.TestCase):
    """Each browser rule fails on a bad measure and passes on a clean one."""

    def run_render(self, measure=None, **kw) -> list[str]:
        c = checks(measure, **kw)
        c.check_render(c.screens[0], "360")
        return fails(c)

    def test_clean_measure_passes(self):
        self.assertEqual(self.run_render(), [])

    def test_each_bad_measure_fails(self):
        bad = [{"font": False}, {"h1": 2}, {"filled": 2}, {"overflow": 3}, {"wide": ["row"]},
               {"minText": {"px": 13, "t": "x"}}, {"minAxis": {"px": 12, "t": "x"}},
               {"biggest": {"px": 40, "t": "x", "inAnswer": False}}, {"tabs": 4},
               {"smallTargets": [{"w": 40, "h": 40, "t": "x"}]}, {"lowContrast": [{"r": 3.1, "t": "x"}]}]
        for m in bad:
            with self.subTest(m=list(m)):
                self.assertTrue(self.run_render(m))

    def test_a_screen_without_a_bar_wants_zero_tabs(self):
        self.assertEqual(self.run_render({"tabs": 0}, tab=None), [])
        self.assertTrue(self.run_render({"tabs": 5}, tab=None))

    def test_missing_render_fails(self):
        c = Checks([screen()], {"360": {}, "390": {}}, UNSLOP)
        c.check_render(c.screens[0], "390")
        self.assertIn("not rendered", fails(c))


class WordsAndStyleTest(unittest.TestCase):
    """Word and style rules."""

    def test_long_title_and_technical_word_fail(self):
        c = checks(title="One two three four five six seven", body="<p>Your portfolio is fine.</p>")
        c.check_words(c.screens[0])
        msgs = " ".join(fails(c))
        self.assertIn(f"max {MAX_TITLE_WORDS}", msgs)
        self.assertIn("portfolio", msgs)

    def test_month_abbreviation_is_not_a_technical_word(self):
        c = checks(body="<p>Your plan said Apr 2028.</p>")
        c.check_words(c.screens[0])
        self.assertEqual([m for m in fails(c) if "technical" in m], [])

    @unittest.skipUnless(UNSLOP.exists(), "unslop not installed")
    def test_unslop_hard_phrase_fails(self):
        c = checks(why="In today's world, money matters.")
        c.check_words(c.screens[0])
        self.assertTrue(any("unslop" in m for m in fails(c)))

    def test_purple_is_found_and_teal_and_grey_are_not(self):
        self.assertEqual(sorted(Checks.purple_hexes("#6a4fc8 #8a74e6")), ["#6a4fc8", "#8a74e6"])
        self.assertEqual(Checks.purple_hexes("#008f96 #c45a00 #2d6fd2 #c2306b #4e6160 #ffffff"), [])

    def test_shipped_stylesheet_and_mockups_pass_the_style_sweep(self):
        c = Checks([], {}, UNSLOP)
        c.check_style()
        self.assertEqual(fails(c), [])


class DocChecksTest(unittest.TestCase):
    """The document check reads prose the way a page shows it."""

    def test_prose_drops_labels_lists_and_tables(self):
        from check_v6_doc import DocChecks
        sec = (' class="screen"><h2>Title</h2><span class="chip">Today</span><p>One sentence here.</p>'
               '<ul><li>a bullet</li></ul><table><tr><td>a cell</td></tr></table><dl><dt>v1</dt><dd>old form</dd></dl>')
        text = DocChecks.prose(sec)
        for gone in ("Title", "Today", "a bullet", "a cell", "v1", "screen"):
            with self.subTest(gone=gone):
                self.assertNotIn(gone, text)
        self.assertIn("One sentence here.", text)
        self.assertIn("old form.", text)

    def test_title_reads_the_h2(self):
        from check_v6_doc import DocChecks
        self.assertEqual(DocChecks.title("<h2>3 &middot; Dashboard</h2>"), "3 · Dashboard")

    @unittest.skipUnless(UNSLOP.exists(), "unslop not installed")
    def test_a_banned_phrase_is_found(self):
        from check_v6_doc import DocChecks
        c = DocChecks("<section><h2>X</h2><p>In today's world, money matters.</p></section>", UNSLOP)
        c.run()
        self.assertFalse(c.ok)


class DocumentTest(unittest.TestCase):
    """The document's front matter holds the facts it argues from."""

    def test_v6_bar_is_five_with_the_plus_in_the_middle(self):
        v6 = dict((n, t) for n, t, _ in BARS)["v6"]
        self.assertEqual(len(v6), 5)
        self.assertEqual(v6[2], "＋")

    def test_every_entry_names_both_landings(self):
        for way, v1, v6, change in ENTRIES:
            with self.subTest(way=way):
                self.assertTrue(v1 and v6 and change)

    def test_cover_states_its_counts(self):
        html = Front.cover(40, 13, 14)
        self.assertIn("40 screens", html)
        self.assertIn("14 of them", html)


if __name__ == "__main__":
    unittest.main()
