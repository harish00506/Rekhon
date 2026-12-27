<!--
  Why:  the owner asked that every page follow the same design principles and the same way of
        presenting content as the redesigned tab screens. Writing the rules down makes "the same"
        checkable screen by screen instead of a matter of taste.
  What: the seven rules every screen in the app follows since ADR-0083, and the component for each.
  Result: a reviewer can hold any screen against this page; a new screen has a recipe.
  Changelog: 2026-11-25 — Created.
             2026-12-19 — "The Home screen": seven rules from the fourth Home review (ADR-0085).
             2026-12-27 — "At a large font": the shared pieces that keep fields, chips, buttons and
                          amounts whole at 200%.
-->

# How a Rekhon screen is built

Every screen reads top to bottom in the same order, with the same component for each job. The
components live in `core/designsystem/.../component/`; a screen never styles these things itself.

| # | Rule | Component |
|---|---|---|
| 1 | **One title block.** The screen's name in Outfit, once, at the top. An intro sentence under it is muted body text, never a second heading. | `CfoScreenHeader`, `CfoScreenIntro` |
| 2 | **The answer leads.** If the screen has one big answer — a figure, a verdict, a score — it opens the screen in the accent colour, above everything else. At most one per screen, and only for an engine's real output (P-03). A verdict against (*A stretch*, *Not now*) takes the ink card and a toned badge instead, so a no never looks like a yes. | `CfoHeroCard` (+ `CfoHeroSecondaryButton`, `CfoToneBadge`) |
| 3 | **Sections are named.** Each group of content has a heading, which TalkBack can jump between. | `CfoSectionHeader` |
| 4 | **Content sits in cards; lists are rows.** A row is icon tile · title + one muted line · value on the right. A row that opens something ends in a chevron. | `CfoCard`, `CfoListRow`, `CfoNavRow`, `CfoIconTile` |
| 5 | **State is a word in a pill; progress is a bar.** "Over", "On track", "80% used" — always the word, the colour only reinforces it (P-02). | `CfoStatusPill` + `CfoTone`, `CfoProgressBar` |
| 6 | **Actions by weight.** Ink fill for the one commit action (Save, Create). Accent for an in-context confirmation (Looks right). Outlined for the rest. | `CfoButton`, `CfoAccentButton` / `CfoTonalButton`, `CfoSecondaryButton` |
| 7 | **Fine print last.** Rule citations, "how this was worked out", disclaimers: small, muted, at the foot of their card or screen. | `bodySmall` + `onSurfaceVariant` |

Colour comes only from the theme: `primaryContainer` is the user's accent as chosen (large fills),
`primary` the readable accent (text, bars), `secondaryContainer` the pale tint, `secondary` ink.
Money is always `CfoAmountText` — Inter, tabular, masked by the privacy blur.

## At a large font

Check a new screen at 200% font, and at 320dp wide. The shared pieces already handle these:

- **A field's label goes above its box**, never wrapped over the border: `CfoLabelledField`, used by
  `CfoAmountField` and `CfoPinField`.
- **A chip's words keep clear of its edge**: `CfoChipLabel` in every chip's `label`.
- **A headline amount is set smaller before it is cut**: `CfoHeadlineAmountText`. A figure missing its
  last digits is a wrong figure.
- **Side by side becomes stacked** where two things no longer fit: `isLargeFont()`, or a `FlowRow`.
- **Text is never faded to say "not yet".** Use a word and an icon; faded text falls under 4.5:1.

## The Home screen

Home holds to the seven rules above and to seven of its own, from the fourth review of it
([ADR-0085](../adr/0085-the-home-screen-keeps-five-blocks-and-every-tab-holds-what-its-name-says.md),
fourth pass). Its blocks run: *Finish setting up* → Safe to spend → *What needs attention* →
*This month* → *Explore*.

| # | Home rule | How |
|---|---|---|
| A | **The hero is drawn only when it has a figure, and the figure carries its meaning.** With no figure there is no accent card: the checklist's *Add this month's income* is the way in. Under the figure, one line says what it means, built from the same result. | `MoneySummary`, `dashboard_sts_meaning` |
| B | **One filled button on the whole page** — *Can I afford this?*. Everything else on Home is a text button or a row. | `CfoButton` once; `TextButton`, `CfoNavRow` |
| C | **Every block has a heading.** The next-best-rupee card sits under *What needs attention* with the insights, and is drawn only once the engine has ranked something. | `NeedsYouSection` |
| D | **An insight card is a pill, a finding, an action, its working and a ⋮.** The pill names the severity in a word; the finding is in body colour, never a paragraph in red; *Later* and *Dismiss* sit in the ⋮ menu. | `CfoStatusPill`, `CfoOverflowMenu` |
| E | **Nothing is said twice.** A budget alert whose category already has an *over budget* insight is not repeated in *This month*. | `DashboardUiState.budgetAlertsNotInFeed` |
| F | **"This month" is cards, a bar and icon rows.** The budget total is drawn as a bar; each recent transaction has its category's icon. | `CfoCard`, `CfoProgressBar`, `CfoListRow` + `CfoCategoryGlyph` |
| G | **Amounts inside a sentence are whole rupees.** Headlines and sentences round half-even to the rupee; the ledger rows and the working keep the paise (P-02). | `maskedWholeAmount`, `CfoAmountText` |
