"""The front half of the v6 document: the feedback, the research, the system, the five tabs, the ways in.

Why:  the feedback on v2–v5 was that their reasons were unclear. These sections answer it before any screen:
      what was asked, what other apps do, which sizes and colours v6 uses and why, how the tab bar changed,
      and how people arrive. v6_doc.py holds the screen pages; splitting keeps both files readable.
What: `Front` — one static method per section, each returning HTML.
Result: Document.html() places these before the screen pages.
Changelog: 2026-10-31 — Created. 2026-11-01 — research: chart patterns, coverage grid, gaps.
"""
from html import escape

# (version, tabs as shown, what the bar is) — v1–v5 from their own documents, v6 from NOTES.md
BARS = [("v1 — ships", [], "No tab bar. Twelve equal links on the dashboard and a + floating over every screen."),
        ("v2", ["Today", "Money", "Plan", "Ask", "You"], "Five topic tabs."),
        ("v3", ["Now", "You"], "Two surfaces plus a capture button."),
        ("v4", ["Home", "Money", "Plan", "Reports", "You"], "Five tabs, a quick-action sheet and search."),
        ("v5", ["Today", "Jars", "Add", "Me"], "Four tabs; Add is third, so it cannot sit in the middle."),
        ("v6", ["Today", "Money", "＋", "Plan", "Me"], "Five tabs; ＋ in the centre opens Add, long-press opens Quick actions.")]

# where each way into the app lands (v1 from USER_FLOW.md "Where a session starts" and finding 1–2)
ENTRIES = [("Launcher, first time", "Onboarding", "Onboarding", "same"),
           ("Launcher, later", "Dashboard", "Today, or the screen you left, behind the lock", "same start"),
           ("Home-screen widget (₹1,180 a day)", "Dashboard (launch intent)", "Today, with the widget's figure on top", "deep link"),
           ("Card-due alert", "Dashboard", "Your ICICI card bill", "deep link"),
           ("Budget alert", "Dashboard", "Budgets, that budget first", "deep link"),
           ("\"2 bank texts to check\" alert", "Dashboard", "Are these yours?", "deep link"),
           ("Alert's Remind me later action", "— (none)", "When should we remind you?", "new"),
           ("Long-press ＋", "— (none)", "Quick actions", "new"),
           ("Any alert while the app is locked", "Lock, then Dashboard", "Lock (naming the destination), then that screen", "kept through lock")]


class Front:
    """Sections before the screen pages.

    Why: one class owns the argument v6 makes before it shows a screen.
    What: static methods; each returns an HTML section.
    Result: HTML strings.
    Changelog: 2026-10-31 — Created.
    Input: per method (counts from the Document).
    Output: str.
    """

    @staticmethod
    def cover(n: int, n_added: int, n_charts: int) -> str:
        """The cover (input: screen count, added-screen count, charted-screen count; output: html)."""
        return f'''<section class="cover flow"><h1>AI Personal CFO<br>v6 — the phone in one hand</h1>
<p class="sub">A sixth proposal, written in answer to the feedback on v2–v5. It is grounded in what comparable
apps do, uses five tabs, and draws a chart only where the shape is the answer. Every screen says how
people get to it, what it was, what changed, why, and what is better.</p>
<p class="meta"><b>{n} screens</b>: all 25 the app ships, the {n_added} that v3 and v4 added, the <i>How do we know?</i>
sheet and Today in dark. {n_charts} of them carry a chart, and each of the others says why it does not.<br>
Every screen rendered and measured at 360px and 390px wide. Chart colours checked for colour-blind
readers in light and dark. Copy checked with unslop.<br>
Mockups: <code>docs/design/redesign-v6/mockups/</code> · built by <code>build_v6.py</code>.<br>
<b>No application code was changed to produce this.</b></p></section>'''

    @staticmethod
    def feedback() -> str:
        """What was unclear in v2–v5, and what v6 does about each point (output: html)."""
        rows = [("Search similar apps first: graphs, font size, type, colour",
                 "No version cited another app's choices with a source.", "Research table with links, and what v6 takes and refuses from each (next page)."),
                ("The bottom bar should have 3 or 5 tabs", "v5 had four, with Add off-centre.", "Five tabs. Three were tried and rejected; the reasoning has its own page."),
                ("Show how a screen was changed, why, and how it is better",
                 "One line of change and one of reason per screen; no before-state, nothing measured.",
                 "Six labelled parts per screen. A build check fails any screen that leaves one empty."),
                ("Say when and how people end up on a page", "Never said, in any version.",
                 "Each screen lists real moments and the way in. Alerts and the widget now open the screen they name."),
                ("Graphs help in certain places", "v5 removed almost all of them.",
                 "A written rule for when a chart is drawn. Every screen records yes or no, and the reason."),
                ("Unslop it, for phone users", "v5 was checked at one width only.",
                 "unslop's phrase scan on all copy; every screen measured at 360px and 390px.")]
        body = "".join(f"<tr><td>{escape(a)}</td><td>{escape(b)}</td><td>{escape(c)}</td></tr>" for a, b, c in rows)
        return f'''<section><h2>What was asked, and what v6 does about it</h2>
<p>The feedback on the earlier documents came in six points. Each one is below, with what the earlier
versions did and what v6 does instead. The rest of this document is the evidence for the right-hand column.</p>
<table><tr><th style="width:42mm">Asked</th><th style="width:52mm">v2–v5</th><th>v6</th></tr>{body}</table>
<div class="rule"><b>How to read a screen page.</b> Each page shows v1 (the shipped app), v5 and v6 side by side,
then six parts in a fixed order: <b>How people get here</b> · <b>Before</b> · <b>What v6 changes</b> · <b>Why</b> ·
<b>What is better</b> · <b>Chart or not</b>. "What is better" lists things that can be checked against the
pictures. It contains no adjectives.</div></section>'''

    @staticmethod
    def research() -> str:
        """The research, condensed from RESEARCH.md, with links (output: html)."""
        rows = [("Material 3", "Bar for 3 to 5 top-level destinations", "Five tabs", "", "developer.android.com/develop/ui/compose/components/navigation-bar"),
                ("YNAB", "Home · Plan · Spending · Accounts · Reflect; Help left the bar", "Five tabs; Help under Me", "", "support.ynab.com/en_us/spaces-in-the-mobile-app-S1iIZQoqgg.md"),
                ("PhonePe", "Scanner moved to the footer, in the thumb zone, for people in a hurry", "＋ in the centre slot", "", "design.phonepe.com/stories/behind-phonepe-redesign"),
                ("Copilot Money", "Free to Spend first; spending line against a dotted ideal-pace line", "Today: the figure, then a pace line", "", "intercom.help/copilotmoney/en/articles/6045480-dashboard-tab-overview"),
                ("YNAB Reflect", "Spending as a stack-ranked list of top categories; net worth as a line you tap to read any month; Hide Amounts", "Ranked bars; lines you can touch; privacy blur", "", "support.ynab.com/en_us/reflect-in-ynab-B1GJsrWkj.md"),
                ("Revolut Analytics", "Total at the top, averages as bars, last period as a line; swipe for the previous cycle; categories listed under the chart", "Figure first, chart under it, list under that", "Its pie option", "help.revolut.com/help/app-features/budgeting-and-analytics/how-does-the-analytics-feature-work/"),
                ("Monarch", "Budget progress as visual bars, also in a widget; the Sankey flow is a reports view reviewers describe on web", "Progress bars; no flow diagrams on the phone", "", "apps.apple.com/app/id1459319842"),
                ("Groww", "Price lines, bars and candles green when up, red when down", "Green only where up is good: money in", "Red/green on spending", "groww.in/blog/how-to-read-stock-charts"),
                ("Zerodha Kite (forum)", "Users found small % change text hard to read and asked for larger text", "No text under 14px except axes", "", "tradingqna.com/t/kite-mobile-android-version-font-size-increase/16878"),
                ("Jupiter", "Moved spend insights to a donut; users liked the look, asked for filters", "", "Donuts: bars rank better", "community.jupiter.money/t/revamped-spends-tracking-on-jupiter/43196"),
                ("Chart research", "Bars beat pies and donuts at ranking; all three equal at part-of-whole", "Bars for ranking; one split bar for part-of-whole", "", "imotions.com/blog/publications/are-pie-charts-evil-an-assessment-of-the-value-of-pie-and-donut-charts-compared-to-bar-charts/"),
                ("INDmoney", "Net worth is the central figure; growth charted from one month to all history against a market benchmark; allocation across equity, debt, real estate, gold and cash, counting Sovereign Gold Bonds; dividends and P&L on a calendar", "Net worth leads Money; gold bonds count in allocation", "Landscape trading charts: v6 has no trading view", "indmoney.com/networth"),
                ("CRED (NeoPOP source)", "Gilroy and Cirka serif; headings 44 down to 10, body 11–16; main colours black #0d0d0d, red #EE4D37, yellow #F08D32, blue #144CC7, green #06C270", "", "Serif headings, a dark default, and body text down to 11px: v6 keeps a 14px floor", "github.com/CRED-CLUB/neopop-web/blob/main/src/primitives/typography.ts"),
                ("Groww (help pages)", "Bottom tabs: Stocks beside Mutual Funds, a Dashboard, Orders; history under Profile", "Money and Plan as tabs; history inside Money", "", "groww.in/help/mutual-funds/mf-others/how-to-start-lumpsum--one-time--on-groww--40"),
                ("Fi", "\"Money made simple\"; a Net Worth Tracker tab; Ask.Fi search on Home; QR button at the bottom right", "Plain words first; Ask from Today", "Emoji: they do not survive a screen reader or 200% font cleanly", "fi.money/guides/tech-speak-at-Fi/designed-sealed-and-delivered"),
                ("Fintech type guides", "Tabular figures for lists; Roboto supports them", "Tabular in rows, proportional for the one big number", "", "smashingmagazine.com/2023/10/choose-typefaces-fintech-products-best-practices-guide-part2"),
                ("Material 3 type scale", "Body 16, Title 22, Label 14/12; the app's own Type.kt sets exactly these", "Sizes built on the app's own scale", "", "developer.android.com/reference/kotlin/androidx/compose/material3/Typography"),
                ("Revolut 7.0", "Three tabs: Home · Wealth · Payments", "", "Three tabs: see the tabs page", "revolut.com/blog/post/introducing-revolut-7-0/")]
        body = "".join(f'<tr><td><b>{escape(a)}</b></td><td>{escape(s)}</td><td>{escape(t)}</td><td>{escape(r)}</td>'
                       f'<td class="src"><a href="https://{u}">{escape(u.split("/")[0])}</a></td></tr>' for a, s, t, r, u in rows)
        return f'''<section><h2>What comparable apps do</h2>
<p>Researched on 31 October and 1 November 2026 from each app's own help pages, design blogs, release notes, and published
reviews. v6 takes their decisions, not their pixels. The full table, with every source and whether it is the
app's own page or a review, is in <code>RESEARCH.md</code>.</p>
<table class="long"><tr><th style="width:24mm">Source</th><th>What it shows</th><th style="width:40mm">v6 takes</th><th style="width:34mm">v6 refuses</th><th style="width:24mm">Link</th></tr>{body}</table>
<h3>How much each app was established on</h3>
<p>"First" means the app's own help pages, design blog, store listing or code. "Second" means a review or forum.
A dash means it was not looked for, because the app does not do it. "Not found" means it was looked for and not found.</p>
<table><tr><th>App</th><th>Navigation</th><th>Charts</th><th>Type</th><th>Colour</th></tr>
<tr><td>Material 3</td><td>first</td><td>—</td><td>first (the app's Type.kt)</td><td>—</td></tr>
<tr><td>YNAB</td><td>first</td><td>first</td><td>not found</td><td>not found</td></tr>
<tr><td>Copilot Money</td><td>first</td><td>first</td><td>not found</td><td>first, partly</td></tr>
<tr><td>Revolut</td><td>first (2020; today: Home, Invest, Crypto, More)</td><td>first</td><td>not found</td><td>not found</td></tr>
<tr><td>Monarch</td><td>second</td><td>first + second</td><td>not found</td><td>not found</td></tr>
<tr><td>PhonePe</td><td>first</td><td>—</td><td>not found</td><td>not found</td></tr>
<tr><td>Groww</td><td>first (help pages, dated)</td><td>first</td><td>first, website (GrowwSans)</td><td>first</td></tr>
<tr><td>INDmoney</td><td>—</td><td>first (growth vs benchmark, ranges, P&amp;L calendar)</td><td>—</td><td>—</td></tr>
<tr><td>Kite, Jupiter</td><td>—</td><td>second / first (company forum)</td><td>second (Kite)</td><td>second (Kite)</td></tr>
<tr><td>CRED</td><td>—</td><td>—</td><td>first (NeoPOP source)</td><td>first (NeoPOP source)</td></tr>
<tr><td>Fi</td><td>first, partial</td><td>not found</td><td>first, website (Figtree)</td><td>first (principle only)</td></tr></table>
<p><b>Not established:</b> exact sizes and colours for every app except CRED (only CRED publishes them, in NeoPOP's
source); whether Groww's and Fi's apps use their websites' faces (GrowwSans, Figtree); Fi's full tab set; which chart
form INDmoney uses for growth over time; Revolut's full current tab set (four items are named). v6 makes no claim about any of them.</p>
</section><section><h2>What the apps agree on about charts</h2>
<p>Read together, the sourced chart findings agree on six things. v6 follows all six.</p>
<table><tr><th style="width:8mm">#</th><th>Pattern</th><th>Seen in</th><th>In v6</th></tr>
<tr><td>1</td><td>The figure first, the chart under it</td><td>Copilot (Free to Spend), Revolut (cycle total), INDmoney (net worth)</td><td>Every answer card: number, meaning line, then the chart</td></tr>
<tr><td>2</td><td>Ranking is a list or bars, largest first</td><td>YNAB ("stack-ranked"), Revolut (list under the chart); Jupiter's donut is the exception</td><td>Ranked bars on two screens; no donut anywhere</td></tr>
<tr><td>3</td><td>Pace against a plan is drawn</td><td>Copilot (ideal-pace line), Monarch (progress bars)</td><td>Pace line on Today; bars with a today tick on Budgets</td></tr>
<tr><td>4</td><td>Change over time is one line you can touch</td><td>YNAB net worth (tap a month)</td><td>Growth and Kerala lines; pressing a point shows its value</td></tr>
<tr><td>5</td><td>Tapping part of a chart opens its records</td><td>YNAB (category → transactions), Revolut</td><td>Every bar and row opens the screen behind it</td></tr>
<tr><td>6</td><td>Big flow diagrams stay off the phone</td><td>Monarch Sankey, YNAB Spending Trends (web)</td><td>No flow diagram; money in and out is plain bars</td></tr></table>
<p><b>Where v6 parts from them:</b> Groww and Kite colour every price movement green or red. That fits prices, where up and
down really are good and bad, but not spending. v6 keeps green for money in and Fine, and writes spending in ink with a minus sign.
Copilot colours the pace line by how far ahead it is; v6 does the same with an amber over-run, plus the words "Too fast".</p>
<div class="rule"><b>The finding that changed the colours.</b> Run through the dataviz palette validator, v5's four
jar colours fail as a chart palette: the green and amber jars fall to ΔE 3.7 for a reader with deuteranopia, which
means they look the same, and the teal is too grey to read as a colour. v5 also used green for both the Safety jar
and for "Fine". v6 replaces the palette (next page).</div></section>'''

    @staticmethod
    def system() -> str:
        """Type, colour and the chart rule (output: html)."""
        sw = lambda c, n: f'<span class="sw" style="background:{c}"></span>{n}'
        return f'''<section><h2>Type, colour and when to draw a chart</h2>
<h3>Type — Roboto, five sizes and one for chart axes</h3>
<table><tr><th>Role</th><th>Size / weight</th><th>Figures</th><th>Why this size</th></tr>
<tr><td>The answer</td><td>40 / 700</td><td>proportional</td><td>One per screen, and larger than anything near it. Copilot and INDmoney both lead with one large figure. Proportional figures because tabular ones look loose at display size.</td></tr>
<tr><td>Title (the question)</td><td>22 / 600</td><td>—</td><td>Material's Title Large. In v5 the 24 / 700 title competed with the answer.</td></tr>
<tr><td>Row amount</td><td>17 / 500</td><td>tabular</td><td>One step above body text so amounts line up and stand out in lists.</td></tr>
<tr><td>Body, row title</td><td>16 / 400–500</td><td>tabular in rows</td><td>Material's Body Large; the size Android users read at by default.</td></tr>
<tr><td>Secondary, labels, legends</td><td>14 / 400</td><td>—</td><td>The floor for everything that is not an axis.</td></tr>
<tr><td>Chart axis only</td><td>13 / 400</td><td>tabular</td><td>The single exception. Axis labels repeat what the meaning line already says.</td></tr></table>
<p>Small text fails the build. Any screen with text under 14px outside a chart axis, or under 13px anywhere, stops it.
Roboto stays: it is Android's own face, it has tabular figures, and changing it would need an ADR.</p>
<h3>Colour</h3>
<p>Ground, ink, the teal seed and the four status colours are <b>unchanged</b> from v2–v5. Only the chart palette is new, and
it passes every check the dataviz validator runs, in light and in dark (<code>palette-check.txt</code>). <b>There are no gradients and no purple anywhere</b>:
every fill is flat, and a stylesheet or mockup holding either one fails the build.</p>
<table><tr><th>Bucket</th><th>Light</th><th>Dark</th><th>Used for</th></tr>
<tr><td>Spend</td><td>{sw("#008f96", "#008f96")}</td><td>{sw("#1a9ea4", "#1a9ea4")}</td><td>day-to-day spending; the single-series chart colour</td></tr>
<tr><td>Bills</td><td>{sw("#c45a00", "#c45a00")}</td><td>{sw("#d9782a", "#d9782a")}</td><td>EMIs, card bills, rent</td></tr>
<tr><td>Safety</td><td>{sw("#2d6fd2", "#2d6fd2")}</td><td>{sw("#4f8ae6", "#4f8ae6")}</td><td>the safety fund and investments (was green in v5)</td></tr>
<tr><td>Dreams</td><td>{sw("#c2306b", "#c2306b")}</td><td>{sw("#de5a8a", "#de5a8a")}</td><td>goals and wants</td></tr></table>
<p><b>Green means money in, or Fine.</b> Nothing else. Spending stays in ink with a minus sign, because buying groceries is
not a loss, and red is kept for three things: an overdue paper, a check that blocks investing, and the delete button.</p>
<h3>When a screen gets a chart</h3>
<table><tr><th>The question is about</th><th>Chart</th><th>Screens</th></tr>
<tr><td>pace: am I ahead or behind?</td><td>line against a pace line, or a bar with a today tick</td><td>Today, Budgets, Goals, Safety fund</td></tr>
<tr><td>change over time</td><td>one line, today labelled</td><td>Investment growth, Kerala goal</td></tr>
<tr><td>part of a whole</td><td>one split bar, shares in the legend</td><td>Spare money, Gold vs funds, The year</td></tr>
<tr><td>ranking</td><td>horizontal bars, largest first, one colour</td><td>Kinds of spending, Spent most on</td></tr>
<tr><td>two options</td><td>two bars on one axis</td><td>Prepay or invest</td></tr>
<tr><td>money in and out by date</td><td>bars above and below a line</td><td>Coming up</td></tr>
<tr><td>how much of a limit</td><td>one meter</td><td>Card bill</td></tr></table>
<p>Some screens get none. A yes or no, a date, a form, or fewer than four items reads faster as words. And where a picture
would invite the wrong decision, it is left out: <i>Good time to buy?</i> has no price line. The marks follow the dataviz method,
with 2px lines, bars no thicker than 24px, a legend wherever there are two series or more, and labels in ink, never in the series colour.</p></section>'''

    @staticmethod
    def navigation(tab_map: dict[str, list[str]]) -> str:
        """The tab bar from v1 to v6, why five, and which screen lives where (input: {tab: [titles]}; output: html)."""
        bars = ""
        for name, tabs, note in BARS:
            cells = "".join(f'<span class="tb{" mid" if t == "＋" else ""}">{escape(t)}</span>' for t in tabs) or '<span class="tb none">no bar</span>'
            bars += f'<div class="barrow"><b>{escape(name)}</b><div class="bar n{len(tabs)}">{cells}</div><span>{escape(note)}</span></div>'
        mp = "".join(f"<tr><td><b>{escape(t)}</b></td><td>{len(v)}</td><td>{escape(' · '.join(v))}</td></tr>" for t, v in tab_map.items())
        return f'''<section><h2>The tab bar: four tabs became five</h2>
<div class="bars">{bars}</div>
<h3>What moved from v5 to v6</h3>
<ul><li><b>Jars split in two.</b> v5's <i>Jars</i> held both the past (accounts, holdings, transactions) and the future
(budgets, goals, the safety fund). v6 puts the past under <b>Money</b> and the future under <b>Plan</b>, so the tab name
answers "is this something that happened, or something I'm planning?"</li>
<li><b>Add moved to the centre</b> as ＋. With four tabs there is no centre slot. With five, the most-used action sits
where the thumb rests (PhonePe's reasoning for its scanner).</li>
<li><b>Help and Kinds of spending moved under Me</b>, where USER_FLOW finding 3 says people look for them.</li>
<li><b>Alerts and search moved into title rows</b>: a bell on Today, a magnifier on Money. They are used often enough to
stay one tap away, and not often enough to take a tab.</li></ul>
<h3>Why five, and not three</h3>
<table><tr><th style="width:30mm">Option</th><th>What it costs</th></tr>
<tr><td>3 tabs: Today · Plan · Me, with ＋ floating</td><td>Money and Plan would share one tab of 19 screens, and its first
screen would turn back into the menu of links that USER_FLOW finding 6 calls v1's main failure. The past and the future
would also share a tab. Revolut can use three because its home screen is a launcher for its products; here, Today
is an answer, not a launcher.</td></tr>
<tr><td>4 tabs (v5)</td><td>Fine by Material's count, but Add sits off-centre and Jars mixes the past and the future.</td></tr>
<tr><td><b>5 tabs (v6)</b></td><td>No tab holds more than 10 screens; Add is central; every tab's name is a plain noun.
Five is Material's ceiling, so there is no room for a sixth. Ask, Alerts and Help do not get tabs.</td></tr></table>
<h3>Where every screen lives</h3>
<table class="long"><tr><th style="width:18mm">Tab</th><th style="width:10mm">#</th><th>Screens</th></tr>{mp}</table></section>'''

    @staticmethod
    def entries() -> str:
        """How people arrive: every way in, v1 against v6 (output: html)."""
        body = "".join(f"<tr><td>{escape(a)}</td><td>{escape(b)}</td><td>{escape(c)}</td><td>{escape(d)}</td></tr>" for a, b, c, d in ENTRIES)
        return f'''<section><h2>How people arrive</h2>
<p>People don't open a finance app to browse. They open it because something happened: a salary SMS, a card alert at
9pm, a shop counter, a number on the widget. In v1, every one of those lands on the dashboard (USER_FLOW findings 1
and 2), so the person has to find what the alert was about. v6 sends each one to the screen it names. When the way
in was an alert or the widget, the screen also says so in one line under its title, like this:
<span class="camechip">From your 9pm card alert</span></p>
<table><tr><th style="width:44mm">The way in</th><th style="width:34mm">v1 lands on</th><th>v6 lands on</th><th style="width:24mm">Change</th></tr>{body}</table>
<p>Every screen page lists its own arrivals: the moment in the person's day, then the way in. Those lists are the
reason each screen leads with what it leads with.</p></section>'''
