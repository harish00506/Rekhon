# 2026-10-31 — v6, the phone in one hand

A sixth design proposal, built from the user's feedback on v2–v5. Before designing, the user asked for:
research on similar apps (graphs, font size and style, colour); a bottom bar of 3 or 5 tabs; every screen to
show how it changed, why, and how it improved; a statement of when and how people reach each page; graphs
where they help; and an unslop pass for phone users. Mid-build they added: **no purple, no gradients**.
No application code changed.

## Decisions this session

- **Five tabs: Today · Money · ＋ · Plan · Me.** Material 3 allows 3–5. With three tabs, Money and Plan would
  share 19 of 40 screens, and that tab's first screen would become the link shelf USER_FLOW finding 6 calls
  v1's main failure. v5's four tabs left Add off-centre. With five, Add sits in the centre slot, where the thumb
  rests (PhonePe moved its scanner there for the same moment, per its design blog), and v5's *Jars* splits into
  the past (Money) and the future (Plan). Help, Alerts and Search do not get tabs: they live under Me and in
  title rows.
- **The bar moves from "a five-year-old" to "an adult with one hand and a minute".** v5's measured rules stay.
  EMI, SIP and PUC are allowed on the first layer because Indian users say them; XIRR, allocation and the like
  stay behind *How do we know?*.
- **Every screen carries six explanations as data** (`v6_screen.py`): `arrive` (situation → way in), `before`,
  `change`, `why`, `better`, and `chart` with `chart_why`. `check_v6.py` fails a screen that leaves any of them
  empty. The document prints them in a fixed order beside the v1, v5 and v6 pictures, which answers "the
  feedback from the previous documents is not clear".
- **Alerts and the widget open the screen they name**, and the screen says so in an arrival line under its
  title. This fixes USER_FLOW findings 1 and 2 in the proposal. The journeys page reports honestly that v6
  saves taps only on those entries and on bank texts; elsewhere it ties v1.
- **Charts by rule, not by taste** (NOTES.md). There are seven forms, each tied to a kind of question: pace,
  change over time, part of a whole, ranking, two options, in and out by date, and a limit. 14 of 39 screens
  have a chart. *Good time to buy?* has no price line on purpose.
- **v5's jar colours fail as a chart palette.** The dataviz validator puts green and amber at ΔE 3.7 for
  deutan readers, and the teal is too grey. v6's palette passes in light and dark (`palette-check.txt`).
  Green is now reserved for money in and Fine; v5 also used it for the Safety jar.
- **No purple, no gradients** (user, mid-build). Violet was swapped for blue (#2d6fd2 / #4f8ae6) and
  re-validated. `check_v6.py` now fails on a gradient or a hue of 245–320°. A test caught that the first range
  (255°) would have passed the very violet it was meant to catch, at 253°.
- **Measured at 360px and 390px.** The frame fills the viewport, with a 600px minimum. Without the minimum,
  taste-skill's inspector (whose 360px viewport is 225px tall) found the answer card squeezed under the tab
  bar on Add and Budgets. A short viewport now scrolls instead.
- **taste-skill inspector: the one FAIL** (*What did I decide?*, a 148px gap) was closed with a real action, *See all 11*.
- **The document's own prose now passes unslop, page by page, and the build enforces it** (`check_v6_doc.py`). The first whole-document scan flagged *opener repetition*, but the measure falls with length alone: the GPL licence drops below its 0.55 floor at 179 sentences. So it runs per page, on running prose (lists and tables are reference structure). That still found real problems on 10 pages: even sentence rhythm, terse "A form." / "A gate." chart reasons, and a recap ending on the research page. All were rewritten, not suppressed. The page template changed too: *Before* is a v1/v5 list, the "Lives under" line became two chips, and the per-screen measurements moved into one table.
- **The six blank-gap warnings were fixed, not accepted.** Ask gained example questions; Quick actions gained the *Ask a question* row its own arrival text promised; Holdings and Consents gained real actions (*Add a holding*, *Save a copy of my data*). The in/out chart now sizes each half to its own largest bar on one scale and labels the two extremes; the two-bar chart got hairline gridlines and a shorter plot. The inspector shows 0 FAIL / 0 WARN on all 40.
- **A third research pass** found Revolut's current bottom menu items (Home, Crypto, More) in its help pages, and INDmoney's allocation categories, which count Sovereign Gold Bonds as v6 does. Groww's navigation and CRED's tokens are still not published anywhere searched, and the document says so.
- **Research gaps accepted as documented (user decision, 2026-11-01).** After four search passes, a few details are not published anywhere reachable: Groww's and Fi's fonts and navigation, how INDmoney draws its charts, and CRED's official colour values. CRED's typefaces (Cirka, Gilroy, Overpass Mono) and Fi's principle ("Money made simple") were found and added. The user chose to keep the remaining gaps listed openly in RESEARCH.md and on the research pages rather than send screenshots or drop those apps.
- **A fifth research pass closed most of the remaining gaps from first-party sources.** CRED's NeoPOP source code (`colors.ts`, `typography.ts`, `global.ts`) gives its real colours (black #0d0d0d, red #EE4D37, yellow #F08D32, blue #144CC7, green #06C270, named ramps) and type (Gilroy, Cirka serif, body 11–16px). Groww's help pages describe its bottom tabs. Fi's guides name a Net Worth Tracker tab, Ask.Fi and the QR button. INDmoney charts growth over time against a benchmark. A sixth pass read Groww's and Fi's own website stylesheets (GrowwSans with Söhne and Noto Sans; Figtree), found Revolut's Invest tab (four items now named: Home, Invest, Crypto, More), Fi's US Stocks tab, and INDmoney's projection and contribution split. Still not published: whether those apps use their websites' faces, Fi's and Revolut's full tab sets, and INDmoney's chart form.
- **Roboto copied into `redesign-v6/fonts/`**, the same files and reason as v5's row in DECISIONS.md. Not a new
  dependency.
- **A second research pass (2026-11-01), on charts, type and colour specifically.** The first pass was thin there. It added first-party chart findings for YNAB Reflect (stack-ranked spending, a net-worth line you tap), Revolut Analytics (total first, bars and a comparison line, list under the chart), Monarch (progress bars), Groww (green/red for price direction) and Kite forum reports (small % text is hard to read). It checked the Material 3 sizes against the app's own `Type.kt`. The document now has a coverage grid (first-party, secondary or not found per app and topic), six chart patterns the apps share and how v6 follows each, and a list of what could not be established.
- **Research is sourced and marked.** No source publishes exact type sizes or hex values for these apps, so v6
  copies decisions, not pixels, and says so.

- **Published a shareable web edition**, generated from the same `Document` code as the PDF so the two cannot disagree: https://claude.ai/artifact/X5VPVdPkk92i2VjcVKa1aL. The generator is publishing tooling and stayed outside the repo, as v5's did.

## Flow changed this session

Proposal only; no runtime path changed. The proposed entries (FLOW.md is untouched until an ADR adopts them):

```
card-due notification   → [lock, naming the destination] → Your ICICI card bill
budget notification     → [lock] → Budgets (that budget first)
bank-texts notification → [lock] → Are these yours?
widget                  → [lock] → Today (widget figure on top)
centre ＋ (tap)          → Add → Save → back to the tab it came from
centre ＋ (long-press)   → Quick actions → Scan / Bank texts / Afford / Goal / Car reading
```

## Code changed this session

| Path | What it does now |
|---|---|
| `docs/design/redesign-v6/RESEARCH.md` | sourced findings on Material 3, YNAB, PhonePe, Copilot, Monarch, Jupiter, INDmoney, CRED, Revolut and chart research |
| `docs/design/redesign-v6/NOTES.md` | the bar, why five tabs, type scale, colours, chart rule, written before markup |
| `docs/design/redesign-v6/v6_screen.py` | `Screen` and `Arrival` records with the six explanations |
| `docs/design/redesign-v6/v6_parts.py` · `v6_charts.py` · `v6-screens.css` | components, seven chart forms, tokens |
| `docs/design/redesign-v6/v6_screens_a.py` · `_b.py` · `_c.py` | 40 screens: 25 shipped, 13 v3/v4 added, the working sheet, Today dark |
| `docs/design/redesign-v6/check_v6.py` | story, words (unslop), render at two widths, style (no gradient or purple) |
| `docs/design/redesign-v6/render_v6.mjs` | renders and measures at 360×760 and 390×844 |
| `docs/design/redesign-v6/v6_doc_front.py` · `v6_doc.py` · `v6-doc.css` | the document |
| `docs/design/redesign-v6/build_v6.py` · `test_v6.py` | the build, and 39 tests |
| `docs/design/redesign-v6/check_v6_doc.py` | unslop on the document: banned phrases everywhere, structure page by page; wired into the build |
| `docs/design/AI_Personal_CFO_v6.pdf` | the 55-page document |
| `docs/design/README.md` · `DECISIONS.md` | v6 indexed |
| `docs/design/redesign-v6/build_v6_single.py` · `v6-single.css` · `test_v6_single.py` | (2026-11-07) writes the one-file edition from `v6.html`; pictures become WebP data URIs with reserved sizes, so contents links land correctly |
| `docs/design/redesign-v6/v6_screens_b.py` | (2026-11-07) the two unnamed screens are now "How do we know?" and "Dashboard (dark)", in the PDF as well |
| `docs/design/AI_Personal_CFO_v6.html` | (2026-11-07) the whole document in one file that opens offline |
