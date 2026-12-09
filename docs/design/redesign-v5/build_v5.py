"""Build v5: the mockups, their renders, the document and its PDF — then run the child test.

Why:  v5 is generated end to end so a change to one screen reaches its picture, its page in the
      document and its checks in one command, and nothing can be left stale.
What: writes mockups/*.html from the Screen records, renders shots/ with render_v5.mjs, writes
      v5.html with v5_doc.py, prints ../AI_Personal_CFO_v5.pdf with headless Chrome, and runs check_v5.py.
Result: exit 0 only when every child-test rule passes.
Changelog: 2026-10-31 — Rewritten: v5 is a new design (the jars), not v4's text edited.
Input: flags — `--no-pdf` skips the PDF (faster loop).
Output: files above; exit code of the checks.
"""
import shutil
import subprocess
import sys
from pathlib import Path

from v5_parts import Parts
from v5_screens_a import ScreensA
from v5_screens_b import ScreensB
from v5_screens_c import ScreensC

HERE = Path(__file__).resolve().parent
SKILLS = Path.home() / ".claude/skills"
CDP = SKILLS / "design-taste-frontend/scripts/lib/cdp.mjs"
PDF = HERE.parent / "AI_Personal_CFO_v5.pdf"


class Build:
    """The build steps, in order.

    Why: each step is one method so a failure names its step.
    What: mockups → renders → document → PDF → checks.
    Result: see module docstring.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]).
    Output: per method.
    """

    def __init__(self, screens):
        self.screens = screens

    def mockups(self) -> None:
        """Write one HTML file per screen, clearing old ones first (output: mockups/*.html)."""
        out = HERE / "mockups"
        shutil.rmtree(out, ignore_errors=True)
        out.mkdir()
        for sc in self.screens:
            (out / f"{sc.slug}.html").write_text(Parts.phone(sc.title, sc.body, sc.tab, sc.theme))

    @staticmethod
    def renders() -> None:
        """Screenshot and measure every mockup (output: shots/*.png, shots/measure.json)."""
        subprocess.run(["node", str(HERE / "render_v5.mjs"), str(CDP)], check=True)

    def document(self) -> None:
        """Write v5.html (output: v5.html)."""
        from v5_doc import Document
        (HERE / "v5.html").write_text(Document(self.screens).html())

    @staticmethod
    def pdf() -> None:
        """Print v5.html to the PDF beside v2–v4 (output: ../AI_Personal_CFO_v5.pdf)."""
        subprocess.run(["google-chrome", "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                        f"--print-to-pdf={PDF}", (HERE / "v5.html").as_uri()], check=True, capture_output=True)

    @staticmethod
    def checks() -> int:
        """Run the child test (output: its exit code)."""
        return subprocess.run([sys.executable, str(HERE / "check_v5.py"), str(SKILLS / "unslop/scripts")]).returncode


if __name__ == "__main__":
    b = Build(ScreensA.all() + ScreensB.all() + ScreensC.all())
    b.mockups()
    b.renders()
    code = b.checks()          # the document prints the check results, so they run first
    b.document()
    if "--no-pdf" not in sys.argv:
        b.pdf()
    sys.exit(code)
