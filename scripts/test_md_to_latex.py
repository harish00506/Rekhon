#!/usr/bin/env python3
"""Tests for the Markdown-to-LaTeX converter.

Why it was written
    The converter is the only thing standing between twelve Markdown documents
    and a PDF that either renders or fails after a four-minute pdflatex run.
    Its failure mode is quiet: an unescaped underscore, a lost placeholder or a
    mis-sized table does not crash, it produces a wrong document. These tests
    make each rule in `md_to_latex.py` assert itself in under a second.

What it is used for
    Run by `./gradlew scriptTests` (and therefore by `unitTests`), and
    before every PDF build:
        python3 -I -m unittest discover -s scripts -p "test_*.py" -v

Conclusion / result
    Each test names the behaviour it protects. A failure points at one rule of
    the converter, not at a 161-page PDF.

Change log
    Changed: 2026-10-18 -- initial version.
    Changed: 2026-10-18 -- added test_nested_markup_is_fully_resolved after a
    build produced `\\textbf{^^@0^^@}`: a placeholder nested inside a bold span
    was re-inserted after its index had already been substituted.
    Changed: 2026-10-23 -- adopted into this repository with the project
    blueprint. The file moved from `scripts/tests/` to `scripts/`, because
    `scriptTests` discovers `scripts/test_*.py`; the sys.path insert now points
    at this file's own directory rather than its parent.

Input
    None -- the suite is self-contained and touches no files.

Output
    Standard unittest results; non-zero exit on any failure.
"""

from __future__ import annotations

import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from md_to_latex import MarkdownToLatex, convert_markdown  # noqa: E402


class TestEscaping(unittest.TestCase):
    """Characters that would otherwise end a pdflatex run.

    Why: the documents are full of `snake_case`, `%`, `&` and `₹`, every one of
    which is a LaTeX control character or a glyph this TeX install lacks.
    What: covers `MarkdownToLatex.escape` in both its modes.
    Conclusion: proves nothing reaches the PDF that pdflatex cannot set.
    Change log: Changed: 2026-10-18 -- initial version.

    Input: none. Output: none -- assertions only.
    """

    def setUp(self) -> None:
        self.converter = MarkdownToLatex()

    def test_latex_specials_are_escaped(self) -> None:
        """Underscores, ampersands, percent and braces must be neutralised."""
        result = self.converter.escape("created_at & 95% {x}")
        self.assertIn(r"created\_at", result)
        self.assertIn(r"\&", result)
        self.assertIn(r"95\%", result)
        self.assertIn(r"\{x\}", result)
        self.assertNotIn("created_at", result)  # the unescaped form must be gone

    def test_backslash_does_not_create_a_command(self) -> None:
        """A literal backslash must not become the start of a macro."""
        self.assertEqual(self.converter.escape("a\\b"), r"a\textbackslash{}b")

    def test_known_unicode_is_mapped(self) -> None:
        """Characters in the map become their LaTeX equivalent, not a question mark."""
        result = self.converter.escape("₹650 ≤ 2.5 s — fine · yes")
        self.assertIn(r"\rupee", result)
        self.assertIn(r"$\leq$", result)
        self.assertIn("---", result)
        self.assertNotIn("?", result)
        self.assertEqual(self.converter.unmapped, set())

    def test_unknown_unicode_is_reported_not_hidden(self) -> None:
        """An unmapped glyph is replaced, and recorded so the build can say so."""
        result = self.converter.escape("emoji \U0001F600 here")
        self.assertIn("?", result)
        self.assertIn("\U0001F600", self.converter.unmapped)

    def test_verbatim_keeps_specials_but_fixes_box_drawing(self) -> None:
        """Inside a code fence, `_` stays literal and box characters degrade to ASCII."""
        result = self.converter.escape("a_b ┌──┐ │", in_verbatim=True)
        self.assertIn("a_b", result)
        self.assertNotIn(r"\_", result)
        self.assertIn("+--+", result)
        self.assertIn("|", result)

    def test_empty_input_is_safe(self) -> None:
        """An empty string converts to an empty string, not an error."""
        self.assertEqual(self.converter.escape(""), "")
        self.assertEqual(convert_markdown("")[0].strip(), "")


class TestInlineMarkup(unittest.TestCase):
    """Bold, italic, inline code, links and images.

    Why: these carry meaning in the blueprint -- `BR-004` in code ticks reads
    as an identifier, not prose -- and the placeholder mechanism that protects
    them from escaping is the subtlest part of the converter.
    What: covers `MarkdownToLatex.inline`.
    Conclusion: proves markup survives and that nested markup resolves fully.
    Change log: Changed: 2026-10-18 -- initial version.

    Input: none. Output: none -- assertions only.
    """

    def setUp(self) -> None:
        self.converter = MarkdownToLatex()

    def test_bold_italic_and_code(self) -> None:
        """Each marker maps to its LaTeX command."""
        self.assertIn(r"\textbf{x}", self.converter.inline("**x**"))
        self.assertIn(r"\emph{x}", self.converter.inline("*x*"))
        self.assertIn(r"\texttt{FR-001}", self.converter.inline("`FR-001`"))

    def test_nested_markup_is_fully_resolved(self) -> None:
        """Code inside bold must survive: the regression that broke the first build."""
        result = self.converter.inline("**`OQ-001`** --- a question")
        self.assertIn(r"\textbf{\texttt{OQ-001}}", result)
        self.assertNotIn("\x00", result)

    def test_code_content_is_escaped(self) -> None:
        """An underscore inside inline code is still a LaTeX special."""
        self.assertIn(r"\texttt{created\_at}", self.converter.inline("`created_at`"))

    def test_relative_link_keeps_its_label_only(self) -> None:
        """A link between Markdown files is meaningless in one PDF, so only the text stays."""
        result = self.converter.inline("see [02 Requirements](02-requirements.md) now")
        self.assertIn("02 Requirements", result)
        self.assertNotIn("02-requirements.md", result)

    def test_external_link_becomes_href(self) -> None:
        """A real URL stays clickable."""
        result = self.converter.inline("[docs](https://example.test/a)")
        self.assertIn(r"\href{https://example.test/a}{docs}", result)

    def test_image_uses_the_resolver(self) -> None:
        """The resolver decides which file is embedded, and None drops the image."""
        converter = MarkdownToLatex(image_resolver=lambda path: "/tmp/out/er-diagram")
        result = converter.inline("![ER](diagrams/er-diagram.png)")
        self.assertIn(r"\includegraphics", result)
        self.assertIn("/tmp/out/er-diagram", result)

        dropped = MarkdownToLatex(image_resolver=lambda path: None)
        self.assertNotIn("includegraphics", dropped.inline("![ER](missing.png)"))

    def test_image_size_hint_claims_a_landscape_page(self) -> None:
        """`|full` gives a detailed diagram its own landscape page.

        A 15-entity ER diagram scaled to the text width of A4 is a postage
        stamp, which is what the first summary build produced.
        """
        converter = MarkdownToLatex(image_resolver=lambda path: "/tmp/er")
        result = converter.inline("![Entity relationship model|full](er.png)")
        self.assertIn(r"\begin{landscape}", result)
        self.assertIn(r"\end{landscape}", result)
        self.assertIn("0.90", result)
        self.assertIn("Entity relationship model", result)
        self.assertNotIn("|full", result)

    def test_image_without_hint_stays_inline(self) -> None:
        """The default is an inline, width-constrained image."""
        converter = MarkdownToLatex(image_resolver=lambda path: "/tmp/er")
        result = converter.inline("![Diagram](er.png)")
        self.assertNotIn("landscape", result)
        self.assertIn(r"\includegraphics", result)

    def test_underscore_outside_code_is_not_italic(self) -> None:
        """`a_b_c` is a field name, not emphasis."""
        result = self.converter.inline("field a_b_c here")
        self.assertIn(r"a\_b\_c", result)
        self.assertNotIn(r"\emph", result)


class TestBlocks(unittest.TestCase):
    """Headings, lists, quotes, rules and code fences.

    Why: block detection decides the document's shape; a heading read as a
    paragraph loses a table-of-contents entry, and a list read as prose loses
    the structure of a rule.
    What: covers `MarkdownToLatex.convert`.
    Conclusion: proves each block type produces the right environment.
    Change log: Changed: 2026-10-18 -- initial version.

    Input: none. Output: none -- assertions only.
    """

    def test_heading_levels_and_offset(self) -> None:
        """The offset pushes every heading one level down for inclusion under a part."""
        plain, _ = convert_markdown("# Title\n\n## Sub\n")
        self.assertIn(r"\section*{Title}", plain)
        self.assertIn(r"\subsection*{Sub}", plain)

        offset, _ = convert_markdown("# Title\n", heading_offset=1)
        self.assertIn(r"\subsection*{Title}", offset)

    def test_front_matter_is_dropped(self) -> None:
        """YAML front matter is metadata, not content."""
        result, _ = convert_markdown("---\ntitle: X\nstatus: Draft\n---\n\nBody text\n")
        self.assertNotIn("status: Draft", result)
        self.assertIn("Body text", result)

    def test_fenced_code_becomes_verbatim(self) -> None:
        """Code fences render literally and are not escaped as prose."""
        result, _ = convert_markdown("```json\n{ \"a_b\": 1 }\n```\n")
        self.assertIn(r"\begin{verbatim}", result)
        self.assertIn('{ "a_b": 1 }', result)
        self.assertNotIn(r"a\_b", result)

    def test_bullet_and_numbered_lists(self) -> None:
        """Each list type maps to its environment."""
        bullets, _ = convert_markdown("- one\n- two\n")
        self.assertIn(r"\begin{itemize}", bullets)
        self.assertEqual(bullets.count("\\item "), 2)  # trailing space: \itemsep also contains "\item"

        numbers, _ = convert_markdown("1. one\n2. two\n")
        self.assertIn(r"\begin{enumerate}", numbers)

    def test_nested_list_opens_and_closes(self) -> None:
        """A nested list must be balanced, or pdflatex dies at the end of the file."""
        result, _ = convert_markdown("- outer\n  - inner\n- outer again\n")
        self.assertEqual(result.count(r"\begin{itemize}"), result.count(r"\end{itemize}"))

    def test_block_quote_and_horizontal_rule(self) -> None:
        """Quotes and rules each produce their own construct."""
        quoted, _ = convert_markdown("> a note\n")
        self.assertIn(r"\begin{quote}", quoted)
        ruled, _ = convert_markdown("text\n\n---\n\nmore\n")
        self.assertIn(r"\hrule", ruled)


class TestTables(unittest.TestCase):
    """Pipe tables, which are most of this blueprint.

    Why: the documents contain tables of up to eleven columns and over a
    hundred rows. They must break across pages, repeat their header and fit the
    paper, and a ragged row must not shift every cell after it.
    What: covers `MarkdownToLatex.split_row` and `render_table`.
    Conclusion: proves the longtable output is well formed at any width.
    Change log: Changed: 2026-10-18 -- initial version.

    Input: none. Output: none -- assertions only.
    """

    def setUp(self) -> None:
        self.converter = MarkdownToLatex()

    def test_split_row_drops_edge_pipes(self) -> None:
        """A row's leading and trailing pipes are delimiters, not empty cells."""
        self.assertEqual(self.converter.split_row("| a | b | c |"), ["a", "b", "c"])

    def test_split_row_keeps_empty_cells(self) -> None:
        """An empty cell is meaningful and must not collapse."""
        self.assertEqual(self.converter.split_row("| a |  | c |"), ["a", "", "c"])

    def test_table_renders_as_longtable_with_repeating_header(self) -> None:
        """Headers repeat on each page, which is why longtable is used at all."""
        result, _ = convert_markdown(
            "| ID | Requirement |\n|---|---|\n| FR-001 | The system shall x |\n"
        )
        self.assertIn(r"\begin{longtable}", result)
        self.assertIn(r"\endhead", result)
        self.assertIn(r"\textbf{ID}", result)
        self.assertIn("FR-001", result)

    def test_short_row_is_padded_to_the_column_count(self) -> None:
        """A row with fewer cells than the header must still produce full rows."""
        rows = ["| a | b | c |", "|---|---|---|", "| 1 | 2 |"]
        result = self.converter.render_table(rows)
        body = [line for line in result.splitlines() if line.startswith("1 &")]
        self.assertEqual(len(body), 1)
        self.assertEqual(body[0].count("&"), 2)

    def test_column_widths_sum_to_the_line_width(self) -> None:
        """Widths must not exceed the page, or every row overflows."""
        rows = ["| a | b |", "|---|---|", "| short | " + "x" * 200 + " |"]
        result = self.converter.render_table(rows)
        widths = [float(value) for value in
                  __import__("re").findall(r"p\{([0-9.]+)\\linewidth\}", result)]
        self.assertEqual(len(widths), 2)
        self.assertLessEqual(sum(widths), 1.0)
        self.assertGreater(widths[1], widths[0])

    def test_narrow_column_reserves_room_for_its_longest_word(self) -> None:
        """A column of identifiers must not be squeezed narrower than one identifier.

        Regression: proportional widths alone gave the "Entity" column 4% of the
        line, so every "ENT-003" wrapped to two lines in the PDF.
        """
        import re as _re
        header = "| Entity | Rationale |"
        separator = "|---|---|"
        row = "| ENT-003 | " + "long prose " * 30 + "|"
        result = self.converter.render_table([header, separator, row])
        widths = [float(v) for v in
                  _re.findall(r"p\{([0-9.]+)\\linewidth\}", result)]
        self.assertGreaterEqual(widths[0], 0.05)
        self.assertGreater(widths[1], widths[0])

    def test_wide_table_goes_landscape_and_shrinks(self) -> None:
        """An eleven-column table is unreadable upright at 10pt."""
        header = "| " + " | ".join(f"c{i}" for i in range(11)) + " |"
        separator = "|" + "---|" * 11
        row = "| " + " | ".join(str(i) for i in range(11)) + " |"
        result = self.converter.render_table([header, separator, row])
        self.assertIn(r"\begin{landscape}", result)
        self.assertIn(r"\tiny", result)

    def test_cells_are_escaped_and_marked_up(self) -> None:
        """A cell is inline Markdown, so code and specials both work inside it."""
        rows = ["| Field | Note |", "|---|---|", "| `created_at` | 100% & rising |"]
        result = self.converter.render_table(rows)
        self.assertIn(r"\texttt{created\_at}", result)
        self.assertIn(r"100\% \& rising", result)

    def test_malformed_table_does_not_crash(self) -> None:
        """A table with no separator row is rendered as text rather than failing."""
        result, _ = convert_markdown("| a | b |\n| 1 | 2 |\n")
        self.assertNotIn(r"\begin{longtable}", result)
        self.assertIn("a", result)
        self.assertEqual(self.converter.render_table(["| a |"]), "")
        self.assertEqual(self.converter.render_table([]), "")


class TestWholeDocument(unittest.TestCase):
    """The converter against a document shaped like a real blueprint page.

    Why: the unit tests prove each rule; this proves they compose, which is
    where block-detection bugs actually appear.
    What: covers `convert_markdown` end to end.
    Conclusion: proves a realistic document converts with balanced environments
    and no leftover placeholders.
    Change log: Changed: 2026-10-18 -- initial version.

    Input: none. Output: none -- assertions only.
    """

    SAMPLE = """---
title: "02 — Requirements"
status: Draft
---

# 02 — Requirements

[← Master Blueprint](00-master-blueprint.md)

> Status column: `Confirmed` means the user said it.

## 1. Functional requirements

| ID | Requirement | Status |
|---|---|---|
| FR-001 | The system shall store `created_at` at 100% | Confirmed |

Some prose with **bold `FR-001`**, *italic*, ₹650 and a ≤ 2.5 s target.

- first point
  - nested point
- second point

```json
{ "amount_paise": 65000 }
```

![ER diagram](diagrams/er-diagram.png)
"""

    def test_sample_document_converts_cleanly(self) -> None:
        """Every construct on one page, converted together."""
        result, unmapped = convert_markdown(
            self.SAMPLE, heading_offset=1, image_resolver=lambda path: "/tmp/er"
        )
        self.assertEqual(unmapped, set())
        self.assertNotIn("\x00", result)
        self.assertNotIn("status: Draft", result)
        self.assertIn(r"\subsection*{02 --- Requirements}", result)
        self.assertIn(r"\begin{longtable}", result)
        self.assertIn(r"\textbf{bold \texttt{FR-001}}", result)
        self.assertIn(r"\rupee", result)
        self.assertIn(r"\begin{verbatim}", result)
        self.assertIn(r"\includegraphics", result)
        self.assertEqual(result.count(r"\begin{itemize}"), result.count(r"\end{itemize}"))
        self.assertEqual(result.count(r"\begin{longtable}"), result.count(r"\end{longtable}"))
        self.assertEqual(result.count(r"\begin{verbatim}"), result.count(r"\end{verbatim}"))

    def test_no_unbalanced_environments_in_the_real_documents(self) -> None:
        """The actual blueprint must convert with every environment balanced."""
        blueprint = os.path.join(
            os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
            "docs", "project-blueprint",
        )
        if not os.path.isdir(blueprint):
            self.skipTest("blueprint documents not present")
        for name in sorted(os.listdir(blueprint)):
            if not name.endswith(".md"):
                continue
            with open(os.path.join(blueprint, name), encoding="utf-8") as handle:
                text = handle.read()
            result, unmapped = convert_markdown(text, heading_offset=1,
                                                image_resolver=lambda path: "/tmp/x")
            with self.subTest(document=name):
                self.assertNotIn("\x00", result)
                self.assertEqual(unmapped, set(), f"unmapped characters in {name}")
                for environment in ("itemize", "enumerate", "longtable", "verbatim", "quote"):
                    self.assertEqual(
                        result.count(r"\begin{%s}" % environment),
                        result.count(r"\end{%s}" % environment),
                        f"unbalanced {environment} in {name}",
                    )
    def test_tolerance_and_section_signs_have_mappings(self) -> None:
        """Prose characters this project's requirements use must set, not vanish.

        A requirement reading "amount +/-1% and date +/-1 day" lost its
        tolerance sign to a question mark before these mappings existed, which
        is the converter's one quiet failure mode: a wrong document rather than
        a failed build.
        """
        result, unmapped = convert_markdown("amount \u00b11% within \u00a75.3")
        self.assertEqual(unmapped, set())
        self.assertIn(r"$\pm$", result)
        self.assertIn(r"\S{}", result)

    def test_diagram_characters_degrade_to_ascii_inside_a_fence(self) -> None:
        """Inside verbatim a macro would print literally, so these go to ASCII.

        The arrow and section sign appear in a dependency diagram and in a YAML
        comment; without a stand-in each rendered as `?`, which looks like a
        typo rather than a limitation.
        """
        result, unmapped = convert_markdown(
            "```\nOQ-003 \u2500\u25ba TASK-001  (see \u00a76, \u00b11 day)\n```\n")
        self.assertEqual(unmapped, set())
        self.assertIn("OQ-003 -> TASK-001  (see S6, +/-1 day)", result)
    def test_narrow_columns_keep_their_minimum_width(self) -> None:
        """Fitting a wide table to the line must not clip its narrow columns.

        The regression this protects against rendered twelve nine-column
        tables with the last column's word running off the page edge.
        """
        converter = MarkdownToLatex()
        minimums = [0.05, 0.048, 0.04, 0.10]
        widths = converter.fit_to_line([0.5, 0.05, 0.04, 0.6], minimums, 0.98)
        self.assertAlmostEqual(sum(widths), 0.98, places=6)
        for width, minimum in zip(widths, minimums):
            self.assertGreaterEqual(width + 1e-9, minimum)

    def test_a_narrow_table_grows_to_fill_the_line(self) -> None:
        """Columns that already fit are scaled up, not left short."""
        converter = MarkdownToLatex()
        widths = converter.fit_to_line([0.1, 0.1], [0.05, 0.05], 0.98)
        self.assertAlmostEqual(sum(widths), 0.98, places=6)
        self.assertAlmostEqual(widths[0], widths[1], places=6)

    def test_an_impossible_table_shares_the_overflow(self) -> None:
        """When the minimums alone exceed the line, every column shrinks.

        Dumping the whole overflow on one column is what produced the clipped
        cell; sharing it keeps the damage proportional and visible.
        """
        converter = MarkdownToLatex()
        minimums = [0.6, 0.6]
        widths = converter.fit_to_line([0.6, 0.6], minimums, 0.98)
        self.assertAlmostEqual(sum(widths), 0.98, places=6)
        self.assertAlmostEqual(widths[0], widths[1], places=6)
    def test_an_upright_figure_keeps_its_caption(self) -> None:
        """An upright image must caption itself, as a full-page one does.

        Four of the blueprint's five figures are full-page and were captioned;
        the fifth was upright and arrived as a picture with nothing saying what
        it showed.
        """
        result, _ = convert_markdown("![Figure 2 - capture to insight](d/f.png)",
                                     image_resolver=lambda path: "/tmp/f")
        self.assertIn(r"\includegraphics", result)
        self.assertIn("Figure 2 - capture to insight", result)

    def test_an_uncaptioned_figure_gets_no_empty_caption_box(self) -> None:
        """An image with no alt text must not emit an empty caption."""
        result, _ = convert_markdown("![](d/f.png)", image_resolver=lambda path: "/tmp/f")
        self.assertIn(r"\includegraphics", result)
        self.assertNotIn(r"\small }", result)



class TestBreakableIdentifiers(unittest.TestCase):
    """Long typewriter identifiers must be able to wrap (2026-10-23)."""

    def setUp(self):
        self.converter = MarkdownToLatex()

    def test_a_short_token_is_untouched(self):
        self.assertEqual(self.converter.breakable("short"), "short")

    def test_a_separator_gets_a_break_after_it(self):
        out = self.converter.breakable(":domain:engines:classification")
        self.assertIn(":" + MarkdownToLatex.BREAK + "domain", out)
        self.assertTrue(out.startswith(":"))

    def test_camel_case_breaks_before_an_interior_capital(self):
        out = self.converter.breakable("CfoHandRolledCryptoDetectorTest")
        self.assertIn("Cfo" + MarkdownToLatex.BREAK + "Hand", out)
        self.assertFalse(out.startswith(MarkdownToLatex.BREAK))

    def test_the_marker_becomes_a_latex_break_when_escaped(self):
        out = self.converter.escape(self.converter.breakable("a_long_identifier_here"))
        self.assertIn("\\discretionary{}{}{}", out)
        self.assertNotIn(MarkdownToLatex.BREAK, out)

    def test_the_marker_is_dropped_inside_verbatim(self):
        out = self.converter.escape(self.converter.breakable("a_long_identifier_here"),
                                    in_verbatim=True)
        self.assertNotIn("discretionary", out)
        self.assertNotIn(MarkdownToLatex.BREAK, out)
        self.assertEqual(out, "a_long_identifier_here")

    def test_a_code_span_in_a_cell_keeps_its_backticks_parseable(self):
        marked = self.converter.breakable("`:domain:engines:chat`")
        self.assertIn("\\texttt{", self.converter.inline(marked))

    def test_the_visible_text_is_unchanged(self):
        out = self.converter.breakable("core/database/Migrations.kt")
        self.assertEqual(out.replace(MarkdownToLatex.BREAK, ""),
                         "core/database/Migrations.kt")

    def test_a_link_target_never_carries_a_break_marker(self):
        cell = "see [the docs](https://example.com/a/very/long/path/to/a/page.html)"
        marked = " ".join(self.converter.breakable(token) for token in cell.split(" "))
        out = self.converter.inline(marked)
        self.assertIn("\\href{https://example.com/a/very/long/path/to/a/page.html}", out)

    def test_a_plain_table_cell_is_marked_breakable(self):
        rendered = self.converter.render_table(
            ["| Method | Purpose |", "|---|---|", "| PUT/GET/DELETE | A blob |"])
        self.assertIn("PUT/\\discretionary{}{}{}GET", rendered)


class TestColumnWidthModel(unittest.TestCase):
    """The table-width budget has to account for gutters and for bold (2026-10-23)."""

    def setUp(self):
        self.converter = MarkdownToLatex()

    def widths(self, rows):
        import re
        spec = self.converter.render_table(rows)
        return [float(w) for w in re.findall(r"p\{([0-9.]+)\\linewidth\}", spec)]

    def test_widths_leave_room_for_the_column_gutters(self):
        rows = ["| Operation | Case | Code | HTTP | What the client does |",
                "|---|---|---|---|---|",
                "| API-001 | More than 100 ids | BAD_REQUEST | 400 | A client bug |"]
        widths = self.widths(rows)
        self.assertEqual(len(widths), 5)
        gutters = 2 * MarkdownToLatex.TABCOLSEP_PT * 4 / MarkdownToLatex.PORTRAIT_LINE_PT
        self.assertAlmostEqual(sum(widths), 0.97 - gutters, places=3)

    def test_a_header_column_is_wide_enough_for_its_bold_header(self):
        rows = ["| Operation | What the client does |",
                "|---|---|",
                "| API-001 | A client bug |"]
        widths = self.widths(rows)
        per_char = MarkdownToLatex.EM_PER_CHARACTER * 9.0 / MarkdownToLatex.PORTRAIT_LINE_PT
        needed = len("Operation") * MarkdownToLatex.BOLD_WIDTH_FACTOR * per_char
        self.assertGreaterEqual(widths[0], needed)

    def test_character_width_shrinks_with_the_font_size(self):
        narrow = self.widths(["| a | b | c | d | e | f | g | h | i |",
                              "|---|---|---|---|---|---|---|---|---|",
                              "| 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 | 9 |"])
        self.assertEqual(len(narrow), 9)
        self.assertLess(sum(narrow), 0.92)

if __name__ == "__main__":
    unittest.main(verbosity=2)
