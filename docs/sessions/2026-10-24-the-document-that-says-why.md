---
title: The document that says why
date: 2026-10-24
scope: docs/design/case-study — a generated UX case study for the v4 proposal
---

# The document that says why

**What was asked:** a case study of this project, in the form of the long-scroll UX case studies
published on Behance — the reference given was *Nivas App*.

**What exists now:** `docs/design/case-study/AI_Personal_CFO_case_study.html`, one self-contained
2.2 MB file, and `docs/design/AI_Personal_CFO_case_study.pdf`, 31 A4 pages of the same document.

---

## 1 · Decisions this session

### 1.1 A sixth design document, because the five that exist answer *what* and never *why*

The design folder already held five artefacts, and each answers one question well: the v4 PDF shows
the screens, the flow document lists the 66 routes, the prototype walks them, the canvas shows all
of them at once, and `SCREENS.md` shows what ships today. **None of them says why.** A reader who
has never seen the project cannot get from any of them to the reason the home screen leads with a
KPI block rather than a list of links — and the reason does exist, spread across the SRS, 81
decision records and sixty-odd session files.

That is the gap a case study fills, and it is the genre the request named: a long scroll that
argues from the problem to the result, with the evidence inline.

**The order of the argument is the design decision.** Fifteen arguments, drawn as seventeen bands:

| | | |
|---|---|---|
| 00 | In one sentence | what the product is, and six counted claims |
| 01 | The problem | five failures; what the workarounds cost |
| 02 | Who it is for | four personas — the fourth sets the hardest constraint |
| 03 | Constraints | six build-enforced rules, read as design constraints |
| 04 | The audit | the shipped app's map, and the six things reading it turned up |
| 05 | Three ways out | v2, v3, v4 — the ladder, and the home screen in all four |
| 06 | The direction | what v4 borrows from Kite, Groww and Coin; what it refuses |
| 07 | The system | the tokens and the type scale — unchanged from the app |
| 08 | Architecture | five tabs, each one a question |
| 09 | The flow | 66 routes, 43 drawn, 23 proposed — and the canvas |
| 10 | Journeys | four of the ten, walked with the tap between each pair |
| 11 | Every screen | all 34 on one plate |
| 12 | What it fixes, what it has not | six findings answered, nine questions open |
| 13 | How it stays true | why these documents cannot drift |
| 14 | Where it stands | what adopting v4 would cost |

Bands 12 and 13 are the ones that make it a case study rather than a pitch. Publishing the nine
open questions, and then explaining the mechanism that keeps the artefacts honest, is the part a
reader can argue with.

### 1.2 It states no figure of its own

Everything countable is read at build time: the screen and route counts from
`build_v4_flow.SCREENS`/`EDGES`, the journeys and their prose from `JOURNEYS`, the open questions
from `GAPS`, the six answered findings from `FIXES`, and the committed-render count from the
baseline directories. The tap label on every journey arrow is looked up in the edge table by
resolving the two screen keys — so a label cannot contradict the route it sits on.

The one thing the document contributes is prose, and the prose lives in `case_study_content.py`
where a wording change is a one-line diff.

**`check()` refuses the build** on four conditions, and all four were exercised rather than
assumed:

| Condition | What the refusal printed |
|---|---|
| A stat disagrees with the repository | `STATS says 64 routes …, the repository has 66` |
| A walked journey no longer exists | `journey 'Record what you spent' is walked here but no longer exists in the flow` |
| A journey step has no route in the edge table | (same check, per pair) |
| A picture is missing | 37 lines, one per absent file |

### 1.3 Self-contained, at a size that opens

Precedent from the canvas: a design document that references `../redesign-v4/shots/home.png` is not
a document, it is a view of a working tree. So every picture is inlined.

Inlining the 38 renders unchanged would have produced a ~60 MB file. `ImageBank` re-samples each
picture to **twice the width the layout actually gives it** and encodes WebP, keyed by (path,
width) so the same screen used as a 150 px tile and a 266 px hero is encoded once per size. Result:
**2.2 MB, 62 encoded pictures**. Without ImageMagick it falls back to the original PNGs — bigger,
still correct.

The three links in the closing band (`../redesign-v4/v4-canvas.html` and two others) are the only
things not inlined, and that is deliberate: they are "open the real thing" links.

### 1.4 Print is its own stylesheet, because a `@media print` block inside the shell was losing

The first PDF printed the gallery at four columns although the print rule said five, and the
cover's five facts at two columns although the print rule said five. Both rules were being
outranked: `@media print` lived in `case-study.css`, which is inlined **before**
`case-study-blocks.css`, so any equal-specificity rule in the block layer won.

Two fixes, and both were needed:

1. The responsive rules were scoped `@media screen and (max-width: …)`. Chrome's print viewport is
   about 794 px, so **the mobile breakpoints were matching in print** — which is why a three-up grid
   printed as two-up.
2. The print block was moved into `case-study-print.css`, inlined **last**. A stylesheet only wins
   by coming last.

### 1.5 A dark band may not be taller than a printed page

A `.band.night` that splits across a page break loses its background on the second fragment: dark
text on white, at the low contrast the dark palette was chosen for. `break-inside: avoid` does not
help, because Chrome breaks anyway when the content cannot fit.

So the two long dark bands were split in the markup into two bands each — *The direction* and its
five rules, *The flow* and the canvas plate. This is better on screen too: the canvas deserves its
own band rather than a footnote under the counts.

---

## 2 · Flow changed this session

**None.** Nothing in this session touched application code, the navigation graph, or any runtime
call path. The case study is a document built from documents; `FLOW.md` describes how execution
travels through the app, and no execution changed.

---

## 3 · Code changed this session

| Path | What it does now |
|------|------------------|
| `docs/design/case-study/build_case_study.py` | **New.** The composer: inlines the three stylesheets, assembles seventeen bands, photographs the canvas, checks its own claims against the repository, writes the HTML and prints the PDF. Refuses rather than writing a wrong document |
| `docs/design/case-study/case_study_content.py` | **New.** Every sentence the reader sees, plus the tables: the cover's facts, the counted claims, five failures, four personas, six rules, the ladder, what v4 borrows and refuses, the tokens, the type scale, and the closing |
| `docs/design/case-study/case_study_sections.py` | **New.** One method per band. Owns the device frame, the tap-label index built from `EDGES`, and the two four-up comparisons |
| `docs/design/case-study/case_study_assets.py` | **New.** `ImageBank` — re-sample, WebP, base64, cached by (path, width) — and `PageShot`, which photographs another HTML page with headless Chrome |
| `docs/design/case-study/case-study-src/case-study.css` | **New.** The shell: tokens, the band system, typography, the cover, the stat strip, the reading rail |
| `docs/design/case-study/case-study-src/case-study-blocks.css` | **New.** The components: device frames, persona cards, journey strips, swatches, the gallery, the quad, the open-question list |
| `docs/design/case-study/case-study-src/case-study-print.css` | **New.** A4: a band to a page, a cover that fills the first one, and the blocks whose screen proportions do not fit a 180 mm measure |
| `docs/design/case-study/AI_Personal_CFO_case_study.html` | **New, generated.** 2.2 MB, 17 bands, 63 `<img>` elements from 62 encoded pictures, 0 external references |
| `docs/design/AI_Personal_CFO_case_study.pdf` | **New, generated.** 31 A4 pages |
| `docs/design/case-study/README.md` | **New.** What it is, what it is built from, how to rebuild it, what it refuses |
| `docs/design/case-study/.gitignore` | **New.** `.build/` — the canvas photograph, regenerated every build |
| `docs/design/README.md` | The case study is now the first row and the recommended way in |
| `docs/design/redesign-v4/README.md` | A pointer to the case study, which is built from this folder |
| `DECISIONS.md` | One approach row (no ADR): the case study, what it is generated from, and what it refuses to build without |

---

## 4 · What was verified, and how

Every claim below was checked by driving the page in headless Chrome and reading the DOM, never by
reading the markup.

- **Self-contained.** A copy of the HTML alone in an empty directory renders completely: 17 bands,
  63 images, **0 broken**, 34 gallery tiles, 4 journey strips, 9 open questions, 4 personas, the map
  SVG and the canvas plate both present, `--canvas` and `--night` resolving, Lato resolving, **0
  console errors**, no horizontal overflow.
- **No external references.** 0 `<link>`, 0 `<script src>`, 0 non-`data:` `<img src>`, 0 `@import`.
  The only `url()` values are `#tip`/`#tipGrey`, internal SVG markers; the only `http://` is the SVG
  namespace.
- **Layout.** Persona cards equal height with their quote blocks aligned to the same offset; journey
  arrows aligned to one height whatever the label costs; all nine swatches on one row; the audit's
  device frame 320 px, not its intrinsic 640.
- **The refusals.** Four conditions, four refusals, nothing written. See §1.2.
- **The PDF.** 31 A4 pages, read page by page. The cover fills page 1 with the hero along the foot;
  no dark band splits.

### One thing corrected along the way

The audit band's first draft captioned the shipped dashboard **"twelve equally weighted links in one
stack"**. Opening the baseline showed that is not what the picture contains: eleven of the twelve
are below the fold, and only *See the full order* is visible. The caption now says so — which is a
better finding than the one it replaced, because *the links being below the fold* is part of what
makes the shelf unreadable.

---

## 5 · Not done

- **Nothing is committed.** No branch, no commit, no push.
- **SonarQube was not run.** No Kotlin changed; it is a pre-commit gate and nothing is being
  committed. It must run before any commit that includes this work.
- The document argues for v4. **Adopting v4 still needs an ADR** for the navigation change, and
  re-recorded baselines in light, dark and 200% font — which the closing band says.
