"""
Why:        W02's drafted asset was a terminal screenshot of the lint error, which only lands for
            people who read terminals. W01's comments said the writing was hard to follow for
            everyone else, so the second post gets the same plain-English treatment in its image:
            the three mechanisms that keep a paise from going missing, in words anyone can read.
What:       writes the paise-integrity sheet (1200x1280) in both themes, in W01's drawing exactly
            — same type scale, same markers, same wash, same footer — so the two sheets read as one
            hand and the run looks like a series from its second week.
Result:     w02-money.html and w02-money-dark.html, ready for Chrome to screenshot.
Changelog:  2026-10-18 — Created, from build_w01_problem.py's layout with W02's content.
            2026-10-18 — Headline rebalanced to end on the long line, as W01's does, and "in a
            money app" added: without it the sheet says a paise matters without saying where.
            2026-10-19 — Redrawn to the story-shaped body: the headline is now the post's hinge
            ("adding was the easy half") so the sheet sets up the rows instead of pre-stating their
            conclusion, row 1 drops the rupee signs because 0.1 + 0.2 is the universal version of
            that failure, row 2 carries the 97-part bound the test actually covers, row 3 ends on
            the name heuristic's hole (ADR-0001's own trade-off) so the image is as honest as the
            post, and "paise" is singular "paisa" where it means one coin.
Input:      none. All content is literal below; tokens carried over from build_w01_problem.py.
Output:     writes both HTML files, prints each path.

Note: a one-off asset generator, not app code — kept flat and small on purpose, and deliberately a
sibling of build_w01_problem.py rather than a shared module: two posters do not earn an abstraction,
and a change to W02's sheet must never silently redraw W01's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to W01's sheet. Copied rather than imported on purpose (see the note
# above): the pair has to match today, and each sheet stays independently editable afterwards.
THEMES = {
    "w02-money": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w02-money-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The failure in plain words, then the thing that stops it. Same shape as W01's problem-and-feature
# pairing, and the same three beats as the post body, in the same order, so the image is the
# trailer and the post is the thing itself. Every line traces to ADR-0001, Money.allocate or
# MoneySplitPropertyTest; nothing is invented for the poster.
PAIRS = [
    ("A computer says 0.1 plus 0.2 is 0.30000000000000004.",
     "Whole paise, never decimals",
     "Every figure in the app is a whole number of paise, in one Money type."),
    ("₹1,000 split three ways leaves one paisa over.",
     "The spare paisa has an owner",
     "It goes to the share rounding shortchanged most, checked across 200 amounts and every "
     "split up to 97."),
    ("A rule I wrote down was a rule nothing was checking.",
     "The build fails, not a reviewer",
     "A money name plus a decimal type stops the build and says why. It reads names, so it "
     "still has a hole."),
]


def pairs_html():
    """
    Why:        the argument of the sheet is the pairing, so the failure and the thing that stops it
                are built as one block and can never drift apart.
    What:       the three rows — a numeral in the left gutter, the failure and its answer beside it,
                hairline separated.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-10-18 — Created.
    Input:      none.
    Output:     str of HTML.
    """
    rows = []
    for i, (problem, name, how) in enumerate(PAIRS, start=1):
        rows.append(
            f'<div class="pair">'
            f'<p class="num mono"><span>{i}</span></p>'
            f'<div class="body">'
            f'<p class="prob">{problem}</p>'
            f'<div class="ans"><span class="tick"></span>'
            f'<div><p class="fname">{name}</p><p class="how">{how}</p></div></div>'
            f'</div></div>'
        )
    return "\n      ".join(rows)


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, not two designs, so the layout is
                written once and only the tokens change.
    What:       the whole 1200x1280 document — header, headline, the three pairs, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-10-18 — Created.
    Input:      theme (dict from THEMES).
    Output:     str of HTML.
    """
    t = theme
    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><title>Rekhon</title>
<style>
  @font-face {{ font-family: "Bricolage"; src: url("{FONTS}/BricolageGrotesque-Bold.ttf"); font-weight: 700; }}
  @font-face {{ font-family: "Instrument"; src: url("{FONTS}/InstrumentSans-Regular.ttf"); font-weight: 400; }}
  @font-face {{ font-family: "Instrument"; src: url("{FONTS}/InstrumentSans-Bold.ttf"); font-weight: 700; }}
  * {{ margin: 0; padding: 0; box-sizing: border-box; }}
  html, body {{ width: 1200px; height: 1280px; background: {t["canvas"]}; color: {t["ink"]};
                font-family: "Instrument", system-ui, sans-serif; }}
  .sheet {{ position: relative; width: 1200px; height: 1280px; overflow: hidden; padding: 0 72px;
            background:
              radial-gradient(760px 560px at 96% -2%, {t["glow"]}, transparent 64%),
              radial-gradient(620px 480px at -4% 104%, {t["glow2"]}, transparent 66%),
              {t["canvas"]}; }}
  .mono {{ letter-spacing: 0.13em; text-transform: uppercase; }}

  header {{ display: flex; align-items: baseline; padding-top: 68px; }}
  .brand {{ font-weight: 700; font-size: 25px; letter-spacing: -0.015em; }}
  .brand span {{ font-weight: 400; font-size: 16px; letter-spacing: 0.13em;
                 text-transform: uppercase; color: {t["ink_3"]}; margin-left: 16px; }}
  .rule {{ height: 1px; background: {t["line"]}; margin-top: 18px; }}

  h1 em {{ font-style: normal; color: {t["accent"]}; }}
  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 94px; line-height: 1.055;
        letter-spacing: -0.036em; margin-top: 58px; }}

  .pairs {{ margin-top: 56px; }}
  .pair {{ display: grid; grid-template-columns: 72px 1fr; padding: 32px 0 32px;
           border-top: 1px solid {t["line"]}; }}
  .pair:first-child {{ border-top: none; }}
  .num {{ padding-top: 6px; }}
  .num span {{ display: flex; align-items: center; justify-content: center; width: 38px;
               height: 38px; border-radius: 50%; border: 2.5px solid {t["accent"]};
               color: {t["accent"]}; font-size: 18px; font-weight: 700; letter-spacing: 0; }}
  .prob {{ font-size: 32px; line-height: 1.26; letter-spacing: -0.018em; max-width: 1000px; }}
  .ans {{ display: flex; gap: 18px; margin-top: 20px; }}
  .tick {{ flex: 0 0 auto; width: 3px; height: 62px; background: {t["accent"]}; border-radius: 2px;
           margin-top: 3px; opacity: 0.45; }}
  .fname {{ font-weight: 700; font-size: 24px; letter-spacing: -0.008em;
            color: {t["accent"]}; }}
  .how {{ font-size: 22px; line-height: 1.5; color: {t["ink_2"]}; margin-top: 8px; max-width: 820px; }}

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 46px;
            display: flex; justify-content: flex-start; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <h1><em>Adding money</em> was<br>the easy half of<br>getting the paise right.</h1>

  <div class="pairs">
      {pairs_html()}
  </div>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
