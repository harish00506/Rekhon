/*
  panels.js — the three panels beside the canvas: the inspector, the minimap, the journey player.

  Why:  the canvas itself only has to move and highlight; naming the routes, saying where the
        camera is, and walking a journey are three separate jobs, and keeping them here leaves
        canvas.js to the surface and its selection. Splitting them also keeps both files inside
        this project's 500-line limit, which one file holding all six classes was not.
  What: `Inspector` (every way in and out of the selected screen, plus the standing help),
        `Minimap` (the whole canvas small, and where the viewport is in it), and `JourneyPlayer`
        (the ten journeys from the flow document, walked across the frames).
  Result: three classes, each taking the app and writing into its own element.
  Changelog: 2026-10-24 — Split out of canvas.js.

  Inlined before canvas.js, which constructs all three.
*/
"use strict";

/**
 * The panel that names every way in and out of the selected screen.
 *
 * Why:    a wire tells you two screens connect; only its label tells you what the user tapped,
 *         and whether v4 drew that element or this document proposed it.
 * What:   renders the selected frame's incoming and outgoing edges as clickable rows, or the
 *         help text when nothing is selected, or a journey's steps while one is playing.
 * Result: every one of the 54 routes is readable from the canvas without opening the PDF.
 * Input:  the app, for navigation out of a row.
 * Output: none — it writes HTML into #insp.
 */
class Inspector {
  constructor(app) { this.app = app; this.el = document.getElementById("insp"); this.#bind(); }

  /** Render one screen's routes. Input: [key] — the frame key. Output: none. */
  showFrame(key) {
    const f = FRAMES[key];
    const out = EDGES.filter((e) => e.from === key);
    const inn = EDGES.filter((e) => e.to === key);
    const rows = (list, dir) => list.length
      ? list.map((e) => {
          const other = FRAMES[dir === "out" ? e.to : e.from];
          return `<div class="rt${e.drawn ? "" : " prop"}" data-go="${dir === "out" ? e.to : e.from}">
            <div class="nm">${dir === "out" ? "&rarr;" : "&larr;"} ${other.title}
              ${e.drawn ? "" : "<s>&middot; proposed</s>"}</div>
            <div class="tap">${e.tap}</div></div>`;
        }).join("")
      : `<div class="none">nothing &mdash; this screen is a leaf</div>`;
    this.el.innerHTML = `<div class="pad"><h2>${f.title}</h2>
      <div class="where">${f.where}</div></div>
      <h4>Goes to &middot; ${out.length}</h4>${rows(out, "out")}
      <h4>Reached from &middot; ${inn.length}</h4>${rows(inn, "in")}`;
  }

  /** Render the standing help when nothing is selected. Input/Output: none. */
  showHelp() {
    this.el.innerHTML = `<div class="pad">
      <h2>${COUNTS.screens} screens, ${COUNTS.edges} routes</h2>
      <div class="where">${COUNTS.drawn} drawn by a v4 mockup &middot;
        ${COUNTS.proposed} proposed by the flow document</div>
      <h4>How to read this</h4>
      <div class="hint">
        <p><b>Click any frame</b> &mdash; or any wire &mdash; and the canvas keeps only the routes
        that touch it. The panel then names what the user taps to travel each one.</p>
        <p><b>A solid wire</b> is an affordance a v4 mockup actually draws. <b>A dashed one</b> is a
        route the flow states and no mockup has drawn yet &mdash; ${COUNTS.proposed} of the
        ${COUNTS.edges}. Filter to those and the canvas shows what the design still owes.</p>
        <p><b>Walk a journey</b> from the bar to step through one of the ten the document names.</p>
      </div>
      <h4>Controls</h4>
      <div class="hint">
        <p><span class="key">drag</span> pan &middot; <span class="key">wheel</span> zoom &middot;
        <span class="key">shift</span>+wheel pan sideways</p>
        <p><span class="key">F</span> fit all &middot; <span class="key">1</span> actual size &middot;
        <span class="key">L</span> all labels &middot; <span class="key">Esc</span> deselect</p>
        <p><span class="key">double-click</span> a frame to fill the view with it.</p>
      </div></div>`;
  }

  /**
   * Render a journey's steps while the player is on one.
   *
   * Why:    a journey is only interesting if the panel says which of its steps the design has
   *         actually drawn a route for — that is the gap the flow document is arguing about.
   * Result: the step list, with the one the camera is on marked. Input: [j] — a journey; [at] —
   *         the current step index, or -1 before stepping starts. Output: none.
   */
  showJourney(j, at) {
    const steps = j.steps.map((k, i) =>
      `<div class="rt${i === at ? " cur" : ""}" data-go="${k}">
        <div class="nm">${i + 1}. ${FRAMES[k].title}</div></div>`).join("");
    const gaps = j.missing === 0 ? "every step follows an arrow in the flow"
      : j.missing === 1 ? "1 step the flow has no arrow for"
      : `${j.missing} steps the flow has no arrow for`;
    this.el.innerHTML = `<div class="pad"><h2>${j.title}</h2>
      <div class="where">${j.steps.length} screens &middot; ${gaps}</div></div>
      <h4>The steps</h4>${steps}
      <div class="pad"><h4>What it is</h4><div class="jp">${j.prose}</div></div>`;
  }

  #bind() {
    this.el.addEventListener("click", (e) => {
      const row = e.target.closest("[data-go]");
      if (row) this.app.sel.select(row.dataset.go, true);
    });
  }
}

/**
 * The bottom-left map of the whole canvas, and where the camera is in it.
 *
 * Why:    at a zoom where a frame is readable, nothing on screen says which of eight groups you
 *         are in. A minimap is the standard answer and costs one rectangle per frame.
 * What:   one div per frame, scaled down, plus a viewport box, and a click that re-centres.
 * Result: the reader can always get back.
 * Input:  the app. Output: none — it writes into #map.
 */
class Minimap {
  constructor(app) {
    this.app = app;
    this.el = document.getElementById("map");
    this.in = this.el.querySelector(".in");
    this.ratio = 198 / WORLD.w;
    this.in.style.height = `${WORLD.h * this.ratio}px`;
    this.in.innerHTML = Object.entries(FRAMES).map(([k, f]) =>
      `<div class="mf" data-key="${k}" style="left:${f.x * this.ratio}px;top:${f.y * this.ratio}px;` +
      `width:${Math.max(2, f.w * this.ratio)}px;height:${Math.max(2, f.h * this.ratio)}px"></div>`
    ).join("") + `<div class="vp"></div>`;
    this.vp = this.in.querySelector(".vp");
    this.el.addEventListener("pointerdown", (e) => {
      const r = this.in.getBoundingClientRect();
      this.app.view.centre((e.clientX - r.left) / this.ratio, (e.clientY - r.top) / this.ratio);
    });
  }

  /** Redraw the viewport box and the selected frame's tint. Input/Output: none. */
  paint() {
    const v = this.app.view, f = v.frame();
    Object.assign(this.vp.style, {
      left: `${((f.x - v.x) / v.z) * this.ratio}px`,
      top: `${((f.y - v.y) / v.z) * this.ratio}px`,
      width: `${(f.w / v.z) * this.ratio}px`,
      height: `${(f.h / v.z) * this.ratio}px`,
    });
    this.in.querySelectorAll(".mf").forEach((el) =>
      el.classList.toggle("sel", el.dataset.key === this.app.sel.key));
  }
}

/**
 * Walks the ten journeys from the flow document across the canvas.
 *
 * Why:    the flow document prints each journey as a strip of screenshots, which shows the order
 *         and hides the route. On the canvas the same journey can be drawn as a path, so the
 *         reader sees how far across the app it travels.
 * What:   numbers the frames in a journey, lights only the wires between consecutive steps, and
 *         steps the camera through them.
 * Result: a journey is a highlighted path, not a list.
 * Input:  the app. Output: none.
 */
class JourneyPlayer {
  constructor(app) {
    this.app = app; this.j = null; this.at = -1;
    this.pick = document.getElementById("jpick");
    this.pick.innerHTML = `<option value="">Walk a journey&hellip;</option>` +
      JOURNEYS.map((j, i) => `<option value="${i}">${j.title}</option>`).join("");
    this.pick.addEventListener("change", () => this.load(this.pick.value));
    document.getElementById("jprev").addEventListener("click", () => this.step(-1));
    document.getElementById("jnext").addEventListener("click", () => this.step(1));
  }

  /** Start a journey, or stop if [v] is empty. Input: [v] — the index as a string. Output: none. */
  load(v) {
    document.querySelectorAll(".frame.step").forEach((el) => {
      el.classList.remove("step");
      el.querySelector(".num").textContent = "";
    });
    if (v === "") { this.j = null; this.at = -1; this.app.sel.clear(); return; }
    this.j = JOURNEYS[+v]; this.at = -1;
    this.j.steps.forEach((k, i) => {
      const el = document.getElementById(`f-${k}`);
      el.classList.add("step");
      el.querySelector(".num").textContent = i + 1;
    });
    document.body.classList.add("focus");
    document.querySelectorAll("#wires .edge").forEach((g) =>
      g.classList.toggle("lit", this.j.edges.includes(+g.dataset.i)));
    document.querySelectorAll(".frame").forEach((el) =>
      el.classList.toggle("lit", this.j.steps.includes(el.dataset.key)));
    this.app.inspector.showJourney(this.j, this.at);
    this.#fitAll();
  }

  /** Move [d] steps through the open journey, centring each. Input: [d] — +1 or -1. */
  step(d) {
    if (!this.j) return;
    this.at = Math.max(0, Math.min(this.j.steps.length - 1, this.at + d));
    const f = FRAMES[this.j.steps[this.at]];
    this.app.view.centre(f.x + f.w / 2, f.y + f.h / 2, Math.max(this.app.view.z, 0.5));
    this.app.inspector.showJourney(this.j, this.at);
  }

  /** Frame the whole journey so its span is visible before stepping into it. */
  #fitAll() {
    const r = this.j.steps.map((k) => FRAMES[k]);
    const x0 = Math.min(...r.map((f) => f.x)), y0 = Math.min(...r.map((f) => f.y));
    const x1 = Math.max(...r.map((f) => f.x + f.w)), y1 = Math.max(...r.map((f) => f.y + f.h));
    this.app.view.fitRect({ x: x0, y: y0, w: x1 - x0, h: y1 - y0 }, 140);
  }
}
