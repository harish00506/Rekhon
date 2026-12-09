"""v6 answers to the 13 screens v3 and v4 added beyond the 25 the app ships.

Why:  v5 answered these too, so v6 does: no page in any earlier version is left without a v6 version.
What: `ScreensC.all()` returns 13 `Screen`s with `shipped=0` and `origin` naming the v3/v4 render.
Result: every figure is v3/v4/v5 fixture data. The coming-up chart uses only the five dated amounts the
        fixtures give; the lowest point stays the fixture's ₹1,800, with no date (v3 dated it before today).
Changelog: 2026-10-31 — Created.
"""
from v6_charts import Charts as C
from v6_parts import Parts as P
from v6_screen import Arrival as A
from v6_screen import Screen

V3, V4 = "../redesign-v3/shots/{}.png", "../redesign-v4/shots/{}.png"


class ScreensC:
    """Builders for the 13 screens v3 and v4 introduced.

    Why: one method per screen keeps each readable on its own.
    What: static methods returning `Screen`.
    Result: `all()` is the ordered list the build uses.
    Changelog: 2026-10-31 — Created.
    Input: none.
    Output: list[Screen] from `all()`.
    """

    @staticmethod
    def card() -> Screen:
        """v4 *account* · one card: the bill, what paying less costs, and how much of the limit is used."""
        meter = C.meter("bills", 0.31, "31% of the card limit used") + C.axis(["31% of your limit used", ""])
        body = (P.top("Your ICICI card bill", back=True)
                + P.came("From your 9pm card alert")
                + P.answer("₹18,420", "is due <b>Friday 17 Oct</b>. Pay all of it and it costs nothing extra.",
                           chart=f'<div class="chart">{meter}</div>', why="")
                + P.rows([P.row("", "Pay only ₹920", "Costs ₹497 extra this month", right_html=P.mark("careful", "Costly")),
                          P.row(P.icon("tag"), "34 payments this cycle", "Latest: Third Wave Coffee, ₹320", right_html=P.icon("chev"))])
                + P.calm("The app cannot pay. Pay in your bank app and the bill updates here.", "phone")
                + P.foot(P.button("Remind me Thursday")))
        return Screen(
            "card", 0, "One card (v4)", "Your ICICI card bill", "money", body,
            arrive=(A("Friday 9pm: \"ICICI card ₹18,420 due Friday\" alert", "notification → this screen (v1: the dashboard)"),
                    A("Today shows the card bill as Soon", "Today row → this screen"),
                    A("Checking the card from accounts", "Money → ICICI card")),
            before="v4: a broker-style account page with a Pay in full button the app cannot carry out (P-07). v5: the bill, "
                   "the cost of paying less, and a reminder button.",
            change="v5's screen, opened directly by the card alert with an arrival line, and a meter for how much of the "
                   "limit is used.",
            why="This is the screen USER_FLOW finding 1 is about: the alert names this bill and should open it. ₹497 is the "
                "number that decides what to do, so it is the first row.",
            better=("The card alert opens the card (v1: the dashboard)",
                    "Paying the minimum is priced in rupees: ₹497",
                    "No button promises a payment the app cannot make (P-07)"),
            chart="meter", chart_why="How much of a limit is used: one meter, labelled in words.",
            origin=V4.format("account"))

    @staticmethod
    def alerts() -> Screen:
        """v4 *alerts* · what did the app tell me? Opened from the bell on Today."""
        body = (P.top("What did the app tell me?", back=True)
                + P.answer("3", "things today. Each one can be turned off.", why="")
                + P.sect("Today")
                + P.rows([P.row("I", "Card bill due Friday", "₹18,420", kind="bills", right_html=P.mark("careful", "Soon")),
                          P.row("E", "Eating out is going too fast", "Ends at ₹9,800", kind="dreams", right_html=P.mark("careful")),
                          P.row("2", "Bank texts to check", "Say yes or no", kind="wait", right_html=P.mark("wait"))])
                + P.sect("Earlier")
                + P.rows([P.row("P", "PUC certificate is late", "Repeats weekly until done", kind="bills", right_html=P.mark("stop", "Late")),
                          P.row("S", "Salary came in", "12 Oct", '<span class="in">+₹95,000</span>', kind="safety")]))
        return Screen(
            "alerts", 0, "Alerts (v4)", "What did the app tell me?", "today", body,
            arrive=(A("They swiped a notification away and want it back", "Today → bell in the title row"),),
            before="v4: a feed with an \"80%\" alert on a budget that was at 46%. v5: the list, with words matching the "
                   "budget screen.",
            change="Reached from the bell on Today. Each row opens the screen it is about, the same place its notification "
                   "opens.",
            why="An alert you missed is otherwise gone. One rule for every alert, here and as a notification, means the "
                "same tap always lands in the same place.",
            better=("Every alert has one destination, whether tapped here or as a notification",
                    "Wording matches the screen it opens"),
            chart="", chart_why="Messages, newest first.", origin=V4.format("alerts"))

    @staticmethod
    def analysis() -> Screen:
        """v4 *analysis* · what did I spend most on? Ranked bars against your usual month."""
        bars = C.ranked([("Food shopping", "₹12,840", 1.0, "18 payments"),
                         ("Eating out", "₹8,600", 8600 / 12840, "More than your usual month"),
                         ("Petrol", "₹5,400", 5400 / 12840, "")],
                        "Food shopping ₹12,840, eating out ₹8,600, petrol ₹5,400")
        body = (P.top("What did I spend most on?", back=True)
                + P.answer("₹61,427", "in October, <b>₹5,573 less</b> than your usual month of ₹67,000.", why="")
                + f'<div class="card">{bars}</div>'
                + P.calm("Compared with your own usual month, not with anyone else.", "clock"))
        return Screen(
            "analysis", 0, "Spending analysis (v4)", "What did I spend most on?", "money", body,
            arrive=(A("End of the month, wondering where it went", "Money → Where did money go? → What did I spend most on?"),),
            before="v4: a donut of categories and a month-on-month table. v5: the top three as bars.",
            change="The top three as ranked bars with the amount at the end, one hue, compared with the user's own usual "
                   "month.",
            why="Ranking is this screen's job. Jupiter moved its insights to a donut and users liked the look (RESEARCH.md), "
                "but bars rank more precisely, and YNAB and Revolut both list categories largest first. One hue: the bars differ "
                "by size, not by kind.",
            better=("Ranking is read from bar length, not from comparing slice angles",
                    "One comparison only: your own usual month"),
            chart="bars", chart_why="Ranking. Bars, largest first, one hue.", origin=V4.format("analysis"))

    @staticmethod
    def help() -> Screen:
        """v4 *help* · how does this app work? Four promises, each checkable."""
        body = (P.top("How does this app work?", back=True)
                + P.answer("4 promises", "The app keeps these, and you can check each one.", why="")
                + P.rows([P.row("1", "Every number shows its working", "Tap How do we know?", kind="spend"),
                          P.row("2", "The assistant never makes up a number", "Numbers come from sums", kind="spend"),
                          P.row("3", "The app never moves your money", "It has no way to pay", kind="spend"),
                          P.row("4", "It works with no internet", "Everything is on this phone", kind="spend")])
                + P.rows([P.row(P.icon("ask"), "14 common questions", "", right_html=P.icon("chev"))]))
        return Screen(
            "help", 0, "Help (v4)", "How does this app work?", "me", body,
            arrive=(A("Unsure whether the app can move money", "Me → Help"),),
            before="v4: Help as a tab. v5: the four promises, under Me.",
            change="Under Me, not in the bar. The four promises come before the questions.",
            why="Help is used rarely. It should not take one of five slots, so it moves under Me, the way YNAB took Help out of "
                "its bar and kept it one tap away (RESEARCH.md).",
            better=("Help does not take a tab", "Each promise says how to check it"),
            chart="", chart_why="Promises are sentences, not quantities.", origin=V4.format("help"))

    @staticmethod
    def growth() -> Screen:
        """v4 *performance* · how did my investments grow? One line, today labelled."""
        pts = [101.6, 112, 106.1, 95, 98.7, 85.3, 89, 77.2, 67.5, 72.7, 59.4, 6]
        series = [120 - p for p in pts]        # v4's own series, flipped from screen y to value
        line = C.line([series], ["safety"], "Investments rose over the year to ₹9,41,160 today",
                      axis=["Oct 2025", "Apr", "Today ₹9,41,160"], lo=0, hi=116)
        body = (P.top("How did my investments grow?", back=True)
                + P.answer("+₹53,160", "more than the ₹8,88,000 you put in. Most of it came this month.", chart=line)
                + P.chips(["6 months", "1 year", "All"], on=1)
                + P.calm("Prices are 2 days old. They are fetched only if you allow it.", "clock"))
        return Screen(
            "growth", 0, "Portfolio performance (v4)", "How did my investments grow?", "money", body,
            arrive=(A("Accounts shows +₹41,250 in 30 days", "that line → this screen"),
                    A("Holdings → See it over time", "Holdings → this screen")),
            before="v4: a line with three axes of returns. v5: one line, today's value only.",
            change="v5's single line, with the y-scale left off, today labelled, and the range as three chips.",
            why="Change over time is the one shape a line shows best. Only today's value is labelled; the rest of the "
                "values stay in the working, so the line stays a shape rather than a table.",
            better=("One series, one label, no legend box (a single series needs none)",
                    "Range chips are 48px tall"),
            chart="line", chart_why="Change over time: one line, today marked.", origin=V4.format("performance"))

    @staticmethod
    def quick() -> Screen:
        """v4 *quickactions* · what do you want to do? (long-press the centre ＋)"""
        body = (P.top("What do you want to do?")
                + P.rows([P.row(P.icon("plus"), "Add what I spent", "", right_html=P.icon("chev")),
                          P.row(P.icon("camera"), "Scan a bill", "", right_html=P.icon("chev")),
                          P.row(P.icon("phone"), "Check bank texts", "2 are waiting", right_html=P.icon("chev")),
                          P.row(P.icon("ask"), "Can I afford something?", "", right_html=P.icon("chev")),
                          P.row(P.icon("plan"), "Start a new goal", "", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Add a car reading", "", right_html=P.icon("chev")),
                          P.row(P.icon("ask"), "Ask a question", "", right_html=P.icon("chev"))])
                + P.calm("Nothing here moves money. Hold the ＋ on any tab to get here.", "me"))
        return Screen(
            "quick", 0, "Quick actions (v4)", "What do you want to do?", "add", body,
            arrive=(A("Wants to log something other than a cash payment", "long-press the centre ＋"),),
            before="v4: a grid of icons in a sheet. v5: six rows, each a picture and a verb.",
            change="Seven rows behind a long press on the centre ＋, the same slot people already reach for.",
            why="Capture lives in the centre slot (RESEARCH.md: PhonePe, YNAB). Tapping it keeps the fast path at one tap; "
                "pressing and holding it opens everything else.",
            better=("Every capture path starts from the same slot", "Bank texts show their count here"),
            chart="", chart_why="Nothing to compare in a menu of seven actions.", origin=V4.format("quickactions"))

    @staticmethod
    def reports() -> Screen:
        """v4 *reports* · where did this year's money go? One split bar, then the files."""
        seg = C.segments([("Needs", 0.58, "spend"), ("Wants", 0.22, "dreams"), ("Grows", 0.20, "safety")],
                         "Since April: needs 58%, wants 22%, grows 20%")
        body = (P.top("Where did this year's money go?", back=True)
                + P.answer("₹4,21,980", "spent since April, out of <b>₹6,65,000</b> that came in.", chart=seg, why="")
                + P.rows([P.row(P.icon("tag"), "This month, day by day", "A page you can print", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Tax notes", "A draft, not for filing", right_html=P.mark("careful", "Draft"))])
                + P.calm("A file you save is yours to keep. Nothing is sent.", "phone")
                + P.foot(P.button("Save everything as a file", "plain")))
        return Screen(
            "reports", 0, "Reports (v4)", "Where did this year's money go?", "money", body,
            arrive=(A("March: gathering papers for tax", "Money → Reports"),),
            before="v4: a Reports tab of documents. v5: three jars for needs, wants and grows.",
            change="Under Money. One bar splits the year into needs, wants and grows; the files follow.",
            why="Needs, wants and grows add up to the year. That is a part of a whole, so it is one bar. Reports are opened a "
                "few times a year, usually around tax time in March, which is not often enough to earn a tab.",
            better=("Three shares visibly add up to the whole", "Tax notes say Draft in a word and a shape"),
            chart="segments", chart_why="Part of a whole: one bar.", origin=V4.format("reports"))

    @staticmethod
    def search() -> Screen:
        """v4 *search* · find anything — count and total first."""
        body = (P.top("Search", back=True)
                + '<div class="field typed">swiggy</div>'
                + P.answer("14", "Swiggy payments this year, <b>₹8,420</b> in all.", why="")
                + P.rows([P.row("S", "Swiggy", "12 Oct · card", "−₹1,250", kind="spend"),
                          P.row("S", "Swiggy", "5 Oct · card", "−₹640", kind="spend"),
                          P.row("E", "Eating out", "Swiggy is filed here", kind="dreams", right_html=P.icon("chev"))])
                + P.foot(P.button("See all 14", "plain")))
        return Screen(
            "search", 0, "Search (v4)", "Search", "money", body,
            arrive=(A("\"How much did I spend on Swiggy this year?\"", "Money → search icon"),),
            before="v4: a search tab over everything. v5: one box, under Today.",
            change="Opened from the title row of Money. The count and the total come before the list.",
            why="People search by a name they know, and the question behind it is usually \"how much?\", so the total "
                "is the answer.",
            better=("Total and count before any row", "The kind it is filed under is one tap away"),
            chart="", chart_why="Search results.", origin=V4.format("search"))

    @staticmethod
    def pinned() -> Screen:
        """v4 *watchlist* · what shows on Today?"""
        body = (P.top("What shows on Today?", back=True)
                + P.rows([P.row("I", "Card bill", "Due Friday", kind="bills", right_html=P.switch(True)),
                          P.row("E", "Eating out", "₹4,140 of ₹9,000", kind="dreams", right_html=P.switch(True)),
                          P.row("S", "Safety fund", "2½ of 4 months", kind="safety", right_html=P.switch(True)),
                          P.row("K", "Kerala trip", "7 months late", kind="dreams", right_html=P.switch(False)),
                          P.row("H", "Home loan EMI", "Paid on the 5th", kind="bills", right_html=P.switch(False)),
                          P.row("C", "Car service", "About 31 Oct", kind="wait", right_html=P.switch(False))])
                + P.calm("This changes what you see. The app still checks everything.", "me"))
        return Screen(
            "pinned", 0, "Watchlist (v4)", "What shows on Today?", "me", body,
            arrive=(A("Today feels crowded, or is missing the goal they care about", "Me → What shows on Today"),),
            before="v4: a watchlist with drag handles. v5: a switch per item, under Today.",
            change="Under Me with the other preferences. A switch beside each item; on means it shows on Today.",
            why="This is the one place the user decides what matters. A switch works one-handed; dragging does not.",
            better=("One-handed: switches instead of drag handles", "What is hidden is still checked, and the screen says so"),
            chart="", chart_why="Switches.", origin=V4.format("watchlist"))

    @staticmethod
    def ahead() -> Screen:
        """v3 *ahead* · what is coming up? Money in and out, by date."""
        flow = C.flow([("17 Oct", -18420 / 95000), ("5 Nov", -39043 / 95000), ("8 Nov", -12000 / 95000),
                       ("12 Nov", 1.0), ("14 Jan", -18000 / 95000)],
                      "Out: card bill 17 Oct, EMI 5 Nov, Diwali 8 Nov; in: salary 12 Nov; out: insurance 14 Jan",
                      tips={1: "−₹39,043", 3: "+₹95,000"})
        key = C.legend([("fine", "box", "Money in"), ("muted", "box", "Money out")])
        body = (P.top("What is coming up?", back=True)
                + P.answer("₹1,800", "is the least you will have free in the next 90 days.", chart=flow + key)
                + P.rows([P.row("I", "Card bill", "Fri 17 Oct · sure", "−₹18,420", kind="bills"),
                          P.row("H", "Home loan EMI", "5 Nov · sure", "−₹39,043", kind="bills"),
                          P.row("D", "Diwali", "8 Nov · a guess", "−₹12,000", kind="dreams"),
                          P.row("S", "Salary", "12 Nov · sure", '<span class="in">+₹95,000</span>', kind="safety")]))
        return Screen(
            "ahead", 0, "The next 90 days (v3)", "What is coming up?", "today", body,
            arrive=(A("Diwali is three weeks away and they are counting", "Today → What is coming up?"),
                    A("Can I afford something? says money gets tight", "that line → this screen")),
            before="v3: a forecast list whose lowest day was dated before today. v5: the low point and five rows.",
            change="Bars above and below a line show each date's money in and out, so the squeeze before payday is a "
                   "shape. The rows say which dates are sure and which are guesses.",
            why="This is a question about timing. When does money go out, and when does it come back? Put the five dates on one "
                "line, with money in above it and money out below, and the squeeze shows itself: three bills bunch up before "
                "the 12 November salary.",
            better=("The squeeze before payday is visible without reading the dates",
                    "Each date says whether it is sure or a guess"),
            chart="flow", chart_why="Money in and out by date: bars above and below a zero line, in green and ink.",
            origin=V3.format("ahead"))

    @staticmethod
    def quiet() -> Screen:
        """v3 *empty* · Today when nothing needs you."""
        body = (P.top("Does anything need me?")
                + P.answer("Nothing", "needs you today. We checked <b>4 things</b> at 09:12.", why="")
                + P.rows([P.row("", "Budgets", "Checked 09:12", right_html=P.mark("fine")),
                          P.row("", "Bills and dates", "Card bill Friday", right_html=P.mark("fine")),
                          P.row("", "Bank texts", "Nothing new", right_html=P.mark("fine")),
                          P.row("", "Next 90 days", "No short days", right_html=P.mark("fine"))])
                + P.calm("A quiet screen is the point. The app is not trying to keep you here."))
        return Screen(
            "quiet", 0, "Nothing to decide (v3)", "Does anything need me?", "today", body,
            arrive=(A("A calm Tuesday; they open the app out of habit", "launcher → Today, quiet state"),),
            before="v3: an empty queue. v5: \"Nothing\" in large type and what was checked.",
            change="v5's screen, with budgets named as budgets.",
            why="An empty screen worries people unless it says why it is empty. Four Fine marks say the app looked.",
            better=("Says what was checked, and when", "No invented activity to fill the space"),
            chart="", chart_why="Nothing to show is the answer.", origin=V3.format("empty"))

    @staticmethod
    def decided() -> Screen:
        """v3 *settled* · what did I decide?"""
        body = (P.top("What did I decide?", back=True)
                + P.answer("6 of 11", "times this month you followed a suggestion.", why="")
                + P.rows([P.row("I", "Card bill", "Suggested: pay it all. You did, and saved ₹497.", kind="bills", right_html=P.mark("fine", "Done")),
                          P.row("H", "Headphones", "Suggested: a stretch. You bought them.", kind="dreams", right_html=P.mark("wait", "Your call"))])
                + P.calm("This record lets you judge the app's advice. Disagreeing is fine.")
                + P.foot(P.button("See all 11", "plain")))
        return Screen(
            "decided", 0, "Settled (v3)", "What did I decide?", "me", body,
            arrive=(A("Wondering whether the app's suggestions are any good", "Me → What I decided"),),
            before="v3: a settled list. v5: each suggestion beside what was done.",
            change="v5's screen, under Me.",
            why="It keeps score of the app, not of the user: \"Your call\" is grey, never red (P-07).",
            better=("Neither choice is marked wrong",),
            chart="", chart_why="Only two records so far.", origin=V3.format("settled"))

    @staticmethod
    def later() -> Screen:
        """v3 *snooze* · remind me later."""
        radio = lambda on: ('<svg width="28" height="28" viewBox="0 0 28 28" aria-hidden="true"><circle cx="14" cy="14" r="11" '
                            'fill="none" stroke="currentColor" stroke-width="2"/>'
                            + ('<circle cx="14" cy="14" r="6" fill="currentColor"/>' if on else "") + "</svg>")
        opt = lambda t, s, on=False: P.row("", t, s, right_html=f'<span class="radio" role="radio" aria-checked="{str(on).lower()}">{radio(on)}</span>')
        body = (P.top("When should we remind you?", back=True)
                + P.answer("₹18,420", "card bill, due <b>Friday</b>. Paying only ₹920 costs ₹497 extra.", why="")
                + P.rows([opt("Tomorrow morning", ""), opt("Thursday", "The day before it is due", True),
                          opt("After payday", "After it is due")])
                + "<div>" + P.mark("careful", "After payday is too late") + "</div>"
                + P.foot(P.button("Remind me Thursday")))
        return Screen(
            "later", 0, "Snooze (v3)", "When should we remind you?", "today", body,
            arrive=(A("The card alert came at a bad moment", "notification → Remind me later"),),
            before="v3: a snooze sheet with times. v5: three times and a warning on the late one.",
            change="v5's screen, opened from the alert's own Remind me later action.",
            why="A reminder is only useful before the due date. The late option stays, because the user decides, but it "
                "carries a warning.",
            better=("Opened from the alert itself", "The cost of the late option is in rupees"),
            chart="", chart_why="Three choices.", origin=V3.format("snooze"))

    @classmethod
    def all(cls) -> list[Screen]:
        """The 13 screens, v4's first then v3's (output: list[Screen])."""
        return [cls.card(), cls.alerts(), cls.analysis(), cls.help(), cls.growth(), cls.quick(), cls.reports(),
                cls.search(), cls.pinned(), cls.ahead(), cls.quiet(), cls.decided(), cls.later()]
