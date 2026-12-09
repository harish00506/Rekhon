"""
Why:        W06 is the receipt-photo post. A reader new to tech has to see, in one glance, that a photo
            can carry a hidden location and what the app does about it, so the sheet shows those
            steps and the one that is not done yet.
What:       writes the receipt sheet (1200x1280) in both themes, in W04's drawing: same type scale,
            wash and footer, dots as markers. Each row is word for word a line of the post.
Result:     w06-receipt.html and w06-receipt-dark.html, ready for Chrome to screenshot.
Changelog:  2026-11-11: Created, from build_w05_sip.py's layout with W06's content.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Proof for each row: ReceiptImagePrivacy.sanitize (decode and re-encode drops EXIF, GPS included),
the bundled ML Kit recogniser in ml/ocr/build.gradle.kts (reads on the phone), ReceiptImageStore
(sanitise, encrypt, write). The fourth row is true as written: no test asserts the EXIF is gone.

Note: a one-off asset generator, not app code, and a sibling of the other builders on purpose.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w06-receipt": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w06-receipt-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# Each row, read across, is word for word the same-numbered item in the post. Change one and change
# the other.
RULES = [
    ("It removes the hidden location.", "", "on"),
    ("It reads the receipt on the phone, not on a server.", "", "on"),
    ("It locks the photo with encryption, so only Rekhon can open it.", "", "on"),
    ("A test on a real phone that checks the location is really gone", "Not done yet", "off"),
]

# The setting above the rows and the tip below them, so the sheet makes sense alone.
SETUP = "Before Rekhon keeps a receipt photo, it does three things:"
MEANING = 'You can check your own phone today. Look for "location tags" or "save location" in your camera settings.'


def rows_html():
    """
    Why:        the argument of the sheet is the gap between the figures, so a label and its figure are
                built as one row and can never drift apart.
    What:       the four rows: a dot, the label, and the figure. No numerals, because a 1 beside "After 3 years"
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
    What:       the whole 1200x1280 document — header, headline, the four rows, footer.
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
  .rows {{ margin-top: 22px; }}
  .meaning {{ font-size: 22px; line-height: 1.5; color: {t["ink_2"]}; margin-top: 22px; }}
  .row {{ display: grid; grid-template-columns: 40px 1fr auto; align-items: center;
          padding: 36px 0; border-top: 1px solid {t["line"]}; }}
  .row:first-child {{ border-top: none; }}
  .num span {{ display: flex; align-items: center; justify-content: center; width: 14px;
               height: 14px; border-radius: 50%; border: 2.5px solid {t["accent"]};
               color: {t["accent"]}; font-size: 18px; font-weight: 700; }}
  .on .num span {{ background: {t["accent"]}; color: {t["canvas"]}; }}
  .half .num span {{ background: {t["glow"]}; }}
  .prob {{ font-size: 30px; line-height: 1.26; letter-spacing: -0.018em; }}
  .label {{ font-weight: 700; font-size: 26px; white-space: nowrap; padding-left: 24px; letter-spacing: -0.008em; color: {t["accent"]}; }}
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

  <h1><em>A receipt photo</em><br>can save where<br>you were standing.</h1>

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
