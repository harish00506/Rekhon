<!--
  Why:  CLAUDE.md §10 — one file per working session.
  What: v4 gets a third view built from the one edge list — a design-tool canvas holding every
        screen at once with the routes drawn between them, and the two findings that drawing it
        produced.
  Result: a reader can see why a third view exists beside the flow document and the prototype,
          what the build refuses to do, the five journeys that took a step the flow had no arrow
          for, and how those five arrows were then added.
  Changelog: 2026-10-24 — Created.
             2026-10-24 — §1b: the five arrows added to EDGES, and the two files that moved with it.
-->

# 2026-10-24 — The whole app on one canvas

**Branch:** `dev` (`7dfeda3`)
**Versions:** VERSION **unchanged** · versionCode **unchanged** · schema **unchanged** —
**no application code changed.** Nothing in `:app`, `:core:*`, `:domain:*`, `:data:*`, `:ml:*`,
`:feature:*`, `:sync:*`, `:widget` or `:lint` was touched, and no Gradle file was read or written.
The only code added is one Python builder and two web assets under `docs/design/redesign-v4/`.

**Asked for:** a prototype HTML of the v4 design laid out like a design tool's prototype view —
every page visible at once, with the connections between them drawn.

---

## 1 · Decisions this session

**A third view, not a third flow.** `v4-flow.html` already argues the routes as a table and a
drawn map, and `v4-prototype.html` already walks them one screen at a time. Neither answers *show
me all of it at once*, which is the first question anyone asks of a navigation proposal. The
decision was to add a view, not a document: `build_v4_canvas.py` imports `EDGES` from
`build_v4_flow.py` exactly as the prototype does, so three artefacts now state one flow and none of
them can drift. Nothing in `ai/`, the SRS or the app changed, so no ADR — this deviates from
nothing.

**The layout is the app's structure, not a graph algorithm.** A force-directed layout of 34 phone
frames produces something nobody can read, and the better layout is already written down: five
tabs, a gate in front of them, a button over all of them. `COLUMNS` places the groups by hand and
the geometry falls out of the column counts. The groups are stacked in six columns rather than laid
out in one strip because eight boxes side by side make a canvas 1.8× wider than it is tall, and a
screen is not — stacking the four short groups squares it up and the same *Fit* leaves every frame
noticeably larger.

**Two nodes that are not screens still get drawn.** The edge table names three kinds of source: a
screen title, a tab whose segment strip carries the tap (`"Plan"` → Budgets), and two things that
are not screens at all — *Open the app* and *The + button*. The prototype can drop the last two,
because a prototype starts somewhere. A canvas cannot: an arrow drawn from nowhere is not an arrow.
Both became pill nodes, so all 61 rows of the table are on the canvas and the count the page prints
is the count the flow document prints.

**The build refuses rather than drops.** A canvas that silently omits an arrow is worse than no
canvas, because it looks complete. `check()` fails the build on three things: a screen placed twice
or not at all, an edge endpoint that resolves to nothing, and a frame that would sit on the canvas
with no wire touching it. All three are the ways this file could quietly start lying.

**Connectors hold their weight at every zoom.** At *Fit* the canvas renders at ~16%, where a 2.4px
stroke becomes a third of a pixel. The strokes are `non-scaling-stroke`; the arrowheads, origin dots
and labels counter-scale through a `--iz` custom property the viewport keeps at `1/zoom`; and the
frame and section names divide by `--fz` so they stay readable on screen instead of shrinking to
three pixels — capped in world units so a name can never outgrow the band reserved for it. This is
what makes "see every page at once" worth more than a contact sheet.

### What drawing it turned up

**Five of the ten journeys take a step the edge table has no arrow for — not an undrawn one, a
missing one.** The flow document marks a route *drawn* or *proposed*; these five are neither,
because no row exists:

| Journey | The step with no arrow |
|---|---|
| Record what you just spent | Add transaction → Home |
| Clear a week of bank alerts | Bank-alert drafts → Transactions |
| Find out where the money went | Analysis → Transactions |
| Ask whether you can afford something | Purchase advisor → Assistant |
| Change what the app may do | Consents → Alerts |

Each is asserted in that journey's own prose — "Save returns you to the tab you were on",
"Confirmed drafts land in Transactions", "the filtered ledger is one more tap". A table read row by
row could never show this; the journey player surfaces it because it has to find an edge to light
and cannot.

**Then fixed, on request, later in the session — see §1b.**

### 1b · The five arrows, added

`EDGES` goes **61 → 66**, in `build_v4_flow.py`, which is the one place all three artefacts read.
Each was checked against the mockup before being marked, because `drawn = True` in this table means
*a v4 mockup draws the affordance* and nothing else:

| Arrow | Marked | Why |
|---|---|---|
| Add transaction → Home | **drawn** | `add.html` draws `<button class="btn">Save</button>` in the sticky bar — an explicit control |
| Bank-alert drafts → Transactions | **drawn** | `sms.html` draws a `Confirm` pill on each draft row |
| Analysis → Transactions | *proposed* | a bare category row, no control. Held to the same bar as the existing `Account → Transactions` row edge, which the table already marks proposed |
| Purchase advisor → Assistant | *proposed* | `advisor.html` draws three sticky buttons and none of them is this. The flow's own gap entry says the assistant has no way in, and it still has none drawn |
| Consents → Alerts | *proposed* | `consents.html` draws four consent rows with state pills and no link to the inbox |

**Marking three of them *proposed* rather than *drawn* is the point, not a hedge.** The arrow now
exists, so the journeys are walkable and the table stops contradicting its own prose; the
affordance still does not exist, and the dashed wire is what says so. Marking all five *drawn*
would have closed the gaps by asserting five controls that are not in any mockup.

Two further files had to move with it, or the change would have been half-made:

- **`build_v4_prototype.py`** — its `check()` only fails on a hook naming an edge the flow lacks,
  never the reverse, so five unhooked edges would have built silently and been reachable only from
  the panel beside the phone. Three hooks were added onto elements that exist (`Save`, `Confirm`,
  the `Dining out` row) and two `PROPOSALS` rows the prototype draws dashed and labels. Routes
  served go 49 + 6 → **52 + 8**, and the README's "every route is clickable" claim stays true.
- **`build_v4_flow.py`'s `GAPS`** — "the assistant has no way in" now has *two* proposed routes
  rather than one, and its resolution line says so, and says both are still proposals.

**Rebuilt all three:** `v4-flow.html` + `AI_Personal_CFO_v4_flow.pdf` (3.5 MB, ~23 pages),
`v4-prototype.html`, `v4-canvas.html`. **All ten journeys now walk end to end** — 0 of 10 with a
missing arrow, down from 5.

**`redesign-v4/README.md` and `docs/design/README.md` both said "54 arrows".** `v4-flow.html`,
generated from the table, says 61 — the prose was written before edges were added and never
re-read. Both corrected to 61, which is what the generator and this canvas now agree on.

### A browser bug worth writing down

`transform: … rotate(var(--r, 0deg))` computes to `none` in Chrome 154 when `--r` is undefined, so
the whole declaration is dropped rather than the fallback being used. Every origin dot and every
label — the nodes with no rotation of their own — silently collapsed onto the SVG's `0,0`, which is
invisible on a 6,138px canvas. The arrowheads looked right because they *do* set `--r`, which is
exactly why it survived the first visual check. Fixed by emitting `--r:0deg` on every node rather
than relying on the fallback, and verified by asserting that none of the 183 caps and labels
computes `transform: none`.

---

## 2 · Flow changed this session

**None.** No runtime call path changed: `FLOW.md` records how execution travels through the
application, and nothing in this session is reachable from `app.main` or any entry point it names.
The artefact is a document builder run by hand, like `build_v4_flow.py` and
`build_v4_prototype.py` before it, neither of which `FLOW.md` carries either.

The build-time chain, for the record:

`build_v4_canvas.py` → `v4_canvas_geometry` → `build_v4_flow.EDGES` → `Board` (places frames) →
`Wires` (sides, anchors, curves) → `check()` → `Page.render()` → `v4-canvas.html`

---

## 3 · Code changed this session

| Path | What it does now |
|---|---|
| `docs/design/redesign-v4/build_v4_canvas.py` | **New.** Composes the page: asks for the board and the wires, refuses the build on an unplaced screen, an unresolvable endpoint or a frame with no wire, and inlines the mockups, both stylesheets and both scripts into one file |
| `docs/design/redesign-v4/v4_canvas_geometry.py` | **New.** The vocabulary and the geometry: the group table, the layout constants, the two helpers that resolve an edge's prose endpoints, `Board` (36 nodes in 8 groups across 6 columns) and `Wires` (a side per end, anchors fanned along it, the SVG layer) |
| `docs/design/redesign-v4/canvas-src/canvas.css` | **New.** The dark editor shell — bar, layers rail, inspector, minimap, legend — plus the frame, group and wire styling, and the zoom-independent sizing that keeps strokes, caps and names readable at any zoom |
| `docs/design/redesign-v4/canvas-src/canvas.js` | **New.** `Viewport` (pan, zoom, fit, centre), `Selection` (lights the subgraph touching one frame) and `App`, which wires those to the three panels |
| `docs/design/redesign-v4/canvas-src/panels.js` | **New.** `Inspector` (names every route in and out), `Minimap`, `JourneyPlayer` (walks the ten journeys as highlighted paths). Inlined before `canvas.js`, which constructs all three |
| `docs/design/redesign-v4/v4-canvas.html` | **New, generated.** 183 KB, 36 frames, 61 wires, no server and no network. Do not hand-edit — it is rebuilt from the edge list |
| `docs/design/redesign-v4/build_v4_flow.py` | **`EDGES` 61 → 66** — the five arrows, two drawn and three proposed; the assistant gap's resolution line now names both proposed routes into it |
| `docs/design/redesign-v4/build_v4_prototype.py` | Three `HOOKS` (`add→home` on `Save`, `sms→txns` on `Confirm`, `analysis→txns` on the `Dining out` row) and two `PROPOSALS` (`advisor→ask`, `consents→alerts`), so all 63 screen-to-screen routes stay clickable |
| `docs/design/redesign-v4/v4-flow.html` · `docs/design/AI_Personal_CFO_v4_flow.pdf` | Regenerated — 66 edges, 43 drawn, 23 proposed |
| `docs/design/redesign-v4/v4-prototype.html` | Regenerated — 63 routes, 52 on a drawn element, 8 added, 2 in the menu, 1 from the header |
| `docs/design/redesign-v4/README.md` | Two rows for the canvas and its builder; "54 arrows" → 66; the prototype's served-route counts updated |
| `docs/design/README.md` | A row for the canvas; the same counts corrected |
| `DECISIONS.md` | Two approach rows, no ADR: the canvas and its finding, then the five arrows and why three stayed proposed |

**Rebuilding:** `python3 docs/design/redesign-v4/build_v4_canvas.py`

**Five files, none over 300 lines.** The builder was one file until the geometry pushed it to
513 and `canvas.js` to 502 — both over this project's 500-line limit. Split at the two real seams
rather than compressed: geometry does not know what HTML is, and the three side panels do not know
what a transform is. Rebuilt after each split and re-verified below; the output is unchanged.

**Checked:** the page was driven in headless Chrome, not read. Every one of the 36 frames selected
in turn lights exactly the edges the data says touch it (0 mismatches, 0 frames with no wire); the
two filters hide exactly 20 and 41 wires; all ten journeys load and step; 183 of 183 caps and
labels compute a real transform; console errors: none.
