"""Turn v6.html into one self-contained HTML file: ../AI_Personal_CFO_v6.html.

Why:  v6.html needs a stylesheet, fonts and 118 pictures from five folders, so it breaks the moment it is
      moved. One file can be emailed, or opened offline, with nothing beside it.
What: `SinglePage(source, encode).html()` embeds the pictures and fonts, adds a contents menu, and swaps the
      A4 stylesheet for v6-single.css. It reads the document build_v6.py wrote, so it says what the PDF says.
Result: the file, or an error naming whatever could not be embedded. Nothing is written with a missing picture.
Changelog: 2026-11-07 — Created from the earlier web edition's throwaway script.
Input: none on the command line; reads v6.html, v6-single.css and fonts/ beside this file.
Output: ../AI_Personal_CFO_v6.html.
"""
import base64
import html
import re
import subprocess
from collections.abc import Callable
from pathlib import Path

HERE = Path(__file__).resolve().parent
OUT = HERE.parent / "AI_Personal_CFO_v6.html"
LARGE_PX = 640   # the v6 render, shown at up to 320 CSS px, so sharp on a 2x screen
SMALL_PX = 400   # the v1 and v5 comparison pictures, shown at up to 200 CSS px
SCRIPT = """<script>
(function () {
  var menu = document.querySelector("details.toc"), wide = window.matchMedia("(min-width: 1100px)");
  function fit() { menu.open = wide.matches; }
  fit();
  wide.addEventListener("change", fit);
  menu.addEventListener("click", function (e) { if (e.target.tagName === "A" && !wide.matches) { menu.open = false; } });
})();
</script>"""


class Encoder:
    """Turns local files into data URIs.

    Why: the file must carry its own pictures and fonts, and full-size PNGs would make it needlessly heavy.
    What: the file-reading half of the build, kept apart from SinglePage so the markup rules test without files.
    Result: a data URI string, or an exception if the file or ImageMagick fails.
    Changelog: 2026-11-07 — Created.
    Input: root (Path) — the folder relative paths start from.
    Output: per method.
    """

    def __init__(self, root: Path):
        self.root = root

    def picture(self, src: str, width: int) -> str:
        """A picture as a WebP data URI, never enlarged (input: relative path, max px width; output: str)."""
        done = subprocess.run(["convert", str(self.root / src), "-resize", f"{width}x>", "-quality", "74", "webp:-"],
                              capture_output=True, check=True)
        return "data:image/webp;base64," + base64.b64encode(done.stdout).decode()

    def size(self, src: str, width: int) -> tuple[int, int]:
        """The px size picture() produces, so the page can reserve its space (input: as picture(); output: (w, h))."""
        done = subprocess.run(["identify", "-format", "%w %h", str(self.root / src)], capture_output=True, check=True, text=True)
        real_w, real_h = map(int, done.stdout.split())
        shown = min(width, real_w)
        return shown, round(real_h * shown / real_w)

    def font(self, src: str) -> str:
        """A font as a WOFF2 data URI (input: relative path; output: str)."""
        return "data:font/woff2;base64," + base64.b64encode((self.root / src).read_bytes()).decode()


class SinglePage:
    """Builds the single HTML page from the printed document's source.

    Why: one owner for each change the document needs before it can stand alone.
    What: pictures, section anchors, the contents menu, table wrappers and the final assembly.
    Result: `html()` returns the whole page; ValueError if a local reference survives.
    Changelog: 2026-11-07 — Created.
    Input: source (str, the v6.html text), css (str, v6-single.css text), encoder (object with picture() and font()).
    Output: per method.
    """

    def __init__(self, source: str, css: str, encoder):
        self.source = source
        self.css = css
        self.encoder = encoder

    def body(self) -> str:
        """The document's body without its head (output: html str)."""
        return re.sub(r"^.*?<body>", "", self.source, flags=re.S).replace("</body></html>", "")

    @staticmethod
    def plain(fragment: str) -> str:
        """Markup reduced to text, safe to reuse in an attribute (input: html; output: escaped text)."""
        return html.escape(html.unescape(re.sub(r"<[^>]+>", "", fragment)), quote=True)

    def _figures(self, section: str, title: str) -> str:
        """Embed one section's pictures, with alt text from their captions (input: html, plain title; output: html)."""
        def swap(m: re.Match) -> str:
            size, src, caption = m.group(1), m.group(2), m.group(3)
            width = LARGE_PX if size == "lg" else SMALL_PX
            alt = f"{title}: {self.plain(caption)}"
            w, h = self.encoder.size(src, width)   # without these, lazy pictures push contents-link targets off screen
            return (f'<figure class="{size}"><img loading="lazy" width="{w}" height="{h}" alt="{alt}" '
                    f'src="{self.encoder.picture(src, width)}">'
                    f"<figcaption>{caption}</figcaption></figure>")
        return re.sub(r'<figure class="(sm|lg)"><img src="([^"]+)"><figcaption>(.*?)</figcaption></figure>', swap, section)

    def pictures(self, body: str) -> str:
        """Embed every section's pictures (input: html; output: html)."""
        parts = re.split(r"(?=<section)", body)
        return "".join(self._figures(p, self.title(p)) for p in parts)

    @classmethod
    def title(cls, section: str) -> str:
        """A section's heading as plain text, '' if it has none (input: html; output: str)."""
        m = re.search(r"<h2>(.*?)</h2>", section)
        return cls.plain(m.group(1)) if m else ""

    @staticmethod
    def anchors(body: str) -> tuple[str, list[tuple[str, str, bool]]]:
        """Give each headed section an id (input: html; output: html, [(id, heading html, is a screen)])."""
        found: list[tuple[str, str, bool]] = []

        def tag(m: re.Match) -> str:
            attrs = m.group(1) or ""
            found.append((f"s{len(found) + 1}", m.group(2), 'class="screen"' in attrs))
            return f'<section id="{found[-1][0]}"{attrs}><h2>{m.group(2)}</h2>'
        return re.sub(r"<section( class=\"[^\"]*\")?><h2>(.*?)</h2>", tag, body), found

    @staticmethod
    def contents(entries: list[tuple[str, str, bool]]) -> str:
        """The contents menu (input: anchors() entries; output: html)."""
        items = "".join(f'<li{" class=sc" if screen else ""}><a href="#{i}">{text}</a></li>' for i, text, screen in entries)
        return f'<details class="toc"><summary>Contents</summary><nav aria-label="Contents"><ol>{items}</ol></nav></details>'

    def styles(self) -> str:
        """The stylesheet with its fonts embedded (output: css str)."""
        return re.sub(r"url\((fonts/[^)]+)\)", lambda m: f"url({self.encoder.font(m.group(1))})", self.css)

    @staticmethod
    def verify(page: str) -> None:
        """Refuse a page that still needs another file (input: html; raises ValueError naming the references)."""
        bad = [r for r in re.findall(r'(?:src|href)="([^"]+)"|url\(([^)]+)\)', page)
               for r in r if r and not r.startswith(("data:", "#", "http://", "https://"))]
        if bad:
            raise ValueError(f"not self-contained: {bad[:5]}")

    def html(self) -> str:
        """The whole page, verified (output: html str)."""
        body = self.body().replace("<table", '<div class="tw"><table').replace("</table>", "</table></div>")
        body, entries = self.anchors(self.pictures(body))
        page = ('<!doctype html><html lang="en"><head><meta charset="utf-8">'
                '<meta name="viewport" content="width=device-width, initial-scale=1">'
                f"<title>AI Personal CFO v6</title><style>{self.styles()}</style></head>"
                f'<body><div class="layout">{self.contents(entries)}<main>{body}</main></div>{SCRIPT}</body></html>')
        self.verify(page)
        return page


def write() -> Path:
    """Build and write the file (output: its Path)."""
    page = SinglePage((HERE / "v6.html").read_text(), (HERE / "v6-single.css").read_text(), Encoder(HERE)).html()
    OUT.write_text(page)
    return OUT


if __name__ == "__main__":
    path = write()
    print(f"{path.name}: {path.stat().st_size / 1e6:.1f} MB")
