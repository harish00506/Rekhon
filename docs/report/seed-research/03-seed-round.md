# Rekhon: Seed-Round Analysis (India, consumer PFM + on-device AI)

Prepared: 2026-11-28. Sources accessed via WebSearch on this date unless stated.
Product context read from `README.md` and `docs/PRD.md` (read only; repo not modified).

**Legend**
- **[S]** sourced: figure taken from the cited page or a search-result summary of it.
- **[D]** derived: my arithmetic on sourced inputs. The inputs are cited.
- **[A]** assumption: founder or analyst input, not sourced. Must be validated.
- **[U]** unverified: found only in a secondary, undated or conflicting source, or not found at all.

Caveat on sourcing: most URLs below were seen as search-result snippets, not fully fetched. Where two sources disagree, both are shown. Treat every [U] item as a question to close before it goes into an investor deck.

---

## 0. Summary for the reader

- The market is large in users but thin in willingness to pay. Bottom-up, the salaried, smartphone-owning, Android-using core is roughly 70–100M people [D/A]. The India PFM *software* revenue pool is small: about USD 44.5M in 2025 per one narrow IMARC estimate [S, low confidence].
- Seed funding fell in 2025. Seed-stage fintech funding was about USD 177M for the year, down ~40% [S, Tracxn via Entrepreneur India]. Seed is competitive and concentrated in a small set of top founders.
- The investor list is real and active on the first cheque: Blume, Better Capital, 100X.VC, Antler India, Accel Atoms, Kae Capital, IAN, LetsVenture. Check sizes conflict across sources; see Section 3.
- The biggest structural risk is regulatory, not financial. The "advice" language in the product can pull it into SEBI's investment-adviser perimeter (for a fee). DPDP compliance is due around May 2027. AA integration is designed but not built.
- The PFM graveyard lesson is monetisation. Fi Money's 2026 wind-down followed runway pressure. ET Money monetised through loans and insurance distribution, which is the model Rekhon's "advice, never orders" rule argues against. Walnut is better described as folded into a lending brand than as a shut-down PFM. See Section 5.
- Recommended round: a **USD 400–600K pre-seed/seed** from a micro-VC lead plus angels, not a USD 1M+ institutional seed. Rationale in Section 6.

---

## 1. Market size (India)

### 1.1 Input data

| Input | Value | Status | Source (date) |
|---|---|---|---|
| Total usual-status workers, age 15+ | ~61.6 crore (~616M) | [S] secondary | The Policy Edge on PLFS 2025 — https://www.policyedge.in/p/employment-resilience-plfs-2025-highlights-stability-in-participation-and-rising-formalization (2026) |
| Regular wage/salaried share of workers, 2025 | 23.6% (up from 22.4% in 2024) | [S] | MoSPI PLFS Annual Report 2025 press note — https://www.mospi.gov.in/uploads/latestReleases/latest_release_1774607827733_3e8964a9-268b-4cc9-ad65-cfc8a9e32f08_Press_note_AR_PLFS_2025_23032025_V2.1_26032026_final.pdf (released 2026-03-23) |
| Implied regular salaried workers | ~145M | [D] 616M × 23.6%. MoSPI gives no absolute count in the snippet. | derived |
| Smartphone users / active smartphones | "740M+ active smartphones" | [U] Counterpoint figure cited second-hand by an education site; primary page not found. "Smartphone users to surpass 1B by 2025" is an IAMAI-era forecast, not a count. | https://tele.net.in/smartphone-users-in-india-to-surpass-one-billion-by-2025/ (undated) |
| Smartphone shipments 2025 | +1% YoY volume, +8% value | [S] | Counterpoint via FoneArena — https://www.fonearena.com/blog/474743/india-smartphone-market-2025-counterpoint.html (2026) |
| UPI monthly transactions, Sep 2026 | 24.07 billion (Rs 29.37 lakh crore) | [S] secondary (cites NPCI) | StartupTalky — https://startuptalky.com/upi-transactions-september-2026/ (2026-10) |
| UPI user count | Not found | [U] Transactions are not users. Do not use volume as a user proxy. | — |
| Demat accounts, combined | ~237.7M (Aug 2026) | [S] via 360 ONE Capital research, cited in Asianet/Newsable — https://newsable.asianetnews.com/business/demat-account-additions-surge-in-july-2026-reach-234-4-million-articleshow-hykhvbp (2026) | Accounts, not unique people. CDSL 18.38 crore and NSDL 4.77 crore (Oct 2026) per NSDL/CDSL reports; the "25.7 crore" SEBI-bulletin figure is inconsistent with other June reports and is excluded [U]. |
| PFM software, India, 2025 | USD 44.5M | [S, low confidence] narrow scope | IMARC — https://www.imarcgroup.com/india-personal-finance-software-market (undated; 2026–2034 forecast) |
| PFM software, global, 2025 | USD 1.4B (IMARC); USD 2.9B (Stratistics MRC) | [S] conflicting, different scope | IMARC https://www.imarcgroup.com/global-personal-finance-software-market ; Stratistics via marketresearch.com (undated) |
| Fintech funding ecosystem | — | see Section 2 | — |

No source gave a number for middle-class households, Android share, or willingness to pay for a PFM app in India. These are marked [A] below.

### 1.2 Bottom-up TAM / SAM / SOM

Users, not rupees. Rupee values need a price point, which is a founder decision.

| Layer | Logic | Low | High | Status |
|---|---|---|---|---|
| **TAM** | Salaried workers (~145M) × share who own a smartphone | 145M × 0.5 = **~73M** | 145M × 0.7 = **~102M** | 145M [D]; 50–70% smartphone share [A] |
| **SAM** | TAM × Android share (Rekhon is Android-only) × share who actively track spending and would install a privacy-first app | ~73M × 0.8 × 0.10 ≈ **~6M** | ~102M × 0.9 × 0.20 ≈ **~18M** | Android share and tracking propensity [A]. No source found. |
| **SOM (yr 3)** | SAM × realistic share for an open-source, solo-built app | 6M × 0.5% ≈ **30k users** | 18M × 1% ≈ **180k users** | [A] |

Sensitivity: the SAM is most sensitive to the "tracks spending" share. If the true share is 5%, SAM halves. Validate it with a survey or a landing-page test before quoting it.

Cross-check via demat accounts: ~238M demat accounts [S] implies the investing-active middle class is large. Accounts overlap across depositories and people, so this is a ceiling for the investor segment, not a user count [D/U].

### 1.3 Revenue pool (top-down, weak)

- India PFM software, 2025: ~USD 44.5M [S, IMARC, narrow].
- Global PFM software, 2025: USD 1.4B to 2.9B [S, conflicting].
- Implication: the *paid PFM software* pool in India is small. Rekhon's revenue case must come from something other than a subscription to a budgeting app, or from a much higher price than the market pays today. This is the central business-model question. It is a [D] inference from one narrow source and should be checked.

### 1.4 Method notes

- Population figures use PLFS workers (usual status), which excludes people who are not in the labour force. Salaried share is a share of employed people, not of all adults.
- UPI and demat counts are transactions and accounts. They are not unique users.

---

## 2. Indian fintech funding climate, 2025–2026

### 2.1 Aggregate

| Metric | Value | Status | Source (date) |
|---|---|---|---|
| All Indian startups, 2025 | ~USD 11B, 936+ deals, down 8% YoY | [S] | Inc42 Annual Indian Startup Trends Report 2025 — https://inc42.com/reports/annual-indian-startup-trends-report-2025 (2025-12) ; https://inc42.com/features/indian-startup-funding-decline-8-yoy-to-11-bn-in-2025/ |
| All Indian startups, seed, 2025 | ~USD 1.1B, down 30% YoY | [S] PitchBook via TechCrunch; Inc42 splits differ | https://techcrunch.com/2025/12/27/india-startup-funding-hits-11b-in-2025-as-investors-grow-more-selective (2025-12-27) |
| Seed deals Q1 2025 | USD 188M across 104 deals | [S] | Inc42 Q1 2025 Funding Report — https://asset.inc42.com/2025/04/Q1-Funding_v6.pdf (2025-04) |
| Fintech funding, 2025 | ~USD 2.4B, +2% YoY | [S] Tracxn Geo Annual India FinTech Report 2025, via Entrepreneur India — https://india.entrepreneur.com/news-and-trends/indias-fintech-funding-touches-usd-24-bn-in-2025-ranks/502011 (2026-01) |
| Fintech seed funding, 2025 | ~USD 177M, down ~40% from USD 295M in 2024 | [S] Tracxn via Entrepreneur India and StartupTalky — https://startuptalky.com/news/india-ranks-third-globally-in-fintech-funding (2026-01). The 2024 base also differs across reports (see 2.3). |
| Fintech seed deals H1 2025 | 59 seed rounds, USD 91.2M | [S] Tracxn Geo Semi-Annual, via Business Standard — https://www.business-standard.com/amp/industry/news/fintech-funding-india-h1cy25-declines-5-percent-to-889-million-125070401165_1.html (2025-07-04) |
| Fintech total H1 2025 | USD 889M, down 5% YoY | [S] YourStory — https://yourstory.com/2025/07/india-fintech-funding-falls-to-five-year-low-at-889-m-in-h1-2025 (2025-07) |
| Fintech seed deals FY2025 count | Not found | [U] |
| Seed-stage median ticket | ~USD 1M, flat | [S, via search summary of Inc42 Q3 2025 report] — https://asset.inc42.com/2025/09/Q3-2025-Funding-Report-1.pdf (2025-09). Not fetched in full; confirm. |
| Overall Q3 2025 | ~USD 2.1B, 240 deals, down 38% YoY in value | [S] Inc42 — https://inc42.com/?p=533500 (2025-10) |
| Early-stage share expected 2026 | Angel + pre-seed + seed to take 58% of investment | [S, Inc42 investor survey summary] — https://inc42.com/?p=533500 (2025-10) |

### 2.2 Seed and pre-seed counts: what is and is not known

- Seed deal counts: H1 2025 fintech = 59 [S]. Full-year fintech seed count: **not found [U]**. All-sector seed count Q1 2025 = 104 [S].
- Pre-seed counts: **not found as a total [U]**. Individual pre-seed deals exist (e.g., Omspace USD 3M, July 2025 [S] via Inc42 weekly roundup).
- Micro-VC population: 250+ active funds per IVCA (early 2026) vs 228 per Tracxn [S, conflicting definitions] — via Blume commentary, https://blume.vc/commentaries/indias-micro-vc-landscape-whos-writing-the-first-cheque-in-2026 (2026-03).

### 2.3 Seed round size, valuation and dilution

- **Median seed round size, INR and USD.** Conflicting:
  - Median seed ticket ~USD 1M [S, Inc42 Q3 2025 summary].
  - Indus Valley 2025 report via Financial Express: of 1,099 seed rounds in 2024, 554 were above USD 3M, and a "typical" seed round is USD 1–3M [S, but the 554-of-1,099 stat is in tension with a ~USD 1M median; definitions likely differ] — https://www.magzter.com/en/stories/newspaper/Financial-Express-Kochi/HALF-OF-2024-SEED-ROUNDS-CROSS-3-MN-FINDS-REPORT (2025).
  - INR: one pre-seed round reported as ₹1.5 crore ≈ USD 180K [S, fintech.global, Feb 2026 — https://fintech.global/2026/02/26/finanjo-raises-₹1-5-crore-to-tackle-indias-finance-gap/]. Implied rate ≈ ₹83/USD [D]. Use a current FX rate for any new conversion; none was verified today [U].
- **Median seed valuation:** **not found [U].** Inc42 notes H1 2025 median seed pricing was around H1 2022 levels, with no figure [S]. Tracxn's USD 83.2M median valuation (Feb 2025) is across all stages and must not be used as a seed benchmark [S].
- **Seed dilution:** **not found for India [U].** Investor-side data point only: Better Capital targets 8–12% ownership when leading pre-seed [S, F4 profile — https://f4.fund/firms/better-capital (undated)].
- Do not quote a "typical 15–20% seed dilution" figure without a source. It is common in global guidance but was not verified for India here.

### 2.4 Recent consumer-fintech and PFM seed-stage deals

| Company | Amount | Stage (as reported) | Lead / investors | Date | Status |
|---|---|---|---|---|---|
| Finanjo (Jaipur, personal finance for young Indians) | ~₹1.5 Cr (~USD 180K) | Pre-seed | AJVC (Aviral Bhatnagar) | Feb 2026 | [S] https://fintech.global/2026/02/26/finanjo-raises-₹1-5-crore-to-tackle-indias-finance-gap/ |
| Zomint (AI-backed wealth management) | ₹36 Cr (~USD 3.75M) | Seed | Lightspeed, Prime Venture Partners | Date unclear; one listing Oct 2026 | [U] https://india.entrepreneur.com/?p=100266 ; https://dealroom.co/news/160513-zomint-raises-3-74m-seed-to-build-ai-backed-wealth-management-in-india |
| Otto Money (wealth guidance) | USD 1.3M | Pre-seed | Pravega Ventures | Date unclear | [U] https://www.dealstreetasia.com/stories/pravega-ventures-otto-money-473098 |
| Vouch (AI wealth management for Indian families) | USD 500K | Pre-seed | Y Combinator | 27 Oct 2026 (per TheSaaSNews) | [S, single source] https://www.thesaasnews.com/news/vouch-raises-500000-pre-seed/ |
| FamPay (teen personal finance) | USD 4.7M | Seed | YC, Venture Highway, Sequoia India, Global Founders Capital | Date unclear (page dated Feb 2026) | [U] https://techobserver.in/?p=241783 |
| Akudo (neobank for teens) | USD 4.2M | Seed | YC, JAFCO Asia, Incubate Fund India, AET | Date not shown | [U] https://entrackr.com/?p=110907 |
| BharatX | USD 4.5M | Seed | YC, 8i, Multiply, Soma | "May 12", year not confirmed | [U] https://www.equitypandit.com/?p=119234 |
| Yenmo (loans against MF holdings) | USD 500K | Seed | YC | Date not shown | [U] https://indianstartupnews.com/funding/yenmo-offering-loans-against-mutual-funds-investments-raises-usd-500k-led-by-us-based-yc-4407145 |
| Oolka (AI credit management) | USD 7M seed (2025, Lightspeed, Z47); Series A INR 130 Cr (Apr 2026, Accel) | Seed then A | — | 2025 / Apr 2026 | [S] https://builtin.com/articles/oolka-raises-7-million-seed-funding-round-20250924 ; https://india.entrepreneur.com/business-news/fintech-startup-oolka-raises-inr-130-cr-in-series-a-led-by-accel-india |
| Stable Money (wealthtech) | USD 25M | Later stage (not seed) | Peak XV | — | [S] comparator only: https://india.entrepreneur.com/?p=93870 |

Read-across: seed/pre-seed consumer-finance rounds in 2025–26 are mostly wealth, credit or teen products with a monetisation path. Pure free, on-device, privacy-first PFM has no seed comparable in this list. That is a gap the company can claim, and an investor will ask why it has not been funded.

---

## 3. Investors active at seed in India (consumer fintech / privacy / AI)

Cheque sizes are conflicting across third-party aggregators (F4, Razorpay, Venture Capital Archive, Ellty, Pipeseed). The "company or fund-reported" figure is marked where found.

| Investor | Type | Thesis (as reported) | Cheque (as reported) | Status | Sources (date) |
|---|---|---|---|---|---|
| **Blume Ventures** | Institutional, seed to pre-Series A | Sector spread incl. consumer, fintech, healthtech, deeptech; Fund V targets seed and pre-A; fintech lead Ashish Fafadia focuses on B2B/tech side of fintech | F4: USD 200K–2.5M. Razorpay: USD 400–750K (undated). Blume's Founders Fund: USD 25–100K. | Fund V first close USD 175M (Oct 2025); final target USD 250–275M | [S] https://yourstory.com/2025/10/blume-ventures-raises-175m-first-close-fund ; https://blume.vc/blog/ ; F4 https://f4.fund/firms/blume-ventures [cheque conflict U] |
| **Better Capital** | Solo-GP micro-VC, pre-seed / early seed | Contrarian; lists Fintech Infrastructure, India ConsumerTech (AI-first), AI-led transformation | F4: USD 300K–1M, median 300K, 8–12% ownership at pre-seed. Founder profile: USD 250–500K median. Original fund: ~USD 15–16M, median USD 300K. | Active; ~USD 100M AUM per founder profile [U] | [S] https://f4.fund/firms/better-capital ; https://yourstory.com/2021/11/solo-gp-better-capital-closes-first-fund-vaibhav-domkundwar |
| **100X.VC** | Micro-VC, first cheque, cohort model | Sector-agnostic; first-cheque "fundability" thesis; invests via iSAFE | Company-reported: avg ~INR 25L (2021); INR 1.25 Cr avg (~EP profile, FY23). Third-party DBs: USD 35K–250K (inconsistent). | Active; INR 125 Cr across 100 startups (Inc42 headline) | [S] https://yourstory.com/2021/06/100xvc-startups-sanjay-mehta-agnikul-cosmos-pesu-labs ; https://inc42.com/buzz/100x-vc-to-invest-inr-125-cr-in-100-early-stage-startups-this-year ; https://india.entrepreneur.com/?p=17198 |
| **Antler India** | Pre-seed, company builder/ accelerator-like | Broad thesis; examples include next wave of India fintech and DPI; 2026 tilt to AI and deeptech | Pre-seed USD 300K + up to USD 200K follow-on; ARC rolling pre-seed INR 2 Cr (USD 250K), up to USD 500K total | Maiden fund ~INR 500–600 Cr (~USD 75M target); Jan 2026 strategy: fewer, higher-quality pre-seed bets | [S] https://inc42.com/features/antler-india-pre-seed-investment-thesis-bold-founders-ai-deeptech-saas ; https://yourstory.com/2026/01/antler-doubling-checks-speed-amidst-flurry-ai-companies-india |
| **Accel (Atoms)** | Seed accelerator + co-invest (Atoms AI, Atoms X with Prosus) | AI (Atoms AI), LeapTech / frontier (Atoms X); Accel India fund (~USD 650M, Jan 2025) targets AI, consumer, fintech, manufacturing | Atoms AI: up to USD 1M (2025); Atoms X: USD 100K–1M or 200K–2M (conflicting); 2026 Atoms AI co-invest up to USD 2M | Active; Accel India fund USD 650M [S] | [S] https://www.sovereignmagazine.com/article/accel-bets-big-on-globally-minded-indian-founders-atoms-returns-with-ai-and-leaptech-focus ; https://yourstory.com/2026/03/accel-prosus-back-six-frontier-tech-atartups-atoms-x-program ; https://www.business-standard.com/companies/start-ups/accel-s-650-mn-india-fund-to-target-ai-consumer-fintech-manufacturing-125010500457_1.html |
| **Kae Capital** | Seed-focused institutional | Sector-agnostic; current emphasis consumer, fintech, deeptech, B2B/B2C AI (F4) | Most reports: USD 1–3M initial. F4: USD 500K–3M. | Fund IV target USD 100–110M, majority for seed (Dec 2025 report) | [S] https://yourstory.com/2025/12/kae-capital-raise-100m-fund-back-seed-stage-startups |
| **Indian Angel Network (IAN)** | Angel network | Broad; consumer-focused IAN fund INR 1,000 Cr (announced earlier) | Listings: USD 60K–6M (region-dependent, conflicting); Pipeseed: USD 30–600K. IAN Alpha Fund (VC, separate): USD 1–5M. | Active | [U] https://www.ellty.com/investors/mumbai-angel-investors ; https://www.pipeseed.com/investor/ian-group-851108 |
| **LetsVenture** | Angel platform, pre-seed / seed | Integrated incubator + angel network (one listing) | Listings: USD 25K–1M; 100K–1M; 100K–500K | Active | [U] https://echai.ventures/startingup/r/from-seed-to-success-15-active-angel-networks-for-indian-startups--h1-r046 |
| **Y Combinator** | Global accelerator; India-founder fintechs | Standard YC deal; not verified here | Recent Indian fintech YC rounds: USD 500K–4.7M | Active | [S/U] https://www.ycombinator.com/companies/industry/fintech |
| **Elevation / Elev8 Venture Partners** | Institutional | Not researched in depth | Maiden fund INR 1,400 Cr (close reported; name relationship to Elevation unverified) | — | [U] https://india.entrepreneur.com/news-and-trends/elev8-venture-partners-closes-maiden-fund-at-inr-1400-cr/496552 |
| **Inflection Point** | Institutional | **Not researched.** No source retrieved. | — | — | [U] |
| **Peak XV** | Institutional (not researched at seed) | Led USD 25M in Stable Money (later stage, comparator only). Surge not researched. | — | — | [S] https://india.entrepreneur.com/?p=93870 |

Practical targets for a solo, pre-revenue, privacy-first PFM at seed: Better Capital, 100X.VC, Antler India, Blume (micro-VC or Founders tier), Kae (if seed fit), IAN and LetsVenture for angels. Accel Atoms is worth an application because the AI track matches the "on-device AI explains numbers" story, but it skews to larger co-invests.

---

## 4. Regulation

### 4.1 Account Aggregator (RBI)

- Adoption: 223.32M users linked accounts as of 30 Sep 2025 [S, DFS, cited via Sahamati] — https://financialservices.gov.in/beta/en/account-aggregator-framework (2025-09). A later DFS update gives 284.6M accounts linked (date and definition unclear) [U]. An Impri summary gives 252.9M accounts for Dec 2025 [U].
- Governance: RBI recognised Sahamati as a Self-Regulatory Organisation for the AA ecosystem (reported June 2026) [S, search summary; primary confirmation not fetched] — https://sahamati.org.in/
- 12 Dec 2025 Sahamati statement on consent mechanism (the content beyond the opening was not retrieved) [U] — https://sahamati.org.in/media-article/official-statement-on-the-account-aggregator-consent-mechanism-12th-december-2025
- Implication for Rekhon: AA is a consent-based route into bank data via regulated Financial Information Providers and Users. README states AA is "designed, not built" (ADR-0074), so it is a later-stage option, not a seed-round dependency. The investor story should be "we already have the data path via SMS and manual entry" [D]. Whether an on-device app can be an FIU needs legal confirmation [U]. Commercially, AA is the route investors will ask about because it is how a PFM gets bank data at scale.

### 4.2 DPDP Act 2023 and DPDP Rules 2025

- Rules notified 13/14 Nov 2025 [S, sources differ by one day] — https://www.businesstoday.in/amp/tech-today/news/story/final-dpdp-rules-2025-notified-global-tech-platforms-to-face-stricter-obligations-higher-penalties-502827-2025-11-19 ; https://www.azbpartners.com/bank/update-indias-digital-personal-data-protection-framework-comes-into-effect/ (2025-11-19)
- Phasing [S]: Rules 1, 2 and 17–21 apply immediately. Rule 4 (Consent Manager registration) applies after 1 year (~Nov 2026). Rules 3, 5–16, 22 and 23 apply after 18 months (~13/14 May 2027).
- Government reportedly discussing shortening the window [S, Business Today].
- Relevance to Rekhon [D, needs counsel]:
  - If all personal data stays on the device and the developer never receives it, the developer may not be a Data Fiduciary for that data. That is a legal argument, not a settled point.
  - Once there is any cloud backup, E2EE sync, analytics, crash reporting or the optional market-data proxy, obligations attach. Consent, notice, security safeguards and breach notification apply.
  - The PRD's E2EE backup (Epic 8) is the component most likely to trigger obligations. Keep it opt-in and state it in the privacy notice.
- Penalties are higher than under earlier drafts [S, Business Today headline]; amounts not extracted [U].

### 4.3 SEBI investment adviser rules (RIA)

- Definition [S, secondary summary of SEBI Investment Advisers Regulations, 2013 as amended 2024]: a person who, for consideration, is in the business of providing investment advice. Financial planning is covered by that definition as far as the summaries go [U on exact wording]. Advice via apps and messages still counts.
- Exclusions [S, vendor summary]: general education, calculators, public media content and "reading calls" are excluded.
- 2024 overhaul [S, Business Standard / ELP summaries]: eligibility and net-worth requirements eased. Verify exact provisions in the SEBI text.
- Enforcement context [S]: SEBI cancelled 34 RIA registrations on 21 July 2026 for unpaid renewal fees — https://insights.dsij.in/appmindshare/sebi-cancels-registration-of-34-investment-advisers-for-non-payment-of-renewal-fees-check-the-full-list-58504 (2026-07).
- Debate on removing "financial planning" from the IA definition exists [S, opinion column]. No 2026 consultation found [U].
- **Rekhon-specific exposure:**
  - Rekhon "recommends and simulates" (PRD, README). Purchase advisor, XIRR, allocation concentration flags and rule-based suggestions are the features most likely to be read as "investment advice about securities".
  - The "for consideration" element is the switch. Free, open-source, no fee: lower risk. Any model that takes a fee from the user, or a commission from a product provider that ties to a recommendation (the ET Money model), moves it toward RIA territory.
  - Mitigation options [D]: keep securities-specific output as calculations on the user's own inputs ("show the work"); no product-specific recommendations; get a written opinion from a SEBI-practising lawyer before any paid tier or distribution commission. Do not rely on this analysis.

### 4.4 On-device design: effect on the three regimes

| Regime | Effect of on-device design | Residual risk |
|---|---|---|
| AA | Not needed for v1; avoids being an FIU now | Later integration needs FIU status [U] |
| DPDP | Likely reduces developer's controller/fiduciary exposure for data never received | Any sync, backup, analytics or proxy re-attaches obligations |
| SEBI RIA | Reduces "business of advising for consideration" if no fee | Fee or commission model; "advice" wording in UI and marketing |

---

## 5. What investors expect at seed; PFM failures and pivots

### 5.1 Traction benchmarks

- **Not verified for India consumer fintech.** A search found day-30 retention figures for finance apps ranging from about 2% to 17.6% depending on source, definition and region [S] — e.g., Airship via eMarketer 17.6% (North America, app-store level) https://www.emarketer.com/content/finance-apps-keep-users-engaged-longer-than-any-other-industry ; Business of Apps 4.5% https://businessofapps.com/?p=98027 ; Adjust/Getstream finance D30 2% https://getstream.io/blog/user-retention/ . Treat all as directional [U].
- Cross-category median D1/D7/D30 ~25% / 8% / 4% [S, UXCam guide, vendor blog] — https://uxcam.com/blog/mobile-app-retention-benchmarks.md
- Finance is described as habit-driven and high-retention relative to other categories [S, eMarketer].
- **Not found:** seed-stage MAU, revenue or paid-conversion benchmarks for Indian PFM. Investors will expect: MAU growth month-on-month, D30 retention by cohort, activation (first ledger complete, first insight shown), and a paid-conversion or B2B2C path. **Targets below are [A]**, not benchmarks.

### 5.2 Metrics that matter for consumer fintech (investor view)

- Cohort D30/D90 retention and retention by acquisition channel.
- Activation: time to first full month of data; because data entry is the drop-off point, the 3-tap capture and SMS/receipt capture numbers matter [D from PRD].
- Unit economics per acquired user (CAC, LTV) even if LTV is an estimate.
- Monetisation path and its regulatory cost (see 4.3).
- Trust metrics: opt-in rates for SMS and receipt permissions, and uninstall reasons. Permission-heavy apps face Play policy review [U; not checked].

### 5.3 PFM failures and pivots

1. **Walnut → axio (correction to the brief).** Walnut was a SMS-analysing PFM. In July 2022 Capital Float, Walnut and Walnut 369 were unified under the axio brand, which is a checkout-finance, credit and money-management company [S] — https://www.axio.co.in/blogs/making-credit-worthy-from-capital-float-to-axio ; https://bestmediainfo.com/2022/07/capital-float-walnut-and-walnut-369-unify-under-a-new-brand-axio . No 2025–26 shutdown or pivot was found [U]. The accurate lesson: a PFM with a large user base was absorbed into a lending company's brand. Monetisation moved to credit. Do not describe it as a failed PFM.
2. **Fi Money (2026).** Fi wound down consumer banking products in March 2026, keeping customer accounts open with Federal Bank [S, TechCrunch 2026-03-11] — https://techcrunch.com/2026/03/11/india-neobank-fi-winds-down-banking-services-on-its-platform . Runway was reported to fall from ~18 months (Dec 2024) to ~10 months (Mar 2025) [U, anonymous-source reporting by Inc42] — https://inc42.com/?p=522680 . Co-founder exit and pivot to AI/B2B [S, NewsBytes]. Fi disputed some reporting [S, Mint via Magzter]. Lesson: a non-bank depending on partner banks, with lending and staff spend before a revenue base, runs out of runway.
3. **ET Money (consolidated into 360 ONE WAM).** Founder said the MF service itself earns no profit; loans and insurance give the revenue [S, Inc42] — https://inc42.com/startups/etmoney-hunts-for-revenue-with-insurance-loans . Commission-based distribution from insurance, loans and partners [S, profile; weaker]. Acquisition price reported at about Rs 366 Cr [U] and USD 44M [S, headline] — the two figures are not reconciled. Lesson: free PFM at scale becomes a distribution business; the product then carries conflicts of interest that Rekhon's "advice, never orders" rule is designed to avoid.
4. **Recurring causes [D from above]:**
   - Monetisation through distribution commissions or lending, which conflicts with user trust and invites SEBI scrutiny.
   - Dependence on partner banks or regulated rails for revenue.
   - Runway set by hiring ahead of revenue.
   - Low willingness to pay for budgeting alone (see 1.3).
5. **ZestMoney** (BNPL) shut down [S, TechCrunch] — https://techcrunch.com/?p=2637792 . Not PFM; cited only as context.

---

## 6. Suggested round

### 6.1 Size and structure

- **Raise: USD 400–600K (approx. ₹3.5–5 Cr at the implied ~₹83/USD rate [D; refresh FX]).** Structure: SAFE or iSAFE with a post-money cap [A], or a priced pre-seed if a lead insists.
- Rationale: median seed in India is around USD 1M [S, one source], but a pre-revenue solo founder with a working, offline product is a pre-seed/seed profile. Micro-VCs and angels write USD 100K–1M first cheques [S: Blume micro-VC definition; Better Capital; Antler]. A lead cheque of USD 250–400K plus USD 100–200K from angels reaches the range.
- Valuation: **not benchmarked [U]**. Set the cap with a comparable deal list the investor can check, not a rule of thumb.
- Dilution at illustrative post-money values (hypothetical, not benchmarks [A]):

| Raise | Post-money (illustrative) | Dilution |
|---|---|---|
| USD 500K | USD 3M | 16.7% |
| USD 500K | USD 5M | 10% |
| USD 500K | USD 8M | 6.25% |

Arithmetic: dilution = raise ÷ post-money [D].

### 6.2 Use of funds (18 months, [A])

| Use | Share | Amount (USD, at 500K raise) | Notes |
|---|---|---|---|
| Engineering (1–2 hires: Android, backend/sync for E2EE backup) | 45% | ~225K | Keeps solo bus-factor risk down |
| Third-party security audit and crypto review (SQLCipher, Keystore, E2EE backup) | 10% | ~50K | Required for trust story |
| Legal: SEBI RIA opinion, DPDP counsel, AA/FIU question | 10% | ~50K | Before any paid tier |
| Design, accessibility, localisation (hi, kn, ta already in strings) | 5% | ~25K | Strings exist in repo |
| User research and paid tests (landing pages, D30 cohorts) | 10% | ~50K | Validate SAM assumption |
| Play Store, devices, tools, infra for optional proxy | 5% | ~25K | — |
| Reserve | 15% | ~75K | Covers slippage |

### 6.3 18-month milestones ([A], proposed, not benchmarks)

| Month | Milestone |
|---|---|
| 0–3 | Legal opinions (SEBI, DPDP) back; security audit scheduled; 300 beta users on Play internal/closed track; SAM survey n≥500 |
| 3–6 | Public Play release; first cohort D30 measured; SMS/receipt opt-in rate measured; first hire |
| 6–9 | 10K installs; D30 target set from observed cohorts; AA feasibility decision (build vs defer) |
| 9–12 | Security audit closed; E2EE backup opt-in beta; pricing test (paid tier or donation) run with consent |
| 12–18 | 30K–50K installs (within SOM range); paid conversion measured against a decision threshold; seed-B or sustain decision |

### 6.4 Key risks and mitigations

| Risk | Severity | Mitigation |
|---|---|---|
| SEBI classifies output as investment advice | High | Keep securities output as calculations on user input; no product recommendations; no fees tied to advice; written opinion before any monetisation |
| Monetisation model drifts to ET Money / Walnut-style commissions | High | Write the no-commission rule into the charter and the investor docs; price via user-paid features only |
| Willingness to pay for PFM is low (small software pool) | High | Test pricing early; consider B2B2C (employers, financial advisers) or premium analytics; measure before building |
| Solo founder / key-person risk | High | Hire 1–2 engineers in first 6 months; document architecture; open-source makes continuity possible |
| DPDP obligations attach once sync or backup ships | Medium | Keep backup opt-in; privacy notice; consent logs; counsel review; budget for compliance |
| Account Aggregator not built; FIU status unclear | Medium | Position AA as later; do not promise bank-feed parity in the pitch |
| Data loss on device loss (no server) | Medium | E2EE backup (Epic 8) and export; restore drill |
| Play Store permission policy for SMS reading | Medium | Review policy before launch [U, not checked] |
| Competition from ET Money, Fi-type apps and bank apps | Medium | Differentiate on "show the work" and privacy; avoid feature race |
| Funding climate: seed down ~40% in fintech (2025) | Medium | Pre-seed sized round; revenue or traction milestone before next raise |
| Fundraising timeline vs runway | Medium | Plan 18 months runway at burn; raise with 6 months buffer |

---

## 7. Open items before this goes to investors

1. Confirm full-year 2025 fintech seed and pre-seed deal counts from Tracxn or Inc42 primary PDFs (H1 2025 = 59 seed rounds is the only fintech count found).
2. Find a sourced median seed valuation and dilution for India. None found.
3. Retrieve primary cheque-size disclosures for Blume, Better Capital, 100X.VC and Antler India; resolve the conflicts in Section 3.
4. Find Inflection Point's thesis and cheque size (not researched). Confirm Elevation vs Elev8 relationship.
5. Replace the [A] values in Section 1.2 with a survey (smartphone share, Android share, tracking propensity).
6. Get a written SEBI RIA opinion and a DPDP applicability opinion for the on-device design.
7. Get a Play Store permission policy check for SMS reading.
8. Source traction benchmarks for Indian consumer fintech at seed (MAU, D30, paid conversion).
9. Refresh the FX rate used for INR figures.
10. Verify the Vouch, BharatX, FamPay, Akudo and Yenmo dates before citing them.

---

## Source list (primary and secondary, accessed 2026-11-28)

- MoSPI PLFS Annual Report 2025 press note: https://www.mospi.gov.in/uploads/latestReleases/latest_release_1774607827733_3e8964a9-268b-4cc9-ad65-cfc8a9e32f08_Press_note_AR_PLFS_2025_23032025_V2.1_26032026_final.pdf (2026-03)
- The Policy Edge, PLFS 2025 highlights: https://www.policyedge.in/p/employment-resilience-plfs-2025-highlights-stability-in-participation-and-rising-formalization (2026)
- FoneArena / Counterpoint smartphone 2025: https://www.fonearena.com/blog/474743/india-smartphone-market-2025-counterpoint.html (2026)
- StartupTalky, UPI Sep 2026: https://startuptalky.com/upi-transactions-september-2026/ (2026-10)
- Asianet/Newsable, demat July 2026: https://newsable.asianetnews.com/business/demat-account-additions-surge-in-july-2026-reach-234-4-million-articleshow-hykhvbp (2026)
- NSDL statistics: https://nsdl.com/about-us/statistics (accessed; Oct 2026 figure via search summary)
- IMARC India PFM software: https://www.imarcgroup.com/india-personal-finance-software-market (undated)
- Inc42 Annual Indian Startup Trends 2025: https://inc42.com/reports/annual-indian-startup-trends-report-2025 (2025-12)
- Inc42 Q1 2025 Funding Report: https://asset.inc42.com/2025/04/Q1-Funding_v6.pdf (2025-04)
- Inc42 Q3 2025 Funding Report: https://asset.inc42.com/2025/09/Q3-2025-Funding-Report-1.pdf (2025-09)
- Inc42 Q3 2025 summary: https://inc42.com/?p=533500 (2025-10)
- TechCrunch, India startup funding 2025: https://techcrunch.com/2025/12/27/india-startup-funding-hits-11b-in-2025-as-investors-grow-more-selective (2025-12-27)
- Entrepreneur India, Tracxn fintech 2025: https://india.entrepreneur.com/news-and-trends/indias-fintech-funding-touches-usd-24-bn-in-2025-ranks/502011 (2026-01)
- Business Standard, Tracxn fintech H1 2025: https://www.business-standard.com/amp/industry/news/fintech-funding-india-h1cy25-declines-5-percent-to-889-million-125070401165_1.html (2025-07-04)
- YourStory, fintech H1 2025: https://yourstory.com/2025/07/india-fintech-funding-falls-to-five-year-low-at-889-m-in-h1-2025 (2025-07)
- Blume micro-VC landscape: https://blume.vc/commentaries/indias-micro-vc-landscape-whos-writing-the-first-cheque-in-2026 (2026-03)
- Financial Express / Indus Valley seed stats (via Magzter): https://www.magzter.com/en/stories/newspaper/Financial-Express-Kochi/HALF-OF-2024-SEED-ROUNDS-CROSS-3-MN-FINDS-REPORT (2025)
- fintech.global, Finanjo: https://fintech.global/2026/02/26/finanjo-raises-₹1-5-crore-to-tackle-indias-finance-gap/ (2026-02-26)
- Dealroom / Entrepreneur / DealStreetAsia round pages: as linked in Section 2.4
- YourStory, Blume Fund V: https://yourstory.com/2025/10/blume-ventures-raises-175m-first-close-fund (2025-10)
- F4 Fund firm profiles (Blume, Better Capital, Kae): https://f4.fund/firms/blume-ventures ; https://f4.fund/firms/better-capital ; https://f4.fund/firms/kae-capital (undated)
- YourStory, Better Capital 2021: https://yourstory.com/2021/11/solo-gp-better-capital-closes-first-fund-vaibhav-domkundwar (2021-11)
- YourStory, 100X.VC 2021: https://yourstory.com/2021/06/100xvc-startups-sanjay-mehta-agnikul-cosmos-pesu-labs (2021-06)
- Inc42, 100X.VC INR 125 Cr: https://inc42.com/buzz/100x-vc-to-invest-inr-125-cr-in-100-early-stage-startups-this-year (date not shown)
- Inc42, Antler India thesis: https://inc42.com/features/antler-india-pre-seed-investment-thesis-bold-founders-ai-deeptech-saas (undated)
- YourStory, Antler 2026: https://yourstory.com/2026/01/antler-doubling-checks-speed-amidst-flurry-ai-companies-india (2026-01)
- Sovereign Magazine, Accel Atoms: https://www.sovereignmagazine.com/article/accel-bets-big-on-globally-minded-indian-founders-atoms-returns-with-ai-and-leaptech-focus (2025)
- YourStory, Atoms X 2026: https://yourstory.com/2026/03/accel-prosus-back-six-frontier-tech-atartups-atoms-x-program (2026-03)
- Business Standard, Accel India fund: https://www.business-standard.com/companies/start-ups/accel-s-650-mn-india-fund-to-target-ai-consumer-fintech-manufacturing-125010500457_1.html (2025-01-05)
- YourStory, Kae Capital Fund IV: https://yourstory.com/2025/12/kae-capital-raise-100m-fund-back-seed-stage-startups (2025-12)
- Ellty / Pipeseed IAN and angel listings: https://www.ellty.com/investors/mumbai-angel-investors ; https://www.pipeseed.com/investor/ian-group-851108 (2026, listings)
- AA users: https://financialservices.gov.in/beta/en/account-aggregator-framework (DFS, 2025-09)
- Sahamati: https://sahamati.org.in/ (RBI SRO recognition, 2026-06 per summary)
- DPDP Rules: https://www.businesstoday.in/amp/tech-today/news/story/final-dpdp-rules-2025-notified-global-tech-platforms-to-face-stricter-obligations-higher-penalties-502827-2025-11-19 (2025-11-19) ; https://www.azbpartners.com/bank/update-indias-digital-personal-data-protection-framework-comes-into-effect/ (2025-11-19)
- SEBI IA definition and 2024 overhaul: https://www.azbpartners.com/bank/overhaul-of-the-regulatory-framework-for-investment-advisers-and-research-analysts/ (2025-02-03) ; SEBI FAQ https://www.sebi.gov.in/sebi_data/faqfiles/aug-2025/1755174193178.pdf (2025-08)
- DSIJ, SEBI RIA cancellations: https://insights.dsij.in/appmindshare/sebi-cancels-registration-of-34-investment-advisers-for-non-payment-of-renewal-fees-check-the-full-list-58504 (2026-07)
- Axio / Walnut rebrand: https://www.axio.co.in/blogs/making-credit-worthy-from-capital-float-to-axio ; https://bestmediainfo.com/2022/07/capital-float-walnut-and-walnut-369-unify-under-a-new-brand-axio (2022-07)
- TechCrunch, Fi Money wind-down: https://techcrunch.com/2026/03/11/india-neobank-fi-winds-down-banking-services-on-its-platform (2026-03-11)
- Inc42, Fi runway: https://inc42.com/?p=522680 (2025, anonymous-source reporting)
- Inc42, ET Money revenue: https://inc42.com/startups/etmoney-hunts-for-revenue-with-insurance-loans (undated)
- eMarketer, finance app retention: https://www.emarketer.com/content/finance-apps-keep-users-engaged-longer-than-any-other-industry (undated)
- UXCam, retention benchmarks: https://uxcam.com/blog/mobile-app-retention-benchmarks.md (vendor)
- Repo context: `/home/harish/windows/Desktop/My Projects/AI_personal_cfo/README.md`, `/home/harish/windows/Desktop/My Projects/AI_personal_cfo/docs/PRD.md` (read only)
