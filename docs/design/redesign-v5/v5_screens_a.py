"""v5 screens 1–13: getting in, today, money in and out, what you own.

Why:  the first half of the 25 shipped screens, redrawn so a five-year-old can use them (NOTES.md).
What: `ScreensA.all()` returns one `Screen` per shipped screen, built from `Parts`.
Result: every figure is v4's fixture data (an engine's output, P-03); only the words and the shape change.
Changelog: 2026-10-31 — Created.
"""
from v5_parts import Parts as P
from v5_screen import Screen



class ScreensA:
    """Builders for screens 1–13.

    Why: one method per screen keeps each screen's content readable on its own.
    What: static methods returning `Screen`.
    Result: `all()` is the ordered list the build uses.
    Changelog: 2026-10-31 — Created.
    Input: none.
    Output: list[Screen] from `all()`.
    """

    @staticmethod
    def onboarding() -> Screen:
        """1 · Onboarding: what the app is, and the three questions it will ask."""
        body = (P.top("Hi! Your money stays here.")
                + P.answer("3 questions", "That is all we ask. It takes <b>about 2 minutes</b>.", why="")
                + P.rows([P.row("1", "How much money comes in?", "Each month", kind="spend"),
                          P.row("2", "How much is rent or loan?", "Each month", kind="bills"),
                          P.row("3", "How much do you save?", "Each month", kind="safety")])
                + P.calm("Nothing leaves this phone. There is no account and no server.", "phone")
                + '<div class="foot">' + P.button("Start") + P.button("Try with pretend money", "plain") + "</div>")
        return Screen("onboarding", 1, "Onboarding", "Hi! Your money stays here.", None, body,
                      "four steps become three questions, each saying what it is for",
                      "A child asks two things of a new game: what is it, and how long will it take. "
                      "The first screen answers both and promises nothing leaves the phone (P-01).",
                      "OnboardingScreenshotTest_welcome")

    @staticmethod
    def lock() -> Screen:
        """2 · App lock: a finger or four numbers, nothing else."""
        keys = P.keypad((P.icon("finger", 30), "Use fingerprint"), ("&#9003;", "Delete"))
        dots = '<div style="display:flex;gap:16px;justify-content:center;margin:4px 0">' + "".join(
            '<span style="width:18px;height:18px;border-radius:999px;border:2px solid var(--text)"></span>' for _ in range(4)) + "</div>"
        body = (P.top("Is it you?")
                + f'<div class="card answer" style="display:flex;gap:14px;align-items:center"><span style="color:var(--primary)">{P.icon("finger", 48)}</span>'
                  '<div><div class="big" style="font-size:30px">Use your finger</div><div class="say">or type your 4 numbers.</div></div></div>'
                + dots + keys
                + '<div style="text-align:center">' + P.mark("careful", "2 tries left") + "</div>")
        return Screen("lock", 2, "App lock", "Is it you?", None, body,
                      "the finger comes first; the four numbers are a big keypad with dots",
                      "A text field brings up a keyboard that hides the button at large font. Big keys "
                      "and four dots work for small fingers and for 200% font alike.",
                      "LockScreenshotTest_locked")

    @staticmethod
    def today() -> Screen:
        """3 · Dashboard → Today: how much can I spend, and the four jars."""
        jars = P.jars([P.jar("spend", "Spend", "₹18,420", 0.44, "left"),
                       P.jar("bills", "Bills", "₹18,420", 1.0, "by Friday"),
                       P.jar("safety", "Safety", "₹1,00,000", 0.62, "2½ months"),
                       P.jar("dreams", "Dreams", "₹1,50,000", 0.30, "for Kerala")])
        body = (P.top("How much can I spend?")
                + P.answer("₹18,420", "until 31 October. That is about <b>₹1,180 a day</b>.")
                + jars
                + P.rows([P.row("I", "Card bill is due Friday", "ICICI card · ₹18,420", kind="bills",
                                right_html=P.mark("careful", "Soon"))])
                + '<div class="foot">' + P.button("Can I buy something?") + "</div>")
        return Screen("today", 3, "Dashboard", "How much can I spend?", "today", body,
                      "one number, four jars, and the one thing due soon — the fourteen menu rows are gone",
                      "The figure a person opens the app for is the biggest thing on the first screen, and "
                      "the jars show where the rest of the money is without a single finance word.",
                      "DashboardScreenshotTest_loaded")

    @staticmethod
    def order() -> Screen:
        """4 · Order of operations → the pour: spare money fills one jar at a time."""
        body = (P.top("Where does spare money go?", back=True)
                + P.answer("₹25,000", "is spare this month. It fills <b>one jar at a time</b>, left to right.")
                + P.jars([P.jar("safety", "Cushion", "₹16,000", 1.0, "1st · now"),
                          P.jar("wait", "Work", "—", 0.0, "2nd · can't see"),
                          P.jar("bills", "Card", "₹9,000", 0.14, "3rd · next"),
                          P.jar("safety", "Safety", "₹0", 0.0, "4th")])
                + P.rows([P.row("5", "Dreams and more", "In about 6 months", kind="wait", right_html=P.mark("wait"))])
                + P.calm("This is our idea of the best order. You choose. Nothing moves by itself.")
                + '<div class="foot">' + P.button("Change the order", "plain") + "</div>")
        return Screen("order", 4, "Order of operations", "Where does spare money go?", "jars", body,
                      "eight stacked cards become jars that fill in order; the jar filling now says so",
                      "The order is the app's whole philosophy and it is a pouring order. Saying it as jars "
                      "that fill one after another needs no other explanation.",
                      "OrderOfOperationsScreenshotTest_cardDebt")

    @staticmethod
    def add() -> Screen:
        """5 · Add transaction: what did you spend — amount first, three taps (FR-TXN-002)."""
        keys = P.keypad((".", "Decimal point"), ("&#9003;", "Delete"))
        body = (P.top("What did you spend?", back=True)
                + '<div class="chips"><div class="chip on">Spent</div><div class="chip">Got</div><div class="chip">Moved</div></div>'
                + P.answer("₹1,240", "on <b>Food</b>, today, in cash.", why="")
                + P.calm("Last time you spent ₹1,240, it was Food.", "clock")
                + keys
                + '<div class="foot">' + P.button("Save") + "</div>")
        return Screen("add", 5, "Add transaction", "What did you spend?", "add", body,
                      "three words — Spent, Got, Moved — instead of Expense, Income, Transfer",
                      "Adding is the one job a person does every day, so it is the middle tab. The amount "
                      "comes first and the app guesses the rest from last time.",
                      "AddTransactionScreenshotTest_empty")

    @staticmethod
    def txns() -> Screen:
        """6 · Transactions: where did money go, day by day."""
        body = (P.top("Where did money go?", back=True)
                + P.answer("₹61,427", "went out in October. <b class=\"in\">+₹95,000</b> came in.")
                + '<p class="sect">Today, 13 Oct</p>'
                + P.rows([P.row("B", "Big Bazaar", "Food", "−₹2,450", kind="spend"),
                          P.row("T", "Third Wave Coffee", "Eating out · from a bank text", "−₹320", kind="spend")])
                + '<p class="sect">12 Oct</p>'
                + P.rows([P.row("S", "Salary", "Into HDFC savings", '<span class="in">+₹95,000</span>', kind="safety")]))
        return Screen("txns", 6, "Transactions", "Where did money go?", "today", body,
                      "a day-by-day list where money in is green with a plus and money out is plain",
                      "Red on every coffee teaches that spending is bad. Here only money coming in gets a "
                      "colour, and the sign carries the meaning.",
                      "TransactionsScreenshotTest_loaded")

    @staticmethod
    def receipt() -> Screen:
        """7 · Receipt review: is this the same one you already added?"""
        body = (P.top("Did you add this already?", back=True)
                + P.answer("₹365.80", "at <b>Big Bazaar</b>, 4 August. A bank text added this same amount that day.", why="")
                + P.rows([P.row(P.icon("camera"), "From your photo", "Big Bazaar · 4 Aug", "₹365.80"),
                          P.row(P.icon("phone"), "From a bank text", "Big Bazaar · 4 Aug", "₹365.80")])
                + '<div>' + P.mark("careful", "Saving both counts it twice") + "</div>"
                + '<div class="foot">' + P.button("Yes, same one") + P.button("No, keep both", "plain") + "</div>")
        return Screen("receipt", 7, "Receipt review", "Did you add this already?", "add", body,
                      "the duplicate becomes the question, with the two copies side by side",
                      "Counting a bill twice is the expensive mistake here, so the safe answer is the big button.",
                      "ReceiptReviewScreenshotTest_duplicate")

    @staticmethod
    def sms() -> Screen:
        """8 · Bank-alert drafts: are these yours? Yes or No, one at a time."""
        yn = '<div style="display:flex;gap:8px;margin-top:8px"><button class="small-btn yes">Yes</button><button class="small-btn">No</button></div>'
        fix = '<div style="display:flex;gap:8px;margin-top:8px"><button class="small-btn yes">Fix it</button><button class="small-btn">Not mine</button></div>'
        body = (P.top("Are these yours?", back=True)
                + P.answer("2", "bank texts are waiting. <b>Nothing is added</b> until you say yes.", why="")
                + '<div class="list">'
                + P.row("S", "Swiggy", "7 Aug · card", "−₹1,250", kind="spend", right_html="")
                + f'<div style="padding:0 0 12px 52px">{P.mark("fine", "We are sure")}{yn}</div>'
                + P.row("?", "Someone", "7 Aug · we could not read the name", "−₹4,999", kind="wait")
                + f'<div style="padding:0 0 12px 52px">{P.mark("careful", "We are not sure")}{fix}</div>'
                + "</div>"
                + P.calm("Bank texts are read once, on this phone, and not kept.", "phone"))
        return Screen("sms", 8, "Bank-alert drafts", "Are these yours?", "add", body,
                      "each draft is a yes-or-no question, and confidence is said in words",
                      "A percentage means nothing to a child; 'We are sure' and 'We are not sure', with "
                      "their own shapes, carry the same signal (P-07: nothing is added without a yes).",
                      "SmsDraftsScreenshotTest_drafts")

    @staticmethod
    def categories() -> Screen:
        """9 · Categories: what kinds of spending, each with this month's amount."""
        body = (P.top("What do I spend on?", back=True)
                + P.answer("28", "kinds of spending. The top four this month:", why="")
                + P.rows([P.row("H", "Home loan", "Must pay", "₹39,043", kind="bills"),
                          P.row("F", "Food", "Need", "₹21,440", kind="spend"),
                          P.row("S", "Monthly saving", "Grows", "₹15,000", kind="safety"),
                          P.row("E", "Eating out", "Want", "₹8,600", kind="dreams")])
                + '<div class="foot">' + P.button("Add a kind", "plain") + "</div>")
        return Screen("categories", 9, "Categories", "What do I spend on?", "me", body,
                      "each kind shows this month's amount and one plain word: Need, Want, Grows, Must pay",
                      "The four words a child can sort a toy box into are the four natures the engines use; "
                      "the word sits on every row.",
                      "CategoriesScreenshotTest_loaded")

    @staticmethod
    def accounts() -> Screen:
        """10 · Accounts: what do I have, and what do I owe."""
        body = (P.top("What do I have?")
                + P.answer("₹12,48,300", "is yours after what you owe. <b class=\"in\">+₹41,250</b> in 30 days.", why="")
                + '<p class="sect">You have</p>'
                + P.rows([P.row("Z", "Zerodha", "Savings that grow", "₹9,41,160", kind="safety"),
                          P.row("H", "HDFC savings", "Bank", "₹2,41,500", kind="spend"),
                          P.row("C", "Cash", "In your wallet", "₹38,000", kind="spend"),
                          P.row("G", "Gold bond", "Not counted yet", "—", "needs a price", kind="dreams")])
                + '<p class="sect">You owe ₹1,53,800</p>'
                + P.rows([P.row("S", "SBI home loan", "227 months left", "₹1,35,380", kind="bills"),
                          P.row("I", "ICICI card", "Due Friday", "₹18,420", kind="bills")]))
        return Screen("accounts", 10, "Accounts", "What do I have?", "jars", body,
                      "two plain lists — what you have, what you owe — and the four buttons per row are gone",
                      "Have and owe is the whole idea of net worth in two words. Every row opens its own "
                      "screen, so no row needs a button.",
                      "AccountsScreenshotTest_loaded")

    @staticmethod
    def account_editor() -> Screen:
        """11 · Account editor: tell us about the loan; the monthly payment is the answer."""
        body = (P.top("Tell us about your loan", back=True)
                + P.answer("₹39,043", "is what you pay <b>each month</b> for 240 months.")
                + P.rows([P.row("", "Bank", "", "State Bank of India"),
                          P.row("", "Borrowed", "", "₹45,00,000"),
                          P.row("", "Cost each year", "", "8.50%"),
                          P.row("", "First payment", "", "5 Nov 2026")])
                + '<div class="foot">' + P.button("Save") + "</div>")
        return Screen("account-editor", 11, "Account editor", "Tell us about your loan", "jars", body,
                      "the monthly payment the terms produce is the answer, above the terms",
                      "A person can tell a wrong rate from a right one by looking at the payment, so the "
                      "payment leads and 'EMI' is said as 'what you pay each month'.",
                      "AccountEditorScreenshotTest_loanTerms")

    @staticmethod
    def holdings() -> Screen:
        """12 · Holdings: what did I buy, and did it grow."""
        body = (P.top("Did my savings grow?", back=True)
                + P.answer("₹9,41,160", "today. You put in ₹8,88,000, so it grew <b class=\"in\">+₹53,160</b>.")
                + P.rows([P.row("P", "Parag Parikh fund", "120 units", "₹9,41,160", kind="safety"),
                          P.row("G", "Gold bond 2031", "24 grams", "—", "no price yet", kind="dreams")])
                + P.calm("Prices are 2 days old. We only fetch them if you say yes.", "clock"))
        return Screen("holdings", 12, "Holdings", "Did my savings grow?", "jars", body,
                      "value, what you put in, and the difference — said as a sum a child can check",
                      "'Grew by ₹53,160' is subtraction anyone can do; the money-weighted return stays "
                      "behind How do we know?",
                      "HoldingsScreenshotTest_loaded")

    @staticmethod
    def allocation() -> Screen:
        """13 · Allocation: is too much in one place?"""
        bar = ('<div class="card"><div style="display:flex;height:28px;border-radius:999px;overflow:hidden;gap:3px">'
               '<span style="flex:75;background:var(--safety)"></span><span style="flex:25;background:var(--dreams)"></span></div>'
               '<div style="display:flex;justify-content:space-between;margin-top:8px;font-size:16px">'
               '<span>Funds <b>75%</b></span><span>Gold <b>25%</b></span></div></div>')
        body = (P.top("Is too much in one place?", back=True)
                + P.answer("25%", "is in gold. We look for <b>10% or less</b>.")
                + bar
                + "<div>" + P.mark("careful", "Gold is over our line") + "</div>"
                + P.calm("This is not a reason to sell. The line is our idea, and you can move it.")
                + '<div class="foot">' + P.button("Move the line", "plain") + "</div>")
        return Screen("allocation", 13, "Allocation", "Is too much in one place?", "jars", body,
                      "one bar in two colours, with the share written on each, and the line you can move",
                      "A pie with many slices is hard to read at any age; one bar split in two is not. The "
                      "limit is the app's opinion and the screen says so (P-07).",
                      "AllocationScreenshotTest_flagged")

    @classmethod
    def all(cls) -> list[Screen]:
        """Screens 1–13 in shipped order (output: list[Screen])."""
        return [cls.onboarding(), cls.lock(), cls.today(), cls.order(), cls.add(), cls.txns(), cls.receipt(),
                cls.sms(), cls.categories(), cls.accounts(), cls.account_editor(), cls.holdings(), cls.allocation()]
