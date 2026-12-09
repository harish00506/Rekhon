"""The building blocks every v6 mockup is made of (charts live in v6_charts.py).

Why:  40 screens written by hand drift apart. Building each from the same parts makes the v6 rules
      (NOTES.md) hold by construction: one answer, a status that is never colour alone, 48px targets,
      five tabs.
What: `Parts` — small functions returning HTML strings: the phone frame, the title, the arrival line,
      the answer card, rows, status marks, buttons, the keypad, the five-tab bar, and line icons.
Result: a screen file only says *what* is on the screen; this file decides how it looks.
Changelog: 2026-10-31 — Created from v5_parts.py: jars removed, five tabs, `came()` added, the frame
           now fills the viewport so the same mockup renders at 360px and 390px.
"""
from html import escape

# 24px outline icons, 1.75 stroke (no icon font, no emoji)
ICONS = {
    "back": '<path d="M15 5l-7 7 7 7"/>',
    "home": '<path d="M4 11l8-7 8 7v9h-5v-6h-6v6H4z"/>',
    "wallet": '<rect x="3" y="6" width="18" height="14" rx="2"/><path d="M3 10h18M16 15h2"/>',
    "plan": '<circle cx="12" cy="12" r="8"/><circle cx="12" cy="12" r="4"/><circle cx="12" cy="12" r="0.8" fill="currentColor"/>',
    "plus": '<path d="M12 5v14M5 12h14"/>',
    "me": '<circle cx="12" cy="8" r="4"/><path d="M4 21c1-4 4-6 8-6s7 2 8 6"/>',
    "phone": '<rect x="7" y="2.5" width="10" height="19" rx="2"/><path d="M11 18.5h2"/>',
    "finger": '<path d="M7 11a5 5 0 0110 0v3M9.5 11a2.5 2.5 0 015 0v5M12 11v7M5 14v-2a7 7 0 0114 0v1"/>',
    "send": '<path d="M5 12h13M13 6l6 6-6 6"/>',
    "camera": '<rect x="3" y="7" width="18" height="13" rx="2"/><circle cx="12" cy="13" r="3.5"/><path d="M9 7l1.5-3h3L15 7"/>',
    "lock": '<rect x="5" y="10" width="14" height="11" rx="2"/><path d="M8 10V7a4 4 0 018 0v3"/>',
    "chev": '<path d="M9 5l7 7-7 7"/>',
    "ask": '<path d="M5 5h14v10H10l-5 4z"/>',
    "eye": '<path d="M2.5 12S6 5.5 12 5.5 21.5 12 21.5 12 18 18.5 12 18.5 2.5 12 2.5 12z"/><circle cx="12" cy="12" r="3"/>',
    "bin": '<path d="M4 7h16M9 7V4h6v3M6 7l1 13h10l1-13M10 11v6M14 11v6"/>',
    "clock": '<circle cx="12" cy="12" r="8"/><path d="M12 8v4l3 2"/>',
    "bell": '<path d="M6 16V11a6 6 0 0112 0v5l2 2H4z"/><path d="M10 20a2 2 0 004 0"/>',
    "widget": '<rect x="4" y="4" width="7" height="7" rx="1.5"/><rect x="13" y="4" width="7" height="7" rx="1.5"/><rect x="4" y="13" width="16" height="7" rx="1.5"/>',
    "search": '<circle cx="11" cy="11" r="6"/><path d="M16 16l4 4"/>',
    "tag": '<path d="M4 4h7l9 9-7 7-9-9z"/><circle cx="8" cy="8" r="1.3"/>',
}

# a status is a shape + a colour + a word; the shape alone must still read in greyscale
MARKS = {
    "fine": ("Fine", '<circle cx="8" cy="8" r="7" fill="currentColor"/><path d="M4.5 8.2l2.3 2.3 4.7-4.8" stroke="#fff" stroke-width="1.8" fill="none"/>'),
    "careful": ("Careful", '<path d="M8 1.5l7 13H1z" fill="currentColor"/><path d="M8 6v4M8 12.2v.3" stroke="#fff" stroke-width="1.8"/>'),
    "stop": ("Stop", '<rect x="1.5" y="1.5" width="13" height="13" rx="2" fill="currentColor"/><path d="M5.5 5.5l5 5M10.5 5.5l-5 5" stroke="#fff" stroke-width="1.8"/>'),
    "wait": ("Waiting", '<circle cx="8" cy="8" r="6.5" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M8 4.5V8l2.3 1.5" stroke="currentColor" stroke-width="1.6" fill="none"/>'),
}

# the five places (NOTES.md, "Why five tabs"); the centre one opens the Add sheet
TABS = [("today", "Today", "home"), ("money", "Money", "wallet"), ("add", "Add", "plus"),
        ("plan", "Plan", "plan"), ("me", "Me", "me")]


class Parts:
    """HTML for every v6 component except charts.

    Why: one owner for markup, so a rule (48px targets, colour never alone) is enforced once.
    What: static builders; each returns an HTML string.
    Result: screens read as a list of parts.
    Changelog: 2026-10-31 — Created from v5's Parts.
    Input: per method, plain strings and numbers; text is escaped unless the parameter says `html`.
    Output: str — an HTML fragment.
    """

    @staticmethod
    def icon(name: str, size: int = 24) -> str:
        """An outline icon by name (input: ICONS key, px size; output: inline SVG hidden from screen readers)."""
        return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
                f'stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{ICONS[name]}</svg>')

    @staticmethod
    def mark(kind: str, word: str | None = None) -> str:
        """A status mark: shape, colour and word together (input: MARKS key, optional word; output: span)."""
        default, shape = MARKS[kind]
        return (f'<span class="mark m-{kind}"><svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">'
                f'{shape}</svg>{escape(word or default)}</span>')

    @classmethod
    def top(cls, title: str, back: bool = False, right: str = "") -> str:
        """The title row; the title is the screen's question (input: title, back arrow?, right html; output: div)."""
        b = f'<button class="back" aria-label="Back">{cls.icon("back")}</button>' if back else ""
        return f'<div class="top">{b}<h1>{escape(title)}</h1>{right}</div>'

    @classmethod
    def icon_button(cls, name: str, label: str) -> str:
        """A 48px icon button for the title row, e.g. search (input: icon key, accessible name; output: button)."""
        return f'<button class="ibtn" aria-label="{escape(label)}">{cls.icon(name)}</button>'

    @classmethod
    def came(cls, text: str, icon: str = "bell") -> str:
        """The arrival line: why this screen opened, when it was not opened from a tab.

        Why: a notification or widget names a thing; the screen it opens should say it heard (NOTES.md).
        Input: text (e.g. "From your 9pm card alert"), icon key.
        Output: p.came.
        """
        return f'<p class="came">{cls.icon(icon, 18)}<span>{escape(text)}</span></p>'

    @staticmethod
    def answer(big: str, say_html: str, small: str = "", why: str = "How do we know?", chart: str = "") -> str:
        """The answer card: the biggest number, one meaning line, an optional chart, and the way to the working.

        Input: big figure text, the line under it (html allowed), an optional unit, the why-link text
               ('' for none), chart html placed between the line and the link.
        Output: div.card.answer.
        """
        unit = f" <small>{escape(small)}</small>" if small else ""
        why_html = f'<a class="why" href="#why">{escape(why)} {Parts.icon("chev", 18)}</a>' if why else ""
        return (f'<div class="card answer"><div class="big">{escape(big)}{unit}</div>'
                f'<div class="say">{say_html}</div>{chart}{why_html}</div>')

    @staticmethod
    def row(who: str, title: str, sub: str = "", num: str = "", num_sub: str = "", kind: str = "",
            right_html: str = "") -> str:
        """A list row: a letter or icon, words, and a figure or a control on the right.

        Input: `who` (one letter, or html when it starts with '<'), title, subline, figure (html), the
               figure's subline, bucket kind for the letter's tint, extra right-side html.
        Output: div.row.
        """
        tint = f' k-{kind}' if kind else ""
        who_html = who if who.startswith("<") else escape(who)
        sub_html = f'<div class="s">{escape(sub)}</div>' if sub else ""
        ns = f'<span class="s">{escape(num_sub)}</span>' if num_sub else ""
        num_html = f'<div class="num">{num}{ns}</div>' if num else ""
        plain = " plain" if who.startswith("<") else ""
        lead = f'<div class="who{tint}{plain}">{who_html}</div>' if who else ""
        return (f'<div class="row">{lead}<div class="what"><div class="t">{escape(title)}</div>{sub_html}</div>'
                f'{num_html}{right_html}</div>')

    @staticmethod
    def rows(items: list[str]) -> str:
        """A white list panel (input: row HTML list; output: div.list)."""
        return f'<div class="list">{"".join(items)}</div>'

    @staticmethod
    def sect(text: str) -> str:
        """A section label above a list (input: text; output: p.sect)."""
        return f'<p class="sect">{escape(text)}</p>'

    @staticmethod
    def keypad(left: tuple[str, str], right: tuple[str, str]) -> str:
        """A keypad of real buttons: 1–9, then left, 0, right.

        Input: left and right corner keys, each (inner html, accessible name).
        Output: div.keys, a named group of 12 buttons.
        """
        digits = "".join(f'<button class="key">{d}</button>' for d in "123456789")
        corner = lambda k: f'<button class="key soft" aria-label="{k[1]}">{k[0]}</button>'
        return (f'<div class="keys" role="group" aria-label="Keypad">{digits}{corner(left)}'
                f'<button class="key">0</button>{corner(right)}</div>')

    @staticmethod
    def button(label: str, style: str = "go") -> str:
        """A full-width button (input: verb label, 'go' | 'plain' | 'danger'; output: button)."""
        return f'<button class="btn {style}">{escape(label)}</button>'

    @staticmethod
    def foot(*buttons: str) -> str:
        """The bottom action area, pinned above the tab bar (input: button html; output: div.foot)."""
        return f'<div class="foot">{"".join(buttons)}</div>'

    @staticmethod
    def chips(words: list[str], on: int = 0) -> str:
        """A row of 48px choice chips (input: labels, index of the chosen one; output: div.chips)."""
        return '<div class="chips">' + "".join(
            f'<button class="chip{" on" if i == on else ""}" aria-pressed="{str(i == on).lower()}">{escape(w)}</button>'
            for i, w in enumerate(words)) + "</div>"

    @staticmethod
    def switch(on: bool) -> str:
        """A switch control (input: state; output: span with role=switch)."""
        return f'<span class="sw{" on" if on else ""}" role="switch" aria-checked="{str(on).lower()}"></span>'

    @classmethod
    def calm(cls, text: str, icon: str = "me") -> str:
        """The quiet promise line — nothing moves by itself, nothing leaves the phone (P-07, P-01)."""
        return f'<p class="calm">{cls.icon(icon, 20)}<span>{escape(text)}</span></p>'

    @classmethod
    def tabs(cls, on: str) -> str:
        """The five places, each a picture and a word; Add is the filled centre (input: TABS key; output: nav)."""
        out = []
        for key, word, ic in TABS:
            cls_ = "tab" + (" on" if key == on else "") + (" add" if key == "add" else "")
            cur = ' aria-current="page"' if key == on else ""
            out.append(f'<a class="{cls_}" href="#{key}"{cur}><span class="pill">{cls.icon(ic)}</span>{word}</a>')
        return f'<nav class="tabs" aria-label="Main">{"".join(out)}</nav>'

    @classmethod
    def phone(cls, title: str, body: str, tab: str | None, theme: str = "light", where: str = "Only on this phone") -> str:
        """A whole mockup page that fills the viewport (input: <title>, body html, tab or None, theme, status text)."""
        theme_attr = ' data-theme="dark"' if theme == "dark" else ""
        tabs = cls.tabs(tab) if tab else ""
        return (f'<!doctype html><html lang="en-IN"{theme_attr}><head><meta charset="utf-8">'
                f'<meta name="viewport" content="width=device-width, initial-scale=1"><title>{escape(title)}</title>'
                f'<link rel="stylesheet" href="../v6-screens.css"></head><body><main class="phone">'
                f'<div class="status"><span>9:41</span><span class="here">{cls.icon("phone", 16)}{escape(where)}</span></div>'
                f'<div class="body">{body}</div>{tabs}</main></body></html>')
