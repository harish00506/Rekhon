# Rekhon: Entry strategy for the US and other developed markets

Research date: 2026-11-28. Method: WebSearch and WebFetch. Every claim carries a source URL and the date it was seen. Items marked **[U]** are unverified, inferred, or came from the brief without a source. No figures are invented. Where sources disagree, both are shown.

---

## 0. Bottom line

1. **The India SMS model does not port.** US/UK/EU banks mostly send app push notifications, so the on-device path is a NotificationListenerService parser. That path is the most privacy-consistent option, but its Play Store review status is **unverified** (see §1.1).
2. **Coverage is the real constraint.** For US and EU banks, the realistic non-notification options are CSV/OFX/QFX/QIF import and PDF statement parsing, with optional user-run bridges such as SimpleFIN. Plaid and TrueLayer need a server.
3. **Privacy is a real selling point but has to be earned.** Mint closed on 23 March 2024 (CNBC, NerdWallet). Plaid paid a $58M class-action settlement, approved in 2022 (sources in §2). Privacy-first budgeting is a crowded niche, though, and demand evidence is thin (§2.3).
4. **iOS is a large gap in the US.** Copilot Money, the best-known US premium budgeting app, is iOS/iPadOS/macOS only per 2026 sources. A notification-listener model cannot be ported to iOS at all (§3).
5. **Business entry does not need a Delaware flip yet.** Play selling in the US does not appear to need a US entity, but the Play tax forms (W-8BEN) and the fee structure need checking (§4). The flip is a later decision tied to a funding event.
6. **Regulatory exposure looks low for a pure on-device budgeting tool**, with caveats: the SEC publisher exclusion has no budgeting-app guidance (§5), and the UK FCA perimeter is unresolved (§5).

---

## 1. Data-ingestion options (ranked)

Ranking criteria: privacy (no server, no bank credentials leaving the device), coverage (share of US/UK/EU banks reachable), and effort (engineering plus policy risk).

| Rank | Option | Privacy | Coverage | Effort | Server needed? |
|---|---|---|---|---|---|
| 1 | CSV/OFX/QFX/QIF import | Best (no network) | Every bank that exports a file | Low | No |
| 2 | On-device PDF statement parsing | Best (no network) | Most banks; layout-dependent | Medium to high (parser per bank) | No |
| 3 | NotificationListenerService (push notifications) | Good (on device, but reads every notification the user allows) | Only banks that send push alerts with amounts | Medium; **Play policy risk unverified** | No |
| 4 | SimpleFIN Bridge (user-run) | Medium (bank credentials sit with a third-party aggregator) | US banks | Low; paid by user | **Direct device call: [U]** |
| 5 | GoCardless Bank Account Data | Medium | EU/UK | Low | Likely yes (client secret) [U]; signups closed |
| 6 | Plaid / TrueLayer | Lowest for a no-server app | Broad | High | **Yes** (see §1.5) |

### 1.1 NotificationListenerService

- **How it works (documented):** Android's notification-access permission lets an app read notifications. A default notification listener gets access to all incoming notifications, and users can turn access off in Settings. Source: https://source.android.com/docs/automotive/hmi/notifications/notification-access (fetched via search, 2026-11-28).
- **Existing apps:** Bluecoins can create transactions from banking push notifications and bank SMS. Setup needs notification access, and the app keeps an allow-list of recognised banking apps. Its help pages say the feature is premium. Source: https://www.bluecoinsapp.com/?p=9368 and https://ram.bluecoinsapp.com/guide/bank-notifications/ (search results, 2026-11-28). Bluecoins' pages differ in detail between app versions, and I found no independent accuracy reviews.
- **Money Lover:** No evidence that it reads notifications on Android. Its bank sync is a paid "Linked Wallet" aggregator subscription through Finsify Hub. Source: https://apps.apple.com/app/id486312413 (search, 2026-11-28). The brief named Money Lover as a notification-based example; I could not confirm that.
- **Money Adjust:** a separate product that turns supported bank notifications into transactions and keeps data on the device. Source: search result listing, 2026-11-28. Not independently verified.
- **Cashew:** the search did not show that Cashew reads notifications. It is a manual-entry and import app. Source: Play listing via AppGoblin, see §2.2.
- **Play policy: UNVERIFIED.** I searched Google's Play help pages and found no NotificationListenerService-specific policy. I fetched "Permissions and APIs that Access Sensitive Information" (https://support.google.com/googleplay/android-developer/answer/16558241?hl=en, fetched 2026-11-28). It does not mention notification access or NotificationListenerService. It covers full-screen intent but not notification listeners. Play's **Financial features declaration** applies to any app with financial features, including apps that declare none (https://support.google.com/googleplay/android-developer/answer/13849271?hl=en, seen 2026-11-28). **Action: confirm in Play Console (App content) before building on this path.** A rejection or policy change would sink the main differentiator.
- **Risks:** (a) reviewer and policy risk [U]; (b) power-saving modes can stop background listeners, per Bluecoins' own help text (https://www.bluecoinsapp.com/?p=9381, search 2026-11-28); (c) banks change alert wording, so parsers break [U, general knowledge]; (d) the app sees non-financial notifications, so the privacy story must say so and the code must discard them on-device.

### 1.2 CSV/OFX/QFX/QIF import and PDF parsing

- **Offline evidence:** several offline budget apps import bank PDFs or CSVs and categorise on device. Offin (iOS) describes PDF/CSV import with no bank login. Source: https://apps.apple.com/app/6791779529 (search, 2026-11-28). The listing claims are marketing, not verified.
- **Trade-off:** manual or file-based import needs user effort. That is the cost of avoiding bank login.
- **Format coverage:** US banks commonly export CSV and QFX; I did not verify per-bank export formats [U].

### 1.3 SimpleFIN Bridge (user-run)

- **Pricing, from two sources that conflict:** https://beta-bridge.simplefin.org/ lists a plan for up to 25 institutions and 25 apps at $1.50 + tax per month, or $15.00 + tax per year. https://bridge.simplefin.org/simple states 50 cents per bank per month, billed quarterly. The current price must be checked on the signup page. Search 2026-11-28.
- **Actual Budget uses it:** https://actualbudget.org/docs/advanced/bank-sync/simplefin/ (search, 2026-11-28).
- **Can the device call it directly? [U].** I did not check SimpleFIN's protocol docs. My understanding is that the user's access URL is used for plain HTTPS requests with credentials embedded in it, so an app could call it without a developer server. **Verify this before design.** If it is true, the app holds the user's access URL on the device and must treat it as a secret.
- **Privacy:** bank credentials and data pass through SimpleFIN's bridge, a third party. This is a weaker privacy position than on-device-only, but it is user-chosen and revocable.

### 1.4 GoCardless Bank Account Data (EU/UK)

- **Free tier closed to new signups:** Actual's docs say GoCardless stopped accepting new Bank Account Data accounts from July 2025, with existing users kept working (https://actualbudget.org/docs/advanced/bank-sync/gocardless/, search 2026-11-28). The sources disagree on old free-tier limits (50 connections/month, or 4 syncs/day per bank). Treat the free tier as gone.
- **Paid tier:** a pay-as-you-go plan with a £100/€100 monthly fee (https://gocardless.com/bank-account-data, pricing as quoted in search, 2026-11-28). Verify on the live page.
- **Alternative named by a secondary guide:** Enable Banking (https://dev.to/johnfrandsen/gocardless-bank-account-data-alternatives-what-to-use-when-signups-are-disabled-326d, search 2026-11-28). Not verified.
- **Device-direct call: [U].** Such APIs normally need a client secret, and a secret inside an app is not a secret. Treat as needing a server, [U].

### 1.5 Plaid and TrueLayer

- **Plaid's own docs:** the access token can only be used with the client ID and secret, and the secret must be kept secret. Plaid advises never storing access tokens in client-side code. Source: https://plaid.com/docs/api/tokens/ and https://plaid.com/docs/quickstart/index.html.md (search, 2026-11-28). This is why Plaid needs a server, and it is a no-server app's dealbreaker.
- **TrueLayer:** same pattern; **[U]** not checked, assumed server-side for the same reason.
- **Fit:** only if Rekhon accepts a server, which conflicts with P-01 (no network on a core path) and P-04 (offline-first) from the project rules.

### 1.6 Recommended ingestion order for US/UK/EU

1. Ship file import (CSV/OFX/QFX/QIF) first. It is the lowest risk and needs no permission.
2. Add the notification listener only after the Play Console check in §1.1 passes, as an opt-in feature.
3. Consider SimpleFIN as an optional, user-paid, device-direct bridge, pending the **[U]** protocol check.
4. Skip Plaid and TrueLayer unless a server is accepted as a policy change.

---

## 2. Positioning and demand evidence

### 2.1 The market events

- **Mint:** Intuit shut Mint down. CNBC and NerdWallet give 23 March 2024 as the cutoff; Engadget quotes Intuit saying 24 March. Users moved to Credit Karma. Monthly budgets and custom categories did not carry over. Sources: https://www.cnbc.com/select/mint-budgeting-app-is-going-away-here-are-some-alternatives/ and https://www.nerdwallet.com/finance/news/mint-app-closing-what-it-means-how-to-pick-a-new-budget-service (search, 2026-11-28); https://www.engadget.com/intuit-is-closing-down-mint-its-popular-free-budget-tracking-app-054145229.html (search, 2026-11-28).
- **Plaid settlement:** $58M, reached August 2021 and given final approval in July 2022 (Northern District of California). The claim was that Plaid used banking credentials to harvest and sell data. Plaid says it has never sold data. Non-cash terms include data-minimisation commitments for three years. Sources: https://www.jurist.org/news/2021/08/plaid-agrees-to-pay-58-million-in-data-privacy-class-action-lawsuit/ and https://news.bloomberglaw.com/privacy-and-data-security/plaid-to-pay-58-million-to-settle-data-privacy-class-action (search result, 2026-11-28). **The brief said "Plaid's settlement" as current news. The settlement is from 2021-2022. I found no 2026 development.**

### 2.2 Cashew (offline Android budget app)

- **Figures differ by tracker.** AppGoblin: about 809.9K+ installs, 24.3K ratings, 4.76 average, last Play update 4 May 2026 (https://appgoblin.info/apps/com.budget.tracker_app). Grand-screen (dated 5 June 2025): 625,217+ installs, 4.8 from 19,437 reviews (https://grand-screen.com/apps/cashew-expense-budget-tracker/). Use the Play Store page for the current figures.
- **Model:** freemium, with a one-time purchase or subscription, per AlternativeTo (https://alternativeto.net/software/cashew--expense-budget-tracker/about). Users complain about the subscription on Grand-screen. That is a user comment, not a fact.
- **Not the same app:** "Cashews Finance" (com.cashews.finance) has far fewer installs. Do not conflate.
- **Significance:** Cashew shows that offline, non-bank-linked budgeting has a large Android audience. It does not show that privacy is the reason people choose it. **[U]** the brief's "offline" framing is an inference from the listing, not from user research.

### 2.3 Demand evidence for privacy and offline budgeting

- **Actual Budget (open source, local-first, bank sync via SimpleFIN or GoCardless):** GitHub stars went from about 25.9k (16 April 2026, Star History: https://star-history.com/actualbudget/actual) to 29.7k (25 October 2026, Open Source Alternatives: https://www.opensourcealternatives.to/item/actual). OpenAlternative reports +600 stars in 30 days, undated (https://openalternative.co/compare/actual/vs/budget-board). GitHub stars are interest, not users. No active-user count was found.
- **Reddit threads:** **not found.** The search returned no r/personalfinance or r/fossdroid threads on offline or private budgeting. **[U]**: the claim that Reddit users ask for offline budgeting apps is unverified. Next step: search Reddit directly.
- **Other offline apps:** Budgie (Android, free, no bank connections) at https://play.google.com/store/apps/details?id=com.app.budge; Offin (iOS); Simple Offline Budget (iOS, $1.99). Install counts were not found for most of them.
- **Bluecoins:** Bluecoins has an established notification-based feature and a help-centre presence (§1.1). I did not find an install count in this session. **[U]**.
- **Copilot Money:** a premium iOS app. No install or rating data gathered. It is the most-cited US comparison in 2026 reviews (https://www.thepennyhoarder.com/?p=225952, search 2026-11-28).

### 2.4 Positioning claims, and whether they hold

| Claim | Evidence | Status |
|---|---|---|
| "No bank login" | Offline apps and Actual's local-first model use this | Supported by several sources, but it is a trade-off, not a unique benefit |
| "Open source (AGPL)" | Actual Budget's 25k+ stars show demand for open source finance | Supported for the category |
| "Explainable" (P-02) | No source compares explainability across budgeting apps | **[U]**: an untested differentiator |
| "After Mint and Plaid" | Mint closure and Plaid settlement are documented | Supported as context, but dated (2021 and 2024) |

---

## 3. iOS

- **How big a blocker?** Copilot Money is iOS, iPadOS and macOS only, and 2026 sources say no Android release is announced (https://www.thepennyhoarder.com/?p=225952; https://joingerald.com/learn/financial-wellness/copilot-money; search 2026-11-28). Those pages include competitor-marketing sources, so treat them with some caution. Android users reach Copilot through a web app. Copilot's iOS-only status is a sign that **the US premium budgeting market is partly iOS-led**. The brief's claim that iOS is a "blocker" is plausible, but I did not measure the US iOS share among budgeting-app users. **[U]**.
- **Platform constraint (not searched; known platform behaviour):** [U] iOS does not offer third-party apps a general way to read other apps' push notifications. The notification-listener path therefore **cannot be ported to iOS**. An iOS version would have to rely on file import, PDF parsing, or an aggregator, which changes the product. Verify against Apple's developer documentation before committing.
- **Kotlin Multiplatform route:** Compose Multiplatform for iOS has been **Stable since version 1.8.0 (May 2025)**, per JetBrains (https://blog.jetbrains.com/kotlin/2025/05/compose-multiplatform-1-8-0-released-compose-multiplatform-for-ios-is-stable-and-production-ready/, search 2026-11-28). Kotlin's stability table lists iOS as stable (https://kotlinlang.org/docs/multiplatform/supported-platforms.html). JetBrains' own survey says 96% of teams had no major performance problems. That figure is from JetBrains and should be treated as vendor data.
- **Fit with Rekhon's domain modules:** the project rules say `:core:model` and `:domain:*` are pure Kotlin (JVM), with no Android imports. That makes them candidates for a KMP `commonMain` source set. **[U]** whether they use JVM-only APIs (`java.*`, some `BigDecimal` or `Clock` usage) that would need replacing. Check before planning. Storage (Room, DataStore) and the Android-only ingestion layer would need iOS equivalents.
- **Recommendation:** iOS is phase 3. A KMP domain core is worth keeping in mind now, because it costs little if the domain is already pure. It is not worth building iOS UI until phase 2 is proven on Android.

---

## 4. Business entry for an Indian founder

### 4.1 Delaware flip

- **Mechanics:** a new Delaware C-Corp is placed above the Indian company. Indian-side obligations cover FEMA, income tax, company law, transfer pricing and employee equity (https://echai.ventures/startingup/incorporation-legal/my-company-has-a-delaware-or-singapore-parent-but-all-the-business-is-in-india-should-i-reverse-flip-in-2026-and-what-does-it-cost, search 2026-11-28; https://treelife.in/legal/flip-structure-for-indian-startups/).
- **Cost: not found.** No 2026 cost breakdown for the flip or DRHP. **[U]**. Get advisor quotes.
- **FEMA ODI:** under the automatic route, an Indian company can invest up to 400% of its net worth in an overseas entity without RBI approval (https://treelife.in/tag/fema-odi-flip-structure/, search 2026-11-28). **Sources disagree on the reporting deadline:** one says Form FC before or at the time of investment, another says Form ODI within 60 days. Verify with a practitioner.
- **Timing advice (one advisory source):** do the flip when there is real US pipeline, not before. A premature flip adds FEMA and compliance cost (https://echai.ventures/startingup/seed-fundraising/where-and-how-should-i-incorporate-to-raise-and-does-the-delaware-flip-still-make-sense-for-indian-founders, search 2026-11-28).
- **Cautionary case:** Groww's reverse flip (Delaware back to an Indian holding structure) reportedly cost $159.4M in US federal exit taxes, per a secondary source (search 2026-11-28, treelife/echai). **[U]** the exact figure; check the primary report before quoting.
- **Stripe Atlas:** not searched; **[U]**. Its pricing and eligibility for Indian residents must be checked on stripe.com/atlas.

### 4.2 Accelerators

- **YC:** the February 2026 YC blog says it invests in US, Canada, Cayman and Singapore corporations (https://www.ycombinator.com/blog/adding-canada-back, search 2026-11-28). India is not on that list, so an Indian-incorporated company would likely need a parent in one of those four places. **[U]**, not confirmed for India. YC's Fall 2026 deadline was 27 July 2026 (heysuccess listing), so that batch is closed.
- **Visas:** a 2023 TechCrunch piece says YC attributed low Indian and Southeast Asian participation to visa problems (https://techcrunch.com/2023/09/19/yc-says-visa-challenges-hampering-participation-of-international-founders). Dated.
- **Antler:** no source found. **[U]**.
- **Techstars:** not searched. **[U]**.

### 4.3 Play Console payments and tax

- **Fees, with sources that conflict:** Google's 2026 announcement says a service fee applies to all transactions. Subscriptions are reported at a 10% service fee, but Adapty says the 5% Play billing fee comes on top, for a 15% total (https://adapty.io/blog/markdown/google-play-billing-changes-subscriptions-fees.md, search 2026-11-28). Google's older help page still says 15% for auto-renewing subscriptions (https://support.google.com/googleplay/android-developer/answer/112622). **Confirm in the Play Console fee schedule before pricing.**
- **Reduced-rate programme:** reports say reduced rates apply from 30 September 2026 for participating apps (search, 2026-11-28). **[U]** eligibility.
- **W-8BEN:** a non-US developer submits Form W-8BEN in the payments profile. Without it, Google may apply backup withholding at 24% or chapter 3 withholding at 30% on applicable payments. Treaty claims may need a foreign TIN. The form needs refreshing every three years (https://support.google.com/paymentscenter/answer/10349995 and https://support.google.com/books/partner/answer/10722804, search 2026-11-28). The Play tax help is a Google support summary; get tax advice for the India-US treaty position.

### 4.4 Is a US entity needed to sell on Play in the US?

- **Not found as a requirement.** The search did not show that Play requires a US entity to distribute to US users. An Indian developer can publish, but the payments profile, tax forms and any US-address rules apply (search 2026-11-28). **[U]**: confirm merchant eligibility for an Indian developer account in Play Console. The echai guide also argues a non-US company can sell to US customers without a US entity, but that is a secondary source (https://echai.ventures/startingup/selling-enterprise/do-i-need-a-us-or-delaware-entity-to-sell-to-american-enterprises-or-can-i-close-the-deal-from-my-indian-company).

---

## 5. Regulation

### 5.1 SEC / state investment-adviser rules

- **Publisher's exclusion:** Advisers Act section 202(a)(11)(D), based on Lowe v. SEC. It has to meet its own criteria (https://www.mayerbrown.com/-/media/files/perspectives-events/publications/2022/06/748439790_6.pdf and https://www.wsgr.com/en/insights/informationor-advice-sec-regulation-of-information-providers-may-expand-to-include-providers-of-innovative-investment-analytics.html, search 2026-11-28).
- **Risk signal:** the SEC has issued a request for comment on information providers acting as advisers. Some commentators say software providers should not assume exclusion (https://www.vedderprice.com/sec-issues-request-for-comment-on-certain-information-providers-acting-as-investment-advisers, search 2026-11-28).
- **Budgeting-app specifics:** not found. **[U]**: a tool that gives personalised spending or savings advice may be closer to the line than a tool that only categorises. Get a legal opinion before shipping any "invest" or "save toward" feature. P-07 (advice, never orders) helps.
- **Seeking Alpha (2024):** a federal court dismissed a class action, applying the publisher's exclusion (https://katten.com/insights/advisories/judge-dismisses-case-against-seeking-alpha-implications-for-publishers-of-financial-information, search 2026-11-28).

### 5.2 FTC subscription rules

- **Click-to-cancel:** the Eighth Circuit vacated the FTC rule on 8 July 2025 in Custom Communications, Inc. v. FTC, before its 14 July 2025 effective date. The ground was procedural (no preliminary regulatory analysis) (https://www.fenwick.com/insights/publications/eighth-circuit-vacates-ftcs-click-to-cancel-rule, search 2026-11-28).
- **Status now:** no 2026 FTC action found. Over half of US states have automatic-renewal laws, many as strict as the vacated rule (https://www.wilmerhale.com/en/sitecore/content/whlaunch/home/research/news-publications/20250801-eighth-circuit-vacates-the-ftcs-click-to-cancel-rule-but-federal-and-state-regulators-likely-to-remain-active, search 2026-11-28). **Design for state law (for example California's ARL), not the federal rule.**

### 5.3 CFPB Section 1033 (open banking)

- **Status (latest found, August 2026):** the rule is enjoined and under reconsideration. The CFPB sent a new proposal to OIRA in August 2026 (https://www.consumerfinancemonitor.com/2026/08/06/cfpb-sends-new-section-1033-open-banking-proposal-to-oira-for-review/, search 2026-11-28; https://www.cozen.com/news-resources/publications/2026/section-1033-compliance-date-open-banking-rule-enjoined-and-under-reconsideration). Sources differ on the compliance dates (June 30, 2026 per one; "passed without enforcement" per another).
- **Implication:** the federal rule that would have made bank data access cheap is in flux. The file-import and notification paths do not depend on it. Aggregator-based options (SimpleFIN, GoCardless) do depend on bank cooperation, which the rewrite may or may not change. **Re-check the Federal Register before phase 1.**

### 5.4 GDPR (no server)

- **Household exemption:** Article 2(2)(c) covers purely personal or household activity. It is construed narrowly (CJEU Ryneš), and does not cover processing connected with professional or commercial activity (https://dataprotection.ie/en/faqs/general/what-household-exemption, search 2026-11-28).
- **Developer's status:** whether a developer who ships an app that stores all data on the user's device is a "controller" is **not resolved** by these results. **[U]**: the general view is that a developer who never receives personal data is not a controller for that processing, but the EDPB has guidance on app developers I did not read. Read EDPB guidelines before the EU launch.
- **Practical:** an offline app with no telemetry has a small GDPR footprint. Any crash reporting, analytics or update check must be checked against GDPR and P-01.

### 5.5 UK FCA

- **Perimeter:** a law-firm explainer says budgeting tools and aggregators can fall inside the FCA perimeter, especially if they promote or facilitate financial products (https://weareaffective.com/learning-centre/which-regulatory-frameworks-apply-to-financial-mobile-apps, search 2026-11-28). It is a vendor source, not FCA guidance.
- **Open banking:** the FCA plans to consult on its long-term open-banking framework before the end of 2026 (https://www.fca.org.uk/news/press-releases/fca-sets-out-vision-open-finance, search 2026-11-28). AIS services are generally payment services.
- **Verdict:** unresolved for a pure on-device tool. **Get FCA perimeter advice before any UK launch with a bank-data feature.**

---

## 6. Phased entry plan

Milestones are **proposed targets, not forecasts**. No numbers below are from research.

### Phase 0: Global FOSS and privacy community (now to first release)

- **Channels:** GitHub (AGPL repo, issues, discussions); F-Droid (FOSS distribution, no Play dependency); r/fossdroid, r/privacy, r/selfhosted, r/personalfinance (read rules first, do not spam); Hacker News "Show HN"; Mastodon and Lemmy FOSS communities; Actual Budget's community (as a comparison, not a competitor).
- **Milestones:** README and ENGINE docs public; a reproducible build; a security/threat-model page; the first external contributor merged.
- **Why first:** Actual Budget's star growth (§2.3) shows an audience for open, local-first finance. Community feedback is free and it tests the message before paid marketing.

### Phase 1: Indian diaspora in the US, UK, Canada

- **Channels:** r/IndiaInvestments and r/IndianFinance (verify these subreddits exist and their rules before posting); diaspora WhatsApp and LinkedIn groups; Indian professional networks in US tech hubs; Indian-diaspora podcasts and newsletters. **[U]** each channel's reach.
- **Why this audience:** they already use the Rekhon model (SMS-based India app). For them the US/UK version is about bank alerts and CSV import. Diaspora users may hold INR and USD accounts, which needs the multi-currency checked.
- **Milestones:** a US/UK Play listing live; file import working for the top banks in each country (bank list to be compiled); 50 retained users who give qualitative feedback (a target, not a benchmark).

### Phase 2: Privacy-segment Android users (US, UK, Germany, Canada)

- **Channels:** F-Droid and GrapheneOS/Privacy-focused communities; Android privacy reviewers and blogs; Play Store listing optimised for "offline budget" and "no bank login" search terms (Cashew and Budgie are the comparison set, §2.2); Reddit communities for Android privacy.
- **Market context (user-supplied, [U]):** Android share is about 48% in the US, 50% in the UK, 72% in Germany and 35% in Canada. **These numbers came from the brief, not a source I checked.** Verify with StatCounter before using them in a plan.
- **Milestones:** the notification listener, if the §1.1 Play check passes, released as opt-in; a Play Console quality bar met; a first paid tier decision (Play billing fee in §4.3).

### Phase 3: iOS

- **Gate:** only after phase 2 retention is measured. iOS is a new build with no notification-listener path (§3).
- **Channels:** App Store search, Apple Reddit communities, the KMP domain core (if §3's pure-JVM check passes).
- **Milestones:** iOS build sharing the domain core; file-import parity with Android; App Store privacy label filled in with "data not collected."

### Cross-phase gates

| Gate | Check | Source |
|---|---|---|
| Notification listener allowed on Play | Play Console App content and sensitive-permission declarations | §1.1 (unverified) |
| Fee and tax setup | Play Console fee schedule and W-8BEN | §4.3 |
| Flip timing | Advisor quote, FEMA ODI reporting | §4.1 |
| US adviser exclusion | Legal opinion before any "save/invest" feature | §5.1 |
| UK perimeter | FCA advice before UK bank-data launch | §5.5 |
| CFPB 1033 | Federal Register check | §5.3 |

---

## 7. Open items (all [U] or unresolved)

1. Google Play policy for NotificationListenerService apps: not found. Check in Play Console.
2. Whether SimpleFIN's API can be called directly from the device. Check SimpleFIN's developer docs.
3. Current SimpleFIN price: sources conflict (per-plan vs per-bank).
4. Flip cost and DRHP cost: not found.
5. Stripe Atlas and Antler: not searched.
6. Reddit demand for offline budgeting: not found.
7. Cashew install and rating figures: conflict across trackers.
8. Android market-share figures in the brief: not verified.
9. Whether the domain modules use JVM-only APIs (KMP readiness): check the code.
10. EDPB guidance on app developers as controllers: not read.
11. FCA perimeter for an AIS-only budgeting app: not confirmed.
12. Groww $159.4M exit-tax figure: secondary source.
