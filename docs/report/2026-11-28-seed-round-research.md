<!--
  Why:  Asked for on 2026-11-28: a competitor, design, seed-round and willingness-to-pay analysis,
        researched by several low-cost agents and written up using published seed-round skills.
  What: A seed-round research report for Rekhon. It follows the report template synthesised from
        the online and local fundraising skills (see seed-research/05-seed-skills.md): ledger,
        summary, wedge, problem, market, competition, moat, model, traction, GTM, financials, ask,
        risks, sources.
  Result: A founder can see whether, when and how much to raise, what an investor will check first,
          and which claims are still unverified.
  Changelog: 2026-11-28 — Created from five Haiku research agents; cross-checked by the lead agent.
-->

# Rekhon: seed-round research report

**Date:** 2026-11-28 · **Status of the product:** pre-release, solo founder, pre-revenue.
**Raw research (cited, with every source URL):** [`seed-research/`](seed-research/)
**Companion:** [global markets, communities and launch channels](2026-11-28-global-market-and-launch.md)

- [01 Competitors](seed-research/01-competitors.md)
- [02 Design](seed-research/02-design.md)
- [03 Seed round](seed-research/03-seed-round.md)
- [04 Willingness to pay](seed-research/04-willingness-to-pay.md)
- [05 Seed skills and template](seed-research/05-seed-skills.md)

**How to read the labels.**
- **[S] Sourced:** taken from a cited page.
- **[D] Derived:** arithmetic on sourced inputs.
- **[A] Assumption:** must be tested before it goes in front of an investor.
- **[U] Unverified:** found only in a single, secondary or conflicting source.

Most web figures were read from search snippets, not full pages. Treat this report as a research
brief, not an investor deck: the deck comes after the open items in §14 are closed.

---

## 1 · Executive summary

1. **The position is real and empty.**
   - No competitor reviewed explains each figure with the rule that produced it.
   - No Indian app reviewed reads bank SMS with an on-device-only guarantee.
   - The "high privacy, high intelligence" quadrant has only Rekhon in it. Its nearest neighbours
     are open-source tools with no automation (Actual Budget, Firefly III) and cloud apps (Cleo,
     Monarch, Copilot). [S/D]
2. **The market is large in users and thin in money.**
   - Bottom-up: about 73–102M salaried smartphone users (TAM), 6–18M reachable on Android (SAM),
     30k–180k users by year 3 (SOM). [D/A]
   - India's paid PFM software pool is about **USD 44.5M** (IMARC, narrow scope). [S, low confidence]
3. **A subscription alone does not pay for a VC round.**
   - At the year-3 SOM, a paid share of 0.7–2.1% and ₹849 net per payer give **₹1.8 lakh to
     ₹32 lakh a year**. [D]
   - That is small against a ₹3.5–5 Cr raise. The investor's first question will be how this
     becomes a venture-scale business.
4. **The seed climate is tight.**
   - Indian fintech seed funding was about **USD 177M in 2025, down ~40%**. [S]
   - The median seed ticket was about **USD 1M**. [S, one source]
5. **Recommendation: validate before you raise, then raise small.**
   - Close three blockers first: the Play SMS declaration (ADR-0013 already chose to ship the
     feature gated, with a fallback), a written SEBI investment-adviser opinion, and a
     willingness-to-pay test.
   - Then raise **USD 400–600K pre-seed** from a micro-VC plus angels (Better Capital, 100X.VC,
     Antler India, Blume's micro tier).
6. **The two biggest risks are regulatory and distribution, not product.**
   - SEBI's adviser rules turn on "for consideration", so a fee tied to advice is the trigger.
   - Google Play restricts READ_SMS to apps whose core function needs it.

---

## 2 · Company, wedge and why now

**One sentence:** an offline, on-device personal CFO for Indian money that computes its advice and
shows its working.

**Wedge:** privacy-first automation for Indians who distrust SMS-reading finance apps. The
category's cautionary tale is public. The Walnut SDK bundled in Truecaller was reported reading
SMS with trigger words like "salary" and "debit". [S, HuffPost India]

**Why now:**
- **DPDP Rules were notified in Nov 2025.** Most duties apply from about May 2027. An app that never
  receives data has a far smaller compliance surface than a cloud PFM. [S, needs counsel]
- **On-device ML is now good enough.** ML Kit OCR and on-device models make server-free automation
  practical.
- **The category is churning.** Mint shut down (2023–24, budgets lost on the move to Credit Karma).
  Fi Money stopped consumer banking in Mar 2026. Products built on free features disappear, and an
  app whose data lives on the phone survives its maker. [S]

## 3 · Problem

- People's money is scattered across UPI, several banks, cards, SIPs and loans. The free tools
  either need manual entry (Money Manager by Realbyte: about 20M installs, 4.6–4.8★ [S]) or send
  SMS and bank data to a server.
- Existing apps give verdicts, not reasons. A user cannot check why a budget alert or a "you can
  spend ₹X" figure is right.
- **Evidence gap [A]:** none of this is backed yet by Rekhon's own user interviews. A seed deck
  needs 15–30 interviews or a survey (n ≥ 500, see §14).

## 4 · Solution and product (as built)

The product is already built: 11 account types and net worth, 3-tap entry, on-device receipt OCR,
opt-in on-device SMS parsing, need/want/investment/asset/liability classes, budgets with pace and
month-end projection, card cycles, EMI amortisation, XIRR, a widget, a privacy blur, JSON export,
and English/Hindi/Kannada/Tamil strings. Every engine result carries provenance (engine, version,
rule, inputs).

**What the design review found** ([02](seed-research/02-design.md)): the proof exists in the data
but not on the screen.

| # | Design recommendation, ranked by impact on retention and conversion | Effort |
|---|---|---|
| 1 | Build a real **"How do we know?"** sheet, one tap from any figure: plain sentence, then inputs, then the rule. Today most cards show `RULE-EMF-MULT v1.0` in fine print; only Emergency Fund has a true expander | Medium |
| 2 | **Value-first onboarding.** Show the sample-data dashboard before asking for the PIN, SMS and figures (today value appears only after step 6) | Low–Med |
| 3 | **Decide the SMS permission strategy** before Play release (see §7, threat 1) | Medium |
| 4 | **Bundle subsetted Devanagari/Kannada/Tamil fonts.** Today they fall back to whatever the device has | Medium |
| 5 | **Stop hard-truncating amounts at 200% font size** | Low–Med |
| 6 | **Home: one answer, three alerts, one link.** It carries about eight answers today | Medium |
| 7 | **Rewrite rule citations as plain sentences;** keep the ID as a footer | Low |
| 8 | **Trust strip after the lock screen:** "No account · offline · open source · stays on this phone" | Low |
| 9 | **"Share masked screenshot"** export (FLAG_SECURE blocks all screenshots today) | Medium |
| 10 | **Decide monetisation before designing a paywall.** No billing code exists yet | Low |

Also found: `docs/Design.md` still describes the old teal `#00696E` and Roboto palette. The code
uses mint `#2DD4BF` with Outfit and Inter (ADR-0083). *Verified by the lead agent against the
code.*

## 5 · Market sizing

**Bottom-up (users).** Inputs from MoSPI PLFS 2025 [S]: 616M workers × 23.6% salaried ≈ 145M [D].

| Layer | Logic | Low | High |
|---|---|---|---|
| TAM | 145M × smartphone share 50–70% [A] | 73M | 102M |
| SAM | × Android 80–90% [A] × tracks spending 10–20% [A] | 6M | 18M |
| SOM (yr 3) | × 0.5–1% [A] | 30k | 180k |

- **Sensitivity:** the "tracks spending" share moves SAM the most. At 5%, SAM halves.
- **Top-down cross-check:**
  - India PFM software is about USD 44.5M in 2025 (IMARC). [S, low confidence]
  - Global estimates run from USD 1.4B to 2.9B (conflicting). [S]
  - The two views disagree by far more than 2×. The gap is the business-model problem in §8: many
    users, little paid software spend.
- **Ceilings (not user counts):**
  - About 237.7M demat accounts (Aug 2026). [S]
  - UPI ran 24.07B transactions in Sep 2026. [S]
  - Account Aggregator: 223M users linked accounts (Sep 2025, DFS). [S]
  - Account Aggregator: 5.96 crore PFM users (Sahamati, Jun 2026). [S, secondary]

## 6 · Competitive landscape

**Tiers.**
- **Direct (India PFM):**
  - Money Manager (Realbyte).
  - Fold. AA-based; Fold Plus ₹999/yr per a secondary source. [U]
  - Jupiter. AA-based; raised ₹115 Cr in Oct 2025 at about a $600M flat valuation. [S]
  - Wallet and Spendee.
- **Adjacent (money apps with tracking):**
  - CRED, which owns Kuvera. Series H of about $900M in Jun 2026, led by Meta. [S, size disputed]
  - INDmoney. Series D $75M, 2022. [S]
  - ET Money, sold to 360 ONE for about ₹366 Cr. [S]
  - Jar. ₹208 Cr revenue in FY25. [S]
  - Bachatt. $12M Series A. [S]
  - Moneyview. Started as a budgeting app; now a lender.
  - Axio, formerly Walnut; now BNPL.
- **Aspirational (global):**
  - Monarch. $75M at $850M, May 2025; about 500k paying subscribers. [S/U]
  - YNAB. $109/yr. [S]
  - Copilot. $95/yr; no Android app. [S]
  - Cleo. About 1.3M paying subscribers. [U, Sacra]
- **Open source:**
  - Actual Budget. About 23–28k GitHub stars; funded by donations.
  - Firefly III. AGPL-3.0; self-hosted.
- **Substitutes:** spreadsheets, bank apps, UPI app histories, doing nothing.

**Positioning map (privacy × intelligence, analyst judgement):**

```
                 high intelligence
                        │
   Cleo, Monarch,       │        ★ Rekhon
   Copilot, Rocket      │  (rule-based, on-device, shows the work)
                        │
 low privacy ───────────┼─────────────── high privacy
   (cloud / SMS-cloud)  │
   Moneyview, Axio,     │   Jupiter, Fold, INDmoney (AA: mid privacy)
   Jar, Bachatt         │   Actual, Firefly III, Money Manager
                        │
                 low intelligence
```

**Benchmark highlights** (full matrix in [01 §2](seed-research/01-competitors.md); most competitor
cells are "?" until the apps are installed and tested):

| | Rekhon | Money Manager | Fold | Jupiter | Monarch | Actual |
|---|---|---|---|---|---|---|
| No account, data stays local | Y | ? | N (AA) | N (AA) | N | Y |
| SMS automation | on-device, opt-in | ? | ? | ? | n/a | N |
| Explains every figure | Y | not found | not found | not found | not found | not found |
| Open source | Y | N | N | N | N | Y |
| Android | Y | Y | Y | Y | ? | ? |
| Paid tier | none yet | ₹99 ad removal [U] | ₹999/yr [U] | ? | $99.99/yr | free |

## 7 · White space, moat and threats

**White space:**
1. On-device SMS automation for India.
2. Show-the-work figures.
3. Open source with Indian specifics (card cycles, EMI, INR).
4. Budgets with pace, for people Mint left behind.

Detailed gap analysis: [2026-11-28-market-gaps.md](2026-11-28-market-gaps.md).

**Moat (be honest with investors).** The code is open source, so features are not the moat. The
moat is:
- trust that can be checked (anyone can read the code);
- the versioned, cited rulebook and engine provenance;
- accumulated India-specific parsing (bank SMS formats, tax regimes);
- the brand of being the app that never asks for your data.

A cloud competitor cannot claim the privacy position without rebuilding its architecture.

**Threats:**
1. **Play SMS policy.** READ_SMS is allowed only for core functionality, with a declaration.
   Rekhon positions SMS as an optional switch, which may fail the core-functionality test. [S,
   Play policy page]
2. **Account Aggregator becomes the default bank-data path** (growing about 164% a year per
   Sahamati). Rekhon has AA "designed, not built" (ADR-0074).
3. **Well-funded incumbents:** CRED, Jupiter, INDmoney.
4. **Free baselines:** Money Manager (20M installs); privacy-first open-source peers.
5. **Category trust damage** from SMS-reading apps; users may not see the difference.

## 8 · Business model and unit economics

**Willingness-to-pay evidence** ([04](seed-research/04-willingness-to-pay.md)):

- **Google Play fee:** 15% on subscriptions in India. [S, Play fee page, verified]
- **Freemium conversion** (RevenueCat 2026, day-35 download-to-paid):
  - median 2.1%; India/SE Asia 0.7%; India/SE Asia top quartile 1.9%. [S]
  - Hard paywall: 10.7%. The design agent quoted this as "trial-to-paid"; the fetched page labels
    it download-to-paid, and that is used here.
- **Price anchors:**
  - Play Pass: ₹99/month at its 2022 launch. [S]
  - Money Manager ad removal: ₹99 one-time. [U]
  - ET Money Genius: ₹249/month at launch. [S, launch-era]
- **Current INR prices for INDmoney, Fi, Jupiter and ET Money could not be verified.**
- **App spending is growing:** India app consumer spend was $345M in Q2 2026, up 35% a year. [S,
  Sensor Tower]
- **Payment rails are not a barrier:** the RBI e-mandate no-OTP limit is ₹15,000, far above any
  plan below. [S, news]

**Pricing hypothesis [A]:**

| Tier | Price | Contents |
|---|---|---|
| Free (Core) | ₹0 | Everything privacy- and safety-related, the offline core, export. Never paywalled |
| Supporter | ₹149/yr or pay-what-you-want | Badge, early builds; no feature gate |
| Pro | ₹999/yr or ₹2,499 lifetime | Multi-year forecast, scenario simulator, tax-year summary, CSV/XLSX/PDF export, multiple profiles, rulebook packs |

Paywall rules that follow from the project's binding principles (P-01, P-02, P-04):
- never gate privacy features;
- never gate the offline core;
- never make a number harder to check for free users.

**Revenue at Play's 15% fee:** ₹999 → **₹849 net per payer** [D].

| Active users | 0.7% paid | 2.1% paid |
|---|---|---|
| 10,000 | ₹59,430/yr | ₹1,78,290/yr |
| 100,000 | ₹5,94,300/yr | ₹17,82,900/yr |
| 1,000,000 | ₹59,43,000/yr | ₹1,78,29,000/yr |

The arithmetic was re-checked by the lead agent (payers × ₹849).

**What this means.** Subscriptions reach about ₹1.8 Cr a year only at 1M active users and the global
median conversion. Ways to make the venture case, each tested against Rekhon's rules:

| Path | Fits the rules? | Note |
|---|---|---|
| Paid Pro features (above) | Yes | Base case; small |
| Lifetime / supporter / donations | Yes | Actual Budget's Open Collective balance was about $36.8k in Jul 2026, enough for running costs only |
| Commercial licence (AGPL plus commercial) | Yes | B2B: banks, wealth firms or employers embedding the on-device engine. This is likely the real venture story and is untested |
| Tax/CA export tie-in (data stays on the device, user-initiated) | Yes, with care | Freelancers are the segment most likely to pay |
| Distribution commissions or lending (the ET Money and Axio model) | **No** | Conflicts with P-07 "advice, never orders" and pulls the app into SEBI's adviser rules |

**CAC, LTV, payback: none measured yet [U].** Seed investors will accept that as long as there is a
plan to measure them (§10).

## 9 · Traction

- **Today:** a working product on `dev`; no public release and no users. That is a pre-seed profile.
- **What investors want next:**
  - D30 retention by cohort;
  - activation (first full month of data);
  - SMS and receipt opt-in rates;
  - a waitlist, or fake-door taps on Pro.
- **Retention benchmarks are weak.** Published finance D30 retention runs from 2% to 17.6%,
  depending on source and definition. [U] Set targets from Rekhon's own first cohorts, not from
  these figures.

## 10 · Go-to-market

- **Channels to test first [A]:**
  - open-source communities (GitHub, Reddit r/IndiaInvestments, r/personalfinanceindia);
  - privacy and tech press;
  - the founder's LinkedIn showcase (already planned in `docs/linkedin-showcase-plan.md`);
  - F-Droid as a channel that avoids the Play SMS restriction.
- **Validation sequence** (from [04 §5.5](seed-research/04-willingness-to-pay.md)):
  1. A Van Westendorp price survey (n ≥ 100 per segment).
  2. A fake-door "Pro, notify me" button.
  3. A landing page with two prices (₹999/yr vs ₹2,499 lifetime).
  4. A donation button.
- **Write the decision thresholds down before running the tests.**

## 11 · Team

Solo founder. Investors will treat this as a key-person risk, so the use of funds puts 45% into one
or two engineers (§13). Founder-market fit to state in the deck: built the full engine stack,
the governance (ADRs, SonarQube, golden tests) and India-specific domain logic alone.

## 12 · Financial model summary (18 months, illustrative)

| Case | Installs at month 18 | Paid share | Revenue run-rate |
|---|---|---|---|
| Bear | 30k | 0.7% | about ₹1.8 lakh/yr |
| Base | 50k | 1.4% | about ₹5.9 lakh/yr |
| Bull | 180k | 2.1% | about ₹32 lakh/yr |

[D/A] Payers × ₹849. The base case uses the midpoint conversion. Installs are treated as active
users, which flatters every case. The **raise funds runway, not revenue**. Revenue mainly proves
that people will pay.

## 13 · Ask and use of funds

**Ask:**
- **USD 400–600K** pre-seed/seed, as a SAFE/iSAFE with a post-money cap, or priced if a lead
  insists. [A]
- That is about ₹3.5–5 Cr at ₹83/USD. **The agent's FX rate is stale; refresh it.**
- Make it a lead cheque of USD 250–400K plus USD 100–200K from angels.

**Dilution (illustrative):** USD 500K at a USD 3M / 5M / 8M post-money gives 16.7% / 10% / 6.25%.
**No sourced Indian seed valuation benchmark was found.**

| Use (on USD 500K) | Share | Amount |
|---|---|---|
| Engineering (1–2 hires) | 45% | $225K |
| Security audit (SQLCipher, Keystore, E2EE backup) | 10% | $50K |
| Legal: SEBI adviser opinion, DPDP, AA/FIU | 10% | $50K |
| User research and pricing tests | 10% | $50K |
| Design, accessibility, Indic fonts | 5% | $25K |
| Play, devices, tools, optional proxy | 5% | $25K |
| Reserve | 15% | $75K |
| **Total** | **100%** | **$500K** |

**Milestones [A]:**

| Months | Milestone |
|---|---|
| 0–3 | Legal opinions back; 300 closed-beta users; survey n ≥ 500 |
| 3–6 | Public Play release; first D30 cohort; first hire |
| 6–9 | 10k installs; decide whether to build Account Aggregator |
| 9–12 | Audit closed; E2EE backup beta; pricing test live |
| 12–18 | 30–50k installs; paid conversion against a pre-set threshold; decide on the next round |

**Investors to approach first** (cheque sizes conflict between sources; see
[03 §3](seed-research/03-seed-round.md)):

| Investor | Cheque (as reported) | Why |
|---|---|---|
| Better Capital | USD 250K–1M, 8–12% at pre-seed | India ConsumerTech AI-first thesis; solo-GP speed |
| 100X.VC | about ₹25L–1.25 Cr via iSAFE | First-cheque specialist |
| Antler India | USD 300K + up to 200K | Pre-seed, AI tilt in 2026 |
| Blume Ventures | Founders Fund USD 25–100K; core USD 200K–2.5M | Fund V raising; consumer and fintech |
| Accel Atoms (AI) | up to USD 1M | The on-device AI story fits; skews larger |
| Kae Capital | USD 1–3M | Better fit at the next round |
| IAN, LetsVenture | angels; ranges conflict | Fill the round |

**Comparable deals:**
- Finanjo: ₹1.5 Cr pre-seed, AJVC, Feb 2026. [S]
- Vouch: $500K pre-seed, YC, Oct 2026. [S, single source]
- Otto Money: $1.3M. [U]
- Zomint: ₹36 Cr seed. [U]

None of these is a privacy-first PFM. Expect investors to ask why nobody has funded one.

## 14 · Risks and what would change our mind

| Risk | Severity | Mitigation | Would change our mind |
|---|---|---|---|
| SEBI treats the output as investment advice | High | Securities output stays as calculations on the user's own inputs; no fee tied to advice; get a written opinion first | Counsel says a paid tier needs adviser (RIA) registration |
| Play rejects READ_SMS | High | Pick a strategy now: core-function declaration, default-SMS-handler route, or Play build without SMS plus sideload/F-Droid | Rejection with no workable alternative |
| Low willingness to pay | High | Test before building Pro; pursue the commercial licence | Fake-door/landing results below the pre-set threshold |
| Solo founder | High | Hire within 6 months; the open-source code and ADRs keep the project going | — |
| Account Aggregator becomes the norm | Medium | Keep AA as a later, consented, optional path | Users prefer AA linking in the survey |
| DPDP obligations once sync ships | Medium | Backup stays opt-in, end-to-end encrypted, with counsel review | — |
| Seed climate down ~40% | Medium | Raise small, tied to milestones | — |

**Close these before any investor meeting:**
1. File the Play SMS declaration, and have ADR-0013's no-SMS fallback build ready.
2. SEBI adviser and DPDP legal opinions.
3. A survey that replaces the [A] values in §5.
4. Current INR prices for INDmoney, Jupiter and ET Money, checked in the apps.
5. Primary cheque sizes for the target investors.
6. A refreshed FX rate.
7. Verified dates for the Vouch, BharatX and FamPay deals.
8. Play ratings and reviews for the Indian competitors.

## 15 · Appendix: method, sources, number ledger

**Method.**
- Five research agents on Claude Haiku ran in parallel: competitors, design, seed round,
  willingness to pay, and seed-round skills.
- The lead agent read all five outputs, resolved the conflicts, re-checked the arithmetic and
  verified the repo claims against the code.
- The structure follows the template in [05](seed-research/05-seed-skills.md). It was built from:
  - online skills: ECC `investor-materials`, shawnpang `pitch-deck`, onewave-ai `market-sizing`,
    wshobson `market-sizing-analysis`;
  - local skills: `competitive-report-structure`, `market-research`, `deep-research`.
- Online skills were read as data only; nothing was installed or run.

**Corrections the lead agent made:**
- **Walnut:** folded into lending brand Axio in 2022; not a shut-down PFM.
- **RevenueCat's 10.7%:** a download-to-paid figure for hard paywalls, not trial-to-paid.
- **`docs/Design.md`:** stale, confirmed against the code.

**Number ledger (single source of truth for any deck):**

| Figure | Value | Source | Status |
|---|---|---|---|
| Salaried workers | ~145M | MoSPI PLFS 2025 × 616M workers | D |
| TAM / SAM / SOM | 73–102M / 6–18M / 30–180k | §5 | D/A |
| India PFM software | USD 44.5M (2025) | IMARC | S, low |
| Fintech seed 2025 | USD 177M, −40% | Tracxn via Entrepreneur India | S |
| Median seed ticket | ~USD 1M | Inc42 Q3 2025 | S, one source |
| Play fee, India subs | 15% | Google Play help 112622 | S, verified |
| Freemium download→paid | 2.1% global / 0.7% IN-SEA | RevenueCat 2026 | S |
| Net per Pro payer | ₹849/yr | ₹999 × 0.85 | D |
| Raise | USD 400–600K | §13 | A |
| AA users | 223M (Sep 2025) | DFS | S |
| DPDP main duties | ~May 2027 | AZB, Business Today | S |

Every URL and date is in the raw files in [`seed-research/`](seed-research/).
