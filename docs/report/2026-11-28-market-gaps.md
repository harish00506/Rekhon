# Rekhon — what can work, and the gaps in the market

> Date: 2026-11-28 · Method: 10 web searches done in this session, checked against the code in
> `domain/` and `feature/`. Labels: **[S]** sourced, **[D]** derived, **[A]** assumption,
> **[U]** unverified. Most sources are vendor blogs or industry bodies, so each figure is labelled.
> Companions: [seed round](2026-11-28-seed-round-research.md) ·
> [global markets](2026-11-28-global-market-and-launch.md) ·
> [developed markets](2026-11-28-developed-markets-entry.md).

## 1 · The short answer

The broad category ("an expense tracker") is crowded and free. What can work is a set of
**specific jobs that nobody does well**, where Rekhon's rules (offline, shows the work, advice not
orders) are an advantage rather than a cost. Ranked by fit:

| # | Gap | Evidence it is real | Rekhon today | Effort |
|---|-----|---------------------|--------------|--------|
| 1 | **"Am I sliding into debt?"** — credit card + EMI + BNPL in one view, with a payoff plan | Household debt ~45.5% of GDP, unsecured credit now larger than housing loans; RBI deputy governor warned BNPL/cards cut youth savings [S] | `card`, `loan`, `RollingDebtPayoffSimulator` engines exist [D] | Small: a screen over existing engines |
| 2 | **UPI AutoPay / subscription watchdog** — list every mandate, warn before debit, explain how to cancel | RBI asked NPCI to review rising AutoPay complaints; ~20M revocations/month for low balance; uninstalling an app does not cancel its mandate [S] | `recurring` and `stream` engines detect repeats; nothing mandate-specific [D] | Small–medium |
| 3 | **Old vs new tax regime, shown with the working** | Calculators disagree on break-even (₹3.5L vs ₹3.75L deductions) and on rebate wording; a claimed 42% of salaried still save under old regime [S/U] | `tax` engine has `Regime.OLD/NEW` slabs; **no tax screen** in `feature/` [D] | Small: a screen + break-even view |
| 4 | **Irregular income budgeting** (gig, freelance, commission) | 7.7M gig workers (2020-21) → ~23.5M by 2029-30 (NITI Aayog); advice exists, purpose-built apps not found [S] | No irregular-income logic found; `BusinessMode` exists in `usecase` but no screen [D] | Medium |
| 5 | **"Which card should I use here?"** — rewards optimiser for Indian cards | One source says no mainstream Indian app does it in real time (early 2026); small apps (ccreward) claim to [S, conflicting] | `card` engine knows cycles, not rewards [D] | Medium + data upkeep |
| 6 | **Family money, including parents** | Couples/flatmate apps exist (Coupl, Splitkaro, Fincurry); nothing found for managing ageing parents' money [S] | `HouseholdAggregation` exists in `usecase` [D] | Medium; needs sync, which hits P-01 |
| 7 | **Trustworthy AI money answers** | Privacy 36% and accuracy 33% are the top blockers for AI finance advice; 56% want a human able to override [S, US surveys] | P-03 guardrail + provenance is exactly this [D] | Done — it is the positioning |

## 2 · Why these, and not "a better expense tracker"

- **UPI tracking is the known pain, but it is also everyone's battleground.** No app can pull UPI
  history by API; apps rely on SMS, statements or Account Aggregator (AA) [S]. Rekhon's SMS path is
  good, but it is a feature, not a reason to switch.
- **AA is growing fast:** 5.96 crore PFM users, 164% CAGR since FY23; Sahamati became the RBI's
  SRO in June 2026 [S, industry body]. Over time AA makes "auto-import" a commodity that every
  bank app has. **So the moat must be what you do with the data, not getting it.**
- **Indian PFM apps that stayed free ended up selling loans or insurance** (ET Money, neobanks like
  Fi shrinking) [S]. A user who knows that will value an app that has nothing to sell them — if the
  app saves them real money they can see.

That is the thread through gaps 1–5: **each one saves a visible rupee amount** (interest avoided,
a forgotten subscription stopped, tax saved, a lean month survived, reward points earned). A
visible rupee saving is what makes someone pay ₹99–199/month, which the WTP research found is hard
to get in India for "insights" alone (0.7% median freemium conversion) [S, seed report §8].

## 3 · The gaps in detail

### 3.1 Debt clarity (strongest fit)

- **Who:** 25–35 salaried, 2+ cards, a phone on EMI, maybe Simpl/LazyPay. 5.2 crore card holders
  (Mar 2026, TransUnion CIBIL as reported) [S].
- **What incumbents do:** CRED pays bills and gives coins; banks show one card each. Nobody shows
  "total you owe, what it costs per month, and the fastest way out" across lenders [D].
- **What Rekhon does differently:** avalanche vs snowball with the interest figure shown, from
  `RollingDebtPayoffSimulator`; the card engine knows statement and due dates; P-07 means it never
  pushes a consolidation loan.
- **Paid hook [A]:** free total; paid payoff plan and due-date alerts.

### 3.2 AutoPay and subscription watchdog

- **Pain:** money leaves silently; cancelling the service does not always cancel the mandate;
  failed debits for low balance [S].
- **Build:** detect mandate SMS ("AutoPay mandate created/executed") in the `sms` parser; feed the
  `recurring` engine; show "next debit in 3 days, ₹649, from Netflix — how to cancel: open the UPI
  app that created it → AutoPay" [D]. All offline.
- **Proof point for marketing:** "found ₹X a year in forgotten subscriptions" is easy to share.

### 3.3 Tax regime with the working shown

- **Pain:** free calculators give different answers and hide assumptions [S].
- **Rekhon fit:** P-02 is the product here: show slabs, standard deduction, rebate, cess, and the
  break-even deduction for *this* user. Tax numbers live in `ai/` data with versions (rule §6),
  so the Income Tax Act 2025 section renumbering is a data change [D].
- **Caution:** stay as an estimate and explanation; filing or "you must choose X" drifts towards
  regulated advice (see seed report, SEBI note) [A].
- **Timing:** salaried employees choose a regime each year with their employer around
  April [S]; a January–March push fits.

### 3.4 Irregular income

- **Pain:** monthly budgets break when income swings; lenders want 6–12 months of history [S].
- **Build:** budget from a rolling floor of income (e.g. the lowest of the last 6 months) rather
  than the average, a "buffer months" meter on top of the `emergencyfund` engine, and an advance-tax
  reminder [A — design to validate].
- **Why it can work:** the audience is large and growing, and the search found advice articles
  but no app built for it [S]. It also travels: the same job exists for US/UK freelancers.

### 3.5 Card rewards optimiser

- **Opportunity:** a real gap among mainstream apps, but a data-maintenance business — reward
  rules change often and devaluations are frequent [A].
- **Recommendation:** later, as community-maintained data rows in `ai/` (open source helps here),
  not as a launch feature.

### 3.6 Family and parents

- **Gap:** found nothing for "help my parents with their money" — pensions, FDs maturing, medical
  bills, scam alerts [S: absence in search].
- **Conflict:** sharing between phones needs sync, which P-01/P-04 make hard. An offline-friendly
  version: an exported, encrypted monthly summary the user chooses to send [A].
- **Keep for later;** worth user interviews first.

## 4 · What will probably not work

- **Another neobank or card-bill-pay app** — CRED and bank apps own it; needs a licence or a
  partner [S/D].
- **Investment tips / stock picks** — SEBI adviser rules, and it breaks P-07 [S, seed report].
- **Competing on auto-import alone** — AA and bank apps will make it standard [D].
- **Generic "AI chat about your money"** — every incumbent will ship one; Rekhon only wins on the
  *checked* numbers behind it (P-03), so lead with that, not with "AI".

## 5 · Suggested order

1. **Now (weeks):** Debt clarity screen (3.1) + tax regime screen (3.3). Both mostly need UI over
   engines that already exist. Ship the tax screen before January.
2. **Next (1–2 months):** AutoPay watchdog (3.2), which needs SMS patterns for mandates.
3. **Then:** irregular-income mode (3.4), which also helps the US/UK entry plan.
4. **Validate before building:** rewards optimiser (3.5) and family/parents (3.6).

**One message that ties it together [A]:** *"Rekhon finds the money you're losing — interest,
forgotten AutoPays, the wrong tax regime — and shows you the maths. It sells you nothing."*

## 6 · Open items

- No direct user complaints were collected (Reddit/Play reviews didn't surface in search). Run
  10–15 interviews or read 200 Play reviews of Money Manager, Axio, CRED before committing.
- The 42% old-regime figure and the EY 58% shared-tool figure are unverified [U].
- Play's SMS policy (ADR-0013) also limits mandate detection; the fallback is statement import.
- Willingness to pay for each gap is an assumption until tested (a fake-door paywall is cheap).

## Sources

- UPI tracking limits: [pocketclear](https://pocketclear.app/blog/best-expense-tracker-india.html), [Outlook Business on tracker permissions](https://www.outlookbusiness.com/banking/digital-dilemma-is-it-safe-to-use-finance-tracking-apps-for-personal-budgeting), [Business Today on UPI complaints](https://www.businesstoday.in/amp/personal-finance/news/story/no-systemic-failures-in-upi-phi-commerces-rajesh-londhe-on-rising-challenges-in-real-time-payments-509272-2026-01-03)
- Account Aggregator: [Sahamati Credit Reimagined H1 FY26](https://sahamati.org.in/wp-content/uploads/2026/01/Credit-Reimagined-H1-FY26-Abridged-1.pdf), [Outlook Business interview](https://www.outlookbusiness.com/interviews/targeted-incentives-could-bolster-account-aggregator-to-upi-levels-sahamati-ceo-2), [CGAP](https://www.cgap.org/blog/personal-financial-management-tools-can-boost-financial-health-in-india)
- Debt: [Outlook Business on Gen Z borrowing](https://www.outlookbusiness.com/industry/credit-cards-bnpl-unsecured-loans-how-gen-z-is-rewriting-indias-borrowing-habit), [The Print — RBI deputy governor](https://theprint.in/economy/buy-now-pay-later-schemes-credit-card-spending-reduce-savings-of-youth-deputy-governor-rbi/2406469), [The Secretariat](https://thesecretariat.in/article/india-s-borrowing-boom-is-now-a-policy-worry), [Ideas for India](https://www.ideasforindia.in/topics/money-finance/the-debt-trap-how-unsecured-credit-is-silently-reshaping-young-indias-financial-future)
- AutoPay: [Angel One — RBI asks NPCI to review](https://www.angelone.in/news/market-updates/rbi-asks-npci-to-review-rise-in-upi-autopay-debit-complaints-report), [Business Standard — 20M revocations](https://www.business-standard.com/amp/finance/news/upi-autopay-revocations-hit-20-mn-monthly-over-low-customer-balances-125090700500_1.html), [Razorpay](https://razorpay.com/blog/is-autopay-safe-upi-security-guide/)
- Tax: [ClearTax slabs](https://cleartax.in/guide/taxes/), [Zoho guide](https://www.zoho.com/in/payroll/academy/taxes-and-compliance/guide-income-tax-india-2026.html), [factoHR](https://factohr.com/old-vs-new-tax-regime/)
- Gig income: [Outlook India](https://www.outlookindia.com/national/managing-income-volatility-financial-planning-for-gig-and-freelance-workers), [Angel One](https://www.angelone.in/news/personal-finance/gig-economy-financial-planning-for-freelancers-and-independent-contractors-in-fy-26)
- Rewards: [Cardtrail](https://www.cardtrail.in/rewards/credit-card-spend-analysis-india/), [ccreward](https://www.producthunt.com/posts/ccreward-app)
- Family: [Coupl (YC)](https://www.ycombinator.com/companies/coupl), [Billcut](https://www.billcut.com/blogs/the-future-of-family-finance-apps-in-india)
- AI trust: [Credit One Bank survey](https://www.creditonebank.com/articles/51-of-us-consumers-expect-ai-to-replace-financial-advisors), [PensionBee 2026](https://www.pensionbee.com/us/research-and-insights/2026-ai-and-your-money-report), [Oliver Wyman](https://www.oliverwyman.com/our-expertise/insights/2026/jan/how-consumers-use-ai-to-achieve-financial-goals.html)
- PFM monetisation: [Inc42 on Fi](https://inc42.com/?p=522680), [Inc42 on ETMONEY](https://inc42.com/startups/etmoney-hunts-for-revenue-with-insurance-loans)
