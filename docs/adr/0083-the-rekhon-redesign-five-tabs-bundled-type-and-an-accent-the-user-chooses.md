<!--
  Why:  CLAUDE.md §5 — any decision or deviation from the SRS needs an ADR; this one changes the
        navigation, the type, the colour system and adds a user setting.
  What: ADR-0083 — the app adopts the UXPilot "Rekhon" design: slate neutrals, Outfit + Inter
        bundled, a five-tab bottom bar, and an accent colour the user can set with a hex code.
  Result: a reader can see what was taken from the design, what was refused and why, and how a
          colour nobody has seen stays readable.
  Changelog: 2026-11-25 — Created.
-->

# ADR-0083 — The Rekhon redesign: five tabs, bundled type, and an accent the user chooses

**Status:** Accepted · **Date:** 2026-11-25 · **Extends:** [ADR-0082](0082-every-screen-gets-a-render-and-the-app-module-needed-its-own-jvm.md) · **SRS:** §24, §21.6, FR-TXN-002 · **Rules:** P-01, P-02, P-03, P-04, ACC-* · **Issue:** — enhancement, no issue file

## Context

The owner produced a 40-screen design in UXPilot ("Rekhon", mint `#2DD4BF` on a slate scale,
Outfit headings, Inter body, 24–32px rounded cards, a five-part bottom bar) and asked for two
things: **the app updated to that design on every screen**, and **a way to change the app's colour
with a hex code**.

The design was read from the shared UXPilot page as HTML (each screen's `srcdoc`), not from
screenshots, so every token below is the design's own value, not an estimate.

Two facts shaped what could be taken:

1. **25 of the 40 screens match a screen the app has.** The other 15 (Reports, Watchlist, Search /
   Alerts, Camera scanner, Investment performance, Savings opportunity, Tax vehicles, About,
   biometric and self-destruct security settings…) have no engine behind them, and several show
   invented figures ("Netflix unused 30 days", "Daily P&L"). P-03 forbids shipping a figure no
   engine produced, so those screens were **not** built — the owner chose "restyle what exists".
2. **The design's mint is 1.86:1 against white.** Used as text or a progress fill it fails WCAG AA
   badly, and a user-chosen colour can be anything at all. "Refuse colours that fail contrast"
   would refuse the design's own default.

## Decision

### 1 · Tokens: slate neutrals, mint default, ink buttons

`RekhonPalette` holds the neutrals as plain values (page `#F8FAFC`, white cards, ink `#0F172A`,
secondary text `#475569` — the design's own AA override of `#64748B`). The design's two button
colours map onto Material roles: **ink** (`secondary`) for every save/commit action, **accent**
(`primaryContainer`) for in-context confirmations. Radii follow the design (12/16/24/32dp). Dark
mode, which the design did not draw, inverts the slate scale.

`positive` / `negative` / `warning` are **unchanged and not customisable**: a user with a red accent
must still tell a loss from their theme (P-02).

### 2 · Type: Outfit and Inter, bundled — never downloaded

Both fonts ship as resources in `:core:designsystem` (SIL OFL 1.1, five static weights, ~1.07 MB).
Downloadable fonts were refused: that is a network request on the first frame, and the first frame
is the lock screen (P-01, P-04). **Amounts are always Inter**: Outfit has no ₹ glyph (checked
against its cmap), so an Outfit amount would draw its rupee sign in a fallback font. Inter has ₹ and
tabular figures.

### 3 · Navigation: five tabs, and the add button keeps FR-TXN-002

Home · Money · Plan · Reports · You map onto **existing** destinations — Dashboard, Accounts,
Budgets, Categories, Settings. No feature moved, no route was added. The bar shows on the five
roots only; detail screens keep their back arrow and the global FAB.

The design's centre "+" opens a quick-actions sheet. FR-TXN-002 says add-transaction **MUST be one
tap away**, so: **tap = Add transaction**, **long-press = the sheet** (scan receipt, new account,
set a goal, ask the assistant). Because a long-press is invisible by ear, the sheet is also a named
TalkBack custom action. `CfoBottomBarTest` asserts all three.

### 4 · The accent: any hex the user types, made readable rather than refused

`HexColor.parse` accepts `#RRGGBB`, `RRGGBB`, CSS shorthand, any case, stray spaces; it refuses
anything else with a reason (`EMPTY`, `BAD_LENGTH`, `BAD_CHARACTER`) the settings card states in
words. Alpha is refused: a translucent accent would take its contrast from whatever is behind it.

`AccentPalette.derive` then turns the colour into four roles:

| Role | What it is | Guarantee |
|---|---|---|
| `fill` | exactly what the user chose | — used only as a large surface |
| `onFill` | ink, white, or (rarely) black | ≥ 4.5:1 on the fill |
| `readable` | the accent mixed towards ink (light) / white (dark) until it reads | ≥ 4.5:1 on every page surface and on `soft` |
| `soft` | 12% accent over the page | the tint behind chips and tonal buttons |

`AccentPaletteTest` sweeps **4,913 colours** (the RGB cube at step 16) through both themes and
asserts every pair. The sweep found a real bug on its first run: ink is a touch lighter than black,
so for mid blues like `#0070FF` neither ink (4.41:1) nor white reaches 4.5. `textOn` now falls back
to pure black, which with white is guaranteed ≥ 4.58:1 by the WCAG formula.

The colour is stored as `accent_hex` (proto field 19, `""` = mint). Choosing mint stores *nothing*,
so a future change to the default reaches everyone who never picked a colour. `AppThemeViewModel`
reads it — and the light/dark choice, which **was never applied before this ADR** — from settings
alone, above the lock, so the lock screen is drawn in the user's colours without opening the
encrypted database.

### 5 · What every screen got

Every screen takes the new tokens through the theme. On top of that, the design's structure where
the app has the data: the safe-to-spend and emergency-fund **hero cards**, **section headers**,
**icon-tile rows** (accounts, transactions, dashboard destinations), **progress tracks** for budgets
and goals, and the lock screen's header. Progress tracks draw the engine's own figures; their
proportion is a layout weight, never a number shown (P-03).

## Consequences

- **116 screenshot baselines were re-recorded**, plus 5 new ones for the Rekhon components and two
  custom accents. They are a new claim about what the app looks like, reviewed by eye.
- **APK +~1.07 MB** for the fonts; `material-icons-extended` is stripped to the used glyphs by R8.
- **Not done, deliberately:** the 15 design screens with no engine; the design's illustrative
  figures ("₹1,290 a day for 9 days" is not a figure any engine produces); the design's 8–11px
  labels (its own stylesheet lifts them to 12px, and so does the app).
- **Follow-ups:** each unbuilt screen needs its engine first (Reports needs a period-comparison
  read, Watchlist the market cache, Search an index) — one issue each.
