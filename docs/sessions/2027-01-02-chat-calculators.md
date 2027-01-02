# 2027-01-02 — Calculators in the chat

## Decisions this session

- **Six calculators open inside a chat answer** ([ADR-0099](../adr/0099-six-calculators-in-the-chat.md)). A new pure
  engine works them out; the chat only names the calculator and reads the numbers from the question.
- **Missing numbers are filled in and admitted.** Asking for each one first would turn a quick question into an
  interview. The starting values are data and the answer says the app chose them.
- **The EMI is the loan engine's schedule.** A second formula would one day differ by a paisa from the accounts screen.
- **The template always words a calculation**, for the reason ADR-0094 gave for the emergency fund.
- **GOALS, VEHICLE, SUBSCRIPTIONS and PAYDAY yield to CALCULATE**, so "a car loan for 5 lakh" is not answered with a
  service date. Keywords are phrases ("emi for", "if i borrow"), because matching is by substring.
- **Asking puts the keyboard away, and a cleared amount keeps the answer's space.** Both were found on the emulator:
  the keyboard covered the calculator, and the field jumped when its text was deleted.

## Checked on the emulator

Airplane mode, a profile with no data: the bond, loan and SIP questions, a moved slider, an empty and a new amount,
and another calculator. No crash.

## Flow changed this session

```
"10 lakh loan at 9% for 5 years" → ChatEngine.plan() → CalculatorQuestion.arguments()
→ ToolCall(calculate, {kind, amount_minor, rate_bps, months, market_rate_bps})
├─ ChatToolExecutor → ChatCalculator.result() → CalculatorEngine.open() → compute() → figures → CalculatorWords
└─ ChatCardRepository.cardsFor() → ChatCalculator.card() → ChatCard.Calculator
     MoveCard(Calculation.*) → card.moved() → ChatCardRepository.answered() → CalculatorEngine.compute()
```

## Code changed this session

| Path | What it does now |
|------|------------------|
| `domain/engines/calculator/` | AI-CALC: the six calculations, their rules and tests |
| `ai/knowledge/calculators-kb.json` | compounding, limits, slider stops, starting values |
| `core/model/…/CalculatorKind.kt`, `RateFormatter.kt` | the shared kinds; a rate as text |
| `domain/engines/chat/…/CalculatorQuestion.kt`, `CalculatorRoute.kt` | read the numbers and the kind from a question |
| `ai/skills/tool-registry.json` v1.5, `ToolRegistry.kt` | the `calculate` tool, the CALCULATE intent, the calculators' words |
| `ai/chat/llm-routing.json` v1.3, `LlmRouting.kt` | CALCULATE is worded by the template only |
| `ml/llm/…/CalculatorWords.kt` and strings | one sentence per kind, in four languages |
| `data/repository/…/ChatCalculator.kt`, `ChatCard.kt`, `ChatCardChange.kt` | the tool result, the card and its changes |
| `feature/chat/…/ChatCalculatorCard.kt`, `CalculatorLabels.kt` and strings | the card |
| `data/repository/…/ChatCardFactory.kt`, `build.gradle.kts` | the card factory in a file of its own, with its S107 exception (ADR-0081) |
| `feature/chat/…/ChatScreen.kt` | asking puts the keyboard away |
| `app/…/di/AdviceRepositoryModule.kt` | binds the engine |
