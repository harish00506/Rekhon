"""
Why:        W05 is the SIP post. Its point is a table of numbers that should be the same and are
            not, so the sheet shows that table and nothing else.
What:       writes the SIP sheet (1200x1280) in both themes, in W04's drawing: same type scale,
            markers, wash and footer. Each row reads across as the matching sentence in the post.
Result:     w05-sip.html and w05-sip-dark.html, ready for Chrome to screenshot.
Changelog:  2026-11-07: Created, from build_w07_checks.py's layout with W05's content.
            2026-11-09: Rebuilt for a reader new to investing: the headline states the surprise, dots
            replace numerals, and the sheet now says what the two numbers mean.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every figure is computed, not chosen: Rs 10,000 at the start of each month, valued at 12% a year on
actual days, gives 6.4%, 19.7%, 35.2% and 86.8% for gain over invested after 1, 3, 5 and 10 years,
and an XIRR of 12.00% each time (bisection on ACT/365, the convention ENGINE.md names).

Note: a one-off asset generator, not app code, and a sibling of the other builders on purpose.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w05-sip": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w05-sip-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# Each row, read across, is word for word the same-numbered item in the post. Change one and change
# the other.
RULES = [
    ("After 1 year, total gain shows", "6%", "off"),
    ("After 3 years, total gain shows", "20%", "off"),
    ("After 5 years, total gain shows", "35%", "off"),
    ("After 10 years, total gain shows", "87%", "off"),
    ("In all four cases, XIRR shows", "12%", "on"),
]

# The setting above the rows and the two definitions below them, so the sheet makes sense alone.
SETUP = "₹10,000 into a mutual fund every month. An example, not a promise."
MEANING = "Total gain tells you how much your money grew overall. XIRR tells you how fast it grew each year."


def rows_html():
    """
    Why:        the argument of the sheet is the gap between the figures, so a label and its figure are
                built as one row and can never drift apart.
    What:       the five rows: a dot, the label, and the figure. No numerals, because a 1 beside "After 3 years"
                would read as part of the sum.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-11-07: Created.
    Input:      none.
    Output:     str of HTML.
    """
    rows = []
    for rule, label, state in RULES:
        rows.append(
            f'<div class="row {state}">'
            '<p class="num"><span></span></p>'
            f'<p class="prob">{rule}</p>'
            f'<p class="label">{label}</p>'
            f'</div>'
        )
    return "\n      ".join(rows)


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, not two designs, so the layout is
                written once and only the tokens change.
    What:       the whole 1200x1280 document — header, headline, the five rows, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-11-07: Created.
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

  .setup {{ font-size: 22px; line-height: 1.5; color: {t["ink_2"]}; margin-top: 34px; }}
  .rows {{ margin-top: 10px; }}
  .meaning {{ font-size: 22px; line-height: 1.5; color: {t["ink_2"]}; margin-top: 8px; }}
  .row {{ display: grid; grid-template-columns: 40px 1fr auto; align-items: center;
          padding: 25px 0; border-top: 1px solid {t["line"]}; }}
  .row:first-child {{ border-top: none; }}
  .num span {{ display: flex; align-items: center; justify-content: center; width: 14px;
               height: 14px; border-radius: 50%; border: 2.5px solid {t["accent"]};
               color: {t["accent"]}; font-size: 18px; font-weight: 700; }}
  .on .num span {{ background: {t["accent"]}; color: {t["canvas"]}; }}
  .half .num span {{ background: {t["glow"]}; }}
  .prob {{ font-size: 32px; line-height: 1.26; letter-spacing: -0.018em; }}
  .label {{ font-weight: 700; font-size: 32px; letter-spacing: -0.008em; color: {t["accent"]}; }}
  .off .prob {{ color: {t["ink_2"]}; }}
  .off .label {{ color: {t["ink_2"]}; }}

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 46px;
            display: flex; justify-content: flex-start; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <h1><em>Your money grew</em><br>12% a year.<br>The screen says 6%.</h1>

  <p class="setup">{SETUP}</p>
  <div class="rows">
      {rows_html()}
  </div>
  <p class="meaning">{MEANING}</p>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
