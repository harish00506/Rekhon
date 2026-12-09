<!--
  Why:  taste-skill asks for the inventory, the question per screen, the face and the signature element
        to be written down before any markup; this is that page.
  What: the working notes behind v5 — read them to see why a screen is shaped the way it is.
  Result: every later choice in the mockups traces back to a line here.
  Changelog: 2026-10-31 — Created.
-->

# v5 working notes

## The bar

**A five-year-old can use it.** Read literally, that means: one question per screen in words a child
knows, one big answer, one big button, a picture next to every idea, and colour that is never the only
signal (every colour comes with a word and a shape). The grown-up who owns the money gets the same
screens; nothing they need is removed, it is moved one tap behind *How do we know?* (P-02).

## Inventory — what belongs to this app and no other

1. The safe-to-spend figure, ₹18,420 for October, ₹1,180 a day (AI-STS).
2. §36's order of operations: spare money goes to one place at a time, in a fixed order.
3. A floor the user sets (₹15,000) that the app never counts as spendable.
4. Nothing leaves the phone (P-01) — the app has no server at all.
5. The app advises and never moves money (P-07).
6. Every number comes from an engine with a trace (P-03, AI-ARC-003).
7. Indian money: lakh grouping, UPI-sized amounts, festival spending, EMIs, SIPs, gold bonds.
8. Real fixture data from v4: HDFC savings ₹2,41,500, ICICI card ₹18,420 due Friday, SBI home loan,
   Kerala trip goal, emergency fund 2.5 of 4 months.

## The idea

> In v5, **§36's order of operations** becomes **a row of jars that fill one at a time, left to right**.

A child already knows money in jars. The order of operations *is* a pouring order: the spare money
fills the first jar, and only when it is full does it spill into the next. Kite, Groww and Coin have no
such thing, so the competitor test passes. The jars run through the whole app: budgets are jars with a
line showing where the level should be today, goals are jars with a picture, the emergency fund is
the *Safety* jar.

## Style (taste-skill, dealt)

`pastel-consumer`, seed 1496088283, `--keep palette,type`. Kept: the project's teal seed and Roboto
(an ADR is needed to change either). The move kept intact: pale tiles whose ink is the dark of their
own hue, one large radius (20 → 10 → 8 → 5), quiet money polarity (money in is green with a +, money
out is ink, no red on ordinary spending).

**The face:** the jar hues. Four jars, four hues at least 60° apart — Spend teal (183°, the brand),
Bills amber (38°), Safety green (125°), Dreams rose (345°). Each tile pale, its ink the dark of its hue.

**The signature element:** the pour — the jar row on Today and on *Where spare money goes*.

## Rules v5 adds, so a child can use it

1. **The title is the question**, six words or fewer, in words a child says.
2. **The biggest number answers the title.** Nothing else on the screen is as big.
3. **One filled button per screen**, 56px tall, named with a verb of three words or fewer.
4. **A colour never works alone.** Fine is a green circle with a tick and the word *Fine*; Careful is an
   amber triangle and *Careful*; Stop is a red square and *Stop*; Waiting is a grey clock and *Waiting*.
5. **No finance words on the first layer.** EMI, XIRR, allocation, envelope, liability, utilisation,
   consent, principal, portfolio — each is either replaced by a plain phrase or moved behind
   *How do we know?*.
6. **Touch targets 48px or more; body text 16px; no text under 14px.**
7. **Four tabs with a picture and a word**: Today · Jars · Add · Me.
8. **Every screen says nothing moves by itself** where money could appear to move (P-07).

## Each screen's one question

See `v5_screens_*.py`: each screen's `title` *is* its question, and `check_v5.py` holds them to rules
1–6 above.
