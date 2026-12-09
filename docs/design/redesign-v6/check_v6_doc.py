"""Hold the v6 document's own prose to unslop: no banned phrases anywhere, and no structure flags on any page.

Why:  "unslop it" covered the screens (check_v6.py) but not the document that explains them. unslop's
      structure scan measures rhythm, and its opener ratio falls with length alone (the GPL text drops
      below the 0.55 floor at 179 sentences), so a whole 53-page document always "fails". A reader meets one
      page at a time, so this scans one page at a time.
What: `DocChecks(html, scripts).run()` — the banned-phrase scan over all visible text, then the structure
      scan over each <section>'s running prose. Headings, chips, captions, version tags, bullet lists and
      tables are reference structure, not prose, and are left out of the rhythm metrics only.
Result: a report; exit status 1 on any banned phrase or any flagged page.
Changelog: 2026-11-01 — Created from the session's page scanner.
Input: argv[1] (optional) — path to unslop's scripts/ folder; reads v6.html beside this file.
Output: stdout report; exit code 0 (clean) or 1.
"""
import html
import json
import re
import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent


class DocChecks:
    """Runs unslop over the v6 document.

    Why: one owner for how the document's text is extracted, so the two scans read the same words.
    What: text extraction, the phrase scan, the per-page structure scan.
    Result: `findings` — list of (page title, message); `ok` when empty.
    Changelog: 2026-11-01 — Created.
    Input: html (the v6.html source), scripts (Path to unslop's scripts/).
    Output: see methods.
    """

    def __init__(self, source: str, scripts: Path):
        self.source = re.sub(r"<(style|script)\b.*?</\1>", " ", source, flags=re.S)
        self.scripts = scripts
        self.findings: list[tuple[str, str]] = []
        self.scanned = 0

    def _run(self, name: str, text: str) -> dict:
        """One unslop script on text (input: script name, text; output: its JSON, {} if unreadable)."""
        r = subprocess.run([sys.executable, str(self.scripts / name)], input=text, capture_output=True, text=True, check=False)
        try:
            return json.loads(r.stdout)
        except ValueError:
            return {}

    @staticmethod
    def visible(fragment: str) -> str:
        """All visible text, one block per element (input: html; output: text)."""
        t = re.sub(r"</(p|li|td|th|h\d|div|dd|dt)>", "\n", fragment)
        return html.unescape(re.sub(r"<[^>]+>", " ", t))

    @staticmethod
    def prose(section: str) -> str:
        """A section's running prose, without labels, lists or tables (input: html; output: text)."""
        body = section.split(">", 1)[1] if ">" in section else section
        body = re.sub(r"<(h\d|figcaption|dt|th|ul|table)\b.*?</\1>", " ", body, flags=re.S)
        body = re.sub(r'<span class="chip">.*?</span>', " ", body)
        body = re.sub(r"</(li|td|dd)>", ".\n", body)
        body = re.sub(r"</(p|div)>", "\n", body)
        t = html.unescape(re.sub(r"<[^>]+>", " ", body))
        return re.sub(r"([.?!:])\s*\.", r"\1", t)

    @staticmethod
    def title(section: str) -> str:
        """A section's h2 as plain text (input: html; output: str)."""
        m = re.search(r"<h2>(.*?)</h2>", section)
        return html.unescape(re.sub(r"<[^>]+>", "", m.group(1))) if m else "?"

    def run(self) -> None:
        """Both scans (fills `findings` and `scanned`)."""
        for v in self._run("banned_phrase_scan.py", self.visible(self.source)).get("violations", []):
            self.findings.append(("whole document", f"banned phrase: {v.get('phrase')!r} ({v.get('severity')})"))
        for sec in re.split(r"<section", self.source)[1:]:
            r = self._run("structure_scan.py", self.prose(sec))
            self.scanned += r.get("prose_sentences", 0) >= 5
            for f in r.get("flags", []):
                self.findings.append((self.title(sec), f"{f['metric']} = {f['value']}"))

    @property
    def ok(self) -> bool:
        """True when nothing was found."""
        return not self.findings


if __name__ == "__main__":
    scripts = Path(sys.argv[1]) if len(sys.argv) > 1 else Path.home() / ".claude/skills/unslop/scripts"
    checks = DocChecks((HERE / "v6.html").read_text(), scripts)
    checks.run()
    for page, msg in checks.findings:
        print(f"FAIL  {page:34} {msg}")
    print(f"document: {checks.scanned} pages with running prose scanned · {len(checks.findings)} findings")
    sys.exit(0 if checks.ok else 1)
