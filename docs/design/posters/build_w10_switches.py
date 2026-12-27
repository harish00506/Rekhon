"""
Why:        W10 is about permission, and the series' earlier sheets explained privacy in rows of text.
            This one shows it: four switches, all off, and the app still working.
What:       writes the sheet (1080x1350, the 4:5 shape that fills more of a phone's feed than the
            series' 1200x1280) in both themes. Colour means "on", so with every switch off the only
            colour on the sheet is the headline's last line.
Result:     w10-switches.html and w10-switches-dark.html, ready for Chrome to screenshot.
Changelog:  2026-12-27: Created.
            Same day: the card states the cloud AI's real policy; the first version said it was unknown.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every word is the post's own. The headline is the post's first line, shortened. Each row is one
numbered item of the post, word for word. The card is the post's line about the cloud AI, shortened.

Design: "a switchboard at rest". Blended from three Refero references, no values copied: oversized
type and near-monochrome restraint (14islands), hairline ledger rows and exact controls (Modern
Treasury), colour used only as a switched-on signal (Nuxt). Type and teal stay the series' own.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders,
so a change to this sheet can never silently redraw another week's.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

THEMES = {
    "w10-switches": dict(
        canvas="#fdfefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#647573", line="#d5dedd",
        accent="#00696e", track="#dfe6e5", knob="#ffffff", edge="#82918f", card="#eef3f2",
    ),
    "w10-switches-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#a5b8b6", ink_3="#839694", line="#24312f",
        accent="#4fd8de", track="#1b2625", knob="#93a5a3", edge="#6b7e7c", card="#141e1d",
    ),
}

# The post's four numbered items, word for word: (first sentence, the rest).
ROWS = [
    ("Read my bank messages.", "They are read on the phone and sent nowhere."),
    ("Fetch market prices.", "Not connected yet. When it is, only a name goes out, like gold."),
    ("Ask a cloud AI.", "It gets the topic and the final figures, never your transactions."),
    ("Save a backup elsewhere.", "It&rsquo;s locked with your passphrase before it leaves."),
]


def rows_html():
    """
    Why:        the four rows differ only in their words, so they are drawn by one loop.
    What:       number, permission, what it gives away, and a switch in the off position.
    Result:     an HTML fragment for the list.
    Changelog:  2026-12-27: Created.
    Input:      none.
    Output:     str of HTML.
    """
    return "\n    ".join(
        f'<li><span class="n">{n}</span><div><h2>{name}</h2><p>{gives}</p></div>'
        f'<span class="sw"><i></i></span></li>'
        for n, (name, gives) in enumerate(ROWS, start=1)
    )


def sheet(t):
    """
    Why:        the two sheets must be one drawing on two grounds, so the layout is written once.
    What:       the whole 1080x1350 document: brand, headline, four switches, card, footer.
    Result:     a complete standalone HTML string.
    Changelog:  2026-12-27: Created.
    Input:      t (dict from THEMES).
    Output:     str of HTML.
    """
    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><title>Rekhon</title>
<style>
  @font-face {{ font-family: "Bricolage"; src: url("{FONTS}/BricolageGrotesque-Bold.ttf"); font-weight: 700; }}
  @font-face {{ font-family: "Instrument"; src: url("{FONTS}/InstrumentSans-Regular.ttf"); font-weight: 400; }}
  @font-face {{ font-family: "Instrument"; src: url("{FONTS}/InstrumentSans-Bold.ttf"); font-weight: 700; }}
  * {{ margin: 0; padding: 0; box-sizing: border-box; }}
  html, body {{ width: 1080px; height: 1350px; }}
  .sheet {{ position: relative; width: 1080px; height: 1350px; overflow: hidden; padding: 56px 64px;
            background: {t["canvas"]}; color: {t["ink"]}; font-family: "Instrument", sans-serif; }}
  .brand {{ font-weight: 700; font-size: 28px; letter-spacing: -0.015em; }}
  .brand span {{ font-weight: 400; font-size: 22px; letter-spacing: 0; color: {t["ink_3"]}; margin-left: 12px; }}
  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 118px; line-height: 0.95;
        letter-spacing: -0.045em; margin: 44px 0 0 -5px; }}
  h1 em {{ font-style: normal; color: {t["accent"]}; }}
  ul {{ list-style: none; margin-top: 46px; border-top: 2px solid {t["ink"]}; }}
  li {{ display: grid; grid-template-columns: 52px 1fr 124px; align-items: center; height: 140px;
        border-bottom: 1.5px solid {t["line"]}; }}
  .n {{ font-size: 30px; font-weight: 700; color: {t["ink_3"]}; align-self: start; padding-top: 33px; }}
  h2 {{ font-size: 40px; font-weight: 700; line-height: 1.15; letter-spacing: -0.025em; }}
  li p {{ margin-top: 6px; font-size: 27px; line-height: 1.25; letter-spacing: -0.012em; color: {t["ink_2"]}; }}
  .sw {{ justify-self: end; width: 108px; height: 60px; border-radius: 30px; background: {t["track"]};
         border: 2.5px solid {t["edge"]}; padding: 6px; }}
  .sw i {{ display: block; width: 43px; height: 43px; border-radius: 50%; background: {t["knob"]};
           border: 2.5px solid {t["edge"]}; }}
  .card {{ margin-top: 32px; padding: 24px 28px; background: {t["card"]}; border-radius: 6px;
           font-size: 30px; line-height: 1.3; letter-spacing: -0.015em; }}
  footer {{ position: absolute; left: 64px; bottom: 44px; font-size: 22px; color: {t["ink_3"]}; }}
</style></head>
<body><div class="sheet">
  <div class="brand">Rekhon<span>Personal finance, on your phone</span></div>
  <h1>Four permissions.<br>Say no to all four.<br><em>It still works.</em></h1>
  <ul>
    {rows_html()}
  </ul>
  <p class="card"><b>One promise I can&rsquo;t make:</b> what the cloud AI does next. Its policy: kept 30 days by default, used for training unless you opt out.</p>
  <footer>github.com/harish00506/Rekhon</footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
