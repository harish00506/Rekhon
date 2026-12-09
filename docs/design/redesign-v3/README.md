<!--
  Why:  v2 and v3 are alternatives, not versions — a reader who finds one folder needs to know the
        other exists and what the disagreement is about.
  What: the v3 pass — the forward-ledger ideology, in v2's palette.
  Result: a reader knows what v3 claims, what it costs, and how to redraw a screen.
  Changelog: 2026-10-17 — Created.
-->

# v3 — the forward ledger

**[`../AI_Personal_CFO_v3.pdf`](../AI_Personal_CFO_v3.pdf)** — 45 pages: the premise, five principles,
a coverage matrix, the v1→v2→v3 ladder, three head-to-head comparisons against v2, **31 screens**, and
the risks v3 takes.

**Every screen is shown against both lower versions** — v1 (the shipped render), v2 and v3 side by
side, with a delta line for *v3 vs v1* and *v3 vs v2*. The six screens v3 invents say plainly that they
have no counterpart.

**Coverage: all 25 shipped screens, plus six that exist only in v3** — the two kinds of item, the
snooze sheet, Settled, the 90-day queue and the empty state. Verified mechanically: every row of the
matrix has a mockup and a render in both designs.

**The disagreement in one line.** v2 organises the app by subject and leads with a figure — *how am I
doing?* v3 organises it by time and obligation and leads with a decision — *what needs me, and by when?*

**Colours are identical to v2, deliberately.** `v3-screens.css` copies the token block from
[`../redesign/v2-screens.css`](../redesign/v2-screens.css) byte for byte, and no rule below it contains a
literal colour — only `var(--…)`. Checked mechanically: 14 shared colour tokens, zero differing values,
zero new ones. If these two designs are tested against each other, the variable under test is structure.

| File | What it is |
|------|------------|
| `v3.html` | the document — print it to the PDF with the command below |
| `v3-screens.css` | v2's tokens verbatim, then v3's own structure: the time rail, items, trails, tables, two-surface navigation |
| `mockups/*.html` | one file per screen, editable |
| `shots/*.png` | each mockup rendered at 2× (plus `now-dark.png`) |

## What v3 needs that v2 does not

The **Settled** screen — the record of what the app advised and what the user did — has no store behind
it today. `audit_log` holds security events, not decisions. That is a new table, a migration and a
retention decision, so it needs an **ADR** before anyone builds it. It is also the principle that makes
v3 more than a tidy to-do list, so dropping it changes what v3 is.

## Rebuilding

```bash
google-chrome --headless=new --screenshot=shots/<screen>.png \
  --window-size=360,760 --force-device-scale-factor=2 --hide-scrollbars mockups/<screen>.html

google-chrome --headless=new --no-pdf-header-footer \
  --print-to-pdf=../AI_Personal_CFO_v3.pdf v3.html
```

## Reading the two together

The PDF's closing section names the honest hybrid — v2's five tabs with *Now* as the first one — and
says why choosing it deliberately beats drifting into it. Neither document changes a colour, a token, a
string or a line of application code.
