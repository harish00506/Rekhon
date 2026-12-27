# 2026-12-27 — Two consent lines said too much

Found while checking the Week 10 LinkedIn post against the code (P-01, P-02).

## 1. Decisions this session

- **The words changed, not the behaviour.** Withdrawing bank messages deletes drafts still waiting for
  approval (`deleteAllPending`); a transaction the user approved is theirs and stays. The screen said
  "everything already read" was deleted.
- **A price key is named for what it shows.** The screen said "never what you own", but asking for gold's
  price tells the supplier you want gold priced. It now says so. No amount is sent, as before.
- **The cloud consent now states Sarvam's terms.** It said Sarvam does not say whether it keeps what it
  receives; its policy does. The line carries the policy's month, because the terms can change.
- No dependency added.

**Known:** the Hindi, Kannada and Tamil lines need a native reader. The English screen was read, and allow then withdraw tried, on an API 34 emulator.

## 2. Flow changed this session

None.

## 3. Code changed this session

| Path | What it does now |
|------|------------------|
| `feature/settings/src/main/res/values{,-hi,-kn,-ta}/strings.xml` | `consent_sms_parsing_withdrawn` and `consent_market_data_purpose` match the code; `consent_cloud_llm_purpose` states Sarvam's policy |
| `docs/adr/0088-…md` | Retention and training terms corrected |
| `feature/settings/src/test/snapshots/images/…ConsentsScreenshotTest_*` | Re-recorded, four images |
| `docs/linkedin-posts.md`, `docs/linkedin-showcase-plan.md`, `docs/design/posters/build_w10_switches.py` | Week 10 post, poster and the reach figures |
