"""The words and the tables of the case study, kept apart from the markup that arranges them.

Why:  a case study is mostly prose, and prose edited inside f-strings is prose nobody edits. Every
      sentence a reader sees is a constant in this file, so a wording change is a one-line diff and
      the composer stays a composer.
What: the content — the cover's facts, the counted claims, the problem, the four personas, the
      rules the product will not break, the audit of the shipped app, the three proposals, the
      token table, the type scale, and the closing.
Result: `build_case_study.py` reads only from here and from `build_v4_flow`, which means no figure
      in the document is typed twice.
Changelog: 2026-10-24 — Created.

Every counted claim in STATS is checked against the repository by `build_case_study.check()`. A
number stated in prose below is either one of those, or quoted from a cited source document.
"""

PRODUCT = "Rekhon"
SUBTITLE = ("A full-time CFO that runs entirely on the phone &mdash; and the four redesigns "
            "it took to make the whole of it legible.")

META = [
    ("Role", "Product design, architecture<br>and engineering &mdash; solo"),
    ("Platform", "Android &middot; Kotlin<br>Jetpack Compose"),
    ("Scope", "34 screens, 66 routes<br>5 tabs, 10 journeys"),
    ("Method", "Audit &rarr; three proposals<br>&rarr; flow &rarr; canvas"),
    ("Status", "v0.13.10, in development<br>v4 awaiting an ADR"),
]

# Each row is (figure, what it counts). Verified in check() against the repository.
STATS = [
    ("34", "screens designed in the chosen direction"),
    ("66", "routes between them, every one accounted for"),
    ("25", "screens the app ships today, all answered"),
    ("115", "committed renders the build keeps honest"),
    ("9", "questions the design has not answered yet"),
    ("0", "network calls on any core path"),
]

PROBLEM_LEAD = ("Most people in India manage money reactively. The salary arrives, spending happens, "
                "and the month-end balance is a surprise. The brief named five failures, and they are "
                "not failures of record-keeping &mdash; every one of them is a failure to answer a "
                "question the person is actually asking.")

# (number, the failure, what the person cannot find out)
PROBLEMS = [
    ("01", "No forward view", "Existing apps are ledgers. They render what already happened as "
     "charts, and answer neither &ldquo;can I afford this bike?&rdquo; nor &ldquo;will I run out "
     "of money before the 28th?&rdquo;"),
    ("02", "A fragmented picture", "The real balance sheet is scattered across bank SMS, UPI apps, "
     "card statements, paper receipts, gold, vehicles and cash. No single place holds all of it, "
     "so net worth is never actually known."),
    ("03", "Advice that is generic or conflicted", "Personalised advice costs money or arrives "
     "commission-driven. What is needed is advice computed from the person's own data, with the "
     "reasoning shown."),
    ("04", "Distrust of cloud finance apps", "Handing account credentials to a server is the "
     "objection that stops adoption. A local-first model removes it rather than reassuring about it."),
    ("05", "Figures without working", "A number you cannot check is a verdict. An app that issues "
     "verdicts is one you stop believing."),
]

# (today's workaround, what it costs) — the cost of the status quo, from the brief.
COSTS = [
    ("Mental arithmetic plus the bank&rsquo;s SMS balance",
     "The month-end balance is a surprise; <i>how much is safe to spend today</i> has no answer"),
    ("A spreadsheet reconciled monthly",
     "One evening a month, and the figures are stale the day after"),
    ("A ledger app that only records",
     "Categorisation by hand; no forecast; no answer to a purchase question"),
    ("&ldquo;Save 20% of salary&rdquo; advice",
     "Useless on an income that ranges &#8377;40k&ndash;&#8377;1.6L &mdash; the rule does not fit the person"),
    ("Keeping a buffer &ldquo;just in case&rdquo;",
     "Cash idles at 3% while a goal goes unfunded"),
]

# (initial, name, one-line role, rank, [(label, text)…], the success moment)
PERSONAS = [
    ("A", "Arjun", "24 &middot; software engineer, Bengaluru", "Primary", [
        ("Profile", "&#8377;85k a month, single, rents a flat, one two-wheeler, one credit card he fears"),
        ("Behaviour", "Pays for everything by UPI. Money &ldquo;disappears&rdquo;. Saves randomly"),
        ("Wants", "An emergency fund, a first SIP, a better bike in 18 months"),
        ("Cannot find out", "Where the money went, or how much is safe to spend today"),
    ], "The app told me I could afford the bike in March, not now &mdash; and showed me exactly why."),
    ("M", "Meera &amp; Ravi", "34 &amp; 36 &middot; dual income, one child", "Primary", [
        ("Profile", "&#8377;2.1L a month, home loan, car, gold, a mutual-fund portfolio, parents to support"),
        ("Behaviour", "She runs the daily budget, he runs the investments. They reconcile monthly in a spreadsheet"),
        ("Wants", "An education corpus, the prepay-or-invest answer, a healthy EMI ratio"),
        ("Cannot find out", "One number for the household. Goal maths is hard and car service always surprises them"),
    ], "One dashboard finally shows our whole net worth &mdash; and it warned us about next month&rsquo;s premium."),
    ("S", "Suresh", "29 &middot; freelance designer, GST-registered", "Secondary", [
        ("Profile", "Income between &#8377;40k and &#8377;1.6L a month, irregular"),
        ("Behaviour", "Feast and famine. Keeps a buffer in savings &ldquo;just in case&rdquo;"),
        ("Wants", "To smooth the income, know the minimum monthly need, separate business from personal"),
        ("Cannot find out", "What a fixed rule means for a variable income. Nothing he reads fits him"),
    ], "It told me my floor, not a percentage &mdash; and sized the buffer for how uneven I actually am."),
    ("L", "Lakshmi", "41 &middot; runs a small boutique", "Secondary", [
        ("Profile", "Mixes cash and UPI, buys gold regularly, low trust in cloud apps"),
        ("Behaviour", "Cash is most of it, and most of it is on paper"),
        ("Wants", "Fast cash entry, receipts read for her, gold priced, a backup she holds"),
        ("Cannot find out", "Anything, from an app she will not give her data to"),
    ], "It works with the aeroplane mode on, so there is nothing to be nervous about."),
]

RULES_LEAD = ("Five rules were set before the first screen, and they are enforced by the build rather "
              "than remembered. They are design constraints, not engineering ones &mdash; each of them "
              "removes a pattern the category takes for granted, and every screen in this document is "
              "shaped by at least one.")

# (id, the rule, what it forbids on screen)
RULES = [
    ("P-01", "Privacy first",
     "Nothing about the money leaves the device without explicit, per-feature, revocable consent, and "
     "the default is fully offline. On screen, this is why consent is a place with purpose, date and "
     "consequence per row &mdash; not a switch buried in settings."),
    ("P-04", "Offline first",
     "Every core feature works in airplane mode. There is no server to be down, so there is no empty "
     "state that says <i>check your connection</i>. A figure that was read from the network says when."),
    ("P-03", "Numbers from math, words from AI",
     "Deterministic engines compute every figure; a language model may only put them into sentences. "
     "The assistant can never render a number the screens cannot also show you."),
    ("P-02", "Show the work",
     "Every recommendation shows its inputs, the rule that fired, and a plain-language reason. This is "
     "the most expensive rule in layout terms: a verdict is one line, and its working is a screen."),
    ("P-07", "Advice, never orders",
     "It recommends and simulates; it never moves money. There is no confirm-and-execute anywhere, so "
     "the primary action on an advice screen is always <i>understand</i>, never <i>do</i>."),
    ("MNY-001", "Exact money",
     "Rupees are integer paise end to end and the build fails if a float touches an amount. On screen "
     "it means tabular figures that line up, in Indian grouping, down to the paisa."),
]

AUDIT_LEAD = ("Before proposing anything, the shipped app was mapped: all 25 screens, every arrow, and "
              "the tap that travels each one &mdash; read off the navigation graph rather than "
              "remembered. Then the graph was read end to end. It turned up six things, and none of "
              "them is a bug. The app does what it was written to do. That is the problem.")

LADDER_LEAD = ("Three redesigns were drawn rather than one, because the question &ldquo;what should the "
               "home screen lead with?&rdquo; has three defensible answers and arguing them on paper is "
               "cheaper than arguing them in Kotlin. Each one answers all 25 shipped screens, and each "
               "is argued against every version below it &mdash; side by side, on every screen.")

# (version, the premise, what home leads with, who it is for, screens)
LADDER = [
    ("v2", "One answer per screen", "a figure and its meaning",
     "somebody who checks occasionally", "25"),
    ("v3", "The forward ledger", "what needs a decision today",
     "somebody who wants to be told", "31"),
    ("v4", "The instrument panel", "a KPI block, a chart, and a watchlist they chose",
     "somebody who wants to look", "34"),
]

DIRECTION_LEAD = ("v4 was the one taken forward. Its premise is that the app is an instrument its owner "
                  "learns to read &mdash; and that somebody who opens it three times a week will, given "
                  "columns that line up and controls that stay put. It borrows its density from the "
                  "three apps this audience already uses daily, and refuses four things those same apps "
                  "do.")

BORROWED = [
    ("Kite", "The watchlist as the home screen&rsquo;s second half. Tabular, right-aligned figures. "
     "Instant search. A status line that states freshness."),
    ("Groww", "The KPI block with its change and its window. Range controls under every chart. "
     "The sticky action bar."),
    ("Coin", "Account and holding rows that scale to any number. Lots one level down. "
     "A real monthly statement."),
]

REFUSED = [
    ("Their colours", "Borrowing a competitor&rsquo;s palette is a brand and a legal question. v4 uses "
     "this product&rsquo;s own tokens, unchanged from v2 and v3 &mdash; so a comparison between the "
     "proposals is a comparison of structure."),
    ("The pressure", "No streaks, no badges, no &ldquo;others are buying this&rdquo;, no discovery feed. "
     "Engagement is not the goal; being right when consulted is."),
    ("The green-is-good reflex", "In a broker app every red number is bad news. Here a red number can "
     "be a loan being repaid. Colour is never the only signal."),
    ("Infinite scroll", "Every list in v4 ends, and most of them say what they total."),
]

# The five rules v4 adds on top of the design language, as drawn in the mockups.
V4_RULES = [
    ("Every figure carries its window",
     "&ldquo;+&#8377;41,250&rdquo; means nothing without &ldquo;30d&rdquo; beside it. Every KPI states "
     "the period it measures."),
    ("Numbers right, names left, tabular always",
     "A column of amounts is only scannable when the digits line up. The formatter already produces "
     "this; the layout has to respect it."),
    ("A chart never carries a fact alone",
     "Every series has its figures in text nearby &mdash; because a chart is unreadable in the privacy "
     "blur, at 200% font, and to a screen reader."),
    ("One sticky action per screen",
     "The decision is always in the same place, always reachable with a thumb, and never duplicated "
     "in the content."),
    ("Freshness in the chrome",
     "<code>all local &middot; updated 09:12</code>, or <code>prices 2 days old</code>. An instrument "
     "states when it last read."),
]

SYSTEM_LEAD = ("One palette carries all four versions, in light and dark, and it is the palette the "
               "application already ships. Nothing in the design folder changes a colour, a token, a "
               "string or a line of application code &mdash; which is what makes the comparisons "
               "above worth anything.")

# (token, the value, what it is for)
TOKENS = [
    ("--accent", "#00696e", "The trust teal. One accent, used for what is actionable"),
    ("--ink", "#0f1f1e", "Every figure and every name"),
    ("--ink-2", "#4e6160", "The meaning line under a figure"),
    ("--canvas", "#eef3f2", "The ground a surface sits on"),
    ("--surface", "#ffffff", "A KPI block, a list, a chart"),
    ("--line", "#d7e2e0", "The ruled line the product is named after"),
    ("--pos", "#146c2e", "Ahead of pace &mdash; never &ldquo;good&rdquo;"),
    ("--neg", "#ba1a1a", "Behind pace &mdash; never &ldquo;bad&rdquo;"),
    ("--warn", "#8a5000", "Needs a decision, and it is yours"),
]

# (the role, the specimen, its spec)
TYPE_SPEC = [
    ("KPI figure", "&#8377;4,82,610", "27px / 500 / tabular / -0.02em"),
    ("Section label", "WHERE IT WENT", "10.5px / 500 / 0.07em / uppercase"),
    ("Row name", "HDFC Bank &middot; savings", "14px / 500"),
    ("Meaning line", "even spending would be &#8377;18,400 by today", "11.5px / 400 / ink-2"),
    ("Freshness stamp", "all local &middot; updated 09:12", "10px / mono / ink-3"),
]

IA_LEAD = ("Twelve equally weighted links became five tabs, and each tab is a question rather than a "
           "noun. A screen belongs to the tab whose question it answers &mdash; which is the test that "
           "placed all 34 of them, and the test that caught the one screen with no home at all.")

FLOW_LEAD = ("A set of screens is not a design until you can say how somebody gets between them. So "
             "every route was written down as one list of edges, each marked <b>drawn</b> &mdash; a "
             "mockup shows the thing you tap &mdash; or <b>proposed</b>, where the design has not drawn "
             "it yet. Every picture, prototype and canvas in this project is generated from that one "
             "list, so none of them can disagree with another.")

CANVAS_LEAD = ("The last artefact is the one that found the gaps. Every screen on one surface, with "
               "every route drawn between them: click a frame and only its connections remain, named "
               "by what the user taps to travel each. Building it was the first time all 34 screens and "
               "all 66 routes were in one field of view &mdash; and five journeys turned out to have a "
               "step with no arrow at all. They have arrows now.")

JOURNEY_LEAD = ("Ten journeys are the real test of a navigation model: not whether a screen exists, but "
                "whether the sequence a person actually performs is short, and whether every step of it "
                "is something the design has drawn. Four of the ten are walked here.")

OPEN_LEAD = ("Nine questions are open, and they are published rather than quietly closed. Every one of "
             "them is a decision the design has not made &mdash; not a defect, and not a to-do. A "
             "proposal that lists its own holes is one you can argue with; one that does not is a "
             "pitch.")

HONEST_LEAD = ("A design document drifts from the thing it describes within a week. These do not, and "
               "the reason is mechanical rather than disciplined: the flow table is the only place a "
               "route is written down, and every artefact is built from it by a program that refuses to "
               "build when the two disagree.")

# (the mechanism, what it refuses to do)
HONESTY = [
    ("One edge list, four artefacts",
     "The flow document, its map picture, the clickable prototype and the canvas are all generated "
     "from the same 66 rows. A route added once appears in all four on the next build."),
    ("The builders refuse rather than guess",
     "The canvas will not build if a screen is unplaced, if an edge resolves to nothing, or if a frame "
     "would sit there with no wire. The prototype will not build if any route is left with nothing to "
     "click. Both have caught real mistakes."),
    ("Every picture is a render, never a drawing",
     "The screens are rendered from the mockups&rsquo; own markup, and the shipped-app pictures are "
     "committed Paparazzi baselines the build checks. A figure and its picture cannot disagree, "
     "because the chart is generated from the series beside it."),
    ("Drawn and proposed are kept apart",
     "43 routes are drawn by a mockup and 23 are proposed by the flow document. The distinction is "
     "carried into every artefact &mdash; a dashed wire on the canvas, a dashed affordance in the "
     "prototype &mdash; so nothing claims to be designed that is not."),
]

CLOSING = ("Nothing here has changed a line of application code. Adopting v4 would need an architecture "
           "decision record for the navigation change, re-recorded screenshot baselines in light, dark "
           "and 200% font, and answers to the nine questions above &mdash; in that order. The design is "
           "a proposal, and this document is the argument for it, including the parts that argue "
           "against.")

# (the file, what it is, how to open it)
ASKS = [
    ("v4-canvas.html", "Every screen, every route, one surface",
     "Pan, zoom, click a frame to isolate its connections, walk a journey as a path. One file, no server."),
    ("v4-prototype.html", "The flow, walked",
     "The same 34 mockups wired together &mdash; so three taps can be felt rather than counted."),
    ("AI_Personal_CFO_v4.pdf", "The full proposal, 47 pages",
     "Every screen against all three lower versions, with a delta line for each step."),
]
