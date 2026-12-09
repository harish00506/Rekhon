<!--
  Why:  a folder of mockups with no note becomes a folder nobody dares touch. This says what these
        files are, what they are not, and how to change one.
  What: the redesign pass that extends design-language v2 from six screens to twenty-five.
  Result: a reader knows the PDF is a proposal, where its pictures come from, and how to redraw one.
  Changelog: 2026-10-17 — Created.
-->

# Redesign pass — v2 across every screen

**[`../AI_Personal_CFO_redesign.pdf`](../AI_Personal_CFO_redesign.pdf)** — 34 pages: the diagnosis, a
coverage matrix, the foundations, and 25 before/after pairs with the reason for every decision.

**Coverage: all 25 shipped screens.** No screen was skipped as too small or too rare. The same 25 are
answered again from a different premise in
[`../AI_Personal_CFO_v3.pdf`](../AI_Personal_CFO_v3.pdf) — read them together.

**This is a proposal, not a change.** No application code was touched to produce it: nothing in
`:feature:*`, `:core:*`, `:app` or the build. Every screen is a mockup, and every figure in it is demo
data.

| File | What it is |
|------|------------|
| `redesign.html` | the document — print it to the PDF with the command below |
| `v2-screens.css` | the v2 token table and components, copied from [`../design-language-v2.html`](../design-language-v2.html), plus the seven components this pass had to add (each with the reason, in the file) |
| `mockups/*.html` | one file per screen, editable; the six v2 already designed are extracted from the spec page so they cannot drift from it |
| `shots/*.png` | each mockup rendered at 2× |

## Where the pictures come from

- **"Today"** in each pair is a committed Paparazzi baseline — the same file
  [`../../screens/SCREENS.md`](../../screens/SCREENS.md) embeds, so the before image cannot be a
  flattering old screenshot.
- **"Proposed"** is `mockups/<screen>.html` rendered by Chrome at 360×760, 2×.

## Rebuilding

```bash
# redraw one screen: edit mockups/<screen>.html, then
google-chrome --headless=new --screenshot=shots/<screen>.png \
  --window-size=360,760 --force-device-scale-factor=2 --hide-scrollbars mockups/<screen>.html

# reprint the document
google-chrome --headless=new --no-pdf-header-footer \
  --print-to-pdf=../AI_Personal_CFO_redesign.pdf redesign.html
```

## If any of this is adopted

The document's last section lists what it would cost and what needs an ADR. Two decisions do: the
five-tab navigation shell (it changes a runtime call path, so `FLOW.md` moves with it), and moving
provenance out of the content column into a one-tap disclosure (P-02 is a golden rule, and "one tap" is
a reading of it that should be written down rather than assumed).

Changing a token here means changing it in `Color.kt` / `Type.kt` / `CfoDimens.kt` and in the spec page
too — see [`.claude/skills/screen-design/SKILL.md`](../../../.claude/skills/screen-design/SKILL.md).
