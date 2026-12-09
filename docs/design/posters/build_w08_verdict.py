"""
Why:        W08's argument is that a score you cannot check is a verdict, not advice. The sheet
            states it with the post's opening image (a 4/10 with no comments) and shows which of
            the four ways the app shows its working are in place and which is still open.
What:       writes the show-your-working sheet (1200x1280) in both themes, in W04's drawing: same
            type scale, markers, wash and footer, with four one-line rows and the law's card.
Result:     w08-verdict.html and w08-verdict-dark.html, ready for Chrome to screenshot.
Changelog:  2026-12-06: Created, from build_w07_checks.py's layout with W08's content.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every row traces to the record: row 1 is BudgetSuggestionCard.kt and budgets_reason_rule; row 2 is
the rule_id and version on every row of ai/rules/rules-kb.json; row 3 is chat_refusal_guardrail
and VerifyingGuardrailEngine; row 4 is the typed mirrors and drift tests of ADR-0005 and ADR-0017.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to W08's sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The identical token sets to the earlier sheets. Copied rather than imported on purpose (see
# the note above): the three have to match today, and each stays independently editable afterwards.
THEMES = {
    "w08-verdict": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w08-verdict-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# Headline options, each word for word from the post's opening lines, so the post needs no change.
# The key is the file prefix; "w08-verdict" keeps the original wording.
HEADLINES = {
    "w08-verdict": "<em>4/10.</em><br>No comments.",  # para 1, sentences 1 and 2
    "w08-argue": "<em>4/10.</em><br>You can't argue<br>with it.",  # para 1, shortened
    "w08-working": "Every suggestion<br><em>shows its working.</em>",  # para 2, shortened
}

# The law, in the Laws of UX shape: a name and a one-sentence definition. The definition is the
# post's second-to-last line, word for word, so the image and the post say the same words.
LAW_NAME = "The Law of the Unexplained Score"
LAW_TEXT = "A score you can't check isn't advice. It's a verdict."

# Each row is word for word the opening sentence of the same-numbered item in the post, in the same
# order, with where it stands. Change one and change the other.
RULES = [
    ("A suggestion names the rule behind it.", "In the app", "on"),
    ("Every rule carries a version number.", "In the app", "on"),
    ("Every figure the AI writes is checked.", "In the app", "on"),
    ("The rules live in two places.", "Still open", "off"),
]


def rows_html():
    """
    Why:        the argument of the sheet is which checks are fixed, so a check and its status are
                built as one row and can never drift apart.
    What:       the four rows: a numeral marker filled by status, the check, and the status label.
    Result:     an HTML fragment for the body of the sheet.
    Changelog:  2026-12-06: Created, from W07's builder.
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


def sheet(theme, headline):
    """
    Why:        the two sheets must be one drawing in two grounds, not two designs, so the layout is
                written once and only the tokens change.
    What:       the whole 1200x1280 document — header, law name, headline, the four rows, the law's
                definition, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-12-06: Created, from W07's builder; rows at 38px padding and wider gaps,
                since four rows leave room six did not.
                2026-12-08: Size change reverted. Two headline wordings added as options
                (HEADLINES), each rendered to its own pair of files, as W04 did.
    Input:      theme (dict from THEMES); headline (str of HTML, one of HEADLINES).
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

  .rows {{ margin-top: 44px; }}
  .row {{ display: grid; grid-template-columns: 72px 1fr auto; align-items: center;
          padding: 38px 0; border-top: 1px solid {t["line"]}; }}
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
  <h1>{headline}</h1>

  <div class="rows">
      {rows_html()}
  </div>

  <p class="def">{LAW_TEXT}</p>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for prefix, headline in HEADLINES.items():
    for name, theme in THEMES.items():
        out = name.replace("w08-verdict", prefix)
        with open(f"{out}.html", "w", encoding="utf-8") as fh:
            fh.write(sheet(theme, headline))
        print(f"{out}.html")
