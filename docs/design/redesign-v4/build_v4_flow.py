"""Build `v4-flow.html` — the user flow for the v4 design — and print it to PDF.

Why:  v4 proposes 34 screens and five tabs, and nothing in it says how a person travels between
      them. The shipped app has that document now (`docs/screens/USER_FLOW.md`); the proposal
      needs the same thing, or it cannot be compared with what it would replace.
What: the graph below, rendered into v4.html's own typography — the shell, a map
      drawn from the edge list, every arrow as a table, the five tabs screen by screen, ten
      journeys on the v4 renders, what the flow fixes and what it leaves open.
Result: `docs/design/redesign-v4/v4-flow.html` and `docs/design/AI_Personal_CFO_v4_flow.pdf`.
Changelog: 2026-10-17 — Created.

The graph is the block below: one list of edges, each marked `True` when a v4 mockup draws the
affordance and `False` when this document proposes it. **The table in the document and the map
picture are both built from that list**, so they cannot disagree — which is the whole reason
this file exists rather than a hand-drawn diagram beside a hand-typed table.

Input:  none. Output: the HTML, the PDF, and a printed summary. Exit code 1 if Chrome fails.
"""
from __future__ import annotations

import html
import subprocess
import sys
from pathlib import Path


# key: (title, where it sits)
SCREENS = {
 "home": ("Home", "Home tab · root"),
 "watchlist": ("Watchlist", "Home tab"),
 "search": ("Search", "the top bar, from any tab"),
 "alerts": ("Alerts", "the top bar, from any tab"),
 "accounts": ("Accounts", "Money tab · root"),
 "account": ("Account", "Money tab"),
 "accountEditor": ("Account editor", "Money tab"),
 "txns": ("Transactions", "Money tab"),
 "categories": ("Categories", "Money tab"),
 "holdings": ("Holdings", "Money tab"),
 "performance": ("Performance", "Money tab"),
 "allocation": ("Allocation", "Money tab"),
 "budgets": ("Budgets", "Plan tab · root"),
 "goals": ("Goals", "Plan tab"),
 "goalDetail": ("Goal detail", "Plan tab"),
 "emergency": ("Emergency fund", "Plan tab"),
 "order": ("Order of operations", "Plan tab"),
 "simulators": ("Simulators", "Plan tab"),
 "advisor": ("Purchase advisor", "Plan tab"),
 "opportunity": ("Opportunity", "Money tab"),
 "vehicles": ("Vehicles", "Money tab"),
 "reports": ("Reports", "Reports tab · root"),
 "analysis": ("Analysis", "Reports tab"),
 "settings": ("Settings", "You tab · root"),
 "consents": ("Consents", "You tab"),
 "erase": ("Erase everything", "You tab"),
 "help": ("Help", "You tab"),
 "ask": ("Assistant", "no tab — see the gaps"),
 "add": ("Add transaction", "the + button"),
 "receipt": ("Receipt review", "the + button"),
 "sms": ("Bank-alert drafts", "the + button"),
 "quickactions": ("Quick actions", "the + button, long-pressed"),
 "onboarding": ("Onboarding", "before the tabs exist"),
 "lock": ("App lock", "a gate over everything"),
}

TABS = [
 ("Home", "home", "What needs me today?", ["watchlist"]),
 ("Money", "accounts", "What do I have, and where did it go?",
  ["account", "accountEditor", "txns", "categories", "holdings", "performance", "allocation",
   "opportunity", "vehicles"]),
 ("Plan", "budgets", "What am I doing about it?",
  ["goals", "goalDetail", "emergency", "order", "simulators", "advisor"]),
 ("Reports", "reports", "Show me the record.", ["analysis"]),
 ("You", "settings", "What may it do, and what does it know?", ["consents", "erase", "help"]),
]

# The tree drawn inside each tab column of the map: parent key -> children keys.
NEST = {
 "account": ["accountEditor"],
 "txns": ["categories"],
 "performance": ["allocation", "opportunity"],
 "goals": ["goalDetail"],
}

# (from, tap, to, drawn?)  — drawn means a mockup shows the affordance.
EDGES = [
 # — getting in ———————————————————————————————————————————————
 ("Open the app", "the icon, the widget, or a notification", "App lock", True),
 ("App lock", "the PIN on the keypad", "Onboarding", True),
 ("App lock", "the PIN on the keypad", "Home", True),
 ("Onboarding", "<b>Start</b>, then the three questions", "Home", True),
 ("Onboarding", "<b>Sample data</b> — the same dashboard on an invented household", "Home", True),
 # — the top bar, which is not the same on every tab ————————
 ("Home", "<b>&#9906;</b> in the top bar", "Search", True),
 ("Accounts", "<b>&#9906;</b> in the top bar", "Search", True),
 ("Reports", "<b>&#9906;</b> in the top bar", "Search", True),
 ("Budgets", "<b>&#9906;</b> &mdash; this tab's bar has no search", "Search", False),
 ("Settings", "<b>&#9906;</b> &mdash; this tab's bar has no search", "Search", False),
 ("Home", "<b>&#9873;</b> in the top bar", "Alerts", True),
 ("Home", "<b>&#9881;</b> in the top bar", "Settings", True),
 # — Home ————————————————————————————————————————————————————
 ("Home", "<b>Edit</b>, above the watchlist", "Watchlist", True),
 ("Home", "the card row in the watchlist", "Account", True),
 ("Home", "the budget row in the watchlist", "Budgets", True),
 ("Home", "the emergency-fund row", "Emergency fund", True),
 ("Home", "the holding row", "Holdings", True),
 # — Money ———————————————————————————————————————————————————
 ("Accounts", "a bank, card, loan or asset row", "Account", True),
 ("Accounts", "an investment account row", "Holdings", True),
 ("Accounts", "<b>&#8942;</b> &rarr; <b>Transactions</b>", "Transactions", False),
 ("Accounts", "<b>&#8942;</b> &rarr; <b>Add account</b>", "Account editor", False),
 ("Accounts", "the <b>Investments</b> chip, then the total", "Performance", False),
 ("Accounts", "a vehicle under the <b>Assets</b> chip", "Vehicles", False),
 ("Account", "<b>Edit</b>", "Account editor", True),
 ("Account", "a row under <i>This cycle</i>", "Transactions", False),
 ("Transactions", "<b>&#9783;</b> &rarr; <b>Categories</b>", "Categories", False),
 ("Performance", "a holding row", "Holdings", False),
 ("Performance", "the asset-class split", "Allocation", False),
 ("Performance", "a holding you do not own yet", "Opportunity", False),
 # — Plan ————————————————————————————————————————————————————
 ("Plan", "the <b>Goals</b> segment", "Goals", True),
 ("Plan", "the <b>Emergency</b> segment", "Emergency fund", True),
 ("Plan", "the <b>Order</b> segment", "Order of operations", True),
 ("Plan", "the <b>Simulators</b> segment", "Simulators", True),
 ("Plan", "a sixth segment, <b>Afford</b>", "Purchase advisor", False),
 ("Goals", "a goal row", "Goal detail", True),
 ("Order of operations", "the <b>High-interest debt</b> step", "Accounts", False),
 ("Order of operations", "the <b>Finish the emergency fund</b> step", "Emergency fund", False),
 ("Order of operations", "the <b>tax shelters, goals, taxable</b> step", "Goals", False),
 ("Purchase advisor", "<b>Ask about this</b> &mdash; the verdict in words, under the seven checks",
  "Assistant", False),
 # — Reports —————————————————————————————————————————————————
 ("Reports", "the <i>need / want / invest</i> row", "Analysis", True),
 ("Analysis", "a category row &mdash; the ledger behind that share of the chart", "Transactions",
  False),
 # — You —————————————————————————————————————————————————————
 ("Settings", "<b>Alerts</b>", "Alerts", True),
 ("Settings", "<b>What this app may use</b>", "Consents", True),
 ("Settings", "<b>Erase everything</b>", "Erase everything", True),
 ("Settings", "<b>How this works</b>", "Help", False),
 ("Alerts", "<b>Settings</b>", "Settings", True),
 ("Alerts", "<b>review</b>, on the bank-alerts row", "Bank-alert drafts", True),
 ("Alerts", "<b>pay</b>, on the card row", "Account", True),
 ("Consents", "<b>See what you would stop receiving</b>, on the bank-messages row", "Alerts",
  False),
 # — the + button ————————————————————————————————————————————
 ("The + button", "a tap", "Add transaction", False),
 ("The + button", "a long press", "Quick actions", True),
 ("Add transaction", "<b>Scan</b>", "Receipt review", True),
 ("Add transaction", "<b>Save</b> &mdash; back to the tab you came from", "Home", True),
 ("Quick actions", "<b>Add an expense</b>", "Add transaction", True),
 ("Quick actions", "<b>Scan a receipt</b>", "Receipt review", True),
 ("Quick actions", "<b>Confirm bank alerts</b>", "Bank-alert drafts", True),
 ("Quick actions", "<b>Can I afford&hellip;?</b>", "Purchase advisor", True),
 ("Quick actions", "<b>Add a goal</b>", "Goals", True),
 ("Quick actions", "<b>Log a reading</b>", "Vehicles", True),
 ("Bank-alert drafts", "<b>Settings</b>", "Consents", False),
 ("Bank-alert drafts", "<b>Confirm</b>, on a draft row &mdash; it lands tagged <i>from an alert</i>",
  "Transactions", True),
 # — Search reaches across every tab ——————————————————————————
 ("Search", "a transaction result", "Transactions", True),
 ("Search", "a category result", "Budgets", True),
 ("Search", "a help result", "Help", True),
 ("Search", "a merchant-rule result", "Categories", False),
 ("Search", "<b>Ask this instead</b>", "Assistant", False),
]

# (title, [(screen key or None, label)], prose)
JOURNEYS = [
 ("The first two minutes", ["onboarding", "home"],
  "v4 spends its first screen saying what will be asked and why, so the three questions arrive already "
  "justified &mdash; and it keeps v1's second exit: <b>Sample data</b> opens the same Home on an "
  "invented household, for somebody who wants to look before answering anything."),
 ("Record what you just spent", ["quickactions", "add", "home"],
  "A tap on <b>+</b> goes straight to the keypad; a long press opens the sheet when it is one of the "
  "rarer five. Either way the amount is first, the category is already guessed from the last time you "
  "spent that amount, and Save returns you to the tab you were on."),
 ("Clear a week of bank alerts", ["alerts", "sms", "txns"],
  "This is the journey v1 cannot do: there, the drafts sit behind a form for typing a payment by hand. "
  "In v4 the alert inbox says <i>2 bank alerts read &middot; waiting for you to confirm</i>, and "
  "<b>review</b> opens the drafts with a confidence per row. Confirmed drafts land in Transactions, "
  "tagged <i>from an alert</i> so the ledger says where each one came from."),
 ("Understand a card before it is due", ["home", "account", "accountEditor"],
  "The card is on the watchlist because the user pinned it, so the route is one tap. The account screen "
  "prices the thing no other version shows &mdash; <b>&#8377;497</b>, what paying the minimum would cost "
  "in the first month &mdash; and <b>Edit</b> is there because that figure only exists once the rate is "
  "entered."),
 ("Find out where the money went", ["reports", "analysis", "txns"],
  "The Reports tab lists what can be produced; the <i>need / want / invest</i> row opens the picture. "
  "From a category bar in Analysis, the filtered ledger is one more tap. Three taps from the tab bar to "
  "the transactions behind any share of the chart."),
 ("Look at the portfolio", ["accounts", "performance", "holdings"],
  "The Money tab totals what you own and what you owe; the Investments chip narrows it; Performance is "
  "the portfolio with its XIRR and range control; a fund row opens the lots underneath it. Two of these "
  "three steps are proposed rather than drawn &mdash; see the gaps."),
 ("Decide what to do with the spare", ["budgets", "order", "goals", "goalDetail"],
  "The Plan tab's five segments are the whole plan: this month, the goals after it, the buffer under "
  "them, the ranking between them and the what-ifs. <i>Where the spare goes</i> names the step that "
  "claims the money; a goal's detail page prices three ways to close its gap rather than restating the "
  "gap."),
 ("Ask whether you can afford something", ["quickactions", "advisor", "ask"],
  "<b>Can I afford&hellip;?</b> from the sheet reaches the seven checks and a verdict with a badge. The "
  "assistant answers the same question in words and carries its tools under the answer &mdash; but "
  "nothing in v4 draws a way to reach it, which is the largest gap in this map."),
 ("Change what the app may do", ["settings", "consents", "alerts"],
  "The You tab shows state without opening a row &mdash; <i>1 of 4 on</i>, <i>last written 2 Oct</i>. "
  "Consents give purpose, date and consequence per row. The alert inbox is the other half: it is where "
  "you see what you would stop receiving before you mute it."),
 ("Leave, and take nothing with you", ["settings", "erase", None],
  "Erase states the scope first &mdash; 4 accounts, 1,284 transactions, 2 goals, 38 receipts &mdash; "
  "then what it cannot reach, then asks for a typed word and the PIN. The key is destroyed first, which "
  "is what makes the rest unreadable, and the app closes itself."),
]


DIR = Path(__file__).resolve().parent              # docs/design/redesign-v4
DOC = DIR / "v4-flow.html"
PDF = DIR.parent / "AI_Personal_CFO_v4_flow.pdf"

TITLE_TO_KEY = {title: key for key, (title, _) in SCREENS.items()}
INK, TEAL, RULE, FILL, HEAD, MUTED = "#15201d", "#00494e", "#c8d8d4", "#eef3f2", "#e7efed", "#4e6160"


def incoming(title: str) -> list[tuple[str, str, str, bool]]:
    """Result: every edge that ends at [title]. Input: a screen title. Output: the edges."""
    return [e for e in EDGES if e[2] == title]


def outgoing(title: str) -> list[tuple[str, str, str, bool]]:
    """Result: every edge that starts at [title]. Input: a screen title. Output: the edges."""
    return [e for e in EDGES if e[0] == title]


def only_proposed(title: str) -> bool:
    """Result: True when no mockup draws a way in. Input: a screen title. Output: bool."""
    rows = incoming(title)
    return bool(rows) and not any(e[3] for e in rows)


class Map:
    """The v4 graph drawn as one SVG, in five columns under a tab bar.

    Why:  the five tabs *are* the shape of this design, so the picture is five columns with the
          bar beneath them rather than a graph laid out by force. Everything is read from the edge
          list, so a row added to the table appears here and a screen with no drawn way in is
          dashed without anyone remembering to dash it.
    What: four bands — getting in, the tabs with their screens, the + button, and the four
          surfaces that reach across tabs.
    Result: an SVG string. Changelog: 2026-10-17 — Created.
    """

    W = 1240

    def __init__(self) -> None:
        """Input: none. Output: none."""
        self.p: list[str] = []
        self.y = 0

    def box(self, x, y, w, h, fill="#ffffff", dash="") -> None:
        """Result: a rounded rectangle, dashed when [dash] is set."""
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.p.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="8" fill="{fill}" '
                      f'stroke="{RULE}" stroke-width="1.4"{d}/>')

    def t(self, x, y, s, size=15, weight="normal", fill=INK, anchor="start") -> None:
        """Result: one line of SVG text. Input: position, string, type settings."""
        self.p.append(f'<text x="{x}" y="{y}" font-family="DejaVu Sans, sans-serif" '
                      f'font-size="{size}" font-weight="{weight}" fill="{fill}" '
                      f'text-anchor="{anchor}">{html.escape(s)}</text>')

    def arrow(self, x1, y1, x2, y2, dash="") -> None:
        """Result: an arrow between two points, dashed when [dash] is set."""
        d = f' stroke-dasharray="{dash}"' if dash else ""
        self.p.append(f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{TEAL}" '
                      f'stroke-width="1.6" marker-end="url(#t)"{d}/>')

    def band(self, label: str) -> None:
        """Result: a band heading; `y` advances past it."""
        self.y += 30
        self.t(0, self.y, label.upper(), 13, "bold", MUTED)
        self.y += 10

    def entry(self) -> None:
        """Draw how a session begins, from the four edges that start outside the tabs."""
        self.band("getting in")
        top = self.y + 8
        names = ["Open the app", "App lock", "Onboarding", "Home"]
        w, gap = 232, 54
        xs = [i * (w + gap) for i in range(4)]
        for name, x in zip(names, xs):
            self.box(x, top, w, 46, fill=HEAD if name == "Home" else ("#ffffff" if name != "Open the app" else FILL))
            self.t(x + w // 2, top + 29, name, 16, "bold", anchor="middle")
        for i in range(3):
            self.arrow(xs[i] + w + 4, top + 23, xs[i + 1] - 6, top + 23)
        self.t(xs[1] + 4, top + 66, "only if a PIN is set", 13, fill=MUTED)
        self.t(xs[2] + 4, top + 66, "first run only — three questions", 13, fill=MUTED)
        self.p.append(f'<path d="M {xs[1] + w // 2} {top - 2} C {xs[1] + 150} {top - 56}, '
                      f'{xs[3] - 40} {top - 56}, {xs[3] + w // 2} {top - 4}" fill="none" '
                      f'stroke="{TEAL}" stroke-width="1.6" marker-end="url(#t)"/>')
        self.t((xs[1] + xs[3]) // 2 + w // 2, top - 44, "every launch after the first", 13,
               fill=TEAL, anchor="middle")
        self.y = top + 78

    def topbar(self) -> None:
        """Draw the three top-bar destinations, which belong to no tab."""
        self.band("the top bar — on every tab")
        top = self.y + 8
        items = [("⦺  Search", "reaches every tab"), ("⚑  Alerts", "the notification inbox"),
                 ("⚙  You", "the settings tab")]
        w = (self.W - 2 * 18) // 3
        for i, (name, note) in enumerate(items):
            x = i * (w + 18)
            self.box(x, top, w, 46, fill=FILL)
            self.t(x + 14, top + 22, name, 15, "bold")
            self.t(x + 14, top + 38, note, 12.5, fill=MUTED)
        self.y = top + 58

    def tabs(self) -> None:
        """Draw the five tab columns and the bar beneath them."""
        self.band("the five tabs — and what is inside each")
        top = self.y + 8
        col = (self.W - 4 * 12) // 5
        bottoms = []
        for i, (tab, root, question, inside) in enumerate(TABS):
            x = i * (col + 12)
            self.box(x, top, col, 52, fill=HEAD)
            self.t(x + 12, top + 22, tab, 16, "bold", TEAL)
            self.t(x + 12, top + 40, SCREENS[root][0], 13, fill=MUTED)
            y = top + 62
            drawn_children = [k for k in inside if k not in sum(NEST.values(), [])]
            for key in drawn_children:
                y = self.child(x, y, col, key, 0)
                for kid in NEST.get(key, []):
                    y = self.child(x, y, col, kid, 1)
            bottoms.append(y)
        floor = max(bottoms) + 10
        self.box(0, floor, self.W, 40, fill=FILL)
        for i, (tab, *_rest) in enumerate(TABS):
            self.t(i * (col + 12) + col // 2, floor + 26, tab, 15, "bold",
                   TEAL if i == 0 else MUTED, anchor="middle")
        self.y = floor + 52

    def child(self, x: int, y: int, col: int, key: str, depth: int) -> int:
        """Draw one screen inside a tab column, dashed when nothing draws a way in.

        Result: the next free y. Input: the column position, the screen key, the nesting depth.
        """
        title = SCREENS[key][0]
        pad = 14 * depth
        dash = "5 4" if only_proposed(title) else ""
        self.box(x + pad, y, col - pad, 26, dash=dash)
        self.t(x + pad + 10, y + 18, ("↳ " if depth else "") + title, 13.5,
               fill=MUTED if dash else INK)
        return y + 30

    def plus(self) -> None:
        """Draw the + button's lane: one tap, one long press, and what each reaches."""
        self.band("the + button — from any screen")
        top = self.y + 8
        sheet = [e[2] for e in outgoing("Quick actions")]
        height = 40 + 24 * len(sheet)
        self.box(0, top, self.W, height, fill=FILL, dash="7 5")
        self.t(16, top + 26, "The + button", 16, "bold")
        self.t(16, top + 44, "never drawn in a v4 mockup — proposed here", 12.5, fill=MUTED)
        self.box(330, top + 14, 200, 30, dash="5 4")
        self.t(344, top + 34, "tap → Add transaction", 13.5, fill=MUTED)
        self.box(330, top + 52, 200, 30)
        self.t(344, top + 72, "long press → the sheet", 13.5)
        for i, target in enumerate(sheet):
            y = top + 16 + 24 * i
            self.box(600, y, self.W - 600, 20)
            self.t(612, y + 15, target, 12.5)
        self.arrow(560, top + 67, 592, top + 16 + 12 * len(sheet))
        self.y = top + height + 10

    def crossers(self) -> None:
        """Draw the four surfaces that reach into other tabs — the reason this shell stays thin."""
        self.band("the four surfaces that reach across tabs")
        top = self.y + 8
        sources = ["Home", "Search", "Alerts", "Quick actions"]
        labels = {"Home": "the watchlist, which the user arranges",
                  "Search": "one box over everything on the phone",
                  "Alerts": "every interruption, with its action",
                  "Quick actions": "six actions, none of which moves money"}
        w = (self.W - 3 * 12) // 4
        tallest = 0
        for i, src in enumerate(sources):
            targets = [e[2] for e in outgoing(src) if e[2] not in ("Search", "Alerts", "Settings")]
            h = 54 + 20 * len(targets)
            tallest = max(tallest, h)
            x = i * (w + 12)
            self.box(x, top, w, h)
            self.t(x + 12, top + 24, src, 15, "bold", TEAL)
            self.t(x + 12, top + 41, labels[src], 11.5, fill=MUTED)
            for j, target in enumerate(targets):
                self.t(x + 20, top + 60 + 20 * j, "→ " + target, 12.5)
        self.y = top + tallest + 8

    def render(self) -> str:
        """Result: the whole SVG, sized to what was drawn."""
        self.entry()
        self.topbar()
        self.tabs()
        self.plus()
        self.crossers()
        h = self.y + 8
        head = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {self.W} {h}" '
                f'width="{self.W}" height="{h}"><defs>'
                f'<marker id="t" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" '
                f'markerHeight="7" orient="auto-start-reverse">'
                f'<path d="M 0 1 L 9 5 L 0 9 z" fill="{TEAL}"/></marker></defs>'
                f'<rect width="{self.W}" height="{h}" fill="#ffffff"/>')
        return head + "".join(self.p) + "</svg>"


STYLE = """
@page { size: A4; margin: 13mm 13mm 15mm; }
* { box-sizing: border-box; }
body { font-family: "DejaVu Serif", Georgia, serif; font-size: 10pt; line-height: 1.45; color: #15201d; margin: 0; }
h1, h2, h3, h4, .sans { font-family: "DejaVu Sans", Helvetica, sans-serif; }
h1 { font-size: 27pt; color: #00494e; margin: 0 0 8pt; line-height: 1.1; }
h2 { font-size: 15pt; color: #00494e; margin: 0 0 3pt; padding-bottom: 3pt; border-bottom: 1.5pt solid #00494e; break-after: avoid; }
h3 { font-size: 10.5pt; margin: 9pt 0 3pt; break-after: avoid; }
h4 { font-size: 9.5pt; margin: 7pt 0 2pt; color: #00494e; break-after: avoid; }
p { margin: 0 0 6pt; orphans: 3; widows: 3; }
ul { margin: 0 0 7pt 13pt; padding: 0; }
li { margin-bottom: 3.5pt; }
code { font-family: "DejaVu Sans Mono", monospace; font-size: 8.4pt; background: #eef3f2; padding: 0 2px; }
b.lead { font-weight: 700; }
.cover { break-after: page; padding-top: 40mm; }
.cover .sub { font-size: 12.5pt; color: #37514b; }
.cover .meta { margin-top: 18mm; font-size: 9pt; color: #4e6160; }
section { break-before: page; }
section.flow { break-before: auto; }
.where { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 8.5pt; color: #4e6160; margin: 0 0 7pt; }
table { border-collapse: collapse; width: 100%; font-size: 8.6pt; margin: 0 0 8pt; }
tr { break-inside: avoid; }
th, td { border: 0.5pt solid #c8d8d4; padding: 3.5pt 5pt; text-align: left; vertical-align: top; }
th { background: #e7efed; font-family: "DejaVu Sans", Helvetica, sans-serif; }
.rule { background: #f3f7f6; border-left: 2pt solid #00696e; padding: 5pt 7pt; font-size: 9pt; margin: 6pt 0; break-inside: avoid; }
.warnbox { background: #fbeedd; border-left: 2pt solid #8a5000; padding: 5pt 7pt; font-size: 9pt; margin: 6pt 0; break-inside: avoid; }
.tag { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7.4pt; padding: 0.5pt 3pt; border-radius: 2pt; white-space: nowrap; }
.tag.d { background: #e7efed; color: #00494e; }
.tag.p { background: #fbeedd; color: #8a5000; }

/* The map takes a page of its own: it is taller than it is wide. */
.mapwrap { text-align: center; margin: 0; break-inside: avoid; }
.mapwrap svg { width: 100%; height: auto; max-height: 232mm; }
.mapwrap figcaption { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 8pt; color: #4e6160; margin-top: 4pt; }

/* A tab's own page: the root screen beside what is inside it. */
.tabhead { display: flex; gap: 6mm; align-items: flex-start; margin: 0 0 7pt; break-inside: avoid; }
.tabhead img { height: 104mm; border: 0.5pt solid #c8d8d4; background: #fff; }
.tabhead .says { flex: 1; }
.inside { display: flex; flex-wrap: wrap; gap: 4mm; margin: 2pt 0 7pt; }
.inside figure { margin: 0; text-align: center; width: 30mm; }
.inside img { width: 30mm; border: 0.5pt solid #c8d8d4; background: #fff; }
.inside figcaption { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7.4pt; color: #4e6160; margin-top: 2pt; }

/* A journey: the screens in the order a person meets them. */
.journey { display: flex; align-items: flex-start; gap: 2mm; margin: 4pt 0 6pt; break-inside: avoid; }
.journey figure { margin: 0; text-align: center; width: 31mm; }
.journey img { width: 31mm; border: 0.5pt solid #c8d8d4; background: #fff; }
.journey figcaption { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7.2pt; color: #4e6160; margin-top: 2pt; }
.journey .arr { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 13pt; color: #00696e; margin-top: 22mm; }
.journey .end { font-family: "DejaVu Sans", Helvetica, sans-serif; font-size: 7.6pt; color: #4e6160;
  background: #eef3f2; border: 0.5pt solid #c8d8d4; border-radius: 3pt; padding: 4pt 3pt; width: 24mm;
  text-align: center; margin-top: 20mm; }
"""


def tag(drawn: bool) -> str:
    """Result: the badge that says whether a mockup draws this edge or the document proposes it."""
    return '<span class="tag d">drawn</span>' if drawn else '<span class="tag p">proposed</span>'


def edge_table(rows) -> str:
    """Result: an HTML table of [rows], each a (from, tap, to, drawn) edge."""
    out = ['<table><tr><th style="width:34mm">From</th><th>What the user taps</th>'
           '<th style="width:34mm">To</th><th style="width:15mm">Source</th></tr>']
    for frm, tap, to, drawn in rows:
        out.append(f"<tr><td><b>{frm}</b></td><td>{tap}</td><td><b>{to}</b></td>"
                   f"<td>{tag(drawn)}</td></tr>")
    out.append("</table>")
    return "".join(out)


def shot(key: str) -> str:
    """Result: the path to a screen's render, relative to the document."""
    return f"shots/{key}.png"


def journey_strip(steps) -> str:
    """Result: a strip of renders with arrows; a `None` step becomes a worded end-state."""
    out = ['<div class="journey">']
    for i, key in enumerate(steps):
        if i:
            out.append('<div class="arr">&rsaquo;</div>')
        if key is None:
            out.append('<div class="end">the app closes</div>')
        else:
            out.append(f'<figure><img src="{shot(key)}" alt="{SCREENS[key][0]}">'
                       f"<figcaption>{SCREENS[key][0]}</figcaption></figure>")
    out.append("</div>")
    return "".join(out)


# Screens whose exit is not navigation: the table would otherwise call these dead ends.
ENDS = {
 "Erase everything": "the erase finishes and <b>the app closes itself</b> — the next launch is a "
                     "fresh install",
 "Add transaction": "Save returns you to the tab you were on",
 "Receipt review": "confirm or discard, and you are back on the capture form",
}

TAB_PROSE = {
 "Home": ("<b class='lead'>What it answers:</b> <i>what needs me today?</i> "
   "Safe-to-spend with its day rate, net worth with its 30-day change, a chart with ranges, and then "
   "the watchlist &mdash; the one list in v4 the user arranges rather than an engine. "
   "Every watchlist row is a route: the card opens the card, the budget opens Budgets, the fund opens "
   "its holdings. That is the whole navigational idea of this tab. There is no menu on it, because a "
   "row that states a figure is a better link than a word that names a screen.",
   "<b>Back</b> leaves the app; Home is the root of its own stack. Switching tabs keeps each tab's "
   "depth, so returning to Money lands on the account you were reading."),
 "Money": ("<b class='lead'>What it answers:</b> <i>what do I have, and where did it go?</i> "
   "It opens on net worth split into <i>you own</i> and <i>you owe</i>, with chips that narrow the "
   "list &mdash; Bank, Cards, Loans, Investments, Assets. A row is the route: a card or loan opens "
   "the account screen, an investment account opens its holdings. This is the tab with the most "
   "screens and, as the gaps section says, the most routes v4 never drew.",
   "<b>Back</b> walks out the way you came in: holdings &rarr; accounts, editor &rarr; account."),
 "Plan": ("<b class='lead'>What it answers:</b> <i>what am I doing about it?</i> "
   "Five segments across the top &mdash; Budgets, Goals, Emergency, Order, Simulators &mdash; which is "
   "v4's real structural decision: the whole plan is one tab with five sections rather than five "
   "buttons on a dashboard. The segment strip means switching between this month and the years after "
   "it costs one tap and never leaves the tab.",
   "<b>Back</b> from a goal returns to the goals segment, not to the first one."),
 "Reports": ("<b class='lead'>What it answers:</b> <i>show me the record.</i> "
   "A period control &mdash; Oct, this financial year, last, custom &mdash; then what can be produced: "
   "a monthly statement, the need/want/invest split, a tax summary marked <i>draft</i>, and the whole "
   "ledger as JSON. The row that carries a chart opens Analysis, where the same split becomes a "
   "picture with the festival week marked.",
   "<b>Back</b> from Analysis returns to the Reports list. Nothing here uploads: every report is "
   "built on the phone and saved where the user chooses."),
 "You": ("<b class='lead'>What it answers:</b> <i>what may it do, and what does it know?</i> "
   "Rows that show their state without being opened &mdash; <i>1 of 4 on</i>, <i>last written 2 "
   "Oct</i>, <i>3 kinds</i> &mdash; so the tab can be read rather than explored. Three of those rows "
   "are routes: the alert inbox, the consents record, and the erase page.",
   "<b>Back</b> returns to the tab you were on before the &#9881; shortcut, if that is how you "
   "arrived."),
}

FIXES = [
 ("Notifications open the app, not the screen",
  "The <b>Alerts</b> inbox is a screen, and every row carries the action it is about &mdash; "
  "<b>pay</b> opens the card, <b>review</b> opens the drafts. An alert that was missed is still there.",
  True),
 ("The widget opens the app, not the figure",
  "Unchanged by v4 &mdash; no mockup draws the widget. The watchlist is the nearest thing: what the "
  "widget should show is now something the user has already chosen.", False),
 ("The category editor hides behind the transaction list",
  "Categories is a Money-tab screen with this month's spend per row, and Search reaches a category "
  "directly. The entry from Transactions is proposed rather than drawn.", True),
 ("Receipt review and bank drafts hide behind the capture form",
  "Both are first-class entries on the quick-action sheet, and the drafts also hang off the alert "
  "that mentions them. This is the clearest thing v4's flow fixes.", True),
 ("The + button floats over screens it has no business on",
  "v4 states the gesture &mdash; tap to capture, long press for the sheet &mdash; but <b>draws no + "
  "anywhere</b>, so where it is suppressed is still unanswered.", False),
 ("Twelve navigation links in one stack",
  "Gone. Five tabs, five Plan segments, and rows that are routes. No screen in v4 carries a shelf of "
  "equally weighted links.", True),
]

GAPS = [
 ("The + button is never drawn", "The quick-action sheet says &ldquo;long-press the + on any "
  "screen&rdquo;, and no mockup contains a +. Its position, and the screens it must be suppressed "
  "on, are unanswered.",
  "A render of a tab root with the button on it, and a rule for where it does not appear."),
 ("The assistant has no way in", "v2 gave Ask a tab; v4 spent that tab on Reports and never replaced "
  "the entry. The screen exists and nothing reaches it.",
  "Either the search box doubles as the ask box, or Ask is a row on Home. Two routes are proposed "
  "here &mdash; <b>Ask this instead</b> in search, and <b>Ask about this</b> under the advisor's "
  "verdict &mdash; and both are still proposals: no mockup draws either."),
 ("The ranking does not open what it ranks", "v1's order-of-operations screen carries three "
  "links &mdash; open your goals, open your emergency fund, add the card's rate in Accounts "
  "&mdash; and they are the best navigation in the shipped app. v4 redraws the screen as a table "
  "and drops all three.",
  "The step is the link, as it is in v1: the debt step opens Accounts, the fund step opens the "
  "fund, the goals step opens Goals."),
 ("The tab bar is drawn on nine screens of 34", "Walk the prototype and it is obvious: open a "
  "goal, an account or the erase page and the bar is gone, so the only way to another tab is back "
  "out the way you came. Nine screens draw it, twenty-five do not.",
  "A decision, either way: the bar stays on every screen inside a tab, or it is stated that depth "
  "replaces it. The mockups currently do both."),
 ("The top bar changes from tab to tab", "Search is drawn on Home, Money and Reports; the alert "
  "bell and the settings cog are drawn on Home alone. A bar that changes is a bar nobody trusts.",
  "One bar: search everywhere, and the bell wherever an alert is waiting."),
 ("Help has no way in", "Search returns help results, which is a way to arrive at it by accident. "
  "Nothing offers it on purpose.", "A row in the You tab, which is where a reader would look."),
 ("Transactions is in the Money tab with no route from it", "The Money root is accounts; the "
  "transactions screen states it belongs to that tab and no mockup connects them.",
  "A segment strip on Money &mdash; Accounts | Transactions &mdash; or an overflow item."),
 ("Performance and Allocation float", "Both are portfolio screens with no drawn parent. The "
  "Investments chip on Money is the obvious one.",
  "The chip's total becomes the route, and Allocation hangs off Performance."),
 ("Vehicles and Opportunity have only the sheet", "Each is reachable from quick actions and nowhere "
  "else, which makes them actions rather than places.",
  "A vehicle is an asset account, so the asset row should open it; Opportunity belongs under a "
  "holding you do not own yet."),
]


def build() -> int:
    """Assemble the document and print it.

    Result: 0 on success, 1 if Chrome fails. Output: the HTML, the PDF and a summary line.
    """
    drawn = sum(1 for e in EDGES if e[3])
    proposed = len(EDGES) - drawn
    out: list[str] = []
    a = out.append

    a(f"""<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>AI Personal CFO — v4, the flow</title>
<!--
  Why:  v4 proposes 34 screens and five tabs and never says how a person travels between them.
        The shipped app has that document (docs/screens/USER_FLOW.md); the proposal needs one too,
        or it cannot be compared with what it would replace.
  What: the shell, a map drawn from the edge list, every arrow as a table, the five tabs screen by
        screen, ten journeys, what the flow fixes and what it leaves open.
  Result: printed to docs/design/AI_Personal_CFO_v4_flow.pdf. No application code was touched.
  Changelog: 2026-10-17 — Created. Generated: do not hand-edit; the map is drawn from the table.
-->
<style>{STYLE}</style>
</head>
<body>

<section class="cover flow">
  <h1>AI Personal CFO<br>v4 — the flow</h1>
  <p class="sub">Who goes where in the instrument panel: five tabs, 34 screens,
     and every arrow between them.</p>
  <p class="meta">
    Companion to <code>AI_Personal_CFO_v4.pdf</code>, which says what each screen shows.
    This one says how anybody reaches it.<br>
    Beside: <code>docs/screens/USER_FLOW.pdf</code> — the same map of the app as it ships today.<br>
    <b>{len(EDGES)} arrows: {drawn} drawn in a v4 mockup, {proposed} proposed here to make the
    design reachable.</b><br>
    <b>No application code was changed to produce this.</b>
  </p>
</section>

<section class="flow">
  <h2>How to read this</h2>
  <p>v4's mockups draw each screen's chrome — the tab it belongs to, its back arrow, the actions in
     its top bar. What they do not draw is a graph. A design with 34 screens and no stated way
     through them cannot be built or argued with, so this document states it.</p>
  <p><b class="lead">Every arrow carries its source.</b> An arrow marked {tag(True)} is visible in a
     mockup: a row, a segment, a button, an icon in the top bar. An arrow marked {tag(False)} is
     proposed here, because the screen exists in v4 and nothing in v4 reaches it. The proposed ones
     are not filler — they are the design's unfinished edges, and they are listed again at the end
     with what each would take to settle.</p>
  <ul>
    <li><b class="lead">A tab</b> is one of five places the bottom bar can put you. Each keeps its
      own stack, so leaving Money for Plan and coming back lands on the account you were reading.</li>
    <li><b class="lead">A segment</b> is a section inside a tab — Plan has five. Switching segment
      is not navigation and does not stack.</li>
    <li><b class="lead">A sheet</b> covers the screen instead of replacing it. v4 has two: the
      quick-action sheet, and capture itself.</li>
    <li><b class="lead">The bottom bar is not in the table.</b> Where it is drawn, every tab is
      one tap from every other — forty more arrows that would say nothing. It is drawn on nine of
      the 34 screens: the five roots, plus Transactions, Goals, Analysis and the assistant. On the
      other twenty-five, Back is the only way out, which is the next row of the gaps.</li>
    <li><b class="lead">A row is usually the route.</b> This is v4's one navigational rule: the
      thing that states a figure is what opens the screen behind it. There is no menu of
      destinations anywhere in the design.</li>
  </ul>
  <h3>The shell</h3>
  <table>
    <tr><th style="width:20mm">Tab</th><th style="width:26mm">Opens on</th><th>The question it
      answers</th><th style="width:58mm">What is inside it</th></tr>""")

    for tab, root, question, inside in TABS:
        names = ", ".join(SCREENS[k][0] for k in inside)
        a(f"<tr><td><b>{tab}</b></td><td>{SCREENS[root][0]}</td><td><i>{question}</i></td>"
          f"<td>{names}</td></tr>")
    a(f"""</table>
  <div class="rule"><b>Three screens belong to no tab.</b> Search and Alerts hang off the top bar;
    the quick-action sheet hangs off the + button. App lock and onboarding sit before the shell
    exists, and the assistant belongs to no tab <i>and</i> no bar — see the gaps.<br>
    <b>The top bar is not the same on every tab.</b> Home draws all three icons; Money and Reports
    draw search only; Plan and You draw none. Either search is reachable from everywhere or it is
    not, and four of the five tabs currently say it is not.</div>
</section>

<section>
  <h2>The map</h2>
  <figure class="mapwrap">{Map().render()}
    <figcaption>Drawn from the {len(EDGES)}-row table that follows. A dashed box is a screen no
      mockup draws a way into.</figcaption>
  </figure>
</section>

<section>
  <h2>Every arrow</h2>
  <p class="where">{drawn} drawn &middot; {proposed} proposed &middot; {len(EDGES)} in total</p>
  <h3>Getting in, and the top bar</h3>
  {edge_table(EDGES[:8])}
  <h3>Inside the tabs</h3>
  {edge_table([e for e in EDGES[8:] if e[0] not in ("The + button", "Quick actions", "Add transaction", "Search", "Alerts", "Bank-alert drafts")])}
  <h3>The + button, the sheet, and the inbox</h3>
  {edge_table([e for e in EDGES if e[0] in ("The + button", "Quick actions", "Add transaction", "Alerts", "Bank-alert drafts")])}
  <h3>Search, which reaches across every tab</h3>
  {edge_table([e for e in EDGES if e[0] == "Search"])}
</section>
""")

    for tab, root, question, inside in TABS:
        says, back = TAB_PROSE[tab]
        a(f"""<section>
  <h2>The {tab} tab</h2>
  <p class="where">opens on {SCREENS[root][0]} &middot; {len(inside) + 1} screens</p>
  <div class="tabhead">
    <img src="{shot(root)}" alt="{SCREENS[root][0]}">
    <div class="says"><p>{says}</p><p>{back}</p></div>
  </div>
  <div class="inside">""")
        for key in inside:
            a(f'<figure><img src="{shot(key)}" alt="{SCREENS[key][0]}">'
              f"<figcaption>{SCREENS[key][0]}</figcaption></figure>")
        a('</div><table><tr><th style="width:30mm">Screen</th><th>You get there by</th>'
          "<th>It leads to</th></tr>")
        for key in [root] + inside:
            title = SCREENS[key][0]
            ins = "<br>".join(f"{e[0]} &mdash; {e[1]} {tag(e[3])}" for e in incoming(title)) or \
                "<i>nothing reaches it</i>"
            links = "<br>".join(f"{e[1]} &rarr; <b>{e[2]}</b>" for e in outgoing(title))
            outs = links or ENDS.get(title) or \
                "<i>nowhere new &mdash; Back is the only way out</i>"
            a(f"<tr><td><b>{title}</b></td><td>{ins}</td><td>{outs}</td></tr>")
        a("</table></section>\n")

    a("<section><h2>Ten journeys, end to end</h2>\n<p>Each strip is a path through v4 in order. "
      "Read them if you want to know what <i>using</i> this design would feel like rather than what "
      "is in it.</p>")
    for i, (title, steps, prose) in enumerate(JOURNEYS, 1):
        a(f"<h3>{i} &middot; {title}</h3>{journey_strip(steps)}<p>{prose}</p>")
    a("</section>\n")

    a("""<section>
  <h2>What v4's flow fixes — and what it does not</h2>
  <p>The shipped app's map, in <code>docs/screens/USER_FLOW.pdf</code>, ends with six findings.
     v4 was designed before that document existed, so this is a fair test of the design rather
     than a checklist it was built against.</p>
  <table><tr><th style="width:52mm">The finding, in the app as it ships</th>
    <th>What v4 does about it</th><th style="width:16mm">Fixed</th></tr>""")
    for finding, answer, fixed in FIXES:
        mark = ('<span class="tag d">yes</span>' if fixed else '<span class="tag p">no</span>')
        a(f"<tr><td><b>{finding}</b></td><td>{answer}</td><td>{mark}</td></tr>")
    a(f"""</table>
  <div class="rule"><b>Four of six.</b> The two it leaves are the two it never drew: the widget,
    which no v4 mockup contains, and the + button, which v4 describes and does not draw.</div>
</section>

<section>
  <h2>What this map leaves open</h2>
  <p>The {proposed} proposed arrows are not evenly spread. They cluster in {len(GAPS)} places, and
     each is a decision v4 has not made rather than a line somebody forgot to draw.</p>
  <table><tr><th style="width:46mm">What is open</th><th>Why it matters</th>
    <th style="width:56mm">What would settle it</th></tr>""")
    for what, why, settle in GAPS:
        a(f"<tr><td><b>{what}</b></td><td>{why}</td><td>{settle}</td></tr>")
    a("""</table>
  <div class="warnbox"><b>The assistant is the one that matters.</b> v2 gave it a tab of its own.
    v4 spent that tab on Reports — a defensible trade, since Reports earns trust and the assistant
    is the riskiest surface in the product — but it never replaced the entry. A screen that exists
    and cannot be reached is worse than a screen that was cut, because it looks finished.</div>
  <h3>How deep anything is</h3>
  <table>
    <tr><th style="width:16mm">Taps</th><th>From the tab bar</th></tr>
    <tr><td><b>0</b></td><td>Home, Accounts, Budgets, Reports, Settings — the five roots</td></tr>
    <tr><td><b>1</b></td><td>Watchlist, Search, Alerts, Account, Holdings, Transactions, Goals,
      Emergency fund, Order of operations, Simulators, Analysis, Consents, Erase everything, Help,
      Add transaction and the quick-action sheet (the + button, from anywhere)</td></tr>
    <tr><td><b>2</b></td><td>Account editor, Categories, Performance, Goal detail, Receipt review,
      Bank-alert drafts, Purchase advisor, Vehicles</td></tr>
    <tr><td><b>3</b></td><td>Allocation, Opportunity — both behind Performance</td></tr>
  </table>
  <p>Nothing is more than three taps from the bar, which is the rule the design language sets. The
     shipped app also meets it, with twelve of its screens at exactly one tap; the difference is not
     depth but what the first tap costs you — a question in v4, a choice from twelve in v1.</p>
</section>

</body>
</html>""")

    DOC.write_text("\n".join(out), encoding="utf-8")
    result = subprocess.run(
        ["google-chrome", "--headless=new", "--disable-gpu", "--no-sandbox",
         "--virtual-time-budget=25000", "--no-pdf-header-footer",
         f"--print-to-pdf={PDF}", DOC.as_uri()],
        capture_output=True, text=True)
    if result.returncode != 0 or not PDF.exists():
        print(result.stderr.strip()[-1500:], file=sys.stderr)
        return 1
    raw = PDF.read_bytes()
    pages = raw.count(b"/Type /Page\n") or raw.count(b"/Type/Page")
    print(f"wrote {DOC}")
    print(f"wrote {PDF}  ({PDF.stat().st_size / 1e6:.1f} MB, ~{pages} pages) · "
          f"{len(EDGES)} edges ({drawn} drawn, {proposed} proposed)")
    return 0


if __name__ == "__main__":
    raise SystemExit(build())
