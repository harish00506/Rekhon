"""
Why:        W06b's poster shows "asks" and "answers" arrows as a still. A newcomer reads a still as
            decoration; watching one question travel down and the answer come back up is what shows
            the rule. The first version let a calculator ask storage directly, which the code does not
            do: a repository (the "go-between") reads storage, builds the calculator's input, calls it,
            and returns the answer (FLOW.md section 2 and 4). This version draws that.
What:       writes w06b-asks-answers.html, a 1200x1280 page in the poster's drawing whose whole look is
            a pure function of time, render(t). Open it and it plays a 9 second loop. Open it with
            ?t=3.2 and it shows that exact moment, which is how frames are captured for the video.
Result:     one HTML file. record_w06b_animation.sh turns it into an MP4 and a GIF.
Changelog:  2026-11-22: Created.
            2026-11-22: Added the go-between. Layout is now Screens, Go-between, then Storage and
            Calculators side by side, because the go-between talks to both and they never talk to
            each other. Loop grew from 7 to 9 seconds.
Input:      none. All content is literal below.
Output:     writes the HTML file, prints its path.

The story, one question: a screen asks the go-between; it asks storage for the saved data; storage hands
it back; the go-between gives the data and the question to a calculator; the calculator does the maths
and notes the rule; the answer goes back through the go-between to the screen, which shows the figure and
why. No figure is shown, because the animation draws a flow, not a result (P-03).

Note: a one-off asset generator, not app code. It stays flat and a sibling of the other builders.
"""

FONTS = "file:///home/harish/.claude/skills/canvas-design/canvas-fonts"
LOOP = 9.0  # seconds; record_w06b_animation.sh must use the same number

PAGE = """<!doctype html>
<html lang="en"><head><meta charset="utf-8"><title>Rekhon - asks and answers</title>
<style>
  @font-face { font-family: "Bricolage"; src: url("FONTS/BricolageGrotesque-Bold.ttf"); font-weight: 700; }
  @font-face { font-family: "Instrument"; src: url("FONTS/InstrumentSans-Regular.ttf"); font-weight: 400; }
  @font-face { font-family: "Instrument"; src: url("FONTS/InstrumentSans-Bold.ttf"); font-weight: 700; }
  :root { --canvas:#0b1211; --ink:#e2ecea; --ink2:#9bb0ae; --ink3:#5d7271; --line:#182221;
          --accent:#4fd8de; --card:#111b1a; --glow:rgba(79,216,222,.26); --glow2:rgba(79,216,222,.14); }
  * { margin:0; padding:0; box-sizing:border-box; }
  html, body { width:1200px; height:1280px; background:var(--canvas); color:var(--ink);
               font-family:"Instrument", system-ui, sans-serif; overflow:hidden; }
  .sheet { position:relative; width:1200px; height:1280px; padding:0 72px;
           background: radial-gradient(760px 560px at 96% -2%, var(--glow), transparent 64%),
                       radial-gradient(620px 480px at -4% 104%, var(--glow2), transparent 66%), var(--canvas); }
  header { padding-top:68px; display:flex; align-items:baseline; }
  .brand { font-weight:700; font-size:25px; letter-spacing:-.015em; }
  .brand span { font-weight:400; font-size:16px; letter-spacing:.13em; text-transform:uppercase;
                color:var(--ink3); margin-left:16px; }
  .rule { height:1px; background:var(--line); margin-top:18px; }
  h1 { font-family:"Bricolage", sans-serif; font-weight:700; font-size:84px; line-height:1.06;
       letter-spacing:-.034em; margin-top:36px; }
  h1 em { font-style:normal; color:var(--accent); }

  .stack { margin-top:28px; }
  .card { position:relative; height:140px; display:grid; grid-template-columns:60px 1fr; gap:18px;
          align-items:center; padding:0 24px; border:2px solid var(--line); border-radius:22px;
          background:var(--card); }
  .ico { width:56px; height:56px; stroke:var(--accent); }
  .name { font-family:"Bricolage", sans-serif; font-weight:700; font-size:32px; letter-spacing:-.02em; }
  .role { font-size:20px; color:var(--ink2); margin-top:2px; }
  .chip { position:absolute; right:20px; top:50%; transform:translateY(-50%); font-weight:700;
          font-size:18px; padding:8px 14px; border-radius:99px; background:var(--accent);
          color:var(--canvas); white-space:nowrap; opacity:0; }
  .row2 { display:grid; grid-template-columns:1fr 1fr; gap:24px; }

  .gap { position:relative; }
  .gap.g1 { height:122px; } .gap.g2 { height:150px; }
  .lane { position:absolute; top:0; bottom:0; width:300px; }
  .lane .track { position:absolute; left:50%; top:8px; bottom:8px; width:3px; margin-left:-1.5px;
                 background:var(--line); border-radius:2px; }
  .lane .tag { position:absolute; left:50%; top:50%; transform:translate(-50%,-50%); background:var(--canvas);
               padding:2px 8px; font-weight:700; font-size:18px; letter-spacing:.05em; color:var(--ink3);
               white-space:nowrap; }
  .tok { position:absolute; left:50%; top:0; transform:translateX(-50%); display:flex; align-items:center;
         gap:9px; padding:6px 14px 6px 9px; border-radius:99px; background:var(--accent);
         color:var(--canvas); font-weight:700; font-size:19px; white-space:nowrap; opacity:0;
         box-shadow:0 0 22px var(--glow); }
  .tok i { width:13px; height:13px; border-radius:50%; background:var(--canvas); display:block; }

  .cap { margin-top:24px; min-height:78px; font-size:29px; line-height:1.3; letter-spacing:-.015em;
         color:var(--ink2); }
  .cap b { color:var(--accent); }
  footer { position:absolute; left:72px; bottom:40px; font-size:16px; letter-spacing:.13em;
           text-transform:uppercase; color:var(--ink3); opacity:.75; }
</style></head>
<body><div class="sheet">
  <header><div class="brand">Rekhon<span>Personal financial adviser</span></div></header>
  <div class="rule"></div>
  <h1><em>Asks go down.</em><br>Answers come up.</h1>

  <div class="stack">
    <div class="card" id="c0">ICON_SCREENS<div><p class="name">Screens</p><p class="role">the waiters</p></div><p class="chip" id="chip0"></p></div>

    <div class="gap g1">
      <div class="lane" style="left:130px"><div class="track"></div><p class="tag" id="tag0">&#8595; asks</p><div class="tok" id="t0"><i></i><span></span></div></div>
      <div class="lane" style="left:626px"><div class="track"></div><p class="tag" id="tag5">&#8593; answers</p><div class="tok" id="t5"><i></i><span></span></div></div>
    </div>

    <div class="card" id="c1">ICON_GO<div><p class="name">Go-between</p><p class="role">the waiter&#8217;s runner</p></div><p class="chip" id="chip1"></p></div>

    <div class="gap g2">
      <div class="lane" style="left:20px"><div class="track"></div><p class="tag" id="tag1">&#8595; asks</p><div class="tok" id="t1"><i></i><span></span></div></div>
      <div class="lane" style="left:196px"><div class="track"></div><p class="tag" id="tag2">&#8593; data</p><div class="tok" id="t2"><i></i><span></span></div></div>
      <div class="lane" style="left:548px"><div class="track"></div><p class="tag" id="tag3">&#8595; hands over</p><div class="tok" id="t3"><i></i><span></span></div></div>
      <div class="lane" style="left:724px"><div class="track"></div><p class="tag" id="tag4">&#8593; answers</p><div class="tok" id="t4"><i></i><span></span></div></div>
    </div>

    <div class="row2">
      <div class="card" id="c2">ICON_STORE<div><p class="name">Storage</p><p class="role">the pantry</p></div><p class="chip" id="chip2"></p></div>
      <div class="card" id="c3">ICON_CALC<div><p class="name">Calculators</p><p class="role">the chefs</p></div><p class="chip" id="chip3"></p></div>
    </div>
  </div>

  <p class="cap" id="cap"></p>
  <footer>github.com/harish00506/Rekhon</footer>
</div>
<script>
"use strict";
const LOOP = LOOP_SECONDS;
// [start second, caption]. The visuals in render() are keyed to the same boundaries.
const CAPTIONS = [
  [0.0, "<b>1</b> &nbsp;A screen needs a figure, so it asks."],
  [0.8, "<b>2</b> &nbsp;It asks the go-between, not storage."],
  [1.8, "<b>3</b> &nbsp;The go-between asks storage for the saved data."],
  [2.8, "<b>4</b> &nbsp;Storage hands the data back."],
  [4.3, "<b>5</b> &nbsp;The go-between gives the data and the question to a calculator."],
  [5.3, "<b>6</b> &nbsp;The calculator does the maths and notes the rule it used."],
  [5.9, "<b>7</b> &nbsp;The answer goes back through the go-between."],
  [6.9, "<b>8</b> &nbsp;The go-between returns the figure and its rule to the screen."],
  [7.9, "<b>9</b> &nbsp;The screen shows the figure, and why."],
];
const clamp = (x) => Math.max(0, Math.min(1, x));
const ease = (x) => x < 0.5 ? 2*x*x : 1 - Math.pow(-2*x + 2, 2) / 2;
/** Progress 0..1 of time t inside [a, b]. */
const seg = (t, a, b) => clamp((t - a) / (b - a));
/** Fade in over `fi` seconds after a, fade out over `fo` seconds before b. */
const pulse = (t, a, b, fi = 0.2, fo = 0.2) => Math.min(clamp((t - a) / fi), clamp((b - t) / fo));

/** Move token `n` along its lane (p 0..1; dir 1 = down, -1 = up) and hide its lane tag while it is there. */
function place(n, label, a, b, dir, t) {
  const el = document.getElementById("t" + n), gap = el.parentElement.parentElement;
  const alpha = pulse(t, a, b, 0.15, 0.1), p = seg(t, a, b);
  const room = gap.clientHeight - el.offsetHeight;
  el.querySelector("span").textContent = label;
  el.style.top = ((dir === 1 ? ease(p) : 1 - ease(p)) * room) + "px";
  el.style.opacity = alpha;
  document.getElementById("tag" + n).style.opacity = 1 - alpha;
}
function chip(id, text, a) {
  const el = document.getElementById(id);
  if (text) el.textContent = text;
  el.style.opacity = a;
}
function card(id, on) {
  const el = document.getElementById(id);
  el.style.borderColor = on > 0.01 ? "var(--accent)" : "var(--line)";
  el.style.background = `color-mix(in srgb, var(--glow2) ${Math.round(on*100)}%, var(--card))`;
  el.style.opacity = 0.5 + 0.5 * on;
}

/** The whole picture at time t (seconds, 0..LOOP). Pure: same t, same pixels. */
function render(t) {
  card("c0", Math.max(pulse(t, 0.0, 1.0), pulse(t, 7.5, 9.0, 0.3, 0.0)));
  card("c1", Math.max(pulse(t, 1.6, 2.4), pulse(t, 3.9, 4.8), pulse(t, 6.5, 7.3)));
  card("c2", pulse(t, 2.6, 3.8));
  card("c3", pulse(t, 5.1, 6.5));

  place(0, "what\\u2019s my budget?", 0.8, 1.8, 1, t);
  place(1, "the saved data, please", 1.8, 2.8, 1, t);
  place(2, "the data", 3.3, 4.3, -1, t);
  place(3, "the data + the question", 4.3, 5.3, 1, t);
  place(4, "the figure + its rule", 5.9, 6.9, -1, t);
  place(5, "the figure + its rule", 6.9, 7.9, -1, t);

  chip("chip0", t < 4 ? "needs a figure" : "figure + why",
       Math.max(pulse(t, 0.1, 0.9), pulse(t, 7.9, 8.8, 0.2, 0.1)));
  chip("chip1", t < 5 ? "collects what\\u2019s needed" : "passes the answer on",
       Math.max(pulse(t, 3.9, 4.8, 0.25, 0.2), pulse(t, 6.5, 7.3, 0.25, 0.2)));
  chip("chip2", "hands over the data", pulse(t, 2.8, 3.6, 0.15, 0.15));
  chip("chip3", "maths + rule noted", pulse(t, 5.3, 6.4, 0.2, 0.2));

  let cap = CAPTIONS[0][1];
  for (const [at, html] of CAPTIONS) if (t >= at) cap = html;
  document.getElementById("cap").innerHTML = cap;
}

const q = new URLSearchParams(location.search).get("t");
document.fonts.ready.then(() => {
  if (q !== null) { render(parseFloat(q)); document.title = "ready"; return; }
  const start = performance.now();
  const tick = (now) => { render(((now - start) / 1000) % LOOP); requestAnimationFrame(tick); };
  requestAnimationFrame(tick);
});
</script>
</body></html>
"""

ICON = '<svg class="ico" viewBox="0 0 44 44" fill="none" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round">{}</svg>'
ICONS = {
    "ICON_SCREENS": '<rect x="13" y="5" width="18" height="34" rx="4"/><line x1="19" y1="33" x2="25" y2="33"/>',
    "ICON_GO": '<path d="M7 15h28M29 9l6 6-6 6"/><path d="M37 29H9M15 23l-6 6 6 6"/>',
    "ICON_CALC": ('<rect x="9" y="5" width="26" height="34" rx="4"/><line x1="14" y1="13" x2="30" y2="13"/>'
                  '<circle cx="16" cy="21" r="1.2"/><circle cx="22" cy="21" r="1.2"/><circle cx="28" cy="21" r="1.2"/>'
                  '<circle cx="16" cy="28" r="1.2"/><circle cx="22" cy="28" r="1.2"/><circle cx="28" cy="28" r="1.2"/>'),
    "ICON_STORE": ('<ellipse cx="22" cy="11" rx="12" ry="5"/><path d="M10 11v22c0 3 5.4 5 12 5s12-2 12-5V11"/>'
                   '<path d="M10 22c0 3 5.4 5 12 5s12-2 12-5"/>'),
}


def build():
    """
    Why:        the page is literal HTML with four icon slots and two constants, so one function fills them.
    What:       substitutes fonts, loop length and icons into PAGE.
    Result:     the finished HTML string.
    Changelog:  2026-11-22: Created. 2026-11-22: a fourth icon, for the go-between.
    Input:      none.
    Output:     str of HTML.
    """
    html = PAGE.replace("FONTS", FONTS).replace("LOOP_SECONDS", str(LOOP))
    for key, paths in ICONS.items():
        html = html.replace(key, ICON.format(paths))
    return html


with open("w06b-asks-answers.html", "w", encoding="utf-8") as fh:
    fh.write(build())
print("w06b-asks-answers.html")
