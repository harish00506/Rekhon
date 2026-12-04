# Rekhon: launch channel research

Research date: 2026-11-28. Method: WebSearch only (no full page fetches), so every claim below rests on search snippets. Items marked **[U]** are unverified, or the sources conflicted, and need a direct check before you act on them.

Source key used in the tables:
- Play closed testing: https://support.google.com/googleplay/android-developer/answer/14151465
- Play SMS/Call Log policy: https://support.google.com/googleplay/android-developer/answer/9047303
- F-Droid Inclusion Policy: https://f-droid.org/en/docs/Inclusion_Policy/
- IzzyOnDroid policy: https://izzyondroid.org/docs/general/AppInclusionPolicy/
- Product Hunt fair voting: https://help.producthunt.com/en/articles/11869098-how-does-product-hunt-ensure-fair-voting-and-prevent-spam-or-vote-manipulation
- Show HN / HN guidelines: https://news.ycombinator.com/showhn.html and https://news.ycombinator.com/newsguidelines.html
- Privacy Guides criteria: https://www.privacyguides.org/en/about/criteria/
- Accrescent developer docs: https://accrescent.app/docs/guide/getting-started/new-app.html
- Indus developer policy: https://www.indusappstore.com/developer-policy/
- AlternativeTo FAQ: https://alternativeto.net/faq/

---

## 0. Findings that change the plan

1. **Play SMS rule is the biggest single risk.** Google restricts READ_SMS to apps whose *core* functionality needs it, and says the app must be the designated default SMS handler to request it. Narrow exceptions exist (a temporary exception only where no alternative method exists). Apps must file the Permissions Declaration Form in Play Console and attach a video showing the core function. Rekhon is an offline SMS-parsing app, so it is not a default-SMS app and has to justify the exception. Treat Play as possibly unavailable for the SMS feature, or ship a Play build without READ_SMS (manual entry or share-sheet import). Verify the current full policy text before filing. Source: https://support.google.com/googleplay/android-developer/answer/9047303 (snippet-level).
2. **The READ_CALL_LOG policy is changing.** A July 2026 policy preview removes account verification by phone call as a use case. This is from a search summary, so **[U]** until confirmed in the policy page.
3. **F-Droid is probably blocked by ML Kit, but this is inference [U].** The F-Droid policy bans proprietary tracking and ad libraries and requires a fully FLOSS build. It explicitly names Google Play Services and Firebase. The search did not confirm anything about ML Kit by name. ML Kit is a Google proprietary dependency, so it is a probable blocker for the main repo. The fix is a FLOSS build flavour without ML Kit (for example, a non-OCR build), which the policy allows through a "build flavour" route. Check the current English policy before deciding.
4. **IzzyOnDroid is the realistic early F-Droid-ecosystem channel.** Its rules are free licence (OSI/FSF-approved), APK size limit about 30 MB, Fastlane metadata in the repo, and manual review. Its tracker policy is more lenient than F-Droid's main repo, but tolerated is not the same as accepted [U on current wording].
5. **Play's 12-tester rule is confirmed.** Personal accounts created after 13 Nov 2023 need at least 12 testers opted in for 14 continuous days before production access. Guides give about three weeks end to end. Some sources add a 2025+ engagement check [U, anecdotal].

---

## 1. App distribution

### 1a. Google Play closed testing (12 testers x 14 days)

| Item | Finding | Source / date |
|---|---|---|
| Rule | Personal accounts created after 13 Nov 2023 must run closed testing with ≥12 testers opted in for ≥14 days before applying for production. Testers must have been opted in continuously for the preceding 14 days. | https://support.google.com/googleplay/android-developer/answer/14151465 (accessed 2026-11-28) |
| "20 testers" | Some Reddit snippets quote 20. The official page says 12. Use 12. | Reddit snippets, https://redlib.ssps.io/r/AndroidClosedTesting/comments/186o19d/app_testing_requirements_for_new_personal (Nov 2023) |
| Reset on dropout | Conflicting: one guide says falling below 12 resets the clock, another says only pausing or halting the track does. **[U]** | https://proandroiddev.com/how-to-get-12-testers-for-google-play-closed-testing-and-actually-pass-6a2ab52a0779 |
| Engagement check | Anecdotal report that Google also judges engagement, so a 14-day count alone may not pass. **[U]** | https://dev.to/tizoc_araujo_3cd9fb67191f/google-play-closed-testing-rejected-for-insufficient-engagement-what-that-actually-means-in-2026-ion |
| Effort | Recruit 12 real Android users who stay installed 14 days. Plan for ~3 weeks from first upload. | Guides, e.g. https://www.testerscommunity.com/blog/google-play-closed-testing-requirements-2026 [U on timeline] |
| Rule date | One guide dates the rule "November 2024". The official page says Nov 2023. Use the official date. | https://12-testers-for-14-days.github.io/blog/google-play-console-closed-testing-requirements-2026 |
| Evidence of results | No reliable public numbers on success rate. Anecdotes of rejection "after 14 days". | https://dev.to/testerscommunity/google-play-rejected-my-app-after-14-days-of-testing-here-is-what-i-did-wrong-3c21 |

### 1b. Play READ_SMS Permissions Declaration

| Item | Finding | Source |
|---|---|---|
| Scope | SMS and Call Log permissions are restricted. Allowed only for core functionality (the app's main purpose). | https://support.google.com/googleplay/android-developer/answer/9047303 |
| Default handler | App generally must be default SMS handler to request these. Temporary exception only when the permission enables listed core functionality and no alternative exists. | same |
| Form | Declare in Play Console. Pick a supported use case. Attach a video demo of the core function. | same; form link in Play Console |
| Alternatives | Google wants SMS Retriever API or other compliant alternatives where possible. Stop accessing data immediately when default-handler status is lost. | same |
| Consequence | Non-compliant apps may be removed. | same |
| Effort | High: policy reading, video, possible multi-round review. | [U on review time] |
| Recommended path | (a) Decide whether the SMS-reading feature is core enough to justify the exception. (b) If not, ship Play without READ_SMS and offer import by share sheet, file, or paste, and keep SMS parsing for F-Droid/direct APK. Verify before shipping. | derived |

### 1c. F-Droid

| Item | Finding | Source |
|---|---|---|
| Free software | Whole build must be FLOSS. Infrastructure builds from public source with a 100% FLOSS toolchain. | https://f-droid.org/en/docs/Inclusion_Policy/ |
| Proprietary libs | Proprietary tracking/ad libraries and Google Play Services / Firebase / Crashlytics are forbidden. | same (search snippet, several localized copies) |
| Rebuildability | Dependencies must be built from source or come from a trusted FLOSS Maven repo. Apps that fail to rebuild are rejected. | same |
| Anti-features | Non-free deps and tracking get listed as anti-features, which do not always disqualify. | same |
| Upstream fix | Provide a FLOSS alternative or a build flavour without the dependency. | same |
| ML Kit | ML Kit is proprietary Google. Not confirmed by name in results. **Probably blocks the main repo unless a flavour omits it [U].** | inference from policy |
| Appeal | team@f-droid.org | same |
| Timeline | Not verified. Inclusion review can take weeks to months. **[U]** | no source found |
| Effort | Medium if the build is already FLOSS. High if ML Kit must be replaced or a flavour added. | derived |

### 1d. IzzyOnDroid

| Item | Finding | Source |
|---|---|---|
| Licence | Free and open source, under an OSI- or FSF-approved licence. | https://izzyondroid.org/docs/general/AppInclusionPolicy/ |
| APK | Prefers APKs from the project (for reproducibility). Up to ~30 MB per APK. Keeps up to 3 versions. | same |
| Metadata | Fastlane structure in the repo. | same |
| Content | Violent, hateful or explicit content rejected. Not relevant to Rekhon. | same |
| Permissions | Install permissions (self-updaters) are a problem for non-package-managers. Rekhon's READ_SMS is not an install permission, so it is fine. Do not add a self-updater. | same |
| Process | Contact the maintainer via the Maintenance Repo on GitLab. Manual review for new apps, automatic per update. | same |
| Effort | Low to medium: Fastlane metadata, GitLab contact, one APK per release. | derived |
| Evidence | Not verified. | [U] |

### 1e. Other distribution channels

| Channel | Requirements / facts | Effort | Evidence | Source and date |
|---|---|---|---|---|
| **Obtainium** | Installs from GitHub, GitLab, F-Droid, IzzyOnDroid, etc. Users add the app by URL. No review. Rate-limited GitHub API, so a token helps users. | Near zero, once GitHub Releases publish signed APKs. | Listed as a source in F-Droid and an Obtainium wiki. Obtainium's own repo is active (update in May 2026). | https://imranr98.github.io/Obtainium-Wiki/sources ; https://gigazine.net/news/20260509-obtainium [date check on second source] |
| **GitHub Releases** | Signed APK per tag, changelog, release notes. Free. | Low. | Standard path that Obtainium and IzzyOnDroid rely on. | https://github.com/ImranR98/Obtainium (general) [U on usage numbers] |
| **Accrescent** | Developer console; GitHub login only; access by allowlist, requested by email. Uploads must be split APK sets (.apks), not monolithic APKs. Team handles some steps manually. Updates usually publish without waiting for review. | Medium (building split APKs, email request). | No published install numbers found. | https://accrescent.app/docs/guide/getting-started/new-app.html ; docs may have changed [U] |
| **Amazon Appstore** | Free to join, per Amazon's developer docs. Split is 70/30, or 80/20 for small businesses. One 2026 guide says the store is Fire-only since 20 Aug 2025, which would remove the general-Android route. **[U conflicting]** | Medium. | No evidence. | https://developer.amazon.com/de/docs/reports-promo/payments-understand.html |
| **Samsung Galaxy Store** | Samsung FAQ: no sign-up or annual fee to publish. Revenue share applies to Samsung Checkout transactions. Commission is 20% per 2025 guide; older listings say 30%. **[U]** | Medium (account, review). | No evidence. | https://developer.samsung.com/galaxy-games/faq.html (games FAQ, not general) [U] |
| **Huawei AppGallery** | Conflicting: one source says no fee, another says verified developer account plus fee windows for monetized apps. **[U]** | Medium. | No evidence. | Check Huawei developer console |
| **Indus Appstore (India)** | PhonePe launched a self-serve developer platform in Sept 2023. Listings free for the first year, then a small annual fee (per 2023 coverage). No commission on in-app payments. Developer policy: store may review target-group info, misrepresentation leads to removal. Fit for an Indian, offline, no-account app. | Low to medium (self-serve). | 2023 coverage only. Current fee and reach **[U]**. | https://www.indusappstore.com/developer-policy/ ; https://yourstory.com/2023/11/indus-accelerate-indian-appstore-developers-hope |

---

## 2. Launch platforms

| Channel | Audience | Requirements / rules | Effort | Expected outcome, with evidence | Source, date |
|---|---|---|---|---|---|
| **Product Hunt** | Founders, early adopters, Android/fintech enthusiasts. | Fair-voting rules: no vote rings, no vote buying, no coordinated engagement. Enforcement is automated plus manual, and non-genuine votes are removed. Staff says it bans paid-vote accounts. Detection criteria are not public. | High: 1–2 weeks of prep, assets, hunter, maker comments, 12:01 AM PT start. | Best day: data is mixed. A Databox analysis of 2026 launches says Saturday has the lowest threshold to reach the top 5, while Tue–Thu is conventional. Sources are founder posts, not PH data. **[U]**. "Comment density matters" is a small unverified study. | https://help.producthunt.com/en/articles/11869098-how-does-product-hunt-ensure-fair-voting-and-prevent-spam-or-vote-manipulation ; Databox post on PH (2026) https://www.producthunt.com/p/databox/i-ve-analyzed-all-2026-ph-launches-to-find-the-best-day-to-launch-saturday-wins-and-it-s-not-close-2 |
| **Show HN** | Developers, privacy and security folk. | Official rules: must be something people can try (no landing pages, no waitlists, no fundraisers). Title starts "Show HN:". Moderators check for spirit of HN. Voting-ring detection can suppress posts. | Low to medium: write a good post, be present for comments for ~3–6 hours. | Front-page odds: Gwern's analysis uses logistic regression on HN submissions (no clean number for Show HN specifically). Treat as low odds without a strong hook. **[U, no reliable public rate]** | https://news.ycombinator.com/showhn.html ; https://gwern.net/hn |
| **BetaList** | Early-stage founders, testers. | Free and paid listing options. Rules and current review time not verified. | Low. | Not verified. **[U]** | Not searched |
| **AlternativeTo** | Users searching for alternatives to Mint, YNAB, Money Manager. | New users must wait 1 week before submitting a new app page. Suggested alternatives go through review. Mint is discontinued, so suggest Rekhon as an alternative to Mint (on the Mint page) and to YNAB and Money Manager as alternatives. | Low. | Traffic not verified. **[U]** | https://alternativeto.net/faq/ (accessed 2026-11-28); "Suggest Alternatives" flow |
| **Indie Hackers** | Indie builders. | Not verified. | Low. | Not verified. **[U]** | Not searched |
| **Uneed** | Indie launch directory. | Not verified. | Low. | Not verified. **[U]** | Not searched |
| **Peerlist (India)** | Indian tech community. | Not verified. Peerlist is a professional network with a projects feature. | Low. | Not verified. **[U]** | Not searched |
| **Microlaunch** | Indie launch directory. | Not verified. | Low. | Not verified. **[U]** | Not searched |
| **SaaSHub** | Alternative-to listings (SaaS-focused). | Not verified. Lists Mint alternatives on its own site. | Low. | Not verified. **[U]** | https://www.saashub.com/mint-alternatives (appears in search, content not read) |
| **OpenAlternative** | Open-source alternatives directory. Fits AGPL. | Not verified. | Low. | Not verified. **[U]** | Not searched |
| **awesome-android-apps** | Android devs and users. | Not verified. Usually PR to add a link. | Low. | Not verified. **[U]** | Not searched |
| **awesome-privacy** | Privacy-minded users. | Not verified. Usually PR, with criteria in CONTRIBUTING. | Low. | Not verified. **[U]** | Not searched |
| **awesome-selfhosted** | Self-hosters. Rekhon has no server, so likely a poor fit. | Not verified. | Low. | Likely off-topic. **[U]** | Not searched |
| **Privacy Guides** | Privacy-focused Android users. High trust. | Submissions only via the community forum. Criteria: security best practices, open source preferred, cross-platform preferred, actively maintained, usable by non-technical users, documentation. Developer self-submit needs disclosure of role, a threat model, a security whitepaper for sensitive-data apps, and audit status. | High: whitepaper, threat model, audit status. | Not verified. Treat as a later milestone, after an audit or whitepaper. | https://www.privacyguides.org/en/about/criteria/ |

---

## 3. Content and press

| Channel | Audience | Rules / requirements | Effort | Expected outcome | Source, date |
|---|---|---|---|---|---|
| **LinkedIn series** (founder plan) | Indian fintech and dev network. | Brand and reputation. Keep the series going weekly. | Medium, ongoing. | Not verified. **[U]** | Project memory: LinkedIn post format (W04) |
| **X/Twitter build-in-public** | Indie devs, privacy and Android communities. | No rules beyond platform terms. Bot posting banned. | Medium, ongoing. | Not verified. **[U]** | Not searched |
| **YouTube demos** | Android users. | Short demo of the offline parse. Video also needed for Play SMS form. | Medium: one shoot covers both. | Not verified. **[U]** | Not searched |
| **dev.to / Medium / Hashnode** | Developers. Good fit for "Money as Long paise" and "an offline AI that cannot invent numbers". | Platform rules: no blatant self-promo in tags. Not verified. | Medium: write once, cross-post. | Not verified. **[U]** | Not searched |
| **Tech press tip lines** (Android Police, XDA, It's FOSS, YourStory, Inc42, TechCrunch India) | Press readers. | Tip lines and pitch emails. Typical pitch: a clear angle (open-source, privacy, India-built), not a launch notice. | Low to medium. | Not verified. **[U]** | Not searched |
| **Podcasts** | Indie dev and fintech. | Pitch guest slots. | Medium. | Not verified. **[U]** | Not searched |

---

## 4. Tester recruitment

| Channel | Audience | Rules and risk | Effort | Expected outcome | Source |
|---|---|---|---|---|---|
| **r/AndroidClosedTesting** | Developers who swap tests. | Built for tester swaps (the rule is about the 12-tester requirement). Posts typically offer a test in exchange. Check sidebar rules before posting. | Low to medium. | Not verified. **[U]** | https://redlib.ssps.io/r/AndroidClosedTesting (snippet) |
| **r/TestersCommunity** | Developers needing testers. | A hub for closed testing. Many dev communities ban self-promo. Read rules first. | Low to medium. | Not verified. **[U]** | https://www.testerscommunity.com/en/free-app-testers |
| **Paid or structured tester swaps** (BetaSwap, TheClosedTest, other paid services) | Paid or swapped testers. | Google's policy applies the same way. Paid testers risk being bots or not real users, which can fail the 14-day check. **Play policy risk**: fake or incentivised testers can get the account flagged. | Varies. | Not verified. **[U]** | https://www.producthunt.com/p/betaswap/betaswap ; Fiverr listings (not recommended) |
| **Discord groups** | Android dev communities. | Check each server's self-promo rules. | Low. | Not verified. **[U]** | Not searched |
| **University and GDG networks (India)** | Students and Android devs. | Ask for a beta group through GDG chapter leads. Students are good real users. | Low to medium. | Not verified. **[U]** | Not searched |

**Play policy risk on testers:** Paying or incentivising testers, or using bot accounts, violates the spirit of Google's rule. Recruit real users who will use the app for 14 days, and do not rely on paid testers.

---

## 5. Six-week launch sequence (proposed)

| Week | Action | Gate |
|---|---|---|
| 1 | Decide the Play SMS path (see §0.1). Make the FLOSS flavour decision for ML Kit (see §0.3). Set up GitHub Releases with signed APKs and Fastlane metadata. Start a Play closed test. | Play closed test live. GitHub Release published. |
| 2 | Recruit 12+ testers (r/AndroidClosedTesting, GDG, university groups, Discord). Email Accrescent for allowlist if relevant. Submit to IzzyOnDroid via GitLab. | Tester count holds. |
| 3 | Continue the 14-day closed test. Write the first engineering post ("Money as Long paise"). Start the LinkedIn series. Submit to AlternativeTo. | Testers still opted in. |
| 4 | Soft beta on GitHub and Obtainium. Collect bug reports. Prepare the Play Permissions Declaration with a video. Submit to Indus Appstore. | Play production access request filed. |
| 5 | Show HN (post Tue–Thu, be present for comments). Product Hunt launch with a hunter. No vote rings. Second engineering post. | Show HN and PH live. |
| 6 | Tech press pitches (YourStory, Inc42, It's FOSS, XDA). Podcast outreach. Review data. | Press pitches sent. |

**Note:** F-Droid is not in the 6-week window. Timeline is unverified **[U]**. IzzyOnDroid is the realistic early step in the F-Droid ecosystem.

---

## 6. Pitfalls

1. **Play SMS rejection.** READ_SMS without default-handler status and without a justified core use case gets rejected or removed. Mitigation: plan a non-SMS import path for Play (§0.1).
2. **Play 12-tester engagement check.** Testers who uninstall or go inactive can fail the 14-day test. Mitigation: recruit more than 12 and keep them engaged (§1a) [U].
3. **Paid or bot testers.** Can get the account flagged. Mitigation: real users only.
4. **F-Droid blocked by ML Kit.** The main repo likely rejects a proprietary Google dependency. Mitigation: a FLOSS flavour, or IzzyOnDroid for the early phase (§1c).
5. **Product Hunt vote rings.** Coordinated voting or buying votes gets votes removed and may get accounts banned. Mitigation: ask people to try the app, not to vote (§2) [U on ban thresholds].
6. **Show HN requires something people can try.** A waitlist or landing page gets no traction and may be flagged. Mitigation: ship a working build first (§2).
7. **Reddit self-promo bans.** Most subreddits ban self-promotion or tester-swap posts outside their rules. Mitigation: read each sidebar first. r/privacy rules not verified **[U]**.
8. **Privacy Guides needs a whitepaper and an audit story.** Not a launch-week channel (§2).
9. **Amazon/Huawei/Samsung terms are unclear.** Check each developer console before spending time (§1e).
10. **Citation dates.** Several sources are 2023–2025 snippets. Re-check Play, F-Droid, Accrescent, Indus and Samsung terms before acting.

---

## 7. Open items (what I could not verify)

- Current Play READ_SMS full policy text, and whether a no-SMS Play build is viable.
- ML Kit status under F-Droid policy (named check).
- Product Hunt, Show HN and BetaList outcome data for indie apps (no reliable public numbers found).
- Indus Appstore current fee and reach.
- Huawei fee, Samsung commission, Amazon Fire-only status.
- All Tier 2 directories (Indie Hackers, Uneed, Peerlist, Microlaunch, SaaSHub, OpenAlternative) and awesome-list rules, which were not searched.
- r/privacy, Discord and GDG rules.
- Press tip-line rules and podcast outreach norms.
