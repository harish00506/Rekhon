"""
Why:        W03's drafted asset was "a side-by-side of the two groupings on a real screen", which
            is a picture of the smallest claim the post makes. The post's argument is not that
            ₹1,23,456.78 looks better than ₹123,456.78; it is that deciding which ways of writing
            a number count as the same number turned a formatter into a safety rule, because a
            language model reads downstream of it. A screenshot cannot say that. The sheet can.
What:       writes the rendering-allowlist sheet (1200x1280) in both themes, in W01's drawing
            exactly — same type scale, same markers, same wash, same footer — so the three sheets
            read as one hand by the run's third week.
Result:     w03-lakh.html and w03-lakh-dark.html, ready for Chrome to screenshot.
Changelog:  2026-10-27 — Created, from build_w02_money.py's layout with W03's content.
            2026-10-28 — Row 2 reworded to state the constraint rather than name the actor:
            "the AI explains the number, it mustn't change it" is what the row is actually about,
            and "approved way of expressing the original amount" says in plain English what
            "rendering" means to a reader who has never met the word.
            2026-10-27 — Rows cut to one line of problem and two of answer: the first draft's
            longer lines wrapped and pushed row 3 over the footer, which is why W01's and W02's
            rows are the length they are.
Input:      none. All content is literal below; tokens carried over from build_w02_money.py.
Output:     writes both HTML files, prints each path.

Every line traces to code or an ADR, nothing is written for the poster: the standard formatter's
single grouping size and the device-dependent locale version are MoneyFormatter's own doc comment
(verified there, not assumed); the allowlist, "rounding stops at the rupee" and "Western grouping
is not a rendering" are ADR-0048 §2-§4 and AllowedRenderings.

Note: a one-off asset generator, not app code — kept flat and small on purpose, and deliberately a
sibling of build_w01_problem.py and build_w02_money.py rather than a shared module: three posters
still do not earn an abstraction, and a change to W03's sheet must never silently redraw W01's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to W01's and W02's sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w03-lakh": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w03-lakh-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The problem in plain words, then the thing that answers it. Same three beats as the post body, in
# the post's order — the formatter nobody could delegate, the model that reads what it writes, and
# the rounding rule that draws the line — so the image is the trailer and the post is the thing
# itself. Change one and change the other.
PAIRS = [
    ("No standard formatter will write ₹1,23,456.78.",
     "The 2,2,3 rule, written out",
     "Last three digits, then twos, in our own code. The same string on every phone, so a test "
     "can assert it."),
    ("The AI explains the number. It mustn't change it.",
     "Only verified number formats are allowed.",
     "Every figure the AI writes must match an approved way of expressing the original amount."),
    ("“About ₹2 lakh” for ₹1.5 lakh is a third gone.",
     "Rounding stops at the rupee",
     "₹1,23,457 is allowed. Lakh wording only where it is exact. Western grouping, never."),
]


def pairs_html():
    """
    Why:        the argument of the sheet is the pairing, so the problem and the thing that answers
                it are built as one block and can never drift apart.
    What:       the three rows — a numeral in the left gutter, the problem and its answer beside it,
                hairline separated.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-10-27 — Created.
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
    Changelog:  2026-10-27 — Created.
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

  <h1><em>A formatter</em> was<br>the last place I<br>expected a safety rule.</h1>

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
