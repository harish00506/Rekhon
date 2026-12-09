<!--
  Why:  a fifth proposal now sits beside v2–v4, and a reader needs to know what it claims and how it is built.
  What: the v5 pass — the jars, designed so a five-year-old can use the app.
  Result: a reader knows the premise, the files, and how to rebuild and re-check it.
  Changelog: 2026-10-31 — Created as a text edit of v4; rewritten the same day as a new design.
-->

# v5 — the jars

**[`../AI_Personal_CFO_v5.pdf`](../AI_Personal_CFO_v5.pdf)**: 48 pages. It covers the bar, the idea, five
premises compared, coverage, each shipped screen beside v1–v4, each screen v3 and v4 added beside its
v5 answer, the measured child test, and the risks. **40 screens**: all 25 the app ships, the 13 that v3
and v4 added (v3's *capture* is the same job as Add), the *How do we know?* sheet and Today in dark.

**The premise: a five-year-old can use it.** One question per screen, as the title. One big answer. One
filled button. A shape and a word with every colour. No finance words on the first layer; they sit one
tap down under *How do we know?* (P-02). Money is drawn as four jars (Spend, Bills, Safety, Dreams), and
§36's order of operations is the jars filling left to right.

**Same engines, same figures, same colour tokens as v2–v4.** Every number is v3 or v4 fixture data. Six
places where those fixtures contradict each other are settled: one value where the screens can share it,
and the conflicting figure left out where they cannot (`v5_screens_c.py` and the session record list them).

## Files

| File | What it is |
|------|------------|
| `NOTES.md` | the inventory, the idea and the eight rules, written before any markup |
| `v5_screens_a.py` · `v5_screens_b.py` | the 25 shipped screens and the two v5-only ones, as data: question, body, change, reason |
| `v5_screens_c.py` | the 13 screens v3 and v4 added, each naming the render it answers (`origin`) |
| `v5_parts.py` · `v5-screens.css` | the components and tokens every screen is built from |
| `check_v5.py` | **the child test**: title length, no finance words, reading grade (unslop's meter), text ≥14px, taps ≥44px, contrast ≥4.5:1, one filled button, nothing cut off, the largest text is the answer |
| `render_v5.mjs` | renders and measures every mockup in headless Chrome, using taste-skill's own driver |
| `v5_doc.py` · `v5-doc.css` | the document; it takes v1–v4's pictures from the paths v4.html already uses |
| `build_v5.py` | runs it all: mockups → renders → child test → document → PDF |
| `test_v5.py` | tests for every builder and every child-test rule |
| `taste-direction.json` | the style taste-skill dealt (`pastel-consumer`, seed 1496088283) |
| `fonts/` | Roboto (Apache 2.0), bundled so renders do not depend on the machine |
| `mockups/` · `shots/` | 40 generated screens and their 2× renders; do not hand-edit, rebuild |

## Rebuilding and re-checking

```bash
python3 build_v5.py                       # exit 0 only if every child-test rule passes
python3 -m unittest discover .            # the builders' own tests
node ~/.claude/skills/design-taste-frontend/scripts/lint.mjs --app mockups v5-screens.css
node ~/.claude/skills/design-taste-frontend/scripts/inspect.mjs mockups/<screen>.html --app --widths 390
```

Last run (2026-10-31): child test 0 FAIL / 0 WARN on 40 screens (reading grade mean 0.8, highest 3.5);
taste-skill lint 0/0; inspector 0 FAIL / 0 WARN on all 40; unslop 0 phrase hits on the document; 28 tests pass.

**Shareable web edition:** https://claude.ai/artifact/YQVUVN5q6Gak6j2qnmU5YT (private until shared from its Share menu).
None of this shows that a real child understood a screen. That test is still owed (see the risks page).
