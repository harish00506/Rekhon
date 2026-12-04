"""Tests for gen_adr_digest.py — the generator behind 05-application-architecture.md §10.

Why:    the digest is published in a PDF a reader cannot check against the repository, so
        the extraction has to be right: a mangled claim reads as a decision nobody made.
What:   exercises every parsing path on the real ADR shapes this repository contains, plus
        the degenerate shapes that broke earlier drafts.
Result: a red test here means the digest would misquote an ADR.
Changelog: 2026-10-23 — Created with 18 cases.
Input:  none; fixtures are written to a temporary directory per test.
Output: unittest results.
"""
import os
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from gen_adr_digest import Adr, Digest  # noqa: E402


class AdrFixture:
    """Writes an ADR file to a temporary directory and parses it.

    Why:    every test needs a file on disk, because Adr reads a path.
    What:   a context manager returning the parsed Adr.
    Result: a test reads like the markdown it is about.
    Changelog: 2026-10-23 — Created.
    Input:  name (the file's stem, which must start with four digits) and body markdown.
    Output: an Adr instance.
    """

    def __init__(self, name, body):
        self.name = name
        self.body = body
        self.directory = None

    def __enter__(self):
        self.directory = tempfile.TemporaryDirectory()
        path = Path(self.directory.name) / (self.name + ".md")
        path.write_text(self.body, encoding="utf-8")
        return Adr(path)

    def __exit__(self, *exc):
        self.directory.cleanup()
        return False


class TestMetadata(unittest.TestCase):
    """The header fields, which the digest renders as a table."""

    def test_bulleted_metadata_is_read(self):
        body = (
            "# ADR-0007 — Balances are derived\n\n"
            "- **Status:** accepted\n"
            "- **Date:** 2026-07-28\n"
            "- **SRS refs:** §5.7 (FR-ACC-001), MNY-001\n"
        )
        with AdrFixture("0007-balances", body) as adr:
            self.assertEqual(adr.id, "0007")
            self.assertEqual(adr.title, "Balances are derived")
            self.assertEqual(adr.status, "accepted")
            self.assertEqual(adr.date, "2026-07-28")
            self.assertEqual(adr.srs, "§5.7 (FR-ACC-001), MNY-001")

    def test_single_line_metadata_is_read(self):
        body = (
            "# ADR-0063 — SEC-003 is enforced by a lint rule\n\n"
            "**Status:** Accepted · **Date:** 2026-10-02 · **Issue:** 11.7 · **SRS:** SEC-003\n"
        )
        with AdrFixture("0063-sec", body) as adr:
            self.assertEqual(adr.status, "Accepted")
            self.assertEqual(adr.date, "2026-10-02")
            self.assertEqual(adr.srs, "SEC-003")

    def test_wrapped_srs_refs_are_joined(self):
        body = (
            "# ADR-0001 — Lint lives outside the graph\n\n"
            "- **Status:** accepted\n"
            "- **SRS refs:** §21.2 (module graph), §21.4 (MNY-001,\n"
            "  MNY-002), P-03\n\n"
            "## Context\n\nSomething long enough to be a sentence about the problem at hand.\n"
        )
        with AdrFixture("0001-lint", body) as adr:
            self.assertIn("MNY-002", adr.srs)
            self.assertNotIn("\n", adr.srs)

    def test_missing_fields_fall_back(self):
        with AdrFixture("0020-review", "# ADR-0020 — A claim keyed by month\n") as adr:
            self.assertEqual(adr.status, "accepted")
            self.assertEqual(adr.date, "—")
            self.assertEqual(adr.srs, "—")

    def test_an_html_comment_header_does_not_become_the_title(self):
        body = (
            "<!--\n  Why: the project rule.\n-->\n\n"
            "# ADR-0082 — Every screen gets a render\n"
        )
        with AdrFixture("0082-render", body) as adr:
            self.assertEqual(adr.title, "Every screen gets a render")


class TestContext(unittest.TestCase):
    """The one-sentence statement of the problem."""

    def test_first_sentence_is_taken(self):
        body = (
            "# ADR-0007 — Derived balances\n\n## Context\n\n"
            "Issue 2.5 builds the first CRUD a user has over accounts. A second sentence.\n"
        )
        with AdrFixture("0007-x", body) as adr:
            self.assertEqual(
                adr.context_line(), "Issue 2.5 builds the first CRUD a user has over accounts."
            )

    def test_a_lead_in_to_a_bullet_list_keeps_only_the_lead_in(self):
        body = (
            "# ADR-0046 — The orchestrator ranks\n\n## Context\n\n"
            "§7.2 defines the Insight Orchestrator:\n"
            "- five triggers;\n- a pipeline;\n"
        )
        with AdrFixture("0046-orch", body) as adr:
            line = adr.context_line()
            self.assertEqual(line, "§7.2 defines the Insight Orchestrator.")
            self.assertNotIn("five triggers", line)

    def test_a_code_block_is_not_the_context(self):
        body = (
            "# ADR-0009 — Splits are a child table\n\n## Context\n\n"
            "```sql\nSELECT 1;\n```\n\n"
            "FR-TXN-004 requires that the lines sum exactly to the parent amount.\n"
        )
        with AdrFixture("0009-splits", body) as adr:
            self.assertTrue(adr.context_line().startswith("FR-TXN-004"))

    def test_no_context_section_is_an_em_dash(self):
        with AdrFixture("0030-market", "# ADR-0030 — Unconfigured client\n") as adr:
            self.assertEqual(adr.context_line(), "—")


class TestClaims(unittest.TestCase):
    """The Decision section's claims, in the ADR's own words."""

    def test_numbered_bold_leads_are_claims(self):
        body = (
            "# ADR-0046 — The orchestrator ranks\n\n## Decision\n\n"
            "**1. The orchestrator ranks published results; it computes nothing.**\n\n"
            "**2. Six insight types in v1.0** and the list is fixed.\n"
        )
        with AdrFixture("0046-x", body) as adr:
            claims = [c for c, _ in adr.decisions()]
            self.assertEqual(claims[0], "The orchestrator ranks published results; it computes nothing")
            self.assertEqual(claims[1], "Six insight types in v1.0")

    def test_a_bold_lead_that_wraps_across_lines_still_matches(self):
        body = (
            "# ADR-0020 — A claim keyed by month\n\n## Decision\n\n"
            "**`budget_review` is keyed `UNIQUE(profile_id, month_start_iso_date)` — no `band`,\n"
            "no `category_id`.** One dismissal claims the whole month's card.\n"
        )
        with AdrFixture("0020-x", body) as adr:
            claims = [c for c, _ in adr.decisions()]
            self.assertEqual(len(claims), 1)
            self.assertIn("no `category_id`", claims[0])
            self.assertNotIn("\n", claims[0])

    def test_sub_headings_are_claims_and_lose_their_numbering(self):
        body = (
            "# ADR-0060 — Keys first\n\n## Decision\n\n"
            "### 1 · Destroy the keys, then delete the files — in that order\n\n"
            "Overwriting files is the folk remedy.\n\n"
            "### 2 · The deletion is verified, not assumed\n\nBody.\n"
        )
        with AdrFixture("0060-x", body) as adr:
            claims = [c for c, _ in adr.decisions()]
            self.assertEqual(claims[0], "Destroy the keys, then delete the files — in that order")
            self.assertEqual(claims[1], "The deletion is verified, not assumed")

    def test_an_emphasised_fragment_is_not_a_claim(self):
        body = (
            "# ADR-0075 — KMP is not Android-free\n\n## Decision\n\n"
            "The exposure is **₹92 billion** on the worst reading, which is why this matters.\n"
        )
        with AdrFixture("0075-x", body) as adr:
            self.assertEqual(adr.decisions(), [])

    def test_good_bad_neutral_labels_are_not_claims(self):
        body = (
            "# ADR-0007 — Derived balances\n\n## Consequences\n\n"
            "**Good.**\n\n- Something fine happens here, at length.\n\n"
            "**Bad.**\n\n- **A read now costs a subquery per account.** It is fine at this size.\n"
        )
        with AdrFixture("0007-y", body) as adr:
            label, costs = adr.costs()
            self.assertEqual(label, "What it costs")
            self.assertEqual([c for c, _ in costs], ["A read now costs a subquery per account"])

    def test_the_claim_limit_is_respected(self):
        decision = "\n\n".join("**Claim number %d of many in this decision section.**" % n
                               for n in range(10))
        body = "# ADR-0049 — Seven gates\n\n## Decision\n\n" + decision + "\n"
        with AdrFixture("0049-x", body) as adr:
            self.assertEqual(len(adr.decisions()), 6)


class TestAlternatives(unittest.TestCase):
    """What an ADR turned down, and the verdict it gave."""

    def test_the_verdict_is_captured_and_cut_at_a_sentence(self):
        body = (
            "# ADR-0007 — Derived balances\n\n## Alternatives considered\n\n"
            "**Maintain the cached column on every write.** Rejected for now: issue 2.7 owns it. "
            "A later sentence that must not appear.\n"
        )
        with AdrFixture("0007-z", body) as adr:
            claim, verdict = adr.alternatives()[0]
            self.assertEqual(claim, "Maintain the cached column on every write")
            self.assertEqual(verdict, "Rejected for now: issue 2.7 owns it")
            self.assertNotIn("later sentence", verdict)

    def test_a_version_number_does_not_truncate_the_verdict(self):
        body = (
            "# ADR-0078 — Import batches\n\n## Alternatives rejected\n\n"
            "**Real foreign keys for this one table.** Rejected: issue 1.6 set the convention.\n"
        )
        with AdrFixture("0078-x", body) as adr:
            _, verdict = adr.alternatives()[0]
            self.assertEqual(verdict, "Rejected: issue 1.6 set the convention")

    def test_an_alternatives_rejected_heading_is_found_too(self):
        body = (
            "# ADR-0069 — Household above the profile\n\n## Alternatives rejected\n\n"
            "**A `household_member` join table.** Rejected: nothing would read it.\n"
        )
        with AdrFixture("0069-x", body) as adr:
            self.assertEqual(len(adr.alternatives()), 1)


class TestConsequences(unittest.TestCase):
    """The cost, or what followed where no cost was separated out."""

    def test_plain_bullets_become_what_followed(self):
        body = (
            "# ADR-0046 — The orchestrator ranks\n\n## Consequences\n\n"
            "- The dashboard gains a card with its finding and one action.\n"
            "- rules-kb moves to 1.18.0, and eight mirrors restate it.\n"
        )
        with AdrFixture("0046-y", body) as adr:
            label, items = adr.costs()
            self.assertEqual(label, "What followed")
            self.assertEqual(len(items), 2)
            self.assertTrue(items[0][0].startswith("The dashboard gains"))

    def test_a_wrapped_bullet_is_joined(self):
        body = (
            "# ADR-0053 — The model only gets words\n\n## Consequences\n\n"
            "- A fabricated figure cannot reach the user: six deliberate mutations of the\n"
            "  engine were each caught by the guardrail.\n"
        )
        with AdrFixture("0053-x", body) as adr:
            _, items = adr.costs()
            self.assertIn("mutations of the engine", items[0][0])


class TestLinkRebasing(unittest.TestCase):
    """An ADR links its siblings relatively; the digest is read from another directory."""

    def test_a_sibling_link_is_rebased(self):
        body = (
            "# ADR-0082 — Every screen gets a render\n\n## Context\n\n"
            "[ADR-0066](0066-screenshot-coverage.md) took coverage to 26 baselines already.\n"
        )
        with AdrFixture("0082-x", body) as adr:
            self.assertIn("](../adr/0066-screenshot-coverage.md)", adr.context_line())

    def test_an_already_rebased_link_is_left_alone(self):
        self.assertEqual(
            Adr._rebase_links("see [x](../adr/0001-a.md)"), "see [x](../adr/0001-a.md)"
        )


class TestDigest(unittest.TestCase):
    """The rendered output, which is what lands in the document."""

    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        root = Path(self.directory.name)
        (root / "0000-adr-template.md").write_text("# ADR-0000 — Template\n", encoding="utf-8")
        (root / "0007-derived.md").write_text(
            "# ADR-0007 — Balances are derived\n\n- **Status:** accepted\n- **Date:** 2026-07-28\n"
            "\n## Context\n\nIssue 2.5 builds the first CRUD a user has over accounts.\n"
            "\n## Decision\n\n**Every balance the app reads is derived from its transactions.**\n",
            encoding="utf-8",
        )
        (root / "0099-later.md").write_text(
            "# ADR-0099 — Something later\n\n- **Date:** 2026-10-20\n", encoding="utf-8"
        )
        self.digest = Digest(root)

    def tearDown(self):
        self.directory.cleanup()

    def test_the_template_is_not_a_decision(self):
        self.assertEqual([a.id for a in self.digest.adrs], ["0007", "0099"])

    def test_the_index_lists_every_record_oldest_first(self):
        rows = [r for r in self.digest.index().splitlines() if r.startswith("| [ADR-")]
        self.assertEqual(len(rows), 2)
        self.assertIn("ADR-0007", rows[0])
        self.assertIn("ADR-0099", rows[1])

    def test_the_deep_digest_covers_only_the_curated_ids(self):
        deep = self.digest.deep()
        self.assertIn("#### ADR-0007", deep)
        self.assertNotIn("#### ADR-0099", deep)

    def test_the_deep_digest_renders_the_claim_as_a_bullet(self):
        self.assertIn("- Every balance the app reads is derived from its transactions.",
                      self.digest.deep())


if __name__ == "__main__":
    unittest.main(verbosity=2)
