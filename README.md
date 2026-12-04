# Rekhon

**A full-time CFO for your money, that runs entirely on your phone.**

An offline-first, open-source **personal finance app for Android**, built for Indian
money — no account, no server, and every figure traceable to the rule that produced
it. **[What the app does →](https://www.harishg.com/rekhon)**

Most finance apps tell you a number. Rekhon tells you the number *and the working
behind it* — which rule fired, what it measured, and what it measured against. A
figure you cannot check is a verdict, and this app does not issue verdicts.

*Rekha* (रेखा) is the ruled line of a ledger. The name is that line, and the
reckoning drawn under it.

---

## What it does

**Sees your whole balance sheet.** Eleven account types — bank, cash, credit
card, loan, investment, gold, crypto, property, vehicle, money owed to you and
money you owe. Net worth is assets minus liabilities, snapshotted daily.

**Records money in three taps.** Amount, category, save. Transfers are one
logical record rather than two transactions that can drift apart. Split a bill
across any number of categories. Date something in the future and it posts
itself when the day comes.

**Reads receipts and bank alerts, on the device.** ML Kit reads the total, the
date and the merchant off a photo. With your explicit permission — off by
default, revocable at any time — it reads bank transaction SMS and proposes
entries for you to confirm. Neither ever leaves the phone.

**Learns what your spending is.** Merchants map to categories automatically, and
every rupee is classified as a need, a want, an investment, an asset or a
liability, so "where did it go" has an answer beyond a pie chart.

**Budgets that tell you the truth mid-month.** Not just spent-versus-planned, but
pace — what even spending would have been by today — and a projection of where
the month actually lands. Alerts at 80% and 100%, once each, because an app that
notifies you about every coffee is one you learn to mute.

**Wealth, properly.** A credit card's real billing cycle, utilisation and due
date. A loan's EMI split into principal and interest, amortised to the rupee.
Investment holdings with dated lots and a money-weighted return (XIRR) — because
a SIP's cost-to-value ratio understates its return by roughly half. Portfolio
allocation by asset class, with concentration flagged against a published
rulebook.

**A home-screen widget** with Safe-to-Spend and net worth, and a privacy blur
that masks every amount on every screen — including the widget — with one tap.

**Your data is yours.** Export the whole thing to a JSON archive and import it
back. No account, no sign-up, no server.

---

## The rules it will not break

These are binding on the code, not aspirations.

| | |
|---|---|
| **Privacy first** | Nothing about your money leaves the device without explicit, per-feature, revocable consent. Default is fully offline. |
| **Offline first** | Every core feature works in airplane mode. There is no server to be down. |
| **Numbers from math, words from AI** | Deterministic engines compute every figure. A language model may only put them into sentences — it never produces a number. |
| **Show the work** | Every recommendation shows its inputs, the rule that fired, and a plain-language reason. |
| **Advice, never orders** | It recommends and simulates. It never moves money. |
| **Exact money** | Rupees are integer paise end to end. No floating point ever touches an amount — the build fails if it does. |

The database is encrypted with SQLCipher under a key held in the Android
Keystore. Financial thresholds are versioned data rows in [`ai/rules/`](ai/rules/),
not numbers buried in code, and every insight cites the rule id and version that
produced it — so an answer given six months ago stays reproducible.

---

## Built for India

Amounts in lakh and crore with Indian digit grouping (₹1,23,456.78). SIPs, EPF,
PPF, NPS, ELSS, sovereign gold bonds. UPI and Indian bank SMS formats. Gold and
crypto as first-class asset classes with their own concentration caps.

---

## Status

Under active development, at **v0.13.9**. Epics 0–13 are built and verified:
foundations, the core platform, onboarding and security, transactions and capture,
categorisation and budgets, dashboard and export, wealth through loans and
investments, goals and the emergency fund, backup and restore, the AI core engines
(including the cash-flow forecast), the advisor and chat, privacy and security
hardening, release quality, and expansion.

[`CHANGELOG.md`](CHANGELOG.md) is the authority on what shipped when, and every
entry cites its requirement IDs. Three items are open rather than done:

- **Account Aggregator** is designed, and one reserved source value shipped ahead
  of it, but the integration itself is not built
  ([ADR-0074](docs/adr/0074-aa-is-designed-and-the-reserved-source-value-had-to-ship-now.md)).
- **iOS through Kotlin Multiplatform** is blocked, not scheduled. "Android-free"
  turned out not to mean "KMP-portable", and the blocker is `Money` — the exact-paise
  type is the part that does not port
  ([ADR-0075](docs/adr/0075-android-free-is-not-kmp-portable-and-money-is-the-blocker.md)).
- **Orphaned receipt blobs** — a finding opened while closing an earlier one
  ([ADR-0078](docs/adr/0078-import-batches-exists-and-the-wipe-is-checked-not-trusted.md)).

See [`docs/screens/SCREENS.md`](docs/screens/SCREENS.md) to see every screen in the app —
115 committed renders the build keeps honest — [`docs/issues/`](docs/issues/) for the backlog,
[`DECISIONS.md`](DECISIONS.md) for why things are the way they are, and [`FLOW.md`](FLOW.md)
for how execution actually travels through the app.

For the whole project in one place, read
[`docs/project-blueprint/`](docs/project-blueprint/00-master-blueprint.md): twelve linked
documents that carry every requirement with **what was actually built against it**, the
schema read off the code, 55 use cases with their failure paths, and a traceability matrix
that names its gaps rather than omitting them. The
[ten-minute summary](docs/blueprint-summary.md) is the short way in, and the
[architecture and gap report](docs/architecture-and-gap-report.md) is the unflattering
companion — where the code differs from the SRS, and from this project's own rules.

---

## Licence

**Dual-licensed** — see [LICENSE](LICENSE).

- **[AGPL-3.0](licenses/AGPL-3.0.txt), with a linking exception** — free for
  everyone, including commercial use. If you distribute a modified version, or
  run one as a network service, you publish your changes under the same licence.
  Improvements come back.
- **[Commercial licence](COMMERCIAL-LICENSE.md)** — for building on Rekhon
  without opening your own source. Ask, and we will talk.

Most people want the first one and need no permission to take it.

The source is public because Rekhon's central claim — *nothing about your money
leaves your device* — is one you cannot verify from a store listing. Publishing
the code is what makes it checkable rather than marketed.

**The linking exception** permits linking against Google ML Kit and Play services,
which are proprietary and cannot be AGPL. Without it, shipping an APK containing
both would be an unresolvable conflict rather than a choice. It is deliberately
narrow, and the coupling it covers is one class behind one interface — a fully
free build with an open-source recogniser is a contained change.

Third-party attribution is in [NOTICE](NOTICE). See
[CONTRIBUTING.md](CONTRIBUTING.md) before opening a pull request: dual licensing
only works while the copyright holder can grant both licences, so contributors
grant a relicensing right while keeping their own copyright.

## Terms

Using the app is covered by [TERMS.md](TERMS.md).

**Rekhon is not registered with SEBI or any financial regulator, and nothing it
produces is investment, tax or legal advice.** Every figure comes from data you
entered; it never moves money; and your data lives only on your device, which
means backing it up is your responsibility.
