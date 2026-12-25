<!--
  Why:  four design documents now live here and a reader opening the folder needs the map.
  What: an index of the design language and the three proposals built on top of the shipped app.
  Result: a reader can pick the one they need in a line each.
  Changelog: 2026-10-17 — Created. 2026-11-01 — v6 added. 2026-11-07 — v6 one-file HTML added.
             2026-11-25 — the UXPilot "Rekhon" design, adopted by ADR-0083.
             2026-12-13 — the "Which number is real?" video added.
-->

# Design

**New here?** Read [the case study](case-study/README.md) — it is the argument the five documents
below are the evidence for.

**What ships today:** [`../screens/SCREENS.md`](../screens/SCREENS.md) — every screen in the app, as the
committed Paparazzi baselines render it. The pictures in all three proposals below come from there.

| Document | Premise | Screens |
|---|---|---|
| [`AI_Personal_CFO_case_study.pdf`](AI_Personal_CFO_case_study.pdf) · [`case-study/`](case-study/README.md) | **The case study — why any of this looks the way it does.** The problem, the four people, the rules set before the first screen, the audit that found six things, the three proposals, the one chosen, and the nine questions still open. Start here. | 34 |
| [`design-language-v2.html`](design-language-v2.html) | **The language.** Trust-teal seed, token table, seven moves. Not a proposal — the agreed spec. | 6 |
| [`AI_Personal_CFO_redesign.pdf`](AI_Personal_CFO_redesign.pdf) · [`redesign/`](redesign/) | **v2 — one answer per screen.** Organised by subject, leads with a figure. Answers *how am I doing?* | 25 |
| [`AI_Personal_CFO_v3.pdf`](AI_Personal_CFO_v3.pdf) · [`redesign-v3/`](redesign-v3/) | **v3 — the forward ledger.** One queue of decisions; reference material on a second surface. Answers *what needs me?* | 31 |
| [`AI_Personal_CFO_v4.pdf`](AI_Personal_CFO_v4.pdf) · [`redesign-v4/`](redesign-v4/) | **v4 — the instrument panel.** Kite's density, Groww's KPI blocks, Coin's lists. Answers *let me look.* | 34 |
| [`../screens/USER_FLOW.pdf`](../screens/USER_FLOW.pdf) | **The map of the app as it stands.** Which screen leads to which, what the user taps, and the six things that reading the graph end to end turns up — the baseline all three proposals are arguing with. | 25 |
| [`AI_Personal_CFO_v5.pdf`](AI_Personal_CFO_v5.pdf) · [`redesign-v5/`](redesign-v5/README.md) | **v5 — the jars.** Built so a five-year-old can use it: one question per screen, one big answer, one button, money as four jars that fill in order. Every screen passes a measured child test (`check_v5.py`). Also answers the 13 screens v3 and v4 added. Answers *am I okay, and what do I do?* | 40 |
| [`AI_Personal_CFO_v6.pdf`](AI_Personal_CFO_v6.pdf) · [`AI_Personal_CFO_v6.html`](AI_Personal_CFO_v6.html) (one file) · [`redesign-v6/`](redesign-v6/README.md) | **v6 — the phone in one hand.** Built from the feedback on v2–v5: sourced research on comparable apps (graphs, type, colour, navigation), **five tabs** (Today · Money · ＋ · Plan · Me) with the reason three and four were rejected, and every screen explained in six parts: how people arrive, before, what changed, why, what is better, and whether it gets a chart. Measured at 360px and 390px; no gradients, no purple. Answers *I have one hand and a minute.* | 40 |
| [`uxpilot-rekhon/`](uxpilot-rekhon/README.md) | **The design the app now ships (ADR-0083).** The UXPilot "Rekhon" export — 40 screens as HTML, the token source for `core/designsystem`, and the map from each design screen to the app screen it became (and the seven that were not built, because no engine produces their figures). The accent is the user's: mint until they type another hex code. | 40 |
| [`AI_Personal_CFO_v4_flow.pdf`](AI_Personal_CFO_v4_flow.pdf) · [`redesign-v4/v4-flow.html`](redesign-v4/v4-flow.html) | **The map of v4.** The same question asked of the proposal: five tabs, 66 arrows, ten journeys — and which of those arrows a mockup actually draws. | 34 |
| [`redesign-v4/v4-canvas.html`](redesign-v4/v4-canvas.html) | **v4, seen whole.** Every screen on one surface with all 66 routes drawn between them, the way a design tool shows a prototype — pan, zoom, click a frame to keep only its connections, walk a journey as a path. Open it in a browser. | 34 |
| [`redesign-v4/v4-prototype.html`](redesign-v4/v4-prototype.html) | **v4, walked.** The flow as a clickable replica — the mockups wired together, so three taps can be felt rather than counted. Open it in a browser. | 34 |
| [`video/which-number-is-real.mp4`](video/which-number-is-real.mp4) · [`video/`](video/make.sh) | **P-03 as a one-minute narrated story.** Why an AI that writes numbers gets them wrong, and how the engines and the guardrail (AI-ARC-004) stop it. Vertical, with a spoken explanation, and readable on mute; its figures are checked against `ai/eval/guardrail-eval.json`. Rebuild with `make.sh`. | — |

**All three answer every one of the 25 shipped screens**, and each opens with the matrix that proves it.
**Each is also argued against every version below it:** v2 against v1, v3 against v1 and v2, v4 against v1,
v2 and v3 — side by side on every screen page, with a delta line per step and a ladder table that carries
all 25 rows.
They differ in what they ask of the user, not in what the engines compute — and all three use the same
colour tokens, so a comparison between them is a comparison of structure.

Each PDF's closing section argues when its own approach is the wrong one, and v4's names the hybrid worth
considering. None of them has changed a line of application code; adopting any would need an ADR for the
navigation change and re-recorded baselines in light, dark and 200% font.
