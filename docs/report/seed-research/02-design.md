# Rekhon — Design analysis (2026-11-28)

Scope: read-only review of the Rekhon repo's design docs and `core/designsystem`, plus desk research on comparable apps, India-specific finance UX and Play policy. No repo file was modified.

**Verification legend.** `[REPO]` = read in the repo (path given). `[FETCHED]` = page opened and quoted. `[SNIPPET]` = taken from a search result summary, not opened. `[UNVERIFIED]` = claim found in a secondary source with no primary check, or a conclusion I could not test. Nothing below is a statistic I could not source.

---

## 0. Important framing: Rekhon has no paywall in code

- A grep for billing, subscription, paywall and in-app purchase across `.kt`, `.kts` and `.md` files found no billing code. The only hits were prose in `README.md`, `DECISIONS.md`, `FLOW.md`, `CHANGELOG.md` and three repository files that use the word in other senses. `[REPO]`
- The README describes the licence as AGPL-3.0 with a commercial licence on request ("Ask, and we will talk"). `[REPO] README.md`
- So "conversion to paid" can only mean one of: a future paid tier, commercial-licence enquiries, or donations. Recommendations that depend on a trial or paywall are conditional on a monetisation decision that the repo does not yet contain.

---

## 1. Rekhon's current design system

### 1.1 Source of truth and a stale document

- **Live source:** `core/designsystem/src/main/kotlin/com/aicfo/core/designsystem/theme/` and `.../component/`. ADR-0083 (2026-11-25) adopted the UXPilot "Rekhon" design. `[REPO] docs/adr/0083-the-rekhon-redesign-...md`
- **Stale document:** `docs/Design.md` still describes a Material 3 proposal with trust-teal seed `#00696E`, Roboto and no bundled font. Its own header says the code is now the source of truth. A reader who opens it first will get the wrong palette and font. This is a documentation defect, not a code defect. `[REPO] docs/Design.md`
- `docs/design/` holds about ten design generations (v2 to v6, UXPilot prompts, a case study). `docs/design/README.md` is the index. `docs/design/rekhon-principles.md` holds the seven screen-layout rules. `[REPO]`

### 1.2 Palette (`theme/RekhonPalette.kt`, `theme/Color.kt`, `theme/accent/`) `[REPO]`

| Role | Light | Dark | Notes |
|---|---|---|---|
| Ink (headings, commit buttons) | `#0F172A` | — | Slate Dark |
| Page | `#F8FAFC` | `#0B1120` | |
| Card | `#FFFFFF` | `#1E293B` | |
| Tile / input | `#F1F5F9` | `#334155` | |
| Secondary text | `#475569` | `#CBD5E1` | Design's own AA override of `#64748B` |
| Visible outline (1.4.11, 3:1) | `#64748B` | `#94A3B8` | |
| Hairline | `#CBD5E1` | — | Decorative only |
| Accent (default, user-changeable by hex) | Mint `#2DD4BF` | same | Derived into readable roles by `AccentPalette` |
| Positive / Negative / Warning | `#146C2E` / `#BA1A1A` / `#8A5000` | `#7DDC97` / `#FFB4AB` / `#FFB86B` | Not user-customisable (P-02) |

- The accent is a user setting. The ADR notes the default mint is 1.86:1 against white, so it cannot be used as text. `AccentPalette` derives a "readable" variant and a "fill" variant, and a test (`ColorContrastTest`, `AccentPaletteTest`) checks them against every page surface. `[REPO] theme/CfoTheme.kt, docs/adr/0083`
- Material roles are mapped deliberately: `secondary` = ink (commit buttons), `primaryContainer` = accent fill (hero cards), `primary` = readable accent (links, bars, selected tab), `secondaryContainer` = pale tint (chips, nav indicator). `[REPO] theme/CfoTheme.kt`

### 1.3 Typography (`theme/Type.kt`, `res/font/`) `[REPO]`

- Headings: **Outfit** (SemiBold, Bold). Body, labels and **all amounts**: **Inter** (Regular, Medium, SemiBold). Both bundled as TTF (about 1.07 MB per ADR-0083), not downloaded, to avoid a network call on the first frame (lock screen).
- Amounts are Inter because Outfit has no ₹ glyph (checked against its cmap, per the code comment). Inter has tabular figures.
- The smallest style is 12sp. Sizes scale with the system font setting. Screenshot tests exist at 200% font. `[REPO]`
- **Indic scripts:** Devanagari, Kannada and Tamil are not bundled. The code comment says those glyphs fall back to the system font per glyph. Rendering therefore depends on the device, and on low-end devices the fallback may be missing or ugly. `[REPO] Type.kt` `[UNVERIFIED]` on real devices.

### 1.4 Shape, spacing and touch (`theme/CfoDimens.kt`, `theme/CfoTheme.kt`) `[REPO]`

- 4dp spacing base (4/8/16/24/32). Radii: 8 (xs), 12 (sm, inputs), 16 (md, buttons, icon tiles), 24 (lg, cards), 32 (xl, hero). Hero padding 28dp.
- `minTouchTarget = 48.dp`, stated as an accessibility token. Android's guidance recommends 48dp, WCAG 2.2 SC 2.5.8 (AA) sets 24×24 CSS px. `[FETCHED-level: search summary]` https://support.google.com/accessibility/android/answer/7101858 ; https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum
- The design system has no dynamic colour (Material You). The code comment gives the reason: it would override the deliberate contrast of positive and negative. `[REPO] CfoTheme.kt`

### 1.5 Components (`component/`, `chart/`) `[REPO]`

Named components, grouped by job:

- **Screen structure:** `CfoTopBar`, `CfoScreenHeader`, `CfoScreenIntro`, `CfoSectionHeader`, `CfoSegmentedTabs`, `CfoBottomBar` (in `:app`, five tabs), `CfoNavRow`.
- **Answers and figures:** `CfoHeroCard` (accent or ink tone, 10% watermark glyph), `CfoHeroSecondaryButton`, `CfoAmountText`, `CfoStatTile`, `CfoStatRow`, `CfoStatValue`, `CfoRing`.
- **Lists and content:** `CfoCard`, `CfoListRow`, `CfoIconTile`, `CfoFieldRow`, `CfoTimelineStep`.
- **State:** `CfoStatusPill` + `CfoTone`, `CfoProgressBar` (fill needs 3:1 against track, per its comment).
- **Actions:** `CfoButton` (ink), `CfoAccentButton` and `CfoTonalButton`, `CfoSecondaryButton`, `CfoTileButton`.
- **Charts:** `CfoProportionBar`, `CfoSparkline`, `CfoLegendRow`, `CfoLegendSwatch`. The chart palette is supplied by the caller from theme tokens. `[REPO] chart/`
- **Assistant:** `CfoChatBubble`, `CfoBubbleSide`.
- **Security and onboarding:** `CfoPinPad`, `CfoPinField`, `CfoDemoBanner`.

Testing: `DesignSystemScreenshotTest`, `RekhonComponentsScreenshotTest` (Paparazzi), `ColorContrastTest`, `AccentPaletteTest`, `ContrastMathTest`, `HexColorTest`, `PrivacyBlurTest`. `[REPO] core/designsystem/src/test/`

### 1.6 Dark mode

- Follows the system setting (`isSystemInDarkTheme()`), with a user override held in app settings (`AppThemeViewModel`). `[REPO] theme/CfoTheme.kt, app/.../AppThemeViewModel.kt`
- The dark palette is an inversion made by the team. The code comment says "the design drew only light screens". So dark mode is a designed-by-engineering extrapolation. `[REPO] RekhonPalette.kt` `[UNVERIFIED]` visual quality, since I did not render the dark screenshots.

### 1.7 Accessibility, as built `[REPO]`

What is there:
- Amounts carry a `contentDescription` supplied by the screen (for example "spent" or "received"), and the formatted number is the fallback. `CfoAmountText.kt`
- Amounts never wrap (`maxLines = 1`, `softWrap = false`). The code comment says a wrapped figure reads as a different number. Trade-off: at 200% font the figure may be truncated with an ellipsis. `[UNVERIFIED]` whether truncation is visible in practice.
- P-02: sign and label always accompany colour. Zero is neutral, not coloured.
- Section headers are semantic headings so TalkBack can jump between them. `CfoSectionHeader`
- All strings are external (`strings.xml`) in English, Hindi, Kannada and Tamil. Lint rule `CfoHardcodedUiString` is named in CLAUDE.md. `[REPO] app/src/main/res/values*/`
- Contrast tests cover the palette and accent derivation. `ColorContrastTest`

What is not evidenced in the repo:
- No Reduce Motion handling, colour-blind simulation of charts, or TalkBack test scripts that I could find. `[UNVERIFIED]` (I grepped for the obvious terms and found nothing; I did not read every test.)

### 1.8 Privacy blur (`component/PrivacyBlur.kt`, `app/.../SecureWindow.kt`, `PrivacyBlurToggle.kt`) `[REPO]`

- `LocalPrivacyBlur` is a `staticCompositionLocalOf<Boolean>`. `CfoAmountText` and `maskedAmount()` read it, so the fourteen amount components and the sentence-embedded amounts (`stringResource` with a formatted placeholder) are both masked. The design was chosen so a screen cannot forget it.
- The mask is fixed width, `₹•••••••` (or `-₹•••••••`), identical for every magnitude, so it does not leak size. The widget uses the same `MoneyFormatter.mask`.
- With the blur on, the accessibility label is replaced by "hidden" text, so TalkBack does not read the figure aloud. The code comment gives that reason.
- `FLAG_SECURE` is set in `onCreate` on every window, always (issue 11.2). Screenshots, screen recordings and the recents thumbnail show nothing. The comment states the trade-off: an allowlist would fail silently. `[REPO] SecureWindow.kt`
- Design implication: the blur is a one-tap masking state, and the security flag is always on. A user who wants to send a screenshot to a family member or to support cannot do so from inside the app. `[UNVERIFIED]` whether the team has considered an export or "share as masked" path. I found none.

### 1.9 How "show the work" is presented today

The principle is strong and stated in three places: README ("Show the work"), `rekhon-principles.md`, and `APP_AND_SCREENS_GUIDE.txt`. The guide promises that every recommendation has a **"How do we know?" panel** listing inputs, the rule (ID and version) and a plain reason. `[REPO]`

What the code actually renders, in the places I checked:

| Where | What the user sees | Form |
|---|---|---|
| Safe-to-Spend hero (`feature/dashboard/SafeToSpendHero.kt`) | Breakdown lines (income, buffer, bills…) with signed amounts, then `dashboard_reason_rule` ("Rule ID vX") | Breakdown on the hero card; rule line in `bodySmall` |
| Advisor verdict (`feature/advisor/AdvisorVerdictCard.kt`) | "engineId · engineVersion · rule IDs" | `labelSmall`, muted, at the foot of the card |
| Health score, streams, forecast (`dashboard/HealthSection.kt`, `StreamLoadSection.kt`) | "RULE-ID vX.Y" joined with commas | Fine print |
| Budget suggestion and review (`feature/budgets/`) | First rule ID and version | Inline |
| Emergency fund (`feature/emergencyfund/`) | "Show the working" / "Hide the working" expander with plain sentences ("A month of essentials: ₹…", "Counted as spendable today…") | **The only true expandable explanation found** |
| Goals and accounts | Plain-language sentences ("Only savings and cash count for now…") and rule IDs | Inline |

Assessment:
- The **provenance is real and complete**: every engine result carries `EngineProvenance` with engine ID, version, and rule citations (`core/model/.../EngineProvenance.kt`). The data for a "How do we know?" panel exists.
- The **presentation is mostly rule IDs**, such as `RULE-EMF-MULT v1.0` and `RULE-PAY-FIRST v1.0`. These are written for an auditor, not for a user deciding whether to spend ₹4,000. Plain-language reasons are present in some places (emergency fund, goals) and absent in others.
- The **consistent "How do we know?" panel promised by the guide** was not found in strings or in composables. The guide and the code disagree. `[REPO]`
- The **design rule** in `rekhon-principles.md` says fine print goes last, small and muted. That is what most of the code does. The risk is that the proof is in the least-read place on the card.

---

## 2. Benchmarks: leading finance apps

Desk research only. Mobbin and Dribbble produced nothing usable in the searches. Play Store review search returned mostly other apps called "Money Manager", so I have no reliable review corpus for Rekhon's direct competitors on Play.

### 2.1 CRED
- Design-system history (Topaz, Copper, Charcoal, NeoPOP) and a "premium-first" positioning. `[SNIPPET]` https://analyticsindiamag.com/cred-gets-a-new-design-upgrade-with-charcoal/ ; https://thehardcopy.co/cred-product-design-case-study/
- The Hardcopy write-up lists "don't design for the average" and "brand as guardrail". `[SNIPPET]` same URL.
- Yellow Slice's UX review asks for a clear resolution timeline on support tickets. It is a commercial agency's opinion. `[SNIPPET]` https://www.yellowslice.in/blog/cred-app-review-5-tips-for-improving-the-ux
- No first-party CRED data on redesign impact was found. `[UNVERIFIED]`

### 2.2 Jupiter and Fi (Indian neobanks, onboarding)
- ProductGrowth teardown: Jupiter's onboarding is efficient but "not warm". Fi's onboarding "reads like a conversation". All three use a generic call to action at activation. Average KYC-to-account time 3–7 minutes across the three. `[SNIPPET]` https://productgrowth.in/insights/fintech/neobank-onboarding-teardown/
- Setu: Jupiter pre-fills details to reduce cognitive load; Fi uses progressive disclosure. `[SNIPPET]` https://setu.co/blog/top-6-fintech-onboarding-journeys
- INDmoney: no usable design material found. `[UNVERIFIED]`

### 2.3 YNAB
- Education inside onboarding is credited with reducing abandonment. `[SNIPPET]` https://goodux.appcues.com/blog/you-need-a-budget-ynab-s-friendly-ux-copywriting (commentary, not measured)
- 34-day free trial, no card needed. Price figures differ by source: $14.99/month, and $98.99 or $109 per year. `[SNIPPET]` https://www.tomsguide.com/uk/reviews/ynab ; https://www.thepennyhoarder.com/budgeting/ynab-review/
- Reviewers complain the mobile UI has grown more complicated. `[SNIPPET]` https://apps.apple.com/app/1010865877
- No conversion rate found. The "$390,000 per month" revenue estimate is a third-party estimator and is `[UNVERIFIED]`.

### 2.4 Monarch Money and Copilot Money
- Copilot: Apple Editor's Choice and Apple Design Award finalist, and a Webby. The app listing corroborates Editor's Choice and finalist. `[SNIPPET]` https://apps.apple.com/app/id1447330651 ; https://winners.webbyawards.com/2025/apps-software/app-features/best-practices/337284/copilot-money
- A review site says Copilot is the only budgeting app to be an ADA finalist. Not independently checked. `[UNVERIFIED]` https://www.fincomparelab.com/?p=640
- Copilot is iOS-first, and its web and Mac versions are praised as native-feeling. Monarch runs on web, iOS and Android, with praise for a consistent layout and for forecasting tools. `[SNIPPET]` https://www.fool.com/money/personal-finance/monarch-money-review
- Pricing is roughly $95 and $99.99 a year. Source quality is affiliate-heavy. `[UNVERIFIED]`

### 2.5 Revolut
- Onboarding is a guided sequence that mixes compliance with early product value (progressive disclosure). `[SNIPPET]` https://raw.studio/blog/how-revolut-uses-4-onboarding-ux-tactics/
- Savings challenges and "Pockets" give gamified savings. One critic argues the app has grown more complex. `[SNIPPET]` https://blog.logrocket.com/ux-design/great-examples-fintech-ux (and similar)

### 2.6 Axio (India, SMS-based)
- Trust leans on partner-bank brands. Yellow Slice flags inconsistent calls to action, and reviewers raised security concerns after an ownership change. A single agency view. `[SNIPPET]` https://www.yellowslice.in/blog/axio-app-review-by-yellow-slice-how-to-make-it-better

### 2.7 Cleo
- A March 2025 FTC settlement of $17 million over cash-advance promises and cancellation flows is reported in a search summary. No URL was retrieved. `[UNVERIFIED]`
- Reported revenue mix: 59% premium plans, 41% fees, for 2023. `[UNVERIFIED]` (no primary source opened)
- Lesson used below: onboarding copy and cancellation flows are a trust and compliance surface, not only a conversion one.

### 2.8 Money Manager and Money Lover (Play Store)
- Complaints about paywalls on app start, and a user objecting to a one-off fee plus subscription. These are from AI-summarised aggregators and concern different apps. `[SNIPPET]` https://marlvel.ai/apps/money-manager-expense-tracker-1/reviews ; https://grand-screen.com/apps/money-lover-money-manager/reviews/ `[UNVERIFIED]` as general evidence.

### 2.9 Cross-category conversion (only quantitative benchmark found)
- RevenueCat 2026: hard paywalls median Day-35 trial-to-paid **10.7%**, freemium **2.1%**. Trials of 17–32 days median **42.5%**; under 4 days **25.5%**. Over 115,000 apps. `[FETCHED]` https://www.revenuecat.com/blog/growth/subscription-app-trends-benchmarks-2026.md
- The article does not define the denominator, its chart says "download-to-paid" while the text says "trial-to-paid", and it has no finance breakout. Use as a directional number only. `[FETCHED]`

---

## 3. India-specific finance UX

### 3.1 Vernacular and multilingual
- A Google/Kantar localisation deck is cited in search as reporting 98% of local-language users prefer regional-language content, and recommends conversational language, voice, and keeping numerals in English. `[SNIPPET]` https://thinkwithgoogle.com/_qs/documents/13326/App_and_website_localization_for_Indian_users.pdf — the 98% figure was not opened in the PDF `[UNVERIFIED]`.
- Parallel HQ reports transliterated words (Hinglish) are preferred over pure translation in a study cited in search. `[SNIPPET]` https://www.parallelhq.com/bharat-insights/digital-payments/can-language-bridge-the-mistrust-barrier `[UNVERIFIED]` sample and method.
- Branch Personal Finance's Hindi launch followed two quarters of research with Tier-II and III users. `[SNIPPET]` https://www.crn.in/?p=44364
- Billcut argues vernacular design is about trust and adoption, not translation alone. Opinion. `[SNIPPET]` https://www.billcut.com/blogs/local-language-finance-ux-reaching-bharat-tier-3
- Two blog figures (a 2.6x onboarding lift attributed to BCG, a 68% preference attributed to KPMG) could not be traced to a primary report. Not used. `[UNVERIFIED]`

### 3.2 UPI mental models and cognitive friction
- ASIACCS 2026 "To Pay or Not to Pay?": a 46-person interview study of UPI nudges, framing fraud as exploiting mental-model gaps. `[SNIPPET]` https://cse.iitkgp.ac.in/~mainack/publications/upifraud-2026-asiaccs.pdf
- IEEE DataPort dataset of cognitive friction, navigation strategy and localisation barriers for first-time and regional-language UPI users (English and Marathi cohorts, PhonePe and Google Pay). A dataset, no paper found. `[SNIPPET]` https://ieee-dataport.org/documents/empirical-usability-and-cognitive-friction-dataset-upi-mobile-payment-apps-across-english
- arXiv 2401.09937 (Dev, Gupta, Kumar): usability study of a UPI prototype with 34 participants; the paper cites PhonePe at 48.9% share. `[SNIPPET]` https://arxiv.org/pdf/2401.09937 `[UNVERIFIED]` share figure.
- Implication used below: users often think of money as "the UPI app" or "the bank SMS", so a finance app that asks them to type a payment is one more step. The SMS draft flow is closest to their mental model.

### 3.3 Low-end devices
- Android Go adoption in India was tiny in 2017–2019 coverage, with most early Go phones at 1GB RAM. The sources are dated and I found no current share of 2GB devices. `[SNIPPET]` https://www.digit.in/news/mobile-phones/android-go-is-a-no-go-in-india-analysts-47244.html `[UNVERIFIED]` for 2026.
- Rekhon's `minSdk` and RAM budget were not checked in this task. Design rule to test rather than assume. `[UNVERIFIED]`

### 3.4 Indian number grouping
- Lakh and crore grouping (1,00,00,000 for ten million) is the convention in Indian formal publications. `[SNIPPET]` https://en.wikipedia.org/wiki/Indian_numbering_system (the page flags a "citation needed")
- Practical UI pattern in a blog: show the compact lakh/crore figure with the full digits on tap. Anecdotal. `[SNIPPET]` https://thelinuxcode.com/1-trillion-rupees-in-crores-a-practical-code-friendly-guide-for-2026/
- No UX study comparing comprehension of lakh/crore vs million found. `[UNVERIFIED]` absence.
- Rekhon already uses `MoneyFormatter` for grouping and tests it. `[REPO] core/model`

### 3.5 Trust, SMS permission and Play policy
- Google Play restricts READ_SMS to apps whose core functionality needs it, requires a Permissions Declaration Form, and allows a default-SMS-handler exception. Apps that fail may be removed. `[FETCHED]` https://support.google.com/googleplay/android-developer/answer/9047303
- Rekhon's README and onboarding describe bank-SMS reading as an **optional switch, off by default**, one feature among many. Under the policy this is a distribution risk if the app is published on Play, because the core functionality test may not be met. Whether it is "core" is a judgement for the team and the reviewer. `[REPO] README.md; docs/design/APP_AND_SCREENS_GUIDE.txt` `[UNVERIFIED]` whether the Play declaration has been prepared; no Play listing was found in the repo.
- Trust signals already present: "no account", "all on this phone", open source (AGPL), offline mode, on-device ML Kit. `[REPO] README.md` These are strong and specific. The design should show them on the first screen, as it does on the lock screen per ADR-0083.

---

## 4. Benchmark: Rekhon against the field

### 4.1 Strengths

1. **A differentiated promise that is checkable.** Open source plus "show the work" is a claim nobody else in the comparison set makes, and the code supports it: provenance on every engine result. Copilot and Monarch are design-led; Rekhon is evidence-led.
2. **Design tokens are disciplined.** One palette file, one dimension file, one theme wrapper. Colour, radius and type cannot drift per screen. This is rare at this stage.
3. **Accessibility is designed in, not bolted on.** Contrast tests on every accent, a 48dp token, content descriptions, sign-plus-colour rule, 200% font screenshots.
4. **Privacy blur is well engineered.** It is global, cannot be forgotten at a call site, and the mask is fixed width. Few finance apps have a masking mode at all.
5. **Accent is user-chosen with a guard.** Personalisation is a retention lever, and the guard protects contrast.
6. **Indian formatting and vernacular strings exist** (English, Hindi, Kannada, Tamil), which is more than most comparable open-source tools.
7. **Honest empty states.** "Not worked out yet — record this month as income and we will work it out." This is a trust signal Copilot-style polish does not provide.

### 4.2 Weaknesses

1. **Show-the-work is mostly IDs.** `RULE-EMF-MULT v1.0` is an auditor's reference. The promised "How do we know?" panel is not implemented as described. This is the single biggest gap between the principle and the product.
2. **Home carries too many answers.** The guide lists Safe-to-spend, next best rupee, budget, attention items (up to three), 90-day low, net worth, health score with lever, and recent activity. The design rule is "one answer per screen". Home breaks it.
3. **Onboarding front-loads effort.** Six steps: welcome, SMS switch, name/currency/timezone, PIN and biometric, three rough figures, first account. The user sees the first value only after step 6. The SMS and PIN asks come before any demonstration of value.
4. **Indic script rendering depends on the device.** No bundled Devanagari, Kannada or Tamil font. This matters most for the users the vernacular work is meant for.
5. **Hard truncation of amounts at large font.** `maxLines = 1` with no fallback. At 200% a figure may be cut. The team chose truncation over wrap on purpose; the alternative (scale-to-fit or two-line split) is not in the code.
6. **No sharing path for screenshots.** `FLAG_SECURE` is always on. Safe for money, but it blocks legitimate use such as sending a masked screenshot to a family member or support.
7. **Dark mode is engineer-drawn.** The design did not draw dark screens. `[UNVERIFIED]` quality.
8. **Stale top-level design doc.** `docs/Design.md` contradicts the shipped palette and font. A reviewer reading it first gets the wrong picture.
9. **Play SMS policy exposure.** The SMS feature is positioned as optional. Distribution decision needed.
10. **Monetisation is undefined in the UX.** There is no paywall, trial or upgrade moment. Any conversion design has to be built after the commercial model is decided.

---

## 5. Top 10 design recommendations (ranked)

Ranking reflects expected impact on **retention first**, then conversion to paid (where a paid or commercial path exists). Items marked CONDITIONAL depend on a monetisation or distribution decision the repo does not yet contain.

| # | Recommendation | Impact on retention | Impact on paid / commercial conversion | Effort | Evidence |
|---|---|---|---|---|---|
| 1 | **Make "show the work" a real "How do we know?" sheet.** One tap from any figure. Top line in plain sentences ("Your buffer is 2 months of bills"), then inputs with amounts, then the rule as "Rule: starter buffer, version 1.0" with the ID in a small footer. Use the existing `EngineProvenance` data. | High. Trust is the reason people stay with a finance app they cannot audit. | High. This is the differentiator; it is what a commercial-licence buyer would evaluate. | Medium | Code `EngineProvenance.kt`; guide promises the panel; section 1.9 |
| 2 | **Cut onboarding to value-first.** Show the sample-data dashboard (the app already has "Explore with sample data") before the PIN, SMS switch and figures. Ask the three figures only when they unlock a visible output, one per screen, with the output shown. | High. Activation is the earliest retention cliff. | Medium | Low–medium | ProductGrowth on generic CTAs and friction `[SNIPPET]`; Setu pre-fill `[SNIPPET]`; repo onboarding steps `[REPO]` |
| 3 | **Resolve the SMS permission strategy before the next release.** Either (a) make bank-SMS a clearly optional "Import from SMS" with a Play declaration written around a core use, or (b) make the default-SMS-handler exception the explicit plan, or (c) ship the app without the permission on Play and keep it for sideload. Design the consent screen to state exactly what is read and that it never leaves the phone. | High. A removal from Play is the largest retention risk. | CONDITIONAL. Affects every channel. | Medium (policy + copy) | Play policy `[FETCHED]`; README `[REPO]` |
| 4 | **Bundle Devanagari, Kannada and Tamil text fonts (subsetted, OFL).** Test headings and amounts on a 2GB Android Go-class device in each language. | High for vernacular users; retention depends on readability on the phone they own. | Medium | Medium (font size, licence in NOTICE) | Type.kt comment `[REPO]`; Kantar and Branch `[SNIPPET]`; Android Go dated `[SNIPPET]` |
| 5 | **Stop hard-truncating amounts at large font.** Scale the figure down to fit, or wrap to a second line with the sign kept on line one. Keep the no-wrap guarantee for the sign and digits by splitting at the grouping separator, not the middle of a number. | Medium. Silent misreading of a figure is a trust break. | Low | Low–medium | `CfoAmountText.kt` comment `[REPO]` |
| 6 | **Home: one answer, three alerts, one link.** Keep Safe-to-spend as the hero; collapse next-best-rupee, 90-day low, health and recent activity into a single "More" or into their tabs. | High. Simpler home is a habit driver; fewer numbers, less comparison anxiety. | Medium | Medium | `APP_AND_SCREENS_GUIDE.txt` `[REPO]`; design rule 2 in `rekhon-principles.md` `[REPO]` |
| 7 | **Rewrite the rule citations as plain sentences in every card.** Keep the ID as a footer. Replace "Rules RULE-EMF-MULT v1.0" with "Based on three months of essentials" plus the small ID. | Medium. Comprehension is the precondition for trust. | Medium | Low (copy) | Section 1.9 table `[REPO]` |
| 8 | **Put the trust strip on the first screen after the lock.** "No account · works offline · open source · your data stays on this phone", with a tap-through to the code. The lock screen already says "all on this phone" (ADR-0083); carry the rest forward. | Medium. | Medium (for a commercial buyer, the open-source link is the evidence) | Low | README `[REPO]`; ADR-0083 `[REPO]`; Axio trust-by-partners `[SNIPPET]` |
| 9 | **Add a "share masked screenshot" path.** Export a PNG rendered with the blur on, through a deliberate action, so `FLAG_SECURE` stays in force for the live app. | Medium. Lets users show a balance-free summary to a family member or support. | Low | Medium (needs a separate render path, and a security review) | `SecureWindow.kt` `[REPO]` |
| 10 | **Decide the monetisation moment before designing it.** If a paid tier or trial is planned, the RevenueCat data suggests trial length of 17–32 days over very short trials, and avoid a hard paywall at first launch. Record the decision as an ADR. | Depends on the decision. Hard paywalls in onboarding hurt first-session retention. | CONDITIONAL. Benchmarks are cross-category and the finance number is absent. | Low (decision) | RevenueCat `[FETCHED]`; repo contains no paywall `[REPO]` |

Honourable mentions, lower rank: low-end performance budget (`[UNVERIFIED]`, not measured); dark-mode review with screenshots; chart colour-blind check; lakh/crore compact-with-full-on-tap (anecdotal); a docs fix to `docs/Design.md` (small but it matters for reviewers).

---

## 6. What I did not do, and why

- **No Mobbin or Dribbble material.** Searches returned nothing usable.
- **No Play Store review corpus for Rekhon's real competitors.** The results were other apps with the same name, and aggregator summaries. I did not use them as user evidence beyond the directional points marked `[SNIPPET]`.
- **No rendering of Rekhon screens.** Screenshots exist (`core/designsystem/src/test/snapshots/`, `docs/screens/SCREENS.pdf`) but were not opened, so dark-mode, Indic-script and 200% claims are from code, not pixels. Marked `[UNVERIFIED]` where they matter.
- **No check of minSdk or RAM budget.** Marked `[UNVERIFIED]`.
- **No primary source for finance conversion benchmarks** beyond the RevenueCat cross-category figures.

## 7. Sources (consolidated)

Repo (absolute paths under `/home/harish/windows/Desktop/My Projects/AI_personal_cfo/`):
- `README.md`, `docs/Design.md`, `docs/design/README.md`, `docs/design/rekhon-principles.md`, `docs/design/APP_AND_SCREENS_GUIDE.txt`, `docs/design/uxpilot-rekhon/README.md`, `docs/adr/0083-the-rekhon-redesign-five-tabs-bundled-type-and-an-accent-the-user-chooses.md`
- `core/designsystem/src/main/kotlin/com/aicfo/core/designsystem/theme/{Color.kt,RekhonPalette.kt,Type.kt,CfoDimens.kt,CfoTheme.kt}`
- `core/designsystem/src/main/kotlin/com/aicfo/core/designsystem/component/{CfoAmountText.kt,PrivacyBlur.kt,CfoHeroCard.kt,CfoChatBubble.kt,CfoStatusPill.kt,CfoProgressBar.kt}`
- `core/model/src/main/kotlin/com/aicfo/core/model/EngineProvenance.kt`
- `feature/dashboard/src/main/kotlin/com/aicfo/feature/dashboard/SafeToSpendHero.kt`, `feature/advisor/.../AdvisorVerdictCard.kt`, `feature/emergencyfund/src/main/res/values/strings.xml`
- `app/src/main/kotlin/com/aicfo/app/SecureWindow.kt`

External, fetched:
- https://www.revenuecat.com/blog/growth/subscription-app-trends-benchmarks-2026.md
- https://support.google.com/googleplay/android-developer/answer/9047303

External, search-snippet level (not opened):
- https://analyticsindiamag.com/cred-gets-a-new-design-upgrade-with-charcoal/
- https://thehardcopy.co/cred-product-design-case-study/
- https://www.yellowslice.in/blog/cred-app-review-5-tips-for-improving-the-ux
- https://productgrowth.in/insights/fintech/neobank-onboarding-teardown/
- https://setu.co/blog/top-6-fintech-onboarding-journeys
- https://goodux.appcues.com/blog/you-need-a-budget-ynab-s-friendly-ux-copywriting
- https://www.tomsguide.com/uk/reviews/ynab
- https://apps.apple.com/app/1010865877
- https://apps.apple.com/app/id1447330651
- https://winners.webbyawards.com/2025/apps-software/app-features/best-practices/337284/copilot-money
- https://www.fincomparelab.com/?p=640
- https://www.fool.com/money/personal-finance/monarch-money-review
- https://raw.studio/blog/how-revolut-uses-4-onboarding-ux-tactics/
- https://blog.logrocket.com/ux-design/great-examples-fintech-ux
- https://www.yellowslice.in/blog/axio-app-review-by-yellow-slice-how-to-make-it-better
- https://marlvel.ai/apps/money-manager-expense-tracker-1/reviews
- https://grand-screen.com/apps/money-lover-money-manager/reviews/
- https://thinkwithgoogle.com/_qs/documents/13326/App_and_website_localization_for_Indian_users.pdf
- https://www.parallelhq.com/bharat-insights/digital-payments/can-language-bridge-the-mistrust-barrier
- https://www.crn.in/?p=44364
- https://www.billcut.com/blogs/local-language-finance-ux-reaching-bharat-tier-3
- https://cse.iitkgp.ac.in/~mainack/publications/upifraud-2026-asiaccs.pdf
- https://ieee-dataport.org/documents/empirical-usability-and-cognitive-friction-dataset-upi-mobile-payment-apps-across-english
- https://arxiv.org/pdf/2401.09937
- https://www.digit.in/news/mobile-phones/android-go-is-a-no-go-in-india-analysts-47244.html
- https://en.wikipedia.org/wiki/Indian_numbering_system
- https://thelinuxcode.com/1-trillion-rupees-in-crores-a-practical-code-friendly-guide-for-2026/
- https://support.google.com/accessibility/android/answer/7101858
- https://www.w3.org/WAI/WCAG22/Understanding/target-size-minimum
