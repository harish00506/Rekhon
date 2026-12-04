# Rekhon — does the app flow? A review against the Laws of UX

> Date: 2026-11-29 · Source of the laws: [lawsofux.com](https://lawsofux.com/) (30 laws).
> Evidence: the app's own Paparazzi renders (`*/src/test/snapshots/images/*_light.png`) and the
> screen code. Nothing here is from a user test; every finding names the screen it came from.

## 1 · Verdict

**Partly.** Individual screens are clean, honest and well built, and the visual design is
pleasant (Aesthetic-Usability works for you). But the app does **not flow yet**, for three reasons:

1. **The home screen tries to say everything.** The dashboard stacks **13 sections** plus an
   archive tool and a Refresh button (`DashboardScreen.kt:106-150`). The one figure that matters,
   Safe to Spend, is followed by seven lines of working and a rule ID inside the hero card.
2. **Empty states are dead ends.** A new user who skips setup sees five cards saying "Not worked
   out yet" and none of them has a button that fixes it. Nothing tells them what to do next or how
   close they are to a useful app.
3. **The most common jobs are not the easiest ones.** Adding a transaction puts the fast paths
   (scan a receipt, bank messages) last, under Save and Cancel. The **Reports** tab opens a
   category *editor* with Edit/Delete on every row, which is not what anyone expects from "Reports".

The good news: almost all of this is layout, order and wording. The engines, data and the
show-the-work rule (P-02) don't need to change. P-02 actually gets *easier* to keep with
progressive disclosure, because the working stays one tap away instead of crowding every screen.

## 2 · Scorecard — all 30 laws

✅ follows · ⚠️ partly · ❌ breaks

| # | Law | Score | Where it shows |
|---|-----|:----:|----------------|
| 1 | Aesthetic-Usability Effect | ✅ | Consistent cards, type and colour across every render |
| 2 | Choice Overload | ❌ | Dashboard: 13 sections + 6 "Explore" rows + archive + Refresh |
| 3 | Chunking | ⚠️ | Cards group well; the Safe-to-Spend hero puts 7 sums and a rule in one block |
| 4 | Cognitive Bias | ⚠️ | "+₹34,600.00" on Safe to Spend and Net Worth: a plus sign reads as *income*, not a balance (framing) |
| 5 | Cognitive Load | ❌ | Rule IDs ("RULE-STS v1.0", "AI-SIM v1.0 · RULE-PREPAY-VS-INVEST") shown inline to every user |
| 6 | Doherty Threshold | ⚠️ | Only 4 loading indicators in all feature code; "Working out where your next rupee should go…" can sit with no progress cue. A manual **Refresh** button exists in an offline app |
| 7 | Fitts's Law | ❌ | Primary buttons are small, left-aligned and mid-screen (onboarding Next, Add-transaction Save), far from the thumb |
| 8 | Flow | ❌ | First run → dashboard has no guided next step; empty cards interrupt rather than lead |
| 9 | Goal-Gradient Effect | ⚠️ | Onboarding says "Step 5 of 6" as text only; after onboarding there is no "2 of 4 set up" progress at all |
| 10 | Hick's Law | ❌ | Onboarding step 5 offers Back, Next and Skip for now as three equal buttons; Add transaction ends in four stacked buttons |
| 11 | Jakob's Law | ❌ | "Reports" tab = category editor; Refresh button instead of pull-to-refresh; X *and* Cancel on Add transaction |
| 12 | Law of Common Region | ✅ | Cards bound their content clearly |
| 13 | Law of Proximity | ⚠️ | Categories: each row's Edit/Delete pair sits as close to the next row's name as to its own |
| 14 | Law of Prägnanz | ✅ | Simple shapes, no decorative clutter |
| 15 | Law of Similarity | ⚠️ | Explore rows, nav rows and secondary buttons look alike, so destinations and actions blur together |
| 16 | Uniform Connectedness | ⚠️ | Safe-to-Spend's working lines aren't visually tied to the total they explain |
| 17 | Mental Model | ❌ | "Next best rupee", "head start", "Order of operations", "What if?" are internal names; users think "what should I do with spare money", "debts", "taxes" |
| 18 | Miller's Law | ❌ | Hero breakdown is 7 lines + rule; dashboard is 13 sections. Keep ≤ 5–7 chunks per view |
| 19 | Occam's Razor | ⚠️ | Accent colour offers six swatches **and** a free hex-code field; the hex field serves almost nobody |
| 20 | Paradox of the Active User | ⚠️ | Welcome and empty states use paragraphs; people tap first and rarely read |
| 21 | Pareto Principle | ❌ | The 20% that matters (add a transaction, see safe-to-spend, check budgets) competes for space with the rarely used (archive, opportunity score, vehicles) |
| 22 | Parkinson's Law | ✅ | Onboarding lets you skip; quick setup asks for three rough figures only |
| 23 | Peak-End Rule | ⚠️ | Onboarding ends on a form, and saving a transaction just closes; no moment of payoff ("Your safe-to-spend is ready: ₹…") |
| 24 | Postel's Law | ✅ | Amount fields accept "₹18,00,000" and keep the digits; SMS parsing is tolerant |
| 25 | Selective Attention | ⚠️ | The teal hero wins attention (good) but its secondary "Ask your CFO" button is low-contrast teal-on-teal |
| 26 | Serial Position Effect | ❌ | Add transaction: the fastest inputs (scan, bank messages) are last. Dashboard: Refresh and Archive are the last things you see |
| 27 | Tesler's Law | ✅ | Complexity is held by engines (tax slabs, payoff order) rather than pushed to the user |
| 28 | Von Restorff Effect | ⚠️ | One dark primary button per screen works; but on Categories 10 identical Edit/Delete buttons drown the single "Add category" |
| 29 | Working Memory | ⚠️ | Simulators keep results under inputs that can be edited or cleared, so the user must remember what produced them |
| 30 | Zeigarnik Effect | ❌ | Unused: there is no "finish setting up" checklist to pull users back after a skipped step |

**Count:** 7 ✅ · 13 ⚠️ · 10 ❌.

## 3 · The four places the flow breaks, and how to fix each

### 3.1 First run → first useful number (Flow, Goal-Gradient, Zeigarnik, Peak-End)

**Now:** six onboarding steps, then a dashboard of "Not worked out yet" cards with no buttons
(`DashboardScreenshotTest_empty`). The empty hero says "record this month as income" but offers
no way to do it.

**Fix:**
1. **Every empty card gets one button that fixes it.** "Not worked out yet" → `[Add this month's
   income]`. "No budgets set yet" → `[Suggest budgets]`. No empty state without an action.
2. **A setup checklist card at the top while setup is incomplete**, e.g. "2 of 4 done: ✓ Income ·
   ✓ App lock · ○ First account · ○ First budget". It disappears when done. This uses Zeigarnik
   (open tasks are remembered) and Goal-Gradient (progress speeds people up).
3. **Show a progress bar in onboarding**, not only "Step 5 of 6" text.
4. **End onboarding on a payoff screen:** "Your safe-to-spend this month is ₹X". If there's no
   income yet, end on "One thing left: add your income" with the button. This is the Peak-End.
5. **Cut to the essentials:** ask for SMS consent when the user first taps "From your bank
   messages" rather than in onboarding, so onboarding is 4–5 steps, not 6.

### 3.2 The dashboard (Choice Overload, Hick's, Miller's, Pareto, Cognitive Load)

**Now:** Safe to Spend → Net Worth → Next best rupee → spend split → actual spend → stream load →
forecast → health → insights → cash flow → budget status → recent activity → Explore (6 rows) →
archive → Refresh.

**Fix: three layers, at most five blocks on screen.**
1. **Hero: one number.** Safe to Spend alone, large, *without* a plus sign and without paise
   (₹34,600, not +₹34,600.00). Put the seven-line working behind a "How is this worked out?"
   row that expands. P-02 still holds: the working is one tap away, and the rule ID moves into the
   expanded view.
2. **"Needs you" block:** the top 1–3 insights or due items (a bill due, a card near its limit,
   an over-budget category). This is the home screen's job.
3. **This month:** budget status + recent activity, the two things checked daily.
4. **Everything else moves:**
   - forecast, health, cash flow, stream load, spend split → **Reports** tab;
   - Net Worth → **Money** tab (it is already that tab's subject);
   - archive (export/import) → **You** tab;
   - **Refresh** → pull-to-refresh, or remove it: the data is local and updates itself.
5. **Explore** keeps only what has no tab of its own, renamed to what users call it: "Can I
   afford this?", "Debts", "Taxes", "Goals", "Emergency fund". Vehicles and Opportunity go into
   Money or Plan.

### 3.3 Adding a transaction — the most frequent action (Fitts, Serial Position, Hick's, Jakob)

**Now:** Amount → type → category → date → merchant → note → `[Save] [Cancel]` → `[Scan a
receipt]` → `[From your bank messages]` (`AddTransactionScreen.kt:194-195`). There is a close X
**and** a Cancel.

**Fix:**
1. **Fast paths first.** Put "Scan receipt" and "From bank messages" as two tiles at the top,
   above the manual form ("Or type it in").
2. **One full-width Save, pinned to the bottom** above the keyboard. Remove Cancel; the X already
   cancels (Jakob's Law: one close control).
3. **Collapse Merchant and Note** under "Add details", so the visible form is amount, type,
   category, Save. That keeps saving within the 3 taps CLAUDE.md asks for.
4. **Confirm with a short, specific message:** "Saved: ₹450 Dining out · Undo", not a silent
   close (Peak-End, plus a safety net).

### 3.4 Navigation and naming (Mental Model, Jakob's Law, Similarity)

**Now:** tabs are Home · Money · Plan · Reports · You (`TopLevelTab.kt`). **Reports opens the
category editor.**

**Fix:**
1. **Reports shows reports:** spending by category this month vs last, the forecast, cash flow,
   health score. "Manage categories" becomes a row inside Reports or You.
2. **Category editing:** one row per category with a trailing ⋮ menu (Edit, Delete), or
   swipe-to-delete with Undo. The ten identical button pairs go away (Von Restorff, Proximity).
3. **Rename internal concepts on screen** (code names can stay):

   | On screen now | Say instead |
   |---------------|-------------|
   | Your next best rupee | Where should spare money go? |
   | See the full order | See all steps |
   | A head start (optional) | Quick setup — get budgets in 30 seconds |
   | What if? | Loan & debt calculator |
   | Ask your CFO | Ask Rekhon |
   | Rule RULE-STS v1.0 | (move into "How is this worked out?") |

4. **Wire the two new screens where people look for them:** Debts under Money, Taxes under Plan.

## 4 · Smaller fixes (quick wins)

| Law | Screen | Fix |
|-----|--------|-----|
| Selective Attention | Dashboard hero | Make "Ask your CFO" an outlined button with clear contrast on teal |
| Hick's | Onboarding step 5 | Primary "Next" full-width; "Skip for now" as a text link; Back in the top bar |
| Occam's Razor | Settings → Accent colour | Keep the 6 swatches; move the hex field behind "Custom colour…" |
| Pareto | Settings | Order by use: App lock & privacy → Appearance → Language → Data. Language is set once |
| Working Memory | Simulators | Clear the result when an input changes (the new tax screen already does this) |
| Doherty | Engine-backed cards | Show a skeleton placeholder within 400 ms instead of "Working out…" text |
| Cognitive Bias | Balances | No "+" on balances; keep ± only on transactions, where direction matters |
| Paradox of Active User | Welcome screen | Two short lines + two buttons ("Set up" / "Try with sample data"); the privacy pledge as a one-line link |

## 5 · Order of work

| Priority | Change | Effort | Laws it fixes |
|---|---|---|---|
| P1 | Empty-state buttons + setup checklist card | S | Flow, Zeigarnik, Goal-Gradient |
| P1 | Add-transaction reorder (fast paths top, pinned Save, details collapsed, undo message) | S | Fitts, Serial Position, Hick's, Jakob |
| P1 | Dashboard slimmed to hero + "Needs you" + This month; working behind "How is this worked out?" | M | Choice Overload, Hick's, Miller, Pareto, Cognitive Load |
| P2 | Reports tab becomes real reports; category editor moves | M | Jakob, Mental Model |
| P2 | Plain-language renames (table in §3.4) | S | Mental Model |
| P2 | Onboarding: progress bar, fewer steps, payoff ending | M | Goal-Gradient, Peak-End |
| P3 | Quick wins in §4 | S each | various |

S = under a day, M = 1–3 days. All of it is UI-layer work in `:feature:*` and `:app`; no engine,
repository or schema changes. Screenshot baselines will need re-recording for every screen touched.

## 6 · How to check it worked

The laws give direction; these numbers show whether the flow improved. All can be measured offline:

- **Taps to add a transaction:** ≤ 3 (already a CLAUDE.md target; add a Compose test that counts).
- **Time from install to first real Safe-to-Spend figure:** under 2 minutes, timed with 5 people.
- **Dashboard blocks on the first screen:** ≤ 5; everything else one tap away.
- **Empty states without an action:** 0 (a test can assert each empty-state composable has a button).
- **5-second test:** show the dashboard for 5 seconds, then ask "how much can you spend this
  month?". Target: 4 of 5 people answer correctly.

## 7 · Limits of this review

- Based on test renders with fixture data, not a running app or real users. Animations, keyboard
  behaviour and real loading times were not observed.
- Light theme at Pixel 5 size only; the dark and 200%-font renders exist but were not reviewed.
- The debt and tax screens built on 2026-11-28 are not wired into navigation yet, so they are
  covered only by the naming advice in §3.4.
