# AI-CHAT — the assistant's planner and composer

> `:domain:engines:chat` · version **1.4** · layer **L6** · issue 10.5 · SRS **§19** ·
> [ADR-0053](../../../docs/adr/0053-chat-plans-tools-and-the-model-only-gets-words.md)

## Contract

One public interface, two calls — deliberately separated, because they fail differently.

```kotlin
ChatEngineFactory.create().plan(ChatRequest)         : Result<ChatPlan, AppError>
ChatEngineFactory.create().compose(ChatComposition)  : Result<ChatReply, AppError>
```

**`plan`** — in: the user's text and a clock reading. Out: the matched `ChatIntent`, the `ToolCall`s
to run, the chips to offer, and a `RefusalReason` when the app will not answer. `Err` only for empty
input (`chat.text`).

**`compose`** — in: the plan, what the tools returned, the model's draft and which model wrote it.
Out: a `ChatReply` that is either **answered** (checked text, its figures, its citations) or carries
a refusal and nothing else.

The model sits behind a second interface in this module:

```kotlin
interface LlmEngine { val id: String; fun verbalise(draft: VerbalisationDraft): Result<String, AppError> }
```

`VerbalisationDraft` is §19.4's context pack: the intent, the tool results, the attempt number. It
is a type rather than a string built at a call site because **it is the whole payload a cloud model
would ever receive** (P-01).

Since [ADR-0088](../../../docs/adr/0088-sarvam-words-the-complex-answers-and-the-template-keeps-the-simple-ones.md)
one cloud model does receive it: Sarvam, behind the user's consent and own key, for turns that
RULE-CHT-ROUTE calls complex. The routing lives in `:ml:llm`, not here; this engine is unchanged
and still checks every draft with AI-GRD whichever model wrote it.

## How a turn works

```
question → plan()  ── refusal? ──────────────────────────────→ reply with no words, chips kept
             │
             └─ tool calls → (repository executes them) → results
                                                            │
                                    LlmEngine.verbalise(intent + results)  ← never the ledger
                                                            │
                               compose() → AI-GRD.verify(draft, allowlist from results)
                                                            │
                                      Pass → the words          anything else → GUARDRAIL_BLOCKED
```

### Routing

Keyword matching over `ai/skills/tool-registry.json`'s `intents`. **The out-of-scope check runs
first** — "can I afford to file my taxes with a lawyer?" contains an intent keyword and two refusal
triggers, and answering the half it understands would be answering the dangerous half (CHT-002).
The best match is the intent with the most keyword hits; ties keep registry order. At most
`max_tools_per_turn` (2) tools are called, so one question cannot walk the whole registry.

An **exclusive** intent (AFFORD, EMERGENCY_FUND, SUBSCRIPTIONS, PAYDAY) runs only its own tools, and one
that loses the match adds none: "can I afford a car?" also matches
VEHICLE, and with no vehicle recorded that second tool failed the whole answer.

An intent with **`yields_to`** drops out when one of the listed intents matched too. The fund, the bills
and the salary are often only the background: "can I afford a phone without touching my emergency fund?"
is a purchase question. **`keeps`** holds words that count for no other intent once this one matched, so
"are my subscriptions worth it?" stays about the subscriptions.

**`opening_chips`** are offered on a fresh screen and when nothing matched. From them, chips alone reach
every intent whose answer has a control; `ChatEngineTest` walks the graph.

### Purchase questions (ADR-0089)

`PurchaseQuestion` reads the price in integer paise: `₹45,000`, `Rs 2500`, `45k`, `1.5 lakh`,
`1.25 crore`. A number written as money beats a bare one; the largest wins; a bare number under ₹100
is a model number, not a price. The method is assumed to be cash and the answer says so.

`ToolResult.verdict` carries AI-PA's decision. RULE-CHT-ROUTE keeps those answers on the template:
AI-GRD checks figures, and a model was measured calling money left over "short by".

### The cards under an answer (ADR-0094)

`ChatReply.calls` names the tools that ran, on a refusal too. The app builds its sliders and switches
from those names, so the model has no say in which card appears or what it shows.

### The allowlist

`ToolFigure`s become `GuardrailEvidence`, **split by kind**. A count of 12 and ₹12 are different
claims; collapsing them would let a model state one as the other, and a test pins it.

### Refusals

| Reason | When |
|--------|------|
| `OUT_OF_SCOPE` | CHT-002 — stock tips, tax filing, legal advice. Reads no data at all. |
| `NOT_UNDERSTOOD` | Nothing in the registry matched. Chips are still offered. |
| `NEEDS_PRICE` | "Can I afford this?" with no price in it. The app asks for one; nothing is read. |
| `NO_DATA` | A tool could not answer. Better than a zero. |
| `NO_MODEL` | The model was unavailable, so there are no words to check. |
| `GUARDRAIL_BLOCKED` | AI-ARC-004 fired. The reply is dropped **with its figures**. |

They are enum entries, not sentences: §21.6 keeps user-visible words in `strings.xml`, and a
refusal written by an engine could not be translated.

## Assumptions

- **A question is planned on its own.** There is no multi-turn context; "and last month?" is not
  understood, and a follow-up that silently inherited the wrong context would be worse than a
  refusal (ADR-0053).
- **`Regenerate` is treated as a block.** Asking again is only useful once there is a model whose
  second attempt might differ.
- **The engine cannot execute anything.** It names tools; a repository runs them (ARC-005). That
  separation is what makes "tools are the only way chat touches data" checkable.

## Data it reads

`ai/skills/tool-registry.json` **v1.5**, mirrored as `ToolRegistry.BUNDLED` and held to the file by
`ChatRegistryDriftTest` — with the file declared a test input in `build.gradle.kts`, without which
Gradle leaves the gate `UP-TO-DATE` and it passes without running (issue 10.4's lesson).

## Tests

| Suite | What it holds |
|-------|---------------|
| `ChatEngineTest` (20) | routing, every intent reachable, both refusal orders, the tool cap, the guardrail blocking an invented figure, a blocked reply carrying nothing, kinds not collapsing, provenance, determinism |
| `CalculatorQuestionTest` (8) | the kind, amount, rate and time of a calculation, told apart |
| `ChatGoldenTest` (1) | fifty-two questions, line for line against `golden/chat_oracle.py` — an **independent** Python implementation of the routing from the registry |
| `ChatPropertyTest` (6 × 300) | the tool cap; only declared tools; a refusal reads nothing; **an invented figure is never answered**; a refusal never carries a figure; determinism |
| `ChatRegistryDriftTest` (10) | every tool and access level, every intent's tools/keywords/chips, the routing numbers, the out-of-scope triggers, that no tool writes without the user, and that CHT-001/002 still say what the code assumes |

Six deliberate mutations were each watched go red: skipping the guardrail, checking out-of-scope
after the intent match, removing the tool cap, treating a failed tool as empty, keeping figures on a
blocked reply, and collapsing the figure kinds. Three registry drifts were watched go red too.

## Version log

| Version | Issue | What changed |
|---------|-------|--------------|
| 1.0 | 10.5 | Created. Registry-driven routing, refusal-first ordering, the two-tool cap, the `LlmEngine` port, and AI-GRD between every draft and the user. |
| 1.1 | ADR-0089 | `purchase_check` carries item and price; `NEEDS_PRICE`; exclusive intents; `ToolVerdict` and `ReplyAuthor`. |
| 1.1 | ADR-0093 | A draft carries its currency; a price may be asked in `$`, `usd` or dollars. |
| 1.2 | ADR-0094 | Emergency fund, subscriptions and payday intents; `ChatReply.calls`; a losing exclusive intent adds no tools. |
| 1.3 | ADR-0094 review | `yields_to`, `keeps` and `opening_chips`; PAYDAY no longer matches a bare "salary" or "paid on"; common misspellings and Indian English phrasings as keywords. |
| 1.4 | ADR-0099 | The CALCULATE intent: `calculate` carries the kind, amount, rate and time read from the question; `FigureKind.RATE`. |
