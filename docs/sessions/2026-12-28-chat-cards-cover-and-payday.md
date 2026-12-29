# 2026-12-28 — Chat cards, emergency cover and payday

Three requests: a chat with sliders and buttons, an emergency fund that counts more than needs, and a
salary on the last working day of the month.

## 1. Decisions this session

- **Chat answers carry cards the app picks**, never the model
  ([ADR-0094](../adr/0094-chat-answers-with-cards-the-fund-counts-bills-and-payday-can-be-the-last-working-day.md)).
  A moved control saves nothing. The fund's parts and the payday each have a save button.
- **A month of cover is needs plus confirmed bills by default**, with switches for bills, wants and
  investments. The user chose the default. Needs always count.
- **Payday can be the last working day**, detected or picked. Bank holidays are not known.
- **"Needs besides bills"** is the label while bills have their own line. "Needs" beside a smaller figure
  than the user's own needs looked like an error in the screenshots.
- **Not measured is not ₹0.** Trying the app showed "Wants, ₹0.00 a month" for someone with under three
  full months of records. Those parts now say "not known yet" and have no switch.
- **Chat writes a date as the card does** in English. Other languages keep the stored form, because the
  guardrail reads English month names only.
- No dependency added. The slider is Material's.

**Tests changed on purpose:** chat's engine version; the rules line on the emergency fund, which names
`RULE-EMF-COVER`; the portable-code audit, where one more engine file uses `java.time` (44, not 43).

**Known, not changed:** a bill counts only after it is confirmed on the Recurring card.

## 2. Flow changed this session

`ChatReply.calls → ChatCardRepository.cardsFor → ChatCardDesk → answered | save`, and
`CoverLedgerSource + EmergencyCoverChoice → EmergencyFundEngine.assess`, and
`PaydayRepository.setPayday → recurring_rule → forecast, goals`. See `FLOW.md` §2.6, §2.17 and the
recurring series.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `core/model/…/Payday.kt`, `EmergencyCoverChoice.kt` (new) | A payday, and which parts a month of cover counts |
| `domain/engines/recurring`, `forecast` | Detect and project the last working day |
| `domain/engines/emergencyfund/…/CoverMath.kt`, `CoverTrial.kt`, `EmergencyCover.kt`, `EmergencyWhatIf.kt` (new) | A month of cover part by part, and "what if?" |
| `domain/engines/purchase/…/PurchasePriceSteps.kt` (new) | The prices the slider offers |
| `domain/engines/chat`, `ml/llm`, `ai/skills`, `ai/chat`, `ai/rules` | Three new questions, their sentences and `RULE-EMF-COVER` |
| `data/repository/…/PaydayRepository.kt`, `CoverLedger.kt`, `LedgerNature.kt`, `EmergencyFundFactory.kt` (new) | Payday, the bills behind a month, one reading of a row's nature |
| `data/repository/…/ChatCard*.kt` (new) | Open, answer and save a card |
| `core/datastore` | Stores the choice of parts |
| `core/designsystem/…/CfoStepSlider.kt`, `CfoPaydayPicker.kt`, `CfoAmountLine.kt` (new) | Shared controls; the switch and radio rows moved here from settings |
| `feature/chat/…/ChatCards.kt`, `ChatMoneyCards.kt`, `ChatCardDesk.kt`, `ChatLink.kt` (new) | The cards and the link to the screen behind an answer |
| `feature/emergencyfund/…/EmergencyCoverCard.kt` (new), `feature/settings/…/PaydaySection.kt` (new) | The switches and the payday setting |
