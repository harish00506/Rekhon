# Rekhon vs developed-market personal-finance apps

Research date: 2026-11-28. Method: WebSearch and WebFetch only. Most search results were affiliate or aggregator pricing sites, which often disagree with each other. Where a figure comes from a primary page I fetched, it is marked **(primary)**. Where it comes only from aggregators, it is marked **(aggregator)** and the disagreement is noted. Anything not verified is marked **[U]**. No figure here is estimated.

Rekhon facts come from `/home/harish/windows/Desktop/My Projects/AI_personal_cfo/README.md` (read only): Android-only, AGPL-3.0 with a commercial licence option, offline-first, no account, no server, SQLCipher-encrypted database, 11 account types, ML Kit receipt OCR, on-device SMS parsing (India), budgets with pace and projection, card cycles, loan amortisation, XIRR, widget, privacy blur, JSON export, explainable figures. No automatic bank sync is listed in the README.

---

## 1. Headline findings

1. **Plaid is the common denominator.** Lunch Money's bank sync runs through Plaid (search result, lunchmoney support page) and so does Rocket Money's bank linking (aggregator review). Plaid's $58M privacy class-action settlement received final approval in July 2022 (Lieff Cabraser, 2022-07). Plaid also agreed in September 2025 to pay JPMorgan for access to customer data; the amount was not disclosed (paymentsjournal / Bloomberg search results, 2025-09).
2. **Mint's shutdown moved users to Credit Karma and Monarch, and the migration counts are not public.** Intuit announced it in November 2023 (Bloomberg, 2023-11-01); access ended March 2024. Monarch has a Mint import and a discount page (monarch.com). Intuit's CEO said in April 2024 it had gone "better than expected" (Bloomberg, 2024-04-10). No count of Mint users who went to Monarch exists in sources I could reach.
3. **Money Dashboard (UK) closed 31 October 2023.** Users could export CSV before that date; no export was possible after it. Replacement suggestions were Snoop, Emma, Moneyhub and Wollit (businesscloud / moneytothemasses search results, 2023).
4. **Moneyhub is closing its consumer app.** Its own end-of-service page exists (moneyhub.com/app-end-of-service-announcement), but my fetch returned HTTP 404, so I could only use search snippets. Snippets say the app stopped taking new users in early 2025 (Tech.eu, 2025-02-14, reports an 18-month wind-down and about 36 roles cut, unconfirmed by Moneyhub) and that accounts close **14 August 2026** (Smart Money People; Money to the Masses). Treat the date as **[U]** until the page is re-checked. Moneyhub remains a B2B Open Banking provider.
5. **Copilot Money has no Android app.** Its FAQ (copilot.money/faq, fetched 2026-11-28) lists platforms as "Web, iPhone, iPad, Mac" and does not mention Android. This is the clearest opening for an Android-first app among US premium budgeting apps.
6. **YNAB is the price-refugee source.** Current price **$109 per year (annual) or $14.99 per month** (ynab.com/pricing, fetched 2026-11-28, primary). It has a 34-day free trial with no card required on direct sign-up. Price history per aggregators runs $99 (2023) to $109 (2024); one aggregator says a 2024 increase reached some annual subscribers at renewal without a separate notice [U].
7. **Rekhon's main structural differences** from every incumbent here: no bank credentials or aggregator at all, AGPL source, Android-first, and per-figure rule explanation. The price of that is no automatic bank feed, which every incumbent in the table has.

---

## 2. Per-app profiles

Prices: USD for US apps, GBP for UK, EUR for DE/FR, AUD/NZD/CAD where I could find them. Accessed 2026-11-28 unless stated.

### 2.1 United States

**YNAB (You Need A Budget)**
- Price: **$14.99/month or $109/year** (ynab.com/pricing, **primary**, fetched 2026-11-28). App Store billing is much higher per aggregator (fincomparelab, about $179/year) [U].
- Trial: 34 days, no card on direct sign-up (ynab.com/pricing, **primary**).
- Platforms: structured data on the page lists iOS, Android, Web, watchOS (ynab.com/pricing, **primary**). Android quality not assessed in this run [U].
- Bank data: Not verified in this run [U]. (I believe YNAB uses an aggregator, but I did not confirm which.)
- Privacy model: Subscription-funded, no ad model stated on the pricing page. Breaches/controversies: none found in this run.
- AI features: none found in this run [U].
- Users / funding: No user count found [U]. Bootstrapped company; not verified in this run [U].
- Complaints: price increases (aggregators, pocketclear.app/blog/ynab-price-increases-history.html); bank-connection reliability (search result summaries, unverified); June 2026 user outrage over a redesigned transaction editor and pop-up ads, which YNAB confirmed on its blog on 4 June 2026 (mwm.ai article, search result) [U for the blog post itself].

**Monarch Money**
- Price: **$14.99/month or $99.99/year** Core; **$199.99/year** Plus (monarch.com/pricing, **primary**, fetched 2026-11-28). A 50% promo code for new annual Core users was on the page (BF2026, expiry not stated).
- Trial: the page says "Your first week is on us" with no terms (primary). Aggregators say 7 days [U].
- Platforms: web (recommended), iOS (App Store), Android (Google Play) (monarch.com/pricing, **primary**). Monarch also says it recommends signing up on web rather than through app stores.
- Bank data: [U] (not verified in this run).
- Privacy: not verified [U]. Sacra says Monarch has a household-sharing option [U].
- AI features: [U].
- Funding: **$75M Series B, May 2025, at an $850M valuation**, co-led by FPV Ventures and Forerunner Ventures per most sources (CB Insights / Multiples.vc / Seedtable, search results, 2025-05). Seedtable names Menlo Ventures as lead instead. Total raised estimates disagree ($80.8M to $95M). Revenue: Sacra estimates $60M ARR end-2025 and $100M ARR by Sept 2026; third-party estimate, not company-disclosed [U].
- User count: not found [U].
- Complaints / Mint link: Monarch is the most-cited Mint replacement (Monarch's own blog, self-interested; TechCrunch 2023-11-02 reports a user bump with no figure).

**Copilot Money**
- Price: **$13/month or $95/year** per most aggregators; one aggregator (November 2026) shows $109 billed yearly as a limited-time offer [U]. Official copilot.money/faq says "available monthly or annually" with no figures (**primary**, fetched 2026-11-28).
- Trial: **1 month free for new users** (copilot.money/faq, **primary**).
- Platforms: **iPhone, iPad, Mac, Web. No Android.** (copilot.money/faq, **primary**). Conflicting aggregator claims about a web app launch in December 2025 are not confirmed by the primary page.
- Bank data: [U].
- Funding: **$6M Series A, March 2024**, led by Adjacent (copilot.money/series-a, company post; Caplight dates it 2024-03-21). Total raised about $6.3M (CB Insights) [U as to precise total]. One profile says it reached profitability in 2023 and passed 100,000 subscribers [U, unsourced profile].
- Complaints: Android absence is the most obvious one; I did not check Reddit or reviews for further complaints [U].

**Rocket Money (formerly Truebill)**
- Price: Free tier plus Premium, a pay-what-you-want slider on annual; aggregators range from $4 to $14 a month [U]. Greenlight's review (August 2026) says about $7 to $14 a month [U].
- Platforms: [U] (iOS and Android presumed; not verified).
- Bank data: Plaid, per a third-party review [U].
- Privacy / controversy: a CFPB complaint by EPIC alleged dark patterns and FCRA issues (epic.org, 2022). **I could not confirm any 2024 or 2025 FTC settlement with Rocket Money.** One search result says there is an FTC settlement; another says no FTC action was found; the search did not find the ftc.gov release. Treat it as **[U]** and check ftc.gov before citing. Aggregator says the company shares aggregated, de-identified data with partners [U].
- Funding / users: [U].

**Quicken Simplifi**
- Price: aggregators range **$2.99 to $6.99 per month** (annual vs monthly), with a promo of $3.99/month for orders by 6 November 2026 (aggregator, costbench.com) [U]. No free tier; 30-day money-back (aggregator).
- Platforms: Android app not verified [U].
- Bank data: [U].
- Other: Quicken is owned by Quicken Inc. (Rocket Companies), not verified in this run [U].

**Empower (formerly Personal Capital)**
- Price: dashboard free, with a $0 monthly maintenance fee (aggregator, verified 2026-09-28) [U]. Paid "Personal Strategy" managed service needs $100,000 investable assets and starts at 0.89% per year (aggregator, search result) [U].
- Platforms: [U].
- Privacy / data sharing: search returned nothing on how it shares data. Check its privacy policy [U].
- Funding: [U].
- Model: the free dashboard generates leads for advisory services (College Investor review, search result) [U].

**Lunch Money**
- Price: conflicting 2026 aggregator figures: $10/month monthly; annual "from $100/yr" (own price), lowest $60/yr per another aggregator [U]. Plan change effective 15 March 2026 (lunchmoney.app blog, 2026-01-12, title only seen) [U].
- Trial: 30 days (aggregator).
- Platforms: iOS (App Store) and Android (Google Play), official app included with subscription. Reviews describe the mobile app as the weak spot, though one says it has improved (search summary) [U for quality].
- Bank data: **Plaid** (lunchmoney.app support, search result). CSV import also supported.
- Privacy: [U].
- Funding / users: [U].

**Tiller Money**
- Price: conflicting: $99/year with 30-day trial (The College Investor, updated September 2026); $79/year (another College Investor article); about $6.58/month (CostBench, verified May 2026) [U].
- Model: Google Sheets / Excel template with a "Tiller Feeds" add-on that pulls from **21,000+ banks** (Google Workspace Marketplace listing, updated February 2026 per the Hindi listing). Tiller has no native app; on phones you can view and edit sheets but cannot pull bank data or run AutoCat (search summary) [U].
- Funding / users: [U].

**PocketGuard**
- Price: Plus **$12.99/month, $74.99/year, $149.99 lifetime** per most aggregators and the App Store listing (App Store listing, aggregators, September 2026). Freenance cites a $34.99/yr price and Subger a $99.99 lifetime [U, outliers].
- Free tier: heavily limited (two linked accounts, two budget categories, one savings goal, per one aggregator). One source says no free tier listed on the pricing page as of September 2026 (search summary) [U].
- Platforms: App Store listing seen; Android not verified [U].
- Bank data: [U].
- Privacy: [U].

**Goodbudget**
- Price: Premium **$10/month or $80/year**, per most 2026 aggregators; older listings show $8/$70 [U]. Free tier never expires but limited to 20 envelopes, 1 account, 2 devices (aggregator) [U].
- Platforms: Android (Google Play) implied by Android roundups; no first-party listing checked [U].
- Bank data: manual entry; no bank feed (aggregator summary) [U].

**Actual Budget (open source, MIT)**
- Licence: MIT (search summary of the GitHub repo) [U for licence but consistent].
- Stars: about 28.3k (a GitHub snapshot, date unknown) [U].
- Platforms: desktop apps for Windows, Mac, Linux; phones use the web app, which can be installed as a PWA (aggregator, Pocket Clear) [U]. Official release notes for **26.8.1 (2026-08-07)** mention updating iOS and Android app icons and launch screens, and an Android unresponsive-on-resume fix (actualbudget.org release notes, search snippet) [U].
- Bank data: GoCardless / open-banking sync is available in the hosted version; not checked here [U]. Self-hosted instances do not sync banks without a provider [U].
- Privacy: self-hosted, local-first; no central server by design (project description) [U].
- Funding / users: [U].

**Firefly III (open source, AGPL-3.0)**
- Licence: **AGPL-3.0** (search summary, GitHub) — same licence as Rekhon.
- Stars: about 23,000 (Star History, dated 2026-04-19) to 25,312 (OpenAlternative, undated) [U for the exact count].
- Platforms: self-hosted web app (PHP). Native Android app: not verified [U].
- Bank data: CSV import and optional bank sync through third-party connectors [U].
- Funding: none (volunteer / donations) [U].

### 2.2 United Kingdom

**Emma**
- Price: conflicting. Which? (undated) lists Emma Plus at £5.99/month, Pro at £9.99, Ultimate at £14.99 [U]. PocketClear (April 2026) lists Plus at £4.99/month and Ultimate at £9.99 [U]. Emma's plans page, which says prices were correct on 11 November 2026, was seen only as tier names [U].
- Trial: 7 days (emma-app.com/plans/compare-emma-plans, search snippet) [U]. Free tier: basic budgeting with 2 accounts (review) [U].
- Platforms: [U] (Android app presumed; not verified).
- Bank data: **Open Banking** (read-only); Emma Technologies Ltd is an FCA-regulated AISP and listed on the Open Banking regulated-providers page (openbanking.org.uk, search snippet) [U for current status]. Emma says it supports 50+ UK banks (review).
- Funding: $2.5M seed, March 2020, led by Connect Ventures (TechCrunch). Other totals $3.05M to $7.46M (aggregators) [U]. No 2025 round found.

**Snoop**
- Price: free core; **Snoop Plus £5.99/month or £47.99/year** per most 2026 sources; App Store listing shows £4.99/month or £31.99/year, and a SaaS directory cites Snoop's website as of May 2026 with £4.99 / £31.99 [U, conflicting].
- Free tier: connect up to 3 banks via Open Banking; Plus adds unlimited categories, alerts, refund tracking, CSV export (review) [U]. Plus available on mobile only (review).
- Platforms: Android presumed [U].
- Funding: £3.2M (2020), £10M Seedrs crowdfunding (2020, over 1,700 investors), £15M Series A from Paulson & Co (2021; company valued at £47M). One later report says Snoop is weighing a sale after unsolicited offers (SkyNews, date unknown); one data aggregator says "acquired", unconfirmed [U].
- Users: "over three million insights delivered" (company claim, per search summary) [U].

**Moneyhub** (consumer app closing)
- Status: consumer app stopped accepting new users in early 2025 (Tech.eu, 2025-02-14; Householdmoneysaving) [U]. Close date **14 August 2026** per Smart Money People and Money to the Masses; Moneyhub's own page (404 on fetch) is the primary source to re-check [U].
- Data: CSV export offered before closure; data deleted at shutdown (search summary of end-of-service page) [U].
- Price (historic): £1.49/month or £14.99/year with a six-month free trial (aggregators; older) [U].
- Still operates as a B2B Open Banking / Open Finance provider (openbanking.org.uk; FinancialIT news) [U for current product].

**Money Dashboard (shut down)**
- Closed 31 October 2023 (businesscloud.co.uk, moneytothemasses.com, search results). No new accounts after closure, bank connections disconnected, users offered a Snoop Plus trial. Data export as CSV before 31 October only.

### 2.3 European Union (incl. Germany and France)

**Finanzguru (DE)**
- Price: app free; **Finanzguru Plus** priced inconsistently: €2.99/month (FTD, Neue Banken) or €0.99/week (Reisetopia cites the company's own price). Price tests across users are reported; store price may differ [U]. 7-day free trial per Giga/FTD; promotional codes exist (mydealz, time-limited).
- Platforms: iOS App Store and Google Play listings exist (App Store listing); Android quality not verified [U].
- Bank data: Open Banking / PSD2 aggregation (presumed; not verified in this run) [U].
- Funding: €13M Series B led by SCOR Ventures and PayPal Ventures (2023-04-03; CB Insights, FF News). Total €27M since 2018 (press release). Revenue about €40M in 2025 per Manager Magazin via deutsche-startups.de (2026-01, reported) [U].
- Users: **over 1.5 million registered users** (2023 press release; not updated) [U for current figure].

**Outbank (DE)**
- Status: company has filed for **insolvency** (mobiflip.de, appgefahren.de, iphone-ticker.de, search results). Date not confirmed [U]. The app has changed owners and payment models several times; a 2025 FinTS disruption with 1822direkt stopped payments from 16 September 2025 (Outbank helpdesk, **primary**). Windows 11 and Amazon FireOS versions were dropped from March 2025 (Microsoft WSA ending) (mobiflip) [U for detail].
- Pricing: subscription model introduced after the most recent sale (mobiflip headline) [U for figures].

**MoneyMoney (DE)**
- Platform: **Mac-only** (App Store listing, apps.apple.com/de, id872698314; reviews). No iOS or Android app.
- Price: unconfirmed. Older articles cite a one-time €29.99 or €39.99; European Purpose lists PSD2 online access at €39.99 per year and direct debits at €49.99 as an in-app purchase; one headline says the price was "significantly raised" (ifun.de) [U].
- Trial: 30 days (developer site, search summary) [U].
- Bank data: direct FinTS / PSD2 connection; no aggregator [U for detail].
- Developer: MRH applications GmbH, Düsseldorf (App Store listing).

**Bankin' (FR)**
- Price (App Store FR): Bankin' Plus €39.99/year; Plus+ €4.99/month; Pro €19.99/month or €99.99/year. A blog quotes Plus at €2.99/month, conflicting [U]. Monthly subscription available online only (Bankin' support).
- Platforms: iOS and Android (App Store listing; Android presumed [U]).
- Bank data: Open Banking / PSD2 (presumed) [U].
- Corporate: BANKIN' SAS, Paris. A third-party blog says the group was renamed Bridge for business services [U]. No closure or sale found in this search (search did not surface any 2026 closure).

**Linxo (FR)**
- Status: Crédit Agricole took majority control in 2020 (Crédit Agricole press release, 2020-06-17). Linxo provides account aggregation to Crédit Agricole and other bank apps. **I could not confirm any 2025 closure of the Linxo consumer app.** [U]
- Price / platforms / funding: [U].

**Spendee (CZ / BudgetBakers)**
- Price: Basic free, Plus and Premium paid. Premium $5.99/month or $35.99/year (aggregator; US App Store listing shows the same, per search summary) [U]. Plus $1.99/month or $14.99/year (conflicting) [U].
- Platforms: iOS and Android apps; Google Play listing not checked [U].
- Bank sync: Premium feature; coverage varies by bank (search summary) [U].

**Wallet by BudgetBakers (CZ)**
- Price: Free to use; Premium monthly, yearly, lifetime, "prices shown in app" (BudgetBakers support, **primary**). Third-party figures: Premium from $5.99; lifetime $29.99 to $49.99 (aggregators, September 2026) [U].
- Platforms: iOS, Android and Web (BudgetBakers support, **primary**). Google Play listing: 4.6 stars from about 387,000 reviews (Finder) [U for current count].
- Bank sync: Premium, across 20+ countries per BudgetBakers [U]; coverage per country not verified.

### 2.4 Canada, Australia and New Zealand

**PocketSmith (NZ)**
- Price: conflicting. One aggregator: Foundation from $9.99/month or $14.95/month; Flourish $16.66 or $24.95; Fortune $26.66 or $39.95 (monthly vs annual) [U]. Free tier: Foundation with 2 accounts, 12 budgets, 2 dashboards (aggregator, citing the plans page) [U].
- Trial: 30 days on paid plans (review site) [U]. Family-member discount (PocketSmith help centre) [U].
- Currency: no AUD, NZD or CAD pricing found [U].
- Platforms: mobile app status not checked [U].

**Frollo (AU)**
- Price: consumer app free, no ads, no in-app purchases (aggregator; App Store listing) [U]. Business open-banking platform: "talk to sales" (G2 / Fitgap aggregators) [U].
- Bank data: **Consumer Data Right (CDR) open banking** (App Store listing). I did not find a Basiq connection; search returned nothing on Basiq [U].
- Platforms: Android app launched alongside iOS (IBS Intelligence headline "Frollo brings open banking to Android in Australia") [U for date].
- Corporate: launched 2020; part of the NextGen group (savings.com.au, company page); May 2026: Volt partnered with Frollo to launch a BaaS app (FF News) [U for detail].

**WeMoney (AU / NZ)**
- Status: WeMoney's help centre says it is available in Australia (undated page) [U]. Capterra lists both AU and NZ (2026 listing) [U]. **I found no closure report.** Zip's New Zealand exit (from 16 August 2026) and Zip's Pocketbook closure are unrelated and should not be read as WeMoney news (1news.co.nz 2026-07-17; Zip help centre).
- Price / platforms / funding: [U].

---

## 3. The Mint shutdown and where its users went

| Fact | Value | Source |
|---|---|---|
| Announced | November 2023 | Bloomberg, 2023-11-01 (search result) |
| Access ended | 23 March 2024 (Mint live until 24 March 2024) | Engadget (search result) |
| Mint users (2021 estimate) | ~3.6 million active | TechCrunch 2023-11-02; NBC Miami (search results) |
| Credit Karma user base (Monarch's estimate) | ~130 million US users | Monarch blog, self-interested [U] |
| Migration to Credit Karma | Balances, net worth, 3 years of transactions; **no budgets** | Search result summary, NBC Miami |
| Monarch uplift | TechCrunch reports a bump; no figure | TechCrunch 2023-11-02 |
| Intuit's own view (April 2024) | "Better than expected" | Bloomberg, 2024-04-10 |
| Migration count | **Not public** [U] | — |

---

## 4. Feature matrix against Rekhon

Legend: Y = yes, N = no, P = partial, U = unverified in this run.

| Feature | Rekhon | YNAB | Monarch | Copilot | Rocket Money | Simplifi | Empower | Lunch Money | Tiller | PocketGuard | Goodbudget | Actual | Firefly III | Emma | Snoop | Finanzguru | Wallet | Frollo | PocketSmith |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Native Android app | Y | Y | Y | **N** | U | U | U | Y | N (Sheets) | U | Android roundups | U (web/PWA) | N (self-host web) | U | U (Android presumed) | U | Y | Y | U |
| Free to use tier | Y (no subscription stated in README) | N | N | N | Y | N | Y (dashboard) | N | N | Y (limited) | Y | Y | Y (self-host) | Y | Y | Y | Y | Y | Y (limited) |
| Automatic bank sync | **N** | Y | Y | Y | Y | Y | Y | Y (Plaid) | Y (Tiller Feeds) | Y | N | P (hosted) | P (connectors) | Y (Open Banking) | Y (Open Banking) | Y | Y (Premium) | Y (CDR) | Y |
| Bank credential sharing | **None** | U | U | U | Plaid (U) | U | U | Plaid (U) | None | None | None | None | None | Open Banking (no credentials to app) | Open Banking | U | U | CDR | U |
| Open source | **AGPL-3.0** | N | N | N | N | N | N | N | N | N | N | **MIT** | **AGPL-3.0** | N | N | N | N | N | N |
| Self-host option | N | N | N | N | N | N | N | N | N (Sheets) | N | N | Y | Y | N | N | N | N | N | N |
| Works fully offline | **Y (stated)** | P | N | N | N | N | N | N | N | N | P | P (local-first) | N | N | N | N | P | N | N |
| No account needed | **Y** | N | N | N | N | N | N | N | Google account | N | N | Y (self-host) | Y (self-host) | N | N | N | N | N | N |
| Multi-currency | U (INR-focused) | U | U | U | U | U | U | Y (per aggregator) | U | U | U | U | U | U | U | U | U | U | U |
| Net worth | Y (11 account types, daily snapshot) | Y | Y | Y | P | Y | Y | Y | Y | P | P | Y | Y | Y | Y | U | U | U | Y |
| Budgets with pace and projection | **Y** | Y (budget-based) | Y | Y | P | Y | U | Y | Y (Sheets) | Y | Y (envelopes) | Y | Y | Y | Y | U | U | U | Y |
| Credit card cycle / utilisation | **Y** | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U |
| Loan amortisation | **Y (to the rupee)** | U | U | U | U | U | Y (advisory) | U | U | U | U | U | U | U | U | U | U | U | U |
| Investments / XIRR | **Y** | U | Y | U | U | Y | Y | U | U | U | U | U | U | U | U | U | U | U | U |
| Receipt OCR on device | **Y (ML Kit)** | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N |
| Bank SMS parsing on device | **Y (India)** | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N |
| Home-screen widget | **Y** | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U |
| Privacy blur | **Y** | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U |
| JSON export | **Y** (JSON archive) | P (CSV/JSON) | U | U | U | U | U | Y (CSV) | Y (Sheets) | U | U | Y (JSON/CSV) | Y | U | U | U | U | U | U |
| Explains each figure (rule + inputs) | **Y** | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N |
| AI features | **On-device only; LLM verbalises only** | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U | U |
| Household sharing | N | Y (6 people, per fincomparelab) | Y (per Sacra [U]) | U | U | U | U | U | U | U | Y | U | Y | U | U | U | U | U | Y (family) |
| Indian banks / UPI / SIP / EPF support | **Y** | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N | N |

Notes on the matrix:
- "N" for Android on Copilot is **primary** (copilot.money/faq).
- "Y (free tier)" for Empower is the dashboard only (aggregator, verified 2026-09-28) [U].
- "Works fully offline" for Rekhon is the README's stated rule (P-04), not a measured test here.
- Cells marked U are gaps in this research, not evidence of absence.

---

## 5. Gaps Rekhon fills in these markets

These are the places an incumbent cannot offer what Rekhon does without a rewrite of its own model.

1. **No bank-credential sharing or aggregator.** Every bank-sync incumbent here (YNAB, Monarch, Copilot, Rocket Money, Simplifi, Empower, Lunch Money, PocketGuard, Emma, Snoop, Finanzguru, Wallet, PocketSmith) routes bank data through an aggregator (Plaid, MX, Finicity, Tink, GoCardless, TrueLayer or Open Banking). Rekhon uses none. The Plaid class action ($58M, final approval July 2022) and the JPMorgan data-fee deal (September 2025) make this a real point, not a theoretical one.
2. **Open source under AGPL.** Among the paid apps in this list, only Actual (MIT) and Firefly III (AGPL-3.0) are open source. Both are self-hosted web apps; neither is an Android-first, offline, native consumer app. Rekhon is the only one with AGPL source plus a native Android client plus no server.
3. **Android quality where Copilot has none.** Copilot Money is iPhone, iPad, Mac and web only (**primary**). Monarch and YNAB have Android apps but I have not assessed their quality [U]. The Copilot gap is the clearest single opening.
4. **No bank-connection breakage.** Plaid reconnection failures are a recurring user complaint (Trustpilot reviews, unsourced analysis); Rekhon has nothing to break. This is anecdotal, so it is a hypothesis to test, not a claim.
5. **Explainable numbers.** No incumbent in this list says it shows the rule and inputs behind every figure. Monarch and YNAB show results without a rule trace in what I checked [U]. "Show the work" is the most distinctive product claim in the README.
6. **Privacy by construction, not by policy.** Incumbents' privacy depends on their privacy policy and their subprocessors. Rekhon's claim can be checked from the source (AGPL), which none of the closed apps offer.
7. **Stable pricing.** The YNAB price history ($84 to $99 to $109, with a silent renewal increase reported by one aggregator) and Simplifi / PocketGuard price disagreement across sources are the pattern Rekhon can avoid: no subscription in the README [U on whether it will stay free].
8. **Post-Money Dashboard and post-Moneyhub gap in the UK.** Two of the main UK budgeting apps have closed or are closing. Rekhon is not UK-specific, so this is a gap only for UK users who need GBP and UK bank formats, which Rekhon does not yet support.

---

## 6. Gaps Rekhon has in these markets

1. **No automatic bank sync.** This is the single biggest gap. Every incumbent here except Tiller-without-feeds, Goodbudget and Actual self-host offers it. Rekhon's SMS parser covers India only (per README).
2. **No iOS.** Copilot, Monarch, YNAB, Lunch Money and PocketSmith are on iOS. Rekhon's iOS path is blocked by `Money` in KMP (ADR-0075, per README).
3. **No web.** YNAB, Monarch, Copilot, Lunch Money, Actual, Firefly, Spendee and Wallet all have web access. Rekhon does not.
4. **No USD or EUR tax handling.** Rekhon is INR-first. Incumbents do multi-currency and US tax exports (Lunch Money has multi-currency per aggregator; Tiller exports to Sheets). Rekhon does not.
5. **No household sharing.** YNAB (six-person sharing per aggregator), Monarch (household option per Sacra), Goodbudget, Firefly, PocketSmith (family plan, help centre) have it. Rekhon is single-device, single-user.
6. **Brand and distribution.** Rekhon has no user count, no funding and no store presence that I could verify. The incumbents report user counts or funding (Monarch $75M Series B; Finanzguru 1.5M users in 2023). Rekhon reports none.
7. **Cost of the privacy model.** Offline-first means no cloud backup. The README says backup is the user's responsibility. Incumbents sync across devices; Rekhon cannot.
8. **Bank-SMS parsing is India-only.** For UK, US, EU, AU users there is no SMS path and no bank feed.

---

## 7. Segments most likely to switch

Ranking is my judgement from the evidence above, not a measured market. Each segment names the evidence.

1. **Android users who want Copilot-class polish and cannot get Copilot.** Copilot is iOS/Mac/Web only (**primary**). Most underserved US premium-budgeting Android users are a direct target. Evidence needed: how many Android users searched for Copilot alternatives [U].
2. **YNAB price refugees.** YNAB is $109 a year or $14.99 a month (**primary**), and it raised prices in 2024 (aggregator history). A June 2026 redesign complaint is reported (mwm.ai) [U]. Rekhon's annual cost is zero; that is the switch argument.
3. **Privacy-conscious users who left Mint's ad-funded model.** Mint's free, ad-funded model ended in March 2024 (Bloomberg). Users who stayed on Credit Karma or moved to Monarch are not necessarily privacy users. Those who want no account and no server are a distinct pool.
4. **UK users who lost Money Dashboard (2023) and Moneyhub (closing August 2026 per aggregators [U]).** They have shown they will change apps after a closure. Rekhon is not UK-ready (GBP, UK bank SMS format and Open Banking not supported), so this segment is a later target.
5. **FOSS and self-hosting users.** Firefly III (AGPL-3.0, about 23k stars) and Actual (MIT, about 28k stars) show a large audience for open-source finance tools. Rekhon's AGPL and no-server model fits, but it is Android-only and has no web, so this segment wants a native app with no self-hosting step. Evidence of overlap [U].
6. **Indian diaspora in the US, UK, Canada and Australia.** Rekhon's INR, lakh/crore formatting, SIP, EPF, PPF, NPS and UPI support have no equivalent among the incumbents here. This is the most distinctive segment, but the diaspora's bank data is outside Rekhon's SMS parser, so it is a manual-entry and multi-currency audience. Size of this segment [U].

Segments I did not rate highly: EU bank-sync users (Finanzguru, Bankin' and Wallet are entrenched with Open Banking and free tiers); AU / NZ users (Frollo is CDR-based and free; PocketSmith and WeMoney are established).

---

## 8. Items to re-verify before publishing

- Moneyhub end-of-service page returned 404 on fetch; the 14 August 2026 date rests on aggregators.
- Monarch, Copilot and YNAB Android quality were not tested.
- Rocket Money FTC status: sources conflict; check ftc.gov.
- Outbank insolvency date: not confirmed.
- Linxo 2025 closure: not found.
- WeMoney status: no closure report, but the source is undated.
- Plaid settlement payout per person: not found.
- Monarch user count, YNAB user count, Lunch Money pricing: not found or conflicting.
- Empower data-sharing policy: not checked.
- Snoop sale: unconfirmed "acquired" tag from one data aggregator.
- All aggregator-only prices.

## 9. Sources (primary pages fetched or checked)

- YNAB pricing: https://www.ynab.com/pricing (fetched 2026-11-28)
- Copilot Money FAQ: https://www.copilot.money/faq (fetched 2026-11-28)
- Monarch pricing: https://www.monarch.com/pricing (fetched 2026-11-28)
- Bloomberg, Mint shutdown went better than expected: https://www.bloomberg.com/news/articles/2024-04-10/intuit-s-shutdown-of-mint-has-gone-better-than-thought-ceo-says (fetch returned summary only; date 2024-04-10 from URL)
- Wallet by BudgetBakers support: https://support.budgetbakers.com/hc/en-us/articles/7151349344018 (search result, not fetched)
- Moneyhub end-of-service: https://moneyhub.com/app-end-of-service-announcement (fetch HTTP 404; search snippets only)
- Lieff Cabraser, Plaid final approval: https://www.lieffcabraser.com/2022/07/final-approval-granted-to-58-million-settlement-in-plaid-consumer-privacy-lawsuit/ (search result, 2022-07)
- Money Dashboard closure: https://moneytothemasses.com/news/money-dashboard-to-close-all-accounts-from-31st-october-2023 (search result, 2023)
- Monarch Series B: https://www.pymnts.com/?p=2706012 (search result, 2025-05)
- Copilot Series A: https://copilot.money/series-a (search result, 2024-03)
- Finanzguru round: https://prnewswire.com/news-releases/finanzguru-raises-13-million-in-new-funding-led-by-scor-ventures-and-paypal-ventures-301789428.html (search result, 2023-04)
- Emma seed: https://techcrunch.com/?p=1953647 (search result, 2020-03)
- Snoop Series A: https://ibsintelligence.com/ibsi-news/snoop-secures-15-million-series-a-funding-another-victory-for-open-banking (search result, 2021)
- Outbank insolvency: https://www.mobiflip.de/outbank-stellt-insolvenzantrag/ (search result, date not shown)
- Outbank 1822direkt FinTS: https://help.outbankapp.com/en/kb/articles/1822direkt-fints-zalungen-zum-16092025-eingestellt (search result, 2025-09)
- Mint closing (NBC Miami): https://www.nbcmiami.com/news/business/money-report/budgeting-app-mint-is-shutting-down-to-the-disappointment-of-loyal-users-this-is-the-peril-of-relying-on-free-services/3153432/ (search result)
- Tech.eu Moneyhub wind-down: https://tech.eu/2025/02/14/moneyhub-scraps-d2c-app-over-30-jobs-reported-to-be-axed/ (search result, 2025-02-14)
- Firefly III stars (Star History): https://www.star-history.com/firefly-iii/firefly-iii/ (search result, 2026-04-19)
- Actual Budget GitHub: https://github.com/actualbudget/actual (search result)
- Frollo Android launch: https://ibsintelligence.com/ibsi-news/frollo-brings-open-banking-to-android-in-australia-with-new-budgeting-app/ (search result)
- Tiller Feeds listing: https://workspace.google.com/marketplace/app/tiller_money_feeds/417666986289 (search result)
- Lunch Money Plaid / mobile: https://support.lunchmoney.app/miscellaneous/mobile-app (search result)
- Plaid JPMorgan fee deal: https://www.paymentsjournal.com/plaid-agrees-to-pay-jpmorgan-chase-fees-to-access-data/ (search result, 2025-09)
- EPIC CFPB complaint (Rocket Money): https://epic.org/documents/epic-cfpb-complaint-rocket-money/ (search result, 2022)
