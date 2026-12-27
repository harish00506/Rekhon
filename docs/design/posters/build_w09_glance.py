"""
Why:        the two-panel W09 option had no focal point: headline, two equal panels, a four-item list
            and a card all competed, and the list was unreadable at feed size. This sheet is built
            for one glance in a LinkedIn feed: one picture that contradicts itself, a phone saying
            "Everything has been erased" with the net worth still on it.
What:       writes the sheet (1200x1280) in both themes, in the series' tokens, type and footer. Order
            of attention: headline, then the phone, then three callouts, then the card. The leftovers
            are the only warm colour on the sheet, so they are what the eye finds second.
Result:     w09-glance.html and w09-glance-dark.html, ready for Chrome to screenshot.
Changelog:  2026-12-17: Created, replacing the two-panel option (build_w09_mental_model.py).
            Same day: nine job marks fit their box; callout lines balanced, no one-word last line.
            Same day: callouts take w09-erase.png's four rows and labels word for word.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every word is the post's own or the app's. The headline is the post's first paragraph shortened. The
phone's message is erase_done in feature/settings strings.xml. Each callout is a whole sentence of
the post, word for word. The card is the post's second-to-last line. The net worth is masked on
purpose: the series never posts a rupee figure. Facts: ADR-0060 sections 1 and 6.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to this sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The series' token sets, plus one warm colour (warn) used only for what the erase left behind.
THEMES = {
    "w09-glance": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e", bezel="#0f1f1e", screen="#ffffff",
        warn="#c2410c", warn_bg="rgba(194, 65, 12, 0.10)",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w09-glance-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de", bezel="#2a3634", screen="#111b1a",
        warn="#ff9a52", warn_bg="rgba(255, 154, 82, 0.14)",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

DONE_TITLE = "Everything has been erased"
LAW_LINE = "&ldquo;Erased&rdquo; is a promise. Prove it on a real phone."

# The four rows of w09-erase.png, word for word, with its labels. Callouts, top to bottom: (label, the post's sentence, tone, vertical centre in px within the stage).
# The vertical centres line up with the phone part each one points at.
CALLOUTS = [
    ("By design", "The key goes before the files.", "ok", 92),
    ("By design", "The app checks the key is really gone.", "ok", 212),
    ("Found, fixed", "The widget kept its own copy of the net worth.", "warn", 352),
    ("Found, fixed", "Nine background jobs were still scheduled.", "warn", 494),
]


def callouts_html():
    """
    Why:        a callout's label, sentence and the line that ties it to the phone must move together,
                so each is built as one positioned block.
    What:       the right-hand callouts: a connector line from the phone's edge, a label in the
                callout's tone, and the sentence.
    Result:     an HTML fragment for the stage.
    Changelog:  2026-12-17: Created.
    Input:      none.
    Output:     str of HTML.
    """
    blocks = []
    for label, text, tone, centre in CALLOUTS:
        blocks.append(
            f'<div class="wire {tone}" style="top:{centre}px"></div>'
            f'<div class="call {tone}" style="top:{centre}px">'
            f'<p class="tag mono">{label}</p><p class="say">{text}</p></div>'
        )
    return "\n    ".join(blocks)


def jobs_html():
    """
    Why:        "nine" should be countable at a glance, so the jobs are drawn as nine marks.
    What:       nine small clock marks in the warm colour.
    Result:     an HTML fragment for the phone's lower row.
    Changelog:  2026-12-17: Created.
    Input:      none.
    Output:     str of HTML.
    """
    return "".join('<span class="job"></span>' for _ in range(9))


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, so the layout is written once and
                only the tokens change.
    What:       the whole 1200x1280 document: header, headline, the phone with its callouts, the card,
                footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-12-17: Created.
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

  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 92px; line-height: 1.0;
        letter-spacing: -0.038em; margin-top: 46px; }}
  h1 em {{ font-style: normal; color: {t["accent"]}; }}
  h1 b {{ color: {t["warn"]}; }}

  .stage {{ position: relative; height: 600px; margin-top: 40px; }}
  .phone {{ position: absolute; left: 20px; top: 0; width: 320px; height: 600px;
            border-radius: 46px; background: {t["bezel"]}; padding: 12px; }}
  .screen {{ position: relative; width: 100%; height: 100%; border-radius: 36px;
             background: {t["screen"]}; overflow: hidden; }}
  .notch {{ position: absolute; top: 14px; left: 50%; width: 84px; height: 22px; margin-left: -42px;
            border-radius: 11px; background: {t["bezel"]}; }}
  .erased {{ position: absolute; top: 72px; left: 0; right: 0; text-align: center; }}
  .tick {{ display: inline-flex; width: 70px; height: 70px; border-radius: 50%;
           background: {t["accent"]}; color: {t["screen"]}; font-size: 38px; font-weight: 700;
           align-items: center; justify-content: center; }}
  .erased p {{ margin: 14px auto 0; width: 220px; font-size: 25px; font-weight: 700; line-height: 1.2; }}
  .widget {{ position: absolute; top: 268px; left: 22px; right: 22px; height: 112px;
             border-radius: 20px; border: 3px dashed {t["warn"]}; background: {t["warn_bg"]};
             padding: 18px 20px; }}
  .widget .k {{ font-size: 14px; font-weight: 700; color: {t["warn"]}; }}
  .widget .v {{ margin-top: 8px; font-family: "Bricolage", sans-serif; font-size: 34px;
                letter-spacing: 0.02em; color: {t["ink"]}; }}
  .jobs {{ position: absolute; top: 432px; left: 22px; right: 22px; display: grid;
           grid-template-columns: repeat(9, 1fr); gap: 4px; padding: 16px 10px;
           border-radius: 18px; border: 3px dashed {t["warn"]}; background: {t["warn_bg"]}; }}
  .job {{ position: relative; width: 20px; height: 20px; border-radius: 50%;
          border: 2.5px solid {t["warn"]}; justify-self: center; }}
  .job::after {{ content: ""; position: absolute; left: 6.5px; top: 2.5px; width: 2.5px; height: 6px;
                 background: {t["warn"]}; border-radius: 1px; }}

  .wire {{ position: absolute; left: 340px; width: 90px; height: 0; border-top: 2.5px solid; }}
  .wire::after {{ content: ""; position: absolute; right: -6px; top: -7.5px; width: 12px; height: 12px;
                  border-radius: 50%; background: currentColor; }}
  .wire.ok {{ color: {t["accent"]}; border-color: {t["accent"]}; }}
  .wire.warn {{ color: {t["warn"]}; border-color: {t["warn"]}; }}
  .call {{ position: absolute; left: 456px; right: 0; transform: translateY(-50%); }}
  .tag {{ font-size: 17px; font-weight: 700; }}
  .ok .tag {{ color: {t["accent"]}; }}
  .warn .tag {{ color: {t["warn"]}; }}
  .say {{ margin-top: 6px; max-width: 520px; text-wrap: balance; font-size: 34px; line-height: 1.18; letter-spacing: -0.02em; }}
  .ok .say {{ color: {t["ink_2"]}; }}

  .def {{ margin-top: 40px; padding: 20px 28px; border-left: 4px solid {t["accent"]};
          background: {t["glow2"]}; border-radius: 0 14px 14px 0;
          font-family: "Bricolage", sans-serif; font-size: 30px; line-height: 1.25;
          letter-spacing: -0.02em; }}

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 40px; display: flex; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <h1><em>Every test passed.</em><br>The net worth was<br><b>still there.</b></h1>

  <div class="stage">
    <div class="phone"><div class="screen">
      <span class="notch"></span>
      <div class="erased"><span class="tick">&#10003;</span><p>{DONE_TITLE}</p></div>
      <div class="widget"><p class="k mono">Net worth</p><p class="v">&#8377; &#9679;&#9679;,&#9679;&#9679;,&#9679;&#9679;&#9679;</p></div>
      <div class="jobs">{jobs_html()}</div>
    </div></div>
    {callouts_html()}
  </div>

  <p class="def">{LAW_LINE}</p>

  <footer>
    <div class="mono r">github.com/harish00506/Rekhon</div>
  </footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
