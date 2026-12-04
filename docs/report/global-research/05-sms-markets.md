# Rekhon: SMS transaction-alert markets (research as of 2026-11-28)

Scope: does money movement generate SMS in each market, and where Rekhon's on-device SMS reader has a base to read.
Conventions: every claim cites a URL and a date. `[U]` = unverified or not found. Android shares are StatCounter mobile-OS pages, chart label October 2026, fetched 2026-11-28. Where a page was only seen in a search snippet, that is stated.

## 1. NRI bridge (India to abroad; Gulf)

| Bank | Alerts to international number? | Charge | Source / date |
|---|---|---|---|
| SBI | Alerts go to the number registered at the home branch, not the internet-banking number. Country must be selected correctly. NRIs change the number by post to the branch, not online. | Alert fee Rs 15 + GST if average quarterly balance is Rs 25,000 or less; nil otherwise. Telecom charges for a foreign number are not stated by SBI `[U]`. | SBI NRI service charges PDF (sbi.co.in/webfiles/uploads/nri/NRI_SERVICE CHARGES.pdf, undated; PDF body unreadable in fetch, figure taken from search snippet). SBI SMS alert FAQ (onlinesbi.sbi/sbijava/retail_sms_alert_faq_0.html, undated). |
| HDFC | Alerts go to the bank-record mobile number or email. Customer must notify the bank in writing of a change. Roaming needed for SMS banking abroad. | Secondary source (cleartax.in) says SMS 20 paise + GST per SMS. Not checked against the bank's own schedule `[U]`. | hdfc.bank.in/nri-banking/ways-to-bank/instaalerts-sms-email (undated); hdfc.bank.in/ways-to-bank/smsbanking (undated) |
| ICICI | Yes. NRIs can update the number for SMS alerts. Changed-number FAQ: reactivate iMobile after verifying. | Bank levies no SMS alert charge for NRIs; the FAQ says check the telecom operator for charges. Domestic chargeable-alert fee (Rs 15/quarter + 18% GST, from 1 July 2017) may not apply to NRI accounts `[U]`. | icicibank.com NRI mobile banking FAQ (redirects to icici.bank.in; fetched 2026-11-28, FAQ text is partly truncated). Search snippet of icicibank.com SMS FAQ (undated). |
| Axis | `[U]` not checked | `[U]` | - |
| Kotak | `[U]` not checked | `[U]` | - |

Gulf:

| Bank | Transaction SMS by default? | Evidence | Source / date |
|---|---|---|---|
| Saudi banks (all, incl. Al Rajhi, SNB) | Yes, by regulation. SAMA's "Instant SMS Notification Service" rule (No. 321000009006, dated 23/3/2011) requires an automated SMS for every transaction on personal accounts and credit cards (debits and credits). Activated automatically. Customer may cancel in writing. The rule says the service is free. | Fetched SAMA rulebook page (fetched 2026-11-28). | rulebook.sama.gov.sa/en/node/7029 (rule dated 2011) |
| Al Rajhi | Yes, per the rule above. Bank IR page says customers get free SMS for every account transaction. | Al Rajhi IR page, undated (search snippet). Fee schedule effective 20 Feb 2026 lists no SMS alert line in the excerpt; full schedule not read `[U]`. | alrajhibank.com.sa/ir25/customer_engagement_and_responsible_banking/customer_satisfaction.html (undated); alrajhibank.com.sa/en/personal/accounts/products-and-services-fees (effective 2026-02-20, partial) |
| SNB | Presumed by SAMA rule; bank-level setting not found `[U]` | No SNB page surfaced in search. | - |
| Emirates NBD | Card transaction SMS are described as free and sent to the registered number. Whether purchase alerts are on by default, and the threshold, were not confirmed `[U]`. Online card approval is moving to in-app push (ENBD X), with SMS OTP fallback during transition. One source says debit/credit alerts may move too; no date confirmed. | ENBD card-abroad page (fetched 2026-11-28, truncated, no alert text found); ENBD help pages and Gulf News/Khaleej Times coverage, Oct 2025 to 2026 (search snippets). | emiratesnbd.com/en/help-and-support/using-your-debit-and-credit-card-abroad; gulfnews.com (Push-based authentication rollout, Nov 2025) |
| ADCB | `[U]`. Alerts page lists alert types; per-purchase default not confirmed. | adcb.com SMS alerts page (undated, snippet) | adcb.com/en/ways-to-bank/sms-banking (undated) |

Read: NRI alerts reach the Indian number on file. An NRI with a foreign number is served at the bank's discretion, and the foreign-number fee sits with the telecom. Gulf card and account alerts are free and near-universal, but the UAE is moving approvals to app push.

## 2. SMS and USSD money ecosystems

| Country | Transaction SMS prevalence | Evidence (URL, date) | Android share (StatCounter, Oct 2026) | SMS-based competitors | Notes |
|---|---|---|---|---|---|
| Kenya | **High** | Standard M-PESA confirmation SMS after Till, send and app/USSD payments, including balance (safaricom.co.ke/main-mpesa/m-pesa-services/transactions, undated). New second "Jumbe" SMS for some merchant payments (tech-ish.com, 2026-10-06; techweez.com, 2026-10-06). Safaricom masked sender details in send-money SMS (thekenyatimes.com, 2026). | 94.91% | M-Ledger (Safaricom, Android-only per FAQ); Thamani; PesaTrack; Ledger (open source, GitHub); FlowWise (vendor claims `[U]`); pesaDroid (older); Zebumob (older) | M-PESA users: ~39.9M one-month actives (lms.nse.co.ke, FY2026 report summary, 2026-05) vs ~41.0M (thekenyatimes.com, 2026-06-16). Conflict. M-PESA ~40M users on 19th birthday (the-star.co.ke, 2026-03-06). Safaricom share of Kenya mobile money: `[U]`. Sender masking and Jumbe may reduce parseable data. |
| Tanzania | `[U]` (SMS prevalence not verified; mobile money is USSD-led) | Active subscriptions 76.5M Dec 2025 (regulator, via EACO 2025 report, ucc.co.ug, 2026-07); ~87.05M June 2026 (one report). M-Pesa share 40.6% (one source) vs 41.2% Dec 2025 (another). | `[U]` | `[U]` | Market figures disagree by source. Not ranked. |
| Uganda | `[U]` | Registered 62.12M and active 39.1M (Bank of Uganda, Sept 2026, via monitor.co.ug); UCC Q1 2026 registered 58.7M (nilepost.co.ug). MTN MoMo 69.5M MAU (group, 2025). | `[U]` | `[U]` | Not ranked. |
| Ghana (MoMo) | `[U]` (SMS confirmations not verified) | BoG: 85.8M registered, 26.4M active (90-day definition), Aug 2026 (citinewsroom.com, 2026-03 and later; graphic.com.gh). 1.046bn transactions Aug 2026. | Not fetched `[U]` | `[U]` | Large, active mobile money base. SMS parsing fit untested. |
| Nigeria | **High** (bank debit/credit SMS are common and charged) | CBN: SMS alerts chargeable at cost recovery; email must be free (legit.ng, 2026-05; allafrica.com, 2026-05-05). Review of excessive alerts (nairametrics.com, 2026-05-20). Older guide: N4 cap; bank notice raised to N6 from 1 May 2025 (`[U]` whether replaced). Customers disabling SMS over charges (dailytrust.com, 2025-07). | 86.58% | `[U]` none found | Alert fee pain is a motive for disabling SMS. Parsing bank SMS on-device avoids the fee. Verify CBN 2026 guide directly. |
| Pakistan | **High** (bank SMS), wallets mixed | SBP free-alert rule for digital transactions, effective Jan 2019 (propakistani.pk, 2019-03-06). SBP acknowledges non-compliance (dawn.com/news/1670058, Jan 2022). Bank SMS alert revenue Rs 18.7bn in 2025; about 7% of accounts pay (inp.net.pk, Apr 2026). SBP ordered JazzCash/Easypaisa to stop charging for alerts (propakistani.pk, 2018-11-30). Telcos say banks set the fee (profit.pakistantoday.com.pk, 2026-04-03). | 91.57% | `[U]` none found for SMS trackers | Email and in-app confirmations required (SBP PSPOD circular 01/2022, sbp.org.pk). |
| Bangladesh | **Med** (bank SMS charged annually; bKash/Nagad SMS not verified) | Bangladesh Bank, Mar 2026: banks must send instant SMS for transactions of any amount (search snippet, thefinancialexpress/bdnews24, 2026-03). Bank annual SMS fees Tk 200 (Southeast, schedule 01.07.2025), Tk 300 (Prime MSME, Jul-Dec 2026), Tk 250+VAT (BRAC SME, 2025). bKash ~42M to 47M active; Nagad ~28M to 30M+ (Daily Star; Bonik Barta; Dhaka Tribune; BSS June 2026). TBS: 37.6% of accounts active. | 92.72% | `[U]` none found | Bank fee schedules vary and may be old. Wallet SMS fees not verified. |
| Vietnam | **High** (bank "biến động số dư" balance-change SMS, charged) | Techcombank stopped SMS for balance changes under VND 200,000 on business accounts from 11 Apr 2026 (techcombank.com notice). Vietbank: fixed VND 50,000/month per account for Aug and Sept 2026, VAT excluded (vnba.org.vn, 2026). Vietcombank charges per message; Agribank per message (24hmoney.vn, undated; articles dated 2024 in places). App-based alerts are near-free (thitruongtaichinhtiente.vn). No 2026 SBV circular on SMS fees found `[U]`. | `[U]` (see note) | Money Lover: bank linking via paid "Linked Wallet", covers Vietnam, Thailand, Indonesia, Malaysia (note.moneylover.me; Vietcetera, 2018). SMS parsing not confirmed `[U]`. | Mobile-only StatCounter pages from search snippet: Android ~60.4% to 60.7% (June-July 2026). Official fetch failed (JavaScript chart). Verify before use. |
| Indonesia | **Low-Med** (bank SMS shrinking; app push dominant) | BCA ends SMS Notifikasi for customers with no delivery in 12 months, from 5 Jan 2026 (bca.co.id notice, 2025-11-19; medcom.id). BCA info-via-SMS fee raised Aug 2023 (bisnis.com, 2023-06-13). Mandiri: app notifications free; SMS charged per carrier (bankmandiri.co.id, undated). Carrier SMS charges up to Rp 1,110 per message (BCA page, updated 2025-10-13). | 78.68% | `[U]` none found | Indonesia's Android base is large, but SMS alerts are not the channel. |
| Philippines | **Low-Med** (SMS is being replaced) | GCash: confirmations may come by SMS, App Inbox, or push (help.gcash.com, undated). GCash in-app OTP rollout, with reports of BSP directive to phase out SMS OTP by 30 June 2026 (gmanetwork.com, 2026; date conflicts across outlets `[U]`). GCash/Maya user counts `[U]` not searched. | 86.28% | `[U]` none found | Scam-driven shift away from SMS OTP. Maya SMS practice not verified. |
| Sri Lanka | **Med** (annual or per-volume SMS fees) | Seylan: card alerts free; account debit/credit alert LKR 250/yr (seylan.lk, undated). HSBC LK: LKR 600/yr, non-Premier (effective 1 June 2025). People's Bank: Rs 10/month for up to 20 SMS (peoplesbank.lk, 2024). SC/SBI tariffs: SMS alerts free (undated). CBSL PSD Circular 01/2026 (cbsl.gov.lk, 2026) not read `[U]`. | `[U]` (not fetched) | `[U]` | Tariffs dated 2023 to 2025. |
| Nepal | **Med** (annual fees; some free) | HBL: Rs 100/yr savings, Rs 200/yr current (himalayanbank.com, undated). ADBL: free (adbl.gov.np, undated). NRB directive: banks must notify before charging SMS fees (nrb.org.np, Jan 2021). | `[U]` (not fetched) | `[U]` | No 2026 tariff found. |

## 3. Latin America

| Country | Transaction SMS prevalence | Evidence | Android share (StatCounter, Oct 2026) | SMS competitors | Notes |
|---|---|---|---|---|---|
| Brazil | **Low** for transaction alerts (app and push dominate) `[U]` for SMS share | Pix is >50% of transactions (monitormercantil.com.br, 2025-2026); apps hold 78% of financial transactions (diariodepernambuco.com.br, 2026-07). BCB preparing an in-app alert for suspicious Pix (folhape.com.br, date not shown). Banks call, not SMS, for suspicious-transaction checks (monitormercantil.com.br). No Pix SMS-vs-push survey found `[U]`. | 73.76% | `[U]` none found | Pix push and app-first. SMS-reading is a weak fit. |
| Mexico | **Low-Med** `[U]` for transaction-alert SMS | SMS is mostly a fraud vector: ABM and CONDUSEF warn about fake bank SMS and malware (publimetro.com.mx, 2026-09-10; nmas.com.mx, 2026). CONDUSEF says to turn on transaction alerts in the official app (expansion.mx, 2026-09-16). CONDUSEF figure of ~20% fraud rise is secondary-reported `[U]`. | 74.10% | `[U]` none found | Warnings tell users not to install apps from SMS links; a reader app should expect this. |
| Colombia | **Med** `[U]` (SMS and push both in use) | Bancolombia may send transaction-confirmation alerts from short code 891 333 (July 2026, per search snippet). Accounter says alerts are free and unlimited in most banks (undated). Nequi and Daviplata phishing via SMS (2025-2026). | `[U]` (not fetched) | `[U]` | Bancolombia outage Feb 2026 generated alert-related reports (noticiasrcn.com). |

## 4. Android share by country (StatCounter, mobile-OS, chart label October 2026, fetched 2026-11-28)

| Country | Android | iOS | Source |
|---|---|---|---|
| Kenya | 94.91% | 4.74% | gs.statcounter.com/os-market-share/mobile/kenya |
| Nigeria | 86.58% | 13.31% | gs.statcounter.com/os-market-share/mobile/nigeria |
| Pakistan | 91.57% | 8.38% | gs.statcounter.com/os-market-share/mobile/pakistan |
| Bangladesh | 92.72% | 7.22% | gs.statcounter.com/os-market-share/mobile/bangladesh |
| Indonesia | 78.68% | 21.28% | gs.statcounter.com/os-market-share/mobile/indonesia |
| Vietnam | `[U]` ~60.4-60.7% (search snippet, June-July 2026 mobile page) | `[U]` ~39.3-39.6% | Fetch returned no chart (JavaScript). Snippet from gs.statcounter.com/os-market-share/mobile/viet-nam/all. |
| Philippines | 86.28% | 13.71% | gs.statcounter.com/os-market-share/mobile/philippines |
| Brazil | 73.76% | 26.23% | gs.statcounter.com/os-market-share/mobile/brazil |
| Mexico | 74.10% | 25.89% | gs.statcounter.com/os-market-share/mobile/mexico |
| UAE | 80.69% | 19.29% | gs.statcounter.com/os-market-share/mobile/united-arab-emirates |
| Saudi Arabia | 57.96% | 42.03% | gs.statcounter.com/os-market-share/mobile/saudi-arabia |
| US | 48.02% | 51.96% | gs.statcounter.com/os-market-share/mobile/united-states-of-america |
| UK | 49.85% | 50.14% | gs.statcounter.com/os-market-share/mobile/united-kingdom |
| Germany | 72.29% | 27.70% | gs.statcounter.com/os-market-share/mobile/germany |
| Canada | 35.26% | 64.74% | gs.statcounter.com/os-market-share/mobile/canada |

Caveat: StatCounter pages for the same country show different months and category mixes (mobile vs mobile-tablet vs desktop-mobile). The desktop-mixed pages are not comparable. All figures above are mobile-only, Oct 2026.

## 5. Existing SMS-reading finance apps (demand and competition)

- **Kenya:** M-Ledger (Safaricom, Android-only; gsma.com and safaricom.co.ke FAQ, undated). Thamani (reads M-Pesa, Airtel Money and bank SMS on-device; developer page, undated). PesaTrack (reads M-PESA and bank SMS, local storage; privacy policy at j-mumo.github.io). Ledger (open source, reads M-Pesa SMS, CSV export; github.com/MarkNjunge/Ledger). FlowWise (vendor claims, `[U]`). Demand evidence: multiple independent apps; Safaricom itself built one.
- **Vietnam:** Money Lover (bank linking via paid Linked Wallet, not SMS; vietcetera.com, 2018; note.moneylover.me, undated). Competition is bank-linking, not SMS.
- **Indonesia:** Not found in this search `[U]`.
- **Sri Lanka:** Evinta (Android, SMS-based, lists Peoples Bank and Sampath Bank; play.google.com, undated). Shows the SMS-reader model already used locally.
- **Global SMS-reader apps (non-country-specific):** Spender, Pockito, Trakio, Fiyex, iLekka, Monetal (app store and Product Hunt listings, undated). Fiyex and Trakio pitch on-device parsing; this is also Rekhon's positioning, so the pitch is not unique.

## 6. Best SMS-native markets (ranking)

1. **Kenya.** Highest SMS density (M-PESA confirmation SMS on every money movement), large base (~40M M-PESA users), Android at 94.9%, and existing SMS-tracker apps including Safaricom's own. Risk: Safaricom's sender masking and new Jumbe SMS may change what can be parsed.
2. **Nigeria.** Bank debit and credit SMS are common and charged. Users disable SMS over cost, which is a demand signal for a free on-device reader. Android 86.6%. Risk: CBN rules are changing (2026 review).
3. **Pakistan.** Bank SMS is near-universal and regulated free (SBP), although compliance is weak. Android 91.6%. No SMS-tracker competitor found `[U]`, which suggests room.
4. **Bangladesh.** Bank SMS is standard and instant SMS was ordered in March 2026. bKash/Nagad SMS not verified `[U]`. Android 92.7%.
5. **Vietnam.** Bank balance-change SMS is high and fee-bearing, and the trend is away from SMS toward apps. Android share needs verification `[U]` (~60% from snippet). Money Lover uses bank linking.

Not ranked for lack of SMS evidence: Ghana, Tanzania, Uganda (mobile money is large, SMS usage not verified `[U]`). Brazil, Mexico, Indonesia, Philippines are weaker for SMS (app push or in-app OTP). Gulf: alerts are free and default, but the UAE is moving to push.

## Gaps and next steps

- Official Safaricom FY2026 report to settle the M-PESA active-user figure (conflict 39.9M vs 41.0M).
- Verify CBN 2026 Guide to Charges text (current alert fee).
- Read the SBI and ICICI NRI schedules of charges directly (PDF unreadable here; ICICI FAQ truncated).
- Check Emirates NBD and ADCB default purchase-alert setting; find an SNB page.
- Confirm Vietnam Android share on StatCounter in a JavaScript-enabled browser.
- Verify bKash/Nagad SMS practice and any Bangladesh Bank MFS rule.
- Check Google Play SMS-permission policy before any launch in SMS-heavy markets `[U]`; not researched.
