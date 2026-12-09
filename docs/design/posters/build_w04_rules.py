"""
Why:        W04's drafted asset was the seven rules as a dark monospace list, which breaks the
            run's two-face rule and hides the post's one real claim: a rule only counts once
            something other than me is checking it. The sheet draws that as the first thing seen.
What:       writes the seven-rules sheet (1200x1280) in both themes, in W01's drawing: same type
            scale, markers, wash and footer. It has seven one-line rows where the others have
            three blocks, paid for with tighter row padding. The marker fill carries the status:
            solid is guarded, tinted is half guarded, hollow is mostly on me.
Result:     w04-before and w04-principles, each as .html and -dark.html, ready for Chrome.
Changelog:  2026-11-05: Created, from build_w03_lakh.py's layout with W04's content.
            2026-11-07: The headline became two options, both three lines, so row padding drops
            from 32px to 27px and the gap above the rows from 40px to 28px to clear the footer.
Input:      none. All content is literal below; tokens carried over from build_w03_lakh.py.
Output:     writes both HTML files, prints each path.

Every status traces to a gate, nothing is written for the poster: maths is guardrailEval in CI, no
internet is offlineSmoke (ADR-0067), same answer is the golden harness (ADR-0064) with
CfoWallClockInDomain, paise is CfoMoneyAsFloatingPoint. Half guarded is CfoPiiInLogs, which covers
log lines and not a new network call. Rules 6 and 7 have per-feature tests and no app-wide check.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to W04's sheet can never silently redraw W01's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
# The two headlines under consideration. Everything else on the sheet is shared.
TITLES = {
    "w04-before": "<em>Before the code,</em><br>came seven rules.<br>Four have a guard.",
    "w04-principles": "<em>Seven principles.</em><br>One ongoing<br>engineering challenge.",
}

THEMES = {
    "": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The post's seven rules in the post's order, each with who is checking it. Change one and change
# the other.
RULES = [
    ("The AI never does the maths.", "Guarded", "on"),
    ("It works with no internet.", "Guarded", "on"),
    ("Same question, same answer.", "Guarded", "on"),
    ("Money is counted in whole paise.", "Guarded", "on"),
    ("Your details stay on your phone.", "Half guarded", "half"),
    ("It suggests. It never moves your money.", "Mostly me", "off"),
    ("It always shows you why.", "Mostly me", "off"),
]


def rows_html():
    """
    Why:        the argument of the sheet is which rules have a guard, so a rule and its status are
                built as one row and can never drift apart.
    What:       the seven rows: a numeral marker filled by status, the rule, and the status label.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-11-05: Created.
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


def sheet(theme, title):
    """
    Why:        the two sheets must be one drawing in two grounds, not two designs, so the layout is
                written once and only the tokens change.
    What:       the whole 1200x1280 document — header, headline, the seven rows, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-11-05: Created.
    Input:      theme (dict from THEMES), title (HTML of the headline, from TITLES).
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

  .rows {{ margin-top: 28px; }}
  .row {{ display: grid; grid-template-columns: 72px 1fr auto; align-items: center;
          padding: 27px 0; border-top: 1px solid {t["line"]}; }}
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

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 46px;
            display: flex; justify-content: flex-start; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <h1>{title}</h1>

  <div class="rows">
      {rows_html()}
  </div>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for stem, title in TITLES.items():
    for suffix, theme in THEMES.items():
        with open(f"{stem}{suffix}.html", "w", encoding="utf-8") as fh:
            fh.write(sheet(theme, title))
        print(f"{stem}{suffix}.html")
