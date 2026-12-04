#!/usr/bin/env python3
"""Convert the blueprint's Markdown documents into one LaTeX body.

Why it was written
    The twelve blueprint documents are the source of truth and must stay
    Markdown: they are reviewed, diffed and validated as text. The deliverable
    the clinic owner asked for is a single PDF. `pandoc` is not installed on
    this machine and there is no `pip`, so the conversion has to be done with
    the standard library against the one engine that is available, `pdflatex`.
    This module is that conversion, kept separate from the build so it can be
    tested without rendering anything.

What it is used for
    Imported by `build_blueprint_pdf.py`, which feeds it each document in order
    and wraps the result in a preamble, a title page and a table of contents.

Conclusion / result
    Produces LaTeX source for a Markdown document: headings become sectioning
    commands, GFM tables become `longtable`s sized to their content, fenced
    code becomes `verbatim`, and every character that `pdflatex` cannot set is
    either mapped to an equivalent or reported, never silently dropped.

Change log
    Changed: 2026-10-18 -- initial version, in another repository.
    Changed: 2026-10-23 -- an upright figure now carries its alt text as a
    caption, as a full-page one already did. Without it, four of the
    blueprint's five figures were captioned and the fifth was a picture with
    nothing saying what it showed.
    Changed: 2026-10-23 -- adopted here with the project blueprint. Added the
    three characters this project's documents use that the map did not carry:
    the tolerance sign in a requirement ("amount +/-1%"), and the arrow and
    section sign that appear inside code fences, where an unmapped character
    was silently becoming a question mark in a rendered diagram.

Input
    Markdown text, as a string, plus the heading offset for the document.

Output
    LaTeX source, as a string. Characters with no mapping are collected in
    `MarkdownToLatex.unmapped` so the build can report them rather than letting
    a broken glyph reach the PDF.
"""

from __future__ import annotations

import math
import re

# Characters the documents use that pdflatex cannot set directly, and what to
# put in their place. Anything outside ASCII and outside this map is reported.
CHARACTER_MAP: dict[str, str] = {
    "₹": r"\rupee ",          # ₹ -- no rupee glyph in this TeX install
    "—": "---",               # em dash
    "–": "--",                # en dash
    "…": r"\ldots{}",         # ellipsis
    "·": r"\textperiodcentered{}",
    "•": r"\textbullet{}",
    "§": r"\S{}",
    "‘": "`",
    "’": "'",
    "“": "``",
    "”": "''",
    "≤": r"$\leq$",
    "≥": r"$\geq$",
    "≠": r"$\neq$",
    "×": r"$\times$",
    "≈": r"$\approx$",
    "→": r"$\rightarrow$",
    "←": r"$\leftarrow$",
    "⇒": r"$\Rightarrow$",
    "✓": r"$\checkmark$",
    "✗": r"$\times$",
    "°": r"\textdegree{}",
    " ": "~",
    "é": r"\'e",
    "−": "$-$",               # minus sign, as in "subtotal - discount"
    "±": r"$\pm$",            # tolerance, as in "amount +/-1% and date +/-1 day"
    "►": r"$\blacktriangleright$",
    "•": r"\textbullet{}",
    "‑": "-",                 # non-breaking hyphen
    "​": "",                  # zero-width space
}

# Plain-text stand-ins used inside a code fence, where a LaTeX macro would
# print literally rather than render. Mostly box drawing, hence the name, but
# it also carries the typographic characters that turn up in hand-drawn
# diagrams and YAML comments. Every such diagram is also rendered properly by
# Graphviz and linked beside it.
BOX_DRAWING_MAP: dict[str, str] = {
    "─": "-", "━": "-", "│": "|", "┃": "|",
    "┌": "+", "┏": "+", "┐": "+", "┓": "+",
    "└": "+", "┗": "+", "┘": "+", "┛": "+",
    "├": "+", "┤": "+", "┬": "+", "┴": "+",
    "┼": "+", "═": "=", "║": "|",
    "▶": ">", "◀": "<", "▼": "v", "▲": "^",
    "→": ">", "←": "<", "↑": "^", "↓": "v",
    "…": "...", "·": ".", "—": "--", "–": "-",
    "₹": "Rs.", "•": "*", "−": "-",
    "≤": "<=", "≥": ">=", "✓": "ok", " ": " ",
    "►": ">", "§": "S", "±": "+/-",
}

LATEX_SPECIALS: dict[str, str] = {
    "\\": r"\textbackslash{}",
    "{": r"\{",
    "}": r"\}",
    "$": r"\$",
    "&": r"\&",
    "#": r"\#",
    "%": r"\%",
    "_": r"\_",
    "~": r"\textasciitilde{}",
    "^": r"\textasciicircum{}",
}

HEADING_COMMANDS: tuple[str, ...] = (
    "section", "subsection", "subsubsection", "paragraph", "subparagraph",
)


class MarkdownToLatex:
    """Convert one Markdown document to LaTeX body source.

    Why it was written
        The blueprint's Markdown uses a narrow, known subset -- headings,
        pipe tables, fenced code, bullet and numbered lists, bold, italic,
        inline code, links and images. A full Markdown engine is unavailable
        and unnecessary; what is needed is a converter that handles that subset
        exactly and complains about anything else instead of guessing.
    What it is used for
        One instance per document, created by `build_blueprint_pdf.py`.
    Conclusion / result
        `convert()` returns LaTeX source. Tables are sized from their content
        so a 10-column table still fits the page; unmappable characters are
        collected rather than silently replaced.
    Change log
        Changed: 2026-10-18 -- initial version.

    Input:
        heading_offset (int): how far to push headings down the sectioning
            hierarchy. 0 keeps `#` as `\\section`; 1 makes `#` a
            `\\subsection`, which is what a document included under a chapter
            heading needs.
        image_resolver (callable | None): given the image path written in the
            Markdown, returns the path to use in `\\includegraphics`, or None
            to drop the image. Lets the build swap a `.png` for the `.pdf`
            Graphviz also produced.
    Output:
        not applicable -- results come from `convert()` and `unmapped`.
    """

    # Table geometry. These describe the document the build script produces
    # (a4paper, margin=18mm, \tabcolsep set to 3pt in render_table), so a
    # change to the preamble's geometry belongs here too.
    TABCOLSEP_PT = 3.0
    PORTRAIT_LINE_PT = 493.5      # 210mm - 2 * 18mm
    LANDSCAPE_LINE_PT = 740.0     # 297mm - 2 * 18mm
    BOLD_WIDTH_FACTOR = 1.12      # bold is wider than the plain-text estimate
    MONO_WIDTH_FACTOR = 1.25      # and \\texttt is wider still
    EM_PER_CHARACTER = 0.55       # Latin Modern, averaged over mixed-case text
    UPPERCASE_WIDTH_FACTOR = 1.10 # ALL CAPS is wider than that average

    # Where a long identifier may wrap, and how long it must be first.
    BREAK = "\u200b"            # zero-width space; escape() turns it into a break
    BREAK_AFTER = ":/_.-"
    MIN_BREAKABLE_LENGTH = 14

    # The size ladder, largest first. A table starts at the size its column
    # count earns and steps down this list while its columns still do not fit.
    SIZES = ((r"\small", 9.0), (r"\footnotesize", 8.0),
             (r"\scriptsize", 7.0), (r"\tiny", 5.0))
    LANDSCAPE_FROM_COLUMNS = 8


    def __init__(self, heading_offset: int = 0, image_resolver=None) -> None:
        self.heading_offset = heading_offset
        self.image_resolver = image_resolver
        self.unmapped: set[str] = set()

    # ------------------------------------------------------------- characters

    def escape(self, text: str, in_verbatim: bool = False) -> str:
        """Make a run of plain text safe for LaTeX.

        Why: every document is full of `snake_case` field names, `%` in
        percentages and `&` in prose, each of which ends a pdflatex run if it
        reaches the source unescaped.
        What: called for every text fragment outside a code fence, and with
        `in_verbatim=True` for the contents of one.
        Conclusion: returns text pdflatex can set, recording any character it
        could not map in `self.unmapped`.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            text (str): the raw fragment.
            in_verbatim (bool): True inside a code fence, where LaTeX specials
                need no escaping but unsupported glyphs still must be replaced.
        Output:
            str -- the escaped fragment.
        """
        out: list[str] = []
        for char in text:
            if char == self.BREAK:
                # A break opportunity this converter inserted. Inside verbatim
                # it would print, so it is simply dropped there.
                if not in_verbatim:
                    out.append(r"\discretionary{}{}{}")
                continue
            if in_verbatim:
                if char in BOX_DRAWING_MAP:
                    out.append(BOX_DRAWING_MAP[char])
                elif char.isascii():
                    out.append(char)
                elif char in CHARACTER_MAP:
                    # Inside verbatim a LaTeX macro would print literally, so
                    # fall back to a plain-text stand-in.
                    out.append("?")
                    self.unmapped.add(char)
                else:
                    out.append("?")
                    self.unmapped.add(char)
                continue

            if char in LATEX_SPECIALS:
                out.append(LATEX_SPECIALS[char])
            elif char.isascii():
                out.append(char)
            elif char in CHARACTER_MAP:
                out.append(CHARACTER_MAP[char])
            else:
                out.append("?")
                self.unmapped.add(char)
        return "".join(out)

    @classmethod
    def size_for_columns(cls, columns: int):
        """The size a table earns from its column count alone.

        Why:    a four-column table should not be set in the same type as a
                ten-column one, and the choice has to be made in one place so
                the escalation in `render_table` can start from it.
        What:   called by `render_table` before it checks whether the columns
                actually fit.
        Conclusion: returns the starting point of the size ladder for this
                table, which the caller may step down from.
        Change log: Changed: 2026-10-23 -- extracted from `render_table`.

        Input:
            columns (int): how many columns the table has.
        Output:
            tuple[str, float] -- the LaTeX size command and its point size.
        """
        if columns <= 4:
            return cls.SIZES[0]
        if columns <= 6:
            return cls.SIZES[1]
        if columns <= 8:
            return cls.SIZES[2]
        return cls.SIZES[3]

    def breakable(self, text: str) -> str:
        """Let a long typewriter token wrap instead of running off the line.

        Why: an identifier like `:domain:engines:classification` or
            `CfoHandRolledCryptoDetectorTest` is one unbreakable word to TeX,
            so in a narrow column or a justified paragraph it simply overhangs
            the margin. Sixty-three of those overhung the blueprint's pages.
        What: called on the contents of every inline code span before it is
            wrapped in `\\texttt`.
        Conclusion: returns the same text with a zero-width space after each
            separator and before each interior capital, which `escape` turns
            into a LaTeX break opportunity, so the word may wrap without a
            hyphen being inserted into an identifier.
        Change log: Changed: 2026-10-23 -- created.

        Input:
            text (str): already-escaped code-span contents.
        Output:
            str -- the same text with a zero-width space at each point where a
            break is acceptable.
        """
        if len(text) < self.MIN_BREAKABLE_LENGTH:
            return text
        out = []
        for position, character in enumerate(text):
            previous = text[position - 1] if position else ""
            # Before an interior capital that follows a lower-case letter or a
            # digit: the camelCase seam, which is where a reader's eye breaks
            # the word anyway.
            if character.isupper() and (previous.islower() or previous.isdigit()):
                out.append(self.BREAK)
            out.append(character)
            # After a separator, so the break falls at the end of a segment
            # rather than the start of the next one.
            if character in self.BREAK_AFTER:
                out.append(self.BREAK)
        return "".join(out)

    def inline(self, text: str) -> str:
        """Convert inline Markdown markup within one line of text.

        Why: bold, italic, inline code and links carry meaning in these
        documents -- a `BR-004` in code ticks reads differently from prose --
        and must survive into the PDF.
        What: applied to every non-table, non-code line, and to each table cell.
        Conclusion: returns LaTeX with `\\textbf`, `\\emph`, `\\texttt` and
        `\\href` applied, and everything else escaped.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            text (str): one line of Markdown, without its block marker.
        Output:
            str -- LaTeX source for that line.
        """
        placeholders: list[str] = []

        def stash(latex: str) -> str:
            """Park finished LaTeX so later escaping cannot touch it."""
            placeholders.append(latex)
            return f"\x00{len(placeholders) - 1}\x00"

        # Images: ![alt](path), with an optional size hint after a pipe --
        # ![Entity relationship model|full](x.png). A detailed diagram scaled
        # to the text width of an A4 page is unreadable, so "full" gives it a
        # landscape page of its own, captioned with its alt text.
        def image(match: re.Match) -> str:
            alt, path = match.group(1), match.group(2)
            hint = ""
            if "|" in alt:
                alt, hint = alt.rsplit("|", 1)
                alt, hint = alt.strip(), hint.strip().lower()
            resolved = self.image_resolver(path) if self.image_resolver else path
            if not resolved:
                return stash("")
            if hint == "full":
                # On a rotated page the frame is still the portrait text block,
                # so a figure set to \linewidth uses about three fifths of what
                # the reader sees. The rotated page is as wide as the portrait
                # block is tall, which is what these two multiples are.
                # Sized to \linewidth and not wider. On a rotated page the
                # frame is still the portrait text block, so a figure cannot be
                # grown into the margins without landing where the page edge
                # is: several attempts at 1.2-1.46 of the line clipped the
                # right-hand side of the widest diagram.
                return stash(
                    "\\begin{landscape}\\begin{center}"
                    "\\includegraphics[width=\\linewidth,height=0.90\\textheight,"
                    "keepaspectratio]{%s}"
                    "\\par\\vspace{6pt}{\\small %s}"
                    "\\end{center}\\end{landscape}" % (resolved, self.escape(alt))
                )
            caption = ("\\par\\vspace{4pt}{\\small %s}" % self.escape(alt)) if alt else ""
            return stash(
                "\\begin{center}\\includegraphics[width=\\linewidth,"
                "height=0.78\\textheight,keepaspectratio]{%s}%s\\end{center}"
                % (resolved, caption)
            )

        text = re.sub(r"!\[([^\]]*)\]\(([^)]+)\)", image, text)

        # Links: [text](target) -- the label is kept, the target dropped unless
        # it is a URL, because a relative link between Markdown files means
        # nothing once every document is one PDF.
        def link(match: re.Match) -> str:
            label, target = match.group(1), match.group(2)
            # A table cell is marked breakable before it is parsed, so a long
            # URL may carry break markers. They belong in what the reader sees,
            # never in what the link points at.
            target = match.group(2).replace(self.BREAK, "")
            rendered = self.inline(label)
            if target.startswith(("http://", "https://")):
                return stash("\\href{%s}{%s}" % (target.replace("#", r"\#"), rendered))
            return stash(rendered)

        text = re.sub(r"\[([^\]]*)\]\(([^)\s]+)\)", link, text)

        # Inline code
        def code(match: re.Match) -> str:
            return stash("\\texttt{%s}" % self.escape(match.group(1)))

        text = re.sub(r"`([^`]+)`", code, text)

        # Bold then italic, longest marker first so **x** is not read as *x*.
        def bold(match: re.Match) -> str:
            return stash("\\textbf{%s}" % self.inline(match.group(1)))

        text = re.sub(r"\*\*([^*]+)\*\*", bold, text)

        def italic(match: re.Match) -> str:
            return stash("\\emph{%s}" % self.inline(match.group(1)))

        text = re.sub(r"(?<!\*)\*([^*]+)\*(?!\*)", italic, text)

        escaped = self.escape(text)
        # Resolve in reverse, then sweep until stable: a stashed fragment can
        # itself contain an earlier placeholder -- `**`BR-004`**` stashes the
        # inline code first and the bold wrapper second -- so a single forward
        # pass would re-insert a sentinel after its index had gone by and leave
        # it in the output.
        for _ in range(len(placeholders) + 1):
            if "\x00" not in escaped:
                break
            for index in range(len(placeholders) - 1, -1, -1):
                escaped = escaped.replace(f"\x00{index}\x00", placeholders[index])
        return escaped

    # ----------------------------------------------------------------- tables

    @staticmethod
    def split_row(line: str) -> list[str]:
        """Split one pipe-table row into its cells.

        Why: cells in these documents contain escaped pipes and trailing
        whitespace, and a naive `split("|")` produces phantom empty columns at
        both ends.
        What: used by `render_table` for the header, the separator and each body
        row.
        Conclusion: returns the cell texts, without the leading and trailing
        empty fields.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            line (str): a line beginning with `|`.
        Output:
            list[str] -- the cell contents, stripped.
        """
        stripped = line.strip()
        if stripped.startswith("|"):
            stripped = stripped[1:]
        if stripped.endswith("|"):
            stripped = stripped[:-1]
        return [cell.strip() for cell in stripped.split("|")]

    def fit_to_line(self, widths: list[float], minimums: list[float],
                    usable: float) -> list[float]:
        """Scale column widths to the line without pushing one below its minimum.

        Why it was written
            The first version rescaled every column by one factor so the widths
            summed to the line. When the minimums already account for most of
            the line -- which is what a nine-column requirements table looks
            like -- that factor pushed narrow columns *under* their minimum,
            and the word that no longer fitted ran off the page edge. In this
            project's blueprint it clipped "Confirmed" from the last column of
            twelve tables, which is the converter's one genuinely bad failure
            mode: a document that renders, and is wrong.
        What it is used for
            Called by `render_table` once the natural widths and the
            per-column minimums are known.
        Conclusion / result
            Returns widths summing to `usable`. A column at its minimum keeps
            it, and the surplus above the minimums absorbs the adjustment. Only
            when the minimums alone exceed the line -- a table too wide to set
            at any width -- does every column shrink together, so the overflow
            is shared rather than dumped on the last column.
        Change log
            Changed: 2026-10-23 -- created, after a nine-column table clipped
            its last column in the project blueprint.

        Input:
            widths (list[float]): natural widths, as fractions of the line.
            minimums (list[float]): the width each column needs for its
                longest unbreakable word.
            usable (float): the fraction of the line the table may occupy.
        Output:
            list[float] -- widths summing to `usable`.
        """
        current = sum(widths)
        if current <= 0:
            return widths
        if current <= usable:
            factor = usable / current
            return [width * factor for width in widths]

        floor = sum(minimums)
        if floor >= usable:
            factor = usable / current
            return [width * factor for width in widths]

        slack = [width - minimum for width, minimum in zip(widths, minimums)]
        total_slack = sum(slack)
        keep = (usable - floor) / total_slack if total_slack else 0.0
        return [minimum + portion * keep
                for minimum, portion in zip(minimums, slack)]

    def render_table(self, rows: list[str]) -> str:
        """Render a GFM pipe table as a `longtable`.

        Why: the blueprint is mostly tables, several of them ten columns wide
        and over a hundred rows long. They must break across pages, repeat
        their header, and shrink to fit rather than running off the paper --
        which is exactly what `longtable` plus content-proportional `p{}`
        columns gives.
        What: called by `convert()` when it meets a run of table lines.
        Conclusion: returns a complete `longtable` environment, wrapped in
        `landscape` when the table is too wide to read upright.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            rows (list[str]): the table's lines, header first, separator
                second, body rows after.
        Output:
            str -- LaTeX source for the table.
        """
        if len(rows) < 2:
            return ""
        header = self.split_row(rows[0])
        body = [self.split_row(row) for row in rows[2:]]
        columns = len(header)
        if columns == 0:
            return ""

        # Two measurements per column: the longest cell, which decides how much
        # of the page it deserves, and the longest single word, which decides
        # how little it can be given before text wraps mid-word. Identifiers
        # like "ENT-003" and headers like "Branches at" are the reason the
        # second measurement exists -- proportion alone squeezed them into a
        # column narrower than the word itself.
        weights: list[float] = []
        longest_words: list[int] = []
        for index in range(columns):
            cells = [header[index]] if index < len(header) else [""]
            cells += [row[index] for row in body if index < len(row)]
            longest = max((min(len(cell), 160) for cell in cells), default=1)
            # A token's width depends on how it is set, not only on how many
            # characters it has. The header row is bold and a backticked token
            # is typewriter, and both are wider than a plain-text estimate --
            # which is how "Operation" came to print on top of "Case", and
            # "BAD_REQUEST" on top of the column beside it.
            word = 1
            for position, cell in enumerate(cells):
                is_header = position == 0
                # Measured as it will be set. An earlier version split on "/"
                # first, which assumed a break opportunity that plain roman
                # text does not have -- so "PUT/GET/DELETE" was measured as
                # three short words and given a column one word wide.
                for token in cell.split():
                    bare = token.strip("`*_|")
                    if not bare:
                        continue
                    factor = 1.0
                    if "`" in token:
                        factor *= self.MONO_WIDTH_FACTOR
                    # The header row is bold, and so is any cell that marks
                    # itself bold -- a status column full of **PARTIAL** is
                    # the case that found this.
                    if is_header or "**" in token:
                        factor *= self.BOLD_WIDTH_FACTOR
                    # EM_PER_CHARACTER is a mixed-case average, and capitals
                    # are wider than it. A column holding nothing but PARTIAL,
                    # HTTP or HTTPS/REST is sized entirely by capitals, and
                    # overhung its column by a point or two without this.
                    letters = [ch for ch in bare if ch.isalpha()]
                    if len(letters) > 1 and all(ch.isupper() for ch in letters):
                        factor *= self.UPPERCASE_WIDTH_FACTOR
                    # Rounded up, not to nearest: rounding 4 * 1.12 down to 4
                    # threw the factor away on exactly the short words -- HTTP,
                    # Code -- that need it most, because they are the ones
                    # whose column has nothing else to make it wider.
                    word = max(word, min(math.ceil(len(bare) * factor), 24))
            weights.append(max(float(longest), 3.0))
            longest_words.append(word)

        # Choosing a size and an orientation is an escalation, not a lookup.
        # A table is set upright at the size its column count earns; if the
        # columns' own minimum widths will not fit on the line at that size,
        # the font steps down before the page is rotated, and only a table
        # that will not fit upright at the smallest size is turned sideways.
        # The previous version chose by column count alone and then let
        # `fit_to_line` squeeze columns under their minimum, which is how a
        # bold "PARTIAL" came to overhang the column it was sitting in.
        #
        # The `p{}` widths are the *text* widths. LaTeX adds \tabcolsep on both
        # sides of every column, and the `@{}` at each end of the spec removes
        # only the two outer ones -- so each of the (columns - 1) internal
        # boundaries costs 2 * \tabcolsep on top of the widths. A budget that
        # ignores that overflows the line by exactly that much, which is what
        # made a five-column table's bold headers print over their neighbours.
        #
        # On a rotated page the running head stays with the portrait frame, so
        # it is drawn down the right-hand edge of what the reader sees. A table
        # set to the full line runs into it -- which clipped the last column of
        # every nine-column table in this project's blueprint -- so a landscape
        # table stops short of that strip.
        def budget(rotated: bool, size_pt: float):
            """Line budget, per-character width and column minimums for a setting."""
            line_points = self.LANDSCAPE_LINE_PT if rotated else self.PORTRAIT_LINE_PT
            gutters = 2 * self.TABCOLSEP_PT * (columns - 1) / line_points
            usable = (0.92 if rotated else 0.97) - gutters
            char_width = self.EM_PER_CHARACTER * size_pt / line_points
            minimums = [min(word * char_width + 0.012, 0.22)
                        for word in longest_words]
            return usable, minimums

        natural = self.size_for_columns(columns)
        landscape = columns >= self.LANDSCAPE_FROM_COLUMNS
        chosen = natural
        if not landscape:
            for candidate in self.SIZES:
                if candidate[1] > natural[1]:
                    continue
                usable, minimums = budget(False, candidate[1])
                if sum(minimums) <= usable:
                    chosen = candidate
                    break
            else:
                landscape = True
                chosen = natural
        size, size_pt = chosen
        usable, minimums = budget(landscape, size_pt)

        total = sum(weights)
        widths = [max(usable * weight / total, minimum)
                  for weight, minimum in zip(weights, minimums)]
        widths = self.fit_to_line(widths, minimums, usable)

        spec = "".join(
            ">{\\raggedright\\arraybackslash}p{%.4f\\linewidth}" % width
            for width in widths
        )

        def render_row(cells: list[str], bold_cells: bool) -> str:
            """Render one row's cells, padding a short row to full width."""
            padded = list(cells) + [""] * (columns - len(cells))
            rendered = []
            for cell in padded[:columns]:
                # Mark long tokens breakable before parsing, so a plain cell
                # like "PUT/GET/DELETE" wraps as readily as a code span does.
                marked = " ".join(self.breakable(token) for token in cell.split(" "))
                latex = self.inline(marked)
                rendered.append("\\textbf{%s}" % latex if bold_cells and latex else latex)
            return " & ".join(rendered) + r" \\"

        lines = []
        if landscape:
            lines.append(r"\begin{landscape}")
        lines.append(r"\begingroup" + size)
        lines.append(r"\setlength{\tabcolsep}{3pt}")
        lines.append(r"\renewcommand{\arraystretch}{1.15}")
        lines.append(r"\begin{longtable}{@{}%s@{}}" % spec)
        lines.append(r"\toprule")
        lines.append(render_row(header, True))
        lines.append(r"\midrule")
        lines.append(r"\endfirsthead")
        lines.append(r"\toprule")
        lines.append(render_row(header, True))
        lines.append(r"\midrule")
        lines.append(r"\endhead")
        lines.append(r"\bottomrule")
        lines.append(r"\endfoot")
        for row in body:
            lines.append(render_row(row, False))
        lines.append(r"\end{longtable}")
        lines.append(r"\endgroup")
        if landscape:
            lines.append(r"\end{landscape}")
        return "\n".join(lines)

    # ------------------------------------------------------------------ lists

    def render_list(self, items: list[tuple[int, str, str]]) -> str:
        """Render a run of list items, honouring nesting by indent.

        Why: the documents nest bullets two deep in places, and a flat render
        loses the structure that makes a rule and its sub-points readable.
        What: called by `convert()` for each run of consecutive list lines.
        Conclusion: returns nested `itemize` and `enumerate` environments.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            items (list[tuple[int, str, str]]): one tuple per item --
                indent in spaces, "ul" or "ol", and the item's text.
        Output:
            str -- LaTeX source for the list.
        """
        lines: list[str] = []
        stack: list[tuple[int, str]] = []
        for indent, kind, text in items:
            level = indent // 2
            while stack and stack[-1][0] > level:
                lines.append(r"\end{%s}" % ("itemize" if stack[-1][1] == "ul" else "enumerate"))
                stack.pop()
            if not stack or stack[-1][0] < level:
                environment = "itemize" if kind == "ul" else "enumerate"
                lines.append(
                    r"\begin{%s}\setlength{\itemsep}{1pt}\setlength{\parskip}{0pt}"
                    % environment
                )
                stack.append((level, kind))
            lines.append(r"\item %s" % self.inline(text))
        while stack:
            lines.append(r"\end{%s}" % ("itemize" if stack[-1][1] == "ul" else "enumerate"))
            stack.pop()
        return "\n".join(lines)

    # ---------------------------------------------------------------- convert

    def convert(self, markdown: str) -> str:
        """Convert a whole Markdown document to LaTeX body source.

        Why: the single entry point the build needs, so block detection happens
        in one place and in one pass.
        What: called once per blueprint document.
        Conclusion: returns the LaTeX body. YAML front matter is dropped -- the
        build takes the title from its own index rather than from the document.
        Change log: Changed: 2026-10-18 -- initial version.

        Input:
            markdown (str): the document's full text.
        Output:
            str -- LaTeX source, without a preamble or `document` environment.
        """
        lines = markdown.replace("\r\n", "\n").split("\n")

        # Drop YAML front matter.
        if lines and lines[0].strip() == "---":
            for index in range(1, len(lines)):
                if lines[index].strip() == "---":
                    lines = lines[index + 1:]
                    break

        out: list[str] = []
        index = 0
        while index < len(lines):
            line = lines[index]
            stripped = line.strip()

            # Fenced code block
            if stripped.startswith("```"):
                index += 1
                block: list[str] = []
                while index < len(lines) and not lines[index].strip().startswith("```"):
                    block.append(self.escape(lines[index], in_verbatim=True))
                    index += 1
                index += 1
                out.append(r"\begin{quote}\begingroup\scriptsize\begin{verbatim}")
                out.extend(block)
                out.append(r"\end{verbatim}\endgroup\end{quote}")
                continue

            # Blank line
            if not stripped:
                out.append("")
                index += 1
                continue

            # Heading
            heading = re.match(r"^(#{1,6})\s+(.*)$", stripped)
            if heading:
                depth = len(heading.group(1)) - 1 + self.heading_offset
                depth = min(depth, len(HEADING_COMMANDS) - 1)
                command = HEADING_COMMANDS[depth]
                title = self.inline(heading.group(2).strip())
                out.append(r"\needspace{4\baselineskip}")
                out.append("\\%s*{%s}" % (command, title))
                if depth <= 1:
                    out.append(r"\addcontentsline{toc}{%s}{%s}" % (command, title))
                index += 1
                continue

            # Horizontal rule
            if re.fullmatch(r"(-{3,}|\*{3,}|_{3,})", stripped):
                out.append(r"\vspace{0.5em}\hrule\vspace{0.5em}")
                index += 1
                continue

            # Table
            if stripped.startswith("|"):
                rows = []
                while index < len(lines) and lines[index].strip().startswith("|"):
                    rows.append(lines[index])
                    index += 1
                if len(rows) >= 2 and re.fullmatch(r"[\s|:\-]+", rows[1].strip()):
                    out.append(self.render_table(rows))
                else:
                    for row in rows:
                        out.append(self.inline(row))
                continue

            # Block quote
            if stripped.startswith(">"):
                quoted: list[str] = []
                while index < len(lines) and lines[index].strip().startswith(">"):
                    quoted.append(lines[index].strip().lstrip(">").strip())
                    index += 1
                out.append(r"\begin{quote}\itshape")
                out.append(self.inline(" ".join(quoted)))
                out.append(r"\end{quote}")
                continue

            # List
            item = re.match(r"^(\s*)([-*]|\d+\.)\s+(.*)$", line)
            if item:
                items: list[tuple[int, str, str]] = []
                while index < len(lines):
                    match = re.match(r"^(\s*)([-*]|\d+\.)\s+(.*)$", lines[index])
                    if not match:
                        if lines[index].strip() and lines[index].startswith("  "):
                            # Continuation of the previous item.
                            if items:
                                indent, kind, text = items[-1]
                                items[-1] = (indent, kind, text + " " + lines[index].strip())
                            index += 1
                            continue
                        break
                    kind = "ul" if match.group(2) in ("-", "*") else "ol"
                    items.append((len(match.group(1)), kind, match.group(3)))
                    index += 1
                out.append(self.render_list(items))
                continue

            # Paragraph
            paragraph: list[str] = []
            while index < len(lines):
                current = lines[index]
                if (not current.strip()
                        or current.strip().startswith(("|", ">", "#", "```"))
                        or re.match(r"^(\s*)([-*]|\d+\.)\s+", current)):
                    break
                paragraph.append(current.strip())
                index += 1
            out.append(self.inline(" ".join(paragraph)))

        return "\n".join(out)


def convert_markdown(markdown: str, heading_offset: int = 0, image_resolver=None):
    """Convert Markdown to LaTeX and report any character that could not be set.

    Why: callers want both results together, and a module-level function keeps
    the common case to one line without hiding the unmapped characters.
    What: the convenience wrapper used by `build_blueprint_pdf.py` and by the
    tests.
    Conclusion: returns the LaTeX body and the set of unmappable characters.
    Change log: Changed: 2026-10-18 -- initial version.

    Input:
        markdown (str): the document text.
        heading_offset (int): see `MarkdownToLatex`.
        image_resolver (callable | None): see `MarkdownToLatex`.
    Output:
        tuple[str, set[str]] -- the LaTeX source, and the characters replaced
        by `?`.
    """
    converter = MarkdownToLatex(heading_offset=heading_offset, image_resolver=image_resolver)
    return converter.convert(markdown), converter.unmapped
