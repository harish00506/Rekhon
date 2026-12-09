<!--
  Why:  the design folder now holds five artefacts and a reader opening this one needs to know
        what it is for, and that it is generated rather than written by hand.
  What: the case study — the argument behind the design, from the problem to the open questions.
  Result: a reader knows what it claims, how to rebuild it, and what it refuses to build without.
  Changelog: 2026-10-24 — Created.
-->

# The case study

**[`AI_Personal_CFO_case_study.html`](AI_Personal_CFO_case_study.html)** — one self-contained file,
no server, no network. Double-click it. **[The PDF](../AI_Personal_CFO_case_study.pdf)** is 31 A4
pages of the same document.

The other five documents in `../` each answer one question — what the screens look like, who goes
where, what it feels like to walk it. **None of them says why.** This one does: the problem, the
four people it is for, the rules that were set before the first screen, the audit of the shipped
app, the three proposals it produced, the one that was chosen, and the nine questions that are
still open.

Fifteen arguments, in the order they run — two of them (06 and 09) are drawn as two bands each, which is seventeen bands plus the cover:

| | Band | What it argues |
|---|---|---|
| 00 | In one sentence | What the product is, and six counted claims about it |
| 01 | The problem | Five failures, and what people's workarounds cost them |
| 02 | Who it is for | Four personas; the fourth sets the hardest constraint |
| 03 | Constraints | Six rules the build enforces, read as design constraints |
| 04 | The audit | The shipped app's map, and the six things reading it turned up |
| 05 | Three ways out | v2, v3, v4 — the ladder, and the home screen in all four versions |
| 06 | The direction | What v4 borrows from Kite, Groww and Coin, and what it refuses |
| 07 | The system | The tokens and the type scale — the application's own, unchanged |
| 08 | Architecture | Five tabs, each one a question |
| 09 | The flow | 66 routes, 43 drawn and 23 proposed — and the canvas that reads them whole |
| 10 | Journeys | Four of the ten, walked screen by screen with the tap between each pair |
| 11 | Every screen | All 34 on one plate |
| 12 | What it fixes, what it has not | The six findings answered, and the nine questions open |
| 13 | How it stays true | Why these documents cannot drift from each other |
| 14 | Where it stands | What adopting v4 would cost, and where to open the real thing |

## What it is built from

Nothing in this folder states a figure of its own. The counts come from
[`../redesign-v4/build_v4_flow.py`](../redesign-v4/build_v4_flow.py), the screens are the v4
mockups' own renders, the shipped-app pictures are committed Paparazzi baselines, the map is
[`../../screens/flow/map.svg`](../../screens/flow/map.svg) drawn from the route table, and the
canvas plate is a photograph of [`../redesign-v4/v4-canvas.html`](../redesign-v4/v4-canvas.html).

| File | What it is |
|------|------------|
| `build_case_study.py` | the composer, the checks, and the PDF |
| `case_study_content.py` | every sentence the reader sees, and the tables |
| `case_study_sections.py` | one method per band: the markup that arranges the content |
| `case_study_assets.py` | the picture encoder (PNG → WebP → `data:` URI) and the page photographer |
| `case-study-src/*.css` | the shell, the blocks, and print — inlined in that order |

**It refuses to build** if a counted claim disagrees with the repository, if a journey it walks has
a step the flow table has no route for, if a journey it names no longer exists, or if any picture
it asks for is missing. All four refusals are exercised, not assumed.

## Rebuilding

```bash
python3 docs/design/case-study/build_case_study.py          # HTML and PDF
python3 docs/design/case-study/build_case_study.py --no-pdf # HTML only
```

ImageMagick re-samples each picture to the width the layout gives it, which is the difference
between a 2 MB document and a 60 MB one; without it the originals are inlined unchanged and the
document is still correct. Headless Chrome photographs the canvas and prints the PDF; without it
the flow band omits its plate and no PDF is written.

**The three links in the closing band** point at the sibling artefacts (`../redesign-v4/…`) and are
the only things in the file that are not inlined. A copy of the HTML on its own renders completely;
those three links are the only part of it that will not resolve.
