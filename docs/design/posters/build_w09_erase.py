"""
Why:        W09 tells one real event: the erase passed every test, and a run on a real phone still
            found the net worth in the widget's cache and nine background jobs still scheduled. The
            sheet carries that story in the post's own words.
What:       writes the W09 sheet (1200x1280) in both themes, in W04's drawing: same type scale,
            markers, wash and footer. A three-line headline, four story rows (two by design, two
            found on the phone and fixed) and the law's card.
Result:     w09-erase.html and w09-erase-dark.html, ready for Chrome to screenshot.
Changelog:  2026-12-16: Created, from build_w08_verdict_v2.py's layout with W09's content.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every line is the W09 post's own words. The headline is its first paragraph shortened: "every test
passed" and "The net worth was still there." Each row is a whole sentence of the post, word for
word, in story order. The facts trace to ADR-0060 sections 1, 2 and 6, and to erase_backups_not_reached
in feature/settings strings.xml.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to this sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w09-erase": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w09-erase-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The law, in the Laws of UX shape: a name and a one-sentence definition. The definition is the
# W09 post's second-to-last line, word for word, so the image and the post say the same words.
LAW_NAME = "The Law of the Last Copy"
LAW_TEXT = "&ldquo;Erased&rdquo; is a promise. Prove it on a real phone."

# Each row is word for word the opening sentence of the same-numbered item in the post, in the same
# order, with where it stands. Change one and change the other.
RULES = [
    ("The key goes before the files.", "By design", "on"),
    ("The app checks the key is really gone.", "By design", "on"),
    ("The widget kept its own copy of the net worth.", "Found, fixed", "half"),
    ("Nine background jobs were still scheduled.", "Found, fixed", "half"),
]


def rows_html():
    """
    Why:        the argument of the sheet is which checks are fixed, so a check and its status are
                built as one row and can never drift apart.
    What:       the four rows: a numeral marker filled by status, the check, and the status label.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-12-16: Created, from W08 v2's builder.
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
    What:       the whole 1200x1280 document — header, law name, headline, the four rows, the law's
                definition, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-12-16: Created, from W08 v2's builder, unchanged layout.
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
  .law {{ margin-top: 64px; font-size: 20px; font-weight: 700; color: {t["accent"]}; }}
  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 84px; line-height: 1.04;
        letter-spacing: -0.036em; margin-top: 16px; }}

  .rows {{ margin-top: 34px; }}
  .row {{ display: grid; grid-template-columns: 72px 1fr auto; align-items: center;
          padding: 30px 0; border-top: 1px solid {t["line"]}; }}
  .row:first-child {{ border-top: none; }}
  .num span {{ display: flex; align-items: center; justify-content: center; width: 38px;
               height: 38px; border-radius: 50%; border: 2.5px solid {t["accent"]};
               color: {t["accent"]}; font-size: 18px; font-weight: 700; }}
  .on .num span {{ background: {t["accent"]}; color: {t["canvas"]}; }}
  .half .num span {{ background: {t["glow"]}; }}
  .prob {{ font-size: 32px; line-height: 1.26; letter-spacing: -0.018em; }}
  .label {{ white-space: nowrap; font-weight: 700; font-size: 24px; letter-spacing: -0.008em; color: {t["accent"]}; }}
  .off .prob {{ color: {t["ink_2"]}; }}
  .off .label {{ color: {t["ink_2"]}; }}

  .def {{ margin-top: 48px; padding: 22px 28px; border-left: 4px solid {t["accent"]};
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
  <h1><em>Every test passed.</em><br>The net worth was<br>still there.</h1>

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
