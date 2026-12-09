"""Hold every v5 screen to the "a five-year-old can use it" rules, and fail loudly when one does not.

Why:  "a child can use it" is a claim; this turns it into checks that pass or fail, so the loop
      (build → check → fix) has something to stop on besides opinion.
What: `ChildTest` runs text rules on each Screen (title length, no finance words, short sentences,
      reading grade via unslop's readability_metrics.py) and browser rules from shots/measure.json
      (nothing cut off, text ≥14px, tap targets ≥44px, 4.5:1 contrast, Roboto loaded, one h1, one
      filled button, the biggest text is the answer).
Result: a report; exit status 1 if any FAIL.
Changelog: 2026-10-31 — Created.
Input: argv[1] (optional) — path to unslop's scripts/ folder; default ~/.claude/skills/unslop/scripts.
Output: stdout report; exit code 0 (clean) or 1 (failures).
"""
import json
import re
import subprocess
import sys
from html import unescape
from pathlib import Path

from v5_screens_a import ScreensA
from v5_screens_b import ScreensB
from v5_screens_c import ScreensC

HERE = Path(__file__).resolve().parent
# words a five-year-old does not know; each has a plain stand-in on the first layer (NOTES.md rule 5)
JARGON = ["emi", "xirr", "allocation", "envelope", "liability", "utilisation", "consent", "principal",
          "portfolio", "transaction", "category", "categories", "sip", "p/e", "drawdown", "momentum",
          "ledger", "equity", "provenance", "amortis", "apr", "nav", "cagr", "merchant", "ghost", "evidenced"]
MAX_TITLE_WORDS = 6
MAX_SENTENCE_WORDS = 16
MAX_GRADE = 5.0          # Flesch–Kincaid; amounts and names inflate it, so 5 ≈ "a child read to"


class ChildTest:
    """Runs the rules and collects findings.

    Why: one place that knows every rule, so a new rule is one method.
    What: per-screen text checks, per-screen browser checks, then a report.
    Result: `findings` — list of (level, slug, message); `ok` when there is no FAIL.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]), measures (dict from measure.json), unslop scripts dir (Path).
    Output: see methods.
    """

    def __init__(self, screens, measures, unslop_scripts: Path):
        self.screens, self.measures, self.unslop = screens, measures, unslop_scripts
        self.findings: list[tuple[str, str, str]] = []

    @staticmethod
    def visible_text(html: str) -> str:
        """Strip tags to the words a user reads (input: html; output: plain text, one block per element)."""
        s = re.sub(r"<(svg|style|script)\b.*?</\1>", " ", html, flags=re.S)
        s = re.sub(r"</(div|p|h1|button|a|span)>", ".\n", s)
        return re.sub(r"[ \t]+", " ", unescape(re.sub(r"<[^>]+>", " ", s)))

    def flag(self, level: str, slug: str, msg: str) -> None:
        """Record a finding (input: 'FAIL'|'WARN', screen slug, message)."""
        self.findings.append((level, slug, msg))

    def grade(self, text: str) -> float:
        """Flesch–Kincaid grade from unslop's own meter (input: text; output: grade, or 0 if unmeasurable)."""
        r = subprocess.run([sys.executable, str(self.unslop / "readability_metrics.py")], input=text,
                           capture_output=True, text=True, check=False)
        try:
            return float(json.loads(r.stdout)["flesch_kincaid_grade"])
        except (ValueError, KeyError):
            return 0.0

    def check_text(self, sc) -> float:
        """Text rules for one screen (input: Screen; output: its reading grade)."""
        words = re.findall(r"[\w']+", sc.title)
        if len(words) > MAX_TITLE_WORDS:
            self.flag("FAIL", sc.slug, f"title has {len(words)} words (max {MAX_TITLE_WORDS}): {sc.title!r}")
        text = self.visible_text(sc.body)
        if sc.slug != "why":                      # the working sheet is the grown-up layer by design
            for w in JARGON:
                if re.search(rf"(?<![\w-]){re.escape(w)}(?![\w-])", text, re.I):
                    self.flag("FAIL", sc.slug, f"finance word on the first layer: {w!r}")
        for sent in re.split(r"(?<=[.?!])\s+|\n", text):
            n = len(re.findall(r"[A-Za-z']+", sent))
            if n > MAX_SENTENCE_WORDS:
                self.flag("WARN", sc.slug, f"sentence of {n} words: {sent.strip()[:70]!r}")
        prose = " ".join(t for t in re.split(r"\n", text) if len(re.findall(r"[A-Za-z]+", t)) >= 3)
        g = self.grade(prose)
        if g > MAX_GRADE:
            self.flag("FAIL", sc.slug, f"reading grade {g:.1f} (max {MAX_GRADE})")
        return g

    def check_render(self, slug: str) -> None:
        """Browser rules for one screen (input: slug; reads self.measures)."""
        m = self.measures.get(slug)
        if not m:
            self.flag("FAIL", slug, "not rendered")
            return
        if not m["font"]:
            self.flag("FAIL", slug, "Roboto did not load")
        if m["h1"] != 1:
            self.flag("FAIL", slug, f"{m['h1']} h1 elements (want 1)")
        if m["filled"] > 1:
            self.flag("FAIL", slug, f"{m['filled']} filled buttons (want at most 1)")
        if m["overflow"] > 0:
            self.flag("FAIL", slug, f"content cut off by {m['overflow']}px")
        if m["minText"]["px"] < 14:
            self.flag("FAIL", slug, f"text at {m['minText']['px']}px: {m['minText']['t']!r}")
        if not m["biggest"]["inAnswer"]:
            self.flag("FAIL", slug, f"biggest text is not the answer: {m['biggest']['t']!r}")
        for t in m["smallTargets"]:
            self.flag("FAIL", slug, f"tap target {t['w']}x{t['h']}: {t['t']!r}")
        for c in m["lowContrast"]:
            self.flag("FAIL", slug, f"contrast {c['r']}:1 on {c['t']!r}")

    def run(self) -> dict:
        """Run every rule on every screen (output: {slug: grade})."""
        grades = {}
        for sc in self.screens:
            grades[sc.slug] = self.check_text(sc)
            self.check_render(sc.slug)
        return grades

    @property
    def ok(self) -> bool:
        """True when nothing FAILed."""
        return not any(f[0] == "FAIL" for f in self.findings)


if __name__ == "__main__":
    scripts = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.home() / ".claude/skills/unslop/scripts"
    measures = json.loads((HERE / "shots/measure.json").read_text())
    test = ChildTest(ScreensA.all() + ScreensB.all() + ScreensC.all(), measures, scripts)
    grades = test.run()
    for level, slug, msg in sorted(test.findings):
        print(f"{level}  {slug:15} {msg}")
    print(f"\n{len(grades)} screens · reading grade mean {sum(grades.values())/len(grades):.1f}, "
          f"max {max(grades.values()):.1f} · {sum(f[0]=='FAIL' for f in test.findings)} FAIL, "
          f"{sum(f[0]=='WARN' for f in test.findings)} WARN")
    (HERE / "shots/grades.json").write_text(json.dumps(grades, indent=1))
    sys.exit(0 if test.ok else 1)
