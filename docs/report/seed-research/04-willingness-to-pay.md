# Rekhon: Willingness to Pay and Pricing Hypothesis

Research date: 2026-11-28. Product: Rekhon, an offline-first, open-source (AGPL-3.0 plus commercial licence) Android personal-finance app for India.

## How to read this file

- **Verified** means the figure was read from a page fetched on 2026-11-28 or is quoted from a search snippet that names its source and date.
- **Secondary** means a reseller, aggregator, competitor blog or news site reported the figure. Check it before relying on it.
- **Unverified** means no reliable source was found. These are gaps, not numbers.
- Nothing below is an invented number. Where a model needs an input that no source gives (for example, the paid-conversion rate for Rekhon itself), the input is labelled as a scenario assumption.
- Rupee figures for foreign-currency prices are not converted, because no FX source was checked.

---

## 0. Headline findings

1. **Google Play takes 15% on auto-renewing subscriptions in India.** The Play fee page places India in the "remaining markets" tier, where the rate is 15% regardless of revenue. The 10% + 5% tier applies only to Australia, the EEA, Japan, the UK and the US. Source: https://support.google.com/googleplay/android-developer/answer/112622?hl=en (accessed 2026-11-28, verified). The page gives no India-specific effective date for the 2026 fee changes.
2. **Indian app-spend is growing but small per download.** Sensor Tower reports India app consumer spending of $345M in Q2 2026, up 35% year on year. Revenue per download in India is "a small fraction" of the US figure of about $4.60. Source: https://techcrunch.com/2026/07/31/india-is-starting-to-pay-for-apps-not-just-download-them/ (dated 2026-07-31, secondary, citing Sensor Tower). No per-user or per-payer figure for India was found.
3. **Rs 99 per month is the price anchor Indian users already see.** Google Play Pass launched in India at Rs 99/month, with an annual plan at Rs 889 to Rs 899 (sources disagree). Apple Arcade is Rs 99/month in India. Source: https://blog.google/intl/en-in/products/platforms/google-play-pass-now-india-enjoy-1000-apps-and-games-without-ads-or-app-purchases/ and the coverage at https://www.siasat.com/google-play-pass-arrives-in-india-for-rs-99-a-month-2283153 (launch Feb 2022, verified as launch coverage, prices may be out of date).
4. **Money Manager (Realbyte) charges Rs 99 once in India to remove ads.** This is from a competitor's blog, not the Play listing. Source: https://pocketclear.app/blog/pocket-clear-vs-money-manager.html (dated October 2026, secondary, unverified against the store).
5. **The closest open-source analogues use donations, not paywalls.** Actual Budget takes donations through Open Collective, limited to operating costs. Bitwarden and Obsidian sell paid tiers on top of a free or open core. Obsidian's core app is free without limits, and its paid add-ons are Sync and Publish.
6. **Conversion benchmarks are for subscription apps, not free open-source tools.** RevenueCat's median download-to-paid rate at day 35 is 2.1% for freemium apps and 10.7% for hard paywalls. For the India and SE Asia user geography it is 0.7%. None of these benchmarks is measured on an offline, no-ads, open-source app.
7. **No verified segment-size data exists for metro salaried workers, small-business owners or privacy-conscious users.** Only the gig-worker and NRI counts below have a source, and both are dated or secondary. The segment section marks what is missing.

---

## 1. Indian consumers: willingness to pay for apps and subscriptions

| Item | Figure | Date | Source | Status |
|---|---|---|---|---|
| India app consumer spend, Q2 2026 | $345M, +35% YoY | Q2 2026 (article 2026-07-31) | https://techcrunch.com/2026/07/31/india-is-starting-to-pay-for-apps-not-just-download-them/ (citing Sensor Tower) | Secondary |
| Non-gaming share of India app revenue, H1 2026 | 68%, up from 58% three years earlier | H1 2026 | same | Secondary |
| Revenue per download, India | "a small fraction" of US (~$4.60) | Q2 2026 | same | Secondary, no India number |
| Share of Indian users who pay for online content | "a majority" | Survey Sept 2024 to Sept 2025, about 3,000 mobile users | https://investgame.net/news/pdf/lumikai-s-2025-consumer-research-report-swipe-before-type-how-indians-watch-listen-play-pay/ (Lumikai "Swipe Before Type", 2025) | Secondary; Lumikai is a gaming-focused VC, so the sample may skew to gaming |
| Users with 3 or 4 active subscriptions | "at least 40%" | same | same | Secondary |
| Users on UPI Autopay | 22% | same | same | Secondary |
| Preference for monthly vs annual plans | Users "considerably prefer" monthly | same | same | Secondary |
| Paid music subscriptions in India | 14M at end-2025; 28-30M by 2028 | 2026 release | https://www.exchange4media.com/media-others-news/only-14-million-indians-pay-for-music-despite-near-universal-streaming-ey-imi-report-156672.html (EY-IMI) | Secondary; a sanity check that paid subscriptions are still a minority behaviour |
| Subscription penetration (share of smartphone users with any paid app) | Not found | | Statista has a July 2025 survey but figures are paywalled: https://www.statista.com/statistics/1623125/india-subscriptions-purchased/ | Unverified |
| Average app spend per user, India | Not found | | | Unverified |

### Price points observed in India

| Product | Price (INR) | Period | Date | Source | Status |
|---|---|---|---|---|---|
| Google Play Pass | 99 | per month | Launch Feb 2022 | https://blog.google/intl/en-in/products/platforms/google-play-pass-now-india-enjoy-1000-apps-and-games-without-ads-or-app-purchases/ | Verified (launch price, may be out of date) |
| Google Play Pass, annual | 889 or 899 | per year | Launch Feb 2022 | https://www.siasat.com/google-play-pass-arrives-in-india-for-rs-99-a-month-2283153 | Sources disagree |
| Apple Arcade | 99 | per month | 2022 (per the same coverage) | same | Secondary |
| Money Manager ad removal | 99 | one-time per platform | Oct 2026 | https://pocketclear.app/blog/pocket-clear-vs-money-manager.html | Secondary, competitor source |
| Credit card app-feature examples | Not used here | | | | |

### UPI Autopay and recurring payments

- RBI's "Digital Payments: E-mandate Framework, 2026" (circular reference RBI/DPSS/2026-27/396, dated 2026-04-21, as reported) sets a no-OTP limit of Rs 15,000 per recurring debit. Payments above Rs 15,000 need a separate authentication. Insurance premiums, mutual fund subscriptions and credit card bill payments have a Rs 1 lakh threshold. Source: https://www.businesstoday.in/personal-finance/news/story/rbi-caps-recurring-payments-at-rs15000-without-otp-under-new-e-mandate-framework-526759-2026-04-21 (news coverage, secondary). The RBI master direction was not read directly.
- **Effect on Rekhon:** any plan at or below Rs 15,000 per recurring debit runs without a repeat OTP, so a yearly plan under this limit is not blocked. Rekhon's prices sit far below the limit in every hypothesis in section 5.

### Google Play fees, India

| Item | Figure | Source | Status |
|---|---|---|---|
| Auto-renewing subscriptions, India (remaining markets) | 15%, regardless of revenue | https://support.google.com/googleplay/android-developer/answer/112622?hl=en (accessed 2026-11-28) | Verified on the page; it does not give a date for India |
| Auto-renewing subscriptions, US, UK, EEA, Japan, Australia | 10% + 5% billing fee (new and existing installs) | same | Verified; effective June 30 2026 (US/EEA/UK) and Sept 30 2026 (AU/JP) |
| Non-recurring products, remaining markets | "15% or lower" for eligible developers | same | Verified |
| Alternative billing, India | Fee reduced by 4% | same | Verified; rules not checked |
| Google's own India fee statement | About 3% of Indian developers sell digital goods and pay a fee | https://blog.google/intl/en-in/products/platforms/sustaining-google-play-as-a-valuable-partner-to-indias-app-ecosystem/ | Secondary; not read in full |

The earlier search summary said "15% on new installs and 20% on existing installs" for India. That figure applies to non-recurring products in the five named regions. It is not the India subscription rate. The subscription rate in India is 15%.

### Sachet pricing

- Rs 99 is the most common low price point in the sources above (Play Pass, Apple Arcade, Money Manager ad removal). This is a pattern in the cited examples, not a measured willingness-to-pay curve.
- No 2025 or 2026 India study on Rs 99 app purchases was found. **Unverified.**

---

## 2. What finance apps charge

Prices are in the currency shown. "Secondary" means an aggregator, coupon site or competitor reported the figure.

| App | Model | Price | Period / date | Source | Status |
|---|---|---|---|---|---|
| **INDmoney** | Broker app, optional premium | No premium price found | | https://www.chittorgarh.com/brokerage_charges/indmoney/182/ (charges page, March 2026 per snippet) | Unverified. Trading charges (Rs 20 per F&O order) are not a subscription price |
| **ET Money Genius** | Premium membership | Launch: Rs 249/month. Launch promo: Rs 49/month. Undated coupon listings: Rs 99/month and Rs 149/year | Launch date not confirmed | https://www.mediainfoline.com/special/et-money-opens-complete-access-to-genius-a-premium-membership-service-that-delivers-personalized-investing-intelligence (launch coverage); coupon pages are unreliable | Launch price verified as launch coverage; current price unverified |
| **Kuvera** | No paid tier found | None on homepage | Fetched 2026-11-28 | https://kuvera.in/ | Verified only that no paid tier is on the homepage |
| **Jupiter (Jupiter Pro)** | Paid tier, maybe | Rs 199 (one aggregator); another aggregator suggests Pro is free via partner account | Greek aggregator says verified 2026-03-16 | https://subger.com/en/service/jupiter-money | Conflicting; unverified |
| **Fi Money** | Not found | | | | Unverified |
| **CRED** | Membership and card | Sovereign (invite-only): fee not disclosed. IndusInd RuPay card: Rs 499 + GST from year 2, first year free (one aggregator) | Sept 2025 launch coverage; fee from CardAdvisor | https://cardadvisor.in/cards/cred-sovereign ; https://yourstory.com/2025/09/cred-rolls-out-indusind-rupay-credit-card-adds-fds-and-digital-gold | Card fee secondary; Sovereign fee unverified |
| **Money Manager (Realbyte)** | Free with ads, in-app purchases | Ad removal: Rs 99 one-time (India). US: $5.99 one-time; 1-year subscription $19.99; 1-month $2.49 (Apple US) | Oct 2026 | https://pocketclear.app/blog/pocket-clear-vs-money-manager.html ; https://apps.apple.com/us/app/id564730202 | India price secondary, US price on App Store (date of fetch not recorded) |
| **Wallet by BudgetBakers** | Premium | India price not found; the pricing page returned 404 on 2026-11-28 | | https://www.budgetbakers.com/pricing | Unverified |
| **YNAB** | Subscription, 34-day trial | $14.99/month; $109/year ($9.08/month) | Copyright 2026; no price-as-of date | https://www.ynab.com/pricing (fetched 2026-11-28) | Verified on page |
| **Monarch Money** | Subscription | Core: $14.99/month or $99.99/year. Plus: $199.99/year. No free tier listed. Promo code BF2026: 50% off Core annual, first year | Promo date not stated | https://www.monarch.com/pricing (fetched 2026-11-28) | Verified on page |
| **Copilot Money** | Subscription, iOS/web, no Android | $13/month or $95/year. 30-day trial | Undated | https://www.thepricer.org/how-much-does-copilot-money-cost/ and https://getfinny.app/blog/copilot-money-pricing-2026 | Secondary, aggregator; check copilot.money |
| **Rocket Money** | Freemium, pay-what-you-want Premium | Premium: typically $7 to $14/month (pay what you think is fair); Premium+: $15/month. Bill negotiation takes 35% to 60% of first-year savings | Undated | https://www.rocketmoney.com/learn/personal-finance/how-much-does-rocket-money-cost (vendor page); aggregator via https://toolradar.com/compare/copilot-money-vs-rocket-money | Secondary; the range is from search summary, not checked on the vendor page |

### Notes on the table

- The only fetched, dated, official pricing pages in this section are YNAB and Monarch. Both are USD. Their prices are a useful ceiling for a US-first finance product, not for India.
- Every India-specific finance-app price above is either a launch price, a coupon, or an unverified aggregator figure. **No official, current INR price was verified for ET Money Genius, INDmoney, Jupiter, Fi or Wallet.** These should be checked in the apps directly before the pricing decision is final.

---

## 3. Segments

Size, pain, WTP and evidence. "Gap" means no verified figure was found.

### 3.1 Young salaried tech workers in metros

- **Size:** Gap. No verified count of salaried tech workers in India's metros was found in this research.
- **Pain:** Multiple bank accounts, credit cards, SIPs and an employer ESOP or RSU plan. Tracking this across apps is a real problem, which is why the existing finance apps above are used. (Pain is inferred from product category, not measured.)
- **WTP evidence:** Monarch and YNAB charge about $99 to $110 per year in USD. Bitwarden Premium is $19.80 per year. These prices show that paid personal-finance and password tools exist in the USD market. They do not show Indian willingness to pay.
- **WTP range (hypothesis):** Rs 0 to Rs 999 per year. Basis: the Rs 99/month and annual-plan anchors above, and the offline and privacy positioning.

### 3.2 Freelancers and gig workers

- **Size:** NITI Aayog (June 2022) estimated 7.7 million gig workers in 2020-21, 1.5% of the workforce, and projected 23.5 million by 2029-30. Source: https://indbiz.gov.in/indias-gig-economy-to-have-23-5-million-workers-by-2029-30-niti-aayog/ (2022-06-27 release). The projection is from 2022 and has not been checked against a later count. **Dated; no 2025 figure found.**
- **Pain:** Irregular income, GST and tax-filing deadlines, and invoicing. Receipts and business-expense categorisation matter. (Inferred; not measured.)
- **WTP:** Gap. Freelancers are the most likely group to pay for a tax-ready export, but no WTP data was found.
- **WTP range (hypothesis):** Rs 999 to Rs 2,999 per year if a tax or invoice feature is included. This is untested.

### 3.3 Small-business owners

- **Size:** Gap. No verified count was found in this research.
- **Pain:** Business and personal money mixed in one account. Outside Rekhon's current scope, which covers personal finance.
- **WTP:** Gap. Rekhon's current feature set does not target this segment. Treat as out of scope until validated.

### 3.4 NRIs

- **Size:** Secondary, MEA estimate of about 35.4 million overseas Indians, including 15.85 million NRIs and 19.57 million PIOs. Reference date: MEA annex dated January 2025, cited through secondary sources. Source: https://mea.gov.in/population-of-overseas-indians.htm (page exists; figures not read on the page). Sources disagree on totals (34.3M to 35.4M).
- **Pain:** Managing Indian bank accounts, NRE/NRO accounts, FX, and property and investments in India from abroad. The Rekhon feature set (multi-currency, property, investments with XIRR) partly addresses this, but no evidence of NRI demand for Rekhon was found.
- **WTP:** Gap. NRIs have a higher income than the average Indian user, but no source quantifies their app spend.
- **WTP range (hypothesis):** Same as 3.1. Not separately priced in the v1 hypothesis.

### 3.5 Families and households

- **Size:** Gap. No verified household count with shared-finance needs was found.
- **Pain:** Shared budgets across spouses, joint expenses, and elders' accounts. Rekhon is single-device and has no sync, so this segment is poorly served by the current design.
- **WTP evidence:** Bitwarden Families is $47.88 per year for up to 6 users; Monarch and YNAB do not list a family tier. This is a benchmark for multi-user pricing, not an Indian figure.
- **WTP range (hypothesis):** Rs 1,499 to Rs 2,999 per year for a household tier, only once a multi-user design exists. Not in v1.

### 3.6 Privacy-conscious users

- **Size:** Gap. No verified figure.
- **Pain:** Distrust of apps that read SMS and upload bank data. Rekhon's core claim is that nothing leaves the phone.
- **WTP evidence:** Bitwarden (open source, self-hostable) and Proton (paid privacy products) show that users pay for privacy tools. Proton Unlimited is $12.99/month per Gizmodo, with a page dated November 2026 (secondary, not verified on proton.me). Proton's INR prices were not verified. Standard Notes and Firefly III pricing pages were not readable (404 and 403).
- **WTP range (hypothesis):** Rs 999 to Rs 1,999 per year, or a lifetime purchase. The most likely buyers are the ones who will also donate.

---

## 4. Monetisation models for an open-source, offline app

| Model | Example | Evidence | Fit for Rekhon |
|---|---|---|---|
| **Freemium feature gating** | Bitwarden (Premium $19.80/yr, self-host free), Obsidian (core free; Sync $4/mo annual; Publish $8/mo annual; Commercial $50/user/yr) | Bitwarden: https://bitwarden.com/pricing/ (fetched 2026-11-28, undated). Obsidian: https://obsidian.md/pricing (fetched 2026-11-28). Obsidian says core use is "free without limits" and paying for a commercial licence is not required | Strong. A gate around convenience features (not privacy features) matches both. Rekhon has no sync server, so any paid sync must be a separate design decision |
| **One-time purchase** | Money Manager ad removal Rs 99 (one-time per platform) | Pocket Clear page, Oct 2026 (secondary) | Good for a "supporter" or lifetime unlock. Works without a server |
| **Donations / sponsorship** | Actual Budget (Open Collective, $5/month Bronze tier; operating costs only; balance about $36,837 in July 2026) | https://opencollective.com/actual (page snapshot, July 2026 receipt); funding policy at https://actualbudget.org/docs/contributing/leadership/funding (fetched 2026-11-28). An ecosyste.ms mirror lists 99 donations totalling about $8,794 (undated snapshot) | Realistic as a supplement. Actual's total is for a project with a large user base; Rekhon's size is unknown |
| **Firefly III sponsorship** | Not verified | Sponsors page returned 403 | Gap. Check manually |
| **GnuCash / Money Manager Ex** | Not verified | Not searched in this session | Gap |
| **B2B2C** | No finance example verified | | Not recommended for v1. Requires a server or partner integration, which conflicts with P-01 and P-04 |
| **Employer wellness** | No source found | | Not recommended for v1. Requires financial data exchange with an employer, which conflicts with the privacy rule |
| **Paid CA or tax-filing tie-in** | No source found | | Possible later. A referral or export to a CA is an option that keeps data on device; no revenue data was found |

### Open-source plus paid products: observed patterns

- **Bitwarden:** open-source core, self-host option, paid individual and family plans at $19.80 and $47.88 per year. The page says self-hosting is a feature of the paid tiers. (Fetched 2026-11-28.)
- **Obsidian:** free core with no paywall on the app itself. Paid add-ons are Sync and Publish, with 40% off for students, faculty and nonprofit staff. (Fetched 2026-11-28.)
- **Standard Notes, Proton, Actual Budget, Firefly III:** pricing or sponsorship pages could not be read in this session (Standard Notes 404, Firefly III 403). Proton's Unlimited plan price is a secondary source (Gizmodo, Nov 2026). Not verified.

---

## 5. Pricing hypothesis

### 5.1 Tiers (proposed, to be validated)

| Tier | Price (INR, proposed) | What it includes |
|---|---|---|
| **Free** (Rekhon Core) | Rs 0 | The whole privacy and core engine: accounts, transactions, budgets, net worth, on-device receipt OCR, SMS parsing (with consent), XIRR, the rulebook, export and import, backup and restore, home widget, privacy blur. Never paywalled |
| **Supporter** | Rs 149 per year, or pay-what-you-want donation | Free core plus a supporter badge, early access to builds, and a donation channel. No feature gate |
| **Pro** | Rs 999 per year, or Rs 2,499 lifetime | Advanced reports (multi-year cash-flow forecast, scenario simulator, tax-year summaries for filing), extended export formats (CSV, XLSX, PDF statements), multiple profiles, custom rulebook packs, larger investment and loan detail views |

Design rules for the paywall:

- **Never gate privacy or safety features.** Consent controls, the privacy blur, the app lock, the SQLCipher database, and the export of the user's own data stay free. Gating any of these would contradict P-01 and P-07.
- **Never gate the offline core.** P-04 means every core feature must work in airplane mode, so Pro features must also work offline.
- **Never make a number harder to check for paying users.** P-02 (show the work) applies equally to Pro. The rule that fired must be visible on every tier.

### 5.2 Price-point rationale

| Price | Anchor | Source |
|---|---|---|
| Rs 149/year | Below Rs 99/month Play Pass by a wide margin; close to the Rs 99 one-time anchor | Section 1 |
| Rs 999/year | About 2.5 to 3 times Play Pass's monthly price for the year. Lower than YNAB or Monarch in USD terms (not converted) | Section 2 |
| Rs 2,499 lifetime | Roughly the value of two years of Pro. Matches the one-time pattern of Money Manager's ad removal, scaled up for a full feature set | Section 1 and 4 |

These anchors are reasoning, not measured willingness to pay. They are the first thing the validation plan in 5.5 must test.

### 5.3 Expected conversion and ARPU

| Metric | Value | Source and status |
|---|---|---|
| Download-to-paid, day 35, freemium, median | 2.1% | RevenueCat State of Subscription Apps 2026: https://www.revenuecat.com/state-of-subscription-apps-2026/ (fetched 2026-11-28; page targets 2025 metrics; sample is subscription apps, not open-source tools) |
| Download-to-paid, day 35, hard paywall, median | 10.7% | same. Not applicable: Rekhon has no hard paywall |
| Download-to-paid, day 35, user geography IN/SEA | 0.7% (top quartile 1.9%) | same |
| Trial-to-paid, IN/SEA | 15.2% | same. Not applicable: Rekhon has no trial in the hypothesis |
| Median yearly plan price, 2025 | $34.80 (up from $31.60) | same |
| Yearly RLTV per payer, IN/SEA by developer HQ | $14 | same; page notes internal inconsistencies |

The RevenueCat page reports conflicting figures for the same metric in some places (for example, North America download-to-paid is 2.56%, 2.6% or 2.8% in different sections). The table above uses the figures as stated in one section each.

**Scenario assumption for Rekhon (not a benchmark):** paid share of active users of 0.7% (the IN/SEA low) and 2.1% (the global freemium median). These two bounds bracket the scenarios in 5.4.

**ARPU hypothesis:** Rs 999 per payer per year gross. Net of the 15% Google fee: Rs 849 per payer per year. GST and any payment-processing costs are not modelled.

### 5.4 Revenue model

Assumptions (all labelled):

- Users = monthly active users on Android (not installs).
- Blended price = Rs 999 per payer per year, sold through Google Play.
- Net per payer = Rs 849 after the 15% fee (verified fee, section 1).
- Paid share = 0.7% and 2.1% (benchmark-derived scenario bounds, section 5.3).
- No Supporter donations, no lifetime sales, no GST, no tax, no costs.
- Off-Play distribution (F-Droid, direct APK) is excluded, which means Play-fee-free revenue is excluded too.

| Active users | Paid share | Payers | Net revenue per year (Rs) |
|---|---|---|---|
| 10,000 | 0.7% | 70 | 59,430 |
| 10,000 | 2.1% | 210 | 1,78,290 |
| 100,000 | 0.7% | 700 | 5,94,300 |
| 100,000 | 2.1% | 2,100 | 17,82,900 |
| 1,000,000 | 0.7% | 7,000 | 59,43,000 |
| 1,000,000 | 2.1% | 21,000 | 1,78,29,000 |

Arithmetic check: payers times Rs 849. For example, 2,100 times 849 is 17,82,900.

**Reading the table:** at 10,000 users the revenue is under two lakh rupees a year, which covers little beyond a Play developer account and domain costs (cost figures not researched). The model is only meaningful if the user count is reached through organic or community growth. No source gives a realistic user count for an offline, open-source finance app in India, so the 1 million row is a sensitivity test, not a forecast.

### 5.5 Validation plan

1. **Van Westendorp price sensitivity meter.** Four questions: at what price is the product too cheap to trust; a bargain; getting expensive; too expensive. Plot the cumulative curves; the intersections give the acceptable range. Method origin: Peter Van Westendorp, 1976. Extension by Newton, Miller and Smith (1993) adds a purchase-intent question. Sources: https://en.wikipedia.org/wiki/Van_Westendorp%27s_Price_Sensitivity_Meter ; https://www.surveymonkey.com/learn/market-research/van-westendorp-price-sensitivity-meter/ (secondary, dated 2021-05-07). Run with at least 100 respondents per segment, Indian smartphone users who track personal finance. Ask the four questions for an annual plan in INR. Note: the method ignores competitor prices, so pair it with the competitor table in section 2.
2. **Fake-door test.** Show the Pro tier on the app's settings screen or in the app store listing, with a "Notify me" button. Measure the tap rate per 1,000 impressions, by segment. Do not take payment. Use the tap rate as the top-of-funnel signal. Tell the user the feature is coming, and do not imply that payment is available.
3. **Landing-page test.** One page for Rekhon Pro with two price options (Rs 999/yr and Rs 2,499 lifetime). Track email signups or pre-order intent at each price. Use paid traffic only if a small test budget is set aside first. This is a method, not a source-backed figure.
4. **Donation test.** A Supporter button linking to Open Collective or UPI. Measure the conversion rate and the median amount. This tests the donation model against the Actual Budget benchmark.
5. **Decision gates.** Proceed to paid Pro only if the fake-door tap rate and the landing-page signups reach a threshold set before the test. The threshold must be written down in advance. No threshold value is proposed here, because no source gives a benchmark for it.

---

## 6. Gaps and next steps

1. **Check the Play Store listings in India** for Money Manager, ET Money and Jupiter, because the INR prices above are secondary.
2. **Read INDmoney's official pricing page** (https://www.indmoney.com/pricing was listed as an official source by a secondary article, not fetched).
3. **Look for a current India subscription-penetration study** beyond the Lumikai survey.
4. **Get segment sizes** for salaried tech workers in metros and for small businesses. No verified source was found.
5. **Check Firefly III, GnuCash and Money Manager Ex** funding pages directly (the Firefly III page returned 403).
6. **Confirm the Google India fee effective date** on the Play Console, since the help page gives none.
7. **Read the RBI master direction** for the e-mandate framework (only news coverage was read).

---

## Sources (all accessed or dated as noted)

- Google Play service fees: https://support.google.com/googleplay/android-developer/answer/112622?hl=en (accessed 2026-11-28)
- RevenueCat State of Subscription Apps 2026: https://www.revenuecat.com/state-of-subscription-apps-2026/ (accessed 2026-11-28)
- Sensor Tower via TechCrunch: https://techcrunch.com/2026/07/31/india-is-starting-to-pay-for-apps-not-just-download-them/ (2026-07-31)
- Lumikai 2025 report coverage: https://investgame.net/news/pdf/lumikai-s-2025-consumer-research-report-swipe-before-type-how-indians-watch-listen-play-pay/ (2025)
- EY-IMI music subscriptions: https://www.exchange4media.com/media-others-news/only-14-million-indians-pay-for-music-despite-near-universal-streaming-ey-imi-report-156672.html (2026)
- Google Play Pass India: https://blog.google/intl/en-in/products/platforms/google-play-pass-now-india-enjoy-1000-apps-and-games-without-ads-or-app-purchases/ (launch, Feb 2022)
- Play Pass coverage: https://www.siasat.com/google-play-pass-arrives-in-india-for-rs-99-a-month-2283153 (Feb 2022)
- Money Manager ad removal (India): https://pocketclear.app/blog/pocket-clear-vs-money-manager.html (2026-10)
- Money Manager US App Store: https://apps.apple.com/us/app/id564730202
- RBI e-mandate (news): https://www.businesstoday.in/personal-finance/news/story/rbi-caps-recurring-payments-at-rs15000-without-otp-under-new-e-mandate-framework-526759-2026-04-21 (2026-04-21)
- NITI Aayog gig workforce: https://indbiz.gov.in/indias-gig-economy-to-have-23-5-million-workers-by-2029-30-niti-aayog/ (2022-06-27)
- MEA overseas Indians: https://mea.gov.in/population-of-overseas-indians.htm (page; figures from secondary sources, MEA annex Jan 2025)
- YNAB pricing: https://www.ynab.com/pricing (accessed 2026-11-28)
- Monarch pricing: https://www.monarch.com/pricing (accessed 2026-11-28)
- Copilot Money (secondary): https://www.thepricer.org/how-much-does-copilot-money-cost/ ; https://getfinny.app/blog/copilot-money-pricing-2026 (undated)
- Rocket Money (vendor): https://www.rocketmoney.com/learn/personal-finance/how-much-does-rocket-money-cost (undated)
- Bitwarden pricing: https://bitwarden.com/pricing/ (accessed 2026-11-28; undated)
- Obsidian pricing: https://obsidian.md/pricing (accessed 2026-11-28)
- Actual Budget funding: https://actualbudget.org/docs/contributing/leadership/funding (accessed 2026-11-28)
- Actual Budget Open Collective: https://opencollective.com/actual (snapshot; July 2026 receipt)
- Actual Budget totals mirror: https://opencollective.ecosyste.ms/collectives/actual (undated)
- ET Money Genius launch coverage: https://www.mediainfoline.com/special/et-money-opens-complete-access-to-genius-a-premium-membership-service-that-delivers-personalized-investing-intelligence (launch date not confirmed)
- Kuvera homepage: https://kuvera.in/ (accessed 2026-11-28)
- Jupiter (aggregator): https://subger.com/en/service/jupiter-money (undated; conflicting)
- CRED Sovereign / card: https://cardadvisor.in/cards/cred-sovereign ; https://yourstory.com/2025/09/cred-rolls-out-indusind-rupay-credit-card-adds-fds-and-digital-gold (Sept 2025)
- INDmoney charges (secondary): https://www.chittorgarh.com/brokerage_charges/indmoney/182/ (March 2026 per snippet)
- Monarch / YNAB / Copilot / Rocket Money comparisons: see table in section 2
- Van Westendorp: https://en.wikipedia.org/wiki/Van_Westendorp%27s_Price_Sensitivity_Meter ; https://www.surveymonkey.com/learn/market-research/van-westendorp-price-sensitivity-meter/ (2021-05-07)
- Proton Unlimited price (secondary): cited in search summary from Gizmodo, dated Nov 2026; not fetched

### Not reached (blocked or 404/403)

- BudgetBakers pricing: 404 on 2026-11-28
- Firefly III sponsors: 403 on 2026-11-28
- Standard Notes pricing: 404 on 2026-11-28
- ET Money (redirected to a linktree page, not followed)
