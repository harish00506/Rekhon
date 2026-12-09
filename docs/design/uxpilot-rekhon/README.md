<!--
  Why:  the app's current look (ADR-0083) was built from a UXPilot design; its tokens need a source a
        reviewer can open, not a link to a third-party page that may change or disappear.
  What: the 40 screens of the UXPilot "Rekhon" design as exported HTML, and which app screen each
        one became.
  Result: every colour, radius and font in `core/designsystem` can be traced to a file here.
  Changelog: 2026-11-25 — Created.
-->

# The UXPilot "Rekhon" design (adopted by ADR-0083)

Each file is one screen's HTML as the UXPilot share page served it (the page's preview-bridge
script removed). They load Tailwind and Google Fonts from a CDN, so open them online — they are
reference material, not app code, and nothing in the app loads them (P-01).

**Tokens** (from `00-design_system.html`): Modern Mint `#2DD4BF` (the default accent — the user can
change it), Slate Dark `#0F172A`, Slate Medium `#64748B` (outlines only; secondary text uses the
design's own AA override `#475569`), Slate Light `#CBD5E1`, Slate BG `#F8FAFC`. Outfit 600/700 for
headings, Inter 400/500/600 for body. Cards 24px, hero cards 32–40px, buttons 16px.

| Design screen | Became | Notes |
|---|---|---|
| 01/04 Home | `DashboardScreen` | safe-to-spend hero; "Needs you" items are the insight feed |
| 02/05 Money | `AccountsScreen` | icon-tile rows |
| 03/06 Plan | `BudgetsScreen` | progress tracks and status pills |
| 07 Quick Actions | `QuickActionsSheet` | long-press on the bar's + (tap stays add-transaction, FR-TXN-002) |
| 08 App Lock | `LockScreen` | lock tile, "all on this phone", centred |
| 09/25/26/21 Onboarding, Welcome | `OnboardingScreen` | themed |
| 10 Account Detail · 27 Account Editor | `HoldingsScreen` · `AccountEditorScreen` | themed |
| 11 Goal Detail · 35 Goal Editor | `GoalDetailScreen` · `GoalsScreen` | progress track |
| 13 Add Transaction · 14 Receipt Review | `AddTransactionScreen` · `ReceiptReviewScreen` | themed |
| 15 Holdings · 33 Allocation | `HoldingsScreen` · `AllocationScreen` | themed |
| 16 Assistant | `ChatScreen` | themed |
| 18 Bank Alerts | `SmsDraftsScreen` | themed |
| 19 Emergency Fund | `EmergencyFundScreen` | hero card |
| 20 Financial Priorities | `OrderOfOperationsScreen` | themed |
| 22 Profile · 38 Security | `SettingsScreen` | + the Appearance card (hex accent) |
| 23 Transactions | `TransactionsScreen` | icon-tile rows |
| 24 Reports · 28 Category Analysis | `CategoriesScreen` (the Reports tab) | themed |
| 32 Financial Simulators | `SimulatorsScreen` | themed |
| 39 Popups and Toasts | M3 snackbar/dialog via the theme | themed |
| 12 Search/Alerts, 17 Watchlist, 29 Investment Performance, 30 Savings Opportunity, 31 Tax Vehicles, 36 Camera Scanner, 37 About | **not built** | no engine produces their figures (P-03); one follow-up issue each |
