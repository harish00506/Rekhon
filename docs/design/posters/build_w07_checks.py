"""
Why:        W07's argument is that a pass can say nothing, and its drafted asset (two CI lines side
            by side) only makes sense to someone who reads CI files. The sheet states the finding
            and shows which checks are fixed and which are still open.
What:       writes the failed-checks sheet (1200x1280) in both themes, in W04's drawing: same type
            scale, markers, wash and footer, with six one-line rows under the usual three-line title.
Result:     w07-checks.html and w07-checks-dark.html, ready for Chrome to screenshot.
Changelog:  2026-11-07: Created, from build_w04_rules.py's layout with W07's content.
            2026-11-07: Rows reordered and reworded to match the post's numbered list exactly.
            2026-11-29: Added the law (name above the headline, definition under the rows), in
                        the Laws of UX card style; type and row spacing tightened to fit.
            2026-11-29: Headline set on two lines, "Not one passed." on one.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every row traces to the record: 85 runs and no success is the GitHub Actions API on 2026-11-07;
coverage is commit 80c969e; the test command is 72f35e7; the screens are the 2026-08-29 session;
the scan is 7dfeda3; the three parts are :domain:engines:appliance, :insurance and :tax, absent
from the task graph of `lintDebug` (checked by dry run on 2026-11-07).

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to W07's sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w07-checks": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w07-checks-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The law, in the Laws of UX shape: a name and a one-sentence definition. The definition is the
# post's closing line with "me" turned into "you", so the image and the post say the same words.
LAW_NAME = "The Law of the Silent Pass"
LAW_TEXT = "A pass tells you something ran. It doesn't tell you what it looked at."

# Each row is word for word the opening sentence of the same-numbered item in the post, in the same
# order, with where it stands. Change one and change the other.
RULES = [
    ("The checks on GitHub never passed.", "Still open", "off"),
    ("The coverage check had no minimum.", "Fixed", "on"),
    ("The test command skipped the money code.", "Fixed", "on"),
    ("Nothing compared the saved screens.", "Fixed", "on"),
    ("The security scan read old versions.", "Fixed", "on"),
    ("Three parts of the code went unchecked.", "Still open", "off"),
]


def rows_html():
    """
    Why:        the argument of the sheet is which checks are fixed, so a check and its status are
                built as one row and can never drift apart.
    What:       the six rows: a numeral marker filled by status, the check, and the status label.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-11-07: Created.
    Input:      none.
    Output:     str of HTML.
    """
    rows = []
    for i, (rule, label, state) in enumerate(RULES, start=1):
        rows.append(
            f'<div class="row {state}">'
            f'<p class="num"><span>{i}</span></p>'
            f'<p class="prob">{rule}</p>'
            f'<p class="label">{label}</p>'
            f'</div>'
        )
    return "\n      ".join(rows)


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, not two designs, so the layout is
                written once and only the tokens change.
    What:       the whole 1200x1280 document — header, law name, headline, the six rows, the law's
                definition, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-11-07: Created.
                2026-11-29: Law name and definition added.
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
  .law {{ margin-top: 50px; font-size: 20px; font-weight: 700; color: {t["accent"]}; }}
  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 84px; line-height: 1.04;
        letter-spacing: -0.036em; margin-top: 16px; }}

  .rows {{ margin-top: 26px; }}
  .row {{ display: grid; grid-template-columns: 72px 1fr auto; align-items: center;
          padding: 23px 0; border-top: 1px solid {t["line"]}; }}
  .row:first-child {{ border-top: none; }}
  .num span {{ display: flex; align-items: center; justify-content: center; width: 38px;
               height: 38px; border-radius: 50%; border: 2.5px solid {t["accent"]};
               color: {t["accent"]}; font-size: 18px; font-weight: 700; }}
  .on .num span {{ background: {t["accent"]}; color: {t["canvas"]}; }}
  .half .num span {{ background: {t["glow"]}; }}
  .prob {{ font-size: 32px; line-height: 1.26; letter-spacing: -0.018em; }}
  .label {{ font-weight: 700; font-size: 24px; letter-spacing: -0.008em; color: {t["accent"]}; }}
  .off .prob {{ color: {t["ink_2"]}; }}
  .off .label {{ color: {t["ink_2"]}; }}

  .def {{ margin-top: 22px; padding: 22px 28px; border-left: 4px solid {t["accent"]};
          background: {t["glow2"]}; border-radius: 0 14px 14px 0;
          font-family: "Bricolage", sans-serif; font-size: 31px; line-height: 1.25;
          letter-spacing: -0.02em; }}

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 46px;
            display: flex; justify-content: flex-start; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <p class="law mono">{LAW_NAME}</p>
  <h1><em>85 runs.</em><br>Not one passed.</h1>

  <div class="rows">
      {rows_html()}
  </div>

  <p class="def">{LAW_TEXT}</p>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
