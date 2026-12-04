# The documents about this project

| File | What it is |
|------|------------|
| [`SCREENS.md`](SCREENS.md) | **Every screen, with a render that cannot go stale** — built from the committed Paparazzi baselines, so a screen that stops matching its picture turns the build red (ADR-0082) |
| [`SCREENS.pdf`](SCREENS.pdf) | the same document as one file to send or print — 31 pages, every one of the 115 renders in it, built from `SCREENS.md` by `build_screens_pdf.py` |
| [`USER_FLOW.md`](USER_FLOW.md) | **Who goes where** — the app's map: which screen leads to which, what the user taps to get there, and what Back does. Written for somebody who has never opened the app |
| [`USER_FLOW.pdf`](USER_FLOW.pdf) | the same document as one file — 24 pages, the map, all 25 screens and twelve journeys end to end, built by `build_user_flow_pdf.py` |
| [`../AI_Personal_CFO_screens.pdf`](../AI_Personal_CFO_screens.pdf) | 51 pages — every screen, with the engine and rules behind each figure |
| [`../AI_Personal_CFO_story.pdf`](../AI_Personal_CFO_story.pdf) | 38 pages — the pitch, the method, the build story, one page per stakeholder, and the decisions still open |

`SCREENS.md` is written by hand beside the baselines it embeds, and
`python3 docs/screens/build_screens_pdf.py` prints it to `SCREENS.pdf` — it needs `magick` and
`google-chrome`, and reads nothing but the Markdown and the committed PNGs, so the PDF is a
rendering of the checked document rather than a second copy that drifts.

`build_pdf.py` composes the older screens PDF and `build_story_pdf.py` the story PDF; both read
`shots/`, the uncommitted device captures.

## The map — and the one rule that keeps it true

[`USER_FLOW.md`](USER_FLOW.md) answers the question `SCREENS.md` does not: not *what is on this
screen* but *how does anybody get to it*. Every row of its map table is read off `CfoRoute.kt` and
`CfoNavHost.kt`, and every tap is quoted from the feature module's own `strings.xml`.

**The table is the source and [`flow/map.svg`](flow/map.svg) is drawn from it**, so the picture
cannot disagree with the words. The build also refuses to print a document where a screen is routed
to but never written up, or written up and routed to by nothing — the two ways this file could
quietly become wrong.

```bash
python3 docs/screens/build_user_flow_pdf.py     # redraws the map, reprints the PDF
python3 docs/screens/test_doc_builders.py       # the checks behind both builders
```

What neither can notice is a route added to `CfoNavHost.kt` and never written down. **Change
navigation, change `USER_FLOW.md` in the same commit** — the rule `FLOW.md` has for call paths,
for the same reason. `FLOW.md` is how execution travels; this is how the user travels.

## The screen-by-screen guide

[`../AI_Personal_CFO_screens.pdf`](../AI_Personal_CFO_screens.pdf) is a 51-page walk through every
screen in the app: the screenshot, what the screen is for, and the engine and rule IDs that produced
its numbers. It was written for someone who has not run the app — a reviewer, a new contributor, or
anyone being shown what this thing actually does.

**Why it is a rendered PDF and not Markdown:** the point of the document is the screens themselves.
A reader needs the picture and the explanation side by side on one page, and needs it to survive
being emailed.

## Rebuilding it

`build_pdf.py` composes the pages with ImageMagick (`magick`) and the DejaVu fonts. It reads
`shots/<name>.png` — the device screenshots, which are **not** committed: 50 phone PNGs are ~11 MB
of binary, and they go stale the moment a screen changes. Capture a fresh set instead.

```bash
# 1. boot the emulator and install the app
~/Android/Sdk/emulator/emulator -avd CfoTest -no-snapshot-save -no-boot-anim &
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 2. drive the app, capturing each screen you want
adb exec-out screencap -p > shots/02-dashboard-top.png

# 3. rebuild
python3 build_pdf.py
```

Navigating by hand is slow; `adb shell uiautomator dump /sdcard/u.xml` prints every visible node with
its bounds, which is enough to tap a control by its label from a script.

The screens are captured in **airplane mode**, on the app's own demo profile, so the document shows
what a reader can reproduce without entering any real data. The two simulator pages are the
exception — they need a loan on file — and their captions say so.

## Editing the words

Every page's title, kicker, body and footnote is one entry in the `SECTIONS` list in
`build_pdf.py`. Adding a screen means adding a screenshot and one entry; the page numbering and the
contents page are the only things that then need checking by eye.

## The project document

`build_story_pdf.py` builds the second PDF the same way, from the `PAGES_SPEC` list: each entry is
either a full-width prose page or a screenshot-plus-text page, built from blocks tagged `h`
(sub-heading), `p` (paragraph), `q` (pulled-out statement) or `c` (monospaced).

**Its numbers go stale.** The "Where it stands today" page states the issue count, the module and
line counts, the test count, and the rulebook version as they were on the day it was written. Before
reshipping it, re-read them from the repository — the commands are one-liners over `docs/issues/`,
`find … -name "*.kt"`, the last full gate's test total, and `ai/rules/rules-kb.json`. A stale figure
in a document that argues for honesty about figures is the one mistake it cannot afford.
