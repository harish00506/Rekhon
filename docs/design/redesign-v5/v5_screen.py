"""One v5 screen, as data.

Why:  the mockup, the document page and the child-test checks all need the same facts about a
      screen; holding them in one record keeps the three from disagreeing.
What: `Screen` — which shipped screen it answers, its question, its tab, its body, and the two
      sentences the document prints about it.
Result: build_v5.py renders it; check_v5.py tests it; v5_doc.py describes it.
Changelog: 2026-10-31 — Created; `origin` added for the screens v3 and v4 introduced.
"""
from dataclasses import dataclass


@dataclass(frozen=True)
class Screen:
    """A v5 mockup and what the document says about it.

    Why: one record per screen, so the question checked is the question drawn.
    What: plain fields; no behaviour.
    Result: immutable input to the builder, the checker and the document.
    Changelog: 2026-10-31 — Created.
    Input: slug (file name), shipped (1–25, 0 for a v5-only screen), shipped_name, title (the question),
           tab ('today'|'jars'|'add'|'me'|None), body (HTML from Parts), change (what v5 changes from v1,
           one line), reason (why, one or two sentences), v1 (the v1 Paparazzi test name, e.g.
           'DashboardScreenshotTest_loaded', resolved to its light baseline by the build), origin (for a screen
           v3 or v4 added: its render, relative to this folder, e.g. '../redesign-v4/shots/alerts.png'), theme ('light'|'dark').
    Output: n/a — a value object.
    """

    slug: str
    shipped: int
    shipped_name: str
    title: str
    tab: str | None
    body: str
    change: str
    reason: str
    v1: str = ""
    theme: str = "light"
    origin: str = ""
