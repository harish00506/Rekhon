"""
Why:        the profile used LinkedIn's default banner, which says nothing about the work.
What:       writes the 1584x396 banner in the Rekhon posters' type and teal. The left 40% stays empty,
            because the profile photo covers it on desktop and part of it on a phone.
Result:     banner.html, ready for Chrome to screenshot.
Changelog:  2026-12-27: Created.
Input:      none. Output: writes banner.html next to this file.

Note: a one-off asset generator, flat like the poster builders.
"""

from pathlib import Path

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

HTML = f"""<!doctype html><html lang="en"><head><meta charset="utf-8"><title>Banner</title><style>
@font-face {{ font-family: B; src: url("{FONTS}/BricolageGrotesque-Bold.ttf"); }}
@font-face {{ font-family: I; src: url("{FONTS}/InstrumentSans-Regular.ttf"); }}
* {{ margin: 0; box-sizing: border-box; }}
body {{ width: 1584px; height: 396px; background: #0b1211; color: #e2ecea; }}
main {{ position: absolute; left: 640px; top: 0; height: 396px; display: flex; flex-direction: column;
        justify-content: center; }}
h1 {{ font: 80px/1 B; letter-spacing: -0.04em; }}
h1 em {{ font-style: normal; color: #4fd8de; }}
p {{ font: 30px/1.3 I; letter-spacing: -0.01em; color: #a5b8b6; margin-top: 26px; }}
</style></head><body><main><h1>Numbers from code.<br><em>Words from AI.</em></h1>
<p>AI agents, checked before they&rsquo;re trusted &middot; harishg.com</p></main></body></html>"""

if __name__ == "__main__":
    Path(__file__).with_name("banner.html").write_text(HTML, encoding="utf-8")
