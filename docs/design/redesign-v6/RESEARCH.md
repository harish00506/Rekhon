<!--
  Why:  v6 is meant to be grounded in how comparable apps handle navigation, charts, type and colour,
        and a claim about another app is only useful when its source can be checked.
  What: what each source says, what v6 takes from it, what v6 refuses, and, just as plainly, what
        could not be established. Every row names its source and its kind (first-party or secondary).
  Result: v6_doc_front.py prints the condensed table and the coverage grid; NOTES.md cites this file.
  Changelog: 2026-10-31 — Created. 2026-11-01 — Second pass on charts, type and colour: YNAB Reflect,
             Revolut Analytics, Monarch, Groww and Kite added; Material 3 sizes checked against the app's own
             Type.kt; coverage grid and "not established" list added.
-->

# What comparable apps do (research, 2026-10-31 and 2026-11-01)

**How to read this.** *First-party* means the app's own help pages, design blog, store listing or
code. *Secondary* means a review, a forum or a third-party write-up. *Inferred* means I am reading a
pattern and no page states it. Nothing here comes from opening the apps themselves. No app here
publishes exact type sizes or colour codes, so v6 takes **decisions**, not pixels.

## Coverage — what was established for each app

| App | Navigation | Charts | Type | Colour |
|---|---|---|---|---|
| Material 3 / Android | first-party | — | first-party (the app's own `Type.kt`) | — |
| YNAB | first-party | first-party | not found | not found |
| Copilot Money | first-party (partial) | first-party | not found | first-party (partial: pace line changes colour) |
| Revolut | first-party (2020 tabs; today Home, Invest, Crypto and More named "on the bottom menu") | first-party | not found | not found |
| Monarch | secondary | first-party (partial) + secondary | not found | not found |
| PhonePe | first-party | none (no charts in its story) | not found | not found |
| Groww | first-party (help pages, dated: bottom tabs incl. Stocks, Mutual Funds, Dashboard, Orders) | first-party (education pages) | first-party, website: GrowwSans (its own variable face), Söhne, Noto Sans | first-party (red/green for price direction) |
| Zerodha Kite | — | secondary | secondary (unverified: Inter) | secondary |
| Jupiter | — | first-party (company forum posts) | — | — |
| INDmoney | — | first-party (growth over time vs a benchmark; allocation categories; P&L calendar) | — | — |
| CRED | — | — | **first-party** (NeoPOP source: Gilroy, Cirka serif; full size sets) | **first-party** (NeoPOP source: main colours and named ramps) |
| Fi | first-party, partial (Net Worth Tracker and US Stocks tabs, Ask.Fi search, QR at bottom right of Home) | not found | first-party, website: Figtree | first-party principle only: "Money made simple", illustrations and emoji |

## Navigation

| App | What the source says | Kind | Source |
|---|---|---|---|
| Material 3 / Compose | A navigation bar is for **three to five** top-level destinations of equal importance, on compact screens. | first-party | [Compose docs](https://developer.android.com/develop/ui/compose/components/navigation-bar), [NavigationBar API](https://kotlinlang.org/api/compose-multiplatform/material3/androidx.compose.material3/-navigation-bar.html) |
| YNAB (2025 mobile) | Five tabs: **Home · Plan · Spending · Accounts · Reflect**. *Spending* replaced the middle *Transactions* tab; *Help* left the bar; an *Add transaction* button sits at the bottom of four tabs. | first-party | [YNAB support: spaces](https://support.ynab.com/en_us/spaces-in-the-mobile-app-S1iIZQoqgg.md) |
| PhonePe (2025 redesign) | The scanner moved **from the top of home to the footer**, made bigger, "within the thumb zone", because people scanning are in a hurry. Familiarity builds confidence; small changes cause drop-off. | first-party | [PhonePe design: behind the redesign](https://design.phonepe.com/stories/behind-phonepe-redesign) |
| Copilot Money | Dashboard is the default home tab; tabs beside it can be reordered. | first-party | [Copilot help: dashboard](https://intercom.help/copilotmoney/en/articles/6045480-dashboard-tab-overview) |
| Revolut 7.0 (2020) | Three primary tabs: **Home · Wealth · Payments**. Analytics opens from an icon on Home, not a tab. | first-party | [Revolut 7.0](https://www.revolut.com/blog/post/introducing-revolut-7-0/), [Revolut help: analytics](https://help.revolut.com/help/app-features/budgeting-and-analytics/how-does-the-analytics-feature-work/) |
| Groww | Help pages: "Tap the 'Mutual Funds' tab at the bottom"; a **Dashboard** at the bottom for all fund investments; a **Stocks** tab next to Mutual Funds; an **Orders** tab; order history under **Profile**. Pages are 1½–3½ years old. | first-party (dated) | [lumpsum help](https://groww.in/help/mutual-funds/mf-others/how-to-start-lumpsum--one-time--on-groww--40), [stocks FAQ](https://groww.in/blog/faqs-about-investing-in-stocks-on-groww-answered), [where is my order](https://groww.in/help/payments-&-withdrawals/payments/where-can-i-see-my-order) |
| Fi | A **Net Worth Tracker** tab and a **US Stocks** tab (closing 10 April 2026); **Ask.Fi**, a search bar for money questions, on Home; the **QR button at the bottom right of Home**; "Add money" under the search bar. | first-party (partial) | [Fi MCP guide](https://fi.money/features/getting-started-with-fi-mcp), [Ask.Fi](https://fi.money/guides/tech-speak-at-Fi/ask-fi-search-tool), [add money](https://fi.money/FAQs/transactions/load-money/how-do-i-add-money-to-my-savings-account-through-fi), [US stocks wind-down](https://fi.money/sunsetting-us-stocks) |
| Revolut (current) | Help pages direct people to **Home**, **Invest**, **Crypto** and **More** "on the bottom menu"; no page lists the full set. | first-party (partial) | [crypto card payments](https://help.revolut.com/help/wealth/cryptocurrencies/crypto-payments/where-can-i-find-my-crypto-card-payments/), [analytics dashboard](https://help.revolut.com/en-DE/help/accounts/budget-and-analytics/what-is-the-analytics-dashboard/), [stocks](https://www.revolut.com/en-US/stocks/) |

**v6 takes:** five tabs; the main action in the **centre, in the thumb zone** (PhonePe, YNAB's central
slot); Help out of the bar (YNAB); analysis opened from the screen it belongs to rather than a tab (Revolut).
**v6 refuses:** three tabs. Revolut's home is a launcher of products; here Money and Plan would share
19 screens (NOTES.md, *Why five*).

## Charts — what each app draws, and where

| App | What it draws | Kind | Source |
|---|---|---|---|
| Copilot Money | Home leads with **Free to Spend**, then a **line of the month's spending against a dotted ideal-pace line**; the line's end is today and its colour changes with how far ahead of pace it is. Recurring bills are left out so rent does not spike it. | first-party | [Copilot help: dashboard](https://intercom.help/copilotmoney/en/articles/6045480-dashboard-tab-overview) |
| YNAB — Reflect | **Spending Breakdown**: a "stack-ranked view of your top categories", filtered by category and date preset; tapping a category lists its transactions. **Net Worth**: a **line graph you tap to read any past month**. **Hide Amounts**, and a share image with amounts hidden. Spending Trends is web-only. | first-party | [Reflect](https://support.ynab.com/en_us/reflect-in-ynab-B1GJsrWkj.md), [Spending Breakdown](https://support.ynab.com/en_us/spending-breakdown-H1H7YxmD0.md), [Net Worth](https://support.ynab.com/en_us/net-worth-BkwQO5WA5.md) |
| Revolut — Analytics | The cycle's **total at the top**, averages as a **bar chart** under it, last period as a **line** to compare; bar, pie or line can be chosen; **swipe right for the previous cycle**; the category list sits under the chart and can switch to merchant, country or currency. | first-party | [How Analytics works](https://help.revolut.com/help/app-features/budgeting-and-analytics/how-does-the-analytics-feature-work/), [spending and income analytics](https://help.revolut.com/en-IN/help/accounts/budgeting-and-analytics/how-can-i-see-my-spending-and-income-analytics/) |
| Monarch | Budget progress as **visual progress bars**, also in a home-screen widget; net worth charted over time; the Sankey flow diagram is a reports feature reviewers describe on web. | first-party + secondary | [App Store listing](https://apps.apple.com/app/id1459319842), [Monarch net worth](https://www.monarch.com/landing/net-worth), [Experian review](https://experian.com/blogs/ask-experian/monarch-money-review/) |
| Groww | Price charts colour each **line segment, bar or candle green when the price rose and red when it fell**; charts are "mobile-first". | first-party | [How to read stock charts](https://groww.in/blog/how-to-read-stock-charts), [Groww charts](https://groww.in/groww-charts) |
| Zerodha Kite | Users report the **% change text is hard to read** on the market watch and asked for larger text; Zerodha's reply on brightness pointed to dark mode. A third-party design summary says green and red are kept for profit/loss and buy/sell only. | secondary | [Font size thread](https://tradingqna.com/t/kite-mobile-android-version-font-size-increase/16878), [dark theme thread](https://tradingqna.com/t/night-mode-dark-theme-for-kite-app/18580) |
| Jupiter | Spend insights moved from horizontal bars to a **donut** of category share; users liked the look and asked for filters; failed UPI payments were counted. | first-party (company forum) | [Revamped spends](https://community.jupiter.money/t/revamped-spends-tracking-on-jupiter/43196), [failed transactions](https://community.jupiter.money/t/insights-on-your-spends-also-count-failed-transactions/43794) |
| INDmoney | **Net worth** is the central figure, with a projection toward goals. Its allocation view splits wealth across **equity, debt, real estate, gold and cash**, and counts physical gold, digital gold and **Sovereign Gold Bonds**, because leaving gold out "distorts both the total and the asset allocation picture". It **charts portfolio growth over time, from one month to all history, against a blended market benchmark**, **projects net worth years ahead**, and splits a portfolio into **what you put in versus what it earned**; tracked sub-portfolios offer ranges from one day to five years. Its store listing adds **TradingView price charts with a full-screen landscape mode**, and **dividends and profit/loss on a calendar** rather than a chart. | first-party | [INDmoney net worth](https://www.indmoney.com/networth), [family accounts](https://www.indmoney.com/networth/family-accounts), [App Store listing](https://apps.apple.com/in/app/id1450178837), [features](https://www.indmoney.com/features), [PMS tracker](https://www.indmoney.com/networth/track-pms) |
| Research on pies | Bars are **more precise than pie and donut charts for ranking**; all three are about equal for part-of-a-whole. | secondary (study summary) | [iMotions](https://imotions.com/blog/publications/are-pie-charts-evil-an-assessment-of-the-value-of-pie-and-donut-charts-compared-to-bar-charts/) |

**What the apps agree on**, which v6 follows:
1. **The figure first, the chart under it** (Copilot's Free to Spend, Revolut's total, INDmoney's net worth).
   v6: the answer card always holds the number above the chart.
2. **Ranking is a list or bars, largest first** (YNAB "stack-ranked", Revolut's category list under
   the chart). Jupiter's donut is the exception. v6: ranked bars on *What do I spend on?* and *What did I
   spend most on?*.
3. **Pace against a plan is drawn** (Copilot's ideal-pace line, Monarch's progress bars). v6: pace line on
   Today, bars with a today tick on Budgets.
4. **Change over time is one line you can touch** (YNAB net worth: tap a month). v6: the growth and goal
   lines; in the app, pressing a point shows its value (dataviz's hover layer, as a touch).
5. **Tapping a part opens its records** (YNAB category → transactions; Revolut list under chart). v6:
   every bar and row opens the screen behind it.
6. **Big flow diagrams stay off the phone** (Monarch Sankey, YNAB Spending Trends are web). v6 draws none.

**v6 refuses:** Jupiter's donut and Revolut's pie option (bars rank better); Groww's and Kite's red/green
on every amount, because spending is not a loss, so v6 keeps green for money in and Fine only; and a price
chart on *Good time to buy?*, which would invite timing the market.

## Type

| Topic | What the source says | Kind | Source |
|---|---|---|---|
| Material 3 scale | Display 57/45/36, Headline 32/28/24, Title 22/16/14, Body 16/14/12, Label 14/12/11 (sp). | first-party for this project: `core/designsystem/.../theme/Type.kt` sets exactly these, citing `docs/Design.md` | repo; matches [superdesign.dev's M3 table](https://superdesign.dev/blog/material-design-system) |
| Tabular figures | Fintech guides treat tabular figures as essential in lists; Roboto supports them. | secondary | [Smashing, part 2](https://smashingmagazine.com/2023/10/choose-typefaces-fintech-products-best-practices-guide-part2) |
| Big numbers | Proportional figures for a lone hero number, tabular only in columns. | method | dataviz skill, *marks-and-anatomy* |
| Groww, Fi (websites) | Groww's site ships **GrowwSans**, its own variable typeface, with Söhne and Noto Sans; Fi's site ships **Figtree**. These are the websites' stylesheets, and the apps may use other faces. | first-party (website code) | [groww.in](https://groww.in/), [fi.money](https://fi.money/) |
| Small numbers hurt | Kite users found small % text hard to read and asked for larger text. | secondary | [Kite font-size thread](https://tradingqna.com/t/kite-mobile-android-version-font-size-increase/16878) |
| CRED | NeoPOP's own source defines **Gilroy** for headings and body and **Cirka** for serif headings. Heading sizes run 44, 34, 28, 22, 20, 18, 16, 15, 14, 13 (extra-bold) down to 10 (semibold); serif headings 18–36; **body 11–16** in regular and medium. A design-team article adds Overpass Mono for figures. Dark theme and square boxes per UX Planet. | **first-party** (code) + secondary | [UX Planet](https://uxplanet.org/thoughts-on-creds-ui-revamp-apr-2022-6d2b4dcfcfc6), [IndieFolio on CRED's design team](https://resources.indiefolio.com/how-the-design-team-at-cred-is-pushing-boundaries/), [neopop-web](https://github.com/CRED-CLUB/neopop-web), [neopop-android](https://github.com/CRED-CLUB/neopop-android), [typography.ts](https://github.com/CRED-CLUB/neopop-web/blob/main/src/primitives/typography.ts), [global.ts](https://github.com/CRED-CLUB/neopop-web/blob/main/src/components/Typography/TypographySystem/global.ts) |
| Fi | The design principle is **"Money made simple"**; illustrations and emoji give the app personality. No source covers its type or navigation. | first-party | [Fi: design thinking](https://fi.money/guides/tech-speak-at-Fi/designed-sealed-and-delivered) |

**v6 takes:** Roboto and the M3 sizes the app already uses. The answer at 40 (one step above Display
Small), the title at Title Large 22, body at Body Large 16, labels at 14. **Nothing under 14px except a chart
axis at 13**, which is one step above Label Medium. That follows the Kite complaint, and it is
one place v6 is stricter than CRED, whose own type scale goes down to 11px for body text: the numbers people read
most must not be the smallest.
**v6 refuses:** CRED's serif headings and dark default. They signal "premium"; this app's promise is plain
and private.

## Colour

| Topic | What the source says | Kind | Source |
|---|---|---|---|
| Colour alone | Status needs a shape and a word as well as a colour (WCAG 1.4.1, *Use of colour*). | standard | [WCAG 2.2, 1.4.1](https://www.w3.org/TR/WCAG22/#use-of-color) |
| Price direction | Groww: green up, red down, on lines, bars and candles. | first-party | [Groww: reading stock charts](https://groww.in/blog/how-to-read-stock-charts) |
| Pace colour | Copilot's line changes colour with how far ahead of pace it is. | first-party | [Copilot help](https://intercom.help/copilotmoney/en/articles/6045480-dashboard-tab-overview) |
| Groww brand | A third-party page lists #5076EE. **Not verified.** | secondary | [aiskill.market](https://aiskill.market/skills/groww-design-system) |
| CRED | NeoPOP's colour source: main colours **black #0d0d0d, white, red #EE4D37, yellow #F08D32, blue #144CC7, green #06C270**, and named ramps (popBlack, popWhite, poliPurple, orangeSunshine, parkGreen, pinkPong, mannna, neoPaccha, yoyo) plus error, warning, info and success sets. | **first-party** (code) | [colors.ts](https://github.com/CRED-CLUB/neopop-web/blob/main/src/primitives/colors.ts) |
| v5's own palette | Through the dataviz validator, v5's jar hues **fail as a chart palette**: green and amber fall to ΔE 3.7 for deutan readers, and the teal is too grey. | measured | `palette-check.txt` |

**v6 takes:** a validated palette (teal #008f96, orange #c45a00, blue #2d6fd2, rose #c2306b; dark pairs in
NOTES.md). Status by colour **and** shape **and** word (WCAG). Copilot's idea of colouring pace, done as an
amber over-run plus the word "Too fast". **No gradients and no purple** (user feedback).
**v6 refuses:** green/red polarity on ordinary spending (Groww and Kite use it for prices, where up and down
really are good and bad).

## Not established, and how v6 handles it

- **Exact sizes and colours for most apps.** Only CRED publishes them (in NeoPOP's source). For the others,
  v6 copies decisions, not pixels.
- **Whether Groww's and Fi's apps use the same faces as their websites** (GrowwSans, Figtree), and whether
  Groww's tab names are still current (its help pages are 1½–3½ years old).
- **Fi's full tab set** (its pages name Net Worth Tracker and US Stocks, which is closing, but never list them all).
- **Which chart form INDmoney uses for growth over time**. What it charts, its ranges, its projection and its
  contribution split are documented; the mark is not.
- **Revolut's full current tab set** (Home, Invest, Crypto and More are named; no page lists them all).

**Where a finding changed v6:** INDmoney counts Sovereign Gold Bonds in allocation, as v6's *Is too much in
one place?* does with the Gold bond 2031. Revolut and YNAB both open analysis from the screen it belongs to,
so v6's spending analysis opens from *Where did money go?*, not from a tab.
- **Whether Monarch's reports all render on mobile.** Its own pages say every feature works on every
  device, while a reviewer found reports easier on desktop. v6 only takes the part both agree on:
  progress bars on mobile.
