"""One v6 screen, as data — the mockup and everything the document says about it.

Why:  feedback on v2–v5 was that a screen's change and its reason were one line each, with no
      before-state, nothing measured, and nothing about how a person arrives. v6 holds each of those
      as its own field so the document prints them separately and check_v6.py can fail an empty one.
What: `Screen` (the record) and `Arrival` (one situation that brings a person to the screen).
Result: build_v6.py renders it, check_v6.py tests it, v6_doc.py writes its page.
Changelog: 2026-10-31 — Created.
"""
from dataclasses import dataclass, field


@dataclass(frozen=True)
class Arrival:
    """One way a real person ends up on a screen.

    Why: "when and how people end up on this page" was missing from every earlier document.
    What: the moment in their day, and the way in.
    Result: printed as one line on the screen's page; at least one per screen (check_v6.py).
    Changelog: 2026-10-31 — Created.
    Input: when (the situation, e.g. "Friday, 9pm, the card alert arrives"),
           via (the entry, e.g. "notification → this screen, deep link").
    Output: n/a — a value object.
    """

    when: str
    via: str


@dataclass(frozen=True)
class Screen:
    """A v6 mockup and its six explanations.

    Why: one record per screen, so the question checked is the question drawn and the reasons sit
         beside the picture they explain.
    What: plain fields; no behaviour.
    Result: immutable input to the builder, the checker and the document.
    Changelog: 2026-10-31 — Created.
    Input:
      slug       file name; the same slug as v5, so the v5 picture is found by name.
      shipped    1–25 for a shipped screen, 0 for one v3/v4 added or a v6-only sheet.
      name       the shipped (or v3/v4) screen's name.
      title      the question the screen answers; the <h1>.
      tab        'today' | 'money' | 'add' | 'plan' | 'me' | None (no bar: onboarding, lock, sheets).
      body       HTML built from Parts and Charts.
      arrive     tuple[Arrival, ...] — how people get here.
      before     what v1 and v5 did, concretely.
      change     what v6 does instead.
      why        the reason, tied to a user moment or a rule (P-xx).
      better     tuple[str, ...] — what is better, each a checkable fact.
      chart      the chart kind ('line', 'bullet', 'segments', 'bars', 'pair', 'flow', 'meter'), or '' for none.
      chart_why  why that chart, or why no chart.
      origin     for a v3/v4 screen, its render path relative to this folder.
      theme      'light' | 'dark'.
    Output: n/a — a value object.
    """

    slug: str
    shipped: int
    name: str
    title: str
    tab: str | None
    body: str
    arrive: tuple[Arrival, ...] = field(default_factory=tuple)
    before: str = ""
    change: str = ""
    why: str = ""
    better: tuple[str, ...] = field(default_factory=tuple)
    chart: str = ""
    chart_why: str = ""
    origin: str = ""
    theme: str = "light"
