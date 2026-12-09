<!--
  Why:  the decisions behind v6 are written down before any markup, so every mockup traces back to a line here.
  What: the feedback v6 answers, the bar, the five tabs and why, the type scale, the colours, the chart rule.
  Result: v6_screens_*.py and check_v6.py implement these; the document argues them.
  Changelog: 2026-10-31 — Created.
-->

# v6 working notes

## What v6 answers

Feedback on v2–v5, in the order it was given:

1. **Search similar apps first.** See how they handle graphs, font size, type and colour. → `RESEARCH.md`.
2. **The bottom bar has three or five tabs**, not four. → five; see *Why five*.
3. **Show how a screen changed, why, and how that is better.** v2–v5 gave one line for "what changed"
   and one for "why", with no before-state and nothing measured. → every v6 screen record has six
   separate fields, and `check_v6.py` fails a screen that leaves one empty.
4. **Say when and how people end up on each page.** No earlier version did. → each screen has an
   `arrive` list: a real situation and the way in (tab, link, notification, widget, share sheet).
5. **Graphs help in some places.** v5 removed nearly all of them. → a written rule for when a screen
   gets a chart, and every screen records the decision (yes or no) and the reason.
6. **Unslop it, for phone users.** → unslop's phrase scan on every screen and on the document, and a
   render-and-measure pass at 360px and 390px.

## The bar

**An adult using one hand, between two other things, on a 360px phone.** That is the moment this app
is opened: at a counter, on the bus after a salary SMS, at 9pm when a card alert arrives. v5's bar (a
five-year-old) was useful because it forced plain words. v6 keeps every v5 rule a machine can check,
and adds three for the adult in a hurry:

- **Start from the reason they came.** A screen opened by an alert or a widget says so in one line at
  the top and shows the thing the alert was about first.
- **Draw the shape when the shape is the answer**: pace, change over time, part of a whole.
  Otherwise, say it in words.
- **Plain words, but not baby words.** "Card bill", "EMI" and "SIP" are words Indian users already use;
  v6 allows them on the first layer. XIRR, allocation, provenance and the like stay behind
  *How do we know?*.

## Why five tabs: Today · Money · ＋ · Plan · Me

| Option | What goes where | Cost |
|---|---|---|
| 3 tabs (Today · Plan · Me, ＋ floating) | accounts, transactions, holdings, budgets, goals and the fund share *Plan* | *Plan* would hold 19 of the 40 screens, so its first screen would turn back into a menu: the twelve-link shelf USER_FLOW.md finding 6 calls the main failure of v1. "Where did money go" (the past) would also share a tab with "what will I do" (the future) |
| 4 tabs (v5: Today · Jars · Add · Me) | the past and the future share *Jars* | against Material's 3–5 *and* off-centre: with four slots, the ＋ cannot sit in the middle |
| **5 tabs (v6)** | **Today** = now · **Money** = what happened, what I have · **＋** = capture · **Plan** = what I'll do · **Me** = settings, privacy, help | none of the five has more than 10 screens; the most-used action (Add, per USER_FLOW.md §5) is in the centre slot, in the thumb zone |

The centre ＋ is a tab that opens the Add sheet. It does not hold a stack, so a tap on it from any tab
returns to that tab after saving. A long press opens *Quick actions*.

## Type: Roboto, five sizes

| Role | Size / weight | Figures | Material 3 role it maps to |
|---|---|---|---|
| The answer (one per screen) | 40 / 700 | proportional | Display small (36), one step up |
| Title = the question | 22 / 600 | — | Title large (22) |
| Row value | 17 / 500 | tabular | Body large + 1 |
| Body, row title | 16 / 400–500 | tabular in rows | Body large (16) |
| Secondary line, labels | 14 / 400 | — | Body medium (14) |
| Chart axis only | 13 / 400 | tabular | Label medium (12), one step up |

Nothing but a chart axis is under 14px, and nothing anywhere is under 13px (`check_v6.py`).

## Colour

- Ground, ink, the teal seed and the status colours are **unchanged** from v2–v5.
- **Chart palette (new, validated):** light `#008f96 · #c45a00 · #2d6fd2 · #c2306b`, dark
  `#1a9ea4 · #d9782a · #4f8ae6 · #de5a8a`, in that fixed order. These four are the buckets: Spend,
  Bills, Safety and Dreams. `palette-check.txt` has the validator output, and v5's jar hues failing it.
- **Green means money in, or Fine.** Nothing else is green. v5's green *Safety* jar is blue now.
- **No gradients and no purple anywhere** (feedback, 2026-10-31). Every fill is flat; `check_v6.py` fails a stylesheet or mockup containing `gradient` or a hue between 255° and 320°.
- A reference line (plan, even pace, floor) is muted ink, 1.5px, and is named in words beside it.

## When a screen gets a chart

A chart is drawn only when **the shape answers the screen's question better than a sentence**:

| The question is about | Chart | Screens |
|---|---|---|
| pace: am I ahead or behind? | line against a pace line, or a bullet bar with a "today" mark | Today, Budgets, Emergency, Goals |
| change over time | one line, today labelled | Growth, Goal detail |
| part of a whole | one segmented bar | Allocation, Spare money, Reports |
| ranking | horizontal bars, largest first | Categories, Analysis |
| two options | two bars on one axis | Pay loan or invest |
| money in and out by date | bars above and below a zero line | Coming up |
| how much of a limit | one meter | Card |

No chart where the answer is a yes or no, a single date, a form, or a list of fewer than four items.
And no chart where a picture would invite the wrong decision: a price line on *Good time to buy?*.

## Where the reason you came shows

`Parts.came()` draws one line under the title, e.g. *From your 9pm card alert*. It appears only when
the way in was a notification, the widget or the share sheet. Those are the entries USER_FLOW.md
finds broken (findings 1 and 2: they all land on the dashboard today).
