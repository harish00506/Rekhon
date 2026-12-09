"""Tests for build_v6_single.py: the rules that keep the single HTML file standing alone.

Why:  the file's whole promise is that it needs nothing beside it, so a surviving local path must fail.
What: plain `unittest` with a fake encoder, so no ImageMagick or files are needed, except one real-encoder test
      that is skipped where ImageMagick is missing.
Result: `python3 -m unittest test_v6_single` passes, or names what broke.
Changelog: 2026-11-07 — Created.
Input: none.
Output: unittest results.
"""
import shutil
import subprocess
import tempfile
import unittest
from pathlib import Path

from build_v6_single import LARGE_PX, SMALL_PX, Encoder, SinglePage


class FakeEncoder:
    """Stands in for Encoder and records the requested picture widths.

    Why: the markup rules should test without real files. What: returns fixed data URIs. Result: `widths` fills up.
    Changelog: 2026-11-07 — Created. Input: none. Output: data URI strings.
    """

    def __init__(self):
        self.widths = {}

    def picture(self, src, width):
        """A fixed picture URI (input: path, width; output: str)."""
        self.widths[src] = width
        return "data:image/webp;base64,AA"

    def size(self, src, width):
        """A fixed size (input: path, width; output: (w, h))."""
        return width, width * 2

    def font(self, src):
        """A fixed font URI (input: path; output: str)."""
        return "data:font/woff2;base64,AA"


DOC = ('<!doctype html><html><head><link rel="stylesheet" href="v6-doc.css"></head><body>'
       '<section class="cover flow"><h1>Cover</h1></section>'
       '<section><h2>Front</h2><table><tr><td>x</td></tr></table></section>'
       '<section class="screen"><h2>1 · Lock &amp; key</h2><div class="pics">'
       '<figure class="sm"><img src="a.png"><figcaption>v5</figcaption></figure>'
       '<figure class="lg"><img src="b.png"><figcaption>v6 — "Is it you?"</figcaption></figure></div></section>'
       '</body></html>')


class SinglePageTest(unittest.TestCase):
    """The page's assembly rules.

    Why: each rule is what makes the file usable alone. What: builds a tiny document. Result: pass or a named failure.
    Changelog: 2026-11-07 — Created. Input: none. Output: unittest results.
    """

    def setUp(self):
        self.encoder = FakeEncoder()
        self.page = SinglePage(DOC, "@font-face{src:url(fonts/r.woff2)}", self.encoder)

    def test_no_local_references_survive(self):
        out = self.page.html()
        self.assertNotIn("v6-doc.css", out)
        self.assertNotIn(".png", out)
        self.assertNotIn("fonts/r.woff2", out)

    def test_widths_follow_figure_size(self):
        self.page.html()
        self.assertEqual(self.encoder.widths, {"a.png": SMALL_PX, "b.png": LARGE_PX})

    def test_alt_text_names_screen_and_caption_and_is_escaped(self):
        out = self.page.html()
        self.assertIn('alt="1 · Lock &amp; key: v5"', out)
        self.assertIn('alt="1 · Lock &amp; key: v6 — &quot;Is it you?&quot;"', out)

    def test_pictures_reserve_their_space_so_jumps_land_correctly(self):
        self.assertIn(f'width="{SMALL_PX}" height="{SMALL_PX * 2}"', self.page.html())

    def test_contents_link_every_headed_section_and_mark_screens(self):
        out = self.page.html()
        self.assertIn('<section id="s1"><h2>Front</h2>', out)
        self.assertIn('<section id="s2" class="screen">', out)
        self.assertIn('<li><a href="#s1">Front</a></li>', out)
        self.assertIn('<li class=sc><a href="#s2">', out)

    def test_cover_without_h2_is_not_listed(self):
        _, entries = SinglePage.anchors('<section class="cover flow"><h1>Cover</h1></section>')
        self.assertEqual(entries, [])

    def test_tables_are_wrapped_so_the_page_cannot_scroll_sideways(self):
        self.assertIn('<div class="tw"><table>', self.page.html())

    def test_verify_refuses_each_kind_of_local_reference(self):
        for bad in ('<img src="a.png">', '<a href="v6.html">x</a>', "<style>a{background:url(b.png)}</style>"):
            with self.assertRaises(ValueError):
                SinglePage.verify(bad)

    def test_verify_allows_data_anchors_and_web_links(self):
        SinglePage.verify('<img src="data:image/webp;base64,AA"><a href="#s1"></a><a href="https://x.y">x</a>')

    def test_empty_document_still_builds(self):
        out = SinglePage("<body></body></html>", "", self.encoder).html()
        self.assertIn("<main></main>", out)

    def test_figure_without_caption_is_refused_rather_than_shipped_broken(self):
        with self.assertRaises(ValueError):
            SinglePage('<body><section><h2>A</h2><figure class="sm"><img src="a.png"></figure></section></body>', "", self.encoder).html()


class EncoderTest(unittest.TestCase):
    """The real encoder.

    Why: the fake cannot prove the file reading works. What: encodes temp files. Result: pass or a named failure.
    Changelog: 2026-11-07 — Created. Input: none. Output: unittest results.
    """

    def test_font_is_a_data_uri(self):
        with tempfile.TemporaryDirectory() as d:
            (Path(d) / "f.woff2").write_bytes(b"x")
            self.assertEqual(Encoder(Path(d)).font("f.woff2"), "data:font/woff2;base64,eA==")

    def test_missing_font_raises(self):
        with tempfile.TemporaryDirectory() as d, self.assertRaises(FileNotFoundError):
            Encoder(Path(d)).font("nope.woff2")

    @unittest.skipUnless(shutil.which("identify"), "ImageMagick not installed")
    def test_size_scales_down_but_never_up(self):
        with tempfile.TemporaryDirectory() as d:
            subprocess.run(["convert", "-size", "100x200", "xc:white", str(Path(d) / "p.png")], check=True)
            self.assertEqual(Encoder(Path(d)).size("p.png", 50), (50, 100))
            self.assertEqual(Encoder(Path(d)).size("p.png", 400), (100, 200))

    @unittest.skipUnless(shutil.which("convert"), "ImageMagick not installed")
    def test_missing_picture_raises(self):
        with tempfile.TemporaryDirectory() as d, self.assertRaises(Exception):
            Encoder(Path(d)).picture("nope.png", 100)


if __name__ == "__main__":
    unittest.main()
