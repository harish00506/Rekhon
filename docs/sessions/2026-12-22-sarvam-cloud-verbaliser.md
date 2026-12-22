# 2026-12-22 — Sarvam as the opt-in cloud verbaliser, routed by complexity (ADR-0088)

## 1. Decisions this session

- **Complexity routing is a data row** (RULE-CHT-ROUTE v1.0, `ai/chat/llm-routing.json`). The
  owner chose it: an answer with two or more figures, or the app set to Hindi, Kannada or Tamil,
  goes to a model; a one-figure answer stays on the deterministic template. This also means a
  one-figure English answer no longer uses the on-device model when weights are installed.
- **The owner chose a key pasted in Settings over one built into the APK**, which anyone with the
  file could extract. Stored with Tink under a Keystore master key, erased by "Erase everything".
- **`sarvam-105b-conversations`**, reasoning off, 200 tokens, temperature 0.2, on `/v1`, the
  fully documented version. `sarvam-m` and `sarvam-30b` are deprecated.
- **Sarvam reuses `OnDeviceLlmEngine` through `CloudLlmRuntime`**, so its reply passes the same
  sanitiser and AI-GRD. `।` became a sentence terminator for Hindi replies.
- **Pinned to Amazon Root CA 1 + the M01 intermediate** (read from the live chain today). A CA
  change fails closed to the template.
- **The gate watches consent only.** The first version watched the key too, which built the
  Keystore-backed store and the database at `onCreate`. The app's Robolectric tests caught it
  ("AndroidKeyStore not found"). The key is now checked just before sending.
- **The cloud slot never gives up for the session.** Offline it fails in milliseconds, and it
  should work again once online. The on-device slot keeps its three-strike rule.
- **CHT-005:** every prompt sent, answered or not, is one `CLOUD_LLM_CALL` audit row; the
  consents card shows the count.
- **`CloudAssistFactory`** instead of another `RepositoryFactory` method: that class is past
  detekt's `LargeClass` limit (it was close before; this would have tipped it).
- No dependency added: OkHttp, kotlinx.serialization and Tink were already in the build.

Full reasoning: [ADR-0088](../adr/0088-sarvam-words-the-complex-answers-and-the-template-keeps-the-simple-ones.md).

## 2. Flow changed this session

```
ChatRepository.ask → LlmEngine.verbalise
  → SelectingLlmEngine → LlmRouting.route(draft, language)
      TEMPLATE → TemplateLlmEngine
      MODEL    → [CloudAssistGate.consented] OnDeviceLlmEngine(CloudLlmRuntime)
                   → SarvamCloudCompletion → CloudAssistRepository.complete
                   → CloudKeyStore.read → SarvamChatClient.complete (pinned POST)
               → on-device (English) → template
  → ChatRepository flushes CloudCallLog → AuditEvent.CLOUD_LLM_CALL
CfoApplication.onCreate → CloudAssistGate.start (consent only)
ConsentsScreen → CloudKeySection → CloudAssistRepository.saveKey/removeKey/callCount
```

`FLOW.md` §2.17 (chat diagram), new §2.36, and §3.2's heading are updated.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `ai/chat/llm-routing.json` (new) | RULE-CHT-ROUTE: threshold, model languages, Sarvam settings |
| `ml/llm/…/LlmRouting.kt`, `LlmRoute.kt` (new) | The routing rule and its two outcomes |
| `ml/llm/…/CloudCompletion.kt`, `CloudLlmRuntime.kt` (new) | The cloud seam, and its adapter to `LlmRuntime` |
| `ml/llm/…/SelectingLlmEngine.kt` | Routes by complexity; cloud → on-device → template; `ModelSlot` bookkeeping |
| `ml/llm/…/LlmEngineFactory.kt` | Takes the optional cloud model and adds the language line |
| `ml/llm/…/DraftSanitiser.kt` | `।` ends a sentence |
| `core/network/…/SarvamChatClient.kt`, `SarvamChatApi.kt`, `SarvamPrompt.kt`, DTOs (new) | The pinned Sarvam call and its error mapping |
| `core/crypto/…/CloudKeyStore.kt` (new), `CryptoSecrets.kt` | The encrypted key; its alias, keyset and file in the erase inventory |
| `core/model/…/AuditEvent.kt` | `CLOUD_LLM_CALL` |
| `data/repository/…/CloudAssistRepository.kt`, `CloudCallLog.kt` (new) | Key save/remove, the call, the call count and log |
| `data/repository/…/ChatRepository.kt`, `RepositoryFactory.kt` | Flushes the call log after each verbalisation |
| `app/…/cloud/CloudAssistGate.kt`, `SarvamCloudCompletion.kt`, `di/CloudAssistModule.kt` (new) | Consent in memory; the adapter; the DI graph |
| `app/…/CfoApplication.kt`, `di/AdviceRepositoryModule.kt` | Starts the gate; wires the cloud into the verbaliser and chat |
| `feature/settings/…/CloudKeySection.kt`, `CloudKeyUiState.kt` (new); `Consents*` | Key field, saved state and call count on the cloud consent card |
| `feature/settings/res/values*/strings.xml` | Consent text rewritten; key strings (en, hi, kn, ta) |
| `docs/security/sec-003-crypto-audit.md` | `CloudKeyStore.kt` row |

Tests added: `LlmRoutingTest` (9), `LlmRoutingDriftTest` (4), `SarvamChatClientTest` (13),
`CloudKeyStoreTest` (9), `CloudAssistRepositoryTest` (10), `CloudAssistGateTest` (5),
`SarvamCloudCompletionTest` (4). Extended: `SelectingLlmEngineTest` (+9), `DraftSanitiserTest` (+2),
`ChatRepositoryTest` (+2), `ConsentsViewModelTest` (+6), `ConsentsScreenTest` (+4). Updated:
`AuditEventTest`, `AndroidSecureEraserTest` (alias count 3 → 4). Consents screenshots re-recorded.

Verified: `unitTests` passes; detekt, ktlint and `lintDebug` are clean on every touched module;
SonarQube reports 0 open issues (727 files, 60,201 ncloc). On the `CfoTest` emulator in airplane
mode with sample data: a dummy key saved as a 50-byte ciphertext with no plaintext in it; with
consent on, a two-figure question tried Sarvam, fell back to the template, and the card then read
"Sent to Sarvam 1 time"; no fatal exception. Not run: a live call to Sarvam, because no real key
is available on this machine. The hi/kn/ta strings were written by an AI and need a native reader.
