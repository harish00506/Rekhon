/-
  Machine-checked proofs of the app's balance, split and lock rules (Lean 4, no libraries).

  Why:  a test shows a rule holds for the cases someone thought of. These hold for every amount,
        every date and any number of transactions.
  How:  each definition below is a hand copy of the Kotlin or SQL named beside it. Lean proves the
        copy. It does not read the Kotlin, so a change there must be made here too.
  Run:  lean proofs/Cfo.lean      (silence, apart from the axiom list, means every proof holds)

  Days are whole numbers: ISO `yyyy-MM-dd` strings sort in the same order as the days they name.
  Money is a whole number of paise. Kotlin's `Money` throws on overflow instead of wrapping, so a
  figure the app does produce is the exact one used here.
  Changelog: 2026-12-25 — Created.
-/

/-! ## 1. Balances (ADR-0092): `Daos.kt` MOVEMENT_AS_OF, MOVEMENT_ALL; `StatedBalance.kt` -/

/-- A live transaction. Soft-deleted ones are filtered out before the sum. -/
structure Txn where
  booked : Int
  amount : Int

/-- The amount if `c` holds, else nothing: SQL's `CASE WHEN c THEN amount ELSE 0 END`. -/
def when_ (c : Prop) [Decidable c] (x : Int) : Int := if c then x else 0

/-- What the stated day takes out. `none` is a NULL column: the comparison is NULL, so zero. -/
def inside (stated : Option Int) (t : Txn) : Int :=
  match stated with
  | some s => when_ (t.booked < s) t.amount
  | none => 0

/-- One row's contribution to MOVEMENT_AS_OF. -/
def counted (asOf : Int) (stated : Option Int) (t : Txn) : Int :=
  when_ (t.booked ≤ asOf) t.amount - inside stated t

/-- MOVEMENT_AS_OF: the sum over an account's live rows, zero when there are none. -/
def movement (asOf : Int) (stated : Option Int) : List Txn → Int
  | [] => 0
  | t :: ts => counted asOf stated t + movement asOf stated ts

/-- What every screen shows: `AccountWithBalance.held()`. -/
def balance (opening asOf : Int) (stated : Option Int) (txs : List Txn) : Int :=
  opening + movement asOf stated txs

theorem movement_append (d : Int) (s : Option Int) (xs ys : List Txn) :
    movement d s (xs ++ ys) = movement d s xs + movement d s ys := by
  induction xs with
  | nil => simp [movement]
  | cons t ts ih => simp only [List.cons_append, movement, ih]; omega

/-- The order in which transactions arrive never changes a balance. -/
theorem order_does_not_matter {xs ys : List Txn} (h : xs.Perm ys) (o d : Int) (s : Option Int) :
    balance o d s xs = balance o d s ys := by
  have : movement d s xs = movement d s ys := by
    induction h with
    | nil => rfl
    | cons _ _ ih => simp only [movement, ih]
    | swap _ _ _ => simp only [movement]; omega
    | trans _ _ a b => exact a.trans b
  simp only [balance, this]

/-- A transaction dated before the stated day never moves the balance. -/
theorem older_transaction_is_ignored (o d s : Int) (t : Txn) (txs : List Txn)
    (hs : s ≤ d) (ht : t.booked < s) :
    balance o d (some s) (t :: txs) = balance o d (some s) txs := by
  have : t.booked ≤ d := by omega
  simp [balance, movement, counted, inside, when_, ht, this]

/-- One dated from the stated day up to today moves it by exactly its amount. -/
theorem newer_transaction_counts_once (o d s : Int) (t : Txn) (txs : List Txn)
    (h1 : s ≤ t.booked) (h2 : t.booked ≤ d) :
    balance o d (some s) (t :: txs) = balance o d (some s) txs + t.amount := by
  have : ¬ t.booked < s := by omega
  simp [balance, movement, counted, inside, when_, this, h2]; omega

/-- A scheduled one, dated after today, does not move today's balance. -/
theorem future_transaction_waits (o d s : Int) (t : Txn) (txs : List Txn)
    (hs : s ≤ d) (ht : d < t.booked) :
    balance o d (some s) (t :: txs) = balance o d (some s) txs := by
  have a : ¬ t.booked ≤ d := by omega
  have b : ¬ t.booked < s := by omega
  simp [balance, movement, counted, inside, when_, a, b]

/-- Whatever older transactions are imported later, a new account still shows the typed amount. -/
theorem typed_balance_survives_import (typed d s : Int) (hs : s ≤ d) (txs : List Txn)
    (old : ∀ t ∈ txs, t.booked < s) : balance typed d (some s) txs = typed := by
  induction txs with
  | nil => simp [balance, movement]
  | cons t ts ih =>
    rw [older_transaction_is_ignored _ _ _ _ _ hs (old t (by simp))]
    exact ih fun u hu => old u (by simp [hu])

/-- The total booked after day `a`, up to and including day `b`. -/
def bookedBetween (a b : Int) : List Txn → Int
  | [] => 0
  | t :: ts => when_ (a < t.booked ∧ t.booked ≤ b) t.amount + bookedBetween a b ts

/-- History adds up, before and after the stated day: two days differ by what was booked between. -/
theorem history_is_consistent (o a b : Int) (s : Option Int) (h : a ≤ b) (txs : List Txn) :
    balance o b s txs = balance o a s txs + bookedBetween a b txs := by
  have : movement b s txs = movement a s txs + bookedBetween a b txs := by
    induction txs with
    | nil => rfl
    | cons t ts ih =>
      simp only [movement, bookedBetween, counted, when_, ih]
      split <;> split <;> split <;> omega
  simp only [balance, this]; omega

/-- `AccountDraft.statedOn`: the draft's day, or today when it has none. `none` is also "no date". -/
def statedOn (chosen : Option Int) (today : Int) : Int :=
  match chosen with
  | some d => min d today
  | none => today

/-- A balance is never stored against a day still to come. -/
theorem stated_day_is_never_future (c : Option Int) (today : Int) : statedOn c today ≤ today := by
  cases c <;> simp [statedOn] <;> omega

/-! ### Editing and correcting: `writeAdjustment`, `writeAccountEdit` -/

/-- `writeAdjustment`: a row booked today for the difference, or none when it is zero. -/
def adjust (o today : Int) (s : Option Int) (typed : Int) (txs : List Txn) : List Txn :=
  if typed - balance o today s txs = 0 then txs
  else ⟨today, typed - balance o today s txs⟩ :: txs

/-- A stored day is NULL or not after today. `statedOn` establishes it. -/
def NotFuture (s : Option Int) (today : Int) : Prop := ∀ d, s = some d → d ≤ today

/-- "Correct balance" always ends on the amount typed. -/
theorem correction_shows_typed (o today typed : Int) (s : Option Int) (txs : List Txn)
    (hs : NotFuture s today) : balance o today s (adjust o today s typed txs) = typed := by
  unfold adjust
  split
  · omega
  · cases s with
    | none => simp [balance, movement, counted, inside, when_]; omega
    | some d =>
      have : ¬ today < d := by have := hs d rfl; omega
      simp [balance, movement, counted, inside, when_, this]; omega

/-- The rule until 2026-12-25 corrected in place when the *total* was zero. It was wrong:
    ₹500 in yesterday, ₹500 out today, ₹12,000 typed, ₹11,500 shown. -/
theorem old_edit_rule_was_wrong : ∃ (today typed : Int) (s : Option Int) (txs : List Txn),
    NotFuture s today ∧ movement today s txs = 0 ∧ balance typed today (some today) txs ≠ typed :=
  ⟨25, 1200000, some 20, [⟨24, 50000⟩, ⟨25, -50000⟩],
    fun d h => by cases h; decide, by decide, by decide⟩

/-- `hasMovedSinceStated`, for one row. -/
def hasMoved (today : Int) (s : Option Int) (t : Txn) : Prop :=
  t.booked ≤ today ∧ (s = none ∨ (∃ d, s = some d ∧ d ≤ t.booked) ∨ t.booked = today)

/-- `writeAccountEdit` with a balance typed: in place when no row has moved it, else an adjustment.
    The result is the new opening balance, stated day and rows. -/
noncomputable def edit (o today : Int) (s : Option Int) (typed : Int) (txs : List Txn) :
    Int × Option Int × List Txn :=
  open Classical in
  if typed = balance o today s txs then (o, s, txs)
  else if ∃ t ∈ txs, hasMoved today s t then (o, s, adjust o today s typed txs)
  else (typed, some today, txs)

/-- With no row that has moved it, restating the balance as of today leaves nothing on top. -/
theorem nothing_left_on_top (today : Int) (s : Option Int) (txs : List Txn)
    (h : ∀ t ∈ txs, ¬ hasMoved today s t) : movement today (some today) txs = 0 := by
  induction txs with
  | nil => rfl
  | cons t ts ih =>
    have rest := ih fun u hu => h u (by simp [hu])
    have ht : t.booked ≠ today := fun e => h t (by simp) ⟨by omega, Or.inr (Or.inr e)⟩
    simp only [movement, counted, inside, when_, rest]
    split <;> split <;> omega

/-- **Editing a balance always ends on the amount typed**, whatever is recorded. -/
theorem edit_shows_typed (o today typed : Int) (s : Option Int) (txs : List Txn)
    (hs : NotFuture s today) :
    balance (edit o today s typed txs).1 today (edit o today s typed txs).2.1
      (edit o today s typed txs).2.2 = typed := by
  unfold edit
  split
  · rename_i h; exact h.symm
  · split
    · exact correction_shows_typed o today typed s txs hs
    · rename_i none_moved
      have := nothing_left_on_top today s txs fun t ht hm => none_moved ⟨t, ht, hm⟩
      simp [balance, this]

/-- `findEarliestStaleDay` misses nothing: a row that affects day `d` satisfies its condition. -/
theorem stale_day_check_is_complete (d : Int) (s : Option Int) (t : Txn)
    (h : counted d s t ≠ 0) : t.booked ≤ d ∨ ∃ x, s = some x ∧ t.booked < x := by
  by_cases a : t.booked ≤ d
  · exact Or.inl a
  · cases s with
    | none => simp [counted, inside, when_, a] at h
    | some x =>
      by_cases b : t.booked < x
      · exact Or.inr ⟨x, rfl, b⟩
      · simp [counted, inside, when_, a, b] at h

/-- MOVEMENT_ALL, which fills the cached column. -/
def movementAll (s : Option Int) : List Txn → Int
  | [] => 0
  | t :: ts => (t.amount - inside s t) + movementAll s ts

/-- A fresh cache agrees with the screens when nothing is scheduled for later. -/
theorem cache_agrees_without_scheduled_rows (d : Int) (s : Option Int) (txs : List Txn)
    (h : ∀ t ∈ txs, t.booked ≤ d) : movementAll s txs = movement d s txs := by
  induction txs with
  | nil => rfl
  | cons t ts ih =>
    have := h t (by simp)
    simp [movementAll, movement, counted, when_, this, ih fun u hu => h u (by simp [hu])]

/-- With one scheduled, it does not. So no figure may be read from the cache: see `held()`. -/
theorem cache_is_wrong_with_scheduled_rows : ∃ (d : Int) (s : Option Int) (txs : List Txn),
    NotFuture s d ∧ movementAll s txs ≠ movement d s txs :=
  ⟨25, some 20, [⟨30, -50000⟩], fun x h => by cases h; decide, by decide⟩

/-- The debt sentence (`OwedChange`): stored `b`, `p` typed as owed. It says "you now owe p", and
    its "less" is exactly the drop in what is owed. A debt is stored below zero. -/
theorem debt_sentence_is_true (b p : Int) :
    let before := -b; let less := -p - b
    before - less = p ∧ less = before - p := by
  constructor <;> omega

/-! ## 2. Splitting an amount: `Money.allocate`, `Money.split` -/

/-- Adds `step` to the first `k` shares. Kotlin walks them largest loss first; the theorems hold for
    any order, and the total does not depend on it. -/
def handOut (step : Int) : Nat → List Int → List Int
  | 0, xs => xs
  | _ + 1, [] => []
  | k + 1, x :: xs => (x + step) :: handOut step k xs

theorem handOut_sum (step : Int) (xs : List Int) : ∀ k, k ≤ xs.length →
    (handOut step k xs).sum = xs.sum + step * k := by
  induction xs with
  | nil => intro k h; have : k = 0 := by simpa using h
           subst this; simp [handOut]
  | cons x xs ih =>
    intro k h
    cases k with
    | zero => simp [handOut]
    | succ k =>
      have := ih k (by simpa using h)
      simp only [handOut, List.sum_cons, this, Int.natCast_succ, Int.mul_add]; omega

/-- The shares before the spare paise: `minor * weight / total`, truncated as Kotlin's `Long` does. -/
def truncated (m W : Int) (ws : List Int) : List Int := ws.map fun w => (m * w).tdiv W

/-- What truncation loses is less than one paise a share. -/
theorem lost_is_small (m W : Int) (hW : 0 < W) (ws : List Int) :
    let lost := m * ws.sum - W * (truncated m W ws).sum
    lost ≤ W * ws.length ∧ -lost ≤ W * ws.length := by
  induction ws with
  | nil => simp [truncated]
  | cons w ws ih =>
    simp only [truncated, List.map_cons, List.sum_cons, List.length_cons, Int.natCast_succ,
      Int.mul_add, Int.mul_one] at ih ⊢
    have split := Int.mul_tdiv_add_tmod (m * w) W
    have hi : (m * w).tmod W < W := Int.tmod_lt_of_pos _ hW
    have lo : -W < (m * w).tmod W := by
      have := Int.tmod_lt_of_pos (-(m * w)) hW
      rw [Int.neg_tmod] at this; omega
    omega

/-- `Money.allocate`. -/
def allocate (m : Int) (ws : List Int) : List Int :=
  let shares := truncated m ws.sum ws
  let r := m - shares.sum
  handOut (if r < 0 then -1 else 1) r.natAbs shares

/-- **A split always adds up to the paise**, for any amount, refunds included, and any weights. -/
theorem split_adds_up (m : Int) (ws : List Int) (hW : 0 < ws.sum) :
    (allocate m ws).sum = m := by
  have hl := lost_is_small m ws.sum hW ws
  simp only at hl
  have len : (truncated m ws.sum ws).length = ws.length := by simp [truncated]
  have fac : m * ws.sum - ws.sum * (truncated m ws.sum ws).sum
      = ws.sum * (m - (truncated m ws.sum ws).sum) := by
    rw [Int.mul_sub, Int.mul_comm m]
  rw [fac, ← Int.mul_neg] at hl
  have a := Int.le_of_mul_le_mul_left hl.1 hW
  have b := Int.le_of_mul_le_mul_left hl.2 hW
  unfold allocate
  simp only
  rw [handOut_sum _ _ _ (by rw [len]; omega)]
  split <;> omega

theorem handOut_mem (step q : Int) (xs : List Int) (h : ∀ x ∈ xs, x = q) : ∀ k,
    ∀ y ∈ handOut step k xs, y = q ∨ y = q + step := by
  induction xs with
  | nil => intro k; cases k <;> simp [handOut]
  | cons x xs ih =>
    intro k y hy
    have hx := h x (by simp)
    have hxs : ∀ u ∈ xs, u = q := fun u hu => h u (by simp [hu])
    cases k with
    | zero => exact Or.inl (h y hy)
    | succ k =>
      simp only [handOut, List.mem_cons] at hy
      rcases hy with e | hy
      · right; omega
      · exact ih hxs k y hy

/-- **An equal split is fair**: any two parts differ by at most one paise. -/
theorem equal_split_is_fair (m : Int) (n : Nat) (x y : Int)
    (hx : x ∈ allocate m (List.replicate n 1)) (hy : y ∈ allocate m (List.replicate n 1)) :
    x - y ≤ 1 ∧ y - x ≤ 1 := by
  unfold allocate at hx hy
  simp only at hx hy
  have same : ∀ u ∈ truncated m (List.replicate n (1 : Int)).sum (List.replicate n 1),
      u = (m * 1).tdiv (List.replicate n (1 : Int)).sum := by
    intro u hu
    simp only [truncated, List.mem_map] at hu
    obtain ⟨w, hw, e⟩ := hu
    rw [← e, (List.mem_replicate.mp hw).2]
  have a := handOut_mem _ _ _ same _ x hx
  have b := handOut_mem _ _ _ same _ y hy
  split at a <;> split at b <;> omega

/-! ## 3. First run: `findAccountProblems`, `persistFirstAccount` -/

/-- What Finish does with the account step. -/
inductive Finish where
  | refused
  | noAccount
  | created (balance : Option Int)

/-- `parsed` is `MoneyFormatter.parse` of the typed text, `none` when it is unreadable. -/
def finish (nameBlank balanceBlank : Bool) (parsed : Option Int) : Finish :=
  if !balanceBlank && (nameBlank || parsed.isNone) then .refused
  else if nameBlank then .noAccount
  else .created (if balanceBlank then none else parsed)

/-- A typed balance is never dropped in silence: it is stored exactly, or Finish refuses. -/
theorem typed_balance_is_never_dropped (nameBlank : Bool) (parsed : Option Int) :
    finish nameBlank false parsed = .refused ∨
      ∃ x, parsed = some x ∧ finish nameBlank false parsed = .created (some x) := by
  cases nameBlank <;> cases parsed <;> simp [finish]

/-! ## 4. The lock: `AppLockViewModel.toUiState`, `LockoutPolicy` -/

inductive Status where
  | locked | unlocked | checking
  deriving DecidableEq

/-- `stored` is `none` when the lock's settings could not be read; otherwise whether it is on. -/
def status (stored : Option Bool) (sessionOpen : Bool) : Status :=
  match stored with
  | none => .locked
  | some enabled => if sessionOpen then .unlocked else if !enabled then .checking else .locked

/-- The app's content shows only in an open session whose settings could be read. -/
theorem content_needs_an_open_session (st : Option Bool) (sessionOpen : Bool) :
    status st sessionOpen = .unlocked ↔ sessionOpen = true ∧ st.isSome := by
  cases st with
  | none => simp [status]
  | some e => cases e <;> cases sessionOpen <;> simp [status]

/-- The wait after `n` wrong PINs, in milliseconds; `none` is no wait. -/
def wait (n : Nat) : Option Nat :=
  if n < 5 then none else some (min (30000 * 2 ^ min (n - 5) 20) 3600000)

theorem four_wrong_pins_are_free (n : Nat) (h : n < 5) : wait n = none := by simp [wait, h]

/-- From the fifth on there is always a wait, from 30 seconds up to an hour. -/
theorem fifth_wrong_pin_costs (n : Nat) (h : 5 ≤ n) :
    ∃ ms, wait n = some ms ∧ 30000 ≤ ms ∧ ms ≤ 3600000 := by
  have p : 1 ≤ 2 ^ min (n - 5) 20 := Nat.one_le_two_pow
  exact ⟨min (30000 * 2 ^ min (n - 5) 20) 3600000, by simp [wait, Nat.not_lt.mpr h],
    by omega, by omega⟩

/-- Another wrong PIN never shortens it. -/
theorem wait_never_shrinks (a b x y : Nat) (h : a ≤ b) (ha : wait a = some x)
    (hb : wait b = some y) : x ≤ y := by
  unfold wait at ha hb
  split at ha <;> simp at ha
  split at hb <;> simp at hb
  have p : 2 ^ min (a - 5) 20 ≤ 2 ^ min (b - 5) 20 := Nat.pow_le_pow_right (by omega) (by omega)
  omega

/-- The shift cannot overflow a `Long`. -/
theorem wait_fits : 30000 * 2 ^ 20 < 2 ^ 63 := by decide

/-! ## 5. Notification taps: `OpenTarget`, `OpenTargetViewModel`, `OpenRequestedScreen` -/

inductive Target where
  | home | budgets | accounts | goals | owned
  deriving DecidableEq

/-- `pending` waits for the graph; `shown` is what a tap opened; no graph exists while locked. -/
structure App where
  isOpen : Bool
  pending : Option Target
  shown : Option Target

inductive Event where
  | tap (t : Target)
  | lock
  | unlock
  | frame    -- the graph composes and navigates to what is pending
  | settled  -- the target has stayed on screen for a second

def next (a : App) : Event → App
  | .tap t => { a with pending := some t }
  | .lock => { a with isOpen := false, shown := none }
  | .unlock => { a with isOpen := true }
  | .frame => if a.isOpen && a.pending.isSome then { a with shown := a.pending } else a
  | .settled => if a.isOpen && a.shown == a.pending then { a with pending := none } else a

def run (a : App) (es : List Event) : App := es.foldl next a

/-- **No tap shows a screen while the app is locked**, in any order of events. -/
theorem no_screen_while_locked (es : List Event) (a : App)
    (h : a.isOpen = false → a.shown = none) :
    (run a es).isOpen = false → (run a es).shown = none := by
  induction es generalizing a with
  | nil => exact h
  | cons e es ih =>
    apply ih
    cases e with
    | tap t => exact h
    | lock => intro _; rfl
    | unlock => intro c; simp [next] at c
    | frame => cases o : a.isOpen <;> simp_all [next]; split <;> simp_all
    | settled => cases o : a.isOpen <;> simp_all [next]; split <;> simp_all

/-- Locking, unlocking and drawing never lose a tap that has not settled. -/
theorem tap_is_not_lost (t : Target) (es : List Event) (a : App) (h : a.pending = some t)
    (he : ∀ e ∈ es, e = .lock ∨ e = .unlock ∨ e = .frame) : (run a es).pending = some t := by
  induction es generalizing a with
  | nil => exact h
  | cons e es ih =>
    refine ih (next a e) ?_ fun x hx => he x (by simp [hx])
    rcases he e (by simp) with e | e | e <;> subst e <;> simp [next, h]
    split <;> simp [h]

/-- So after any number of locks, the next unlock opens the screen that was tapped. -/
theorem tap_opens_after_unlock (t : Target) (es : List Event) (a : App) (h : a.pending = some t)
    (he : ∀ e ∈ es, e = .lock ∨ e = .unlock ∨ e = .frame) :
    (run (run a es) [.unlock, .frame]).shown = some t := by
  have := tap_is_not_lost t es a h he
  simp [run, next] at this ⊢
  simp [this]

/-! ## What the proofs rest on: Lean's own axioms only, and no `sorryAx` (an unfinished proof). -/
#print axioms order_does_not_matter
#print axioms typed_balance_survives_import
#print axioms history_is_consistent
#print axioms correction_shows_typed
#print axioms edit_shows_typed
#print axioms stale_day_check_is_complete
#print axioms split_adds_up
#print axioms equal_split_is_fair
#print axioms typed_balance_is_never_dropped
#print axioms content_needs_an_open_session
#print axioms wait_never_shrinks
#print axioms no_screen_while_locked
#print axioms tap_opens_after_unlock
