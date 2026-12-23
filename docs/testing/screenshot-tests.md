<!--
  Why:  issue 12.3 — AC3 asks for the update flow to be documented, and AC1/AC2 for coverage of the
        design system and the critical screens with diffs gating merges.
  What: what is covered, how a diff blocks a merge, and how to re-record a baseline safely.
  Result: someone changing a screen knows what to run and what to look at before committing.
  Changelog: 2026-10-02 — Created for issue 12.3.
-->

# Screenshot tests

**This project has no emulator in CI.** Paparazzi renders Compose on the JVM, which is the only
reason any visual coverage exists here at all — and it means these renders are the **only** way anyone
sees what the UI actually looks like before it ships.

Verify everything with `./gradlew verifyPaparazziDebug`. It is part of `unitTests`, so a visual diff
**blocks a merge** like any other failing test, and it is a named step in CI.

---

## 1 · What is covered

| Module | Baselines | What it renders |
|---|---|---|
| `:app` | 4 | the app lock — locked, locked out |
| `:core:designsystem` | 8 | every component and both charts, as one gallery |
| `:feature:accounts` | 17 | accounts, account editor, holdings, allocation |
| `:feature:advisor` | 14 | the purchase advisor's three verdicts; both simulators |
| `:feature:budgets` | 5 | a planned month, suggestions, empty |
| `:feature:categories` | 4 | the taxonomy, the editor sheet |
| `:feature:chat` | 5 | an answered turn, a refusal, the opening |
| `:feature:dashboard` | 17 | loaded, empty, blurred, Hindi/Kannada/Tamil; the full order of operations |
| `:feature:emergencyfund` | 5 | part-funded, evidence open, essentials unknown |
| `:feature:goals` | 8 | the goals list with its waterfall; one goal's evidenced progress |
| `:feature:market` | 4 | a scored instrument, nothing to assess |
| `:feature:onboarding` | 5 | the welcome step (the privacy pledge) and quick setup |
| `:feature:settings` | 12 | settings, consents, erase |
| `:feature:tax` | 4 | tax regimes |
| `:feature:transactions` | 20 | add-transaction, the ledger, receipt review, bank-alert drafts |
| `:feature:owned` | 6 | loaded, empty, a repair answered, the add form |
| `:feature:vehicle` | 5 | a vehicle's predictions, empty |

**143 committed baselines across 17 modules — every screen in the app.** Issue 12.3 took the three
critical flows `CLAUDE.md` §4 names (add a transaction, onboarding, the purchase advisor);
ADR-0082 took the remaining twenty screens and the lock screen, which ADR-0066 had deferred. The
pictures are also what `docs/screens/SCREENS.md` is built from, so the screens document cannot go
stale without this gate going red.

Every screen gets **light, dark and 200% font**, because each catches something different:

- **Dark** proves the screen is genuinely themed rather than a light render on a dark surface. A colour
  silently falling back to a default looks fine until you see the two side by side.
- **200%** is the accessibility case the Definition of Done asks for, and it is the one that finds real
  bugs — see §4.

## 2 · Re-recording a baseline

When you change a screen on purpose, its baseline is now wrong and the build is red. Re-record:

```bash
./gradlew :feature:advisor:recordPaparazziDebug     # the module you changed
./gradlew verifyPaparazziDebug                      # confirm everything else still matches
```

Then **look at the images** before committing:

```bash
git diff --stat -- '*/snapshots/*'   # which baselines moved
git status -- '*/snapshots/*'
```

### The rule that matters

**A re-recorded baseline is not a passing test — it is a new claim about what the app looks like.**
`recordPaparazziDebug` makes any diff disappear, including one you did not intend, so recording to go
green is the screenshot equivalent of deleting a failing assertion.

- Open the changed PNGs and look at them. If you cannot say *why* each pixel moved, do not commit it.
- Re-record **only the module you changed.** A run across all five sweeps up unrelated drift.
- Commit the baselines **with the code change that caused them**, never in a follow-up commit. A
  baseline diff separated from its cause cannot be reviewed.
- If a baseline changes and you did not touch that screen, that is a finding — a shared token or a
  component moved. Investigate before recording.

### Why recording is not automatic

Same argument as the golden-file harness (ADR-0064): a flag that refreshed baselines on every run would
make every screenshot test pass for ever, agreeing with whatever the UI had become. The diff **is** the
review.

## 3 · Adding a screen

1. Apply the plugin in that module: `alias(libs.plugins.paparazzi)`. It is deliberately **not** in the
   feature convention plugin — only modules that need it pay the build cost.
2. Write the test against the **stateless** `*Content` composable, never the `hiltViewModel()` one.
3. **Do not wrap it in a `Column` or add padding.** Every `*Content` in this app already applies its
   own; wrapping renders a screen the app never draws. The dashboard's test records the day that
   happened — every baseline was at double the real padding.
4. Pin the theme (`android:Theme.Material.Light.NoActionBar`). The renderer's platform version decides
   the pixels, so leaving it floating makes baselines change under an unrelated SDK update — a diff
   nobody caused and nobody can review.
5. Cover light, dark and `fontScale = 2.0f`.
6. `recordPaparazziDebug`, **look at the images**, and commit them with the test.

### If the render dies with "Failed to init Bridge"

Robolectric and layoutlib each bring their own `android.*` runtime, and in a shared test JVM
whichever initialises first wins. A module with enough Robolectric tests will always get there
first, and Paparazzi's session then fails to start — followed by `UninitializedPropertyAccessException`
on every later snapshot in the class, which is the symptom rather than the cause.

`:app` hits this and sets `forkEvery = 1` so each test class gets its own JVM (ADR-0082 §4). It costs
that module about a minute. The feature modules are smaller and do not collide — today.

## 4 · What this has actually caught

- **Issue 12.3, the advisor at 200% font:** the "Urgent" chip broke mid-word across three lines —
  `Ur` / `ge` / `nt` — because the chips sat in a fixed `Row` that squeezed the last one instead of
  wrapping. Fixed with `FlowRow` (the same idiom `:feature:budgets` already used), and the fix is
  visible in the re-recorded baseline. No unit test could have seen it.
- **Issue 5.1, the dashboard harness:** a wrapping `Column` in the test meant every baseline rendered
  at double the real padding — a picture of a screen the app never drew. Found by review.
- **Issue 10.8:** the Hindi, Kannada and Tamil dashboards are only ever seen here.
