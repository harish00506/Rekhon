<!--
  Why:  CLAUDE.md §5 — three registry tools had no executor, and a key check adds a network call (P-01).
  What: ADR-0089 — chat runs the Purchase Advisor, budgets and debt; replies name their author; a key
        is checked when saved.
  Result: a reader can see why a verdict is never worded by a model, and what the check sends.
  Changelog: 2026-12-22 — Created.
-->

# ADR-0089 — Chat answers affordability, budget and debt, and says who worded it

**Status:** Accepted · **Date:** 2026-12-22 · **Extends:** [ADR-0053](0053-chat-plans-tools-and-the-model-only-gets-words.md), [ADR-0088](0088-sarvam-words-the-complex-answers-and-the-template-keeps-the-simple-ones.md) · **SRS:** §19 (§19.2, §19.4), §13, §7.1 (AI-ARC-004) · **Rules:** P-01, P-02, P-03, P-04, CHT-001, CHT-005, MNY-001 · **Rule rows:** CHT-ROUTE registry v1.2, RULE-CHT-ROUTE v1.1

## Context

The owner could not tell whether the AI was in use. Testing on the emulator found why:

- `purchase_check`, `get_budget_status` and `simulate` were in the registry but had no executor
  branch, so "can I afford…" always ended in "not enough recorded".
- A reply did not say who worded it, and a cloud failure falls back silently.
- A wrong key was stored and shown as saved. The switch could be on with no key at all.

## Decision

1. **The three tools run.** Affordability is AI-PA's own card, stored in the advisor's history like
   any other. Budget sums the categories that have a budget. Debt states what is owed and what paying
   only the minimums costs; it does not choose between prepaying and investing, because the question
   does not hold the inputs for that.
2. **The engine reads the price, in integer paise** (`PurchaseQuestion`). With no price the reply asks
   for one (`NEEDS_PRICE`); it never guesses. Payment is assumed to be cash and the sentence says so.
3. **A verdict is never worded by a model.** RULE-CHT-ROUTE gains `template_only_intents: ["AFFORD"]`.
   AI-GRD checks figures, not meaning. In a live check on 2026-12-22 (16 replies, four languages,
   made-up figures) Sarvam was told the verdict and to open with it, and it did; but five
   replies called money that was *left over* a shortfall. Three did it with an invented figure, which
   the guardrail blocks; two did it with only correct figures, which it cannot.
   Budget and debt stay on the model route: 72 of 72 live replies kept their meaning (read by the AI
   assistant that made this change, not by native speakers).
4. **AFFORD is exclusive.** "Can I afford a car?" also matches VEHICLE, and with no vehicle recorded
   that second tool failed the whole answer.
5. **Each answer names its author** — Sarvam, the AI on this phone, or this phone — from the
   `modelId` already stored with it (P-02). An unknown id is never claimed to be on the phone.
6. **Saving a key checks it.** One fixed message ("Reply with OK.", 5 tokens) with nothing of the
   user's in it, counted as a `CLOUD_LLM_CALL`. A refused key (401/403) is not stored. No credit (402)
   or no answer is stored and said, so saving still works offline. The card says the message is sent
   before the button is pressed.
7. **Settings warns** when the Sarvam switch is on and no key is saved.

8. **A spending answer needs only its total.** The sentence demanded the count ADR-0053 left out, so it
   never spoke. "How much can I spend" now routes to BALANCE (safe to spend), not to past spending.

## Consequences

- Affordability is answered offline and identically with Sarvam on or off, in all four languages.
- A budget or debt answer has two or more figures, so with Sarvam on those figures are sent to it,
  under the existing consent and as its text already says.
- `ChatToolExecutor` moved to its own file with `ChatToolsFactory`; `RepositoryFactory` was at
  detekt's size limit.

## Alternatives rejected

- **Let the model word the verdict and check it opens with the right words:** built first, then
  removed. The opening was right and the rest of the sentence still contradicted the figures.
- **Check for "short"/"left" words in four languages:** a word list that decides money meaning is
  brittle, and the template is already exact.
- **Refuse to save a key while offline:** breaks P-04 for a check that can wait for the first use.
