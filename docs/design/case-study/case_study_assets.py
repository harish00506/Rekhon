"""Pictures for the case study, inlined so the document is one file.

Why:  the case study has to travel — emailed, opened by double-click, read on a machine that has
      never seen this repository. A page that references `../redesign-v4/shots/home.png` is not a
      document, it is a view of a working tree. So every picture is encoded into the HTML itself.
What: the encoder. It re-samples each PNG to the width the layout actually displays it at, converts
      it to WebP, and returns a `data:` URI. It also drives headless Chrome, for the one picture
      that is a rendering of another page rather than a file on disk.
Result: a self-contained document of a few megabytes instead of a 60-megabyte one, and the same
      file whether the reader has the repository or not.
Changelog: 2026-10-24 — Created.
"""

from __future__ import annotations

import base64
import shutil
import subprocess
import sys
from pathlib import Path


class ImageBank:
    """Turns a repository-relative image path into an inlined `data:` URI.

    Why:  three sections show the same screen at three sizes, and encoding `home.png` once per
          appearance would triple the document. A bank caches by (path, width) so the gallery
          thumbnail and the hero are each encoded once.
    What: the single place that reads an image file, and the only place that knows about WebP.
    Result: `bank.uri("redesign-v4/shots/home.png", 300)` returns a string an `<img src>` can use.
    Changelog: 2026-10-24 — Created.

    Input:  root — the directory repository-relative paths are resolved against (`docs/design`).
            quality — the WebP quality, 0–100. 80 is where these flat UI renders stop improving.
    Output: no return; `uri()` and `svg()` are the readable surface, `total_bytes` the cost so far.
    """

    def __init__(self, root: Path, quality: int = 80) -> None:
        self.root = root
        self.quality = quality
        self.cache: dict[tuple[str, int], str] = {}
        self.total_bytes = 0
        self.missing: list[str] = []
        self.converter = shutil.which("convert")

    def uri(self, rel: str, width: int) -> str:
        """Encode one image at one display width and return its `data:` URI.

        Why:  a `<img>` in this document needs its bytes, not a path.
        What: resolves the path, converts once, and remembers the result.
        Result: a `data:image/webp;base64,…` string, or an empty string if the file is absent —
                absence is recorded in `missing` rather than raised, so `check()` can report every
                missing picture at once instead of failing on the first.
        Changelog: 2026-10-24 — Created.

        Input:  rel — path relative to `root`, e.g. `redesign-v4/shots/home.png`.
                width — the CSS width the layout gives it, in device-independent pixels. The
                        encoder renders 2× that for a sharp picture on a retina screen.
        Output: str — a data URI, or "" when the source file does not exist.
        """
        key = (rel, width)
        if key in self.cache:
            return self.cache[key]
        src = (self.root / rel).resolve()
        if not src.is_file():
            self.missing.append(rel)
            self.cache[key] = ""
            return ""
        mime, raw = self._encode(src, width * 2)
        self.total_bytes += len(raw)
        uri = f"data:{mime};base64,{base64.b64encode(raw).decode('ascii')}"
        self.cache[key] = uri
        return uri

    def _encode(self, src: Path, pixels: int) -> tuple[str, bytes]:
        """Re-sample one file to a pixel width and return its bytes.

        Why:  the shots are 720px wide and most appear at 150. Shipping the original is 20× the
              bytes for no visible gain, and 34 of them is the difference between a document that
              opens instantly and one that does not.
        What: shells out to ImageMagick. When ImageMagick is absent the original bytes are used
              unchanged, so the builder still produces a correct document on a bare machine.
        Result: a (mime, bytes) pair ready to base64.
        Changelog: 2026-10-24 — Created.

        Input:  src — an existing image file. pixels — the target width in real pixels.
        Output: tuple[str, bytes] — the media type and the encoded image.
        """
        if not self.converter:
            return ("image/png", src.read_bytes())
        done = subprocess.run(
            [self.converter, str(src), "-resize", f"{pixels}x>", "-strip",
             "-quality", str(self.quality), "-define", "webp:method=5", "webp:-"],
            capture_output=True, check=False,
        )
        if done.returncode != 0 or not done.stdout:
            return ("image/png", src.read_bytes())
        return ("image/webp", done.stdout)

    def svg(self, rel: str) -> str:
        """Return an SVG file's own markup, for inlining as an element rather than an image.

        Why:  the flow map is a vector. Inlined as markup it stays sharp at any zoom and in print,
              and it costs a fifth of what the same picture costs as a raster.
        What: reads the file and strips the XML prolog, which is invalid inside an HTML body.
        Result: a `<svg>…</svg>` string, or "" when the file is absent.
        Changelog: 2026-10-24 — Created.

        Input:  rel — path relative to `root`.
        Output: str — SVG markup, or "" if missing (recorded in `missing`).
        """
        src = (self.root / rel).resolve()
        if not src.is_file():
            self.missing.append(rel)
            return ""
        text = src.read_text(encoding="utf-8")
        cut = text.find("<svg")
        self.total_bytes += len(text)
        return text[cut:] if cut >= 0 else text


class PageShot:
    """Renders another HTML page to a PNG, for the one picture that is itself a page.

    Why:  the strongest single image in this case study is the canvas — all 34 screens with all 66
          routes drawn between them. It cannot be a file on disk, because it is generated; and it
          cannot be hand-drawn, because then it could disagree with the edge table. So it is
          photographed.
    What: a thin wrapper over headless Chrome, writing into a caller-supplied directory.
    Result: a PNG path the ImageBank can then inline, or None when Chrome is unavailable.
    Changelog: 2026-10-24 — Created.

    Input:  out_dir — a directory to write into. It is created if absent.
    Output: no return; `capture()` yields a path or None.
    """

    BROWSERS = ("google-chrome", "chromium", "chromium-browser", "google-chrome-stable")

    def __init__(self, out_dir: Path) -> None:
        self.out_dir = out_dir
        self.out_dir.mkdir(parents=True, exist_ok=True)
        self.browser = next((p for p in (shutil.which(b) for b in self.BROWSERS) if p), None)

    def capture(self, page: Path, name: str, size: tuple[int, int], settle_ms: int = 1200) -> Path | None:
        """Photograph one page at one window size.

        Why:  the canvas sizes itself to the window and fits the whole board into it, so the window
              is the composition — a wide one gives the plate this document wants.
        What: runs Chrome once with `--screenshot`, waiting long enough for the page's own layout
              pass (it measures the frames, then fits) to finish.
        Result: the written PNG's path, or None if the browser is missing or wrote nothing.
        Changelog: 2026-10-24 — Created.

        Input:  page — the HTML file to render. name — the output file's stem.
                size — (width, height) of the window, in CSS pixels.
                settle_ms — how long to wait after load before the shot.
        Output: Path | None — the PNG, or None when it could not be produced.
        """
        if not self.browser:
            return None
        out = self.out_dir / f"{name}.png"
        done = subprocess.run(
            [self.browser, "--headless=new", f"--screenshot={out}",
             f"--window-size={size[0]},{size[1]}", "--hide-scrollbars",
             f"--virtual-time-budget={settle_ms}", "--force-device-scale-factor=1",
             "--no-sandbox", "--disable-gpu", page.as_uri()],
            capture_output=True, check=False, timeout=120,
        )
        if not out.is_file():
            print(f"  ! could not photograph {page.name}: {done.stderr.decode()[:200]}", file=sys.stderr)
            return None
        return out
