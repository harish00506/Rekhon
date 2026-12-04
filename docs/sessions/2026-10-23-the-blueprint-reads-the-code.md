<!--
  Why:  CLAUDE.md §10 — one file per working session.
  What: the as-built project blueprint — twelve linked documents written from the SRS, the 82
        ADRs and the shipped tree, with every requirement carrying what was actually built
        against it; plus the diagrams, the gap report, and the PDF pipeline that renders them.
  Result: a reader can see what the blueprint is derived from, why the requirement ids are
          doubled rather than renumbered, and the six findings that writing it turned up.
  Changelog: 2026-10-23 — Created.
-->

# 2026-10-23 — The blueprint reads the code

**Branch:** `dev` (`7dfeda3`)
**Versions:** VERSION **0.13.10 unchanged** · versionCode **unchanged** · schema **unchanged** —
**no application code changed.** Nothing in `:app`, `:core:*`, `:domain:*`, `:data:*`, `:ml:*`,
`:feature:*`, `:sync:*`, `:widget` or `:lint` was touched. The only executable code added is two
Python files under `scripts/`, with 37 tests now inside `scriptTests`.

**Asked for:** a `/software-project-blueprint` for this project, then the detailed PDF of it — from the docs *and* the current
code — using `~/windows/Desktop/clinic-management-system/` as the structural reference for the
documents and the build.

---

## 1 · Decisions this session

**The interview was replaced by the repository.** The skill is interview-first: restate the idea,
then ask in batches, and never write a requirement the user did not confirm. That procedure assumes
a product that does not exist yet. This one is at `v0.13.10` with 885 Kotlin files, so the honest
substitution is to treat the project's own authored sources as the confirmed answers — the SRS
(which `CLAUDE.md` declares binding), `README.md`, the 82 ADRs, and the tree itself — and to mark
anything I concluded rather than read as an assumption. That substitution is itself written down as
`ASM-001`, so a reader can reject it and re-mark the set rather than having to guess what "Confirmed"
meant. Twelve assumptions are recorded; five of them I was able to confirm by inspection, and the
other seven are the owner's to answer.

**Requirement ids are doubled, not renumbered.** The SRS numbers requirements `FR-TXN-004`; the
skill's scheme and its validator need `PREFIX-NNN`. Renumbering would have invalidated every commit
message, code comment and ADR that cites an SRS id — and those citations are the project's main
traceability mechanism. Adopting the SRS form wholesale would have made the validator blind: a
leading cell of `FR-TXN-004` is not a declaration under its regex, so all 95 requirements would have
read as dangling references and nothing would have been checked. So document 02 carries both: a
local `FR-001` handle in the first column, and the **SRS ID** beside it. Document 10 §0 records the
mapping, and the forward matrix is *generated from* document 02 rather than transcribed, so the two
cannot drift. Four-digit `ADR-0057` is left exactly as it is — the validator's three-digit pattern
does not match it, so there is one `ADR-0057` in this repository and no ambiguity.

**A column that says the same thing 95 times is not traceability — "as built" is.** The skill's FR
table asks for ID, requirement, actor, priority, source, UC and status. For a product that already
exists, the interesting column is none of those: it is whether the thing was actually built, and
with what limitation. So every requirement row carries an **As built** cell reading `Yes`,
`Partial — <the limitation, with its ADR>` or `No — <the gap>`. That one column is what turns a
specification into a description. It also produced the most useful number in the set: of 26 partial
requirements, **22 are decisions with an ADR behind them**, not unfinished work — and saying that
is only possible because the column distinguishes them.

**The SRS's 75 tables and the schema's 40 are not a 35-table shortfall.** I expected to write that
and could not. Walking it entity by entity, 11 of the missing tables moved into `ai/` as versioned
data rows, 7 are figures the project deliberately refuses to store (balances, amortisation rows,
health-score history — each with its own ADR arguing that a stored copy of a derivable number is a
second source of truth), 6 belong to the unbuilt backend, and the rest were renamed or folded. Two
are genuine gaps. Document 04 §14 lists all of them with which case each is, because "40 of 75" on
its own is a misleading sentence.

**The gap report is a separate document on purpose.** The blueprint describes what the system is;
it should not also be the place that argues with it. Keeping
`docs/architecture-and-gap-report.md` apart means the blueprint can be read as a specification and
the report can be as unflattering as the evidence warrants without the two tones fighting. Its §5 is
the only section in either that is criticism of this project rather than a description of it.

**The detailed PDF carries the figures and the gap report, so it is one document.** The
twelve Markdown files linked the five `.dot` sources; the PDF embedded none of them, which
made the rendered edition *less* informative than the repository. Each diagram is now a
captioned figure in the document it belongs to, and the full edition appends the
architecture and gap report as **Appendix A** — lettered rather than numbered, so a reader
can tell a companion document from a part of the blueprint. Somebody handed the file now
gets the specification and its gaps together rather than needing a second attachment. The
set is 145 pages.

**The PDF is LaTeX, not the renderer this repo already has.** `docs/screens/build_screens_pdf.py`
prints Markdown through headless Chrome, and reusing it was the obvious move. It is shaped to
`SCREENS.md` — image strips and journey rows — while this set is 143 tables, twelve of them nine
columns wide, which needs `longtable`'s page-breaking and content-sized columns. So the pipeline is
`md_to_latex.py` + `pdflatex`, adopted from an earlier project of the same author along with its 32
tests. Neither `pdflatex` nor `dot` is a build dependency and nothing in Gradle or CI runs the
build, so `P-04` is untouched. The full row is in `DECISIONS.md`.

---

## 2 · Flow changed this session

**None.** No runtime call path was added, removed or reordered, because no application code was
touched. `FLOW.md` is unchanged and correct as it stands.

The one new *build-time* path, for completeness — it runs on a developer's machine, never in a
build:

```
python3 scripts/build_blueprint_pdf.py
  → BlueprintPdfBuilder.render_diagrams()   dot -Tpng/-Tpdf over docs/project-blueprint/diagrams/*.dot
  → BlueprintPdfBuilder.assemble()          md_to_latex.convert_markdown() per document → build/*.tex
  → BlueprintPdfBuilder.compile()           pdflatex ×2 → the PDF, moved beside its Markdown source
  → BlueprintPdfBuilder.report()            pdfinfo page count, and every character it could not set
```

---

## 3 · Code changed this session

| Path | What it does now |
|---|---|
| `docs/project-blueprint/00-master-blueprint.md` | The one page: the product, the goals, the architecture in three sentences, the verdict copied from doc 11, and counts computed from the other documents rather than typed |
| `docs/project-blueprint/01-project-overview-and-scope.md` | Problem and its cost, `GOAL-001`…`GOAL-007`, `STK-001`…`STK-007`, the system context, scope in and out **with a reason each**, `CON-001`…`CON-014`, and a glossary |
| `docs/project-blueprint/02-requirements-and-acceptance-criteria.md` | 95 `FR` and 20 `NFR` with their SRS ids and as-built status, 28 `BR`, 22 `VAL`, 115 `AC` in Given/When/Then |
| `docs/project-blueprint/03-business-flows-and-use-cases.md` | 10 flows and 55 use cases, every one with an alternate, an exception **and** a failure path |
| `docs/project-blueprint/04-data-dictionary-and-database-design.md` | 40 entities and **435 columns generated from `Entities.kt`**, relationships, keys, 81 indexes each justified by a query, transactions, retention, 32 migrations, and the 35 SRS tables that do not exist |
| `docs/project-blueprint/05-application-architecture.md` | The style and why, the AI pipeline's six layers, `CMP-001`…`CMP-060` (one per Gradle module), **where each rule is enforced**, `INT-001`…`INT-011`, security, deployment, observability, reliability |
| `docs/project-blueprint/06-api-specification.md` | The client-side HTTP contract: 12 operations, the error envelope, caching, idempotency, versioning, an OpenAPI skeleton — and §8, what ships in place of each unbuilt endpoint |
| `docs/project-blueprint/07-test-strategy-and-cases.md` | Twelve test levels, the one command that runs them, 124 test cases naming the **real test classes**, and the five requirements with no test |
| `docs/project-blueprint/08-development-and-delivery-plan.md` | 7 milestones, 13 epics, 89 user stories (one per issue file), 25 open tasks each tied to the gap that opened it, the critical path, the DoD, CI, release and rollback |
| `docs/project-blueprint/09-risks-decisions-and-open-questions.md` | 15 risks with exposure and contingency, the 82-ADR index grouped rather than restated, 12 assumptions with their cost if wrong, 13 dependencies, 8 open questions — **0 blocking** |
| `docs/project-blueprint/10-traceability-matrix.md` | The ID graph forward and backward, the two id conventions and why both exist, coverage computed from the tables, SRS coverage family by family, and 19 named gaps |
| `docs/project-blueprint/11-completeness-checklist.md` | The 18 checks with evidence by id, the verdict (**READY WITH RISKS** — 13 pass, 5 partial, 0 fail), and the nine questions that gate `READY` |
| `docs/project-blueprint/diagrams/*.dot` + `.png` + `.pdf` | Five diagrams: the trust boundary, the module graph with the AI pipeline, the schema's spine, capture-to-insight, and the insight state machine. Rendered, never hand-drawn |
| `docs/project-blueprint/ai-personal-cfo-blueprint.pdf` | The whole set as one 133-page document |
| `docs/architecture-and-gap-report.md` + `.pdf` | Where the code differs from the SRS (14 recorded deviations), the 19 gaps, and **six conformance findings against this project's own rules** |
| `docs/blueprint-summary.md` + `.pdf` | The ten-minute read |
| `scripts/md_to_latex.py` | Markdown → LaTeX for this document shape. Adopted; then fixed four ways — `±`, `§` and `►` were silently rendering as `?`; `fit_to_line` is new because the old rescale pushed narrow columns under their minimum and clipped the last column of every nine-column table; a landscape table now stops short of the rotated running head it was colliding with; and an upright figure carries its caption, as a full-page one already did |
| `scripts/build_blueprint_pdf.py` | Renders the diagrams, assembles the LaTeX, runs `pdflatex` twice, moves each PDF **beside its Markdown source** (because `build/` is gitignored here), and reports the page count and anything it could not set. Three editions: the 145-page blueprint with the gap report as Appendix A, the summary, and the report on its own |
| `scripts/test_md_to_latex.py` | 37 tests, inside `scriptTests` and therefore inside `unitTests`. One of them converts all twelve real documents and asserts zero unmapped characters and balanced environments |
| `README.md` | Points at the blueprint, the summary and the gap report |
| `CLAUDE.md` | §9 "Where things live" gains `docs/project-blueprint/` |
| `DECISIONS.md` | One approach row: the blueprint's shape, and why the PDF is LaTeX rather than the Chrome renderer already here |

### What writing it found

Six things, each now recorded where it belongs rather than in this file:

1. **`FR-TXN-012` does not exist.** It appears once in SRS §4.1 as a formatting example and §5.3
   stops at `FR-TXN-010`. A governance audit in this repo predicted exactly this failure mode in
   July. Recorded as `ASM-004` rather than invented into a requirement.
2. **Three performance NFRs carry numbers that nothing measures** (`GAP-004`). The architecture is
   right and tested; the bounds are not. In a project whose thesis is verifiability this is the
   finding most out of keeping with the rest.
3. **Six SRS engine sections are specified and unbuilt** — §32, §33 beyond tax, §37, §41, §42,
   §43 — and were in neither a milestone nor a descope note. `GAP-019`.
4. **19 production files exceed the 500-line rule**, led by `Daos.kt` at 4,723 and `Entities.kt` at
   2,666, which also hold 34 and 40 types against the one-type-per-file rule. `RISK-013`,
   `TASK-021`. The archive format test makes the split a *provable* no-op, which is why it is worth
   doing rather than merely true.
5. **SRS §28's promised `docs/traceability.csv` has never existed** (`GAP-002`). Document 10 may
   simply be the answer — `OQ-008`.
6. **`market_close` is profile-scoped**, which I had written down as an exception and had to
   correct against the schema before publishing document 04. Only `household` and `audit_log` are
   not profile-scoped.

### A second pass: depth, and a renderer that was quietly clipping

The first pass produced twelve valid documents. Compared with the reference blueprint it
was structurally right and **thin in the places that carry the argument**, so a second
pass deepened five of them and fixed what the comparison exposed.

**Document 03 went from 923 to 2,699 lines.** Each of the ten flows is now a section —
trigger, actors, systems, outcome, and a step table naming the actor, the system and the
ids per step — and each of the 55 use cases carries a header table (actor, requirements,
business rules, **entities touched**, validation, pre- and postconditions, frequency),
a numbered main flow, and three path tables. The **Branches at** column anchors each
alternate to a step rather than leaving it floating beside the flow, and the failure
table's last two columns — *Recovery* and *Data left behind* — are the two questions an
app with no server has to answer for itself. 324 paths in all.

**Document 05 gained a generated decision digest.** Restating 80 ADRs by hand would have
created a second copy that drifts, so `scripts/gen_adr_digest.py` reads the ADR files and
emits, for each: the problem it opens with, the claims its Decision section makes, the
alternatives it turned down with their verdicts, and what it cost — all in the ADR's own
words — plus an index of all 80. Regenerate it and the digest moves with the records.
383 → 1,377 lines, with 26 tests over the extraction.

**Document 06 became buildable from.** Every operation now has its request table,
response body, field semantics, status codes and the client's behaviour on failure; a
new §7 lists the operation-specific error cases; and §8 is a complete OpenAPI document —
twelve paths, sixteen schemas, no dangling `$ref`. That **closed `GAP-018`**, the only
one of the nineteen gaps this blueprint could close by itself, because it was a gap in
the documentation rather than in the code.

**Documents 04, 07, 08 and 09 gained the sections they were missing:** the eight table
families and the invariant each holds (a checked partition of all forty entities), the
test inventory by module with the gate history beside it, schema migration and backfill,
the eight tasks that contain a decision rather than work, how the risk register sorts,
and what would reopen each decision.

### What the second pass found

**Two published counts were wrong, and both were checkable.** The repository said "82
ADRs" in five places — read off the highest id rather than counted; 0031 and 0032 were
never written and nothing references them, so there are **80**. And "29 drift tests" was
the figure ADR-0061 recorded on 2026-10-01; there are now **36 classes and 252 cases**.
The first is an arithmetic slip, the second is decay — a count copied from a dated record
into a document that claims to describe the system as built. Both are corrected, both are
in the gap report as §5.7, and `gen_adr_digest.py` now generates the decision counts so
that one cannot recur.

**The PDF renderer was clipping content, and nobody had looked.** Comparing the rendered
output against the reference showed a five-column table whose bold headers printed on top
of each other. Counting overfull boxes in the LaTeX log found **2,140 of them, 1,068
inside tables**, the worst 114pt — a 227-page document quietly losing text at the right
edge of its cells. Four causes, each fixed and tested:

1. **The budget ignored the gutters.** `p{}` widths are *text* widths; LaTeX adds
   `\tabcolsep` on both sides of every column and the `@{}` ends remove only the outer
   two, so each internal boundary costs 6pt the budget never subtracted. The predicted
   overflow matched the measured one almost exactly, which is how the cause was confirmed
   rather than guessed.
2. **The per-character width was guessed, and was ~1.5x too small.** It is now derived
   from the font: Latin Modern averages about 0.55em per character, and the size command
   sets the point size. Bold, typewriter and ALL-CAPS each get a measured allowance,
   because a column holding nothing but `PARTIAL` is sized entirely by capitals.
3. **Size and orientation were a lookup, not an escalation.** A table now steps down the
   size ladder while its columns do not fit, and only rotates when it will not fit upright
   at the smallest size.
4. **Long identifiers could not wrap.** `:domain:engines:classification` is one word to
   TeX. Cells are now marked with zero-width spaces at separators and camelCase seams,
   which `escape` turns into break opportunities — and the link renderer strips them from
   targets, so a URL never carries one.

**Result: 2,140 overfull boxes to 0**, across 234 pages. The measurement is the point:
"it looks fine" had been true of a document that was losing text on over a thousand lines.

### Gates run

| Gate | Result |
|---|---|
| `python3 -I ~/.claude/skills/software-project-blueprint/scripts/validate_blueprint.py docs/project-blueprint/` | **PASS** — 12 documents, 0 errors, 0 warnings, 0 info |
| `python3 -I -m unittest discover -s scripts -p "test_*.py"` | **OK** — 143 tests (105 from the first pass, 38 new) |
| `python3 -I scripts/build_blueprint_pdf.py` | 234-page blueprint (12 parts, Appendix A, 5 figures), 3-page summary, 6-page gap report; **no unmapped characters** |
| `pdflatex` overfull-box count | **0**, down from 2,140 (1,068 of them inside tables) |
| Blueprint counts re-derived from the documents | All 24 families match `00 §10` |

Not run, because no application code changed: `./gradlew unitTests`, `lintDebug`,
`verifyPaparazziDebug`, `restoreDrill`. SonarQube was not run — `scripts/*.py` is outside its
Kotlin analysis in this configuration, and nothing Kotlin was touched.
