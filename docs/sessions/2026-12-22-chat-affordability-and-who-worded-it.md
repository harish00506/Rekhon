# 2026-12-22 — Chat answers affordability, budget and debt, and says who worded it (ADR-0089)

## 1. Decisions this session

- **The owner approved four fixes** after a live test showed they could not tell whether the AI was
  used: connect the three unserved tools, name the author of each answer, check a Sarvam key when it
  is saved, and ignore `.env` in git.
- **A verdict is never worded by a model** (RULE-CHT-ROUTE 1.1, `template_only_intents`). The first
  version let Sarvam word it and checked the opening words. Live, 5 of 16 replies then called money
  left over a shortfall, two of them with only correct figures. That version was removed.
- **Price is read by the engine in paise, or asked for.** Cash is assumed and said.
- **Debt says what is owed and what the minimums cost**, not whether to prepay or invest.
- **A refused key is not stored; an unchecked one is**, so saving works offline (P-04).
- `ChatToolsFactory` rather than a longer `RepositoryFactory` (detekt `LargeClass`).
- No dependency added.

Full reasoning: [ADR-0089](../adr/0089-chat-answers-affordability-and-says-who-worded-it.md).

**Checked on the emulator** (sample data): ₹5,000 → Comfortable, ₹4.5 lakh → Not now, no price → asks
for it, car for ₹5 lakh → answered; budget and debt worded and labelled by Sarvam, the debt figures
equal to the "Your debts" screen; airplane mode → "Worded on this phone"; wrong key refused, real key
accepted; switch on without a key → warning.

**Spending questions, fixed last:** the sentence demanded a transaction count `query_spend` never
returns (ADR-0053), so every one answered "could not find anything". It now needs only the total, and
"how much can I spend" routes to BALANCE, because it asks what is safe to spend.

**Known:** the hi/kn/ta strings are AI-written and need a native reader.

**SonarQube** found three issues, fixed before the commit: two over-complex price patterns (rewritten
as one small pattern and a unit table, which also reads "Rs.2500" and "2500rs"), and `S107` on
`ChatToolsFactory`, exempted in `build.gradle.kts` under `RepositoryFactory`'s existing argument.

## 2. Flow changed this session

```
ChatEngine.plan → PurchaseQuestion.price/item → purchase_check(item, price) | NEEDS_PRICE
ChatToolExecutor.run → PurchaseAdvisorRepository.advise | BudgetRepository | SimulatorRepository
LlmRouting.route → AFFORD is always TEMPLATE
ChatTurn.wordedBy ← ReplyAuthor.of(modelId) → "Worded by Sarvam / on this phone"
ConsentsViewModel.saveKey → CloudAssistRepository.saveKey → SarvamKeyApi.check → store unless REJECTED
SettingsViewModel ← observeKeySaved → no-key warning under the Sarvam switch
```

`FLOW.md` §2.17 and §2.36 are updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `domain/engines/chat/…/PurchaseQuestion.kt`, `ToolVerdict.kt`, `ReplyAuthor.kt` (new) | Price and item from the question; AI-PA's verdict; who worded a reply |
| `domain/engines/chat/…/Chat.kt`, `IntentRoutingChatEngine.kt`, `ToolRegistry.kt` | Verdict on a result, `NEEDS_PRICE`, exclusive intents (engine 1.1, registry 1.2) |
| `ai/skills/tool-registry.json`, `ai/chat/llm-routing.json`, `ai/orchestrator/engine-registry.yaml` | The matching data rows |
| `data/repository/…/ChatToolExecutor.kt` (moved), `ChatToolsFactory.kt` (new) | The three new tools; their factory |
| `data/repository/…/ChatRepository.kt`, `CloudAssistRepository.kt`, `RepositoryFactory.kt` | `wordedBy`; `saveKey` checks the key |
| `core/network/…/SarvamKeyApi.kt` (new), `SarvamChatClient.kt`, `SarvamPrompt.kt` | The key check |
| `core/model/…/CloudKeyCheck.kt` (new) | Its four outcomes |
| `ml/llm/…/VerdictWords.kt` (new), `TemplateLlmEngine.kt`, `LlmRouting.kt` | Affordability, budget and debt sentences; the routing rule |
| `feature/chat/…/ChatScreen.kt`; `feature/settings/…` | Author line; key result and no-key warning (en, hi, kn, ta) |
| `app/…/di/AdviceRepositoryModule.kt`, `CloudAssistModule.kt` | Wiring |
| `.gitignore` | `.env`, `.env.*` |

Tests added: `PurchaseQuestionTest`, `ReplyAuthorTest`, `AffordabilityWordingTest`,
`ChatToolExecutorTest`, `CloudKeyCheckTest`; others extended. Three chat screenshots re-recorded.
