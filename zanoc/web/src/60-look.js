// ---- looking around ------------------------------------------------------------------------------------

const Look = {
  at(x, y, far) {
    const g = Scene.goal;
    g.x = x;
    g.y = y;
    if (far) g.far = far;
    Scene.need = true;
  },

  /** The side from which a place is least hidden by trees and other people's houses. */
  clear(x, y, far, lift, lamp, from) {
    const year = Day.decimal(Scene.day), near = Scene.trees.filter((t) => Math.hypot(t.x - x, t.y - y) < far * 0.95 && treeSize(t, year) > 0.25 && !(t.ended && year > t.ended));
    let pane = null;
    if (lamp && Scene.windows) {
      let best = -9;
      for (const w of Scene.windows) if (w.h === lamp) {
        const s = -w.n[0] * 0.55 + w.n[2] * 0.8 - (w.mid[1] - lamp.up > 4 ? 0.4 : 0);
        if (s > best) {
          best = s;
          pane = w;
        }
      }
    }
    let top = -1e9, turn = 0.3;
    for (let i = 0; i < 36; i++) {
      const a = i / 36 * TAU, dx = -Math.sin(a), dy = -Math.cos(a);
      let v = pane ? 7 * (pane.n[0] * dx - pane.n[2] * dy) : 1.2 * Math.cos(a - 0.35);
      for (const t of near) {
        const along = (t.x - x) * dx + (t.y - y) * dy, off = Math.abs((t.x - x) * dy - (t.y - y) * dx);
        if (along > 4 && off < t.size * 0.42 + 5) v -= 1.6 * (1 - off / (t.size * 0.42 + 5)) * (0.5 + t.size / 20);
      }
      for (const h of Z.houses) if (h.x !== x && Homes.stateOn(h, Scene.day)) {
        const along = (h.x - x) * dx + (h.y - y) * dy, off = Math.abs((h.x - x) * dy - (h.y - y) * dx);
        if (along > 6 && along < far && off < 8) v -= 1.4;
      }
      // Standing uphill or in a hollow is no use.
      const need = Math.atan2(Land.at(x + dx * far * 0.7, y + dy * far * 0.7) + 4 - Land.at(x, y), far * 0.7);
      v -= Math.max(0, need - lift) * 9;
      if (from !== undefined) v -= 0.5 * Math.abs(((a - from + Math.PI * 3) % TAU) - Math.PI);
      if (v > top) {
        top = v;
        turn = a;
      }
    }
    return turn;
  },

  keep() {
    const g = Scene.goal;
    g.x = clamp(g.x, 330, 2150);
    g.y = clamp(g.y, 760, 2050);
    g.far = clamp(g.far, 9, 1500);
    g.lift = clamp(g.lift, 0.03, 1.35);
  },

  init(canvas) {
    const down = new Map();
    let moved = 0, two = null, last = null;
    const spread = () => {
      const [a, b] = [...down.values()];
      return { d: Math.hypot(a.x - b.x, a.y - b.y), a: Math.atan2(b.y - a.y, b.x - a.x), x: (a.x + b.x) / 2, y: (a.y + b.y) / 2 };
    };
    const slide = (dx, dy) => {
      // Moves the ground under the finger.
      const g = Scene.goal, k = g.far * 2 * Math.tan(Scene.cam.fov / 2) / canvas.clientHeight, s = Math.sin(g.turn), c = Math.cos(g.turn), up = dy * k / Math.max(0.35, Math.sin(Math.max(0.35, g.lift)));
      g.x += -dx * k * c + up * s;
      g.y += dx * k * s + up * c;
    };
    canvas.addEventListener('pointerdown', (e) => {
      canvas.setPointerCapture(e.pointerId);
      down.set(e.pointerId, { x: e.clientX, y: e.clientY });
      moved = down.size > 1 ? 99 : 0;
      two = down.size === 2 ? spread() : null;
      Scene.slow = null;
      Clock.hands = true;
    });
    canvas.addEventListener('pointermove', (e) => {
      const p = down.get(e.pointerId);
      if (!p) return Names.point(e.clientX, e.clientY);
      const dx = e.clientX - p.x, dy = e.clientY - p.y, g = Scene.goal;
      moved += Math.abs(dx) + Math.abs(dy);
      p.x = e.clientX;
      p.y = e.clientY;
      if (moved < 5) return undefined;
      if (down.size === 1) {
        if (e.shiftKey || e.buttons === 2 || e.buttons === 4) slide(dx, dy);
        else {
          g.turn -= dx * 0.0052;
          g.lift += dy * 0.0042;
        }
      } else if (down.size === 2 && two) {
        const now = spread();
        g.far *= clamp(two.d / Math.max(20, now.d), 0.8, 1.25);
        g.turn += now.a - two.a;
        slide(now.x - two.x, now.y - two.y);
        two = now;
      }
      Look.keep();
      Scene.need = true;
      return undefined;
    });
    const up = (e) => {
      const was = down.size;
      down.delete(e.pointerId);
      two = null;
      if (was === 1 && moved < 6 && e.type === 'pointerup') Look.press(e.clientX, e.clientY);
      last = performance.now();
    };
    canvas.addEventListener('pointerup', up);
    canvas.addEventListener('pointercancel', up);
    canvas.addEventListener('contextmenu', (e) => e.preventDefault());
    canvas.addEventListener('wheel', (e) => {
      e.preventDefault();
      const g = Scene.goal, k = Math.exp(clamp(e.deltaY, -160, 160) * 0.0018 * (e.deltaMode ? 16 : 1));
      // Towards what the pointer is on.
      if (k < 1) {
        const p = Scene.under(e.clientX, e.clientY);
        if (p) {
          g.x += (p[0] - g.x) * (1 - k) * 0.9;
          g.y += (p[1] - g.y) * (1 - k) * 0.9;
        }
      }
      g.far *= k;
      Scene.slow = null;
      Clock.hands = true;
      Look.keep();
      Scene.need = true;
    }, { passive: false });
    canvas.addEventListener('keydown', (e) => {
      const g = Scene.goal, step = { ArrowLeft: () => (g.turn += 0.12), ArrowRight: () => (g.turn -= 0.12), ArrowUp: () => slide(0, 60), ArrowDown: () => slide(0, -60), '+': () => (g.far *= 0.85), '=': () => (g.far *= 0.85), '-': () => (g.far *= 1.18) }[e.key];
      if (!step) return;
      e.preventDefault();
      step();
      Look.keep();
      Scene.need = true;
    });
  },

  /** What is under a point of the picture: a house, a grave, a tree with a name, a place. */
  find(px, py) {
    const day = Scene.day, near = Scene.eye.far, out = [];
    const try_ = (x, y, up, reach, what, weight = 1) => {
      const s = Scene.where(Land.point(x, y, up));
      if (!s) return;
      const size = Math.max(weight > 1 ? 24 : 15, reach / s[2] * Scene.canvas.clientHeight / (2 * Math.tan(Scene.cam.fov / 2))), d = Math.hypot(s[0] - px, s[1] - py);
      if (d < size) out.push([d / size / weight + s[2] * 0.0004, what]);
    };
    for (const h of Z.houses) if (h.built <= day) try_(h.x, h.y, 3, 6.5, { house: h }, 1.6);
    if (near < 170) {
      const n = Graves.count(day);
      for (let i = 0; i < n; i++) {
        const g = Graves.list[i];
        try_(g.x, g.y, 0.4, 0.8, { grave: g }, 1.2);
      }
    }
    for (const s of Z.places) if (s.from <= day && s.key !== 'graves' && s.key !== 'school') try_(s.x, s.y, s.key === 'church' ? 4 : 1, s.key === 'church' ? 6 : 4, { place: s });
    if (near < 400) for (const t of Z.trees) if (t.planted + 900 < day && (t.ended === undefined || t.ended > day)) try_(t.x, t.y, 4, 3.4, { tree: t }, 0.9);
    out.sort((a, b) => a[0] - b[0]);
    return out.length ? out[0][1] : null;
  },

  press(px, py) {
    if (window.Opening && Opening.on) return;
    const f = Look.find(px, py);
    if (!f) return;
    if (f.house) Page.go(`house-${f.house.id}`);
    else if (f.grave) Page.go(`person-${f.grave.p.id}`);
    else if (f.tree) Page.go(`person-${f.tree.for}`);
    else if (f.place.event !== undefined) Page.go(`why-${f.place.event}`);
  },
};

/** Names lying on the land: places when far away, whoever the house belongs to when close. */
const Names = {
  made: new Map(),

  show() {
    const box = $('#names'), day = Scene.day, want = new Map(), busy = [];
    if (Clock.playing || Clock.flight || document.body.classList.contains('opening')) {
      for (const b of Names.made.values()) b.hidden = true;
      return;
    }
    const put = (key, text, p, go, cls) => {
      const s = Scene.where(p);
      if (!s || s[0] < 30 || s[1] < (window.innerWidth < 861 ? 118 : 84) || s[0] > window.innerWidth - 30 || s[1] > window.innerHeight - 190) return;
      const w = text.length * 7.4 + 16;
      for (const [x, y, v] of busy) if (Math.abs(s[0] - x) < (w + v) / 2 && Math.abs(s[1] - y) < 26) return;
      busy.push([s[0], s[1], w]);
      want.set(key, [text, s, go, cls]);
    };
    const far = Scene.eye.far, k = keeperOn('lamp', day), at = k ? Who.houseOn(k, day) : -1;
    if (at >= 0 && Scene.light.dark > 0.3 && far > 60) {
      const h = Z.houses[at];
      put('lamp', 'the lamp', Land.point(h.x, h.y, 11), 'lamp', 'lamp');
    }
    for (const s of Z.places) if (s.from <= day && (s.to === undefined || s.to > day) && s.key !== 'school') {
      const d = Math.hypot(s.x - Scene.eye.x, s.y - Scene.eye.y);
      if (d < far * 1.5 + 120 && !(s.key === 'graves' && far < 60)) put(`p${s.id}`, s.name, Land.point(s.x, s.y, s.key === 'church' ? 12 : 5), `why-${s.event}`);
    }
    if (far < 150) for (const h of Z.houses) if (h.built <= day && Math.hypot(h.x - Scene.eye.x, h.y - Scene.eye.y) < far * 0.8 && h.id !== at && (far < 55 || Homes.stateOn(h, day) === 'lived')) put(`h${h.id}`, Homes.title(h, day).replace('The house of ', ''), Land.point(h.x, h.y, 10), `house-${h.id}`);
    if (far < 34) {
      const n = Graves.count(day);
      for (let i = 0; i < n; i++) {
        const g = Graves.list[i];
        if (Math.hypot(g.x - Scene.eye.x, g.y - Scene.eye.y) < far * 0.7) put(`g${g.p.id}`, `${Who.full(g.p)}, ${Day.year(g.p.died)}`, Land.point(g.x, g.y, 1.3), `person-${g.p.id}`);
      }
    }
    for (const [key, b] of Names.made) if (!want.has(key)) b.hidden = true;
    for (const [key, [text, s, go, cls]] of want) {
      let b = Names.made.get(key);
      if (!b) {
        b = el('button', { tabIndex: -1 });
        b.addEventListener('click', () => Page.go(b.dataset.go));
        Names.made.set(key, b);
        box.append(b);
      }
      b.className = cls || '';
      b.dataset.go = go;
      if (b.textContent !== text) b.textContent = text;
      b.hidden = false;
      b.style.transform = `translate(${Math.round(s[0])}px, ${Math.round(s[1])}px) translate(-50%, -100%)`;
    }
  },

  point(x, y) {
    const now = performance.now();
    if (now - (Names.asked || 0) < 70 || !Scene.cam) return;
    Names.asked = now;
    Scene.canvas.style.cursor = Look.find(x, y) ? 'pointer' : '';
  },
};
