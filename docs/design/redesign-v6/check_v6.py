"""Hold every v6 screen to the rules in NOTES.md, and fail loudly when one does not.

Why:  "explained, mobile-ready and plain" is a claim; this turns it into checks that pass or fail, so the
      build → check → fix loop stops on something besides opinion.
What: `Checks` runs four groups:
      - story: every screen has an arrival, a before, a change, a why, at least one "better" and a chart
        decision (the feedback that earlier documents left these out);
      - words: title length, technical words kept off the first layer, sentence length, reading grade
        (unslop's meter) and unslop's banned-phrase scan over screen copy and every explanation;
      - render, at 360px and at 390px: nothing cut off or wider than the phone, text ≥14px (chart axes
        ≥13px), taps ≥44px, contrast ≥4.5:1, Roboto loaded, one h1, at most one filled button, five tabs
        when there is a bar, and the largest text is the answer;
      - style: no gradient and no purple hue in the stylesheet or any mockup.
Result: a report on stdout, shots/grades.json and shots/checks.json; exit 1 if anything FAILs.
Changelog: 2026-10-31 — Created from check_v5.py.
Input: argv[1] (optional) — path to unslop's scripts/ folder; default ~/.claude/skills/unslop/scripts.
Output: stdout report; exit code 0 (clean) or 1 (failures).
"""
import colorsys
import json
import re
import subprocess
import sys
from html import unescape
from pathlib import Path

HERE = Path(__file__).resolve().parent
# words still kept behind How do we know? (NOTES.md: plain, but not baby words — EMI and SIP are allowed)
JARGON = ["xirr", "allocation", "envelope", "liability", "utilisation", "utilization", "provenance", "amortis",
          "drawdown", "momentum", "ledger", "equity", "portfolio", "cagr", "evidenced"]          # not "apr": it matches the month
MAX_TITLE_WORDS = 6
MAX_SENTENCE_WORDS = 20
MAX_GRADE = 8.0                  # Flesch–Kincaid; an adult reading in a hurry
CHARTS = {"", "line", "bullet", "segments", "bars", "pair", "flow", "meter"}
TABS = {"today", "money", "add", "plan", "me", None}
PURPLE = (245, 320)              # hue degrees treated as purple (feedback, 2026-10-31); violet #6a4fc8 is 253°


class Checks:
    """Runs the rules and collects findings.

    Why: one place that knows every rule, so a new rule is one method.
    What: per-screen story, words and render checks, then a style sweep.
    Result: `findings` — list of (level, slug, message); `ok` when there is no FAIL.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]), measures ({"360": {slug: m}, "390": {...}}), unslop scripts dir.
    Output: see methods.
    """

    def __init__(self, screens, measures, unslop_scripts: Path):
        self.screens, self.measures, self.unslop = screens, measures, unslop_scripts
        self.findings: list[tuple[str, str, str]] = []

    def flag(self, level: str, slug: str, msg: str) -> None:
        """Record a finding (input: 'FAIL'|'WARN', screen slug, message)."""
        self.findings.append((level, slug, msg))

    @staticmethod
    def visible_text(html: str) -> str:
        """Strip tags to the words a user reads (input: html; output: plain text, one block per element)."""
        s = re.sub(r"<(svg|style|script)\b.*?</\1>", " ", html, flags=re.S)
        s = re.sub(r"</(div|p|h1|button|a|span)>", ".\n", s)
        return re.sub(r"[ \t]+", " ", unescape(re.sub(r"<[^>]+>", " ", s)))

    def _script(self, name: str, text: str) -> dict:
        """Run one unslop script on text (input: script file name, text; output: its JSON, or {} if it failed)."""
        r = subprocess.run([sys.executable, str(self.unslop / name)], input=text, capture_output=True, text=True, check=False)
        try:
            return json.loads(r.stdout)
        except ValueError:
            return {}

    def grade(self, text: str) -> float:
        """Flesch–Kincaid grade from unslop's meter (input: text; output: grade, 0 if unmeasurable)."""
        return float(self._script("readability_metrics.py", text).get("flesch_kincaid_grade", 0.0))

    def banned(self, text: str) -> list[str]:
        """unslop's banned-phrase hits (input: text; output: list of 'phrase (severity)')."""
        return [f"{v.get('phrase')} ({v.get('severity', '?')})" for v in self._script("banned_phrase_scan.py", text).get("violations", [])]

    def check_story(self, sc) -> None:
        """Every screen explains itself: arrival, before, change, why, better, chart decision (input: Screen)."""
        if not sc.arrive:
            self.flag("FAIL", sc.slug, "no arrival: how do people end up here?")
        for name in ("before", "change", "why", "chart_why"):
            if not getattr(sc, name).strip():
                self.flag("FAIL", sc.slug, f"empty '{name}'")
        if not sc.better:
            self.flag("FAIL", sc.slug, "no 'better' facts")
        if sc.chart not in CHARTS:
            self.flag("FAIL", sc.slug, f"unknown chart kind {sc.chart!r}")
        if sc.tab not in TABS:
            self.flag("FAIL", sc.slug, f"unknown tab {sc.tab!r}")

    def story_text(self, sc) -> str:
        """All the explanation prose of one screen, for the phrase scan (input: Screen; output: text)."""
        arr = " ".join(f"{a.when}. {a.via}." for a in sc.arrive)
        return " ".join([arr, sc.before, sc.change, sc.why, " ".join(sc.better), sc.chart_why])

    def check_words(self, sc) -> float:
        """Word rules for one screen (input: Screen; output: its reading grade)."""
        words = re.findall(r"[\w']+", sc.title)
        if len(words) > MAX_TITLE_WORDS:
            self.flag("FAIL", sc.slug, f"title has {len(words)} words (max {MAX_TITLE_WORDS}): {sc.title!r}")
        text = self.visible_text(sc.body)
        if sc.slug != "why":                      # the working sheet is where technical words belong
            for w in JARGON:
                if re.search(rf"(?<![\w-]){re.escape(w)}(?![\w-])", text, re.I):
                    self.flag("FAIL", sc.slug, f"technical word on the first layer: {w!r}")
        for sent in re.split(r"(?<=[.?!])\s+|\n", text):
            n = len(re.findall(r"[A-Za-z']+", sent))
            if n > MAX_SENTENCE_WORDS:
                self.flag("WARN", sc.slug, f"sentence of {n} words: {sent.strip()[:70]!r}")
        for hit in self.banned(text + "\n" + self.story_text(sc)):
            self.flag("FAIL" if hit.endswith("(hard)") else "WARN", sc.slug, f"unslop phrase: {hit}")
        prose = " ".join(t for t in text.split("\n") if len(re.findall(r"[A-Za-z]+", t)) >= 3)
        g = self.grade(prose)
        if g > MAX_GRADE:
            self.flag("FAIL", sc.slug, f"reading grade {g:.1f} (max {MAX_GRADE})")
        return g

    def check_render(self, sc, width: str) -> None:
        """Browser rules for one screen at one width (input: Screen, '360'|'390')."""
        m = self.measures.get(width, {}).get(sc.slug)
        tag = f"{sc.slug}@{width}"
        if not m:
            self.flag("FAIL", tag, "not rendered")
            return
        rules = [(not m["font"], "Roboto did not load"),
                 (m["h1"] != 1, f"{m['h1']} h1 elements (want 1)"),
                 (m["filled"] > 1, f"{m['filled']} filled buttons (want at most 1)"),
                 (m["overflow"] > 0, f"content cut off by {m['overflow']}px"),
                 (bool(m["wide"]), f"wider than the phone: {m['wide']}"),
                 (m["minText"]["px"] < 14, f"text at {m['minText']['px']}px: {m['minText']['t']!r}"),
                 (m["minAxis"]["px"] < 13, f"axis text at {m['minAxis']['px']}px: {m['minAxis']['t']!r}"),
                 (not m["biggest"]["inAnswer"], f"biggest text is not the answer: {m['biggest']['t']!r}"),
                 (m["tabs"] != (5 if sc.tab else 0), f"{m['tabs']} tabs (want {5 if sc.tab else 0})")]
        for failed, msg in rules:
            if failed:
                self.flag("FAIL", tag, msg)
        for t in m["smallTargets"]:
            self.flag("FAIL", tag, f"tap target {t['w']}x{t['h']}: {t['t']!r}")
        for c in m["lowContrast"]:
            self.flag("FAIL", tag, f"contrast {c['r']}:1 on {c['t']!r}")

    @staticmethod
    def purple_hexes(text: str) -> list[str]:
        """Hex colours whose hue is purple and that are not grey (input: css/html text; output: hex list)."""
        out = []
        for h in set(re.findall(r"#([0-9a-fA-F]{6})\b", text)):
            r, g, b = (int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))
            hue, light, sat = colorsys.rgb_to_hls(r, g, b)
            if sat > 0.2 and PURPLE[0] <= hue * 360 <= PURPLE[1]:
                out.append("#" + h)
        return out

    def check_style(self) -> None:
        """No gradient and no purple, anywhere a screen gets its look (reads v6-screens.css and mockups/)."""
        files = [HERE / "v6-screens.css"] + sorted((HERE / "mockups").glob("*.html"))
        for f in files:
            t = f.read_text()
            if "gradient" in t.lower():
                self.flag("FAIL", f.name, "contains a gradient")
            for h in self.purple_hexes(t):
                self.flag("FAIL", f.name, f"purple colour {h}")

    def run(self) -> dict:
        """Run every rule on every screen (output: {slug: grade})."""
        grades = {}
        for sc in self.screens:
            self.check_story(sc)
            grades[sc.slug] = self.check_words(sc)
            for width in ("360", "390"):
                self.check_render(sc, width)
        self.check_style()
        return grades

    @property
    def ok(self) -> bool:
        """True when nothing FAILed."""
        return not any(f[0] == "FAIL" for f in self.findings)


if __name__ == "__main__":
    from build_v6 import screens
    scripts = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.home() / ".claude/skills/unslop/scripts"
    test = Checks(screens(), json.loads((HERE / "shots/measure.json").read_text()), scripts)
    grades = test.run()
    for level, slug, msg in sorted(test.findings):
        print(f"{level}  {slug:20} {msg}")
    fails, warns = (sum(f[0] == k for f in test.findings) for k in ("FAIL", "WARN"))
    print(f"\n{len(grades)} screens × 2 widths · reading grade mean {sum(grades.values()) / len(grades):.1f}, "
          f"max {max(grades.values()):.1f} · {fails} FAIL, {warns} WARN")
    (HERE / "shots/grades.json").write_text(json.dumps(grades, indent=1))
    (HERE / "shots/checks.json").write_text(json.dumps({"fail": fails, "warn": warns, "findings": test.findings}, indent=1))
    sys.exit(0 if test.ok else 1)
