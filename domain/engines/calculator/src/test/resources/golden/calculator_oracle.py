#!/usr/bin/env python3
"""
Independent oracle for AI-CALC's golden file (ADR-0099, CLAUDE.md section 4).

Why:  a golden file written from the engine's own output proves nothing. This works every case out the long
      way, one period at a time, where the engine uses closed formulas.
What: one line per case: the headline, what was put in, what was gained, and the extra figures, in paise.
Result: `calculator.txt`, which `CalculatorGoldenTest` compares line for line.
Changelog: 2027-01-02 - Created.

Run:  python3 calculator_oracle.py > calculator.txt
"""
from decimal import ROUND_CEILING, ROUND_HALF_EVEN, Decimal, getcontext

getcontext().prec = 60


def paise(value, mode=ROUND_HALF_EVEN):
    """Whole paise. Input: a Decimal. Output: int."""
    return int(value.to_integral_value(rounding=mode))


def grow(amount, bps, periods, count):
    """Adds interest `count` times. Output: Decimal."""
    worth = Decimal(amount)
    for _ in range(count):
        worth += worth * bps / (10000 * periods)
    return worth


def bond(amount, bps, months, market, saved):
    """Six-monthly interest; the price is every payment discounted on its own."""
    payment = paise(Decimal(amount) * bps / 20000)
    count = months // 6
    exact, step = Decimal(amount) * bps / 20000, 1 + Decimal(market) / 20000
    price = sum(exact / step**k for k in range(1, count + 1)) + amount / step**count
    return amount + payment * count, amount, payment * count, [paise(Decimal(amount) * bps / 10000), paise(price)]


def deposit(amount, bps, months, market, saved):
    """Quarterly interest, then simple interest on the months left over."""
    worth = grow(amount, bps, 4, months // 3)
    worth += worth * bps * (months % 3) / 120000
    return paise(worth), amount, paise(worth) - amount, []


def monthly(amount, bps, months, market, saved):
    """Paid in, then a month's interest, every month."""
    worth = Decimal(0)
    for _ in range(months):
        worth += amount
        worth += worth * bps / 120000
    return paise(worth), amount * months, paise(worth) - amount * months, []


def loan(amount, bps, months, market, saved):
    """The instalment that clears the loan, then the loan run down to nothing in whole paise."""
    if bps == 0:
        emi = paise(Decimal(amount) / months)
    else:
        i = Decimal(bps) / 120000
        emi = paise(amount / sum(1 / (1 + i) ** k for k in range(1, months + 1)))
    left, interest = amount, 0
    for month in range(1, months + 1):
        cost = paise(Decimal(left) * bps / 120000)
        interest += cost
        left -= left if month == months else emi - cost
    return emi, amount, interest, [amount + interest]


def goal(amount, bps, months, market, saved):
    """What is saved grows alone; the rest is shared out over the months, rounded up."""
    missing = amount - paise(grow(saved, bps, 12, months))
    unit = Decimal(0)
    for _ in range(months):
        unit = (unit + 1) * (1 + Decimal(bps) / 120000)
    need = max(0, paise(missing / unit, ROUND_CEILING))
    put_in = saved + need * months
    worth = paise(grow(saved, bps, 12, months)) + paise(need * unit)
    return need, put_in, worth - put_in, []


def inflation(amount, bps, months, market, saved):
    """Yearly rise, then a share of a year for the months left over."""
    factor = grow(1, bps, 1, months // 12) * (1 + Decimal(bps) * (months % 12) / 120000)
    later = paise(amount * factor)
    return later, amount, later - amount, [paise(amount / factor)]


KINDS = {
    "BOND": bond, "DEPOSIT": deposit, "MONTHLY_INVESTMENT": monthly,
    "LOAN_EMI": loan, "SAVINGS_GOAL": goal, "INFLATION": inflation,
}

# amount, rate, months, new bonds' rate, already saved
CASES = [
    ("BOND", 10000000, 500, 60, 500, 0),
    ("BOND", 10000000, 500, 60, 700, 0),
    ("BOND", 10000000, 700, 120, 500, 0),
    ("BOND", 12345678, 725, 54, 810, 0),
    ("BOND", 10000000, 0, 60, 700, 0),
    ("BOND", 10000000, 500, 60, 0, 0),
    ("BOND", 100, 500, 6, 500, 0),
    ("DEPOSIT", 10000000, 700, 60, 700, 0),
    ("DEPOSIT", 10000000, 500, 60, 500, 0),
    ("DEPOSIT", 9999999, 685, 17, 685, 0),
    ("DEPOSIT", 10000000, 700, 1, 700, 0),
    ("DEPOSIT", 10000000, 0, 36, 0, 0),
    ("MONTHLY_INVESTMENT", 500000, 1200, 120, 1200, 0),
    ("MONTHLY_INVESTMENT", 333333, 1075, 31, 1075, 0),
    ("MONTHLY_INVESTMENT", 500000, 0, 12, 0, 0),
    ("MONTHLY_INVESTMENT", 500000, 1200, 1, 1200, 0),
    ("LOAN_EMI", 100000000, 900, 60, 900, 0),
    ("LOAN_EMI", 450000000, 850, 240, 850, 0),
    ("LOAN_EMI", 1200000, 0, 7, 0, 0),
    ("LOAN_EMI", 1200000, 1800, 1, 1800, 0),
    ("SAVINGS_GOAL", 100000000, 700, 60, 700, 0),
    ("SAVINGS_GOAL", 100000000, 700, 60, 700, 25000000),
    ("SAVINGS_GOAL", 100000000, 700, 60, 700, 90000000),
    ("SAVINGS_GOAL", 100000000, 0, 7, 0, 10000000),
    ("INFLATION", 10000000, 600, 120, 600, 0),
    ("INFLATION", 7777777, 450, 42, 450, 0),
    ("INFLATION", 10000000, 0, 60, 0, 0),
    ("DEPOSIT", 100000000000, 5000, 360, 5000, 0),
    ("MONTHLY_INVESTMENT", 100000000000, 5000, 360, 5000, 0),
]

print("# AI-CALC golden file - generated by calculator_oracle.py (ADR-0099). Do not edit by hand.")
print("# kind amount rate_bps months market_bps saved -> headline put_in gained [extras]")
for kind, *numbers in CASES:
    headline, put_in, gained, extras = KINDS[kind](*numbers)
    print(kind, *numbers, "->", headline, put_in, gained, *extras)
