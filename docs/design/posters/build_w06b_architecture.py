"""
Why:        W06b explains the architecture to a newcomer. The first poster showed three stacked layers,
            which let a calculator seem to open the database. The code does not do that: a repository
            (the "go-between") reads storage, builds the calculator's input and returns the answer
            (FLOW.md section 2 and 4). The poster now draws the same four parts as the animation.
What:       writes the architecture sheet (1200x1280) in both themes, in W04's type scale, wash and
            footer: a headline, a diagram (Screens, Go-between, then Storage and Calculators side by
            side, with "asks" and "answers" arrows between), an AI band and the post's claim sentence.
Result:     w06b-architecture.html and w06b-architecture-dark.html, ready for Chrome.
Changelog:  2026-11-22: Created from build_w04_rules.py's layout with W06b's content.
            2026-11-22: Rebuilt as a diagram, copy moved to the restaurant comparison.
            2026-11-22: Added the go-between and put Storage and Calculators side by side, matching
            w06b-asks-answers.html. Order of the cards follows the data: screens, go-between, storage,
            calculators.
Input:      none. All content is literal below.
Output:     writes both HTML files, prints each path.

Every card line is a sentence from the post, in the post's order. Screens and Calculators are solid:
Arc002 fails the build if an Android plugin enters :domain:*, and ModuleBoundaries (2026-11-22) fails it if
a feature depends on another feature or on :core:database (ARC-001, ARC-005), or an engine on a feature or
on :core:database. The Go-between and Storage say "Not yet proven": nothing restricts who else may touch
storage (:app, :sync:backup and :data:repository all depend on :core:database). The AI card carries no
status: the post makes no enforcement claim about it.

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"

THEMES = {
    "": dict(
        canvas="#fefefe", ink="#0f1f1e", ink_2="#4e6160", ink_3="#9aabaa",
        line="#e2e8e7", accent="#00696e", card="#f3f8f7",
        glow="rgba(0, 105, 110, 0.26)", glow2="rgba(0, 105, 110, 0.15)",
    ),
    "-dark": dict(
        canvas="#0b1211", ink="#e2ecea", ink_2="#9bb0ae", ink_3="#5d7271",
        line="#182221", accent="#4fd8de", card="#111b1a",
        glow="rgba(79, 216, 222, 0.26)", glow2="rgba(79, 216, 222, 0.14)",
    ),
}

TITLE = "<em>A money app is built</em><br>like a restaurant."

ICONS = {
    "screens": '<rect x="13" y="5" width="18" height="34" rx="4"/><line x1="19" y1="33" x2="25" y2="33"/>',
    "go": '<path d="M7 15h28M29 9l6 6-6 6"/><path d="M37 29H9M15 23l-6 6 6 6"/>',
    "calculators": ('<rect x="9" y="5" width="26" height="34" rx="4"/><line x1="14" y1="13" x2="30" y2="13"/>'
                    '<circle cx="16" cy="21" r="1.2"/><circle cx="22" cy="21" r="1.2"/><circle cx="28" cy="21" r="1.2"/>'
                    '<circle cx="16" cy="28" r="1.2"/><circle cx="22" cy="28" r="1.2"/><circle cx="28" cy="28" r="1.2"/>'),
    "storage": ('<ellipse cx="22" cy="11" rx="12" ry="5"/><path d="M10 11v22c0 3 5.4 5 12 5s12-2 12-5V11"/>'
                '<path d="M10 22c0 3 5.4 5 12 5s12-2 12-5"/>'),
    "ai": '<path d="M22 5l3.5 10.5L36 19l-10.5 3.5L22 33l-3.5-10.5L8 19l10.5-3.5z"/>',
}

# (icon, name, the post's sentences, status label, state). Order is the post's order.
SCREENS = ("screens", "Screens", "Screens are the waiters. They show you things and take your taps.", "Enforced", "on")
GO = ("go", "Go-between", "The go-between is the runner. It fetches what’s needed and passes it along.", "Not yet proven", "off")
STORAGE = ("storage", "Storage", "Storage is the pantry: a locked database on your phone.", "Not yet proven", "off")
CALC = ("calculators", "Calculators", "Calculators are the chefs. There are about 30, and each does one job: a budget, a forecast, a loan.", "Enforced", "on")
AI = ("ai", "The AI", "The AI sits on top. It writes the sentence. It never picks the number.")
CLAIM = "<b>Two rules are enforced for real:</b> a screen can\u2019t reach another screen or the database, and a calculator can\u2019t hold phone code or reach a screen or the database."


def icon(name):
    """
    Why:        every card needs the same icon frame so the diagram reads as one family.
    What:       wraps an icon's paths in a stroked SVG.
    Result:     an inline SVG string, coloured by the .ico CSS class.
    Changelog:  2026-11-22: Created.
    Input:      name (key of ICONS).
    Output:     str of HTML.
    """
    return f'<svg class="ico" viewBox="0 0 44 44" fill="none" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">{ICONS[name]}</svg>'


def wide_card(spec):
    """
    Why:        Screens and the Go-between span the sheet, so they share one layout.
    What:       one full-width card: icon, name and sentence, status pill at the right.
    Result:     an HTML fragment.
    Changelog:  2026-11-22: Created.
    Input:      spec (tuple: icon, name, text, label, state).
    Output:     str of HTML.
    """
    ic, name, text, label, state = spec
    return (f'<div class="card wide {state}">{icon(ic)}<div class="txt"><p class="name">{name}</p>'
            f'<p class="line">{text}</p></div><p class="pill">{label}</p></div>')


def half_card(spec):
    """
    Why:        Storage and Calculators sit side by side, so the pill goes beside the name rather than
                beside a long sentence.
    What:       one half-width card: icon, name and pill on a top row, the sentence below.
    Result:     an HTML fragment.
    Changelog:  2026-11-22: Created.
    Input:      spec (tuple: icon, name, text, label, state).
    Output:     str of HTML.
    """
    ic, name, text, label, state = spec
    return (f'<div class="card half {state}"><div class="top">{icon(ic)}<p class="name">{name}</p>'
            f'<p class="pill">{label}</p></div><p class="line">{text}</p></div>')


def lane(x, tag):
    """
    Why:        the arrows between cards are what the poster is about, so each is built the same way.
    What:       one vertical track with its label centred on it, at x pixels from the stack's left edge.
    Result:     an HTML fragment.
    Changelog:  2026-11-22: Created.
    Input:      x (int, centre of the track); tag (str, label such as "&#8595; asks").
    Output:     str of HTML.
    """
    return f'<div class="lane" style="left:{x - 100}px"><div class="track"></div><p class="tag">{tag}</p></div>'


def sheet(theme):
    """
    Why:        the two sheets must be one drawing in two grounds, so the layout is written once and
                only the tokens change.
    What:       the whole 1200x1280 document.
    Result:     a complete standalone HTML string.
    Changelog:  2026-11-22: Created.
    Input:      theme (dict from THEMES).
    Output:     str of HTML.
    """
    t = theme
    ai_ic, ai_name, ai_text = AI
    gap1 = lane(270, "&#8595; asks") + lane(786, "&#8593; answers")
    gap2 = (lane(170, "&#8595; asks") + lane(346, "&#8593; data")
            + lane(710, "&#8595; hands over") + lane(886, "&#8593; answers"))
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
  h1 {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 84px; line-height: 1.06;
        letter-spacing: -0.034em; margin-top: 38px; }}

  .stack {{ margin-top: 30px; }}
  .card {{ border: 2px solid {t["line"]}; border-radius: 22px; background: {t["card"]}; }}
  .card.on {{ border-color: {t["accent"]}; background: {t["glow2"]}; }}
  .wide {{ display: grid; grid-template-columns: 56px 1fr auto; gap: 22px; align-items: center;
           padding: 18px 28px; }}
  .half {{ padding: 20px 26px 22px; }}
  .half .top {{ display: flex; align-items: center; gap: 18px; }}
  .half .pill {{ margin-left: auto; }}
  .half .line {{ margin-top: 12px; }}
  .ico {{ width: 56px; height: 56px; flex: none; stroke: {t["accent"]}; }}
  .name {{ font-family: "Bricolage", sans-serif; font-weight: 700; font-size: 32px; letter-spacing: -0.02em; }}
  .line {{ font-size: 22px; line-height: 1.3; color: {t["ink_2"]}; }}
  .wide .line {{ margin-top: 2px; }}
  .pill {{ font-weight: 700; font-size: 18px; padding: 6px 14px; border-radius: 99px;
           border: 2px solid {t["ink_3"]}; color: {t["ink_2"]}; white-space: nowrap; }}
  .on .pill {{ background: {t["accent"]}; border-color: {t["accent"]}; color: {t["canvas"]}; }}

  .gap {{ position: relative; }}
  .g1 {{ height: 62px; }} .g2 {{ height: 70px; }}
  .lane {{ position: absolute; top: 0; bottom: 0; width: 200px; }}
  .track {{ position: absolute; left: 50%; top: 4px; bottom: 4px; width: 3px; margin-left: -1.5px;
            background: {t["accent"]}; opacity: 0.45; border-radius: 2px; }}
  .tag {{ position: absolute; left: 50%; top: 50%; transform: translate(-50%, -50%);
          background: {t["canvas"]}; padding: 1px 8px; font-weight: 700; font-size: 18px;
          letter-spacing: 0.04em; color: {t["accent"]}; white-space: nowrap; }}
  .row2 {{ display: grid; grid-template-columns: 1fr 1fr; gap: 24px; }}

  .ai {{ margin-top: 20px; display: grid; grid-template-columns: 56px 1fr; gap: 22px; align-items: center;
         padding: 16px 28px; border: 2px dashed {t["accent"]}; border-radius: 22px; }}
  .ai .line {{ color: {t["ink"]}; font-size: 23px; margin-top: 0; }}
  .claim {{ margin-top: 20px; font-size: 24px; line-height: 1.32; letter-spacing: -0.012em; color: {t["ink_2"]}; }}
  .claim b {{ color: {t["accent"]}; font-weight: 700; }}
  footer {{ position: absolute; left: 72px; right: 72px; bottom: 40px; }}
  footer .r {{ font-size: 16px; color: {t["ink_3"]}; opacity: 0.75; }}
</style></head>
<body><div class="sheet">
  <header><div class="brand">Rekhon<span>Personal financial adviser</span></div></header>
  <div class="rule"></div>

  <h1>{TITLE}</h1>

  <div class="stack">
    {wide_card(SCREENS)}
    <div class="gap g1">{gap1}</div>
    {wide_card(GO)}
    <div class="gap g2">{gap2}</div>
    <div class="row2">{half_card(STORAGE)}{half_card(CALC)}</div>
  </div>

  <div class="ai">{icon(ai_ic)}<div class="txt"><p class="name">{ai_name}</p><p class="line">{ai_text}</p></div></div>

  <p class="claim">{CLAIM}</p>

  <footer><div class="mono r">github.com/harish00506/Rekhon</div></footer>
</div></body></html>
"""


for suffix, theme in THEMES.items():
    path = f"w06b-architecture{suffix}.html"
    with open(path, "w", encoding="utf-8") as fh:
        fh.write(sheet(theme))
    print(path)
