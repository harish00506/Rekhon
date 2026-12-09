"""v5 answers to the screens v3 and v4 added beyond the 25 the app ships.

Why:  v3 added a forecast, a quiet first-run state, a decision record and a snooze sheet; v4 added nine
      screens broker apps taught users to expect. v5 claims to redesign every page, so each gets a
      v5 version held to the same child-test rules.
What: `ScreensC.all()` returns 13 `Screen`s with `shipped=0` and `origin` naming the v3/v4 render.
      (v3's *capture* is the same job as v5's Add screen and is answered there.)
Result: every figure is v3/v4 fixture data. Where those fixtures contradict the rest of the app
      (a "passed 80%" alert on a 46% budget, a tightest day before today, a raised budget the budget
      screen does not show, a rent figure below the loan payment), v5 leaves the conflicting figure out.
Changelog: 2026-10-31 — Created.
"""
from v5_parts import Parts as P
from v5_screen import Screen

V3, V4 = "../redesign-v3/shots/{}.png", "../redesign-v4/shots/{}.png"
FOOT = '<div class="foot">{}</div>'
SW = lambda on: f'<span class="sw{" on" if on else ""}" role="switch" aria-checked="{str(on).lower()}"></span>'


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
    def _bar(kind: str, share: float) -> str:
        """A one-figure bar, its length the true share of the largest (input: jar kind, 0–1; output: html)."""
        return f'<div class="level k-{kind}" aria-hidden="true"><i style="width:{share*100:.0f}%"></i></div>'

    @staticmethod
    def card() -> Screen:
        """v4 *account* · one card: what do I owe, and what paying less costs."""
        body = (P.top("How much is my card bill?", back=True)
                + P.answer("₹18,420", "is due <b>Friday 17 Oct</b>. Pay all of it and it costs nothing extra.")
                + P.rows([P.row("", "Pay only ₹920", "Costs ₹497 extra this month", right_html=P.mark("careful", "Costly")),
                          P.row("", "Card used", "31% of your limit", right_html=P.mark("fine"))])
                + P.rows([P.row(P.icon("jar"), "34 things bought this cycle", "Latest: Third Wave Coffee, ₹320",
                                right_html=P.icon("chev"))])
                + P.calm("The app cannot pay. Pay in your bank app — we will see it.", "phone")
                + FOOT.format(P.button("Remind me Thursday")))
        return Screen("card", 0, "One card (v4)", "How much is my card bill?", "jars", body,
                      "the bill is the answer, and paying less is priced in rupees",
                      "₹497 is the number that decides this, so it sits on the first row. v4's 'Pay in full' "
                      "button promised a payment the app cannot make (P-07); v5 offers a reminder instead.",
                      origin=V4.format("account"))

    @staticmethod
    def alerts() -> Screen:
        """v4 *alerts* · what did the app tell me?"""
        body = (P.top("What did the app tell me?", back=True)
                + P.answer("3", "things today. You can turn any of them off.", why="")
                + '<p class="sect">Today</p>'
                + P.rows([P.row("I", "Card bill is due Friday", "₹18,420", kind="bills", right_html=P.mark("careful", "Soon")),
                          P.row("E", "Eating out is going too fast", "Ends at ₹9,800", kind="dreams", right_html=P.mark("careful")),
                          P.row("2", "Bank texts are waiting", "Say yes or no", kind="wait", right_html=P.mark("wait"))])
                + '<p class="sect">Earlier</p>'
                + P.rows([P.row("P", "Pollution paper is late", "Told every week until done", kind="bills", right_html=P.mark("stop", "Late")),
                          P.row("S", "Salary came in", "12 Oct", '<span class="in">+₹95,000</span>', kind="safety")]))
        return Screen("alerts", 0, "Alerts (v4)", "What did the app tell me?", "today", body,
                      "every interruption in one list, each with its mark, and a way to turn it off",
                      "An alert you missed is otherwise gone. v4's '80%' alert sat on a budget at 46%, so v5 says "
                      "what the budget screen says: going too fast.",
                      origin=V4.format("alerts"))

    @classmethod
    def analysis(cls) -> Screen:
        """v4 *analysis* · what did I spend most on?"""
        def bar_row(letter, name, amt, share, kind, sub):
            return ('<div class="row" style="display:block"><div style="display:flex;gap:12px;align-items:center">'
                    f'<div class="who k-{kind}">{letter}</div><div class="what"><div class="t">{name}</div>'
                    f'<div class="s">{sub}</div></div><div class="num">{amt}</div></div>{cls._bar("spend", share)}</div>')   # one hue per chart
        body = (P.top("What did I spend most on?", back=True)
                + P.answer("₹61,427", "in October. That is <b>₹5,573 less</b> than your usual month of ₹67,000.")
                + P.rows([bar_row("F", "Food shopping", "₹12,840", 1.0, "spend", "18 times"),
                          bar_row("E", "Eating out", "₹8,600", 8600 / 12840, "dreams", "More than usual"),
                          bar_row("P", "Petrol", "₹5,400", 5400 / 12840, "bills", "Helps guess car costs")])
                + P.calm("Compared with your own usual month, not with anyone else.", "clock"))
        return Screen("analysis", 0, "Spending analysis (v4)", "What did I spend most on?", "today", body,
                      "one total against your own usual month, then the top three as bars",
                      "A child can compare bar lengths before they can read a percentage. Comparing with the "
                      "user's own usual month keeps the app from judging how anyone lives.",
                      origin=V4.format("analysis"))

    @staticmethod
    def help() -> Screen:
        """v4 *help* · how does this app work?"""
        body = (P.top("How does this app work?", back=True)
                + P.answer("4 promises", "The app keeps these, and each one can be checked.", why="")
                + P.rows([P.row("1", "Every number shows its working", "Tap How do we know?", kind="spend"),
                          P.row("2", "The helper never makes up a number", "Numbers come from sums", kind="spend"),
                          P.row("3", "The app never moves your money", "It has no way to pay", kind="spend"),
                          P.row("4", "It works with no internet", "Everything is on this phone", kind="spend")])
                + P.rows([P.row(P.icon("ask"), "14 questions people ask", "", right_html=P.icon("chev"))]))
        return Screen("help", 0, "Help (v4)", "How does this app work?", "me", body,
                      "the four promises, each with how to check it, before the questions",
                      "These are P-02, P-03, P-07 and P-04 in words a child knows. Help lives on the phone, so it "
                      "works in airplane mode like everything else.",
                      origin=V4.format("help"))

    @staticmethod
    def growth() -> Screen:
        """v4 *performance* · how did my savings grow over time?"""
        # the line's shape is v4's own series (performance.html), rescaled; only today's value is labelled
        pts = [(6, 101.6), (35.1, 112), (64.2, 106.1), (93.3, 95), (122.4, 98.7), (151.5, 85.3), (180.5, 89),
               (209.6, 77.2), (238.7, 67.5), (267.8, 72.7), (296.9, 59.4), (326, 6)]
        line = " ".join(f"{x * 0.92:.1f},{y * 1.1 + 6:.1f}" for x, y in pts)
        chart = (f'<div class="card"><svg viewBox="0 0 310 136" width="100%" role="img" aria-label="Savings went up over the year">'
                 f'<polyline points="{line}" fill="none" stroke="var(--safety)" stroke-width="3" stroke-linejoin="round"/>'
                 '<circle cx="299.9" cy="12.6" r="5" fill="var(--safety)"/></svg>'
                 '<div style="display:flex;justify-content:space-between;font-size:14px;color:var(--muted)">'
                 '<span>Oct 2025</span><span>April</span><span>Today ₹9,41,160</span></div></div>')
        body = (P.top("How did my savings grow?", back=True)
                + P.answer("+₹53,160", "more than the ₹8,88,000 you put in. It went up most this month.")
                + chart
                + '<div class="chips"><div class="chip">6 months</div><div class="chip on">1 year</div><div class="chip">All</div></div>'
                + P.calm("Prices are 2 days old. We only fetch them if you say yes.", "clock"))
        return Screen("growth", 0, "Portfolio performance (v4)", "How did my savings grow?", "jars", body,
                      "one line going up, with only today's value written on it",
                      "A line that goes up is the one chart a child reads without help. The money-weighted return "
                      "stays behind How do we know?, where it is explained.",
                      origin=V4.format("performance"))

    @staticmethod
    def quick() -> Screen:
        """v4 *quickactions* · what do you want to do? (the long-press sheet)"""
        body = (P.top("What do you want to do?")
                + P.rows([P.row(P.icon("plus"), "Add money I spent", "", right_html=P.icon("chev")),
                          P.row(P.icon("camera"), "Scan a bill", "", right_html=P.icon("chev")),
                          P.row(P.icon("phone"), "Check bank texts", "2 are waiting", right_html=P.icon("chev")),
                          P.row(P.icon("ask"), "Can I buy something?", "", right_html=P.icon("chev")),
                          P.row(P.icon("jar"), "Start a new dream", "", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Add a car reading", "", right_html=P.icon("chev"))])
                + P.calm("Nothing here moves money. Hold the + on any screen to get here.", "me"))
        return Screen("quick", 0, "Quick actions (v4)", "What do you want to do?", "add", body,
                      "six jobs as six big rows, each a picture and a verb",
                      "The + is the one button a child finds first; holding it shows everything else they can do, "
                      "in their words.",
                      origin=V4.format("quickactions"))

    @staticmethod
    def reports() -> Screen:
        """v4 *reports* · where did this year's money go?"""
        body = (P.top("Where did this year's money go?")
                + P.answer("₹4,21,980", "spent since April, out of <b>₹6,65,000</b> that came in.")
                + P.jars([P.jar("spend", "Needs", "₹2,44,700", 0.58, "58%"),
                          P.jar("dreams", "Wants", "₹92,840", 0.22, "22%"),
                          P.jar("safety", "Grows", "₹84,440", 0.20, "20%")])
                + P.rows([P.row(P.icon("jar"), "This month, day by day", "A page you can print", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Tax notes", "A draft, not for filing", right_html=P.mark("careful", "Draft")),
                          P.row(P.icon("phone"), "Everything, as one file", "Yours to keep. Nothing is sent.",
                                right_html=P.icon("chev"))]))
        return Screen("reports", 0, "Reports (v4)", "Where did this year's money go?", "me", body,
                      "the year in three jars — Needs, Wants, Grows — then the files you can keep",
                      "Needs, wants and grows add up to what was spent, so the three jars are the whole year. "
                      "The tax notes say draft in a word and a mark.",
                      origin=V4.format("reports"))

    @staticmethod
    def search() -> Screen:
        """v4 *search* · find anything."""
        body = (P.top("What are you looking for?", back=True)
                + '<div class="field" style="color:var(--text)">swiggy</div>'
                + P.answer("14", "Swiggy payments this year, <b>₹8,420</b> in all.", why="")
                + P.rows([P.row("S", "Swiggy", "12 Oct · card", "−₹1,250", kind="spend"),
                          P.row("S", "Swiggy", "5 Oct · card", "−₹640", kind="spend"),
                          P.row("E", "Eating out", "Swiggy goes in this jar", kind="dreams", right_html=P.icon("chev"))])
                + FOOT.format(P.button("See all 14", "plain")))
        return Screen("search", 0, "Search (v4)", "What are you looking for?", "today", body,
                      "one box over everything, with the count and the total first",
                      "A child types a name they know. The answer is how many and how much, and the jar the "
                      "payment goes in is one tap away.",
                      origin=V4.format("search"))

    @staticmethod
    def pinned() -> Screen:
        """v4 *watchlist* · which things show on Today?"""
        body = (P.top("What shows on Today?", back=True)
                + P.rows([P.row("I", "Card bill", "Due Friday", kind="bills", right_html=SW(True)),
                          P.row("E", "Eating out", "₹4,140 of ₹9,000", kind="dreams", right_html=SW(True)),
                          P.row("S", "Safety jar", "2½ of 4 months", kind="safety", right_html=SW(True)),
                          P.row("K", "Kerala trip", "7 months late", kind="dreams", right_html=SW(False)),
                          P.row("H", "Home loan", "Paid on the 5th", kind="bills", right_html=SW(False)),
                          P.row("C", "Car service", "About 31 Oct", kind="wait", right_html=SW(False))])
                + P.calm("This changes what you see. The app still checks everything.", "me"))
        return Screen("pinned", 0, "Watchlist (v4)", "What shows on Today?", "today", body,
                      "a switch beside each thing the app tracks; on means it shows on Today",
                      "This is the one place the user decides what matters. A switch is easier for small hands "
                      "than v4's drag handles.",
                      origin=V4.format("watchlist"))

    @staticmethod
    def ahead() -> Screen:
        """v3 *ahead* · what is coming up?"""
        body = (P.top("What is coming up?", back=True)
                + P.answer("₹1,800", "is the least you will have at any point in the next 90 days.")
                + P.rows([P.row("I", "Card bill", "Fri 17 Oct", "−₹18,420", kind="bills"),
                          P.row("S", "Salary", "Next payday", '<span class="in">+₹95,000</span>', kind="safety"),
                          P.row("H", "Home loan", "5 Nov · every month", "−₹39,043", kind="bills"),
                          P.row("D", "Diwali", "Early Nov · a guess", "−₹12,000", kind="dreams", right_html=""),
                          P.row("C", "Car insurance", "14 Jan · a guess", "−₹18,000", kind="wait")])
                + P.calm("Dates you told us are sure. Diwali and insurance are guesses from past years.", "clock"))
        return Screen("ahead", 0, "The next 90 days (v3)", "What is coming up?", "today", body,
                      "the lowest point is the answer; each date says whether it is sure or a guess",
                      "A child can follow a list of days with money going in and out. v3's lowest day was dated "
                      "before today, so v5 states the low point without a date.",
                      origin=V3.format("ahead"))

    @staticmethod
    def quiet() -> Screen:
        """v3 *empty* · Today when nothing needs you."""
        body = (P.top("Does anything need me?")
                + P.answer("Nothing", "needs you today. We checked <b>4 things</b> at 09:12.", why="")
                + P.rows([P.row("", "Your jars", "Checked 09:12", right_html=P.mark("fine")),
                          P.row("", "Bills and dates", "Card bill Friday", right_html=P.mark("fine")),
                          P.row("", "Bank texts", "Nothing new", right_html=P.mark("fine")),
                          P.row("", "Next 90 days", "No short days", right_html=P.mark("fine"))])
                + P.calm("A quiet screen is the point. The app is not trying to keep you here.", "me"))
        return Screen("quiet", 0, "Nothing to decide (v3)", "Does anything need me?", "today", body,
                      "a quiet day says 'Nothing' in large type and shows what was checked",
                      "An empty screen worries a child unless it says why it is empty. Four green marks say the "
                      "app looked and found nothing.",
                      origin=V3.format("empty"))

    @staticmethod
    def decided() -> Screen:
        """v3 *settled* · what did I decide?"""
        body = (P.top("What did I decide?")
                + P.answer("6 of 11", "times this month you did what the app suggested.", why="")
                + P.rows([P.row("I", "Card bill", "App said: pay it all. You did. You saved ₹497.", kind="bills",
                                right_html=P.mark("fine", "Done")),
                          P.row("H", "Headphones", "App said: a stretch. You bought them.", kind="dreams",
                                right_html=P.mark("wait", "Your call"))])
                + P.calm("This record lets you judge the app's advice. Disagreeing is fine.", "me"))
        return Screen("decided", 0, "Settled (v3)", "What did I decide?", "me", body,
                      "each suggestion beside what you did, with neither marked wrong",
                      "Keeping score of the app, not of the user: 'Your call' is grey, never red (P-07).",
                      origin=V3.format("settled"))

    @staticmethod
    def later() -> Screen:
        """v3 *snooze* · remind me later."""
        radio = lambda on: ('<svg width="28" height="28" viewBox="0 0 28 28" aria-hidden="true"><circle cx="14" cy="14" r="11" '
                            'fill="none" stroke="currentColor" stroke-width="2"/>'
                            + ('<circle cx="14" cy="14" r="6" fill="var(--primary)"/>' if on else "") + "</svg>")
        opt = lambda t, s, on=False: P.row("", t, s, right_html=f'<span role="radio" aria-checked="{str(on).lower()}" '
                                                                f'style="color:var(--primary)">{radio(on)}</span>')
        body = (P.top("When should we remind you?", back=True)
                + P.answer("₹18,420", "card bill, due <b>Friday</b>. Paying only ₹920 costs extra.", why="")
                + P.rows([opt("Tomorrow morning", ""), opt("Thursday", "The day before it is due", True),
                          opt("After payday", "After it is due")])
                + "<div>" + P.mark("careful", "After payday is too late") + "</div>"
                + FOOT.format(P.button("Remind me Thursday")))
        return Screen("later", 0, "Snooze (v3)", "When should we remind you?", "today", body,
                      "three times to choose from, and the one that is too late says so",
                      "A reminder is only useful before the due date; the late option stays, because the user "
                      "decides, but it carries a warning a child can read.",
                      origin=V3.format("snooze"))

    @classmethod
    def all(cls) -> list[Screen]:
        """The 13 screens, v4's first then v3's (output: list[Screen])."""
        return [cls.card(), cls.alerts(), cls.analysis(), cls.help(), cls.growth(), cls.quick(), cls.reports(),
                cls.search(), cls.pinned(), cls.ahead(), cls.quiet(), cls.decided(), cls.later()]
