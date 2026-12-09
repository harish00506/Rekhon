#!/usr/bin/env python3
"""Builds the case study: one self-contained HTML document, and a PDF of it.

Why:  the project has a 47-page design proposal, a flow document, a clickable prototype and a
      canvas — four artefacts, each answering one question, none of which tells somebody who has
      never seen the project why any of it looks the way it does. A case study is that missing
      document: the argument, in order, from the problem to the open questions.
What: the composer. It assembles the bands from `case_study_sections`, inlines the stylesheets and
      every picture, checks its own counted claims against the repository, and writes the file.
Result: `AI_Personal_CFO_case_study.html` — one file, no server, no network, openable by
      double-click — and `../AI_Personal_CFO_case_study.pdf` beside the other design PDFs.
Changelog: 2026-10-24 — Created.

    python3 docs/design/case-study/build_case_study.py [--no-pdf]

It refuses to build if a picture it names is missing, if a counted claim disagrees with the
repository, or if a journey step has no route in the edge table.
"""

from __future__ import annotations

import subprocess
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
ROOT = HERE.parent.parent.parent                     # the repository root
SRC = HERE / "case-study-src"
OUT = HERE / "AI_Personal_CFO_case_study.html"
PDF = HERE.parent / "AI_Personal_CFO_case_study.pdf"

sys.path.insert(0, str(HERE))

from case_study_assets import ImageBank, PageShot     # noqa: E402
from case_study_sections import Sections              # noqa: E402
import case_study_content as C                        # noqa: E402
import build_v4_flow as F                             # noqa: E402

# (the band's anchor, the label its dot shows on hover) — the reading rail, in document order.
RAIL = [
    ("cover", "Cover"), ("overview", "In one sentence"), ("problem", "The problem"),
    ("people", "Who it is for"), ("rules", "Constraints"), ("audit", "The audit"),
    ("three", "Three ways out"), ("direction", "The direction"), ("v4rules", "Five rules"),
    ("system", "The system"),
    ("ia", "Architecture"), ("flow", "The flow"), ("canvas", "All at once"),
    ("journeys", "Journeys"),
    ("screens", "Every screen"), ("open", "Open questions"), ("honest", "How it stays true"),
    ("close", "Where it stands"),
]


class Document:
    """Assembles the whole page and writes it as one file.

    Why:  the document's one hard requirement is that it travel — so nothing may be referenced,
          everything must be inlined, and the assembly order has to be explicit rather than a
          directory listing.
    What: the shell (head, rail, body, the one script the page needs) around `Sections`.
    Result: `render()` returns the complete HTML; `write()` puts it on disk and reports its size.
    Changelog: 2026-10-24 — Created.

    Input:  canvas_png — the photographed canvas to show in the flow band, or None.
    Output: no return; `render()` yields the document, `bank` carries what it cost.
    """

    def __init__(self, canvas_png: Path | None) -> None:
        self.bank = ImageBank(ROOT)
        self.sections = Sections(self.bank, canvas_png)

    def _styles(self) -> str:
        """Inline the three stylesheets in cascade order: the shell, the blocks, then print."""
        return "\n".join((SRC / n).read_text(encoding="utf-8")
                         for n in ("case-study.css", "case-study-blocks.css",
                                   "case-study-print.css"))

    @staticmethod
    def _rail() -> str:
        """The dot-per-band reading rail, which is also the only navigation the page has."""
        dots = "".join(f'<a href="#{i}" data-t="{t}"></a>' for i, t in RAIL)
        return f'<nav id="rail">{dots}</nav>'

    @staticmethod
    def _script() -> str:
        """Light the rail's dot for whichever band is on screen.

        Why:  a sixteen-band scroll gives a reader no sense of where they are. The rail answers
              that, and it is the whole of the page's behaviour — everything else is static, which
              is what lets the document print correctly.
        What: one IntersectionObserver over the bands.
        Result: the dot of the band crossing the middle of the viewport carries the `on` class.
        Changelog: 2026-10-24 — Created.
        """
        return """
const dots = new Map([...document.querySelectorAll("#rail a")]
  .map(a => [a.getAttribute("href").slice(1), a]));
const seen = new Set();
const io = new IntersectionObserver(entries => {
  for (const e of entries) e.isIntersecting ? seen.add(e.target.id) : seen.delete(e.target.id);
  for (const [id, dot] of dots) dot.classList.toggle("on", seen.has(id));
}, { rootMargin: "-45% 0px -45% 0px" });
document.querySelectorAll("section.band, header.cover").forEach(el => io.observe(el));
"""

    def render(self) -> str:
        """Assemble every band, in order, into one document.

        Why:  the order *is* the argument — problem, people, constraints, audit, options, choice,
              system, architecture, flow, journeys, screens, what is open.
        What: calls each section method once and wraps the result in the page shell.
        Result: a complete HTML string with no external reference of any kind.
        Changelog: 2026-10-24 — Created.

        Input:  none.
        Output: str — the document.
        """
        s = self.sections
        body = "".join((
            s.cover(), s.overview(), s.problem(), s.people(), s.rules(), s.audit(), s.three(),
            s.direction(), s.system(), s.ia(), s.flow(), s.journeys(), s.screens(),
            s.open_questions(), s.honest(), s.close(),
        ))
        return (
            "<!doctype html>\n<html lang=\"en\">\n<head>\n<meta charset=\"utf-8\">\n"
            '<meta name="viewport" content="width=device-width, initial-scale=1">\n'
            f"<title>{C.PRODUCT} &mdash; a UX case study</title>\n"
            '<meta name="description" content="How an offline-first personal finance app for Indian '
            'money was audited, redesigned three ways, and made legible as one surface.">\n'
            f"<style>\n{self._styles()}\n</style>\n</head>\n<body>\n"
            f"{self._rail()}\n{body}\n<script>{self._script()}</script>\n</body>\n</html>\n"
        )


def check(doc: Document) -> list[str]:
    """Verify every counted claim and every named picture before the document is believed.

    Why:  a case study is read by people who cannot check it, so it must check itself. Each figure
          in the stat strip is a claim about this repository; each journey walked is a claim that
          the flow table has a route for every step of it. Both are cheap to verify and expensive
          to get wrong in a document somebody is shown.
    What: compares the stated counts against `build_v4_flow` and the files on disk, confirms the
          four walked journeys exist and are fully routed, and reports every missing picture.
    Result: a list of complaints, empty when the document is sound.
    Changelog: 2026-10-24 — Created.

    Input:  doc — a Document whose `render()` has already run, so its bank knows what was missing.
    Output: list[str] — one line per problem found, in the order the checks run.
    """
    bad: list[str] = []
    stated = {k: v for v, k in C.STATS}

    counted = {
        "screens designed in the chosen direction": len(F.SCREENS),
        "routes between them, every one accounted for": len(F.EDGES),
        "questions the design has not answered yet": len(F.GAPS),
        "committed renders the build keeps honest":
            len(list(ROOT.glob("*/*/src/test/snapshots/images/*.png")))
            + len(list(ROOT.glob("*/src/test/snapshots/images/*.png"))),
    }
    for label, real in counted.items():
        if label not in stated:
            bad.append(f"STATS has no row labelled {label!r} to check")
        elif stated[label] != str(real):
            bad.append(f"STATS says {stated[label]} {label}, the repository has {real}")

    drawn = sum(1 for *_, d in F.EDGES if d)
    honesty = " ".join(b for _, b in C.HONESTY)
    for figure, what in ((drawn, "drawn"), (len(F.EDGES) - drawn, "proposed")):
        if f"{figure} " not in honesty:
            bad.append(f"the closing argument does not state the {figure} {what} routes")

    shipped = (ROOT / "docs/screens/USER_FLOW.md").read_text(encoding="utf-8")
    if "The app has **25 screens**" not in shipped:
        bad.append("USER_FLOW.md no longer says the app has 25 screens; the stat strip does")

    from case_study_sections import WALKED
    names = {name for name, _, _ in F.JOURNEYS}
    for name in WALKED:
        if name not in names:
            bad.append(f"journey {name!r} is walked here but no longer exists in the flow")
    for name, steps, _ in F.JOURNEYS:
        keys = [k for k in steps if k]
        for a, b in zip(keys, keys[1:]):
            if (a, b) not in doc.sections.taps:
                bad.append(f"journey {name!r}: no route from {a} to {b} in the edge table")

    for rel in sorted(set(doc.bank.missing)):
        bad.append(f"picture not found: {rel}")
    return bad


def to_pdf() -> bool:
    """Print the written document to a PDF beside the other design documents.

    Why:  three of this project's design documents are PDFs, and a reader who was sent one expects
          the others in the same form. The HTML is the original; the PDF is a rendering of it.
    What: headless Chrome, with the page's own print stylesheet doing the work.
    Result: True when the PDF was written.
    Changelog: 2026-10-24 — Created.

    Input:  none; reads OUT and writes PDF.
    Output: bool — whether a file now exists.
    """
    shot = PageShot(HERE / ".build")
    if not shot.browser:
        print("  ! no Chrome found; skipping the PDF", file=sys.stderr)
        return False
    subprocess.run(
        [shot.browser, "--headless=new", "--no-pdf-header-footer", f"--print-to-pdf={PDF}",
         "--no-sandbox", "--disable-gpu", "--virtual-time-budget=9000", OUT.as_uri()],
        capture_output=True, check=False, timeout=240,
    )
    return PDF.is_file()


def build() -> int:
    """Photograph the canvas, assemble the document, check it, and write both files.

    Why:  one entry point, so the document cannot be half-built: the checks run against the same
          render that is about to be written, and a complaint stops the write.
    What: the whole build, in the order the pieces depend on each other.
    Result: 0 when both files are written, 1 when a check failed and nothing was written.
    Changelog: 2026-10-24 — Created.

    Input:  none; `--no-pdf` on the command line skips the PDF.
    Output: int — a process exit status.
    """
    print("photographing the canvas…")
    canvas = PageShot(HERE / ".build").capture(
        HERE.parent / "redesign-v4" / "v4-canvas.html", "canvas", (2400, 1180), settle_ms=4000)
    if not canvas:
        print("  ! no canvas picture; the flow band will omit its plate", file=sys.stderr)

    doc = Document(canvas)
    html = doc.render()
    if (bad := check(doc)):
        print(f"\nrefusing to build — {len(bad)} problem(s):", file=sys.stderr)
        for line in bad:
            print(f"  · {line}", file=sys.stderr)
        return 1

    OUT.write_text(html, encoding="utf-8")
    size = len(html.encode("utf-8"))
    print(f"wrote {OUT.name} — {size / 1024 / 1024:.1f} MB, "
          f"{len(doc.bank.cache)} pictures, {len(RAIL)} stops on the rail")
    if "--no-pdf" not in sys.argv:
        print("printing the PDF…")
        print(f"wrote {PDF.name}" if to_pdf() else "  ! the PDF was not written")
    return 0


if __name__ == "__main__":
    raise SystemExit(build())
