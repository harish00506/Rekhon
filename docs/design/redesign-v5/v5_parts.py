"""The building blocks every v5 mockup is made of.

Why:  25 screens written by hand drift apart — a button 52px here, 56px there, a status shown by colour
      alone on one screen. Building every screen from the same few parts makes the v5 rules (NOTES.md)
      hold by construction, and lets check_v5.py read one structure instead of 26 files.
What: `Parts` — small functions that return HTML strings: the phone frame, the title, the answer
      card, a jar, a row, a status mark, buttons and the tab bar, plus the line icons they use.
Result: a screen file only says *what* is on the screen; this file decides how it looks.
Changelog: 2026-10-31 — Created.
"""
from html import escape

# 24px outline icons, 1.75 stroke, drawn for v5 (no icon font, no emoji)
ICONS = {
    "back": '<path d="M15 5l-7 7 7 7"/>',
    "home": '<path d="M4 11l8-7 8 7v9h-5v-6h-6v6H4z"/>',
    "jar": '<path d="M8 3h8v3H8z"/><path d="M7 6h10c1 0 2 1 2 2v11c0 1-1 2-2 2H7c-1 0-2-1-2-2V8c0-1 1-2 2-2z"/>',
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
}

# a status is a shape + a colour + a word; the shape alone must still be readable in greyscale
MARKS = {
    "fine": ("Fine", '<circle cx="8" cy="8" r="7" fill="currentColor"/><path d="M4.5 8.2l2.3 2.3 4.7-4.8" stroke="#fff" stroke-width="1.8" fill="none"/>'),
    "careful": ("Careful", '<path d="M8 1.5l7 13H1z" fill="currentColor"/><path d="M8 6v4M8 12.2v.3" stroke="#fff" stroke-width="1.8"/>'),
    "stop": ("Stop", '<rect x="1.5" y="1.5" width="13" height="13" rx="2" fill="currentColor"/><path d="M5.5 5.5l5 5M10.5 5.5l-5 5" stroke="#fff" stroke-width="1.8"/>'),
    "wait": ("Waiting", '<circle cx="8" cy="8" r="6.5" fill="none" stroke="currentColor" stroke-width="1.6"/><path d="M8 4.5V8l2.3 1.5" stroke="currentColor" stroke-width="1.6" fill="none"/>'),
}


class Parts:
    """HTML for every v5 component.

    Why: one owner for markup, so a rule (48px targets, colour never alone) is enforced once.
    What: static builders; each returns an HTML string.
    Result: screens read as a list of parts.
    Changelog: 2026-10-31 — Created.
    Input: per method, plain strings and numbers; text is escaped unless the parameter says `html`.
    Output: str — an HTML fragment.
    """

    @staticmethod
    def icon(name: str, size: int = 24) -> str:
        """An outline icon by name (input: ICONS key, px size; output: inline SVG, hidden from readers)."""
        return (f'<svg width="{size}" height="{size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" '
                f'stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">{ICONS[name]}</svg>')

    @staticmethod
    def mark(kind: str, word: str | None = None) -> str:
        """A status mark: shape, colour and word together (input: MARKS key, optional word; output: span)."""
        default, shape = MARKS[kind]
        return (f'<span class="mark m-{kind}"><svg width="16" height="16" viewBox="0 0 16 16" aria-hidden="true">'
                f'{shape}</svg>{escape(word or default)}</span>')

    @staticmethod
    def jar_svg(level: float, w: int = 44) -> str:
        """A jar filled to `level` (0–1), drawn in the tile's own hue (input: level, width; output: SVG)."""
        level = max(0.0, min(1.0, level))
        h = round(w * 1.2)
        body_top, body_h = 9, h - 11
        fill_h = round(body_h * level, 1)
        return (f'<svg width="{w}" height="{h}" viewBox="0 0 {w} {h}" aria-hidden="true">'
                f'<rect x="{w*0.27:.1f}" y="1" width="{w*0.46:.1f}" height="6" rx="2" fill="currentColor"/>'
                f'<clipPath id="c{w}{int(level*1000)}"><rect x="3" y="{body_top}" width="{w-6}" height="{body_h}" rx="9"/></clipPath>'
                f'<rect x="3" y="{body_top}" width="{w-6}" height="{body_h}" rx="9" style="fill:var(--surface)" '
                f'stroke="currentColor" stroke-width="2"/>'
                f'<rect clip-path="url(#c{w}{int(level*1000)})" x="3" y="{body_top + body_h - fill_h}" width="{w-6}" '
                f'height="{fill_h}" fill="currentColor"/></svg>')

    @classmethod
    def jar(cls, kind: str, name: str, amount: str, level: float, note: str = "") -> str:
        """One jar tile (input: hue kind, name, amount text, fill 0–1, optional note; output: div)."""
        note_html = f'<div class="note">{escape(note)}</div>' if note else ""
        return (f'<div class="jar k-{kind}">{cls.jar_svg(level)}<div class="name">{escape(name)}</div>'
                f'<div class="amt">{escape(amount)}</div>{note_html}</div>')

    @staticmethod
    def jars(tiles: list[str]) -> str:
        """A row of jar tiles (input: jar HTML list; output: grid sized to the count)."""
        return f'<div class="jars n{len(tiles)}">{"".join(tiles)}</div>'

    @classmethod
    def top(cls, title: str, back: bool = False, right: str = "") -> str:
        """The title row; the title is the screen's question (input: title, back arrow?, right html)."""
        b = f'<button class="back" aria-label="Back">{cls.icon("back")}</button>' if back else ""
        return f'<div class="top">{b}<h1>{escape(title)}</h1>{right}</div>'

    @staticmethod
    def answer(big: str, say_html: str, small: str = "", why: str = "How do we know?") -> str:
        """The answer card: the biggest number, one line, and the way to the working (P-02).

        Input: big figure text, the line under it (html allowed), an optional unit, the why-link text.
        Output: div.card.answer.
        """
        unit = f" <small>{escape(small)}</small>" if small else ""
        why_html = f'<a class="why" href="#why">{escape(why)} {Parts.icon("chev", 18)}</a>' if why else ""
        return f'<div class="card answer"><div class="big">{escape(big)}{unit}</div><div class="say">{say_html}</div>{why_html}</div>'

    @staticmethod
    def row(who: str, title: str, sub: str = "", num: str = "", num_sub: str = "", kind: str = "",
            right_html: str = "") -> str:
        """A list row: a letter or icon, words, and a figure or a control on the right.

        Input: `who` (one letter, or html when it starts with '<'), title, subline, figure, figure's subline,
               jar kind for the letter's tint, extra right-side html.
        Output: div.row.
        """
        tint = f' k-{kind}' if kind else ""
        who_html = who if who.startswith("<") else escape(who)
        sub_html = f'<div class="s">{escape(sub)}</div>' if sub else ""
        ns = f'<span class="s">{escape(num_sub)}</span>' if num_sub else ""
        num_html = f'<div class="num">{num}{ns}</div>' if num else ""
        plain = " plain" if who.startswith("<") else ""     # icons stay plain; only letters get a tint
        lead = f'<div class="who{tint}{plain}">{who_html}</div>' if who else ""
        return (f'<div class="row">{lead}<div class="what"><div class="t">{escape(title)}</div>{sub_html}</div>'
                f'{num_html}{right_html}</div>')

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
    def rows(items: list[str]) -> str:
        """A white list panel (input: row HTML list; output: div.list)."""
        return f'<div class="list">{"".join(items)}</div>'

    @staticmethod
    def button(label: str, style: str = "go") -> str:
        """A full-width button (input: verb label, 'go' | 'plain' | 'danger'; output: button)."""
        return f'<button class="btn {style}">{escape(label)}</button>'

    @classmethod
    def calm(cls, text: str, icon: str = "me") -> str:
        """The quiet promise line — nothing moves by itself, nothing leaves the phone (P-07, P-01)."""
        return f'<p class="calm">{cls.icon(icon, 20)}<span>{escape(text)}</span></p>'

    @classmethod
    def tabs(cls, on: str) -> str:
        """The four places, each a picture and a word (input: 'today'|'jars'|'add'|'me'; output: nav)."""
        items = [("today", "Today", "home"), ("jars", "Jars", "jar"), ("add", "Add", "plus"), ("me", "Me", "me")]
        out = []
        for key, word, ic in items:
            cls_ = "tab" + (" on" if key == on else "") + (" add" if key == "add" else "")
            cur = ' aria-current="page"' if key == on else ""
            out.append(f'<a class="{cls_}" href="#{key}"{cur}><span class="pill">{cls.icon(ic)}</span>{word}</a>')
        return f'<nav class="tabs" aria-label="Main">{"".join(out)}</nav>'

    @classmethod
    def phone(cls, title: str, body: str, tab: str | None, theme: str = "light", where: str = "Only on this phone") -> str:
        """A whole mockup page (input: <title>, body html, current tab or None, theme, status text; output: html doc)."""
        theme_attr = ' data-theme="dark"' if theme == "dark" else ""
        tabs = cls.tabs(tab) if tab else ""
        return (f'<!doctype html><html lang="en-IN"{theme_attr}><head><meta charset="utf-8">'
                f'<meta name="viewport" content="width=360"><title>{escape(title)}</title>'
                f'<link rel="stylesheet" href="../v5-screens.css"></head><body><main class="phone">'
                f'<div class="status"><span>9:41</span><span class="here">{cls.icon("phone", 16)}{escape(where)}</span></div>'
                f'<div class="body">{body}</div>{tabs}</main></body></html>')
