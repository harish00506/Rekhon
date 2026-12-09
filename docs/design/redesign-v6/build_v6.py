"""Build v6: the mockups, their renders at two widths, the checks, the document and its PDF.

Why:  v6 is generated end to end so a change to one screen reaches its picture, its page and its
      checks in one command, and nothing can be left stale.
What: writes mockups/*.html from the Screen records, renders shots/ with render_v6.mjs, runs
      check_v6.py, writes v6.html with v6_doc.py, checks its prose with check_v6_doc.py, and prints
      ../AI_Personal_CFO_v6.pdf with headless Chrome, then writes the one-file ../AI_Personal_CFO_v6.html.
Result: exit 0 only when every check passes.
Changelog: 2026-10-31 — Created from build_v5.py. 2026-11-01 — the document's own prose is checked (check_v6_doc.py).
           2026-11-07 — also writes the one-file HTML edition (build_v6_single.py).
Input: flags — `--no-pdf` skips the PDF and the one-file HTML; `--no-render` reuses the last renders.
Output: files above; the exit code of the checks.
"""
import shutil
import subprocess
import sys
from pathlib import Path

from v6_parts import Parts
from v6_screens_a import ScreensA
from v6_screens_b import ScreensB
from v6_screens_c import ScreensC

HERE = Path(__file__).resolve().parent
SKILLS = Path.home() / ".claude/skills"
CDP = SKILLS / "design-taste-frontend/scripts/lib/cdp.mjs"
PDF = HERE.parent / "AI_Personal_CFO_v6.pdf"


def screens() -> list:
    """Every v6 screen in document order (output: list[Screen])."""
    return ScreensA.all() + ScreensB.all() + ScreensC.all()


class Build:
    """The build steps, in order.

    Why: each step is one method so a failure names its step.
    What: mockups → renders → checks → document → PDF.
    Result: see module docstring.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]).
    Output: per method.
    """

    def __init__(self, items):
        self.screens = items

    def mockups(self) -> None:
        """Write one HTML file per screen, clearing old ones first (output: mockups/*.html)."""
        out = HERE / "mockups"
        shutil.rmtree(out, ignore_errors=True)
        out.mkdir()
        for sc in self.screens:
            (out / f"{sc.slug}.html").write_text(Parts.phone(sc.title, sc.body, sc.tab, sc.theme))

    @staticmethod
    def renders() -> None:
        """Screenshot and measure every mockup at 360px and 390px (output: shots/, shots/390/, measure.json)."""
        subprocess.run(["node", str(HERE / "render_v6.mjs"), str(CDP)], check=True)

    @staticmethod
    def checks() -> int:
        """Run check_v6.py (output: its exit code)."""
        return subprocess.run([sys.executable, str(HERE / "check_v6.py"), str(SKILLS / "unslop/scripts")]).returncode

    @staticmethod
    def doc_checks() -> int:
        """Run check_v6_doc.py on the written document (output: its exit code)."""
        return subprocess.run([sys.executable, str(HERE / "check_v6_doc.py"), str(SKILLS / "unslop/scripts")]).returncode

    def document(self) -> None:
        """Write v6.html (output: v6.html)."""
        from v6_doc import Document
        (HERE / "v6.html").write_text(Document(self.screens).html())

    @staticmethod
    def pdf() -> None:
        """Print v6.html to the PDF beside v2–v5 (output: ../AI_Personal_CFO_v6.pdf)."""
        subprocess.run(["google-chrome", "--headless=new", "--disable-gpu", "--no-pdf-header-footer",
                        f"--print-to-pdf={PDF}", (HERE / "v6.html").as_uri()], check=True, capture_output=True)

    @staticmethod
    def single() -> None:
        """Write the one-file HTML edition from v6.html (output: ../AI_Personal_CFO_v6.html)."""
        from build_v6_single import write
        write()


if __name__ == "__main__":
    b = Build(screens())
    b.mockups()
    if "--no-render" not in sys.argv:
        b.renders()
    code = b.checks()          # the document prints the check results, so they run first
    b.document()
    code = b.doc_checks() or code
    if "--no-pdf" not in sys.argv:
        b.pdf()
        b.single()
    sys.exit(code)
