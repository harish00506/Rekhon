# Rekhon: global market ranking (first pass)

Research date: 2026-11-28. Method: WebSearch only, 27 queries. I read search snippets and did not open most full pages, so every figure below is as reported by the cited result, not checked against the primary dataset. Anything not found is marked [U]. Scores are my judgement from that evidence and are low-confidence where the evidence is thin.

## 1. How the criteria are scored

Each criterion is scored 1 to 5, where **5 is always the better fit for Rekhon**.

| Criterion | 5 means | 1 means |
|---|---|---|
| (a) Smartphones and Android | Large smartphone base, Android dominant | Small base or iOS-dominant |
| (b) Bank SMS alerts | Banks send transaction SMS; SMS feature works | Push or in-app only |
| (c) Privacy concern and distrust | High concern or distrust (product fits the offline pitch) | Low concern |
| (d) PFM app adoption and growth | Active PFM category, growing | Little PFM use |
| (e) Willingness to pay | High app spend and subscription share | Free-only culture |
| (f) FOSS culture | Large developer base, F-Droid and Linux use | Little FOSS activity |
| (g) Competition | **Less** competition (5 = open field) | Crowded |
| (h) Open banking or account aggregation | Demand visible and the SMS feed is not yet displaced (3 = neutral) | Mature open-banking rail that could displace SMS (score lowered), or no evidence |

Confidence: H = two or more independent sources; M = one source or a secondary aggregator; L = judgement with little evidence.

## 2. Scoring table

Scores are provisional. "[U]" inside an evidence cell means the value was not verified.

| Market | a | b | c | d | e | f | g | h | Total | Conf. |
|---|---|---|---|---|---|---|---|---|---|---|
| **India** (anchor, for comparison) | 4 | 5 | 3 | 3 | 2 | 5 | 2 | 3 | 27 | M |
| **Gulf: UAE, Saudi, Kuwait, Qatar, Oman, Bahrain** (bridge) | 4 | [U] | 4 | [U] | [U] | [U] | 3 | [U] | [U] | L |
| **United States** | [U] | [U] | 4 | [U] | [U] | 4 | 2 | 2 | [U] | L |
| **United Kingdom** | [U] | [U] | 3 | [U] | [U] | [U] | 2 | 2 | [U] | L |
| **Pakistan** | 4 | [U] | [U] | 2 | [U] | [U] | 4 | [U] | [U] | L |
| **Bangladesh** | 5 | [U] | [U] | [U] | [U] | [U] | 4 | [U] | [U] | L |
| **Nigeria** | 3 | [U] | [U] | [U] | [U] | [U] | [U] | 2 | [U] | L |
| **Philippines** | [U] | 4 | [U] | 3 | [U] | [U] | [U] | [U] | [U] | L |
| **Indonesia** | 3 | [U] | 2 | 2 | 2 | 3 | 3 | [U] | [U] | L |
| **Germany** | [U] | [U] | 4 | 3 | [U] | 4 | 2 | [U] | [U] | L |
| **Canada** | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | not researched |
| **Vietnam** | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | not researched |
| **South Africa** | [U] | [U] | [U] | [U] | [U] | [U] | [U] | 3 | [U] | L |
| **Kenya** | [U] | [U] | [U] | [U] | [U] | [U] | [U] | 3 | [U] | L |
| **Other candidates** (Sri Lanka, Nepal, Egypt, Brazil, Mexico, Colombia, Argentina, EU rest, Turkey, Malaysia, Thailand, Japan, South Korea, Netherlands, France) | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | [U] | not researched |

The table is incomplete on purpose. I scored only markets where at least one criterion had a sourced figure. Rows with mostly [U] should not be ranked yet. Brazil is the largest unscored candidate with usable open-finance data (see section 4) and needs a follow-up pass before any ranking is final.

Note on the Total column: it is a sum of the scored cells only, so it is not comparable across rows with different numbers of [U] cells. Do not rank on it alone.

## 3. Evidence by criterion (with sources)

### (a) Smartphones and Android

- **India:** Android about 95.7% of mobile OS (aggregator, one site, date not stated). Source: https://gs.statcounter.com/android-version-market-share/all/india (StatCounter, accessed 2026-11-28; the page is a version-share table, so the OS figure comes from the aggregator summary). Pew 2022–23 data: smartphone ownership below 50% in India. Source: https://www.pewresearch.org/short-reads/2024/02/05/8-charts-on-technology-use-around-the-world/ (published 2024-02-05; data 2022–23). Score 4 because the base is large but ownership is under half of adults.
- **Indonesia:** Android 86.8% to 89.6% of mobile OS (aggregators; the StatCounter page found mixes in desktop, so it was excluded). Source: https://www.statista.com/statistics/262205/market-share-held-by-mobile-operating-systems-in-indonesia (date [U]).
- **Brazil:** Android 81% to 84% (aggregators). [U] for an official StatCounter reading. Not scored.
- **Nigeria:** Android 84.16% (StatCounter, November 2025, cited by a secondary report: https://technext24.com/?p=269385, 2025). Pew 2022–23: smartphone ownership below 50% in Nigeria (same Pew link as India). Score 3.
- **Bangladesh:** Android 95.2% as of July 2025 (StatCounter, cited by a secondary article; [U] for the direct StatCounter page). Pew/GSMA: 63% projected smartphone users in 2025 is a projection, not an actual figure. Source: https://www.tbsnews.net/tech/smartphone-users-will-grow-63-2025-report-455654 (date [U]). Score 5 for Android share; the ownership base is [U].
- **Pakistan:** Android "nearly 90%" (StatCounter, September 2026, secondhand: https://propakistani.pk/2026/08/27/android-now-owns-every-three-in-four-smartphones-shipped-worldwide/amp/ ; the cited article is about global shipments, so the Pakistan figure is [U] for direct confirmation). Smartphone users 71.6% of the population per the Economic Survey 2025–26 (cited in a Pakistan news report; [U] for the primary document). Score 4.
- **Saudi Arabia:** Android about 69% of mobile OS in June 2026 (StatCounter mobile-only). Source: https://gs.statcounter.com/os-market-share/mobile/saudi-arabia (accessed 2026-11-28). Other StatCounter cuts in July and August 2026 show a near-even Android/iOS split, so the label matters. Score 4 for the Gulf row as a whole, with the UAE [U].
- **UK, US, Germany, Canada, Philippines, Vietnam, Japan, South Korea:** [U] in this pass.

### (b) Bank SMS alerts versus app push

- **Europe (general):** Capco's review of 16 traditional and challenger banks found challenger banks send payment and balance alerts mainly by push, and that banks have a cost incentive to move customers off SMS. Source: https://www.capco.com/intelligence/capco-intelligence/mobile-banking-blog-3-the-invisible-app (date [U]). Score for Germany and the EU is therefore lower than for India, but no country-specific figure was found.
- **Hungary:** Raiffeisen began transaction push notifications on 2025-02-28; customers without the app still get SMS for security. Source: https://raiffeisen.hu/web/english/home/-/asset_publisher/jjIbQHsmRrau/content/introduction-of-transaction-push-notifications-and-new-security-sms-messages/maximized (2025-02-28).
- **Singapore:** UOB moved transaction alerts from SMS to push plus email from April 2025, with SMS as an opt-in. Source: https://www.uob.com.sg/personal/digital-banking/pib/changes-to-sms-alerts.page (April 2025). This shows the direction of travel in Asia, not an Indian or Indonesian trend.
- **Philippines:** BSP Circular 1213 (May 2025) requires banks to replace SMS and email OTPs with stronger methods by June 2026. This targets OTP, not transaction alerts. One source (MB, March 2026) says about a third of the 130-plus fintech members have started moving off SMS OTP. Source: https://mb.com.ph/2026/03/25/otp-era-ends-for-40-fintechs-as-bsp-anti-fraud-deadline-nears (2026-03-25). The circular text itself was not opened. Transaction-alert SMS are described as "a core SMS use case" by one vendor source (https://cpaas.8x8.com/ph/blog/banking-sms-fraud-trust/, date [U]). Score 4 with low confidence: OTP rules are tightening, which is a risk to the SMS path, but alerts appear to remain.
- **Indonesia, Vietnam, Pakistan, Bangladesh, Nigeria, Kenya, South Africa, Brazil, Mexico, Gulf:** no SMS-alert evidence found. [U].
- **India:** the SMS feature is built against Indian bank formats (README of this project). This was not checked against an external source in this pass. Score 5 assumes the README is accurate; mark as [U] externally.
- **Note on push fatigue:** Latinia (September 2025) cites 43% of users turning off alerts they find excessive. Source: https://latinia.com/en/resources/how-to-prevent-push-notification-fatigue-in-banking (2025-09). This is a point for the SMS path, but it is a vendor figure.

### (c) Privacy concern and distrust

- **Cisco Data Privacy Benchmark 2025** (published 2025-04-02, about 2,600 respondents in 12 geographies): 90% say data is safer stored locally, and 86% support privacy legislation. Country-level concern not extracted. Source: https://newsroom.cisco.com/c/r/newsroom/en/us/a/y2025/m04/cisco-2025-data-privacy-benchmark-study-privacy-landscape-grows-increasingly-complex-in-the-age-of-ai.html (2025-04-02). The UK figure for awareness of its own privacy laws is reported as 57%, and India is reported to fall down the ranking on the same measure. Both are from secondary commentary, so [U] for the primary table.
- **Europe:** Schwarz Digits survey (2025, not a Eurobarometer) reports 88% of Europeans concerned about data security and privacy when using digital services. Source: https://schwarz-digits.de/en/presse/archive/2025/europe-s-digital-paradox-citizens-feel-abandoned-by-companies-and-authorities-on-cybersecurity-yet-they-also-don-t-protect-themselves (2025). A Statista chart (date [U]) shows 15% of EU respondents totally trust banks and financial institutions with their personal information. Source: https://statista.com/statistics/546829/eu-trust-in-banks-and-fis-to-deal-responsibly-with-personal-data-online.
- **Thales Digital Trust Index 2025 (global):** trust in banks with personal data fell to 32% among 16 to 24-year-olds in 2025, from 44% globally in 2024. Source: https://cpl.thalesgroup.com/blog/access-management/2025-digital-trust-index-trends-and-insights (2025). Used as a global context point; not a country figure.
- **US:** Pew (2023, fielded May 15–21, 2023): 73% feel little or no control over company data collection, down from 81% in 2019. Source: https://www.pewresearch.org/?p=92533 (2023); the 2019 figure at https://www.pewresearch.org/internet/2019/11/15/americans-concerned-feel-lack-of-control-over-personal-data-collected-by-both-companies-and-the-government/ (2019-11-15). The "2025" Pew page is 2019 data.
- **KPMG:** a KPMG trust or privacy survey with country figures was not found in this pass. [U].
- **Gulf, Pakistan, Bangladesh, Nigeria, Indonesia, Vietnam, Philippines, Brazil, Mexico, Japan, Korea:** [U]. No country-level privacy data retrieved.

### (d) PFM app adoption and growth

- **Germany:** Finanzguru and Outbank appear in Sensor Tower's German personal-finance rankings for 2024–25 without usage figures in the snippets. Finanzguru claims over 1.5 million registered users (self-reported, press-release wording). Source: https://app.dealroom.co/companies/finanzguru_by_dwins (date [U]). Score 3.
- **Latin America (Chile, Mexico):** Budget-tracker apps led some Q2–Q4 2025 download lists (Wallet by BudgetBakers about 587K weekly downloads at the end of June 2025 in Chile). Source: https://sensortower.com/blog/2025-q2-android-top-5-consumer finance-revenue-cl-63dd47dee1714cfff1d1c6df (Q2 2025 page; URL contains a space in the slug, so verify before citing). Brazil, Colombia, Mexico ranking not extracted beyond this.
- **India:** one investment app passed 100 million downloads worldwide in 2025 (November 2025 report, Sensor Tower cited secondhand). [U] for a primary Sensor Tower page.
- **Other markets:** Sensor Tower lists for Turkey, Qatar and several European countries exist, but no figures were extracted. [U].

### (e) Willingness to pay

- No per-country app spend figures were retrieved. Sensor Tower's State of Mobile 2025 reports in-app purchase revenue growth in 2024, not per-country finance-app spend (https://elements.visualcapitalist.com/wp-content/uploads/2025/01/sensor_tower__state_of_mobile_2025__en.pdf, 2025-01). Scores in column (e) are judgement, not evidence. Treat every (e) score as [U] until a Sensor Tower or Appfigures per-country table is pulled.

### (f) FOSS and developer culture

- **GitHub Octoverse 2025** (data September 2024 to August 2025), country totals from a secondary summary (https://www.secondtalent.com/resources/countries-with-most-software-developers/ ; the GitHub report's own country table was not opened): US about 28M, India about 21.9M, Brazil about 6.89M, UK about 4.8M, Japan about 4.5M, Germany about 4.4M, Indonesia about 4.37M. India added about 5.2M in 2025, the largest intake worldwide, and overtook the US as the largest base of open-source contributors (https://analyticsindiamag.com/ai-news-updates/india-surpasses-us-as-worlds-largest-base-of-open-source-contributors-github-octoverse-2025 ; date 2025-10). Brazil is third by open-source contributors (secondary). Source for the report: https://github.blog/2025-10-28-octoverse-a-new-developer-joins-github-every-second-as-ai-leads-typescript-to-1/ (2025-10-28).
- **Octoverse 2026** (newer) reports the US at 38.3M and India at 32M developers; this shows up in a search snippet at https://github.blog/2026-10-28-octoverse-commits-pushes-reach-new-highs-in-2026-as-developers-build-with-agents/ (2026-10-28). Not verified in full, but if confirmed it supersedes the 2025 counts above.
- **Linux desktop:** US about 5.04% (StatCounter June 2025: https://www.techspot.com/news/108701-linux-surpasses-5-market-share-us-desktops-first.html, mid-2025). India about 14.73% (Slashdot summary, month unverified: https://tech.slashdot.org/story/26/08/02/0631208/ ). Brazil, Germany, UK, Indonesia: [U].
- **F-Droid:** F-Droid's 2025 year-end report gives 4,061 apps in the main repo, about 21% reproducibly built, and 18 million cumulative updates and downloads (extrapolated). It gives no user count and no share of Android users. Source: https://f-droid.org/en/2026/01/23/fdroid-in-2025-strengthening-our-foundations-in-a-changing-mobile-landscape.html (2026-01-23). [U] for any per-country F-Droid usage.

### (g) Competition

- Germany: Finanzguru and Outbank are both established multi-banking and budgeting apps with large profiles (see (d)). Score 2.
- India: many PFM apps exist, but no comparator set was pulled in this pass. The score of 2 is a judgement.
- Other markets: [U]. Scores in column (g) for markets not listed here are blank by design.

### (h) Open banking and account aggregation

- **India, Account Aggregator (AA):** as of 30 September 2025, 126 institutions were live as both data provider and data user, 54 as provider only, 650 as user only, and 2.61 billion accounts enabled for sharing. Source: https://financialservices.gov.in/beta/en/account-aggregator-framework (government page, snapshot 2025-09-30). A separate figure: 20.8 crore accounts linked and 28.9 crore consents as of August 2025 (Swarajya, https://swarajyamag.com/amp/story/technology/from-digital-footprints-to-data-capital-how-account-aggregators-are-solving-credit-in-india, 2025). Counts differ by source, so use the government snapshot. AA is a live threat to the SMS feed for users who opt in, and a sign of demand. Score 3.
- **UK:** Open Banking's year-end 2025 update reports 16.5M user connections, up from 12.1M a year earlier. The figure counts connections, not unique people. Source: https://www.openbanking.org.uk/insights/2-billion-api-calls-and-15-million-users-a-landmark-month-for-open-banking-in-the-uk/ (2025-09-02) and the year-end update cited in the same search. The rail is mature, so it displaces SMS for a large share of users. Score 2.
- **Brazil, Open Finance:** consent counts vary by source: 62M (February 2025), 128M (undated, Portuguese outlet), about 154M active consents in December 2025 (Spanish outlet citing the Open Finance dashboard), and over 100M unique users with 166M active consents in April 2026 (vendor blog, https://bemobi.com/open-finance-reaches-100-million-users-and-accelerates-the-evolution-of-pix/). Pix payment initiation moved BRL 15.3B in 2025 (same vendor blog, citing the central bank). Brazil is a mature rail. Score 2 pending a primary-source check. Source for the 62M figure: https://itforum.com.br/noticias/open-finance-quatro-anos-consentimentos/ (2025-02).
- **United States, CFPB Section 1033:** the 2024 rule is enjoined and under reconsideration. A new proposal was sent to OIRA review in early August 2026 (https://www.consumerfinancemonitor.com/2026/08/06/cfpb-sends-new-section-1033-open-banking-proposal-to-oira-for-review/, 2026-08-06). Compliance dates conflict across sources (April 1 vs June 30, 2026), so [U]. The federal rail is uncertain, which leaves the SMS path more intact. Score 2 for the threat dimension because state bills and FDX adoption continue. Demand evidence is weak. Score 2 overall.
- **Nigeria:** formal open banking framework went live on 1 August 2025, after a 2021 framework and 2023 guidelines (https://kpmg.com/ng/en/insights/2025/10/open-banking-in-nigeria.html, 2025-10). Score 2.
- **Kenya:** no formal open-banking regulation found; M-Pesa Daraja API used by fintechs. Score 3 (demand, low displacement). Source: the same search, secondary commentary, 2025–26 [U].
- **South Africa:** no national framework; FSCA open-finance position paper was in progress for mid-2025 (secondary, [U] date). Score 3.
- **Gulf, Germany (PSD2), Indonesia, Philippines, Pakistan:** not researched in this pass. [U].

## 4. Other evidence

- **Diaspora (MEA, as of 2024):** global Indian diaspora about 35.42M, of which about 15.85M NRIs and 19.57M PIOs. Source: secondary summary of MEA data (https://www.arabnews.com/node/2597684/world and https://gulfnews.com/world/asia/india/indian-diaspora-ranks-world-s-biggest-at-35-4-million-1.500078123, 2025). MEA primary table: https://www.mea.gov.in/Images/CPV/4406-english-2026.pdf (2026; not opened).
- **Gulf, MEA annexure (2024 lakh figures converted):** UAE about 4.33M, Saudi Arabia about 2.65M, Kuwait about 1.01M, Qatar about 0.83M, Oman about 0.67M, Bahrain about 0.33M. The UAE figure conflicts with a January 2025 MEA list showing about 3.42M, so treat UAE as a range of 3.4M to 4.3M. Source: https://www.mea.gov.in/Images/CPV/LS196_A.pdf [U for date].
- **US:** about 5.4M (secondary, MEA-based). **UK:** about 1.76M (MEA January 2025 table; another source gives 1.34M). **Canada:** about 2.8M (MEA-based; another source gives 3.61M). Sources: https://www.mea.gov.in/Images/CPV/4407-01-english-2026.pdf and the secondary reports above.

## 5. Ranked shortlist (provisional, low confidence)

This ranking weighs the criteria against Rekhon's specific model: SMS feed for an Indian bank account, Android, offline, FOSS. Only markets with sourced evidence on at least four criteria are ranked. The list is short on purpose.

1. **Gulf, UAE and Saudi Arabia (diaspora bridge).** Largest Indian-origin populations outside India and the US (UAE about 3.4M to 4.3M, Saudi about 2.65M). Saudi Android about 69% (StatCounter, June 2026). Demand comes from people who keep Indian bank accounts (NRE/NRO) and need one rupee view of net worth. Unknown: whether Indian banks still send SMS alerts to a number abroad, and whether Gulf banks send SMS for local accounts. Confidence: L.
2. **United States (diaspora plus FOSS).** About 5.4M Indian-origin people, about 28M GitHub developers, Linux desktop about 5% (StatCounter, June 2025), and a privacy concern signal from Pew (73% lack control, 2023). Negatives: crowded market and an unsettled federal open-banking rule. Confidence: L.
3. **Pakistan (adjacent market, Android-heavy).** Android about 90% (secondhand), smartphone users about 71.6%, mobile banking app users about 79.2M (SBP, FY 2024-25, cited by Tribune: https://tribune.com.pk/story/2586505/mobile-banking-accounts-cross-120m, 2026-03-31). No SMS or privacy evidence. Confidence: L.
4. **United Kingdom (diaspora, but open banking is mature).** About 1.76M Indian-origin people; Open Banking at 16.5M user connections. Good fit on Android share if confirmed, but the mature rail is a direct threat to the SMS approach. Confidence: L.
5. **Bangladesh (Android-heavy, low evidence).** Android about 95% (StatCounter via secondary, July 2025). No SMS, PFM or ownership data confirmed. Ranked on Android share alone. Confidence: L.

Nigeria, Canada, Philippines and Germany are the next tier. Each has one or two strong criteria but gaps on others. Philippines has a credible SMS-alert case, but the OTP rules are tightening. Germany has strong privacy and FOSS scores but a crowded market.

**Best second market after India:** the Gulf, mainly UAE and Saudi Arabia, on the diaspora bridge. It is the only candidate with both a large Indian-origin population and an Android majority on a sourced figure. This is provisional: the SMS-alert question for both Indian accounts abroad and local Gulf accounts is the first thing to verify. If that fails, the UK is the fallback because of its diaspora, but its open-banking rail is the least favourable for the SMS approach.

## 6. Diaspora angle (bridge market)

- **Hypothesis:** NRIs in the Gulf, US, UK and Canada keep Indian bank accounts (NRE, NRO, savings). Indian banks send SMS alerts for those accounts. If that holds abroad, Rekhon's SMS feature works for the diaspora without any change, and the buyer has a direct reason to pay for a single rupee view of net worth.
- **Status:** [U]. No source in this pass confirms that Indian banks deliver SMS alerts to numbers abroad, or whether TRAI or the bank's own SMS routing limits this.
- **Next checks:** (1) an Indian bank's NRI FAQ on SMS alerts for NRE/NRO accounts; (2) the Gulf banks' SMS practice for their own customers; (3) an NRI-focused PFM or remittance survey with country figures.
- **Remittances:** a search snippet references large remittance growth to India from the US and UAE, with no figure extracted. [U].

## 7. Gaps and next steps

1. Pull the full GitHub Octoverse 2025 and 2026 country tables from github.blog, not secondary summaries.
2. Pull StatCounter mobile OS for each candidate by year (the /2025 URL variants), not the aggregators.
3. Fetch the Cisco 2025 benchmark PDF for country-level privacy concern (https://www.cisco.com/c/dam/en_us/about/doing_business/trust-center/docs/cisco-privacy-benchmark-study-2025.pdf). Look up the KPMG trust survey separately.
4. Check Eurobarometer directly (Digital Decade 2025, Special Eurobarometer 566) for country bank-trust tables.
5. Check Indian bank NRI pages on SMS alerts abroad (core to the diaspora bridge).
6. Pull Sensor Tower or Appfigures per-country finance-app spend for India, Gulf, US, UK, Brazil, Indonesia, Philippines.
7. Research the not-yet-covered candidates: Brazil (SMS and Android), Mexico, Colombia, Argentina, Turkey, Egypt, Malaysia, Thailand, Japan, South Korea, Netherlands, France, Sri Lanka, Nepal, Vietnam, Canada.
8. Verify the CFPB 1033 compliance dates (April 1 vs June 30, 2026) against the Federal Register.

## 8. Source list (all accessed 2026-11-28 via WebSearch snippets unless noted)

- https://gs.statcounter.com/os-market-share/mobile/saudi-arabia
- https://gs.statcounter.com/android-version-market-share/all/india
- https://www.pewresearch.org/short-reads/2024/02/05/8-charts-on-technology-use-around-the-world/ (2024-02-05)
- https://www.pewresearch.org/?p=92533 (2023 data)
- https://www.pewresearch.org/internet/2019/11/15/americans-concerned-feel-lack-of-control-over-personal-data-collected-by-both-companies-and-the-government/ (2019-11-15)
- https://newsroom.cisco.com/c/r/newsroom/en/us/a/y2025/m04/cisco-2025-data-privacy-benchmark-study-privacy-landscape-grows-increasingly-complex-in-the-age-of-ai.html (2025-04-02)
- https://financialservices.gov.in/beta/en/account-aggregator-framework (2025-09-30 snapshot)
- https://www.openbanking.org.uk/insights/2-billion-api-calls-and-15-million-users-a-landmark-month-for-open-banking-in-the-uk/ (2025-09-02)
- https://www.consumerfinancemonitor.com/2026/08/06/cfpb-sends-new-section-1033-open-banking-proposal-to-oira-for-review/ (2026-08-06)
- https://bemobi.com/open-finance-reaches-100-million-users-and-accelerates-the-evolution-of-pix/ (2026-04, vendor)
- https://itforum.com.br/noticias/open-finance-quatro-anos-consentimentos/ (2025-02)
- https://www.secondtalent.com/resources/countries-with-most-software-developers/ (secondary summary of Octoverse 2025)
- https://github.blog/2025-10-28-octoverse-a-new-developer-joins-github-every-second-as-ai-leads-typescript-to-1/ (2025-10-28)
- https://github.blog/2026-10-28-octoverse-commits-pushes-reach-new-highs-in-2026-as-developers-build-with-agents/ (2026-10-28, snippet only)
- https://f-droid.org/en/2026/01/23/fdroid-in-2025-strengthening-our-foundations-in-a-changing-mobile-landscape.html (2026-01-23)
- https://www.capco.com/intelligence/capco-intelligence/mobile-banking-blog-3-the-invisible-app (date [U])
- https://raiffeisen.hu/web/english/home/-/asset_publisher/jjIbQHsmRrau/content/introduction-of-transaction-push-notifications-and-new-security-sms-messages/maximized (2025-02-28)
- https://www.uob.com.sg/personal/digital-banking/pib/changes-to-sms-alerts.page (2025-04)
- https://mb.com.ph/2026/03/25/otp-era-ends-for-40-fintechs-as-bsp-anti-fraud-deadline-nears (2026-03-25)
- https://latinia.com/en/resources/how-to-prevent-push-notification-fatigue-in-banking (2025-09)
- https://www.mea.gov.in/Images/CPV/LS196_A.pdf (MEA annexure, 2024 data)
- https://tribune.com.pk/story/2586505/mobile-banking-accounts-cross-120m (2026-03-31)
- https://www.techspot.com/news/108701-linux-surpasses-5-market-share-us-desktops-first.html (mid-2025)
- https://kpmg.com/ng/en/insights/2025/10/open-banking-in-nigeria.html (2025-10)
- https://www.mea.gov.in/Images/CPV/4406-english-2026.pdf (2026; not opened)
