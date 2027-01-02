#!/usr/bin/env python3
"""
Independent oracle for AI-CHAT's golden file (issue 10.5; SRS §19.2, §21.5).

Why:  the routing table decides which of the user's data a question reads, and it must not come
      from the engine under test. This re-implements §19's routing from `tool-registry.json` in
      Python — the refusal-first order, the keyword count, the tool cap and the chips — so a
      disagreement means one of the two is wrong.
What: one line per question: the intent it routes to, the tools it would call, the chips offered,
      and the refusal if there is one.
Result: `chat.txt`, which `ChatGoldenTest` compares line for line.
Changelog: 2026-09-26 — Created for issue 10.5.
           2026-12-22 — ADR-0089: exclusive intents and NEEDS_PRICE.
           2026-12-28 — ADR-0094: a losing exclusive intent adds no tools; five new questions.
           2026-12-29 — `yields_to`, `keeps` and `opening_chips`; eleven mixed questions,
           and seven as they are typed in a hurry, misspellings included.

           2027-01-02 — ADR-0099: eleven questions for the calculators and what they must not take.

Run it from anywhere:  python3 chat_oracle.py > chat.txt
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = HERE
while not os.path.isfile(os.path.join(ROOT, "ai/skills/tool-registry.json")):
    ROOT = os.path.dirname(ROOT)
REGISTRY = json.load(open(os.path.join(ROOT, "ai/skills/tool-registry.json")))

INTENTS = REGISTRY["intents"]
ROUTING = REGISTRY["routing"]
OUT_OF_SCOPE = REGISTRY["out_of_scope"]
TOOLS = {t["name"] for t in REGISTRY["tools"]}

# Every intent's tools must exist in the registry, or the routing table points at nothing.
for intent in INTENTS:
    for tool in intent["tools"]:
        assert tool in TOOLS, f"{intent['id']} routes to unknown tool {tool}"


def hits(intent, question):
    """How many of an intent's keywords appear in the question. Input: intent, text. Output: int."""
    return sum(1 for word in intent["keywords"] if word in question)


def plan(text):
    """
    One question's plan, in the order §19 requires: refuse first, then match.
    Input: the user's text. Output: (intent id or '-', [tools], [chips], refusal or '-').
    """
    question = text.strip().lower()
    if not question:
        return ("-", [], [], "VALIDATION")
    if any(word in question for word in OUT_OF_SCOPE["keywords"]):
        return ("-", [], OUT_OF_SCOPE["offer_chips"][: ROUTING["max_chips"]], "OUT_OF_SCOPE")
    for owner in [i for i in INTENTS if hits(i, question) >= ROUTING["min_keyword_hits"]]:
        for word in owner.get("keeps", []):
            question = question.replace(word, " ")
    named = {i["id"]: i for i in INTENTS if hits(i, question) >= ROUTING["min_keyword_hits"]}
    matched = [i for i in named.values() if not set(i.get("yields_to", [])) & set(named)]
    if not matched:
        return ("-", [], ROUTING["opening_chips"][: ROUTING["max_chips"]], "NOT_UNDERSTOOD")
    # Python's sort is stable, so equal scores keep registry order — the same tie-break the engine
    # gets from `sortedByDescending`.
    ranked = sorted(matched, key=lambda i: hits(i, question), reverse=True)
    best = ranked[0]
    tools = []
    # ADR-0089: no price, no purchase check. Every fixed question's price is a plain run of digits.
    if "purchase_check" in best["tools"] and not any(len(word.strip("?,.")) >= 3 and word.strip("?,.").isdigit() for word in question.split()):
        return (best["id"], [], best["chips"][: ROUTING["max_chips"]], "NEEDS_PRICE")
    for intent in [best] if best.get("exclusive") else [i for i in ranked if not i.get("exclusive")]:
        for tool in intent["tools"]:
            if tool not in tools:
                tools.append(tool)
    return (best["id"], tools[: ROUTING["max_tools_per_turn"]], best["chips"][: ROUTING["max_chips"]], "-")


# Questions chosen so each exercises a different limb: a plain route, a two-intent question that
# hits the cap, a refusal that also looks in scope, a refusal on its own, something unknown, and
# each of the quieter routes.
QUESTIONS = [
    "Where did my money go this month?",
    "What is my balance?",
    "Will I run out of money in the next 90 days?",
    "Am I over budget on dining?",
    "What am I saving for?",
    "Can I afford a phone for 45000?",
    "How am I doing financially?",
    "Should I prepay the loan or invest instead?",
    "What is on my buy list?",
    "When is the car service due?",
    "My budget, my goals, my balance, my score and my spend",
    "How much can I spend this month?",
    "How much did I spend?",
    "Should I buy Reliance today?",
    "Can I afford to file my taxes with a lawyer?",
    "What is the capital of France?",
    "Can I afford a car for 500000?",
    "Can I afford this?",
    "Is my emergency fund target big enough?",
    "How much do my subscriptions cost?",
    "How much do I spend on Claude and the mobile recharge?",
    "When does my salary come?",
    "How much can I spend from my salary?",
    "Can I afford a 40000 phone without touching my emergency fund?",
    "Should I buy a 20000 phone from my emergency fund?",
    "Should I prepay my home loan or build an emergency fund first?",
    "Can I afford Netflix and Prime subscriptions for 1500?",
    "What is my subscriptions budget?",
    "Are my subscriptions worth it?",
    "Is my Netflix subscription worth it?",
    "How much is left in my emergency fund?",
    "How much have I paid on groceries this month?",
    "What is my salary?",
    "Will I run out of money before payday?",
    "When salary will come",
    "When I get salery",
    "How much is my salery",
    "Emergancy fund how much need",
    "Show my subcription",
    "How much for mobile recharg",
    "If i invest in bonds what will my prices with 5% interst rate",
    "What is the emi for a 10 lakh car loan at 9% for 5 years?",
    "How much should I save to reach my goal of 10 lakh in 5 years?",
    "How much should I save for an emergency?",
    "SIP of 5000 at 12% for 10 years",
    "Should I prepay my loan of 20 lakh?",
    "Can I afford a 30000 phone if I borrow?",
    "What will I get paid on a fixed deposit of 1 lakh?",
    "Recurring deposit of 2000 a month",
    "What does inflation do to 50000 in 10 years?",
    "Open a calculator",
    "How many months can I survive without salary?",
]

if __name__ == "__main__":
    print("# AI-CHAT golden file — generated by chat_oracle.py (issue 10.5). Do not edit by hand.")
    print("# <question> -> intent=<id> tools=<a|b> chips=<a|b> refusal=<reason>")
    for question in QUESTIONS:
        intent, tools, chips, refusal = plan(question)
        print(f"{question} -> intent={intent} tools={'|'.join(tools) or '-'} "
              f"chips={'|'.join(chips) or '-'} refusal={refusal}")
