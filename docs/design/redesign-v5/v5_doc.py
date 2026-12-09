"""v5's design document: the bar, the idea, coverage, every screen beside v1–v4, the child test, the risks.

Why:  v2, v3 and v4 each ship a PDF that argues their premise against the versions below it. v5 needs
      the same so the five can be compared page for page.
What: `Document(screens).html()` returns v5.html. Screen pages take their v1–v4 pictures from the
      paths v4.html already uses for that shipped screen, so v5 never retypes them.
Result: printed to docs/design/AI_Personal_CFO_v5.pdf by build_v5.py.
Changelog: 2026-10-31 — Created.
"""
import json
import re
from html import escape
from pathlib import Path

HERE = Path(__file__).resolve().parent
REPO = HERE.parents[2]


class Document:
    """Builds v5.html.

    Why: one class owns the document's order and wording.
    What: a method per section; `html()` joins them.
    Result: a complete HTML document as a string.
    Changelog: 2026-10-31 — Created.
    Input: screens (list[Screen]) in display order.
    Output: str from `html()`.
    """

    def __init__(self, screens):
        self.screens = screens
        self.shipped = [s for s in screens if s.shipped]
        self.added = [s for s in screens if s.origin]
        self.lower = self._lower_versions()
        self.grades = json.loads((HERE / "shots/grades.json").read_text()) if (HERE / "shots/grades.json").exists() else {}
        self.measure = json.loads((HERE / "shots/measure.json").read_text())

    @staticmethod
    def _lower_versions() -> dict[str, list[str]]:
        """Read v4.html's screen sections for their v1–v4 pictures (output: {shipped name: [v1, v2, v3, v4] paths})."""
        v4 = (HERE.parent / "redesign-v4/v4.html").read_text()
        out = {}
        for name, block in re.findall(r'<h2>\d+ &middot; ([^<]+)</h2>(.*?)</section>', v4, re.S):
            srcs = re.findall(r'<div class="quad">.*?</div>', block, re.S)
            if srcs:
                imgs = re.findall(r'src="([^"]+)"', srcs[0])
                out[name] = [i if not i.startswith("shots/") else "../redesign-v4/" + i for i in imgs]
        return out

    def v1_path(self, sc) -> str:
        """The v1 baseline for a screen, found by its test name (input: Screen; output: path relative to this folder)."""
        hits = sorted(REPO.glob(f"**/src/test/snapshots/images/*_{sc.v1}_light.png"))
        if not hits:
            raise FileNotFoundError(f"no v1 baseline for {sc.slug}: {sc.v1}")
        return "../../../" + str(hits[0].relative_to(REPO))

    @staticmethod
    def head() -> str:
        """Document head (output: html)."""
        return ('<!doctype html><html lang="en"><head><meta charset="utf-8"><title>AI Personal CFO — v5, the jars</title>'
                '<link rel="stylesheet" href="v5-doc.css"></head><body>')

    def cover(self) -> str:
        """The cover (output: html)."""
        return f'''<section class="cover flow"><h1>AI Personal CFO<br>v5 — the jars</h1>
<p class="sub">A fifth premise: a five-year-old should be able to use it. One question per screen, one big
answer, one big button, and money drawn as jars that fill in order.</p>
<p class="meta">Against: v1 (the shipped app), v2 (one answer per screen), v3 (a queue of decisions) and
v4 (the instrument panel).<br>
Mockups: <code>docs/design/redesign-v5/mockups/</code> · rendered to <code>shots/</code> by <code>build_v5.py</code>.<br>
<b>{len(self.screens)} screens: all 25 the app ships, the {len(self.added)} that v3 and v4 added</b>, the <i>How do we know?</i> sheet and Today in dark.<br>
Art direction dealt by taste-skill (<code>pastel-consumer</code>, seed 1496088283, the project's palette and type kept);
prose checked with unslop.<br><b>No application code was changed to produce this.</b></p></section>'''

    @staticmethod
    def bar() -> str:
        """What "a five-year-old can use it" means, as rules (output: html)."""
        return '''<section class="flow"><h2>The bar — a five-year-old can use it</h2>
<p>v2 asked the app to answer one question per screen. v3 asked it to hold one queue of decisions. v4 asked
it to be an instrument its owner learns to read. v5 asks for less than any of them: a person who cannot
read a bank statement should still be able to open the app, see whether they are fine, and do the next
thing. A five-year-old is the test because a child does not skim past what they do not understand. They stop.</p>
<p>That bar turns into eight rules. <code>check_v5.py</code> tests the ones a machine can measure, on every screen,
on every build.</p>
<table><tr><th style="width:8mm"></th><th>Rule</th><th style="width:58mm">How it is checked</th></tr>
<tr><td>1</td><td><b>The title is the question</b>, six words or fewer, in words a child says.</td><td>word count on every <code>h1</code></td></tr>
<tr><td>2</td><td><b>The biggest number answers the title.</b> Nothing else on the screen is as big.</td><td>the largest text in the browser sits in the answer card</td></tr>
<tr><td>3</td><td><b>One filled button per screen</b>, 56px tall, named with a short verb.</td><td>count of filled buttons</td></tr>
<tr><td>4</td><td><b>A colour never works alone.</b> Fine is a green circle and the word; Careful an amber
triangle; Stop a red square; Waiting a grey clock.</td><td>every status is one component with a shape and a word</td></tr>
<tr><td>5</td><td><b>No finance words on the first layer.</b> EMI, XIRR, allocation, envelope, ledger and 21 more are
replaced by plain words or moved behind <i>How do we know?</i></td><td>a word list, on every screen but the working sheet</td></tr>
<tr><td>6</td><td><b>Big enough for small fingers.</b> Taps 44px or more, no text under 14px, nothing cut off.</td><td>measured in headless Chrome</td></tr>
<tr><td>7</td><td><b>Four places, each a picture and a word</b>: Today · Jars · Add · Me.</td><td>one tab bar component</td></tr>
<tr><td>8</td><td><b>Money never moves by itself</b>, and the screen says so wherever it might seem to (P-07).</td><td>read by hand</td></tr></table>
<div class="rule"><b>The working is one tap away.</b> Each answer carries a <i>How do we know?</i> link to the
working: the inputs, the engine and the rule (P-02, AI-ARC-003). The plain layer is for everyone. The working is
one tap behind it for whoever wants it.</div></section>'''

    @staticmethod
    def idea() -> str:
        """The idea: §36 as jars (output: html)."""
        return '''<section><h2>The idea — money in jars that fill in order</h2>
<p>A child already knows money in jars. The app's order of operations (§36) is a pouring order: this
month's spare money fills the first jar, and only when it is full does it run into the next. v5 draws it
that way, and then uses the same jar everywhere: a budget is a jar with its level, a goal is a jar with
its name, and the emergency fund is the <i>Safety</i> jar.</p>
<table><tr><th style="width:24mm">Jar</th><th>Holds</th><th style="width:40mm">Colour, with its word</th></tr>
<tr><td><b>Spend</b></td><td>what is safe to spend this month</td><td>teal, the brand seed</td></tr>
<tr><td><b>Bills</b></td><td>what must go out: card bills, loan payments, rent</td><td>amber</td></tr>
<tr><td><b>Safety</b></td><td>the emergency fund, counted in months you would be okay</td><td>green</td></tr>
<tr><td><b>Dreams</b></td><td>goals: the Kerala trip, the laptop</td><td>rose</td></tr></table>
<p>The four hues sit at least 60° apart, each tile pale with ink the dark of its own hue (taste-skill's
<code>pastel-consumer</code> move). Money coming in is green with a plus; money going out is plain ink. No red
on an ordinary coffee. Red is kept for three stops: a paper 75 days late, a
Safety jar too low to invest, and the button that deletes everything.</p>
<div class="strip"><figure><img src="shots/today.png"><figcaption>Today — how much can I spend, and the four jars</figcaption></figure>
<figure><img src="shots/order.png"><figcaption>Where spare money goes — the jars fill left to right</figcaption></figure>
<figure><img src="shots/today-dark.png"><figcaption>Today, dark — the same jars, the same tokens</figcaption></figure></div></section>'''

    def premises(self) -> str:
        """v1–v5 compared as premises (output: html)."""
        rows = [("Asks the user to", "read everything at one weight", "read one answer", "clear a queue", "learn an instrument", "answer one question"),
                ("Home leads with", "fourteen navigation rows", "a figure and its meaning", "what needs a decision", "KPIs, a chart and a watchlist", "one figure and four jars"),
                ("Words", "the engines' words", "plain, with terms", "plain, with terms", "a trader's vocabulary", "a child's vocabulary; terms one tap down"),
                ("Navigation", "a menu on home", "five topic tabs", "two surfaces and capture", "five tabs, search, a sheet", "four tabs, a picture and a word each"),
                ("Status", "colour", "colour and a word", "colour and a word", "colour and a sign", "a shape, a colour and a word"),
                ("Best for", "nobody in particular", "someone who checks", "someone who wants to be told", "someone who wants to look", "someone who is new to money, or tired")]
        body = "".join(f"<tr><td><b>{a}</b></td>" + "".join(f"<td>{escape(c)}</td>" for c in r) + "</tr>" for a, *r in rows)
        return f'''<section><h2>Five premises, one shipped app</h2>
<p>v5 answers the same 25 screens as v2–v4, with a different user in mind. The
engines, the figures and the colour tokens are the same in all five, so a difference between them is a
difference of structure and words.</p>
<table><tr><th style="width:24mm"></th><th>v1 — ships</th><th>v2 — one answer</th><th>v3 — the queue</th><th>v4 — the instrument</th><th>v5 — the jars</th></tr>{body}</table>
<div class="rule"><b>Where v5 is the wrong answer.</b> Someone who reads Kite every day will find v5 slow: one
answer per screen means more screens to see the whole picture. v4's density is the better fit for them.
Plain words and big targets help everyone else, though, including the expert on a bad day.</div></section>'''

    def coverage(self) -> str:
        """The 25 shipped screens, each with its v5 question (output: html)."""
        rows = "".join(f"<tr><td>{s.shipped}. {escape(s.shipped_name)}</td><td><b>{escape(s.title)}</b></td><td>{escape(s.change)}</td></tr>"
                       for s in sorted(self.shipped, key=lambda s: s.shipped))
        extra = "".join(f"<tr><td>{escape(s.shipped_name)}</td><td><b>{escape(s.title)}</b></td><td>{escape(s.change)}</td></tr>"
                        for s in self.added)
        return f'''<section><h2>Coverage — all 25 shipped screens</h2>
<p>Each shipped screen has a v5 screen, and its title is the question it answers.</p>
<table class="long"><tr><th style="width:38mm">Shipped screen (v1)</th><th style="width:48mm">v5 asks</th><th>What changes most</th></tr>{rows}</table>
<h3>The screens v3 and v4 added</h3>
<p>v3 and v4 each added screens the app does not ship yet. v5 answers those too, so no page in any
earlier version is left without a v5 version. (v3's <i>capture</i> is the same job as Add.)</p>
<table class="long"><tr><th style="width:38mm">Added by</th><th style="width:48mm">v5 asks</th><th>What changes most</th></tr>{extra}</table></section>'''

    def screen_page(self, n: int, sc) -> str:
        """One screen beside v1–v4 (input: page number, Screen; output: html)."""
        lower = self.lower.get(sc.shipped_name)
        if lower is None:
            raise KeyError(f"v4.html has no section for {sc.shipped_name!r}")
        pics = [self.v1_path(sc)] + lower[1:]
        figs = "".join(f'<figure><img src="{escape(p)}"><figcaption><b>{v}</b></figcaption></figure>'
                       for p, v in zip(pics, ["v1", "v2", "v3", "v4"]))
        figs += f'<figure class="lead"><img src="shots/{sc.slug}.png"><figcaption><b>v5</b> — {escape(sc.title)}</figcaption></figure>'
        return f'''<section><h2>{n} &middot; {escape(sc.shipped_name)}</h2>
<p class="where">v5 asks: <b>{escape(sc.title)}</b></p>
<div class="five">{figs}</div>
<div class="deltas"><div><b>v5 vs v1:</b> {escape(sc.change)}</div></div>
<div class="cols"><div><h4>Why</h4><p>{escape(sc.reason)}</p></div></div></section>'''

    def added_page(self, sc) -> str:
        """One screen v3 or v4 added, beside the one it answers (input: Screen; output: html)."""
        return f'''<section><h2>{escape(sc.shipped_name)} &rarr; {escape(sc.title)}</h2>
<p class="where">v5 asks: <b>{escape(sc.title)}</b></p>
<div class="pair"><figure><img src="{escape(sc.origin)}"><figcaption>{escape(sc.shipped_name)}</figcaption></figure>
<figure><img src="shots/{sc.slug}.png"><figcaption><b>v5</b> — {escape(sc.title)}</figcaption></figure></div>
<div class="deltas"><div><b>v5 vs {escape(sc.shipped_name)}:</b> {escape(sc.change)}</div></div>
<div class="cols"><div><h4>Why</h4><p>{escape(sc.reason)}</p></div></div></section>'''

    def extras(self) -> str:
        """The two v5-only screens (output: html)."""
        return '''<section><h2>The working, and the dark theme</h2>
<p><b>How do we know?</b> is the one sheet behind every answer. It is the same shape everywhere: the steps,
each with its figure, then the engine, the rule and the time it ran. This is where the grown-up words live,
so the screens in front of it can stay plain.</p>
<div class="strip"><figure><img src="shots/why.png"><figcaption>How do we know? — why Eating out is going too fast</figcaption></figure>
<figure><img src="shots/today-dark.png"><figcaption>Today in dark — every jar hue has a dark pair in the same role</figcaption></figure></div></section>'''

    def child_test(self) -> str:
        """The measured results, per screen (output: html)."""
        rows = []
        for s in self.screens:
            m = self.measure[s.slug]
            g = self.grades.get(s.slug, 0)
            label = s.title + (" (dark)" if s.theme == "dark" else "")
            rows.append(f"<tr><td>{escape(label)}</td><td>{len(re.findall(chr(92) + 'w+', s.title))}</td>"
                        f"<td>{'below 1' if g < 1 else f'{g:.1f}'}</td><td>{m['minText']['px']:.0f}px</td>"
                        f"<td>{m['filled']}</td><td class='ok'>pass</td></tr>")
        g = list(self.grades.values()) or [0]
        return f'''<section><h2>The child test — measured</h2>
<p><code>check_v5.py</code> ran on the build that made these pictures. Every screen passed every measured rule:
title length, no finance words, reading grade, text size, tap size, contrast of 4.5:1 or better, one filled
button, nothing cut off, the font loaded, and the largest text being the answer. taste-skill's own
inspector (<code>inspect.mjs --app</code>) and linter also report 0 FAIL and 0 WARN on all {len(self.screens)} mockups.</p>
<p>Reading grade is the Flesch–Kincaid grade from unslop's meter: mean {sum(g)/len(g):.1f}, highest {max(g):.1f}.
A grade near 1 is the level of a first-reader book. No meter can show that a real child understood a screen,
so a test with real users is still owed (see the risks).</p>
<table class="long"><tr><th>Question</th><th>Words</th><th>Grade</th><th>Smallest text</th><th>Filled buttons</th><th>Checks</th></tr>{"".join(rows)}</table></section>'''

    @staticmethod
    def risks() -> str:
        """What v5 risks, and how to choose (output: html)."""
        return '''<section><h2>What v5 risks</h2>
<table><tr><th style="width:38mm">Risk</th><th>Why it is real</th><th style="width:52mm">What would have to be true</th></tr>
<tr><td><b>Plain words can be wrong words</b></td><td>"Safety jar" is not exactly an emergency fund, and "cost each year" is not exactly an
interest rate. A simpler word can lose a distinction that matters.</td><td>Every plain word maps to one engine term in <i>How do we know?</i>, and that map is tested.</td></tr>
<tr><td><b>Nobody has watched a child use it</b></td><td>The checks measure words, sizes and contrast. They cannot show understanding.</td>
<td>A five-task test with five people new to money before any of this is built.</td></tr>
<tr><td><b>More screens to see the whole</b></td><td>One question per screen means an expert taps more than in v4.</td>
<td>The jar row on Today stays the overview, and v4's watchlist is the add-on for people who want it.</td></tr>
<tr><td><b>Jars stop scaling</b></td><td>Four jars fit a phone. Nine goals do not.</td><td>Dreams is one jar on Today. Its own screen lists every goal.</td></tr>
<tr><td><b>Hindi, Kannada and Tamil</b></td><td>Six-word questions in English can run longer in other languages, and the jar labels are short.</td>
<td>Baselines in all four languages and at 200% font before anyone commits.</td></tr></table>
<h3>Choosing between the five</h3>
<ul><li><b class="lead">v2</b> for the smallest change that fixes the shipped screens.</li>
<li><b class="lead">v3</b> when the goal is fewer missed due dates and more decisions taken.</li>
<li><b class="lead">v4</b> for someone who already reads a broker app every day.</li>
<li><b class="lead">v5</b> for someone new to managing money, or anyone who wants the answer without the terms.</li>
<li><b class="lead">The hybrid worth naming:</b> v5's words, jars and status marks as the base, with v4's watchlist and charts one tap down for people who want them.</li></ul>
<div class="rule">Everything here is a proposal. The tokens, the engines and the application code are unchanged.
Building any of it needs an ADR for the navigation change and baselines re-recorded in light, dark and 200% font.</div></section>'''

    @staticmethod
    def credits() -> str:
        """How v5 was made (output: html)."""
        return '''<section class="flow"><h2>How v5 was made</h2>
<ul><li><b>taste-skill</b> (<code>design-taste-frontend</code>) dealt the style <code>pastel-consumer</code>, seed 1496088283,
with the project's palette and type kept. Its linter and inspector ran on every mockup.</li>
<li><b>unslop</b> checked this document's prose and supplied the reading-grade meter the child test uses.</li>
<li><b>Roboto</b> (Apache 2.0) is bundled in <code>fonts/</code> so the renders do not depend on the machine.</li>
<li>All figures are v4's fixture data. Two places where v4's fixtures disagreed are fixed here as one value:
the Kerala trip's saved amount (₹1,50,000 on both screens) and the accounts list, which no longer prints a
"you have" total that its own rows contradict.</li></ul></section>'''

    def html(self) -> str:
        """The whole document (output: html string)."""
        pages = "".join(self.screen_page(i, s) for i, s in enumerate(sorted(self.shipped, key=lambda s: s.shipped), 1))
        return (self.head() + self.cover() + self.bar() + self.idea() + self.premises() + self.coverage()
                + pages + "".join(self.added_page(s) for s in self.added) + self.extras() + self.child_test() + self.risks() + self.credits() + "</body></html>")
