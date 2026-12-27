<!--
  Why:  CLAUDE.md §5 — the assistant gains a cloud model (a new network path carrying financial
        figures, P-01) and a routing rule between the deterministic verbaliser and the models.
  What: ADR-0088 — Sarvam AI as the opt-in cloud verbaliser, routed by complexity (RULE-CHT-ROUTE).
  Result: a reader can see what is sent, when, under which consent, and why each choice was made.
  Changelog: 2026-12-22 — Created.
             2026-12-27 — Corrected: the first version said Sarvam does not state its retention or
             training terms. Its privacy policy does.
-->

# ADR-0088 — Sarvam words the complex answers; the template keeps the simple ones

**Status:** Accepted · **Date:** 2026-12-22 · **Extends:** [ADR-0053](0053-chat-plans-tools-and-the-model-only-gets-words.md) (its deferred "cloud assist"), [ADR-0079](0079-the-on-device-model-is-real-and-its-weights-are-apache-2-0.md) · **SRS:** §19 (§19.4), §7.1 (AI-ARC-004) · **Rules:** P-01, P-02, P-03, P-04, CHT-005, ARC-005, SEC-003, §22.1 · **Rule row:** RULE-CHT-ROUTE v1.0

## Context

The owner asked to add Sarvam (an Indian LLM provider) to the app, using "the decision AI or the
LLM based on the complexity". ADR-0053 had deferred cloud assist and named its payload:
`VerbalisationDraft`, the intent plus tool figures — never the ledger, never the question. The
consent switch (`ConsentFeature.CLOUD_LLM`) already existed and was labelled "not built yet".

The owner chose two things when asked:

- **Key:** pasted into Settings and stored encrypted on the phone, not built into the APK.
- **Complexity:** an answer with **two or more figures**, or any question in **Hindi, Kannada or
  Tamil**, goes to a model; a one-figure answer stays on the deterministic template.

## Decision

1. **Routing is data.** `ai/chat/llm-routing.json` (RULE-CHT-ROUTE v1.0) holds the threshold
   (`min_figures_for_model: 2`), the model languages, and the cloud model's settings. `LlmRouting`
   mirrors it and `LlmRoutingDriftTest` holds the two equal. Routing reads only the draft's shape
   and the app language, never a figure's value.
2. **Order on the model route:** Sarvam if consented → the on-device model (English only) → the
   template. A simple turn never builds or calls a model. This changes ADR-0079's behaviour: a
   one-figure English answer is now the template's even with weights installed.
3. **Sarvam goes through the existing pipeline unchanged.** `CloudLlmRuntime` adapts the cloud to
   `LlmRuntime`, so `VerbalisationPrompt`, `DraftSanitiser` and AI-GRD check a Sarvam reply exactly
   as they check the phone's model. The prompt adds one line naming the answer language. `।`
   now ends a sentence for the sanitiser, so Hindi replies are cut to one sentence.
4. **Model:** `sarvam-105b-conversations` on `POST https://api.sarvam.ai/v1/chat/completions`,
   `max_tokens` 200, temperature 0.2, `reasoning_effort: null`. The conversations model has
   reasoning always off, so a one-sentence reply spends no hidden reasoning tokens. Chosen over
   `sarvam-105b` (reasoning on by default; slower and dearer for one sentence). `sarvam-m` and
   `sarvam-30b` are deprecated by Sarvam.
5. **Transport:** the OkHttp client `:core:network` already ships, pinned (§22.1) to Amazon Root
   CA 1 and the Amazon RSA 2048 M01 intermediate, read from the served chain on 2026-12-22, with
   a 20 s cap. No vendor SDK exists for Android, and none is added. If Sarvam changes CA, calls
   fail closed and the template answers.
6. **Two conditions, checked in two places.** `CloudAssistGate` keeps the consent in memory
   (DataStore is async; `runBlocking` is banned). The key is checked by `CloudAssistRepository`
   just before sending; with no key nothing is sent. Neither the key store (Android Keystore) nor
   the call log (database) is built at app start, before the lock.
7. **The key** is Tink AES-256-GCM under a Keystore master key (`CloudKeyStore`), listed in
   `CryptoSecrets` so "Erase everything" destroys it, and never shown back on screen.
8. **CHT-005, every call logged.** Each prompt sent, answered or not, becomes one
   `AuditEvent.CLOUD_LLM_CALL` row (no content). The consents screen shows the count.
9. **Errors are never shown as such.** Offline, a 403 bad key, a 402 out of credit or a 429 all
   fall back to the next verbaliser. The cloud slot never gives up for the session (it fails
   in milliseconds offline); the on-device slot keeps its three-strike rule.

## Consequences

- With the consent off (the default) the app behaves as before, except for point 2.
- **What leaves the phone:** the verbaliser instruction, the intent name and the rendered
  figures of one answer. [Sarvam's privacy policy](https://www.sarvam.ai/privacy-policy) (updated
  2026-07-29, read 2026-12-27) covers chat completion: inputs and outputs are kept for 30 days after
  last access by default, and used to train its models unless the user opts out in their Sarvam
  account settings or by writing to Sarvam. The consent text says so, with the policy's date.
- The language comes from the app's language setting, not from the question's script. A Hindi
  question typed with the app set to English is routed as English.
- Sarvam bills per token. Introductory pricing runs to the end of 2026.
- `:core:network` is no longer the price feed's alone. `FLOW.md` §2.36 and §3.2 say so.

## Alternatives rejected

- **Key in the APK** (local Gradle property): anyone with the file could extract it and spend the
  owner's credit.
- **Every answer to Sarvam:** slower and dearer for one-figure answers the template already words
  exactly.
- **A separate cloud engine class:** it would have copied the prompt and both figure checks.
