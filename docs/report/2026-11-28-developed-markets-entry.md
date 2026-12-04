<!--
  Why:  Asked for on 2026-11-28: compare Rekhon with the apps people already use in the US and other
        developed markets, and work out how to enter those markets.
  What: A comparison and entry plan for the US, UK, EU, Canada and Australia/NZ. It follows the
        global report, which ranked these as attention markets rather than SMS markets.
  Result: A founder can see where Rekhon beats the incumbents, what it lacks, what the code needs,
          and a phased, gated path into the US.
  Changelog: 2026-11-28 — Created from three Haiku research agents; the lead agent verified the
             MoneyFormatter and java.time claims against the code.
-->

# Rekhon in the US and other developed markets: comparison and entry plan

**Date:** 2026-11-28
**Related reports:** [global markets](2026-11-28-global-market-and-launch.md) ·
[seed round](2026-11-28-seed-round-research.md)
**Raw research:**
- [01 Competitors](developed-research/01-competitors.md) (19-app matrix)
- [02 Entry strategy](developed-research/02-entry-strategy.md)
- [03 Repo readiness](developed-research/03-repo-readiness.md)

**Labels:** [S] sourced · [D] derived · [A] assumption · [U] unverified.

---

## 1 · Findings first

1. **There is a real opening, but it is narrow and specific.**
   - Every major US, UK and EU app is built on a bank connection that sends the user's data to
     the app's servers.
   - None of them works offline, needs no account and is open source, apart from self-hosted tools
     (Actual Budget, Firefly III).
   - None of them explains each figure with the rule that produced it. [S, matrix §2]
2. **The clearest gap is Android.**
   - Copilot Money, the design-award budgeting app, has **no Android app** (web, iPhone, iPad and
     Mac only, per its FAQ). [S, primary]
   - Cashew, an offline Android budget app with no bank link, has **about 625k–810k installs and a
     4.8 rating**. [S, trackers conflict]
   - So there is a proven Android audience for budgeting without a bank link.
3. **The price gap is real.** YNAB costs $109/yr and Monarch $99.99/yr (both confirmed on their own
   pricing pages), and there is no free tier at either. [S]
4. **Do not try to beat them on automation.** Rekhon has no automatic bank sync, no iOS app, no web
   app, no household sharing and no US tax features. Compete on **privacy, no bank login, open
   source, Android quality and explainable numbers**, not on breadth.
5. **The code stores money correctly but shows it the Indian way.**
   - Amounts are stored without any currency built in, and each row records its currency.
   - `MoneyFormatter.format(Money)` has no currency parameter, and its tests expect `₹1,23,456.78`.
     *Verified by the lead agent.*
   - Onboarding offers only INR.
   - A minimal US/UK build is a **medium** job. iOS is **large**: 33 domain and model files import
     `java.time` (verified), which blocks sharing that code with iOS through Kotlin Multiplatform;
     `spike/kmp` exists but isn't shipped.
6. **Recommended path:**
   1. Global FOSS and privacy community.
   2. Indians living in the US, UK and Canada, whose Indian accounts already work.
   3. Privacy-minded Android users in the US and UK, after adding currency and CSV import.
   4. iOS, only if phase 3 retains users.

   No US company is needed to sell on Google Play. A US company only becomes necessary when a US VC
   or Y Combinator invests.

---

## 2 · How Rekhon compares (selected columns from the 19-app matrix)

| | **Rekhon** | YNAB | Monarch | Copilot | Rocket Money | Actual (OSS) | Firefly III (OSS) | Emma (UK) | Finanzguru (DE) |
|---|---|---|---|---|---|---|---|---|---|
| Native Android | **Y** | Y | Y | **N** | U | web/PWA | self-host web | U | U |
| Price | free (no tier yet) | $109/yr | $99.99/yr | $95/yr [U] | freemium | free | free | freemium | freemium |
| Bank sync | **N** | Y | Y | Y | Y (Plaid) | partial | partial | Open Banking | Y |
| Bank login shared with a third party | **None** | aggregator | aggregator | aggregator | Plaid | none | none | Open Banking | aggregator |
| Works fully offline | **Y** | partial | N | N | N | local-first | N | N | N |
| No account needed | **Y** | N | N | N | N | self-host | self-host | N | N |
| Open source | **AGPL** | N | N | N | N | MIT | AGPL | N | N |
| Explains each figure (rule + inputs) | **Y** | N | N | N | N | N | N | N | N |
| On-device receipt OCR | **Y** | N | N | N | N | N | N | N | N |
| Card cycle, loan amortisation, XIRR | **Y** | U | partial | U | U | U | U | U | U |
| Household sharing | N | Y | Y | U | U | U | Y | U | U |
| iOS / web | **N / N** | Y / Y | Y / Y | Y / Y | Y | web | web | Y | Y |
| Non-INR currency | **N (yet)** | Y | Y | Y | Y | Y | Y | Y | Y |

U = not verified in this research. It does not mean the feature is absent.

**What the market has been through (the reason the privacy pitch lands):**
- **Mint** closed in March 2024. Its users went to Credit Karma, which has no budgets, and to
  Monarch. Intuit published no migration numbers. [S]
- **Money Dashboard (UK)** closed on 31 Oct 2023. [S]
- **Moneyhub's consumer app** is reportedly closing in 2026. [U]
- **Outbank (DE)** has filed for insolvency. [U on date]
- **Plaid** paid a $58M class-action settlement (final approval in Jul 2022). [S]

Cloud budgeting apps disappear and take users' history with them. An app whose data lives on the
phone and exports to JSON doesn't. **That is the line to lead with.**

---

## 3 · Who is most likely to switch

| Segment | Why they would switch | Where they are |
|---|---|---|
| **Android users shut out of Copilot** | The design-led app doesn't exist on their phone | r/androidapps, Android Police, Play searches for "budget no bank login" |
| **YNAB price refugees** | $109/yr after price rises; no free tier | r/ynab threads about alternatives, AlternativeTo's YNAB page |
| **FOSS users** | Actual has about 28–30k stars (+15% in six months, Apr–Oct 2026); Firefly III about 23k [S] | GitHub, r/selfhosted, r/fossdroid, F-Droid |
| **Privacy-conscious users** | No bank login, no account, open code | r/privacy, Privacy Guides, The New Oil |
| **Indian diaspora (US about 5.4M, UK, Canada)** | Indian accounts and SMS parsing work **today**; one rupee net-worth view; no US app handles SIP, EPF or Indian cards | NRI communities, LinkedIn |

The ranking is judgement. Size each segment with a landing-page test before building for it.

---

## 4 · How to get data in without banks sending SMS

Ranked for an app with no server ([02 §1](developed-research/02-entry-strategy.md)):

| Option | Privacy | Coverage | Effort | Verdict |
|---|---|---|---|---|
| **CSV / OFX / QFX / QIF import** | On-device | Every bank exports one | **M** (no importer exists yet; JSON backup only) | **Build first.** It is the universal fallback, and YNAB and Actual users already know it |
| **On-device PDF statement parsing** | On-device | Per-bank templates | M–L | Second; reuses the rules-as-data approach |
| **Banking-app notification listener** (`NotificationListenerService`) | On-device, but sees *all* notifications | Per-app wording; breaks when banks change text | M | Bluecoins does it as a premium feature. **Play's policy on notification access wasn't found; check it in the Play Console first.** No iOS equivalent |
| **SimpleFIN Bridge** (about $15/yr, paid by the user) | The user's own token; the device calls the bridge | US banks | M | Optional and opt-in; breaks "fully offline", so make it a clearly consented extra |
| **GoCardless Bank Account Data (EU)** | Third party | EU banks | M | Free tier closed to new sign-ups since Jul 2025 [S] |
| **Plaid / TrueLayer** | Needs a developer server | Widest | L | **No.** It breaks P-01 and P-04 |

---

## 5 · What the code needs ([03](developed-research/03-repo-readiness.md))

| Area | Status | Work |
|---|---|---|
| Money storage (Long minor units, currency per row, profile currency in `cfo_settings.proto` field 2) | **Ready** | — |
| `MoneyFormatter`: hard-coded ₹, 2 decimals, 2-2-3 grouping, no currency parameter | **Missing** | **M**: a currency table (symbol, minor units, grouping); JPY with 0 decimals |
| Currency picker (onboarding offers INR only; `AccountEditorViewModel` hard-codes "INR") | **Missing** | **S** |
| ₹ written into about 10 `strings.xml` files | Partial | **S** |
| Dates (locale-aware `FormatStyle`; onboarding already offers London and New York time zones) | **Ready** | — |
| en-US / en-GB strings | Missing | **S** |
| CSV/OFX import | **Missing** | **M** (into the existing `import_batches`) |
| Region switch (tax, insurance and business are compile-time off; the festival calendar, metro 50/30/20, SGB/PPF/EPF/NPS, GST and SMS rules have no gate) | **Missing** | **M**: a runtime region policy |
| Rulebook: 51 rules, **none region-tagged**; India-specific rows include RULE-50-30-20 (metro), RULE-HEALTH-COVER (lakh), RULE-SMS-PARSE | Partial | **S–M**: add a `region` field to the data rows (CLAUDE.md §6: change data, not code) |
| Legal: `TERMS.md` uses Indian governing law; privacy wording covers DPDP only, no GDPR; SQLCipher/Tink export classification | Partial | **S** + counsel |
| iOS via KMP: 33 files use `java.time`, about 15 use `java.math`; no KMP convention plugin | **Blocked** | **L** (kotlinx-datetime migration) |

**Minimum US/UK build, in order:**
1. A region policy.
2. A currency-aware formatter.
3. A currency picker.
4. Region tags on rules.
5. CSV/OFX import.
6. en-US/en-GB strings.
7. GDPR and governing-law wording.

Leave tax, insurance and iOS for later.

---

## 6 · Entering as a business

| Question | Answer | Source / status |
|---|---|---|
| Need a US company to sell on Play in the US? | **No** evidence that you do. Fill in a W-8BEN in the payments profile, or Google withholds 24–30% | [S], confirm in the Play Console |
| Play fee on subscriptions | 15% (US: 10% service + 5% billing) | [S], consistent with the seed report |
| When a US company *is* needed | Y Combinator invests only in US, Canadian, Cayman or Singapore companies (Feb 2026); most US VCs want a Delaware C-corp | [S]. A "flip" means FEMA/ODI filings in India. **Get a CA and lawyer before flipping;** costs not found [U] |
| Investment-adviser rules (SEC/states) | No guidance specific to budgeting apps. Keep investment output as calculations on the user's own data | [U]. Legal opinion before any save/invest feature |
| Subscriptions | The FTC click-to-cancel rule was struck down (8 Jul 2025), but **state auto-renewal laws still apply**: easy cancellation, clear renewal terms | [S] |
| Open banking (CFPB 1033) | Blocked by a court and being rewritten; new proposal Aug 2026 | [S]. Not a dependency for Rekhon |
| GDPR (EU) / UK | The household exemption is narrow. With no developer server and no telemetry, exposure is low, but whether the developer counts as a "controller" is [U] | Counsel |

---

## 7 · Phased entry plan

| Phase | Who | Product needed | Channels | Gate to the next phase [A] |
|---|---|---|---|---|
| **0 — now** | Global FOSS and privacy community | The app as it is, plus a FLOSS build (no ML Kit) | GitHub Releases, IzzyOnDroid/F-Droid, Show HN, r/fossdroid, Privacy Guides showcase | 1k GitHub stars **or** 500 active testers; issues being filed |
| **1 — +1–2 months** | Indian diaspora in the US, UK and Canada | Today's app, unchanged (Indian accounts and SMS) | LinkedIn, NRI groups, r/IndiaInvestments, Indian-American developer communities | D30 retention measured; NRIs confirm SMS alerts reach them |
| **2 — +3–6 months** | Privacy-minded Android users in the US and UK | Region policy, USD/GBP formatting, CSV/OFX import, en-US strings | AlternativeTo (YNAB/Mint/Copilot pages), r/ynab alternative threads, Android Police/XDA pitch, Play keywords "budget no bank login", "offline budget" | D30 above your own India benchmark; paid conversion tested |
| **3 — +9–12 months** | iOS users | `java.time` → kotlinx-datetime, then KMP and Compose Multiplatform | App Store, Copilot-alternative searches | Only if phase 2 retains users and makes money |

**Positioning line for developed markets:** *"A budget app that never asks for your bank password.
Open source, works offline, and shows the working behind every number."*

---

## 8 · Open items

1. Play policy on `NotificationListenerService` for finance apps: check before building it.
2. Whether SimpleFIN can be called from the device with no developer server.
3. Cost of a Delaware flip from India, and FEMA/ODI timing. Ask a startup CA.
4. Live Reddit demand (r/ynab, r/personalfinance "alternative to" threads): Reddit blocked reads.
5. Moneyhub's closure date and Outbank's insolvency date; Rocket Money's FTC status (sources
   conflict).
6. UK FCA position on a budgeting-only app; EU guidance on controller status for apps with no
   server.

## 9 · Method

- Three agents on Claude Haiku: a 19-app competitor matrix, an entry strategy, and a read-only
  repo readiness audit.
- The lead agent checked the two code claims the plan depends on, in `MoneyFormatterTest.kt` and
  33 `java.time` files.
- The Android share figures come from the StatCounter Oct 2026 data in the
  [global report](global-research/05-sms-markets.md).
