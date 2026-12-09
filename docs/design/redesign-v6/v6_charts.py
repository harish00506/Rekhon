"""The seven chart forms v6 allows, as inline SVG plus HTML labels.

Why:  v5 removed nearly every chart; the feedback was that graphs help in some places. NOTES.md
      names those places and the one form each gets. Holding the forms here keeps the dataviz mark specs
      (2px lines, ≤24px bars, 4px data-ends, 2px surface gaps, a legend for two or more series, text
      never in a series colour) true on every screen without repeating them.
What: `Charts` — pace line, bullet bar, segmented bar, ranked bars, a pair of bars, in/out bars by
      date, a single line, and a meter. Every label is HTML (`.axis`, `.legend`), not SVG text, so the
      browser measures its size and contrast like any other text.
Result: each method returns one `<figure class="chart">` with an accessible name (`aria-label`) that
        says what the picture says, so the answer survives a screen reader and a failed render.
Changelog: 2026-10-31 — Created.
"""
from html import escape


class Charts:
    """Builders for v6's charts.

    Why: one place owns chart geometry and marks.
    What: static methods; numbers in, HTML out. Values are fractions or plain numbers already computed
          by an engine (P-03); nothing here rounds or derives money.
    Result: a chart fragment to drop inside an answer card or after it.
    Changelog: 2026-10-31 — Created.
    Input: per method.
    Output: str — html.
    """

    W, H = 300, 96   # the plot's own coordinate box; the SVG scales to the card's width

    @staticmethod
    def _fig(label: str, svg: str, below: str = "", cls: str = "") -> str:
        """Wrap a chart (input: accessible sentence, svg, html under it, extra class; output: figure)."""
        return (f'<figure class="chart {cls}" role="img" aria-label="{escape(label)}">{svg}{below}</figure>')

    @staticmethod
    def legend(items: list[tuple[str, str, str]]) -> str:
        """A legend: a coloured key then ink text (input: [(kind, style 'line'|'ref'|'box', html text)]; output: div)."""
        keys = {"line": '<i class="lk line"></i>', "ref": '<i class="lk ref"></i>', "box": '<i class="lk box"></i>'}
        return '<div class="legend">' + "".join(
            f'<span class="k-{k}">{keys[s]}<span>{t}</span></span>' for k, s, t in items) + "</div>"

    @staticmethod
    def axis(labels: list[str]) -> str:
        """An x-axis row, spread edge to edge (input: label strings; output: div.axis)."""
        return '<div class="axis">' + "".join(f"<span>{escape(t)}</span>" for t in labels) + "</div>"

    @classmethod
    def pace(cls, spent: float, plan: float, day: int, days: int, legend: list, axis: list, label: str) -> str:
        """Spending so far against an even pace for the month (Copilot's dashboard form; RESEARCH.md).

        Input: spent and plan in the same unit, today's day number, days in the month, legend items,
               axis labels, accessible sentence.
        Output: figure.chart.
        Note: the mockup has two fixture points (start, today), so the spent line is straight between them;
              the app draws the engine's daily series.
        """
        w, h, top = cls.W, cls.H, 6
        y = lambda v: h - (v / plan) * (h - top)
        x = day / days * w
        svg = (f'<svg viewBox="0 0 {w} {h}" preserveAspectRatio="none" aria-hidden="true">'
               f'<line x1="0" y1="{h - .5}" x2="{w}" y2="{h - .5}" class="base"/>'
               f'<line x1="0" y1="{h}" x2="{w}" y2="{y(plan):.1f}" class="ref"/>'
               f'<polygon points="0,{h} {x:.1f},{y(spent):.1f} {x:.1f},{h}" class="wash k-spend"/>'
               f'<line x1="0" y1="{h}" x2="{x:.1f}" y2="{y(spent):.1f}" class="series k-spend"/>'
               f'<line x1="{x:.1f}" y1="0" x2="{x:.1f}" y2="{h}" class="today"/></svg>'
               f'<span class="dot k-spend" style="left:{x / w * 100:.1f}%;top:{y(spent) / h * 100:.1f}%"></span>')
        return cls._fig(label, f'<div class="plot">{svg}</div>', cls.legend(legend) + cls.axis(axis))

    @staticmethod
    def bullet(kind: str, filled: float, mark: float | None = None, ahead: float | None = None, label: str = "") -> str:
        """A bullet bar: the level now, a "should be here today" tick, and an optional faded run to month end.

        Input: bucket kind, filled share 0–1, today-mark share 0–1 or None, projected share (may exceed 1)
               or None, accessible sentence.
        Output: div.bullet. A projection past 1 draws to the end and the track turns to the over state.
        """
        f = max(0.0, min(1.0, filled))
        over = ahead is not None and ahead > 1
        run = "" if ahead is None else f'<em style="left:{f * 100:.0f}%;width:{(min(ahead, 1) - f) * 100:.0f}%"></em>'
        tick = "" if mark is None else f'<b style="left:{mark * 100:.0f}%"></b>'
        return (f'<div class="bullet k-{kind}{" over" if over else ""}" role="img" aria-label="{escape(label)}">'
                f'<i style="width:{f * 100:.0f}%"></i>{run}{tick}</div>')

    @classmethod
    def segments(cls, parts: list[tuple[str, float, str]], label: str, marker: tuple[float, str] | None = None) -> str:
        """One whole split into parts — a 28px segmented bar; each share is printed in the legend.

        Input: [(name, share 0–1, kind)], accessible sentence, optional (position 0–1, words) for a limit line.
        Output: figure.chart.segbar, with a legend naming the parts in order.
        """
        # shares go in the legend, not inside the blocks: white or black ink on these four hues cannot
        # reach 4.5:1 on all of them, and a label that fails contrast is worse than none
        blocks = "".join(f'<span class="seg k-{k}" style="flex:{s:.4f}"></span>' for _, s, k in parts if s > 0)
        lim = "" if marker is None else (f'<b class="limit" style="left:{marker[0] * 100:.0f}%"></b>')
        note = "" if marker is None else f'<div class="axis one"><span>{escape(marker[1])}</span></div>'
        legend = cls.legend([(k, "box", f"{escape(n)} <b>{round(s * 100)}%</b>") for n, s, k in parts])
        return cls._fig(label, f'<div class="segs">{blocks}{lim}</div>', legend + note, "segbar")

    @staticmethod
    def ranked(items: list[tuple[str, str, float, str]], label: str) -> str:
        """Horizontal bars, largest first, one hue (ranking — RESEARCH.md: bars beat donuts at ranking).

        Input: [(name, value text, share of the largest 0–1, subline)], accessible sentence.
        Output: figure.chart.ranked.
        """
        rows = "".join(f'<div class="rk"><div class="rk-t"><span class="t">{escape(n)}</span><span class="v">{escape(v)}</span></div>'
                       f'<div class="rk-bar"><i style="width:{s * 100:.0f}%"></i></div>'
                       + (f'<div class="s">{escape(sub)}</div>' if sub else "") + "</div>" for n, v, s, sub in items)
        return f'<figure class="chart ranked" role="img" aria-label="{escape(label)}">{rows}</figure>'

    @staticmethod
    def pair(a: tuple[str, str, float, str], b: tuple[str, str, float, str], label: str) -> str:
        """Two options as two columns on one axis, value on each cap.

        Input: two (name, value text, height share of the larger 0–1, kind), accessible sentence.
        Output: figure.chart.pair.
        """
        col = lambda n, v, s, k: (f'<div class="col"><span class="v">{escape(v)}</span>'
                                  f'<i class="k-{k}" style="height:{s * 100:.0f}%"></i><span class="n">{escape(n)}</span></div>')
        return f'<figure class="chart pairbars" role="img" aria-label="{escape(label)}">{col(*a)}{col(*b)}</figure>'

    @staticmethod
    def flow(items: list[tuple[str, float]], label: str, tips: dict[int, str] | None = None) -> str:
        """Money in above a zero line, money out below it, in date order.

        Input: [(date label, signed share of the largest amount, -1–1)], accessible sentence, and optional
               value labels by column index (dataviz: label the extremes, never every bar).
        Output: figure.chart.flow. In is green with a + in the label row; out is ink (quiet polarity).
        """
        # one scale for in and out: each half is only as tall as its own largest bar, so no half is left empty
        px = 60                                     # height of a bar whose share is 1
        top = max([v for _, v in items if v > 0], default=0)
        bot = max([-v for _, v in items if v < 0], default=0)
        tips = tips or {}
        room = 20                                   # one label's height, kept in every column so the zero line stays straight
        up_h = top * px + (room if any(items[i][1] > 0 for i in tips) else 0)
        dn_h = bot * px + (room if any(items[i][1] < 0 for i in tips) else 0)
        bar = lambda share: f'<i style="height:{share * px:.0f}px"></i>' if share > 0 else ""
        tip = lambda i: f'<b class="tip">{escape(tips[i])}</b>' if i in tips else ""
        cols = "".join(f'<div class="fc"><div class="up" style="height:{up_h:.0f}px">{tip(i) if v > 0 else ""}{bar(v)}</div>'
                       f'<div class="dn" style="height:{dn_h:.0f}px">{bar(-v)}{tip(i) if v < 0 else ""}</div>'
                       f'<span>{escape(d)}</span></div>' for i, (d, v) in enumerate(items))
        return f'<figure class="chart flow" role="img" aria-label="{escape(label)}">{cols}</figure>'

    @classmethod
    def line(cls, series: list[list[float]], kinds: list[str], label: str, legend: list | None = None,
             axis: list | None = None, target: float | None = None, lo: float = 0.0, hi: float = 1.0) -> str:
        """One or two lines over time; the last point of the first series is marked (today, or arrival).

        Input: series as lists of y values (same unit), one bucket kind per series, accessible sentence,
               legend items (required for two series), axis labels, an optional target value drawn as a
               reference line, and the y range lo–hi. Each series spreads evenly across the full width;
               pass None-free lists.
        Output: figure.chart.
        """
        w, h = cls.W, cls.H
        y = lambda v: h - 4 - (v - lo) / (hi - lo) * (h - 10)
        out = [f'<line x1="0" y1="{h - .5}" x2="{w}" y2="{h - .5}" class="base"/>']
        if target is not None:
            out.append(f'<line x1="0" y1="{y(target):.1f}" x2="{w}" y2="{y(target):.1f}" class="ref"/>')
        dots = []
        for s, k in zip(series, kinds):
            n = len(s) - 1
            pts = [(i / n * w, y(v)) for i, v in enumerate(s)]
            out.append(f'<polyline points="{" ".join(f"{a:.1f},{b:.1f}" for a, b in pts)}" class="series k-{k}"/>')
            if not dots:      # only the first series' end is marked; a second end-dot would cover it
                dots.append(f'<span class="dot k-{k}" style="left:{pts[-1][0] / w * 100:.1f}%;top:{pts[-1][1] / h * 100:.1f}%"></span>')
        svg = f'<svg viewBox="0 0 {w} {h}" preserveAspectRatio="none" aria-hidden="true">{"".join(out)}</svg>'
        below = (cls.legend(legend) if legend else "") + (cls.axis(axis) if axis else "")
        return cls._fig(label, f'<div class="plot">{svg}{"".join(dots)}</div>', below)

    @staticmethod
    def meter(kind: str, share: float, label: str) -> str:
        """How much of a limit is used: one bar, track a lighter step of the same hue (input: kind, 0–1, sentence)."""
        return (f'<div class="bullet meter k-{kind}" role="img" aria-label="{escape(label)}">'
                f'<i style="width:{max(0, min(1, share)) * 100:.0f}%"></i></div>')
