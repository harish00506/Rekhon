<!--
  Why:  Asked for on 2026-11-28, after the India seed-round report: which markets worldwide suit
        Rekhon best and have the most room to grow, where like-minded people gather, and where to
        publish to get attention and testers.
  What: A global market, community and launch-channel report. It is the companion to
        2026-11-28-seed-round-research.md and uses the same labels and the same skill-derived
        structure (findings first, evidence tables, risks, sources).
  Result: A founder can pick a second market, see what porting it costs, and follow a sourced,
          rule-aware launch sequence to the first testers.
  Changelog: 2026-11-28 — Created from five Haiku research agents; cross-checked by the lead agent
             against the repo (ADR-0013, ml/ocr/build.gradle.kts).
-->

# Rekhon: global markets, like-minded communities and where to launch

**Date:** 2026-11-28 · **Companion to:** [seed-round report](2026-11-28-seed-round-research.md)
**Follow-up:** [developed markets (US/UK/EU): comparison and entry plan](2026-11-28-developed-markets-entry.md)
**Raw research (every URL and date):** [`global-research/`](global-research/)

- [01 Market scoring](global-research/01-markets.md)
- [02 Porting and regulation](global-research/02-porting-regulation.md)
- [03 Communities](global-research/03-communities.md)
- [04 Launch channels](global-research/04-launch-channels.md)
- [05 SMS-native markets](global-research/05-sms-markets.md)

**Labels.**
- **[S] Sourced:** taken from a cited page.
- **[D] Derived:** arithmetic or reasoning on sourced inputs.
- **[A] Assumption:** must be tested.
- **[U] Unverified:** a single source, a snippet only, or sources that conflict.

Most figures came from search snippets. Each one should be checked at its source before it is
quoted publicly.

---

## 1 · Findings first

1. **Rekhon has two markets, not one, because its two big strengths travel differently.**
   - **On-device SMS automation** fits countries where every money movement produces a text
     message. Those are Kenya, Nigeria, Pakistan, Bangladesh, Vietnam, Saudi Arabia and India.
   - **Privacy, open source and "show the work"** fit people who think the way the project does,
     wherever they live. Those are the global privacy and FOSS communities, many of them in the
     US and EU.
2. **Users: stay India-first.** The SMS feature is built for Indian banks, the rulebook and tax data
   are Indian, and India has about 21.9M GitHub developers, the second-largest developer base on
   GitHub. [S] Nothing beats the home market for a first cohort.
3. **Attention and testers: go global from day one, without porting.** Privacy and FOSS users test
   the core (offline, no account, export, the explanation) no matter which currency the app uses.
   They are the people who star repos, file bugs and write about apps.
4. **Second market, for revenue: the Gulf, with the Indian diaspora as a bridge.**
   - Saudi rules require a free SMS for every transaction on personal accounts, switched on by
     default (SAMA rule 2011, fetched). [S]
   - About 2.65M Indian-origin people live in Saudi Arabia and 3.4–4.3M in the UAE. [S, MEA,
     ranges conflict]
   - NRI alerts from Indian banks still reach the Indian number on file. ICICI charges NRIs no
     alert fee. [S]
5. **Second market, for growth: Kenya.**
   - M-PESA sends a confirmation SMS for every movement, to about 40M monthly users. [S, counts
     conflict]
   - Android is 94.9% of phones. [S, StatCounter Oct 2026]
   - Demand is proven: SMS-reading trackers already exist there (M-Ledger from Safaricom,
     Thamani, PesaTrack, and an open-source "Ledger"). [S] A Kenyan contributor could add M-PESA
     rules as data.
6. **Skip, for the SMS feature:** the US (Android 48%), UK (50%) and Canada (35%). They are
   iOS-heavy and push-notification-led, and the UK has mature open banking (16.5M connections).
   Indonesia is also out: BCA ended SMS notifications for inactive customers in Jan 2026. [S] These
   countries are attention markets, not user markets.
7. **Two blockers apply in every country:**
   - **Google Play's SMS policy is global.** Reading bank alerts is not one of its listed
     exceptions. ADR-0013 already accepts this risk, with a fallback.
   - **ML Kit is proprietary** (`ml/ocr/build.gradle.kts`, `com.google.mlkit:text-recognition`
     16.0.1), which keeps the app out of F-Droid's main repository. Plan a FLOSS build without it.
     *Both verified in the repo by the lead agent.*

---

## 2 · Which markets suit Rekhon

### 2.1 Fit of the SMS feature (the feature that differentiates)

| Market | Transaction SMS | Android share (Oct 2026) [S] | Existing SMS trackers | Read |
|---|---|---|---|---|
| **India** | High (the app is built for it) | ~95% [U, aggregator] | Cloud SMS apps (Moneyview, ex-Walnut) | Home market |
| **Kenya** | High: M-PESA SMS on every movement | 94.9% | M-Ledger, Thamani, PesaTrack, Ledger (OSS) | Best SMS-native market |
| **Nigeria** | High: bank SMS, charged at cost; email must be free (CBN) | 86.6% | None found | Fee pain makes people switch SMS off, which is a risk |
| **Pakistan** | High: bank SMS (SBP free-alert rule, weak compliance) | 91.6% | None found | Open field; Rs 18.7bn a year in bank SMS revenue |
| **Bangladesh** | Medium: bank SMS charged Tk 200–300 a year; instant-SMS order Mar 2026 | 92.7% | None found | Wallet SMS (bKash/Nagad) [U] |
| **Vietnam** | High but falling: paid balance-change SMS; banks moving to apps | ~60% [U] | Money Lover (paid bank linking, not SMS) | Shrinking window |
| **Saudi Arabia** | High: free per-transaction SMS required by SAMA | 58–69% [S, StatCounter cuts conflict] | [U] | Revenue market plus diaspora |
| **UAE** | Medium: card SMS free; approvals moving to app push | 80.7% | [U] | Diaspora |
| **Philippines** | Medium: SMS OTPs being replaced by June 2026; alerts remain | 86.3% | [U] | Watch |
| **Indonesia / Brazil / Mexico** | Low–Medium: app push, Pix | 79% / 74% / 74% | [U] | Not for SMS |
| **US / UK / Germany / Canada** | Low: push-led, open banking | 48% / 50% / 72% / 35% | — | Attention markets |

### 2.2 Ranking (fit × growth × reach to like-minded people)

| Rank | Market | Why | Biggest unknown |
|---|---|---|---|
| 1 | **India** | Built for it; largest Android and developer base; existing r/IndiaInvestments promo threads | Play SMS declaration |
| 2 | **Global privacy/FOSS community** (not a country) | The "like-minded" audience: testers, contributors, press, trust | Needs the F-Droid-clean build |
| 3 | **Gulf + NRI diaspora** | Saudi SMS mandate; higher willingness to pay; Indian accounts already parse | Whether NRIs keep their Indian SIM; Gulf bank SMS formats |
| 4 | **Kenya** | Every M-PESA movement is an SMS; 95% Android; open-source peers to learn from | Safaricom's new sender masking and "Jumbe" SMS may reduce parseable data |
| 5 | **Pakistan / Bangladesh** | SMS-heavy, Android-heavy, no SMS tracker found | Willingness to pay; local regulation [U] |

**Diaspora as the bridge.** About 35.4M overseas Indians, of whom about 15.85M are NRIs [S, MEA
via secondary]. The largest groups are in the US (about 5.4M), UAE (3.4–4.3M), Canada (2.8–3.6M),
Saudi Arabia (about 2.65M) and the UK (1.3–1.8M). Their Indian accounts need no porting. They are
also the easiest paying segment to test.

---

## 3 · What going abroad costs

### 3.1 Porting ([02](global-research/02-porting-regulation.md), read from the repo)

| Component | India-specific? | Effort per new country |
|---|---|---|
| Money type (Long minor units), ledger, engines, Clock, rulebook mechanism | No, portable | — |
| Currency and number formatting (`MoneyFormatter`, 2-2-3 grouping), INR and Asia/Kolkata defaults | Yes | **S** |
| SMS sender and currency rules (`DefaultSmsEngine`). No per-bank parser code exists; rules are data | Yes | **S–M** per market |
| Merchant rules and festival calendar | Yes | **M** |
| Languages (en/hi/kn/ta today) | Per locale | **S** + translation |
| Tax engine and data (`tax-kb-fy2025-26.json`, `TaxKnowledge.kt`), EPF/PPF/NPS | Yes | **L**. Turn it off outside India rather than port it |
| Account Aggregator interface | Yes | **L**. Not needed elsewhere |

**Read:** a "core plus SMS rules" port for Kenya or the Gulf is a small-to-medium job because the
rules are data rows. A full port including tax is large and isn't needed for a first cohort.

### 3.2 Regulation (not legal advice; local counsel before launch)

| Market | Advice-licensing risk | Data-law exposure if the developer receives nothing |
|---|---|---|
| EU (Germany), UK, US | Low for generic budgeting; **high** for tailored investment output | Household or personal-use exemptions likely cover it (GDPR Art. 2(2)(c) verified; Recital 18 [U]) |
| Brazil | CVM Resolution 19 covers personalised advice | LGPD Art. 4 I exemption |
| Kenya | 2025 rules name robo-advice | Data Protection Act s.51 exemption |
| Nigeria | 2021 robo-advice rules | NDPA exemption (section number [U]) |
| UAE | Portfolio-advice licence | [U] |
| Indonesia, Philippines | Unsettled [U] | PDP Law 2(2); PH s.4 exemptions |

**The rule that travels everywhere:** keep investment output as calculations on the user's own
inputs, with no product picks and no fee tied to advice. Adding telemetry, sync or a server proxy
removes the data-law exemption in every market.

---

## 4 · Where like-minded people are

Ranked by reach × fit ([03](global-research/03-communities.md)). Reddit blocked direct reads, so
**check each sidebar before posting**.

| # | Community | Route allowed for self-promotion | Angle |
|---|---|---|---|
| 1 | r/IndiaInvestments | Monthly **"Show II"** promo thread only (mirror) | "Every number shows its rule"; SMS parsed on the device |
| 2 | r/personalfinanceindia, r/FIREIndia | Check the sidebar for a promo thread [U] | Runway and forecast explanations |
| 3 | r/fossdroid (about 53k, ~2024) | Release or F-Droid availability note [U] | AGPL, no Google services |
| 4 | Privacy Guides forum | **Project Showcase only.** One thread; developer affiliation verified | No account, no server, on-device SMS |
| 5 | F-Droid / IzzyOnDroid | Inclusion request, not promotion | FLOSS build |
| 6 | The New Oil, Techlore (newsletters) | Pitch by email | A privacy app whose offline design can be checked |
| 7 | r/privacy (about 1.5M, 2023) | Modmail first | Mechanism first, product second |
| 8 | r/degoogle | Sidebar [U] | Works without Play Services (FLOSS build) |
| 9 | **Show HN** | Must be "easy to try… without signups". "Don't ask friends to upvote" (quoted) | A no-account app fits this rule perfectly |
| 10 | GDG India (about 29k across groups) | Offer a talk | Kotlin/Compose engineering |
| 11 | Kotlin Slack (about 19k) | Ask the mods | Money as Long paise; deterministic engines |
| 12 | r/androiddev | Monthly showcase thread only | Screenshots plus the architecture |
| 13 | Indie Hackers | "Show IH"; about 80/20 value to promotion [U] | Solo build-in-public |
| 14 | Local-first community (localfirstweb.dev, Ink & Switch) | Talk or write-up | An offline-first app with no sync |
| 15 | Kenya and Gulf groups | Not researched [U] | Only after the SMS rules for those markets exist |

**Avoid for now:**
- r/personalfinance: it is strict, so answer questions and disclose that you built the app.
- Bogleheads.
- Lemmy's privacy community: it requires a Privacy Guides listing first.
- UK and EU finance subreddits: wait until the currency is configurable.

---

## 5 · Where to publish the app

### 5.1 Distribution ([04](global-research/04-launch-channels.md))

| Channel | Rules that matter | Effort | Verdict |
|---|---|---|---|
| **GitHub Releases + Obtainium** | Signed APK per tag; no review | Very low | **Do first.** Works worldwide today |
| **IzzyOnDroid** | OSI/FSF licence; **APK up to ~30 MB**; Fastlane metadata; manual first review via GitLab | Low–Med | **Early F-Droid-ecosystem step.** Check the APK size, since fonts and MediaPipe add weight |
| **F-Droid main repo** | Whole build FLOSS; Play Services and Firebase barred; **ML Kit is proprietary** | Med–High | Needs a `floss` flavour without ML Kit (OCR off, or an open-source engine). Timeline [U] |
| **Google Play closed test** | **12 testers opted in for 14 days** for personal accounts created after 13 Nov 2023 (official page) | Medium, about 3 weeks | Start in week 1. Recruit real users; paid or bot testers risk the account |
| **Play READ_SMS declaration** | A core-use declaration plus a demo video. Bank-alert parsing is not a listed exception | High | Follow ADR-0013's fallback: file the form; if refused, ship Play without SMS and keep SMS on GitHub/IzzyOnDroid |
| **Indus Appstore (India)** | Self-serve; free for the first year (2023 terms) | Low | Good fit for India [U on current terms] |
| **Accrescent** | Allowlist by email; split APKs | Medium | Later; a privacy-focused store |
| Amazon, Samsung, Huawei | Terms conflict [U] | Medium | Skip for now |

### 5.2 Launch and attention

| Channel | Rule or requirement | Verdict |
|---|---|---|
| **Show HN** | A working build, no signup, no vote requests | Best fit for the no-account app; stay in the comments for 3–6 hours |
| **Product Hunt** | Vote rings removed, paid votes banned; best day disputed (Saturday has the lowest top-5 bar vs the usual Tue–Thu) [U] | After Show HN; ask people to *try* it, not to vote |
| **AlternativeTo** | New accounts wait 1 week before submitting | List as an alternative to **Mint** (closed), YNAB and Money Manager |
| **Privacy Guides listing** | Needs a threat model, a security whitepaper and audit status | Later milestone. The seed round already budgets the audit |
| awesome-privacy / awesome-android-apps / OpenAlternative | PR-based [U] | Cheap backlinks |
| dev.to / Hashnode / Medium | Technical write-ups | "Money as Long paise", "An offline AI that cannot invent numbers" |
| LinkedIn series (already planned) | — | Indian fintech and developer reach |
| Press: It's FOSS, XDA, Android Police, YourStory, Inc42 | Pitch an angle, not a launch notice | Week 6 |

### 5.3 Six-week sequence

| Week | Do | Done when |
|---|---|---|
| 0 (prerequisites) | Add a `floss` build flavour without ML Kit; signed GitHub Releases; Fastlane metadata; check the APK size against 30 MB | A FLOSS APK builds |
| 1 | Play closed test live; recruit 15+ real testers (GDG, university, r/AndroidClosedTesting under its rules); GitHub release v0.x | 12+ opted in |
| 2 | Submit to IzzyOnDroid; first engineering post; LinkedIn week 1; AlternativeTo account (starts the 1-week wait) | Submission filed |
| 3 | Post in r/IndiaInvestments "Show II" and r/androiddev showcase; Privacy Guides Project Showcase; Indus listing | First 100 testers outside Play |
| 4 | File the Play production request and the READ_SMS declaration with a video; fix beta bugs | Day 14 of the closed test passed |
| 5 | **Show HN** (Tue–Thu morning US time); AlternativeTo listing; second write-up | HN post live |
| 6 | Product Hunt; pitch The New Oil, Techlore, It's FOSS and YourStory; submit to F-Droid if the FLOSS build is ready | Pitches sent |

**Pitfalls:**
- Play SMS rejection.
- Testers dropping below 12 during the 14 days.
- Reddit spam bans for posting outside the sanctioned threads.
- Product Hunt vote-ring removal.
- Posting a waitlist on Show HN, which is not allowed.

---

## 6 · Open items

1. Gulf bank SMS formats (ENBD, ADCB defaults [U]), and whether NRIs keep their Indian SIMs. A
   10-question survey in Gulf Indian groups would settle it.
2. Kenya: how Safaricom's sender masking and "Jumbe" SMS affect what can be parsed. Find a Kenyan
   tester before building rules.
3. F-Droid: confirm the ML Kit position with the F-Droid team, and how long inclusion takes.
4. Live subscriber counts and sidebar rules for each subreddit (Reddit blocked direct reads).
5. Willingness to pay by country: no per-country finance-app spend data was found.
6. Play's current READ_SMS policy text, re-read before filing.

## 7 · Method

- Five agents on Claude Haiku: market scoring, porting and regulation (read from the repo),
  communities, launch channels, and a fill-in agent for SMS-native markets.
- The first market pass was too thin: Brazil, Vietnam and Canada were missing, and the Gulf ranking
  rested on an unchecked guess. The fill-in agent closed those gaps.
- The lead agent:
  - verified the Play SMS position against ADR-0013;
  - verified the ML Kit dependency against `gradle/libs.versions.toml` and `ml/ocr/build.gradle.kts`;
  - resolved the conflicting Saudi Android figures by quoting the range.
