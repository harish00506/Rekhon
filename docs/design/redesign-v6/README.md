<!--
  Why:  a sixth proposal now sits beside v2–v5, and a reader needs to know what it answers and how it is built.
  What: the v6 pass — research-led, five tabs, charts where the shape is the answer, every screen explained.
  Result: a reader knows the premise, the files, and how to rebuild and re-check it.
  Changelog: 2026-10-31 — Created.
-->

# v6 — the phone in one hand

**[`../AI_Personal_CFO_v6.pdf`](../AI_Personal_CFO_v6.pdf)**: 55 pages, one per screen after the front matter.

**[`../AI_Personal_CFO_v6.html`](../AI_Personal_CFO_v6.html)**: the same document as one self-contained file. Pictures and fonts are embedded, so it opens offline with nothing beside it, on a phone or a desktop, in light or dark.

v6 answers the feedback on v2–v5 point by point (the document's second page):

| Asked | Where v6 answers it |
|---|---|
| Search similar apps: graphs, font size, type, colour | `RESEARCH.md`, and the research page; every claim links to its source |
| A bottom bar of 3 or 5 tabs | **Today · Money · ＋ · Plan · Me**; the tab-bar page draws v1–v6 and argues why five beat three |
| Show how each screen changed, why, and how it is better | six labelled parts on every screen page; `check_v6.py` fails a screen that leaves one empty |
| Say when and how people end up on a page | every screen lists real moments and the way in; alerts and the widget open the screen they name |
| Graphs in the right places | 14 of 39 screens carry a chart, from a written rule and six patterns the researched apps share; the rest say why not |
| Unslop it, for phone users | unslop on all copy and the document; every screen measured at 360px and 390px |
| No purple, no gradients (said mid-build) | the chart palette's purple was replaced by blue, and the build fails on either |

**Same engines, same figures, same teal and status colours as v2–v5.** What is new: the five-tab
structure, the arrival line, a validated chart palette (v5's jar colours fail a colour-blind check;
`palette-check.txt`), and the five-size type scale in `NOTES.md`.

## Files

| File | What it is |
|------|------------|
| `RESEARCH.md` | what comparable apps do, with links; what v6 takes and refuses |
| `NOTES.md` | the bar, why five tabs, the type scale, the colours, the chart rule, written before markup |
| `v6_screen.py` | the `Screen` record: question, body, and the six explanations (`arrive`, `before`, `change`, `why`, `better`, `chart_why`) |
| `v6_screens_a.py` · `_b.py` · `_c.py` | the 25 shipped screens, the two v6 sheets, and the 13 v3/v4 added |
| `v6_parts.py` · `v6_charts.py` · `v6-screens.css` | components, the seven chart forms, and the tokens |
| `check_v6.py` | the checks: story, words (incl. unslop), render at two widths, no gradient or purple |
| `check_v6_doc.py` | unslop on the document itself: banned phrases everywhere, structure page by page |
| `render_v6.mjs` | renders and measures every mockup at 360×760 and 390×844 with taste-skill's driver |
| `v6_doc_front.py` · `v6_doc.py` · `v6-doc.css` | the document |
| `build_v6.py` | runs it all: mockups → renders → checks → document → PDF |
| `test_v6.py` | 39 tests; each check rule has a case that must fail and one that must pass |
| `build_v6_single.py` · `v6-single.css` · `test_v6_single.py` | the one-file HTML edition, written by `build_v6.py` after the PDF; refuses to write if anything local is left unembedded |
| `palette-check.txt` | the dataviz validator's output for v5's colours and v6's, light and dark |
| `mockups/` · `shots/` · `shots/390/` | 40 generated screens and their renders; rebuild, do not hand-edit |

## Rebuilding and re-checking

```bash
python3 build_v6.py                        # exit 0 only if every check passes
python3 -m unittest discover .             # the builders' and checks' own tests
node ~/.claude/skills/design-taste-frontend/scripts/lint.mjs --app mockups v6-screens.css
node ~/.claude/skills/design-taste-frontend/scripts/inspect.mjs mockups/<screen>.html --app --widths 360,390
```

Last run (2026-11-01): `check_v6.py` 0 FAIL / 0 WARN on 40 screens at both widths (reading grade mean 1.3,
highest 3.9); `check_v6_doc.py` 0 findings (unslop's banned-phrase scan over the whole document, and its structure scan
on each of the 47 pages with running prose); 39 tests pass; taste-skill lint 0/0; taste-skill inspector 0 FAIL / 0 WARN
on all 40 at 360px and 390px. The structure scan runs page by page because its opener measure falls with length alone:
the GPL licence, written by people, drops below the 0.55 floor at 179 sentences.

**Shareable web edition:** https://claude.ai/artifact/X5VPVdPkk92i2VjcVKa1aL (private until shared from its Share menu).

**What none of this shows:** that a person in a hurry reads the pace line on Today faster than a
sentence. The risks page names the five-person test that would settle it.
