"""
Why:        a second W09 option built on one contrast a reader gets at a glance: what a user pictures
            after tapping Erase (the app's own "Everything has been erased") against what the device
            run found still on the phone. The idea is Laws of UX's Mental Model, shown, not named.
What:       writes the sheet (1200x1280) in both themes, in the series' tokens, type and footer, with a
            new body: a two-panel comparison, "What you picture" against "What the phone still had".
Result:     w09-mental-model.html and w09-mental-model-dark.html, ready for Chrome to screenshot.
Changelog:  2026-12-16: Created, as option B for W09 beside build_w09_erase.py.
            2026-12-16: Law name and definition removed; full-size headline; the phone shows the
            app's real done-screen title; the card is the post's own law line, so the post is unchanged.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

The headline is the post's first paragraph shortened, as on every sheet. Each item on the right is a
noun phrase from the post with its status from the post. The facts trace to ADR-0060 sections 1, 5
and 6. The phone's text is erase_done in feature/settings strings.xml. The card is the post's
second-to-last line, word for word.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to this sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The series' token sets, copied rather than imported on purpose (see the note above).
THEMES = {
    "w09-mental-model": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e", panel="#f3f7f6",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "w09-mental-model-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de", panel="#111b1a",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

# The app's own done-screen title (erase_done), and the post's second-to-last line, word for word.
DONE_TITLE = "Everything has been erased"
LAW_LINE = "&ldquo;Erased&rdquo; is a promise. Prove it on a real phone."

# What the device still held after the erase, in the post's words, with what became of each.
# state: "done" (solid marker), "fixed" (half-filled), "open" (hollow, outside the app's reach).
LEFTOVERS = [
    ("The key", "Destroyed first", "done"),
    ("The widget's copy of the net worth", "Found, fixed", "fixed"),
    ("Nine background jobs", "Found, fixed", "fixed"),
    ("A backup file you saved elsewhere", "Out of reach. The screen says so.", "open"),
]


def leftovers_html():
    """
    Why:        an item and what became of it must never drift apart, so they are built as one row.
    What:       the right panel's list: a marker filled by state, the item, and its status beneath.
    Result:     an HTML fragment for the right panel.
    Changelog:  2026-12-16: Created.
    Input:      none.
    Output:     str of HTML.
    """
    rows = []
    for item, status, state in LEFTOVERS:
        rows.append(
            f'<li class="{state}"><span class="dot"></span>'
            f'<div><p class="item">{item}</p><p class="status">{status}</p></div></li>'
        )
    return "\n        ".join(rows)


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, so the layout is written once and
                only the tokens change.
    What:       the whole 1200x1280 document: header, headline, the two-panel comparison, the
                post's law line, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-12-16: Created. Same day: law eyebrow removed, phone given its done screen.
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

  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 88px; line-height: 1.02;
        letter-spacing: -0.036em; margin-top: 60px; }}
  h1 em {{ font-style: normal; color: {t["accent"]}; }}

  .compare {{ margin-top: 44px; display: grid; grid-template-columns: 1fr 1.45fr; gap: 20px; }}
  .panel {{ border-radius: 22px; padding: 30px 32px; background: {t["panel"]};
            border: 1px solid {t["line"]}; }}
  .panel h2 {{ font-size: 16px; font-weight: 700; color: {t["ink_3"]}; }}
  .picture {{ display: flex; flex-direction: column; }}
  .phone {{ margin: 26px auto 0; width: 170px; height: 280px; border-radius: 30px;
            border: 3px solid {t["ink_3"]}; position: relative; display: flex;
            flex-direction: column; align-items: center; justify-content: center; padding: 0 18px;
            background: {t["canvas"]}; }}
  .tick {{ width: 54px; height: 54px; border-radius: 50%; background: {t["accent"]};
           color: {t["canvas"]}; font-size: 30px; font-weight: 700; display: flex;
           align-items: center; justify-content: center; }}
  .donemsg {{ margin-top: 14px; text-align: center; font-size: 19px; font-weight: 700; line-height: 1.25; }}
  .phone::before {{ content: ""; position: absolute; top: 12px; left: 50%; width: 44px; height: 6px;
                    margin-left: -22px; border-radius: 3px; background: {t["ink_3"]}; opacity: 0.6; }}
  .nothing {{ margin-top: 26px; text-align: center; font-family: "Bricolage", sans-serif;
              font-size: 34px; letter-spacing: -0.02em; }}
  .reality {{ border: 2px solid {t["accent"]}; }}
  .reality h2 {{ color: {t["accent"]}; }}
  ul {{ list-style: none; margin-top: 14px; }}
  li {{ display: grid; grid-template-columns: 46px 1fr; align-items: start; padding: 17px 0;
        border-top: 1px solid {t["line"]}; }}
  li:first-child {{ border-top: none; }}
  .dot {{ width: 24px; height: 24px; margin-top: 5px; border-radius: 50%;
          border: 2.5px solid {t["accent"]}; }}
  li.done .dot {{ background: {t["accent"]}; }}
  .fixed .dot {{ background: {t["glow"]}; }}
  .item {{ font-size: 27px; line-height: 1.22; letter-spacing: -0.015em; }}
  .status {{ margin-top: 4px; font-size: 20px; font-weight: 700; color: {t["accent"]}; }}
  .open .status {{ color: {t["ink_2"]}; }}

  .def {{ margin-top: 36px; padding: 22px 28px; border-left: 4px solid {t["accent"]};
          background: {t["glow2"]}; border-radius: 0 14px 14px 0;
          font-family: "Bricolage", sans-serif; font-size: 29px; line-height: 1.25;
          letter-spacing: -0.02em; }}

  footer {{ position: absolute; left: 72px; right: 72px; bottom: 46px; display: flex; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header>
    <div class="brand">Rekhon<span>Personal financial adviser</span></div>
  </header>
  <div class="rule"></div>

  <h1><em>Every test passed.</em><br>The net worth was<br>still there.</h1>

  <div class="compare">
    <div class="panel picture">
      <h2 class="mono">What you picture</h2>
      <div class="phone"><span class="tick">&#10003;</span><p class="donemsg">{DONE_TITLE}</p></div>
      <p class="nothing">Nothing left.</p>
    </div>
    <div class="panel reality">
      <h2 class="mono">What the phone still had</h2>
      <ul>
        {leftovers_html()}
      </ul>
    </div>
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
