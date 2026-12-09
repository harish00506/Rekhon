"""v5 screens 14–25 and the two v5-only screens: plans, decisions, privacy, and the working.

Why:  the second half of the 25 shipped screens, redrawn so a five-year-old can use them (NOTES.md).
What: `ScreensB.all()` returns one `Screen` per shipped screen 14–25, then the *How do we know?*
      sheet (P-02) and Today in dark.
Result: every figure is v4's fixture data (an engine's output, P-03); only words and shape change.
Changelog: 2026-10-31 — Created.
"""
from v5_parts import Parts as P
from v5_screen import Screen

FOOT = '<div class="foot">{}</div>'


class ScreensB:
    """Builders for screens 14–25 and the v5-only screens.

    Why: one method per screen keeps each screen's content readable on its own.
    What: static methods returning `Screen`.
    Result: `all()` is the ordered list the build uses.
    Changelog: 2026-10-31 — Created.
    Input: none.
    Output: list[Screen] from `all()`.
    """

    @staticmethod
    def _level(kind: str, filled: float) -> str:
        """A jar's level as a bar (input: jar kind, 0–1; output: html)."""
        return f'<div class="level k-{kind}" role="img" aria-label="{round(filled*100)}% full"><i style="width:{filled*100:.0f}%"></i></div>'

    @classmethod
    def budgets(cls) -> Screen:
        """14 · Budgets: will my jars last the month?"""
        def jar_row(letter, name, spent, plan, filled, kind, mark, ends):
            return ('<div class="row" style="display:block">'
                    f'<div style="display:flex;gap:12px;align-items:center"><div class="who k-{kind}">{letter}</div>'
                    f'<div class="what"><div class="t">{name}</div><div class="s">{spent} of {plan}</div></div>{mark}</div>'
                    f'{cls._level(kind, filled)}<div class="s" style="font-size:14px;color:var(--muted);margin-top:4px">{ends}</div></div>')
        body = (P.top("Will my jars last the month?")
                + P.answer("₹18,640", "is left of the <b>₹42,000</b> you planned for October.")
                + P.rows([jar_row("E", "Eating out", "₹4,140", "₹9,000", .46, "dreams", P.mark("careful", "Too fast"),
                                  "At this speed it ends at ₹9,800 — ₹800 over."),
                          jar_row("F", "Food", "₹6,420", "₹12,000", .53, "spend", P.mark("fine"),
                                  "At this speed it ends at ₹11,200."),
                          jar_row("T", "Travel", "₹2,980", "₹6,000", .49, "spend", P.mark("careful", "A bit fast"),
                                  "At this speed it ends at ₹6,100 — ₹100 over.")]))
        return Screen("budgets", 14, "Budgets", "Will my jars last the month?", "jars", body,
                      "each budget is a jar with its level and one sentence: where it ends at this speed",
                      "'At this speed it ends at ₹9,800' is a forecast a child can follow; the mark beside it "
                      "says Too fast in a word and a shape, not only in amber.",
                      "BudgetsScreenshotTest_planned")

    @classmethod
    def goals(cls) -> Screen:
        """15 · Goals: what am I saving for, and who gets the money first."""
        body = (P.top("What am I saving for?")
                + P.answer("₹30,000", "goes into your jars each month. They want <b>₹37,500</b>, so one is late.")
                + P.jars([P.jar("safety", "Safety", "₹10,000", 0.62, "a month · first"),
                          P.jar("dreams", "Kerala trip", "₹15,000", 0.30, "a month · late"),
                          P.jar("spend", "Laptop", "₹5,000", 0.125, "a month · on time")])
                + P.rows([P.row("K", "Kerala trip", "₹1,50,000 of ₹5,00,000", kind="dreams",
                                right_html=P.mark("careful", "7 months late")),
                          P.row("L", "New laptop", "₹25,000 of ₹2,00,000", kind="spend",
                                right_html=P.mark("fine", "On time"))])
                + FOOT.format(P.button("Add a dream", "plain")))
        return Screen("goals", 15, "Goals", "What am I saving for?", "jars", body,
                      "each goal is a jar with how much it gets a month, and the late one says so",
                      "A shortfall has to land somewhere; the screen shows where, with the Safety jar "
                      "filled first because §36 puts it first.",
                      "GoalsScreenshotTest_planned")

    @staticmethod
    def goal_detail() -> Screen:
        """16 · Goal detail: when do I go, and three ways to be on time."""
        body = (P.top("When can I go to Kerala?", back=True)
                + P.answer("Nov 2028", "Your plan said <b>April 2028</b>. It needs ₹20,000 a month and gets ₹15,000.")
                + '<p class="sect">Three ways to go on time</p>'
                + P.rows([P.row("1", "Put in ₹20,000 a month", "Laptop gets ₹5,000 less", kind="dreams",
                                right_html=P.mark("fine", "On time")),
                          P.row("2", "Take a smaller trip", "₹4,25,000 instead", kind="dreams",
                                right_html=P.mark("fine", "On time")),
                          P.row("3", "Go in Nov 2028", "Nothing else changes", kind="wait",
                                right_html=P.mark("wait", "Later"))])
                + FOOT.format(P.button("Pick a way")))
        return Screen("goal-detail", 16, "Goal detail", "When can I go to Kerala?", "jars", body,
                      "the date is the answer, and the gap becomes three choices with what each one costs",
                      "A child understands 'later' better than 'a ₹5,000 monthly shortfall'. Each way says "
                      "what it takes from somewhere else, and the user picks (P-07).",
                      "GoalDetailScreenshotTest_partlyEvidenced")

    @staticmethod
    def emergency() -> Screen:
        """17 · Emergency fund: if pay stops, how long am I okay?"""
        body = (P.top("If pay stops, how long?", back=True)
                + P.answer("2½ months", "You have <b>₹1,00,000</b>. Four months would be ₹1,60,000.")
                + P.jars([P.jar("safety", "Safety jar", "₹1,00,000", 0.62, "2½ of 4 months"),
                          P.jar("wait", "Still to fill", "₹60,000", 0.0, "1½ months")])
                + P.calm("Adding ₹10,000 a month fills it in 6 months. Your Kerala trip moves about 2 months later.", "clock")
                + FOOT.format(P.button("Add ₹10,000 a month") + P.button("Not now", "plain")))
        return Screen("emergency", 17, "Emergency fund", "If pay stops, how long?", "jars", body,
                      "months of cover lead, said as how long you would be okay",
                      "'Two and a half months' is time a person can feel; the cost of filling the jar — the "
                      "trip moves — is said before the button, not after.",
                      "EmergencyFundScreenshotTest_partFunded")

    @staticmethod
    def advisor() -> Screen:
        """18 · Purchase advisor: can I buy this?"""
        body = (P.top("Can I buy headphones?", back=True)
                + P.answer("₹70,000", "is left after you pay <b>₹30,000</b>. That is less than your Safety jar wants. "
                           + P.mark("careful", "You can, but it is a stretch"))
                + P.rows([P.row("", "Bills and rent", "Still paid", right_html=P.mark("fine")),
                          P.row("", "Safety jar", "2½ months goes to 1.8", right_html=P.mark("careful")),
                          P.row("", "Kerala trip", "Goes 60 days later", right_html=P.mark("careful")),
                          P.row("", "Debt", "No problem in 90 days", right_html=P.mark("fine"))])
                + FOOT.format(P.button("Wait till payday")
                              + '<div class="pair">' + P.button("Wish list", "plain") + P.button("Buy anyway", "plain") + "</div>"))
        return Screen("advisor", 18, "Purchase advisor", "Can I buy headphones?", "today", body,
                      "the money left is the answer; seven checks become four rows each with a mark",
                      "The verdict is a sentence anyone can repeat — 'you can, but it is a stretch' — and "
                      "'Buy anyway' is a real button, because the choice is the user's (P-07).",
                      "AdvisorScreenshotTest_stretch")

    @staticmethod
    def simulators() -> Screen:
        """19 · Simulators: pay the loan early, or invest?"""
        body = (P.top("Pay the loan, or invest?", back=True)
                + P.answer("₹2,21,162", "more if you <b>invest</b> ₹5,00,000 than if you pay the loan early.")
                + P.rows([P.row("P", "Pay the loan early", "Loan ends 33 months sooner", "₹4,78,250", "saved", kind="bills"),
                          P.row("I", "Invest it", "After 30% tax", "₹6,99,412", "grown", kind="safety")])
                + P.calm("This guesses 12% growth a year. Below about 10%, paying the loan wins.", "clock")
                + FOOT.format(P.button("Change the guess", "plain")))
        return Screen("simulators", 19, "Simulators", "Pay the loan, or invest?", "today", body,
                      "the difference is the answer, the two sides are two rows, and the guess is named",
                      "A comparison you cannot redo is an opinion; the one assumption that flips the answer "
                      "is said in a sentence, with the button to change it.",
                      "SimulatorsScreenshotTest_prepay")

    @staticmethod
    def opportunity() -> Screen:
        """20 · Opportunity: is now a good time to buy?"""
        body = (P.top("Good time to buy now?", back=True)
                + P.answer("Not yet", "The price looks good — <b>72 of 85</b> — but your Safety jar is not full yet.")
                + P.rows([P.row("N", "Nifty BeES price", "13% below its high", kind="safety", right_html=P.mark("fine", "Good")),
                          P.row("S", "Your Safety jar", "1.8 of 4 months", kind="safety", right_html=P.mark("stop", "Not full")),
                          P.row("C", "Money for 90 days", "No short days", kind="spend", right_html=P.mark("fine"))])
                + P.calm("In 44 times like this, 28 were higher 90 days later. That is history, not a promise.", "clock"))
        return Screen("opportunity", 20, "Opportunity", "Good time to buy now?", "today", body,
                      "the answer is two words; the failing check is the one red mark on the screen",
                      "This is the screen that looks most like a trading app, so it is the one that says "
                      "'not yet' loudest, and it gives history as a count, not a percentage.",
                      "OpportunityScreenshotTest_scored")

    @staticmethod
    def vehicles() -> Screen:
        """21 · Vehicles: is my car okay?"""
        body = (P.top("Is my car okay?", back=True)
                + P.answer("1 thing is late", "The <b>pollution paper</b> was due 29 July.")
                + P.rows([P.row("P", "Pollution paper", "Was due 29 Jul", kind="bills", right_html=P.mark("stop", "75 days late")),
                          P.row("S", "Service", "About 31 Oct · ₹5,200", kind="spend", right_html=P.mark("careful", "Soon")),
                          P.row("I", "Insurance", "14 Jan · about ₹18,000", kind="wait", right_html=P.mark("wait", "Later"))])
                + P.calm("We guess from your own logs: 46,800 km, about 1,100 km a month.", "clock")
                + FOOT.format(P.button("Add a reading", "plain")))
        return Screen("vehicles", 21, "Vehicles", "Is my car okay?", "jars", body,
                      "the answer counts what is late; each date has a word and a shape",
                      "'75 days late' with a red square cannot be missed and cannot be misread in greyscale.",
                      "VehiclesScreenshotTest_loaded")

    @staticmethod
    def assistant() -> Screen:
        """22 · Assistant: ask a question, get an answer with its working."""
        body = (P.top("What do you want to know?")
                + '<div class="bubble me">Can I buy a ₹45,000 laptop?</div>'
                + '<div class="bubble app"><b>Not this month</b> without using your Safety jar. In December, yes — '
                  'after the card bill and Diwali you will have ₹52,000 free.'
                  f'<br><a class="why" href="#why">How do we know? {P.icon("chev", 18)}</a></div>'
                + '<div style="display:flex;gap:8px"><button class="small-btn">Remind me 1 Dec</button>'
                  '<button class="small-btn">Wish list</button></div>'
                + '<div class="foot"><div class="field">Type a question<span class="send" style="color:var(--primary-ink)">'
                + P.icon("send", 20) + "</span></div></div>")
        return Screen("ask", 22, "Assistant", "What do you want to know?", "today", body,
                      "a chat where every answer carries its working and two next steps",
                      "The numbers in the answer came from the engines and passed the guardrail "
                      "(AI-ARC-004); the link under it shows which.",
                      "ChatScreenshotTest_answered")

    @staticmethod
    def settings() -> Screen:
        """23 · Settings → Me: what can I change?"""
        sw = lambda on: f'<span class="sw{" on" if on else ""}" role="switch" aria-checked="{str(on).lower()}"></span>'
        body = (P.top("What can I change?")
                + P.rows([P.row(P.icon("lock"), "Lock with my finger", "", right_html=sw(True)),
                          P.row(P.icon("eye"), "Hide the amounts", "", right_html=sw(False)),
                          P.row(P.icon("ask"), "Language", "English", right_html=P.icon("chev"))])
                + P.rows([P.row(P.icon("phone"), "What the app can use", "1 of 4 is on", right_html=P.icon("chev")),
                          P.row(P.icon("clock"), "Safe copy", "Last made 2 Oct", right_html=P.icon("chev")),
                          P.row(P.icon("jar"), "Kinds of spending", "28 kinds", right_html=P.icon("chev"))])
                + P.rows([P.row('<span style="color:var(--stop)">' + P.icon("bin") + "</span>", "Delete everything",
                                "You cannot undo it", right_html=P.icon("chev"))])
                + P.calm("Nothing has left this phone.", "phone"))
        return Screen("me", 23, "Settings", "What can I change?", "me", body,
                      "settings become 'Me', in three groups: this phone, your data, and the one you cannot undo",
                      "Every state shows without opening a row, and the destructive row sits alone at the "
                      "bottom with its consequence in words.",
                      "SettingsScreenshotTest_configured")

    @staticmethod
    def consents() -> Screen:
        """24 · Consents: what can the app use?"""
        sw = lambda on: f'<span class="sw{" on" if on else ""}" role="switch" aria-checked="{str(on).lower()}"></span>'
        body = (P.top("What can the app use?", back=True)
                + P.answer("1 of 4", "is on. Each one starts off, and you can turn it off at any time.", why="")
                + P.rows([P.row("", "Read bank texts", "On since 14 Sep. If you turn it off, we delete what we read.",
                                right_html=sw(True)),
                          P.row("", "Get prices", "You turned this off on 3 Oct.", right_html=sw(False)),
                          P.row("", "Cloud helper", "Not made yet. Nothing is sent.", right_html=P.mark("wait", "None")),
                          P.row("", "Crash reports", "Never. There is no server to send them to.",
                                right_html=P.mark("fine", "Never"))]))
        return Screen("consents", 24, "Consents", "What can the app use?", "me", body,
                      "each permission says what happens if you turn it off, beside its switch",
                      "A ledger, not a switchboard: the dates stay after a switch is turned off, and the row "
                      "for what is never collected answers the question before it is asked (P-01, DPDP).",
                      "ConsentsScreenshotTest_mixed")

    @staticmethod
    def erase() -> Screen:
        """25 · Erase everything: what goes, what stays, and a typed word to confirm."""
        body = (P.top("Delete everything?", back=True)
                + P.answer("1,284", "money records go forever, with <b>4 accounts</b>, 2 goals and 38 receipts.", why="")
                + "<div>" + P.mark("stop", "You cannot undo this") + "</div>"
                + P.calm("A copy you saved yourself is not deleted. Delete it too if you want it gone.", "phone")
                + '<p class="label">To be sure, type DELETE</p><div class="field" aria-label="Type DELETE"></div>'
                + FOOT.format(P.button("Delete everything", "danger") + P.button("Keep my data", "plain")))
        return Screen("erase", 25, "Erase everything", "Delete everything?", "me", body,
                      "the count is the answer, the warning is the one red mark, and a typed word confirms",
                      "'Everything' is not a scope; a count is. The one place red is used as a fill is the "
                      "one button that destroys something.",
                      "EraseScreenshotTest_untouched")

    @staticmethod
    def why() -> Screen:
        """v5-only · How do we know? — the working behind one answer (P-02, AI-ARC-003)."""
        body = (P.top("How do we know?", back=True)
                + P.answer("₹9,800", "is where <b>Eating out</b> ends October if you keep spending at this speed.", why="")
                + P.rows([P.row("1", "You spent", "In 13 days", "₹4,140", kind="dreams"),
                          P.row("2", "At this speed", "For all 31 days", "₹9,800", kind="dreams"),
                          P.row("3", "Your plan", "For October", "₹9,000", kind="spend"),
                          P.row("=", "Too fast by", "", "₹800", kind="bills")])
                + P.calm("Worked out by the budget engine AI-BUD 1.4, rule RULE-BUD-PACE v1.2, on 13 Oct at 09:12.", "clock"))
        return Screen("why", 0, "— (v5 only)", "How do we know?", None, body,
                      "new: one sheet, the same shape everywhere, that shows the working behind an answer",
                      "Every answer in v5 has this link. It is where the grown-up words and the engine's "
                      "name live, so the first layer can stay plain (P-02).")

    @classmethod
    def today_dark(cls) -> Screen:
        """Today in dark — same tokens, checked for contrast."""
        from v5_screens_a import ScreensA
        t = ScreensA.today()
        return Screen("today-dark", 0, "— (dark)", t.title, "today", t.body, "Today in dark mode",
                      "The jar hues have dark-mode pairs in the same roles.", theme="dark")

    @classmethod
    def all(cls) -> list[Screen]:
        """Screens 14–25, then the v5-only screens (output: list[Screen])."""
        return [cls.budgets(), cls.goals(), cls.goal_detail(), cls.emergency(), cls.advisor(), cls.simulators(),
                cls.opportunity(), cls.vehicles(), cls.assistant(), cls.settings(), cls.consents(), cls.erase(),
                cls.why(), cls.today_dark()]
