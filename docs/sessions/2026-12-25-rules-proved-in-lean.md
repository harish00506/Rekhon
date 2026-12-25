# 2026-12-25 — Balance, split and lock rules proved in Lean

## 1. Decisions this session

- **30 theorems in `proofs/Cfo.lean`**, Lean 4.37.1, no libraries. Run `lean proofs/Cfo.lean`.
- **What they prove is a hand copy of the rules**, with the Kotlin or SQL source named beside each one.
  Lean does not read the Kotlin: change both together. Nothing in CI runs it.
- **"Nothing recorded yet" counts rows, not their total.** With ₹500 in yesterday and ₹500 out today,
  typing ₹12,000 showed ₹11,500. Found by the proof; no test had it.
- **No figure is read from `current_balance_minor`.** Card use, card alerts and the order of operations
  did, so they missed whatever happened since the last nightly job. They now use `held()`.

**Assumed, not proved:** a stored balance day is not after today. `statedOn` guarantees it on creation,
but a phone clock set ahead and later put back would break it. Also not proved: screens, database engine,
Android, migrations, and the forecast, tax, loan and health-score engines.

## 2. Flow changed this session

```
card status, card alerts, debts to rank → AccountWithBalance.held()   (was the cached column)
edit balance → TransactionDao.hasMovedSinceStated → in place | adjustment
```

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `proofs/Cfo.lean` (new) | The proofs |
| `data/repository/…/StatedBalance.kt` | `held()`; the row check when a balance is edited |
| `core/database/…/Daos.kt` | `hasMovedSinceStated` |
| `data/repository/…/CreditCardRepository.kt`, `OrderOfOperationsRepository.kt` | Read `held()` |
| `app/build.gradle.kts` | `OpenRequestedScreenTest` runs on debug only, like the other Compose tests |
