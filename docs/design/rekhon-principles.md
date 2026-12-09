<!--
  Why:  the owner asked that every page follow the same design principles and the same way of
        presenting content as the redesigned tab screens. Writing the rules down makes "the same"
        checkable screen by screen instead of a matter of taste.
  What: the seven rules every screen in the app follows since ADR-0083, and the component for each.
  Result: a reviewer can hold any screen against this page; a new screen has a recipe.
  Changelog: 2026-11-25 — Created.
-->

# How a Rekhon screen is built

Every screen reads top to bottom in the same order, with the same component for each job. The
components live in `core/designsystem/.../component/`; a screen never styles these things itself.

| # | Rule | Component |
|---|---|---|
| 1 | **One title block.** The screen's name in Outfit, once, at the top. An intro sentence under it is muted body text, never a second heading. | `CfoScreenHeader`, `CfoScreenIntro` |
| 2 | **The answer leads.** If the screen has one big answer — a figure, a verdict, a score — it opens the screen in the accent colour, above everything else. At most one per screen, and only for an engine's real output (P-03). | `CfoHeroCard` (+ `CfoHeroSecondaryButton`) |
| 3 | **Sections are named.** Each group of content has a heading, which TalkBack can jump between. | `CfoSectionHeader` |
| 4 | **Content sits in cards; lists are rows.** A row is icon tile · title + one muted line · value on the right. A row that opens something ends in a chevron. | `CfoCard`, `CfoListRow`, `CfoNavRow`, `CfoIconTile` |
| 5 | **State is a word in a pill; progress is a bar.** "Over", "On track", "80% used" — always the word, the colour only reinforces it (P-02). | `CfoStatusPill` + `CfoTone`, `CfoProgressBar` |
| 6 | **Actions by weight.** Ink fill for the one commit action (Save, Create). Accent for an in-context confirmation (Looks right). Outlined for the rest. | `CfoButton`, `CfoAccentButton` / `CfoTonalButton`, `CfoSecondaryButton` |
| 7 | **Fine print last.** Rule citations, "how this was worked out", disclaimers: small, muted, at the foot of their card or screen. | `bodySmall` + `onSurfaceVariant` |

Colour comes only from the theme: `primaryContainer` is the user's accent as chosen (large fills),
`primary` the readable accent (text, bars), `secondaryContainer` the pale tint, `secondary` ink.
Money is always `CfoAmountText` — Inter, tabular, masked by the privacy blur.
