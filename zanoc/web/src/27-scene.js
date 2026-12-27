// ---- the valley, drawn ----------------------------------------------------------------------

const Scene = {
  day: TONIGHT, hour: 20.5,
  /** While time runs fast the season is allowed to lag behind, so that the valley breathes instead of flickering. */
  looksLike: null,
  eye: { x: 1150, y: 1230, far: 330, turn: 0.35, lift: 0.34 },
  goal: null,
  need: true, clock: 0,

  init(canvas) {
    const gl = GL.start(canvas);
    Scene.canvas = canvas;
    Scene.small = Math.min(window.innerWidth, window.innerHeight) < 600;
    Land.read(Z.height, Z.land);
    Land.lines = Land.streams();
    Scene.goal = { ...Scene.eye };
    Scene.brush = GL.texture(brushSheet(512), { wrap: true });
    Scene.water = GL.texture(waterSheet(2048));
    Scene.shadeCanvas = Object.assign(document.createElement('canvas'), { width: 512, height: 512 });
    Scene.shadeTex = GL.texture(Scene.shadeCanvas, { mips: false });
    Scene.paintCanvas = Object.assign(document.createElement('canvas'), { width: Scene.small ? 1024 : 2048, height: Scene.small ? 1024 : 2048 });
    Scene.paintTex = GL.texture(Scene.paintCanvas);
    Scene.glowCanvas = Object.assign(document.createElement('canvas'), { width: 256, height: 256 });
    Scene.glowTex = GL.texture(Scene.glowCanvas, { mips: false });
    Scene.heights = GL.floats(512, 512, Land.h.map((h) => h - 1300));
    Scene.shadow = GL.target(384, 384, { depth: false });
    Scene.sheet = GL.texture(treeSheet());

    Scene.trees = Wood.plant(Scene.small ? 1.16 : 1);
    for (const t of Z.trees) {
      const k = TREE_KINDS[t.kind], big = { walnut: 13, linden: 15, pear: 9, cherry: 8.5, plum: 6, apple: 6.5 }[t.kind] || 8;
      Scene.trees.push({ x: t.x, y: t.y, h: Land.at(t.x, t.y), size: big * (0.9 + 0.25 * dice(t.id, 3)), kind: k, cleared: 0, back: Day.decimal(t.planted), phase: dice(t.id, 5), ended: t.ended === undefined ? 9999 : Day.decimal(t.ended), tree: t });
    }
    const td = new Float32Array(Scene.trees.length * 10);
    Scene.trees.forEach((t, i) => td.set([t.x, t.h, -t.y, t.size, t.kind, t.phase, t.cleared, t.back, t.kind === 0 ? 0.62 : t.kind < 3 ? 0.66 : 0.74, t.ended || 9999], i * 10));
    const card = new Float32Array([-0.5, 0, 0.5, 0, 0.5, 1, -0.5, 0, 0.5, 1, -0.5, 1]);
    Scene.wood = GL.crowd(card, 2, td, [4, 4, 2]);
    const round = new Float32Array([-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1]);
    Scene.glows = GL.crowd(round, 2, new Float32Array(8), [4, 4]);
    Scene.puffs = GL.crowd(round, 2, new Float32Array(8), [4, 4]);
    Scene.stars = GL.crowd(round, 2, starField(), [4]);
    const r = stream(99), flakes = new Float32Array((Scene.small ? 2200 : 4200) * 4).map(() => r());
    Scene.flakes = GL.crowd(round, 2, flakes, [4]);
    Scene.full = GL.mesh(new Float32Array([-1, -1, 3, -1, -1, 3]), [2]);
    Scene.ground = groundMesh(Scene.small ? 250 : 340);
    Scene.houses = GL.mesh(new Float32Array(12), [3, 3, 2, 3, 1], null, true);
    Scene.panes = GL.mesh(new Float32Array(9), [3, 2, 4], null, true);

    const all = (f) => f.replace(/\$\{AIR\}/g, AIR);
    Scene.P = {
      sky: GL.program(SKY_V, SKY_F, ['aAt']),
      star: GL.program(STAR_V, STAR_F),
      ground: GL.program(GROUND_V, all(GROUND_F), ['aPlace', 'aNormal']),
      house: GL.program(HOUSE_V, all(HOUSE_F)),
      tree: GL.program(TREE_V, all(TREE_F)),
      pane: GL.program(PANE_V, all(PANE_F)),
      glow: GL.program(GLOW_V, GLOW_F),
      puff: GL.program(GLOW_V, PUFF_F),
      fall: GL.program(FALL_V, FALL_F),
      shadow: GL.program(FULL_V, SHADOW_F, ['aAt']),
      last: GL.program(FULL_V, LAST_F, ['aAt']),
    };
    for (const h of Z.houses) Houses.plan(h);
    Paths.begin();
    Scene.plots = plots();
    Graves.dig();
    Lights.begin();
    Scene.seen = {};
    Scene.resize();
  },

  resize() {
    const c = Scene.canvas, gl = GL.gl, ratio = Math.min(window.devicePixelRatio || 1, Scene.small ? 2 : 1.6) * (Scene.sharp || 1);
    const w = Math.max(1, Math.round(c.clientWidth * ratio)), h = Math.max(1, Math.round(c.clientHeight * ratio));
    if (Scene.buffer && c.width === w && c.height === h) return;
    c.width = w;
    c.height = h;
    if (Scene.buffer) GL.forget(Scene.buffer);
    Scene.buffer = GL.target(w, h, { samples: Math.min(4, gl.getParameter(gl.MAX_SAMPLES)) });
    Scene.need = true;
  },

  /** Rebuilds only what has changed since the last time it was asked. */
  settle() {
    const day = Scene.day, year = Day.decimal(day), seen = Scene.seen;
    const like = Scene.looksLike === null ? day : Scene.looksLike;
    if (seen.season !== Math.floor(like * 2)) {
      seen.season = Math.floor(like * 2);
      Scene.season = seasonOf(like);
      Scene.rain = Weather.rain(like);
      Scene.temp = Weather.temp(like);
    }
    const s = Scene.season;
    const key = Z.houses.map((h) => Homes.stateOn(h, day) || '-').join() + Math.floor(year / 4) + (s.fields.key >> 1) + [Houses.standing(day, ['mill_built'], ['mill_lost']), Houses.standing(day, ['bridge_built'], ['bridge_lost']), Houses.bellOn(day)] + (day < FIRST + 60 ? Math.floor(day) : '');
    if (seen.houses !== key) {
      seen.houses = key;
      const shape = new Shape();
      Scene.windows = [];
      for (const h of Z.houses) {
        h.smoke = null;
        Houses.build(shape, h, day, Scene.windows);
      }
      Houses.church(shape, day);
      Houses.mill(shape, day);
      Houses.bridge(shape, day);
      Houses.spring(shape, day);
      const gl = GL.gl, d = shape.data();
      gl.bindBuffer(gl.ARRAY_BUFFER, Scene.houses.vbo);
      gl.bufferData(gl.ARRAY_BUFFER, d, gl.DYNAMIC_DRAW);
      Scene.houses.count = d.length / 12;
      seen.lights = null;
    }
    const pk = `${Math.floor(year * 2)}/${s.fields.key}/${Z.houses.filter((h) => h.built <= day).length}`;
    const now = performance.now();
    if (seen.paint !== pk && (!seen.painted || now - seen.painted > 160)) {
      seen.paint = pk;
      seen.painted = now;
      paintYard(Scene.paintCanvas, day, s.fields);
      GL.repaint(Scene.paintTex, Scene.paintCanvas);
    }
    const sk = Math.floor(year / 5);
    if (seen.shade !== sk) {
      seen.shade = sk;
      shadeSheet(Scene.shadeCanvas, Scene.trees, sk * 5 + 2);
      GL.repaint(Scene.shadeTex, Scene.shadeCanvas, false);
    }
    // Sunlight, clouds, and the lamps that answer them.
    const wet = Scene.rain > 0 ? 0.55 + Math.min(0.45, Scene.rain * 0.12) : clamp(wave(like / 2.7, 21) * 0.8 - 0.1);
    Scene.overcast = Scene.clear ? 0 : wet;
    Scene.light = lightAt(like, Scene.hour, Scene.overcast);
    const lk = `${seen.houses.length}/${day}/${Math.floor(Scene.hour * 12)}/${seen.season}`;
    if (seen.lights !== lk) {
      seen.lights = lk;
      Scene.lamps(day);
    }
    const sd = Scene.light.sunDir, was = seen.sun;
    if (!was || V3.len(V3.sub(sd, was)) > 0.006) {
      seen.sun = sd;
      GL.into(Scene.shadow);
      const gl = GL.gl;
      gl.disable(gl.DEPTH_TEST);
      gl.disable(gl.BLEND);
      GL.use(Scene.P.shadow, { uHeights: Scene.heights, uSunDir: sd });
      GL.draw(Scene.full);
    }
  },

  /** Decides which windows are lit tonight and paints their light on the ground. */
  lamps(day) {
    const v = [], glow = [], g = Scene.glowCanvas.getContext('2d'), k = 256 / Yard.size, light = Scene.light;
    g.globalCompositeOperation = 'source-over';
    g.fillStyle = '#000';
    g.fillRect(0, 0, 256, 256);
    g.globalCompositeOperation = 'lighter';
    Scene.lit = [];
    const by = new Map();
    for (const w of Scene.windows) {
      if (!by.has(w.h)) by.set(w.h, []);
      by.get(w.h).push(w);
    }
    for (const [h, list] of by) {
      const why = Lights.why(h, day, Scene.hour, light), c = Lights.colour(h, day, why), d = Math.floor(day);
      if (why.lit > 0) Scene.lit.push({ h, ...why });
      // The lamp stands in one window only: the one that sees furthest down the road.
      let lampAt = -1, best = -9;
      if (why.lamp) list.forEach((w, i) => {
        const s = -w.n[0] * 0.55 + w.n[2] * 0.8 - (w.mid[1] - h.up > 4 ? 0.4 : 0);
        if (s > best) {
          best = s;
          lampAt = i;
        }
      });
      list.forEach((w, i) => {
        let on = why.lamp ? (i === lampAt ? 1 : 0) : why.lit > 0 && dice(d + h.id * 31, i, 6) < 0.5 ? why.lit * (0.75 + 0.25 * dice(d, i, 8)) : 0;
        if (why.lit > 0 && !why.lamp && i === d % list.length) on = why.lit;
        const q = [c[0], c[1], c[2], on], t = [[0, 0], [1, 0], [1, 1], [0, 1]];
        for (const j of [0, 1, 2, 0, 2, 3]) v.push(...w.w[j], ...t[j], ...q);
        if (on > 0.05) {
          const big = why.lamp ? 1.25 : 0.62, up = V3.add(w.mid, V3.scale(w.n, 0.35));
          glow.push(...up, 2.6 * big, c[0], c[1], c[2], on * 0.62, ...up, 8.5 * big, c[0], c[1] * 0.85, c[2] * 0.7, on * (why.lamp ? 0.3 : 0.14));
          const x = (w.mid[0] + w.n[0] * 5 - Yard.x) * k, y = (-w.mid[2] - w.n[2] * 5 - Yard.y) * k, r = (why.lamp ? 24 : 15) * k;
          const s = g.createRadialGradient(x, y, 0, x, y, r), a = on * (why.lamp ? 0.62 : 0.33);
          s.addColorStop(0, `rgba(${Math.round(c[0] * 255)},${Math.round(c[1] * 255)},${Math.round(c[2] * 255)},${a})`);
          s.addColorStop(0.4, `rgba(${Math.round(c[0] * 255)},${Math.round(c[1] * 225)},${Math.round(c[2] * 210)},${a * 0.36})`);
          s.addColorStop(1, 'rgba(0,0,0,0)');
          g.fillStyle = s;
          g.fillRect(x - r, y - r, 2 * r, 2 * r);
        }
      });
    }
    for (const f of Scene.fires || []) {
      const [x, z] = [(f.x - Yard.x) * k, (f.y - Yard.y) * k], r = 30 * k, s = g.createRadialGradient(x, z, 0, x, z, r);
      s.addColorStop(0, `rgba(255,150,50,${0.95 * light.dark})`);
      s.addColorStop(0.35, `rgba(230,110,30,${0.4 * light.dark})`);
      s.addColorStop(1, 'rgba(0,0,0,0)');
      g.fillStyle = s;
      g.fillRect(x - r, z - r, 2 * r, 2 * r);
      const p = Land.point(f.x, f.y, 0.7);
      glow.push(...p, 1.7, 1, 0.75, 0.3, 1, ...p, 4.5, 1, 0.45, 0.12, 0.55, ...p, 14, 0.8, 0.3, 0.08, 0.22 * light.dark);
    }
    const gl = GL.gl, d = new Float32Array(v);
    gl.bindBuffer(gl.ARRAY_BUFFER, Scene.panes.vbo);
    gl.bufferData(gl.ARRAY_BUFFER, d, gl.DYNAMIC_DRAW);
    Scene.panes.count = d.length / 9;
    GL.refill(Scene.glows, new Float32Array(glow));
    GL.repaint(Scene.glowTex, Scene.glowCanvas, false);
  },

  smoke(t) {
    const out = [], l = Scene.light, day = Scene.day, cold = smooth(16, 4, Scene.temp);
    const base = V3.add(V3.scale(l.shade, 1.25), V3.scale(l.sunlight, 0.3));
    for (const h of Z.houses) {
      if (!h.smoke || Homes.stateOn(h, day) !== 'lived' || h.name === 'school' && (Scene.hour < 7 || Scene.hour > 15)) continue;
      const how = (Scene.hour > 5 && Scene.hour < 22 ? 1 : 0.35) * (0.4 + 0.6 * cold) * (day > Lights.electric + 20000 ? 0.7 : 1);
      for (let i = 0; i < 9; i++) {
        const u = (t * 0.055 + i / 9 + dice(h.id, 1)) % 1, wind = 0.6 + 0.4 * wave(t * 0.05, 4);
        const p = [h.smoke[0] + u * u * 17 * wind + Math.sin(u * 9 + i) * 0.4, h.smoke[1] + u * 13, h.smoke[2] - u * u * 6 * wind];
        out.push(...p, 0.45 + u * 2.7, ...base, how * 0.26 * Math.sin(Math.PI * Math.min(1, u * 1.3 + 0.12)));
      }
    }
    for (const f of Scene.fires || []) for (let i = 0; i < 8; i++) {
      const u = (t * 0.08 + i / 8) % 1, p = Land.point(f.x + u * u * 6, f.y + u * 2, 1.4 + u * 12);
      out.push(...p, 0.4 + u * 1.9, ...base, 0.32 * Math.sin(Math.PI * u));
    }
    GL.refill(Scene.puffs, new Float32Array(out));
  },

  camera() {
    const e = Scene.eye, c = Scene.canvas, aspect = c.width / c.height;
    const at = [e.x, Land.at(e.x, e.y) + 2.5 + e.far * 0.03, -e.y];
    // Never let a hill come between the eye and what it is looking at.
    let lift = e.lift;
    for (let s = 0.12; s <= 1.001; s += 0.055) {
      const d = e.far * s, x = at[0] - Math.sin(e.turn) * d, y = e.y - Math.cos(e.turn) * d;
      lift = Math.max(lift, Math.atan2(Land.at(x, y) + 1.5 + 9 * s * Math.min(1, e.far / 200) - at[1], d));
    }
    const eye = [at[0] - Math.sin(e.turn) * Math.cos(lift) * e.far, at[1] + Math.sin(lift) * e.far, at[2] + Math.cos(e.turn) * Math.cos(lift) * e.far];
    const floor = Land.at(eye[0], -eye[2]) + 2.2 + Math.min(12, e.far * 0.02);
    if (eye[1] < floor) eye[1] = floor;
    // The panel covers part of the picture; look past it.
    const fov = aspect < 0.8 ? 0.92 : aspect < 1.2 ? 0.78 : 0.64;
    const view = M4.look(eye, at, [0, 1, 0]), proj = M4.perspective(fov, aspect, Math.max(0.5, e.far * 0.02), 9000);
    proj[8] += Scene.shift ? Scene.shift[0] : 0;
    proj[9] += Scene.shift ? Scene.shift[1] : 0;
    const f = V3.unit(V3.sub(at, eye)), side = V3.unit(V3.cross(f, [0, 1, 0])), top = V3.cross(side, f), all = M4.times(proj, view);
    Scene.cam = { eye, at, f, side, top, all, back: M4.inverse(all), fov, aspect };
  },

  /** Where a place in the valley is on the page, or null when it is behind us. */
  where(p) {
    const [x, y, , w] = M4.apply(Scene.cam.all, p);
    if (w <= 0) return null;
    return [(x * 0.5 + 0.5) * Scene.canvas.clientWidth, (0.5 - y * 0.5) * Scene.canvas.clientHeight, w];
  },

  /** The point of ground under a point of the page. */
  under(px, py) {
    const c = Scene.canvas, x = px / c.clientWidth * 2 - 1, y = 1 - py / c.clientHeight * 2;
    const q = M4.apply(Scene.cam.back, [x, y, 1]), d = V3.unit(V3.sub(q.slice(0, 3), Scene.cam.eye));
    let s = 1, last = 0;
    for (let i = 0; i < 400; i++) {
      const p = V3.add(Scene.cam.eye, V3.scale(d, s)), gap = p[1] - Land.at(p[0], -p[2]);
      if (gap < 0) {
        let lo = last, hi = s;
        for (let k = 0; k < 12; k++) {
          const m = (lo + hi) / 2, r = V3.add(Scene.cam.eye, V3.scale(d, m));
          if (r[1] < Land.at(r[0], -r[2])) hi = m;
          else lo = m;
        }
        const r = V3.add(Scene.cam.eye, V3.scale(d, hi));
        return [r[0], -r[2]];
      }
      last = s;
      s += Math.max(1.5, gap * 0.4);
      if (s > 5000) break;
    }
    return null;
  },

  glide(dt) {
    const e = Scene.eye, g = Scene.goal, k = calm() ? 1 : 1 - Math.exp(-dt * (Scene.slow || 5));
    let moved = 0, turn = (((g.turn - e.turn + Math.PI) % TAU) + TAU) % TAU - Math.PI;
    for (const n of ['x', 'y', 'far', 'lift']) {
      const d = (g[n] - e[n]) * k;
      e[n] += d;
      moved += Math.abs(d) / (n === 'lift' ? 0.01 : 1);
    }
    e.turn += turn * k;
    return moved + Math.abs(turn * k) * 100 > 0.004;
  },

  draw(t) {
    const gl = GL.gl, l = Scene.light, s = Scene.season;
    Scene.camera();
    const c = Scene.cam, year = Day.decimal(Scene.day), mist = 0.35 + Scene.overcast * 1.5 + smooth(9, 5, Math.abs(Scene.hour - 6.5) + 5) * 0.6;
    const falling = !Scene.clear && Scene.rain > 0 ? 1 : 0, snowing = falling && Scene.temp < 1.5;
    const u = {
      uAll: c.all, uBack: c.back, uEye: c.eye, uSide: c.side, uTop: c.top, uAhead: c.f,
      uZenith: l.zenith, uHorizon: l.horizon, uGlow: l.glow, uShade: l.shade, uSunlight: l.sunlight, uSunDir: l.sunDir, uMoonDir: l.moonDir, uMoonlight: l.moonlight,
      uDark: l.dark, uDay: l.day, uLit: l.moon.lit, uAge: l.moon.age, uAurora: l.aurora, uOvercast: Scene.overcast, uEclipse: l.eclipse, uTime: t, uMist: mist,
      uBrush: Scene.brush, uShadow: Scene.shadow.tex, uWindows: Scene.glowTex, uYard: [Yard.x, Yard.y, Yard.size, 0], uWater: Scene.water, uTreeShade: Scene.shadeTex, uPaint: Scene.paintTex, uSheet: Scene.sheet,
      uSnow: s.snow, uTreeSnow: s.treeSnow, uGreen: s.green, uGold: s.gold, uAutumn: s.autumn, uBare: s.bare, uSpring: s.spring, uGrass: s.grass, uStraw: s.straw, uWet: falling && !snowing ? 1 : 0,
      uYear: year, uWind: calm() ? 0 : 0.5 + Scene.overcast,
      uTurn: Sky.turn(Sky.n(Scene.looksLike === null ? Scene.day : Scene.looksLike, Scene.hour)), uLat: Sky.LAT, uShow: l.starlight, uPixel: 0.0021 * (Scene.small ? 1.25 : 1), uAspect: c.aspect,
      uComet: l.comet ? l.comet.strength : 0, uCometDir: [0, 1, 0], uRain: snowing ? 0 : 1, uAmount: falling ? Math.min(1, 0.25 + Scene.rain * 0.16) : 0,
    };
    if (l.comet) {
      // Low over the ridge on the side the sun went down, or before it comes up.
      const evening = Scene.hour > 12, az = evening ? 4.9 + l.comet.through * 0.7 : 1.25 + l.comet.through * 0.5, alt = 0.24 + 0.16 * Math.sin(l.comet.through * 3.1);
      u.uCometDir = Sky.toward({ alt, az });
    }
    GL.into(Scene.buffer);
    gl.clearColor(0, 0, 0, 1);
    gl.clear(gl.COLOR_BUFFER_BIT | gl.DEPTH_BUFFER_BIT);
    gl.enable(gl.DEPTH_TEST);
    gl.depthFunc(gl.LEQUAL);
    gl.disable(gl.BLEND);
    gl.disable(gl.CULL_FACE);
    GL.use(Scene.P.ground, u);
    GL.draw(Scene.ground);
    GL.use(Scene.P.house, u);
    GL.draw(Scene.houses);
    if (Graves.mesh) {
      const n = Graves.count(Scene.day);
      Graves.mesh.count = n ? Graves.ends[n - 1] : 0;
      if (n) GL.draw(Graves.mesh);
    }
    if (Scene.panes.count) {
      GL.use(Scene.P.pane, u);
      GL.draw(Scene.panes);
    }
    gl.enable(gl.SAMPLE_ALPHA_TO_COVERAGE);
    GL.use(Scene.P.tree, u);
    GL.drawCrowd(Scene.wood);
    gl.disable(gl.SAMPLE_ALPHA_TO_COVERAGE);
    if (Scene.folk) Scene.folk(u);
    GL.use(Scene.P.sky, u);
    GL.draw(Scene.full);
    gl.enable(gl.BLEND);
    gl.depthMask(false);
    gl.blendFunc(gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    if (l.starlight > 0.01) {
      GL.use(Scene.P.star, u);
      GL.drawCrowd(Scene.stars);
    }
    Scene.smoke(t);
    GL.use(Scene.P.puff, u);
    GL.drawCrowd(Scene.puffs);
    if (Scene.glows.count) {
      GL.use(Scene.P.glow, u);
      GL.drawCrowd(Scene.glows);
    }
    if (falling && !calm()) {
      GL.use(Scene.P.fall, u);
      GL.drawCrowd(Scene.flakes);
    }
    gl.depthMask(true);
    gl.disable(gl.BLEND);
    GL.resolve(Scene.buffer);
    GL.into(null);
    gl.disable(gl.DEPTH_TEST);
    GL.use(Scene.P.last, { uPicture: Scene.buffer.tex, uBrush: Scene.brush, uSize: [Scene.canvas.width, Scene.canvas.height], uFade: Scene.veil || 0, uVeil: hex('#071917'), uNight: l.dark });
    GL.draw(Scene.full);
  },
};
