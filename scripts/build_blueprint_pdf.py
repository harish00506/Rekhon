#!/usr/bin/env python3
"""Build the single-PDF editions of the AI Personal CFO project blueprint.

Why it was written
    The twelve blueprint documents live as Markdown because that is what gets
    reviewed, diffed and validated by `validate_blueprint.py`. A reader who is
    being shown the project wants one file instead. Doing that by hand would
    mean rendering five Graphviz diagrams, concatenating twelve documents in
    the right order, running pdflatex twice so the table of contents settles,
    and remembering to check the result was actually produced -- and people
    forget the last step, which is how a stale PDF gets sent.

What it is used for
    Run from the project root after any change to `docs/project-blueprint/`.
    It is the only supported way to produce the PDF; the `.tex` it writes is
    generated output and is never hand-edited.

Conclusion / result
    Writes `build/ai-personal-cfo-blueprint.pdf` and its two companion
    editions, prints each page count from `pdfinfo`, and exits non-zero if a
    diagram fails to render, pdflatex fails, or the PDF is missing -- so a
    failed build can never be reported as a success.

    Nothing in Gradle or CI runs this, exactly as nothing runs
    `docs/screens/build_pdf.py`. It needs `dot` and `pdflatex`, neither of
    which is a build dependency (P-04).

Change log
    Changed: 2026-10-18 -- initial version, in another repository.
    Changed: 2026-10-19 -- added editions, so the same pipeline also builds the
    short summary. The alternative was a second script that duplicated the
    preamble, which would have drifted from this one within a week.
    Changed: 2026-10-23 -- adopted here with the project blueprint. Retitled
    for this project, and given a third edition so the architecture and gap
    report -- the document that says where the code and the SRS disagree --
    travels with the blueprint rather than being the one file nobody renders.
    Changed: 2026-10-23 -- the full edition carries that report as Appendix A
    as well, so the detailed PDF is one self-contained document: a reader who
    is handed the file gets the gaps with the specification rather than having
    to be sent a second attachment.

Input
    Optional `--edition full|summary|report|all` (default `all`). Paths are
    derived from this file's location, so it can be run from anywhere.

Output
    Exit code 0 on success, non-zero on any failure. Progress and the page
    count go to stdout; errors to stderr.
"""

from __future__ import annotations

import os
import re
import shutil
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from md_to_latex import convert_markdown  # noqa: E402

PROJECT_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DOCS_DIR = os.path.join(PROJECT_ROOT, "docs")
BLUEPRINT_DIR = os.path.join(DOCS_DIR, "project-blueprint")
DIAGRAM_DIR = os.path.join(BLUEPRINT_DIR, "diagrams")
BUILD_DIR = os.path.join(PROJECT_ROOT, "build")
PDF_NAME = "ai-personal-cfo-blueprint"

# The documents, in reading order, with the title used on their part page.
DOCUMENTS: tuple[tuple[str, str], ...] = (
    ("00-master-blueprint.md", "Master Blueprint"),
    ("01-project-overview-and-scope.md", "Project Overview and Scope"),
    ("02-requirements-and-acceptance-criteria.md", "Requirements and Acceptance Criteria"),
    ("03-business-flows-and-use-cases.md", "Business Flows and Use Cases"),
    ("04-data-dictionary-and-database-design.md", "Data Dictionary and Database Design"),
    ("05-application-architecture.md", "Application Architecture"),
    ("06-api-specification.md", "API Specification"),
    ("07-test-strategy-and-cases.md", "Test Strategy and Cases"),
    ("08-development-and-delivery-plan.md", "Development and Delivery Plan"),
    ("09-risks-decisions-and-open-questions.md",
     "Risks, Decisions, Assumptions and Open Questions"),
    ("10-traceability-matrix.md", "Traceability Matrix"),
    ("11-completeness-checklist.md", "Completeness Checklist"),
)

PREAMBLE = r"""\documentclass[10pt,a4paper]{article}
\usepackage[T1]{fontenc}
\usepackage[utf8]{inputenc}
\usepackage{lmodern}
\usepackage[a4paper,margin=18mm,includefoot]{geometry}
\usepackage{longtable,booktabs,array,tabularx}
\usepackage{graphicx}
\usepackage{xcolor}
\usepackage{amssymb}
\usepackage{textcomp}
\usepackage{needspace}
\usepackage{pdflscape}
\usepackage{parskip}
\usepackage{titlesec}
\usepackage{fancyhdr}
\usepackage{microtype}
\usepackage[hidelinks,bookmarks=true,bookmarksnumbered=false]{hyperref}

\newcommand{\rupee}{Rs.\,}
\definecolor{accent}{HTML}{0F766E}
\definecolor{rule}{HTML}{C9D8D5}

\titleformat{\section}{\Large\bfseries\color{accent}}{}{0pt}{}
\titleformat{\subsection}{\large\bfseries}{}{0pt}{}
\titleformat{\subsubsection}{\normalsize\bfseries}{}{0pt}{}
\titlespacing*{\section}{0pt}{14pt}{6pt}
\titlespacing*{\subsection}{0pt}{10pt}{4pt}
\titlespacing*{\subsubsection}{0pt}{8pt}{3pt}

\pagestyle{fancy}
\fancyhf{}
\renewcommand{\headrulewidth}{0.4pt}
\fancyhead[L]{\footnotesize\color{accent}AI Personal CFO (Rekhon) --- Project Blueprint}
\fancyhead[R]{\footnotesize\leftmark}
\fancyfoot[C]{\footnotesize\thepage}
\setlength{\headheight}{13pt}

\setcounter{tocdepth}{2}
\setcounter{secnumdepth}{0}
\sloppy
\emergencystretch=3em
\hbadness=10000
\vbadness=10000

\begin{document}
"""

TITLE_PAGE = r"""
\begin{titlepage}
\centering
\vspace*{2.0cm}
{\Huge\bfseries\color{accent} AI Personal CFO\par}
\vspace{0.3cm}
{\Large\color{accent} Rekhon\par}
\vspace{0.6cm}
{\LARGE Software Project Blueprint\par}
\vspace{1.2cm}
{\large An offline-first, privacy-first personal finance app for India\\[0.25em]
that computes every figure on the device, and shows its working\par}
\vspace{1.4cm}
\begin{minipage}{0.86\textwidth}
\centering\small
\begin{tabular}{@{}ll@{}}
\toprule
\textbf{Prepared for} & Harish G --- project owner and sole maintainer \\
\textbf{Date} & 23 October 2026 \\
\textbf{Version examined} & v0.13.10 \\
\textbf{Status} & Draft \\
\textbf{Readiness verdict} & \textbf{READY WITH RISKS} --- 0 blocking questions, 0 critical gaps \\
\textbf{Platform} & Android, Kotlin, Jetpack Compose; 60 Gradle modules \\
\textbf{Storage} & Room over SQLCipher, key in the Android Keystore \\
\textbf{Deployment} & One APK. No server holds user data \\
\textbf{Documents} & 12 linked parts, 5 diagrams \\
\textbf{Produced by} & \texttt{software-project-blueprint} skill \\
\bottomrule
\end{tabular}
\end{minipage}
\vspace{1.4cm}

\begin{minipage}{0.86\textwidth}\small\itshape
This blueprint is documentation, not application code. It is written from the
project's own sources --- the SRS, 82 decision records, and the shipped tree at
v0.13.10 --- so each requirement carries what was actually built against it.
Anything concluded rather than read is marked as an assumption, every missing
link is a numbered gap rather than an omission, and the readiness verdict is
defended from the checklist in Part 11 rather than asserted.
\end{minipage}
\vfill
{\footnotesize Generated from \texttt{docs/project-blueprint/} by
\texttt{scripts/build\_blueprint\_pdf.py}. The Markdown is the source of truth;
this PDF is built output.\par}
\end{titlepage}
"""

SUMMARY_TITLE_BLOCK = r"""
\begin{center}
{\LARGE\bfseries\color{accent} AI Personal CFO (Rekhon)\par}
\vspace{0.25cm}
{\large Blueprint Summary \textemdash\ the ten-minute read\par}
\vspace{0.35cm}
{\footnotesize 23 October 2026 \textperiodcentered\ v0.13.10 \textperiodcentered\
Readiness: \textbf{READY WITH RISKS}, 0 blocking questions \textperiodcentered\
Android, Kotlin, 60 modules, no server\par}
\vspace{0.15cm}
{\footnotesize Full detail: the twelve documents in
\texttt{docs/project-blueprint/}\par}
\end{center}
\vspace{6pt}{\color{rule}\hrule height 1.2pt}\vspace{10pt}
"""

REPORT_TITLE_BLOCK = r"""
\begin{center}
{\LARGE\bfseries\color{accent} AI Personal CFO (Rekhon)\par}
\vspace{0.25cm}
{\large Architecture and Gap Report\par}
\vspace{0.35cm}
{\footnotesize 23 October 2026 \textperiodcentered\ v0.13.10 \textperiodcentered\
Where the code differs from the SRS, and from this project's own rules\par}
\vspace{0.15cm}
{\footnotesize The companion to the blueprint, and deliberately the least
flattering document in the set\par}
\end{center}
\vspace{6pt}{\color{rule}\hrule height 1.2pt}\vspace{10pt}
"""


class Edition:
    """One PDF this pipeline can produce.

    Why it was written
        The project needs two documents from the same source and the same
        LaTeX preamble: the complete blueprint, and a ten-page summary for
        anyone who will not read 162 pages. Holding the differences in one
        value object keeps the build logic identical for both, so a fix to
        table rendering or character mapping reaches both PDFs at once.
    What it is used for
        Two module constants, `FULL` and `SUMMARY`, selected by `--edition`.
    Conclusion / result
        Describes where a PDF's sources live, what it is called, and whether it
        gets a title page, a contents page and per-document part headings.
    Change log
        Changed: 2026-10-19 -- initial version.

    Input:
        key (str): the name used on the command line.
        source_dir (str): directory the documents and their images are
            resolved against.
        documents (tuple): (filename, part title) pairs, in reading order.
        output_stem (str): the PDF's filename without its extension.
        front_matter (str): LaTeX inserted before the first document.
        with_toc (bool): whether to emit a table of contents.
        with_part_pages (bool): whether each document starts a new page under
            a "Part NN" heading.
        output_dir (str): where the finished PDF is placed. It sits beside its
            Markdown source rather than in `build/`, which this repository
            gitignores as a Gradle output -- a deliverable nobody can commit is
            a deliverable that goes stale.
        appendix (tuple): (filename, title) pairs appended after the numbered
            documents, lettered rather than numbered so a reader can tell a
            companion document from a part of the blueprint.
        appendix_dir (str): the directory the appendix is read from, which is
            not `source_dir` -- the gap report lives beside the blueprint
            directory, not inside it.
    Output:
        not applicable -- a data holder.
    """

    def __init__(self, key: str, source_dir: str, documents: tuple[tuple[str, str], ...],
                 output_stem: str, front_matter: str, with_toc: bool,
                 with_part_pages: bool, output_dir: str,
                 appendix: tuple[tuple[str, str], ...] = (),
                 appendix_dir: str = "") -> None:
        self.key = key
        self.source_dir = source_dir
        self.documents = documents
        self.output_stem = output_stem
        self.front_matter = front_matter
        self.with_toc = with_toc
        self.with_part_pages = with_part_pages
        self.output_dir = output_dir
        self.appendix = appendix
        self.appendix_dir = appendix_dir or source_dir


SUMMARY_DOCUMENTS: tuple[tuple[str, str], ...] = (
    ("blueprint-summary.md", "Blueprint Summary"),
)

REPORT_DOCUMENTS: tuple[tuple[str, str], ...] = (
    ("architecture-and-gap-report.md", "Architecture and Gap Report"),
)

FULL = Edition(
    key="full",
    source_dir=BLUEPRINT_DIR,
    documents=DOCUMENTS,
    output_stem=PDF_NAME,
    front_matter=TITLE_PAGE + r"\tableofcontents" + "\n" + r"\clearpage",
    with_toc=True,
    with_part_pages=True,
    output_dir=BLUEPRINT_DIR,
    appendix=(("architecture-and-gap-report.md", "Architecture and Gap Report"),),
    appendix_dir=DOCS_DIR,
)

SUMMARY = Edition(
    key="summary",
    source_dir=DOCS_DIR,
    documents=SUMMARY_DOCUMENTS,
    output_stem="blueprint-summary",
    front_matter=SUMMARY_TITLE_BLOCK,
    with_toc=False,
    with_part_pages=False,
    output_dir=DOCS_DIR,
)

REPORT = Edition(
    key="report",
    source_dir=DOCS_DIR,
    documents=REPORT_DOCUMENTS,
    output_stem="architecture-and-gap-report",
    front_matter=REPORT_TITLE_BLOCK,
    with_toc=False,
    with_part_pages=False,
    output_dir=DOCS_DIR,
)

EDITIONS: dict[str, Edition] = {FULL.key: FULL, SUMMARY.key: SUMMARY, REPORT.key: REPORT}


class BlueprintPdfBuilder:
    """Render the diagrams, assemble the LaTeX and compile the PDF.

    Why it was written
        Three steps have to happen in order and each can fail quietly: a
        Graphviz render, a LaTeX assembly, and two pdflatex passes. Holding
        them in one object keeps the failure handling in one place and lets the
        build report exactly which step broke.
    What it is used for
        Instantiated by `main`.
    Conclusion / result
        After `run()`, the PDF exists and its page count has been read back
        from the file, or the process has already exited non-zero.
    Change log
        Changed: 2026-10-18 -- initial version.

    Input:
        edition (Edition): which PDF to produce. Diagram rendering is shared,
            everything else comes from the edition.
    Output:
        not applicable -- see `run()`.
    """

    def __init__(self, edition: Edition = FULL) -> None:
        self.edition = edition
        self.unmapped: set[str] = set()
        self.warnings: list[str] = []

    def render_diagrams(self) -> int:
        """Render every Graphviz source to PNG and PDF.

        Why: the Markdown links the PNG so it previews in an editor, while the
        PDF build wants the vector version. Both are generated, never committed
        by hand, so they cannot drift from the `.dot` source.
        What: the first step of `run()`.
        Conclusion: returns the number of diagrams rendered; exits the process
        if `dot` is missing or any render fails.
        Change log: Changed: 2026-10-18 -- initial version.

        Input: none beyond `self`.
        Output: int -- how many `.dot` files were rendered.
        """
        if not os.path.isdir(DIAGRAM_DIR):
            return 0
        sources = sorted(
            name for name in os.listdir(DIAGRAM_DIR) if name.endswith(".dot")
        )
        if not sources:
            return 0
        try:
            subprocess.run(["dot", "-V"], capture_output=True, check=True)
        except (OSError, subprocess.CalledProcessError):
            fail("graphviz 'dot' is not available, so the diagrams cannot be rendered. "
                 "Install graphviz, or remove the diagram links from the documents.")
        for name in sources:
            stem = os.path.splitext(name)[0]
            source = os.path.join(DIAGRAM_DIR, name)
            for fmt, flags in (("png", ["-Gdpi=130"]), ("pdf", [])):
                target = os.path.join(DIAGRAM_DIR, f"{stem}.{fmt}")
                result = subprocess.run(
                    ["dot", f"-T{fmt}", *flags, "-o", target, source],
                    capture_output=True, text=True,
                )
                if result.returncode != 0:
                    fail(f"rendering {name} to {fmt} failed:\n{result.stderr.strip()}")
            print(f"  rendered {stem}.png and {stem}.pdf")
        return len(sources)

    def resolve_image(self, path: str) -> str | None:
        """Map an image path from the Markdown to the file LaTeX should include.

        Why: the documents link `diagrams/x.png` so they preview well in an
        editor, but pdflatex should embed the vector `x.pdf` Graphviz also
        produced. A missing file must be dropped rather than breaking the run.
        What: passed to the converter as its `image_resolver`.
        Conclusion: returns an absolute path without its extension (which
        `\\includegraphics` prefers), or None when nothing suitable exists.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            path (str): the path as written in the Markdown, relative to the
                blueprint directory.
        Output:
            str | None -- the path for `\\includegraphics`, or None to skip.
        """
        candidate = os.path.normpath(os.path.join(self.edition.source_dir, path))
        stem, _ = os.path.splitext(candidate)
        for extension in (".pdf", ".png", ".jpg"):
            if os.path.exists(stem + extension):
                return stem.replace("\\", "/")
        self.warnings.append(f"image not found, skipped: {path}")
        return None

    def assemble(self) -> str:
        """Convert every document and wrap the result in a full LaTeX file.

        Why: the PDF is one reading experience, not twelve stapled together, so
        it needs one preamble, one title page, one table of contents and a part
        page per document.
        What: the second step of `run()`.
        Conclusion: returns the complete LaTeX source and writes it to
        `build/blueprint.tex`.
        Change log: Changed: 2026-10-18 -- initial version.

        Input: none beyond `self`.
        Output: str -- the path of the written `.tex` file.
        """
        os.makedirs(BUILD_DIR, exist_ok=True)
        parts: list[str] = [PREAMBLE, self.edition.front_matter]

        numbered = [(self.edition.source_dir, name, title, False)
                    for name, title in self.edition.documents]
        lettered = [(self.edition.appendix_dir, name, title, True)
                    for name, title in self.edition.appendix]

        for index, (directory, filename, title, is_appendix) in enumerate(numbered + lettered):
            source = os.path.join(directory, filename)
            if not os.path.exists(source):
                fail(f"missing blueprint document: {filename}")
            with open(source, encoding="utf-8") as handle:
                markdown = handle.read()

            # The document's own H1 repeats the part title, so drop it.
            markdown = re.sub(r"^#\s+.*$", "", markdown, count=1, flags=re.MULTILINE)

            # With part pages, a document's own headings sit one level under
            # the part heading; standing alone, they are the top level.
            body, unmapped = convert_markdown(
                markdown,
                heading_offset=1 if self.edition.with_part_pages else 0,
                image_resolver=self.resolve_image,
            )
            self.unmapped |= unmapped

            if self.edition.with_part_pages:
                label = ("Appendix " + chr(ord("A") + index - len(numbered))
                         if is_appendix else "Part " + filename[:2])
                parts.append(r"\clearpage")
                parts.append(r"\markboth{%s}{%s}" % (label, label))
                parts.append(r"\section*{\color{accent}%s \textemdash\ %s}"
                             % (label, latex_text(title)))
                parts.append(r"\addcontentsline{toc}{section}{%s \textemdash\ %s}"
                             % (label, latex_text(title)))
                parts.append(r"\vspace{-4pt}{\color{rule}\hrule height 1.2pt}\vspace{10pt}")
            else:
                parts.append(r"\markboth{%s}{%s}"
                             % (latex_text(title), latex_text(title)))
            parts.append(body)

        parts.append(r"\end{document}")
        tex_path = os.path.join(BUILD_DIR, f"{self.edition.output_stem}.tex")
        with open(tex_path, "w", encoding="utf-8") as handle:
            handle.write("\n".join(parts))
        print(f"  assembled {len(numbered) + len(lettered)} document(s) into {tex_path}")
        return tex_path

    def compile(self, tex_path: str) -> str:
        """Run pdflatex twice and confirm a PDF came out.

        Why: the first pass writes the `.aux` the table of contents and the
        `longtable` column widths are read back from on the second. Running it
        once produces a PDF with an empty contents page, which looks finished
        and is not.
        What: the third step of `run()`.
        Conclusion: returns the path of the produced PDF, or exits non-zero
        with the relevant lines of the pdflatex log.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            tex_path (str): the assembled `.tex` file.
        Output:
            str -- the path of the produced PDF.
        """
        stem = self.edition.output_stem
        log_path = os.path.join(BUILD_DIR, f"{stem}.log")
        for pass_number in (1, 2):
            result = subprocess.run(
                ["pdflatex", "-interaction=nonstopmode", "-file-line-error",
                 "-output-directory", BUILD_DIR, tex_path],
                capture_output=True, text=True,
            )
            if result.returncode != 0:
                fail(f"pdflatex failed on pass {pass_number} of the "
                     f"{self.edition.key} edition:\n"
                     + "\n".join(read_log_errors(log_path) or [result.stdout[-2000:]]))
            print(f"  pdflatex pass {pass_number} ok")

        produced = os.path.join(BUILD_DIR, f"{stem}.pdf")
        if not os.path.exists(produced):
            fail("pdflatex reported success but produced no PDF")
        for extension in (".aux", ".log", ".out", ".toc"):
            leftover = os.path.join(BUILD_DIR, stem + extension)
            if os.path.exists(leftover):
                os.remove(leftover)

        # The .tex is an intermediate and stays in build/; the PDF is a
        # deliverable and goes beside the Markdown it was made from, because
        # build/ is gitignored here.
        os.makedirs(self.edition.output_dir, exist_ok=True)
        final = os.path.join(self.edition.output_dir, f"{stem}.pdf")
        shutil.move(produced, final)
        return final

    def report(self, pdf_path: str) -> None:
        """Print the page count and anything the build had to compromise on.

        Why: "the build passed" is not the same as "the document is right".
        The page count proves a PDF exists and was read back; the unmapped
        characters and missing images are the two ways this pipeline can
        quietly degrade a document.
        What: the last step of `run()`.
        Conclusion: prints the summary; does not change the exit code, because
        neither condition makes the PDF unusable.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            pdf_path (str): the produced PDF.
        Output:
            None -- prints to stdout.
        """
        size_mb = os.path.getsize(pdf_path) / (1024 * 1024)
        pages = "unknown"
        try:
            info = subprocess.run(["pdfinfo", pdf_path], capture_output=True, text=True)
            if info.returncode == 0:
                match = re.search(r"^Pages:\s+(\d+)", info.stdout, re.MULTILINE)
                if match:
                    pages = match.group(1)
        except OSError:
            pass
        print(f"\nBuilt {pdf_path}")
        print(f"  pages: {pages}    size: {size_mb:.1f} MB")
        if self.unmapped:
            listed = ", ".join(sorted(f"U+{ord(char):04X} {char!r}" for char in self.unmapped))
            print(f"  NOTE: {len(self.unmapped)} character(s) had no LaTeX mapping "
                  f"and were replaced with '?': {listed}")
        if self.warnings:
            for warning in self.warnings:
                print(f"  NOTE: {warning}")

    def run(self) -> int:
        """Render, assemble, compile and report.

        Why: one entry point whose return value is the process exit code.
        What: called by `main`.
        Conclusion: returns 0; every failure path exits non-zero before
        reaching the end.
        Change log: Changed: 2026-10-18 -- initial version.

        Input: none beyond `self`.
        Output: int -- the exit code.
        """
        print(f"Building the {self.edition.key} edition")
        print("Rendering diagrams...")
        count = self.render_diagrams()
        print(f"  {count} diagram source(s)")
        print("Assembling LaTeX...")
        tex_path = self.assemble()
        print("Compiling PDF...")
        pdf_path = self.compile(tex_path)
        self.report(pdf_path)
        return 0


def read_log_errors(log_path: str, limit: int = 25) -> list[str]:
    """Pull the real errors out of a pdflatex log.

    Why: pdflatex writes thousands of lines and buries the one that matters.
    With `-file-line-error` the errors are prefixed `file:line:`, and the
    following line holds the explanation -- but plain `!` lines still appear
    for some classes of failure, so both forms must be collected or a build
    fails with no usable message.
    What: called by `BlueprintPdfBuilder.compile` when pdflatex exits non-zero.
    Conclusion: returns the error lines with the explanation that follows each,
    newest file first, truncated to `limit` entries.
    Change log: Changed: 2026-10-18 -- added after a run exited non-zero and
    the extractor matched nothing, reporting a page of font paths instead.

    Input:
        log_path (str): path to `blueprint.log`.
        limit (int): how many errors to return.
    Output:
        list[str] -- the error lines, or an empty list if the log is missing.
    """
    if not os.path.exists(log_path):
        return []
    with open(log_path, encoding="utf-8", errors="replace") as handle:
        lines = [line.rstrip() for line in handle]
    errors: list[str] = []
    for index, line in enumerate(lines):
        if line.startswith("!") or re.search(r"\.tex:\d+:", line):
            detail = lines[index + 1].strip() if index + 1 < len(lines) else ""
            errors.append(f"{line.strip()} {detail}".strip())
            if len(errors) >= limit:
                break
    return errors


def latex_text(text: str) -> str:
    """Escape a short plain string for use in a LaTeX command argument.

    Why: part titles contain commas and ampersands that would otherwise end a
    pdflatex run, and they are the one piece of text this module writes itself
    rather than passing through the converter.
    What: used for the part titles in `assemble`.
    Conclusion: returns the escaped string.
    Change log: Changed: 2026-10-18 -- initial version.

    Input:
        text (str): a short plain-text title.
    Output:
        str -- the LaTeX-safe form.
    """
    for character, replacement in (("&", r"\&"), ("%", r"\%"), ("_", r"\_"), ("#", r"\#")):
        text = text.replace(character, replacement)
    return text


def fail(message: str) -> None:
    """Report a build failure and exit non-zero.

    Why: every failure in this pipeline must stop the build loudly. A PDF that
    was not produced, or was produced from a failed pass, must never be
    reported as a success.
    What: called from every error path.
    Conclusion: writes to stderr and exits with status 1; never returns.
    Change log: Changed: 2026-10-18 -- initial version.

    Input:
        message (str): what went wrong, and where.
    Output:
        None -- the process exits.
    """
    print(f"\nBUILD FAILED: {message}", file=sys.stderr)
    sys.exit(1)


def main(argv: list[str] | None = None) -> int:
    """Run the build for the requested edition or editions.

    Why: gives the project one command that produces its deliverables, and one
    place where "which PDFs exist" is answered.
    What: the module's command-line entry point.
    Conclusion: returns the process exit code; builds every edition by
    default, so neither the summary nor the gap report can silently fall behind
    the full document.
    Change log: Changed: 2026-10-18 -- initial version.
        Changed: 2026-10-19 -- added the `--edition` argument.

    Input:
        argv (list[str] | None): command-line arguments without the program
            name. `--edition full|summary|all`; the default is `all`.
    Output:
        int -- 0 on success.
    """
    arguments = sys.argv[1:] if argv is None else argv
    choice = "all"
    if "--edition" in arguments:
        position = arguments.index("--edition") + 1
        if position >= len(arguments):
            fail("--edition needs a value: full, summary, report or all")
        choice = arguments[position]
    if choice not in ("all", *EDITIONS):
        fail(f"unknown edition {choice!r}; choose full, summary, report or all")

    selected = list(EDITIONS.values()) if choice == "all" else [EDITIONS[choice]]
    for index, edition in enumerate(selected):
        if index:
            print()
        BlueprintPdfBuilder(edition).run()
    return 0


if __name__ == "__main__":
    sys.exit(main())
