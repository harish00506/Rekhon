"""v6 screens 14–25, the How do we know? sheet, and Today in dark: plans, decisions, privacy.

Why:  the second half of the 25 shipped screens, redrawn for an adult in a hurry on a phone (NOTES.md).
What: `ScreensB.all()` returns one `Screen` per shipped screen 14–25, then the two v6-only screens.
Result: every figure is v4/v5 fixture data (P-03); only words, order and shape change.
Changelog: 2026-10-31 — Created.
"""
from v6_charts import Charts as C
from v6_parts import Parts as P
from v6_screen import Arrival as A
from v6_screen import Screen


def block(letter: str, kind: str, name: str, sub: str, mark: str, bar: str, note: str = "") -> str:
    """A list entry with a bar under it (input: letter, bucket kind, name, subline, mark html, bar html, note; output: div)."""
    n = f'<div class="s">{note}</div>' if note else ""
    return (f'<div class="rowblock">{P.row(letter, name, sub, kind=kind, right_html=mark)}{bar}{n}</div>')


class ScreensB:
    """Builders for screens 14–25 and the v6-only screens.

    Why: one method per screen keeps each screen's content and reasoning readable on its own.
    What: static methods returning `Screen`.
    Result: `all()` is the ordered list the build uses.
    Changelog: 2026-10-31 — Created.
    Input: none.
    Output: list[Screen] from `all()`.
    """

    TODAY = 13 / 31     # where an even month should be on 13 October

    @classmethod
    def budgets(cls) -> Screen:
        """14 · Budgets: will each budget last the month? Bars with a today tick and the run to month end."""
        rows = [block("E", "dreams", "Eating out", "₹4,140 of ₹9,000", P.mark("careful", "Too fast"),
                      C.bullet("dreams", 4140 / 9000, cls.TODAY, 9800 / 9000, "Eating out 46% used, ends at ₹9,800"),
                      "At this speed it ends at ₹9,800, which is ₹800 over."),
                block("F", "spend", "Food", "₹6,420 of ₹12,000", P.mark("fine"),
                      C.bullet("spend", 6420 / 12000, cls.TODAY, 11200 / 12000, "Food 53% used, ends at ₹11,200"),
                      "At this speed it ends at ₹11,200."),
                block("T", "bills", "Travel", "₹2,980 of ₹6,000", P.mark("careful", "A bit fast"),
                      C.bullet("bills", 2980 / 6000, cls.TODAY, 6100 / 6000, "Travel 50% used, ends at ₹6,100"),
                      "At this speed it ends at ₹6,100, which is ₹100 over.")]
        key = C.legend([("muted", "ref", "Black tick: where today should be"), ("careful", "box", "Faded: where it ends at this speed (amber if over)")])
        body = (P.top("Will my budgets last the month?", back=True)
                + P.came("From the 9pm alert: Eating out is going too fast")
                + P.answer("₹18,640", "is left of the <b>₹42,000</b> you planned for October.", why="")
                + f'<div class="list">{"".join(rows)}</div>' + key)
        return Screen(
            "budgets", 14, "Budgets", "Will my budgets last the month?", "plan", body,
            arrive=(A("9pm: the alert says Eating out is going too fast", "notification → this screen, that budget first"),
                    A("Today's pace line shows spending ahead of plan", "tap the line → this screen"),
                    A("Sunday evening, planning the week", "Plan tab → Budgets")),
            before="v1: a list with progress bars, and the budget alert opened the dashboard. v5: jar rows with a level and "
                   "a sentence on where each ends; the level showed how full, not how early in the month.",
            change="Each budget is a bar with a black tick for where today should be and a faded run to where the month "
                   "ends at this speed. A run past the end turns amber. The alert opens this screen with its budget first.",
            why="\"Will it last?\" is a forecast. Drawing the run to month end shows the overshoot before the sentence is "
                "read, and the tick answers \"early or late?\" which a fill level alone cannot.",
            better=("The alert opens the budget it names (v1: the dashboard)",
                    "Ahead or behind pace is drawn with a tick, and over-runs are drawn, not only written",
                    "Every bar keeps its sentence and its word mark, so colour is never alone"),
            chart="bullet", chart_why="Pace against a plan, per budget. A bullet bar with a today tick shows level, pace and overshoot in one line.")

    @staticmethod
    def goals() -> Screen:
        """15 · Goals: what am I saving for, and which goal is late."""
        rows = [block("S", "safety", "Safety fund", "₹1,00,000 of ₹1,60,000", P.mark("fine", "First"),
                      C.bullet("safety", 1 / 1.6, label="Safety fund 62% saved"), "Gets ₹10,000 a month"),
                block("K", "dreams", "Kerala trip", "₹1,50,000 of ₹5,00,000", P.mark("careful", "7 months late"),
                      C.bullet("dreams", 0.30, label="Kerala trip 30% saved"), "Gets ₹15,000 a month; needs ₹20,000"),
                block("L", "spend", "New laptop", "₹25,000 of ₹2,00,000", P.mark("fine", "On time"),
                      C.bullet("spend", 0.125, label="Laptop 12% saved"), "Gets ₹5,000 a month")]
        body = (P.top("What am I saving for?")
                + P.answer("₹30,000", "goes to goals each month. They need <b>₹37,500</b>, so one is late.", why="")
                + f'<div class="list">{"".join(rows)}</div>'
                + P.foot(P.button("Add a goal", "plain")))
        return Screen(
            "goals", 15, "Goals", "What am I saving for?", "plan", body,
            arrive=(A("Thinking about the Kerala trip after a friend's photos", "Plan tab → Goals"),
                    A("Where spare money goes says goals wait 6 months", "that step → this screen")),
            before="v1: one card per goal with a percentage. v5: a jar per goal, then the same goals again as rows.",
            change="One row per goal. Each row carries its progress bar, what the goal gets each month and a word mark, and "
                   "because v5 showed every goal twice, once as a jar and again as a row, the duplicate is gone and each goal "
                   "now appears exactly once.",
            why="A shortfall has to land somewhere. This screen shows where, and the late goal says it in words: 7 months "
                "late. The safety fund is listed first because the order of operations fills it first (§36).",
            better=("Each goal appears once (v5: twice, as a jar and as a row)",
                    "The late goal is named with how late: 7 months"),
            chart="bullet", chart_why="Progress toward a target, per goal. A filled bar is the quickest read of \"how far\".")

    @staticmethod
    def goal_detail() -> Screen:
        """16 · Goal detail: when do I get there, drawn against the plan, and three ways to be on time."""
        proj = [1.5 + 3.5 * i / 25 for i in range(26)]
        plan = [min(5.0, 1.5 + 3.5 * i / 17.5) for i in range(26)]
        line = C.line([proj, plan], ["dreams", "spend"], "At ₹15,000 a month the trip is funded in Nov 2028; the plan of ₹20,000 a month gets there in Apr 2028",
                      legend=[("dreams", "line", "₹15,000 a month: Nov 2028"), ("spend", "line", "Plan, ₹20,000: Apr 2028")],
                      axis=["Oct 2026", "Nov 2028"], target=5.0, lo=1.0, hi=5.2)
        body = (P.top("When can I go to Kerala?", back=True)
                + P.answer("Nov 2028", "Your plan said April 2028. It needs ₹20,000 a month and gets ₹15,000.", chart=line, why="")
                + P.rows([P.row("1", "Put in ₹20,000 a month", "Laptop gets ₹5,000 less", kind="dreams", right_html=P.mark("fine", "On time")),
                          P.row("2", "A smaller trip", "₹4,25,000 instead", kind="dreams", right_html=P.mark("fine", "On time")),
                          P.row("3", "Go in Nov 2028", "Nothing else changes", kind="wait", right_html=P.mark("wait", "Later"))])
                + P.foot(P.button("Pick a way")))
        return Screen(
            "goal-detail", 16, "Goal detail", "When can I go to Kerala?", "plan", body,
            arrive=(A("Goals shows the trip is 7 months late", "Goals → Kerala trip"),
                    A("They ask the assistant whether they can still go in 2028", "assistant answer → this screen")),
            before="v1: a detail page with a percentage and the evidence in a separate list. v5: the date, and three ways to "
                   "be on time as rows.",
            change="The date is still the answer; under it, two lines from today show the plan and the real pace reaching "
                   "the target, so the 7-month gap is a distance on the axis. The three ways stay.",
            why="\"When?\" is a question about time, and the gap between two dates is easiest to see as two lines that "
                "reach the same target at different points. Each way says what it costs elsewhere; the user picks (P-07).",
            better=("The gap between plan and pace is drawn, not only stated",
                    "Each way to be on time names what it takes from somewhere else"),
            chart="line", chart_why="Change over time against a target: two lines, one target line, two labelled dates.")

    @staticmethod
    def emergency() -> Screen:
        """17 · Emergency fund: if pay stops, how long am I okay — months on a bar."""
        bar = (C.bullet("safety", 2.5 / 4, label="2.5 of 4 months covered") + C.axis(["0", "1", "2", "3", "4 months"]))
        body = (P.top("If pay stops, how long?", back=True)
                + P.answer("2½ months", "You have <b>₹1,00,000</b>. Four months would be ₹1,60,000.", chart=f'<div class="chart">{bar}</div>')
                + P.calm("₹10,000 a month fills it in 6 months. Your Kerala trip moves about 2 months later.", "clock")
                + P.foot(P.button("Plan ₹10,000 a month"), P.button("Not now", "plain")))
        return Screen(
            "emergency", 17, "Emergency fund", "If pay stops, how long?", "plan", body,
            arrive=(A("News of layoffs at a friend's company", "Plan tab → Safety fund"),
                    A("Good time to buy? says the safety fund is not full", "that row → this screen")),
            before="v1: an amount and a percentage of target. v5: a safety jar and an empty still-to-fill jar.",
            change="Months of cover lead. They are drawn on a bar marked from 0 to 4 months, so 2½ of 4 is a length you can "
                   "see, and what filling the rest costs (the Kerala trip moves about two months later) is said before the "
                   "button, not after.",
            why="\"Two and a half months\" is time a person can feel, the way a percentage of a target never is. So the "
                "bar is marked in months, not percent, and the picture speaks in the same unit as the answer above it.",
            better=("The bar's scale is the answer's unit (months), not a percentage",
                    "The trade-off (trip moves 2 months) is stated before the button, not after"),
            chart="bullet", chart_why="How far toward a target, in the answer's own unit.")

    @staticmethod
    def advisor() -> Screen:
        """18 · Purchase advisor: can I buy this? A verdict and four reasons."""
        body = (P.top("Can I buy headphones?", back=True)
                + P.answer("₹70,000", "is left after you pay <b>₹30,000</b>. That is less than your safety fund wants.", why="")
                + "<div>" + P.mark("careful", "You can, but it is a stretch") + "</div>"
                + P.rows([P.row("", "Bills and EMIs", "Still paid", right_html=P.mark("fine")),
                          P.row("", "Safety fund", "2½ months goes to 1.8", right_html=P.mark("careful")),
                          P.row("", "Kerala trip", "60 days later", right_html=P.mark("careful")),
                          P.row("", "Card bill", "No problem in 90 days", right_html=P.mark("fine"))])
                + P.foot(P.button("Wait till payday"), '<div class="pair">' + P.button("Wish list", "plain")
                         + P.button("Buy anyway", "plain") + "</div>"))
        return Screen(
            "advisor", 18, "Purchase advisor", "Can I buy headphones?", "plan", body,
            arrive=(A("In a shop, holding the headphones", "Today → Can I afford something? → amount"),
                    A("Asked the assistant \"can I buy ₹30,000 headphones?\"", "assistant → Show the checks")),
            before="v1: seven checks in a column and a score. v5: four rows with marks; the verdict sat inside the answer.",
            change="The verdict gets its own line under the figure. Then come the four checks, each with a word and a shape, "
                   "and Buy anyway is a real button rather than a buried link, because the choice belongs to the person "
                   "holding the phone (P-07).",
            why="In a shop, people read the verdict first. They read the reasons only when it is a no or a stretch. "
                "Separating the verdict from the figure lets it be read alone, in a second, with the headphones still in "
                "hand.",
            better=("Verdict is readable without the figure", "Checks: v1 7 → v6 4, each a word and a shape"),
            chart="", chart_why="Four reasons behind one verdict. Drawn as a chart, they would look like a score to beat.")

    @staticmethod
    def simulators() -> Screen:
        """19 · Simulators: prepay the loan or invest? Two bars on one axis."""
        pair = C.pair(("Prepay loan", "₹4,78,250", 478250 / 699412, "bills"), ("Invest", "₹6,99,412", 1.0, "safety"),
                      "Prepaying saves ₹4,78,250; investing grows to ₹6,99,412")
        body = (P.top("Prepay the loan, or invest?", back=True)
                + P.answer("₹2,21,162", "more if you <b>invest</b> ₹5,00,000 than if you prepay the home loan.", chart=pair)
                + P.calm("This assumes 12% growth a year, after tax. Below about 10%, prepaying wins.", "clock")
                + P.foot(P.button("Change the assumption", "plain")))
        return Screen(
            "simulators", 19, "Simulators", "Prepay the loan, or invest?", "plan", body,
            arrive=(A("A ₹5,00,000 bonus has just landed", "Plan → What if? → Prepay or invest"),),
            before="v1: two tables of inputs and outputs. v5: two rows with the amounts and the guess in a line.",
            change="The difference is the answer. Below it the two outcomes stand as two bars on one axis, with the amount on "
                   "each, and under them the one assumption that flips the result, 12% growth a year after tax, is named so "
                   "nobody mistakes the comparison for a forecast.",
            why="The gap between the bars is the answer, and it can be seen before a figure is read. A comparison that "
                "cannot be re-run with a different growth rate is only an opinion, so the assumption sits one tap from "
                "changing.",
            better=("The gap between the two options is visible as a height difference",
                    "The break-even assumption (about 10%) is on the screen"),
            chart="pair", chart_why="Prepaying and investing, in one unit on one axis: two bars.")

    @staticmethod
    def opportunity() -> Screen:
        """20 · Opportunity: is now a good time to buy? No price chart, on purpose."""
        body = (P.top("Good time to buy now?", back=True)
                + P.answer("Not yet", "The price looks good, <b>72 of 85</b>, but your safety fund is not full.")
                + P.rows([P.row("N", "Nifty BeES price", "13% below its high", kind="safety", right_html=P.mark("fine", "Good")),
                          P.row("S", "Your safety fund", "1.8 of 4 months", kind="safety", right_html=P.mark("stop", "Not full")),
                          P.row("C", "Money for 90 days", "No short days", kind="spend", right_html=P.mark("fine"))])
                + P.calm("In 44 similar times, 28 were higher 90 days later. That is history, not a promise.", "clock"))
        return Screen(
            "opportunity", 20, "Opportunity", "Good time to buy now?", "plan", body,
            arrive=(A("The market fell and the news is loud", "Plan → Good time to buy?"),
                    A("A once-a-week check-in alert, if they turned it on", "notification → this screen")),
            before="v1: a score with factor weights. v4: a price chart. v5: two words and three checks.",
            change="v5's answer stays and v4's price chart stays out. The failing check is the only red mark.",
            why="Of all 40 screens, this one looks most like a trading app, so it says \"not yet\" loudest. Why no price "
                "line? On a phone it invites timing the market, and the answer here hangs on the safety fund, which no price "
                "chart can show.",
            better=("The reason for \"not yet\" is the one red mark", "History is given as a count, 28 of 44, not a percentage"),
            chart="", chart_why="Left out on purpose: a price chart would invite the wrong decision (RESEARCH.md).")

    @staticmethod
    def vehicles() -> Screen:
        """21 · Vehicles: is my car okay? Dates, each with a word."""
        body = (P.top("Is my car okay?", back=True)
                + P.answer("1 thing is late", "The <b>PUC certificate</b> was due 29 July.")
                + P.rows([P.row("P", "PUC certificate", "Was due 29 Jul", kind="bills", right_html=P.mark("stop", "75 days late")),
                          P.row("S", "Service", "About 31 Oct · ₹5,200", kind="spend", right_html=P.mark("careful", "Soon")),
                          P.row("I", "Insurance", "14 Jan · about ₹18,000", kind="wait", right_html=P.mark("wait", "Later"))])
                + P.calm("Guessed from your own logs: 46,800 km, about 1,100 km a month.", "clock")
                + P.foot(P.button("Add a reading", "plain")))
        return Screen(
            "vehicles", 21, "Vehicles", "Is my car okay?", "plan", body,
            arrive=(A("Filling petrol, they remember the service", "Plan → Car"),
                    A("The weekly reminder: PUC is late", "notification → this screen")),
            before="v1: a vehicle card with dates in a table. v5: the same three rows, \"pollution paper\".",
            change="It says PUC certificate, the name on the paper. The answer counts what is late.",
            why="Indian drivers know the PUC by that name; a child's word for it would make an adult search the screen. "
                "\"75 days late\" with a red square cannot be missed, even in greyscale.",
            better=("Uses the name printed on the document", "The late item is the only red mark"),
            chart="", chart_why="Three dates. A list with words reads faster than a timeline of three points.")

    @staticmethod
    def assistant() -> Screen:
        """22 · Assistant: ask a question, get an answer with its working."""
        body = (P.top("Ask about your money", back=True)
                + '<div class="bubble me">Can I buy a ₹45,000 laptop?</div>'
                + '<div class="bubble app"><b>Not this month</b> without using your safety fund. In December, yes: after the '
                  'card bill and Diwali you will have ₹52,000 free.'
                  f'<br><a class="why" href="#why">How do we know? {P.icon("chev", 18)}</a></div>'
                + '<div class="yn"><button class="small-btn">Remind me 1 Dec</button><button class="small-btn">Wish list</button></div>'
                + P.sect("Or ask")
                + P.rows([P.row(P.icon("ask"), "How much did I spend on food?", right_html=P.icon("chev")),
                          P.row(P.icon("ask"), "When is my next EMI?", right_html=P.icon("chev"))])
                + '<div class="foot"><div class="field">Type a question<span class="send">' + P.icon("send", 20) + "</span></div></div>")
        return Screen(
            "ask", 22, "Assistant", "Ask about your money", "today", body,
            arrive=(A("A question that does not fit a screen: \"can I afford a laptop?\"", "Today → Ask"),
                    A("Long-press ＋", "Quick actions → Ask a question")),
            before="v1: a chat with the answer and a separate evidence list. v5: the chat, titled as a question.",
            change="Opened from Today and from Quick actions, not from a tab. Each answer carries How do we know? and two "
                   "next steps.",
            why="The assistant answers questions the screens do not; a tab of its own would make it the front door. Every "
                "number in an answer came from an engine and passed the guardrail (AI-ARC-004, P-03).",
            better=("Every answer links to its working", "Two next steps follow every answer"),
            chart="", chart_why="Conversation. Charts live on the screens an answer links to.")

    @staticmethod
    def settings() -> Screen:
        """23 · Settings → Me: what can I change, in three groups."""
        body = (P.top("Me")
                + P.rows([P.row(P.icon("lock"), "Lock with fingerprint", "", right_html=P.switch(True)),
                          P.row(P.icon("eye"), "Hide amounts", "", right_html=P.switch(False)),
                          P.row(P.icon("ask"), "Language", "English", right_html=P.icon("chev"))])
                + P.rows([P.row(P.icon("phone"), "What the app can use", "1 of 4 is on", right_html=P.icon("chev")),
                          P.row(P.icon("tag"), "Kinds of spending", "28 kinds", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Backup", "Last made 2 Oct", right_html=P.icon("chev")),
                          P.row(P.icon("ask"), "Help", "How the app works", right_html=P.icon("chev"))])
                + P.rows([P.row('<span class="stopink">' + P.icon("bin") + "</span>", "Delete everything", "You cannot undo it",
                                right_html=P.icon("chev"))])
                + P.calm("Nothing has left this phone.", "phone"))
        return Screen(
            "me", 23, "Settings", "Me", "me", body,
            arrive=(A("Handing the phone to someone and wanting amounts hidden", "Me tab → Hide amounts"),
                    A("Looking for help or the backup", "Me tab")),
            before="v1: a long settings list with every option at one weight. v5: three groups titled \"What can I change?\".",
            change="The tab's title is its name, Me. Kinds of spending and Help moved here (Help left the bar, as in YNAB). "
                   "The one destructive row sits alone at the bottom.",
            why="A tab is a place, and places have names, not questions. Each state is shown without opening a row.",
            better=("Help and Kinds of spending are found where people look (USER_FLOW finding 3)",
                    "Every switch shows its state on the list"),
            chart="", chart_why="Settings. Nothing to compare.")

    @staticmethod
    def consents() -> Screen:
        """24 · Consents: what the app can use, each with what turning it off does."""
        body = (P.top("What can the app use?", back=True)
                + P.answer("1 of 4", "is on. Each one starts off, and you can turn it off at any time.", why="")
                + P.rows([P.row("", "Read bank texts", "On since 14 Sep. Turning it off deletes what was read.", right_html=P.switch(True)),
                          P.row("", "Fetch prices", "You turned this off on 3 Oct.", right_html=P.switch(False)),
                          P.row("", "Cloud helper", "Does not exist yet, so nothing is sent.", right_html=P.mark("wait", "None")),
                          P.row("", "Crash reports", "Never. There is no server.", right_html=P.mark("fine", "Never"))])
                + P.foot(P.button("Save a copy of my data", "plain")))
        return Screen(
            "consents", 24, "Consents", "What can the app use?", "me", body,
            arrive=(A("A news story about apps reading SMS", "Me → What the app can use"),
                    A("Before turning on bank texts for the first time", "Add → Check bank texts → permission")),
            before="v1: a switch list without dates. v5: each switch with what happens if it is turned off.",
            change="v5's rows stay, with the grant and revoke dates. The rows for things never collected answer the question "
                   "before it is asked.",
            why="A record, not a switchboard: the dates stay after a switch goes off (P-01, DPDP).",
            better=("Grant and revoke dates are on the list", "Never-collected data is listed, not left out"),
            chart="", chart_why="Four switches.")

    @staticmethod
    def erase() -> Screen:
        """25 · Erase everything: what goes, what stays, and a typed word to confirm."""
        body = (P.top("Delete everything?", back=True)
                + P.answer("1,284", "money records go forever, with <b>4 accounts</b>, 2 goals and 38 receipts.", why="")
                + "<div>" + P.mark("stop", "You cannot undo this") + "</div>"
                + P.calm("A backup you saved yourself is not deleted. Delete it too if you want it gone.", "phone")
                + '<p class="label">To confirm, type DELETE</p><div class="field" aria-label="Type DELETE"></div>'
                + P.foot(P.button("Delete everything", "danger"), P.button("Keep my data", "plain")))
        return Screen(
            "erase", 25, "Erase everything", "Delete everything?", "me", body,
            arrive=(A("Selling the phone", "Me → Delete everything"),),
            before="v1: a warning paragraph and a button, with the floating + over it (USER_FLOW finding 5). v5: the count, "
                   "one red mark and a typed word.",
            change="v5's screen, with no floating + over it and no tab bar, so nothing else can be tapped by mistake.",
            why="\"Everything\" is not a scope; a count is. The only red fill in the app is the one button that destroys "
                "something.",
            better=("No other button on the screen but Delete and Keep", "What is not deleted (your own backup) is said"),
            chart="", chart_why="Before deleting, the count is all that matters.")

    @staticmethod
    def why() -> Screen:
        """v6-only · How do we know? — the working behind one answer (P-02, AI-ARC-003)."""
        body = (P.top("How do we know?", back=True)
                + P.answer("₹9,800", "is where <b>Eating out</b> ends October at this speed.", why="")
                + P.rows([P.row("1", "You spent", "In 13 days", "₹4,140", kind="dreams"),
                          P.row("2", "At this speed", "For all 31 days", "₹9,800", kind="dreams"),
                          P.row("3", "Your plan", "For October", "₹9,000", kind="spend"),
                          P.row("=", "Too fast by", "", "₹800", kind="bills")])
                + P.calm("Worked out by the budget engine AI-BUD 1.4, rule RULE-BUD-PACE v1.2, on 13 Oct at 09:12.", "clock"))
        return Screen(
            "why", 0, "How do we know? (v5 and v6)", "How do we know?", None, body,
            arrive=(A("Doubting a number on any screen", "How do we know? link under the answer"),),
            before="v5 added this sheet; v1 had a separate evidence screen that, per the design language, nobody reached.",
            change="Unchanged from v5 apart from tokens: the steps, each with its figure, then the engine, the rule and the time.",
            why="Every answer has this link. It is where the technical words and the engine's name live, so the screens in "
                "front of it can stay plain (P-02).",
            better=("The same shape behind every answer", "Engine and rule versions are named (AI-ARC-006)"),
            chart="", chart_why="The working is arithmetic; it is shown as the sum, line by line.")

    @classmethod
    def today_dark(cls) -> Screen:
        """Today in dark: the same screen and tokens, checked for contrast."""
        from v6_screens_a import ScreensA
        t = ScreensA.today()
        return Screen("today-dark", 0, "Dashboard (dark)", t.title, "today", t.body,
                      arrive=(A("Late at night with the phone set to dark", "same entries as Today"),),
                      before="v5: dark pairs for the jar hues.", change="Dark pairs for the four chart colours, validated against the dark surface.",
                      why="Dark mode is chosen step by step from the same ramps, not flipped automatically (dataviz).",
                      better=("All four chart colours pass the validator on the dark surface (palette-check.txt)",),
                      chart="line", chart_why="As Today.", theme="dark")

    @classmethod
    def all(cls) -> list[Screen]:
        """Screens 14–25, then the v6-only screens (output: list[Screen])."""
        return [cls.budgets(), cls.goals(), cls.goal_detail(), cls.emergency(), cls.advisor(), cls.simulators(),
                cls.opportunity(), cls.vehicles(), cls.assistant(), cls.settings(), cls.consents(), cls.erase(),
                cls.why(), cls.today_dark()]
