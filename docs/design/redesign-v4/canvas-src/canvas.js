/*
  canvas.js — the behaviour of the v4 canvas: pan, zoom, select, filter, walk a journey.

  Why:  34 frames and 54 wires on one surface is only useful if a reader can get at one screen's
        connections without reading the other 53. Everything here exists to answer "what reaches
        this, and what does it reach?" by pointing at a frame.
  What: a viewport (pan/zoom/fit/centre), a selection that lights the wires touching one frame and
        sets the rest back, a layers rail, an inspector listing every route in and out, a minimap,
        and a player that walks the ten journeys the flow document names.
  Result: the canvas behaves like the prototype view of a design tool — one surface, every page,
        every connection, and a way to isolate any of it.
  Changelog: 2026-10-24 — Created.

  The page's data (FRAMES, EDGES, GROUPS, JOURNEYS, WORLD) is written in by
  build_v4_canvas.py from the same edge list the flow document draws its map from.
*/
"use strict";

/**
 * The pannable, zoomable surface the frames sit on.
 *
 * Why:    a canvas 6,500px wide cannot be read at 1:1 and cannot be navigated without a way to
 *         fit it, and a wheel-zoom that ignores the pointer feels broken.
 * What:   holds the transform, and is the only thing allowed to write it.
 * Result: `apply()` is the single place the world's transform changes.
 * Input:  the stage and world elements, and the world's size in CSS px.
 * Output: none directly — it mutates the world's transform and emits `moved`.
 */
class Viewport {
  constructor(stage, world, size, onMove) {
    this.stage = stage; this.world = world; this.size = size; this.onMove = onMove;
    this.z = 1; this.x = 0; this.y = 0;
    this.MIN = 0.05; this.MAX = 2.2;
    this.#bindPan(); this.#bindZoom();
  }

  /**
   * The part of the stage not hidden behind the rail or the inspector.
   *
   * Why:    fitting and centring against the full stage puts the content under the two panels.
   * Result: a box in stage coordinates. Input: none. Output: {x, y, w, h}.
   */
  frame() {
    const r = this.stage.getBoundingClientRect();
    const left = document.getElementById("rail").offsetWidth;
    const right = document.getElementById("insp").offsetWidth;
    return { x: left, y: 0, w: Math.max(240, r.width - left - right), h: r.height };
  }

  /**
   * Write the transform and tell the rest of the page.
   *
   * Why:    the wire layer lives inside the world, so it is scaled with it — and a connector that
   *         thins to a third of a pixel at fit zoom is not a connector. The strokes hold their
   *         own weight (`non-scaling-stroke`); the arrowheads, origin dots and labels counter-
   *         scale by `--iz`, which is this method's job to keep at 1/zoom.
   * Result: a wire reads the same at 15% and at 200%. Input/Output: none.
   */
  apply() {
    this.world.style.transform = `translate(${this.x}px,${this.y}px) scale(${this.z})`;
    this.world.style.setProperty("--fz", this.z);
    document.getElementById("wires").style.setProperty("--iz", 1 / this.z);
    document.body.classList.toggle("far", this.z < 0.34);
    this.onMove(this);
  }

  /** Zoom to [z], keeping the world point under the stage point [sx, sy] still. */
  zoomAt(z, sx, sy) {
    z = Math.min(this.MAX, Math.max(this.MIN, z));
    const wx = (sx - this.x) / this.z, wy = (sy - this.y) / this.z;
    this.z = z; this.x = sx - wx * z; this.y = sy - wy * z;
    this.apply();
  }

  /** Zoom by a factor about the centre of the visible box. */
  nudge(factor) {
    const f = this.frame();
    this.zoomAt(this.z * factor, f.x + f.w / 2, f.y + f.h / 2);
  }

  /** Put the world point [wx, wy] in the middle of the visible box, at zoom [z]. */
  centre(wx, wy, z) {
    const f = this.frame();
    this.z = Math.min(this.MAX, Math.max(this.MIN, z === undefined ? this.z : z));
    this.x = f.x + f.w / 2 - wx * this.z;
    this.y = f.y + f.h / 2 - wy * this.z;
    this.apply();
  }

  /** Show the whole world, with a margin. Input: none. Output: none. */
  fit() {
    const f = this.frame();
    const z = Math.min(f.w / this.size.w, f.h / this.size.h) * 0.95;
    this.centre(this.size.w / 2, this.size.h / 2, z);
  }

  /** Fill the visible box with one frame's rectangle. Input: [r] — a world-space rect. */
  fitRect(r, pad = 90) {
    const f = this.frame();
    const z = Math.min(f.w / (r.w + pad * 2), f.h / (r.h + pad * 2));
    this.centre(r.x + r.w / 2, r.y + r.h / 2, Math.min(z, 1));
  }

  #bindPan() {
    let down = false, sx = 0, sy = 0, ox = 0, oy = 0;
    this.stage.addEventListener("pointerdown", (e) => {
      if (e.button !== 0 || e.target.closest(".hit, .grab")) return;
      down = true; sx = e.clientX; sy = e.clientY; ox = this.x; oy = this.y;
      this.stage.classList.add("drag"); this.stage.setPointerCapture(e.pointerId);
    });
    this.stage.addEventListener("pointermove", (e) => {
      if (!down) return;
      this.x = ox + (e.clientX - sx); this.y = oy + (e.clientY - sy); this.apply();
    });
    const up = () => { down = false; this.stage.classList.remove("drag"); };
    this.stage.addEventListener("pointerup", up);
    this.stage.addEventListener("pointercancel", up);
  }

  #bindZoom() {
    this.stage.addEventListener("wheel", (e) => {
      e.preventDefault();
      const r = this.stage.getBoundingClientRect();
      const sx = e.clientX - r.left, sy = e.clientY - r.top;
      if (e.ctrlKey || e.metaKey) {
        this.zoomAt(this.z * Math.exp(-e.deltaY * 0.01), sx, sy);
      } else if (e.shiftKey) {
        this.x -= e.deltaY; this.apply();
      } else {
        this.zoomAt(this.z * Math.exp(-e.deltaY * 0.0022), sx, sy);
      }
    }, { passive: false });
  }
}

/**
 * Which frame is selected, and therefore which wires come forward.
 *
 * Why:    the question a reader has is about one screen at a time; the answer is the subgraph
 *         touching it. Dimming is the cheapest honest way to show that subgraph without hiding
 *         the fact that the rest of the canvas exists.
 * What:   owns the selected key, computes the lit edges and neighbour frames, and tells the rail,
 *         the inspector and the minimap.
 * Result: `select(key)` and `clear()` are the only entry points.
 * Input:  the page's FRAMES/EDGES data and the three views to refresh.
 * Output: none — it writes classes onto the DOM.
 */
class Selection {
  constructor(app) { this.app = app; this.key = null; }

  /**
   * Select one frame, light its wires, and optionally move the camera to it.
   *
   * Result: the selected screen's routes are the only ones at full strength.
   * Input:  [key] — a frame key; [move] — true to centre the camera on it.
   * Output: none.
   */
  select(key, move) {
    if (!FRAMES[key]) return;
    this.key = key;
    document.body.classList.add("focus");
    this.#paint();
    this.app.inspector.showFrame(key);
    if (move) {
      const f = FRAMES[key];
      this.app.view.centre(f.x + f.w / 2, f.y + f.h / 2, Math.max(this.app.view.z, 0.42));
    }
    this.app.minimap.paint();
  }

  /** Drop the selection and put every wire back. Input/Output: none. */
  clear() {
    this.key = null;
    document.body.classList.remove("focus");
    this.#paint();
    this.app.inspector.showHelp();
    this.app.minimap.paint();
  }

  /** Repaint the lit classes from the current selection. Input/Output: none. */
  #paint() {
    const key = this.key;
    const lit = new Set();
    document.querySelectorAll("#wires .edge").forEach((g) => {
      const e = EDGES[+g.dataset.i];
      const on = key !== null && (e.from === key || e.to === key);
      g.classList.toggle("lit", on);
      if (on) { lit.add(e.from); lit.add(e.to); }
    });
    document.querySelectorAll(".frame").forEach((el) => {
      el.classList.toggle("lit", lit.has(el.dataset.key));
      el.classList.toggle("sel", el.dataset.key === key);
    });
    document.querySelectorAll("#rail .it").forEach((el) => {
      el.classList.toggle("sel", el.dataset.key === key);
    });
  }
}

/**
 * Wires the whole page together.
 *
 * Why:    the pieces above are each useful alone and useless unconnected; one object owns the
 *         order they are built in and the events that cross between them.
 * What:   builds the viewport, selection, inspector, minimap and journey player, then binds the
 *         top bar, the rail, the frames, the wires and the keyboard.
 * Result: an opened file lands fitted, with nothing selected and the help showing.
 * Input:  none. Output: none.
 */
class App {
  constructor() {
    this.view = new Viewport(
      document.getElementById("stage"), document.getElementById("world"), WORLD,
      () => { this.minimap.paint(); this.#zoomLabel(); });
    this.sel = new Selection(this);
    this.inspector = new Inspector(this);
    this.minimap = new Minimap(this);
    this.journeys = new JourneyPlayer(this);
    this.#bindBar(); this.#bindRail(); this.#bindWorld(); this.#bindKeys();
    this.inspector.showHelp();
    this.view.fit();
    addEventListener("resize", () => this.minimap.paint());
  }

  #zoomLabel() {
    document.getElementById("zoom").textContent = `${Math.round(this.view.z * 100)}%`;
  }

  #bindBar() {
    document.getElementById("fit").addEventListener("click", () => this.view.fit());
    document.getElementById("one").addEventListener("click", () => this.view.nudge(1 / this.view.z));
    document.getElementById("zin").addEventListener("click", () => this.view.nudge(1.3));
    document.getElementById("zout").addEventListener("click", () => this.view.nudge(1 / 1.3));
    const lab = document.getElementById("labels");
    lab.addEventListener("click", () => {
      lab.classList.toggle("on", document.body.classList.toggle("labels"));
    });
    const wires = document.getElementById("wires");
    document.querySelectorAll("#filter button").forEach((b) => {
      b.addEventListener("click", () => {
        document.querySelectorAll("#filter button").forEach((o) => o.classList.remove("on"));
        b.classList.add("on");
        wires.classList.toggle("hide-prop", b.dataset.f === "drawn");
        wires.classList.toggle("hide-drawn", b.dataset.f === "prop");
      });
    });
    const find = document.getElementById("find");
    find.addEventListener("input", () => {
      const q = find.value.trim().toLowerCase();
      document.querySelectorAll("#rail .it").forEach((el) =>
        el.classList.toggle("off", q !== "" && !el.textContent.toLowerCase().includes(q)));
    });
    find.addEventListener("keydown", (e) => {
      if (e.key !== "Enter") return;
      const hit = document.querySelector("#rail .it:not(.off)");
      if (hit) this.sel.select(hit.dataset.key, true);
    });
  }

  #bindRail() {
    document.getElementById("rail").addEventListener("click", (e) => {
      const it = e.target.closest(".it");
      if (it) this.sel.select(it.dataset.key, true);
    });
  }

  #bindWorld() {
    const world = document.getElementById("world");
    world.addEventListener("click", (e) => {
      const hit = e.target.closest(".hit");
      if (hit) { this.sel.select(hit.parentElement.parentElement.dataset.key, false); return; }
      const grab = e.target.closest(".grab");
      if (grab) this.sel.select(EDGES[+grab.parentElement.dataset.i].from, false);
    });
    world.addEventListener("dblclick", (e) => {
      const hit = e.target.closest(".hit");
      if (hit) this.view.fitRect(FRAMES[hit.parentElement.parentElement.dataset.key]);
    });
    document.getElementById("stage").addEventListener("click", (e) => {
      if (e.target.id === "stage" || e.target.id === "world") this.sel.clear();
    });
    document.querySelectorAll("#wires .edge").forEach((g) => {
      g.addEventListener("pointerenter", () => {
        if (!document.body.classList.contains("focus")) g.classList.add("lit");
      });
      g.addEventListener("pointerleave", () => {
        if (!document.body.classList.contains("focus")) g.classList.remove("lit");
      });
    });
  }

  #bindKeys() {
    addEventListener("keydown", (e) => {
      if (e.target.tagName === "INPUT" || e.target.tagName === "SELECT") return;
      const map = {
        f: () => this.view.fit(), 1: () => this.view.nudge(1 / this.view.z),
        l: () => document.getElementById("labels").click(),
        Escape: () => { this.journeys.pick.value = ""; this.journeys.load(""); },
        ArrowRight: () => this.journeys.step(1), ArrowLeft: () => this.journeys.step(-1),
        "=": () => this.view.nudge(1.3), "+": () => this.view.nudge(1.3),
        "-": () => this.view.nudge(1 / 1.3),
      };
      const fn = map[e.key] || map[e.key.toLowerCase()];
      if (fn) { e.preventDefault(); fn(); }
    });
  }
}

/* Exposed so the canvas can be driven from the console, and so a headless browser can check
   that selecting a frame really does light its wires rather than only looking as if it might. */
window.app = new App();
