"""
Why:        W06 v2 redraws the receipt-photo sheet in the Rekhon Design System made in UX Pilot
            (Modern Mint #2DD4BF on Slate, Outfit headings, Inter body, rounded white cards), so the
            post looks like the app it describes rather than like the series' earlier sheets.
What:       writes the W06 sheet (1200x1280) in a light and a dark ground. The words are the same as
            v1 (build_w06_receipt.py), and every line on the sheet is word for word a line of the post.
Result:     w06-receipt-v2.html and w06-receipt-v2-dark.html, ready for Chrome to screenshot.
Changelog:  2026-11-11: Created from the design system's palette, type and card components.
            2026-11-11: Tip moved into a mint-tinted card; hero and cards given more room.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Design-system parts used: the mint hero card (32px radius, faded icon in the corner), the action card
(white, 24px radius, slate-light border, a 48px icon tile on slate-bg), and the uppercase 10px status
labels from the budget card. Inter and Font Awesome load from Google Fonts and cdnjs, so render online.

Note: a one-off asset generator, not app code, and a sibling of the other builders on purpose.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

# The design system's five colours, and for the dark ground the same roles one step darker. The dark
# card colour (#16213A) is not in the system: it is Slate Dark lifted enough for a card to separate.
THEMES = {
    "w06-receipt-v2": dict(
        bg="#F8FAFC", card="#FFFFFF", ink="#0F172A", ink_2="#64748B", line="#CBD5E1",
        tile="#F8FAFC", mint="#2DD4BF", on_mint="#0F172A", check_bg="#2DD4BF", check_fg="#FFFFFF",
    ),
    "w06-receipt-v2-dark": dict(
        bg="#0F172A", card="#16213A", ink="#F8FAFC", ink_2="#94A3B8", line="#24324D",
        tile="#0F172A", mint="#2DD4BF", on_mint="#0F172A", check_bg="#2DD4BF", check_fg="#0F172A",
    ),
}

# Each step is word for word a line of the post: (icon, text, done). The last is the open one.
STEPS = [
    ("fa-eraser", "It removes the hidden location.", True),
    ("fa-mobile-screen", "It reads the receipt on the phone, not on a server.", True),
    ("fa-lock", "It locks the photo with encryption, so only Rekhon can open it.", True),
    ("fa-flask", "A test on a real phone that checks the location is really gone", False),
]

HEADLINE = "A receipt photo can save where you were standing."
SETUP = "Before Rekhon keeps a receipt photo, it does three things:"
OPEN_LABEL = "Not done yet"
TIP = 'You can check your own phone today. Look for "location tags" or "save location" in your camera settings.'


def steps_html():
    """
    Why:        the three done steps and the one open step must read as one list with one difference,
                so they share the action-card markup and only the status changes.
    What:       one card per step: icon tile, the post's line, and a status on the right (a mint
                check when done, the "Not done yet" pill when not). No numbers beside the text.
    Result:     an HTML fragment for the middle of the sheet.
    Changelog:  2026-11-11: Created.
    Input:      none.
    Output:     str of HTML.
    """
    cards = []
    for icon, text, done in STEPS:
        status = (
            '<span class="check"><i class="fa-solid fa-check"></i></span>'
            if done else f'<span class="pill">{OPEN_LABEL}</span>'
        )
        cards.append(
            f'<div class="card {"done" if done else "open"}">'
            f'<span class="tile"><i class="fa-solid {icon}"></i></span>'
            f'<p class="text">{text}</p>{status}</div>'
        )
    return "\n    ".join(cards)


def sheet(t):
    """
    Why:        the two grounds must be one drawing, so the layout is written once and only the
                tokens change.
    What:       the whole 1200x1280 document: brand row, mint hero card with the headline, the setup
                line, four step cards, the tip, and the repo URL.
    Result:     a complete standalone HTML string.
    Changelog:  2026-11-11: Created.
    Input:      t (dict from THEMES).
    Output:     str of HTML.
    """
    return f"""<!doctype html>
<html lang="en"><head><meta charset="utf-8"><title>Rekhon</title>
<link href="https://fonts.googleapis.com/css2?family=Inter:wght@400;500;600;700&display=swap" rel="stylesheet">
<link rel="stylesheet" href="https://cdnjs.cloudflare.com/ajax/libs/font-awesome/6.4.0/css/all.min.css">
<style>
  @font-face {{ font-family: "Outfit"; src: url("{FONTS}/Outfit-Bold.ttf"); font-weight: 700; }}
  * {{ margin: 0; padding: 0; box-sizing: border-box; }}
  html, body {{ width: 1200px; height: 1280px; background: {t["bg"]}; color: {t["ink"]};
                font-family: "Inter", system-ui, sans-serif; }}
  .sheet {{ position: relative; width: 1200px; height: 1280px; overflow: hidden; padding: 64px 72px; }}

  header {{ display: flex; align-items: center; gap: 14px; }}
  .logo {{ width: 40px; height: 40px; border-radius: 12px; background: {t["mint"]}; color: {t["on_mint"]};
           display: flex; align-items: center; justify-content: center; font-size: 18px; }}
  .brand {{ font-family: "Outfit"; font-weight: 700; font-size: 28px; letter-spacing: -0.01em; }}
  .sub {{ font-size: 14px; font-weight: 700; letter-spacing: 0.12em; text-transform: uppercase;
          color: {t["ink_2"]}; margin-left: 6px; }}

  .hero {{ position: relative; overflow: hidden; margin-top: 40px; background: {t["mint"]};
           color: {t["on_mint"]}; border-radius: 32px; padding: 56px 56px 60px; }}
  .hero .kicker {{ font-size: 20px; font-weight: 500; opacity: 0.7; }}
  .hero h1 {{ position: relative; z-index: 1; font-family: "Outfit"; font-weight: 700; font-size: 80px;
              line-height: 1.04; letter-spacing: -0.03em; margin-top: 0; max-width: 1000px; }}
  .hero .ghost {{ position: absolute; right: -10px; bottom: -40px; font-size: 300px; opacity: 0.1; }}

  .setup {{ font-size: 24px; color: {t["ink_2"]}; margin: 36px 0 18px; }}
  .card {{ display: flex; align-items: center; gap: 22px; background: {t["card"]};
           border: 1px solid {t["line"]}; border-radius: 24px; padding: 22px 26px; margin-top: 14px;
           box-shadow: 0 1px 2px rgba(15, 23, 42, 0.05); }}
  .tile {{ flex: none; width: 56px; height: 56px; border-radius: 16px; background: {t["tile"]};
           display: flex; align-items: center; justify-content: center; font-size: 22px; color: {t["ink"]}; }}
  .text {{ flex: 1; font-size: 26px; font-weight: 600; line-height: 1.3; letter-spacing: -0.01em; }}
  .check {{ flex: none; width: 36px; height: 36px; border-radius: 50%; background: {t["check_bg"]};
            color: {t["check_fg"]}; display: flex; align-items: center; justify-content: center; font-size: 16px; }}
  .open {{ border-style: dashed; background: transparent; box-shadow: none; }}
  .open .text, .open .tile {{ color: {t["ink_2"]}; }}
  .pill {{ flex: none; font-size: 14px; font-weight: 700; letter-spacing: 0.08em; text-transform: uppercase;
           color: {t["ink_2"]}; border: 1px solid {t["line"]}; border-radius: 999px; padding: 8px 14px; }}

  .tip {{ display: flex; gap: 22px; align-items: center; margin-top: 28px; padding: 22px 26px;
          border-radius: 24px; background: rgba(45, 212, 191, 0.12); }}
  .tip .tile {{ background: {t["mint"]}; color: {t["on_mint"]}; }}
  .tip p {{ font-size: 22px; line-height: 1.45; color: {t["ink"]}; }}
  footer {{ position: absolute; left: 72px; bottom: 44px; font-size: 15px; letter-spacing: 0.12em;
            text-transform: uppercase; color: {t["ink_2"]}; opacity: 0.8; }}
</style></head>
<body><div class="sheet">
  <header>
    <span class="logo"><i class="fa-solid fa-shield-halved"></i></span>
    <span class="brand">Rekhon</span><span class="sub">Personal financial adviser</span>
  </header>

  <div class="hero">
    <h1>{HEADLINE}</h1>
    <i class="fa-solid fa-location-dot ghost"></i>
  </div>

  <p class="setup">{SETUP}</p>
    {steps_html()}

  <div class="tip"><span class="tile"><i class="fa-solid fa-camera"></i></span><p>{TIP}</p></div>
  <footer>github.com/harish00506/Rekhon</footer>
</div></body></html>
"""


for name, theme in THEMES.items():
    with open(f"{name}.html", "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(f"{name}.html")
