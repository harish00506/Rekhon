<!--
  Why:  CLAUDE.md §10 — one file per working session.
  What: the user-flow document — the app's navigation map written for somebody who has never
        opened it, with the picture generated from the table so the two cannot disagree.
  Result: a reader can see where the map came from, why it is derived rather than drawn, and the
          six things that reading the navigation graph end to end turned up.
  Changelog: 2026-10-17 — Created.
-->

# 2026-10-17 — Who goes where

**Branch:** `dev` (`7dfeda3`)
**Versions:** VERSION **0.13.10 unchanged** · versionCode **74 unchanged** · schema **unchanged** —
**no application code changed.** This session added two documents and the script that builds one of
them; nothing in `:app`, `:core:*`, `:domain:*` or `:feature:*` was touched.

**Asked for:** a user flow — which screen the user goes to from which — for somebody who does not
know the app.

---

## 1 · Decisions this session

**The map is read off the navigation graph, not off the screens.** `SCREENS.md` already says what
every screen shows; what nothing said was how anyone reaches it. Both answers exist in the code —
`CfoRoute.kt` names the destinations and `CfoNavHost.kt` wires the edges — so every row of the map
is a line of Kotlin, and every tap in it is the string from that feature's `strings.xml` rather
than a label invented for the document. A map written from memory of the app would have been
plausible and wrong in about four places; the two that surprised me are below.

**The table is the source and the picture is derived.** The document holds one table of 32 rows —
*from · what the user taps · to* — and `build_user_flow_pdf.py` draws `flow/map.svg` from exactly
those rows. A hand-drawn diagram beside a hand-written table is two copies of the same claim, and
this repository has found that failure mode five times in other places. The build also refuses two
specific ways the file could go quietly wrong: a screen routed to but never written up, and a
screen written up that nothing routes to. Both raise, and `test_doc_builders.py` tests that they do.

**The drawing states the app's shape rather than discovering it.** Auto-layout on 27 nodes produces
something nobody can follow. The shape here is known — a spine into a hub, a shelf of twelve, a few
leaves, one lane floating above everything — so the SVG is five bands that say so, each filled from
its own bucket of the table. The **+** button gets its own band because it genuinely belongs to no
screen; the three sideways links get theirs because a tree would hide the best part of the design.

**One renderer, two documents.** `build_screens_pdf.py` already had the Markdown subset this needed,
so it gained one line form (`*Flow:*`, a journey strip) and one fix (a wrapped list item keeps its
bullet, and any emphasis that straddles the break keeps its closing mark). `SCREENS.pdf` rebuilds to
the same 31 pages and 8.2 MB either way. The alternative was a second parser to drift from the first.

**Six findings, none of them fixed here.** Reading the graph end to end turned up things worth
recording, and the brief was a document, not a change:

1. All three notifications open the app rather than the screen they name; the budget alert says
   groceries will overshoot and then lands the reader on the dashboard. The routes are already
   typed — this is a deep link that was never added.
2. The home-screen widget does the same, by opening the launcher intent.
3. The category editor is reachable only from the transaction list. `CfoRoute.Categories`'s own note
   says FR-SET-001 files it under Settings and that the entry point would move; it has not.
4. Receipt review and bank-alert drafts can only be reached *through* the typed capture form, so
   clearing a week of bank alerts begins by opening a form for typing a payment in by hand.
5. The **+** button's own doc comment claims it appears on four screens. The code shows it on every
   screen except onboarding and the capture form — including the erase page and the consents page.
   The code and the comment disagree; the code is what ships.
6. The dashboard carries twelve navigation links in one stack — the "shelf of links" the design
   language exists to remove, and what all three redesign proposals replace.

---

## 2 · Flow changed this session

None. No runtime call path was touched, which is why `FLOW.md` is unchanged.

What this adds is the *other* kind of flow, and the distinction is worth keeping sharp:
`FLOW.md` is how **execution** travels — what runs when something happens. `USER_FLOW.md` is how
the **user** travels — what they see when they tap. A new route changes both files, for different
reasons.

**The rule this document needs, stated where it will be read:** change navigation, change
`USER_FLOW.md` in the same commit. It is agent-followed, not build-enforced — the generator checks
that the table and the document agree with each other, and cannot check either against
`CfoNavHost.kt`. §10's honesty applies: nothing in Gradle fails if somebody skips it.

---

## 3 · Code changed this session

| Path | What it does now |
|------|------------------|
| `docs/screens/USER_FLOW.md` (new) | **the deliverable** — the map table, all 25 screens one at a time (arrive from · leave to · Back), twelve journeys end to end, the six findings, and what the three proposals would change |
| `docs/screens/USER_FLOW.pdf` (new) | 24 pages, 3.6 MB — the same document as one file to send |
| `docs/screens/flow/map.svg` (new) | the whole app on one page, **generated** from the table; do not hand-edit |
| `docs/screens/build_user_flow_pdf.py` (new) | parses the table, sorts 32 edges into five buckets, draws the map, prints the PDF; exits 1 when the table and the sections disagree |
| `docs/screens/test_doc_builders.py` (new) | 14 tests — the bucketing, both refusals, that the picture names every screen and invents none, and the renderer's two additions |
| `docs/screens/build_screens_pdf.py` | `*Flow:*` renders a journey strip; a wrapped list item keeps its bullet. `SCREENS.pdf` rebuilds to the same 31 pages and 8.2 MB |
| `docs/screens/README.md` | names `USER_FLOW.md`, says the picture is drawn from the table, and states the same-commit rule |
| `docs/design/README.md` | links the map as the baseline the three proposals argue with |
