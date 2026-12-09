"""v6 screens 1–13: getting in, today, capture, what happened, what you own.

Why:  the first half of the 25 shipped screens, redrawn for an adult in a hurry on a phone (NOTES.md),
      each with how people arrive, what it was, what changed, why, what is better, and its chart decision.
What: `ScreensA.all()` returns one `Screen` per shipped screen 1–13.
Result: every figure is v4/v5 fixture data (an engine's output, P-03); only words, order and shape change.
Changelog: 2026-10-31 — Created.
"""
from v6_charts import Charts as C
from v6_parts import Parts as P
from v6_screen import Arrival as A
from v6_screen import Screen


class ScreensA:
    """Builders for screens 1–13.

    Why: one method per screen keeps each screen's content and reasoning readable on its own.
    What: static methods returning `Screen`.
    Result: `all()` is the ordered list the build uses.
    Changelog: 2026-10-31 — Created.
    Input: none.
    Output: list[Screen] from `all()`.
    """

    @staticmethod
    def onboarding() -> Screen:
        """1 · Onboarding: three questions, each saying what its answer is used for."""
        body = (P.top("Your money stays on this phone")
                + P.answer("3 questions", "About 2 minutes. You can change every answer later.", why="")
                + P.rows([P.row("1", "Monthly take-home pay", "Sets what is safe to spend", kind="spend"),
                          P.row("2", "Rent and EMIs", "Paid before anything else", kind="bills"),
                          P.row("3", "A savings floor", "Never counted as spendable", kind="safety")])
                + P.calm("Nothing leaves this phone: there is no account and no server.", "phone")
                + P.foot(P.button("Start"), P.button("Try with sample money", "plain")))
        return Screen(
            "onboarding", 1, "Onboarding", "Your money stays on this phone", None, body,
            arrive=(A("Just installed it from the Play Store, opening it for the first time", "launcher icon, no profile yet"),
                    A("After Erase everything, the app starts again from nothing", "restart after erase")),
            before="v1: four steps of fields before the app says why it wants them. v5: the same three questions in "
                   "a child's words (\"How much money comes in?\").",
            change="Three questions in adult words, each with one line on what its answer is used for, and a "
                   "sample-money path for people who want to look before typing real figures.",
            why="A first-time user decides in seconds whether to give a finance app real numbers. Saying what each "
                "answer feeds lets them judge the request instead of trusting it blind, and the privacy promise "
                "comes first because it is the reason to choose this app (P-01).",
            better=("Each question says what it is used for (v1 and v5: none did)",
                    "Two minutes and three questions are stated before the first one is asked",
                    "One filled button; the sample path is the outlined one"),
            chart="", chart_why="There is no data yet. A chart of sample data on the first screen would look like a real balance.")

    @staticmethod
    def lock() -> Screen:
        """2 · App lock: a fingerprint, or four numbers, and where you will land after."""
        dots = '<div class="dots">' + "".join('<span></span>' for _ in range(4)) + "</div>"
        body = (P.top("Is it you?")
                + P.came("Then: your card bill, from the 9pm alert")
                + f'<div class="card answer lockcard"><span class="fp">{P.icon("finger", 44)}</span>'
                  '<div><div class="big" style="font-size:30px">Use fingerprint</div><div class="say">or type your 4-digit PIN</div></div></div>'
                + dots + P.keypad((P.icon("finger", 28), "Use fingerprint"), ("&#9003;", "Delete"))
                + '<div class="centre">' + P.mark("careful", "2 tries left") + "</div>")
        return Screen(
            "lock", 2, "App lock", "Is it you?", None, body,
            arrive=(A("Opening the app after five minutes away", "launcher icon → lock, then the last screen"),
                    A("A card-due alert arrives while the phone is locked", "notification → lock → the card screen")),
            before="v1: a PIN text field, so the keyboard covers the button at 200% font. v5: fingerprint first and a "
                   "big keypad, but nothing says what is behind the gate.",
            change="v5's fingerprint and keypad, plus one line naming where unlocking will take you when an alert or "
                   "the widget opened the app.",
            why="The lock is a gate over a destination, not a destination. Showing the destination on the gate is how "
                "a person knows the alert they tapped was not lost (USER_FLOW finding 1).",
            better=("The destination survives the lock and is named on it",
                    "Keys are 54px tall; no system keyboard, so nothing is hidden at 200% font"),
            chart="", chart_why="Nothing to compare on a gate.")

    @staticmethod
    def today() -> Screen:
        """3 · Dashboard → Today: what is safe to spend, and whether spending is on pace."""
        pace = C.pace(23360, 42000, 13, 31,
                      [("spend", "line", "Spent <b>₹23,360</b>"), ("muted", "ref", "Even pace ₹17,613")],
                      ["1 Oct", "Today, 13 Oct", "31 Oct"],
                      "Spent ₹23,360 by 13 October, ahead of an even pace of ₹17,613 for a ₹42,000 month")
        body = (P.top("How much can I spend?", right=P.icon_button("bell", "What the app told me"))
                + P.answer("₹18,420", "until 31 October, about <b>₹1,180 a day</b>. Spending is ahead of an even pace.",
                           chart=pace)
                + P.rows([P.row("I", "Card bill due Friday", "ICICI · ₹18,420", kind="bills", right_html=P.mark("careful", "Soon")),
                          P.row("2", "Bank texts to check", "Nothing is added until you say yes", kind="wait", right_html=P.icon("chev"))])
                + P.foot(P.button("Can I afford something?")))
        return Screen(
            "today", 3, "Dashboard", "How much can I spend?", "today", body,
            arrive=(A("Morning, on the bus, a minute to spare", "launcher icon → Today"),
                    A("The home-screen widget shows ₹1,180 a day and they want the detail", "widget → Today, same figure on top"),
                    A("Just saved a cash expense", "Add → Save → back to Today, figure updated")),
            before="v1: fourteen stacked cards and twelve equal links (USER_FLOW finding 6). v5: one figure and four "
                   "jar pictures; a jar shows how full it is but not whether that is early or late in the month.",
            change="One figure. Under it, a line of this month's spending against an even pace, and under that the two things "
                   "waiting for a decision: the card bill and the bank texts. The jar pictures are gone; the bell for past "
                   "alerts sits in the title row.",
            why="The big number answers \"how much?\". Underneath sits the question people actually open the app with: am "
                "I on track this month? A line drawn against an even pace answers that at a glance, and Copilot leads its "
                "dashboard the same way (RESEARCH.md).",
            better=("Shows ahead-or-behind for the month; v5's jars could not, because a jar has no time axis",
                    "Links on the home screen: v1 12 → v6 0; the five tabs carry them",
                    "The widget lands here with its own figure on top, instead of a generic launch (USER_FLOW finding 2)"),
            chart="line", chart_why="Pace is a shape over time. One line against an even-pace line answers \"on track?\" faster than a sentence.")

    @staticmethod
    def order() -> Screen:
        """4 · Order of operations: where this month's spare money goes, as one split bar and a numbered order."""
        seg = C.segments([("Cushion", 16000 / 25000, "safety"), ("Card bill", 9000 / 25000, "bills")],
                         "₹25,000 spare: ₹16,000 to the cushion, ₹9,000 to the card bill")
        body = (P.top("Where should spare money go?", back=True)
                + P.answer("₹25,000", "is spare this month. It goes to <b>one thing at a time</b>.", chart=seg)
                + P.rows([P.row("1", "Cushion", "Filling now", "₹16,000", kind="safety"),
                          P.row("2", "Card bill", "Next", "₹9,000", kind="bills"),
                          P.row("3", "Safety fund", "After the card bill", kind="wait", right_html=P.mark("wait")),
                          P.row("4", "Goals", "In about 6 months", kind="wait", right_html=P.mark("wait"))])
                + P.calm("Our suggested order. You choose, and nothing moves by itself.")
                + P.foot(P.button("Change the order", "plain")))
        return Screen(
            "order", 4, "Order of operations", "Where should spare money go?", "plan", body,
            arrive=(A("Payday: the salary SMS lands and they wonder what to do with the extra", "Plan tab → first row"),
                    A("Today says money is spare this month", "Today → Plan → this screen")),
            before="v1: eight stacked stage cards with a card-debt blocker in the middle. v5: four jars filling left to "
                   "right, one of them an empty \"can't see\" step with no amount.",
            change="One split bar shows where this month's ₹25,000 goes; the order is a numbered list under it, with "
                   "steps that get nothing yet marked Waiting.",
            why="Where the money goes is part of a whole; the order is a sequence. v5 drew both as jars, so the amounts "
                "and the order competed. Separating them lets each be read on its own.",
            better=("The two amounts visibly add up to the answer (₹16,000 + ₹9,000 = ₹25,000)",
                    "No step without an amount is drawn as if it held money",
                    "\"Nothing moves by itself\" is on the screen where money seems to move (P-07)"),
            chart="segments", chart_why="Part of a whole: one bar split by what each step gets.")

    @staticmethod
    def add() -> Screen:
        """5 · Add transaction: amount first, three taps, from the centre tab."""
        body = (P.top("What did you spend?")
                + P.chips(["Spent", "Got", "Moved"])
                + P.answer("₹1,240", "Food · today · cash", why="")
                + P.calm("Guessed from last time. Tap any part to change it.", "clock")
                + P.keypad((".", "Decimal point"), ("&#9003;", "Delete"))
                + P.foot(P.button("Save")))
        return Screen(
            "add", 5, "Add transaction", "What did you spend?", "add", body,
            arrive=(A("At a shop counter, just paid cash, phone in one hand", "centre ＋ from any tab"),
                    A("Wants a different way in: photo or bank texts", "long-press ＋ → Quick actions")),
            before="v1: a form with a type dropdown, reached by a floating + that also floats over Erase and Consents "
                   "(USER_FLOW finding 5). v5: the third of four tabs, so off-centre.",
            change="The centre of five tabs, under the thumb. The amount comes first and the rest is guessed from last "
                   "time. Saving returns to the tab you were on.",
            why="PhonePe moved its scanner to the footer for exactly this moment: someone at a counter, in a hurry, with a "
                "queue behind them (RESEARCH.md). Thumbs find the centre slot without looking.",
            better=("Taps to save a cash expense: 3 (＋, amount, Save)",
                    "No floating + over Erase, Consents or the assistant (USER_FLOW finding 5)",
                    "Spent, Got and Moved instead of Expense, Income and Transfer"),
            chart="", chart_why="Typing an amount needs a keypad, and there is nothing to compare.")

    @staticmethod
    def txns() -> Screen:
        """6 · Transactions: what happened, day by day, with search in the title row."""
        body = (P.top("Where did money go?", right=P.icon_button("search", "Search"))
                + P.answer("₹61,427", "went out in October. <b class=\"in\">+₹95,000</b> came in.", why="")
                + P.sect("Today, 13 Oct")
                + P.rows([P.row("B", "Big Bazaar", "Food · UPI", "−₹2,450", kind="spend"),
                          P.row("T", "Third Wave Coffee", "Eating out · from a bank text", "−₹320", kind="dreams")])
                + P.sect("12 Oct")
                + P.rows([P.row("S", "Salary", "Into HDFC savings", '<span class="in">+₹95,000</span>', kind="safety"),
                          P.row("P", "Petrol", "Car · card", "−₹2,100", kind="bills")]))
        return Screen(
            "txns", 6, "Transactions", "Where did money go?", "money", body,
            arrive=(A("The card bill looks higher than expected", "Money tab → Where did money go?"),
                    A("Looking for one payment from last week", "search icon in this title row")),
            before="v1: reachable only from one of the dashboard's twelve links. v5: the same list, filed under Today.",
            change="It now lives in Money with accounts and holdings, the place for what has already happened. Search is "
                   "in the title row. Money in is green with a plus; money out stays in ink.",
            why="Questions about what happened belong together, apart from questions about what to do next. Colour is kept "
                "quiet. Red on every coffee would teach that spending is bad, so only money coming in is green, and the plus or "
                "minus sign carries the meaning.",
            better=("Search is one tap from the list (v1 and v5: no search)",
                    "Where it lives says what it is: the past is under Money"),
            chart="", chart_why="The list is already grouped by day. Daily bars would repeat it; the spending shape lives in What did I spend most on?.")

    @staticmethod
    def receipt() -> Screen:
        """7 · Receipt review: is this the same payment a bank text already added?"""
        body = (P.top("Did you add this already?", back=True)
                + P.came("From the photo you just took", "camera")
                + P.answer("₹365.80", "at <b>Big Bazaar</b> on 4 August. A bank text added the same amount that day.", why="")
                + P.rows([P.row(P.icon("camera"), "From your photo", "Big Bazaar · 4 Aug", "₹365.80"),
                          P.row(P.icon("phone"), "From a bank text", "Big Bazaar · 4 Aug", "₹365.80")])
                + "<div>" + P.mark("careful", "Saving both counts it twice") + "</div>"
                + P.foot(P.button("Yes, it's the same one"), P.button("No, keep both", "plain")))
        return Screen(
            "receipt", 7, "Receipt review", "Did you add this already?", "add", body,
            arrive=(A("After dinner, they photograph a paper bill to log it", "long-press ＋ → Scan a bill → this check"),),
            before="v1: a review form with a small duplicate warning under the fields. v5: the duplicate as the question, "
                   "but nothing said what had just happened.",
            change="v5's question and the two copies side by side, plus an arrival line that ties the screen to the photo "
                   "they just took.",
            why="Counting a bill twice is the expensive mistake here, so the safe answer is the filled button. The arrival "
                "line stops the screen from looking like an error that came from nowhere.",
            better=("The safe choice is the filled button",
                    "Both copies are shown with the same three facts, so they can be compared in one look"),
            chart="", chart_why="Yes or no, about two rows that already sit side by side.")

    @staticmethod
    def sms() -> Screen:
        """8 · Bank-alert drafts: are these yours? Yes or no, one at a time, with its own way in."""
        yn = '<div class="yn"><button class="small-btn yes">Yes, add it</button><button class="small-btn">No</button></div>'
        fix = '<div class="yn"><button class="small-btn yes">Fix it</button><button class="small-btn">Not mine</button></div>'
        body = (P.top("Are these yours?", back=True)
                + P.came("From the alert: 2 bank texts to check")
                + P.answer("2", "bank texts are waiting. <b>Nothing is added</b> until you say yes.", why="")
                + '<div class="list">'
                + P.row("S", "Swiggy", "7 Aug · card", "−₹1,250", kind="spend")
                + f'<div class="under">{P.mark("fine", "Read clearly")}{yn}</div>'
                + P.row("?", "Unknown payee", "7 Aug · name could not be read", "−₹4,999", kind="wait")
                + f'<div class="under">{P.mark("careful", "Name unclear")}{fix}</div></div>'
                + P.calm("Bank texts are read on this phone and not kept.", "phone"))
        return Screen(
            "sms", 8, "Bank-alert drafts", "Are these yours?", "add", body,
            arrive=(A("Evening: the alert \"2 bank texts to check\" arrives", "notification → this screen"),
                    A("Today shows \"2 bank texts to check\"", "Today row → this screen"),
                    A("Catching up on a week of bank texts", "long-press ＋ → Check bank texts")),
            before="v1: drafts reachable only through the typed Add form (USER_FLOW finding 4), and the alert opened the "
                   "dashboard. v5: yes or no per draft, still behind Add.",
            change="Three direct ways in: the alert, a Today row and the ＋ sheet. Confidence is said in words (Read clearly, "
                   "Not sure) with a shape beside each.",
            why="Clearing bank texts is its own job. It should never start by opening a form meant for typing a payment by "
                "hand. Why words, not a percentage? \"87% confident\" means little to anyone; Read clearly and Not sure "
                "carry the same signal, and nothing is added without a yes (P-07).",
            better=("Ways in: v1 1 (through Add) → v6 3 (alert, Today row, ＋ sheet)",
                    "The alert opens the drafts it counts (v1: the dashboard)"),
            chart="", chart_why="Each row is its own yes-or-no decision.")

    @staticmethod
    def categories() -> Screen:
        """9 · Categories: what kinds of spending, ranked, found under Me."""
        bars = C.ranked([("Home loan EMI", "₹39,043", 1.0, "Must pay"),
                         ("Food", "₹21,440", 21440 / 39043, "Need"),
                         ("Monthly SIP", "₹15,000", 15000 / 39043, "Grows"),
                         ("Eating out", "₹8,600", 8600 / 39043, "Want")],
                        "Home loan EMI ₹39,043, food ₹21,440, monthly SIP ₹15,000, eating out ₹8,600")
        body = (P.top("What do I spend on?", back=True)
                + P.answer("28 kinds", "of spending. Your four largest in October:", why="")
                + f'<div class="card">{bars}</div>'
                + P.foot(P.button("Add a kind", "plain")))
        return Screen(
            "categories", 9, "Categories", "What do I spend on?", "me", body,
            arrive=(A("A coffee was filed under Food and they want it under Eating out", "Me → Kinds of spending"),
                    A("Setting up a new kind, such as a pet", "Me → Kinds of spending → Add a kind")),
            before="v1: reachable only from the transaction list, though the requirement files it under Settings (USER_FLOW "
                   "finding 3). v5: four rows with amounts, under Me.",
            change="Under Me, where a first-time user looks. The four largest kinds are ranked bars with the amount at the "
                   "end and one word for each kind's nature (Must pay, Need, Grows, Want).",
            why="Ranking is the job this screen does, and bars rank faster than a list of numbers or a donut "
                "(RESEARCH.md). The nature word is what the engines sort by, so it is on every bar.",
            better=("Found where Settings is (USER_FLOW finding 3)",
                    "The order and the gaps between kinds are visible before any number is read"),
            chart="bars", chart_why="Ranking four amounts. Bars show the order and the gaps at a glance.")

    @staticmethod
    def accounts() -> Screen:
        """10 · Accounts: what I have and what I owe — the first screen of Money."""
        body = (P.top("What do I have?")
                + P.answer("₹12,48,300", "is yours after what you owe. <b class=\"in\">+₹41,250</b> in 30 days.", why="See how it grew")
                + P.sect("You have")
                + P.rows([P.row("Z", "Zerodha", "Mutual funds", "₹9,41,160", kind="safety"),
                          P.row("H", "HDFC savings", "Bank", "₹2,41,500", kind="spend"),
                          P.row("C", "Cash", "In your wallet", "₹38,000", kind="spend")])
                + P.sect("You owe ₹1,53,800")
                + P.rows([P.row("S", "SBI home loan", "227 EMIs left", "₹1,35,380", kind="bills"),
                          P.row("I", "ICICI card", "Due Friday", "₹18,420", kind="bills")]))
        return Screen(
            "accounts", 10, "Accounts", "What do I have?", "money", body,
            arrive=(A("Salary came in and they want to see the bank balance", "Money tab → first screen"),
                    A("Checking what is still owed on the home loan", "Money tab → SBI home loan row")),
            before="v1: one card per account with four buttons each. v5: two lists, have and owe, under Jars.",
            change="The first screen of Money. v5's two lists stay; the 30-day change opens the growth chart.",
            why="Have and owe is the whole idea of net worth in two words. Every row opens its own account, so no row "
                "needs a button, and the trend is one tap away for anyone who wants the shape.",
            better=("Buttons per account row: v1 4 → v6 0",
                    "The 30-day change links to the chart that shows it"),
            chart="", chart_why="Five rows with exact figures read faster as a list. The change over time is one tap away.")

    @staticmethod
    def account_editor() -> Screen:
        """11 · Account editor: the loan's EMI is the answer, above the terms that produce it."""
        body = (P.top("Your home loan", back=True)
                + P.answer("₹39,043", "is your EMI: what you pay <b>each month</b>, for 240 months.", why="")
                + P.rows([P.row("", "Bank", "", "State Bank of India"),
                          P.row("", "Borrowed", "", "₹45,00,000"),
                          P.row("", "Interest a year", "", "8.50%"),
                          P.row("", "First EMI", "", "5 Nov 2026")])
                + P.calm("Check the EMI against your bank's letter. If it differs, a term is wrong.", "clock")
                + P.foot(P.button("Save")))
        return Screen(
            "account-editor", 11, "Account editor", "Your home loan", "money", body,
            arrive=(A("Adding the SBI home loan for the first time", "Money → Add account → Loan"),
                    A("Where spare money goes asks for the card's interest rate", "the step that needs it → this form")),
            before="v1: the terms first and no result until save. v5: the monthly payment first, called \"what you pay "
                   "each month\".",
            change="The EMI the terms produce leads, and it is called EMI. One line says how to check it.",
            why="The bank's sanction letter states the EMI, so the payment is how a person spots a wrong rate. Indian "
                "borrowers say EMI. So does v6.",
            better=("A wrong term shows up as a wrong EMI before saving",
                    "The check against the bank's letter is written on the screen"),
            chart="", chart_why="Form fields and one computed EMI; nothing here changes over time.")

    @staticmethod
    def holdings() -> Screen:
        """12 · Holdings: what I bought and whether it grew."""
        body = (P.top("Did my investments grow?", back=True)
                + P.answer("₹9,41,160", "today. You put in ₹8,88,000, so it grew <b class=\"in\">+₹53,160</b>.", why="See it over time")
                + P.rows([P.row("P", "Parag Parikh Flexi Cap", "120 units · SIP", "₹9,41,160", kind="safety"),
                          P.row("G", "Gold bond 2031", "24 grams", "—", "no price yet", kind="bills")])
                + P.calm("Prices are 2 days old. They are fetched only if you allow it.", "clock")
                + P.foot(P.button("Add a holding", "plain")))
        return Screen(
            "holdings", 12, "Holdings", "Did my investments grow?", "money", body,
            arrive=(A("A market headline makes them check their fund", "Money → Zerodha → this screen"),),
            before="v1: a table with return columns. v5: value, money put in and the difference, called savings.",
            change="v5's sum stays, said as investments (the word people use) and with the fund's real name. The line "
                   "over time is one tap away.",
            why="\"Grew by ₹53,160\" is a subtraction anyone can check. The money-weighted return stays behind How do we "
                "know?, where it can be explained. The staleness line keeps an old price from passing as today's (P-04).",
            better=("Gain shown as a sum that can be checked by hand",
                    "Price age is stated next to the figure it affects"),
            chart="", chart_why="Only two holdings, so a list is quicker. The growth line is one tap away.")

    @staticmethod
    def allocation() -> Screen:
        """13 · Allocation: is too much in one place? One split bar with the suggested line on it."""
        seg = C.segments([("Funds", 0.75, "safety"), ("Gold", 0.25, "bills")],
                         "75% in funds, 25% in gold; the suggested line is 10% gold",
                         marker=(0.90, "The black line marks 10% gold"))
        body = (P.top("Is too much in one place?", back=True)
                + P.answer("25%", "is in gold. We suggest <b>10% or less</b>.", chart=seg)
                + "<div>" + P.mark("careful", "Gold is past the line") + "</div>"
                + P.calm("This is not a reason to sell. The line is our suggestion, and you can move it.")
                + P.foot(P.button("Move the line", "plain")))
        return Screen(
            "allocation", 13, "Allocation", "Is too much in one place?", "money", body,
            arrive=(A("Holdings says 25% is in gold", "Holdings → this screen"),
                    A("A once-a-quarter check-in alert", "notification → this screen")),
            before="v1: a pie of asset classes. v5: one bar in two colours, with no mark for the limit on it.",
            change="One bar with the 10% line drawn on it, so the overshoot is the stretch between the line and where gold "
                   "begins, visible before a single percentage is read. Words say it too.",
            why="A pie makes people compare angles; one split bar makes them compare lengths, which is easier "
                "(RESEARCH.md). The 10% line is the app's opinion. The screen says so, and the line can be moved (P-07).",
            better=("The limit is drawn where the reader is already looking",
                    "The status is a word and a shape, not only an amber bar"),
            chart="segments", chart_why="Shares of one total, judged against a limit: a split bar with the limit drawn on it.")

    @classmethod
    def all(cls) -> list[Screen]:
        """Screens 1–13 in shipped order (output: list[Screen])."""
        return [cls.onboarding(), cls.lock(), cls.today(), cls.order(), cls.add(), cls.txns(), cls.receipt(),
                cls.sms(), cls.categories(), cls.accounts(), cls.account_editor(), cls.holdings(), cls.allocation()]
