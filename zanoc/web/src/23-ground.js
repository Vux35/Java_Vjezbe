// ---- the painted ground ------------------------------------------------------------

/** The square around the village that is painted by hand, year by year. */
const Yard = { x: 545, y: 700, size: 1240 };

const GROUND_V = `
in vec3 aPlace;
in vec3 aNormal;
out vec3 vPlace;
out vec3 vNormal;
uniform mat4 uAll;
void main() {
  vPlace = aPlace;
  vNormal = aNormal;
  gl_Position = uAll * vec4(aPlace, 1.0);
}`;

/** Shared by everything that stands in the open: sunlight, moonlight, windows, distance. */
const AIR = `
uniform vec3 uEye, uShade, uSunlight, uSunDir, uMoonlight, uMoonDir, uHorizon, uZenith, uGlow;
uniform float uMist, uDay;
uniform sampler2D uShadow;
uniform sampler2D uWindows;
uniform vec4 uYard;
float sunAt(vec3 p) { return texture(uShadow, vec2(p.x, -p.z) / 2560.0).r; }
vec3 windowsAt(vec3 p) {
  vec2 q = (vec2(p.x, -p.z) - uYard.xy) / uYard.z;
  if (q.x < 0.0 || q.y < 0.0 || q.x > 1.0 || q.y > 1.0) return vec3(0.0);
  return texture(uWindows, q).rgb;
}
vec3 distance_(vec3 c, vec3 p) {
  vec3 d = p - uEye;
  float r = length(d);
  float haze = 1.0 - exp(-r * 0.00023 - max(0.0, r - 500.0) * uMist * 0.0011 * exp(-max(0.0, p.y - 1080.0) * 0.006));
  vec3 way = d / r;
  float toward = pow(max(dot(normalize(way.xz), normalize(uSunDir.xz + 1e-5)), 0.0), 3.0) * smoothstep(-0.2, 0.05, uSunDir.y);
  vec3 air = mix(mix(uHorizon, uZenith, 0.38), uGlow, toward * 0.5);
  return mix(c, air, clamp(haze, 0.0, 0.94));
}
`;

const GROUND_F = `
in vec3 vPlace;
in vec3 vNormal;
out vec4 color;
${AIR}
uniform sampler2D uBrush, uWater, uTreeShade, uPaint;
uniform float uSnow, uGreen, uGold, uTime, uWet;
uniform vec3 uGrass, uStraw;
void main() {
  vec2 at = vec2(vPlace.x, -vPlace.z);
  vec3 n = normalize(vNormal);
  float steep = 1.0 - n.y;
  // Strokes run along the contour, larger ones further off.
  float r = distance(vPlace, uEye);
  vec2 lie = vec2(at.x + at.y * 0.12, vPlace.y * 1.5 + at.y * 0.55);
  vec4 fine = texture(uBrush, lie / 46.0);
  vec4 wide = texture(uBrush, lie / 190.0 + 0.37);
  float stroke = mix(fine.r, wide.r, smoothstep(140.0, 900.0, r)) - 0.5;
  float patch_ = texture(uBrush, at / 640.0).b - 0.5;
  vec4 ground = vec4(texture(uWater, at / 2560.0).r, texture(uTreeShade, at / 2560.0).g, 0.0, 0.0);
  // Grass, then dry grass, then what is underneath. No meadow is one colour.
  float quilt = texture(uBrush, at / 255.0 + 0.21).b - 0.5;
  float dry = clamp(uGold + patch_ * 1.1 + quilt * 0.8 + stroke * 0.5, 0.0, 1.0);
  vec3 c = mix(uGrass, uStraw, dry * 0.75);
  c = mix(c, c * vec3(0.66, 0.92, 0.86), clamp(patch_ * -1.6 + quilt * 0.9, 0.0, 0.75));
  c = mix(c, c * vec3(1.18, 1.08, 0.78), clamp(quilt * 1.7 - 0.05, 0.0, 0.7));
  c *= 1.0 + stroke * 0.62 + (fine.g - 0.5) * 0.3 * smoothstep(500.0, 60.0, r);
  float bloom = step(0.80, fine.g + (quilt + 0.2) * 0.12) * uGreen * (1.0 - uGold) * smoothstep(420.0, 80.0, r);
  c = mix(c, fract(quilt * 9.0) < 0.5 ? vec3(0.93, 0.90, 0.72) : vec3(0.90, 0.76, 0.30), bloom * 0.55);
  c = mix(c, c * vec3(0.55, 0.70, 0.66), ground.g * 0.85);                 // under the trees
  float high = smoothstep(1420.0, 1620.0, vPlace.y + stroke * 90.0);
  c = mix(c, vec3(0.52, 0.55, 0.42) * (1.0 + stroke * 0.3), high * 0.6);
  float rock = smoothstep(0.215, 0.33, steep + stroke * 0.075 + high * 0.05);
  vec3 stone = mix(vec3(0.42, 0.45, 0.43), vec3(0.62, 0.63, 0.57), clamp(0.5 + stroke * 1.5 + patch_, 0.0, 1.0));
  c = mix(c, stone, rock);
  // What people did to it.
  vec2 q = (at - uYard.xy) / uYard.z;
  if (q.x > 0.0 && q.y > 0.0 && q.x < 1.0 && q.y < 1.0) {
    vec4 paint = texture(uPaint, q);
    c = mix(c, paint.rgb / max(paint.a, 0.001) * (1.0 + stroke * 0.3), paint.a);
  }
  // Snow lies in strokes too, thinner where it is steep and gone first where the sun is.
  float lies = uSnow * (1.0 - smoothstep(0.17, 0.42, steep) * 0.85) + smoothstep(1250.0, 1750.0, vPlace.y) * uSnow * 0.5;
  float white = smoothstep(0.10, 0.32, lies - (0.24 + stroke * 0.55 + patch_ * 0.35 + max(n.z, 0.0) * 0.12) * (1.0 - smoothstep(0.35, 0.95, uSnow)));
  vec3 snow = vec3(0.90, 0.945, 0.915) * (1.0 + stroke * 0.075 + patch_ * 0.05);
  c = mix(c, snow, white);
  float water = ground.r * (1.0 - smoothstep(0.75, 1.15, uSnow) * 0.8);
  float glint = texture(uBrush, vec2(at.x / 17.0 - uTime * 0.05, at.y / 6.0)).r;
  vec3 stream_ = mix(uZenith * vec3(0.48, 0.62, 0.62), uHorizon * 0.95, smoothstep(0.35, 0.85, glint) * 0.62);
  float lit = sunAt(vPlace);
  float sun = max(dot(n, uSunDir), 0.0) * lit;
  sun = mix(sun, floor(sun * 5.0 + 0.5 + stroke * 0.7) / 5.0, 0.4);
  float moon = max(dot(n, uMoonDir), 0.0);
  vec3 shade = uShade * (0.80 + 0.2 * n.y + 0.1 * n.z) * (1.0 - ground.g * 0.35 * (1.0 - white));
  vec3 light = shade + uSunlight * sun + uMoonlight * moon * 1.3;
  // In shadow, snow goes blue.
  vec3 cool = mix(vec3(1.0), vec3(0.86, 1.0, 1.04), white * (1.0 - min(1.0, sun * 1.6)));
  c = c * light * cool + c * windowsAt(vPlace) * 1.5;
  c = mix(c, stream_ * mix(vec3(0.55), vec3(1.0), uDay), water * 0.92);
  color = vec4(distance_(c, vPlace), 1.0);
}`;

/** Where the sun gets to: one march toward it from every point of the valley. */
const SHADOW_F = `
in vec2 vAt;
out vec4 color;
uniform sampler2D uHeights;
uniform vec3 uSunDir;
float h(vec2 p) { return textureLod(uHeights, p / 2560.0, 0.0).r; }
void main() {
  vec2 p = (vAt * 0.5 + 0.5) * 2560.0;
  if (uSunDir.y < -0.01) { color = vec4(0.0); return; }
  vec2 way = normalize(vec2(uSunDir.x, -uSunDir.z));
  float rise = uSunDir.y / max(length(uSunDir.xz), 0.001);
  float from = h(p) + 2.5, open = 1.0, s = 9.0;
  for (int i = 0; i < 96; i++) {
    vec2 q = p + way * s;
    if (q.x < 0.0 || q.y < 0.0 || q.x > 2560.0 || q.y > 2560.0) break;
    float clear = from + rise * s - h(q);
    open = min(open, clear / (1.1 + s * 0.016) + 0.5);
    if (open <= 0.0) break;
    s += 5.0 + s * 0.035;
  }
  color = vec4(vec3(clamp(open, 0.0, 1.0)), 1.0);
}`;

const FULL_V = `
in vec2 aAt;
out vec2 vAt;
void main() { vAt = aAt; gl_Position = vec4(aAt, 0.0, 1.0); }`;

/** A sheet of brush strokes that joins up with itself on every side. */
function brushSheet(n = 512) {
  const c = document.createElement('canvas');
  c.width = c.height = n;
  const g = c.getContext('2d'), r = stream(7), layers = [];
  const layer = (paint) => {
    g.globalCompositeOperation = 'source-over';
    g.fillStyle = 'rgb(128,128,128)';
    g.fillRect(0, 0, n, n);
    paint();
    layers.push(g.getImageData(0, 0, n, n).data);
  };
  const around = (x, y, draw) => {
    for (const dx of [-n, 0, n]) for (const dy of [-n, 0, n]) {
      if (x + dx < -90 || x + dx > n + 90 || y + dy < -90 || y + dy > n + 90) continue;
      g.save();
      g.translate(x + dx, y + dy);
      draw();
      g.restore();
    }
  };
  // Red: short flat strokes. Green: finer ones. Blue: soft blots.
  layer(() => {
    for (let i = 0; i < 2600; i++) {
      const v = Math.floor(70 + r() * 130), a = (r() - 0.5) * 0.5, l = 14 + r() * 40, w = 2.5 + r() * 6, alpha = 0.25 + r() * 0.45;
      around(r() * n, r() * n, () => {
        g.rotate(a);
        g.fillStyle = `rgba(${v},${v},${v},${alpha})`;
        g.beginPath();
        g.ellipse(0, 0, l, w, 0, 0, TAU);
        g.fill();
        g.strokeStyle = `rgba(${v + 26},${v + 26},${v + 26},${alpha * 0.6})`;
        g.lineWidth = 1;
        g.beginPath();
        g.moveTo(-l * 0.8, -w * 0.3);
        g.lineTo(l * 0.8, -w * 0.2);
        g.stroke();
      });
    }
  });
  layer(() => {
    for (let i = 0; i < 6000; i++) {
      const v = Math.floor(60 + r() * 150);
      around(r() * n, r() * n, () => {
        g.rotate((r() - 0.5) * 0.8);
        g.fillStyle = `rgba(${v},${v},${v},.4)`;
        g.fillRect(-7, -1, 14, 2);
      });
    }
  });
  layer(() => {
    for (let i = 0; i < 260; i++) {
      const v = r() > 0.5 ? 255 : 0, s = 24 + r() * 62;
      around(r() * n, r() * n, () => {
        const q = g.createRadialGradient(0, 0, 0, 0, 0, s);
        q.addColorStop(0, `rgba(${v},${v},${v},.17)`);
        q.addColorStop(1, `rgba(${v},${v},${v},0)`);
        g.fillStyle = q;
        g.fillRect(-s, -s, 2 * s, 2 * s);
      });
    }
  });
  const o = g.createImageData(n, n);
  for (let k = 0; k < n * n; k++) {
    for (let i = 0; i < 3; i++) o.data[k * 4 + i] = layers[i][k * 4];
    o.data[k * 4 + 3] = 255;
  }
  g.putImageData(o, 0, 0);
  return c;
}

/** Where water runs, drawn once. */
function waterSheet(size = 2048) {
  const c = document.createElement('canvas');
  c.width = c.height = size;
  const g = c.getContext('2d'), k = size / Land.SIZE;
  g.fillStyle = '#000';
  g.fillRect(0, 0, size, size);
  g.lineCap = g.lineJoin = 'round';
  g.strokeStyle = '#f00';
  for (const line of Land.lines) {
    for (let i = 1; i < line.length; i++) {
      const w = 1.1 + Math.pow(Math.max(0, line[i][2] - 160) / 50, 1.6) * 5.2;
      g.lineWidth = Math.max(0.5, w * k * Math.min(1, 0.25 + i / 60));
      g.beginPath();
      g.moveTo(line[i - 1][0] * k, line[i - 1][1] * k);
      g.lineTo(line[i][0] * k, line[i][1] * k);
      g.stroke();
    }
  }
  return c;
}

/** The dark under the trees, painted again every few years. */
function shadeSheet(c, trees, year) {
  const g = c.getContext('2d'), k = c.width / Land.SIZE;
  g.globalCompositeOperation = 'source-over';
  g.fillStyle = '#000';
  g.fillRect(0, 0, c.width, c.height);
  g.fillStyle = 'rgba(0,150,0,0.5)';
  for (const t of trees) {
    const size = treeSize(t, year);
    if (size < 0.2) continue;
    const r = Math.max(0.5, t.size * 0.4 * size * k);
    g.fillRect(t.x * k - r, t.y * k - r, 2 * r, 2 * r);
  }
}

const treeSize = (t, year) => Math.max(year < t.cleared ? 1 : 0, year > t.back ? Math.min(1, 0.12 + (year - t.back) / 38) : 0);

/** The ground as a mesh, close-woven in the village and loose at the edges. */
function groundMesh(g) {
  const xs = [], ys = [], n = g + 1;
  const spread = (i, c, size) => {
    const t = (i / g) * 2 - 1, a = Math.abs(t), k = 0.3 * a + 0.7 * a * a * a;
    return t < 0 ? c - k * c : c + k * (size - c);
  };
  for (let i = 0; i < n; i++) {
    xs.push(clamp(spread(i, Land.CX, Land.SIZE), 1, 2559));
    ys.push(clamp(spread(i, Land.CY - 60, Land.SIZE), 1, 2559));
  }
  const v = new Float32Array(n * n * 6);
  for (let j = 0, o = 0; j < n; j++) for (let i = 0; i < n; i++) {
    const x = xs[i], y = ys[j], [a, b] = Land.tilt(x, y, 5), l = Math.hypot(a, b, 1);
    v[o++] = x;
    v[o++] = Land.at(x, y);
    v[o++] = -y;
    v[o++] = -a / l;
    v[o++] = 1 / l;
    v[o++] = b / l;
  }
  const f = new Uint32Array(g * g * 6);
  for (let j = 0, o = 0; j < g; j++) for (let i = 0; i < g; i++) {
    const k = j * n + i;
    f.set([k, k + 1, k + n, k + 1, k + n + 1, k + n], o);
    o += 6;
  }
  return GL.mesh(v, [3, 3], f);
}

// ---- paths, fields, walls -------------------------------------------------------------

/** Finds the way people would take: around what is steep, along what is already trodden. */
const Paths = {
  STEP: 8, W: 155,
  worn: null, list: [],

  begin() {
    Paths.worn = new Float32Array(Paths.W * Paths.W);
    Paths.hard = new Float32Array(Paths.W * Paths.W);
    for (let j = 0; j < Paths.W; j++) for (let i = 0; i < Paths.W; i++) {
      const [x, y] = Paths.spot(j * Paths.W + i), s = Land.steep(x, y);
      Paths.hard[j * Paths.W + i] = 1 + Math.pow(s / 13, 2.2) + (Land.toWater(x, y) < 4 ? 14 : 0) + dice(i, j, 12) * 0.5;
    }
    const at = (key) => Z.places.find((p) => p.key === key), goals = [];
    for (const key of ['spring', 'church', 'mill', 'school']) if (at(key)) goals.push({ key, p: at(key), from: at(key).from });
    const jobs = [];
    for (const h of Z.houses) {
      if (h.name === 'school') continue;
      const first = h.states[0][0], last = h.states.reduce((s, [d, x], i) => (x === 'lived' ? (i + 1 < h.states.length ? h.states[i + 1][0] : TONIGHT) : s), first);
      for (const g of goals) jobs.push({ a: [h.x, h.y], b: [g.p.x, g.p.y], from: Math.max(first, g.from), to: last, heavy: g.key === 'spring' ? 1 : 0.7, house: h.id });
    }
    const bridge = at('bridge') || at('mill');
    if (bridge) {
      jobs.push({ a: [bridge.x, bridge.y], b: [Land.CX - 20, 1240], from: bridge.from, to: TONIGHT, heavy: 1 });
      jobs.push({ a: [bridge.x, bridge.y], b: [1760, 1085], from: bridge.from, to: TONIGHT, heavy: 1.2, road: 1 });
      jobs.push({ a: [Land.CX - 20, 1240], b: [560, 1210], from: FIRST, to: TONIGHT, heavy: 1.2, road: 1 });
    }
    jobs.sort((p, q) => p.from - q.from);
    for (const j of jobs) {
      j.line = Paths.find(j.a, j.b);
      if (j.line) Paths.list.push(j);
    }
  },

  spot: (k) => [Yard.x + (k % Paths.W + 0.5) * Paths.STEP, Yard.y + (Math.floor(k / Paths.W) + 0.5) * Paths.STEP],
  cell: (x, y) => clamp(Math.floor((y - Yard.y) / Paths.STEP), 0, Paths.W - 1) * Paths.W + clamp(Math.floor((x - Yard.x) / Paths.STEP), 0, Paths.W - 1),

  find(a, b) {
    const n = Paths.W, from = Paths.cell(...a), to = Paths.cell(...b), cost = new Float32Array(n * n).fill(1e9), back = new Int32Array(n * n).fill(-1), heap = [[0, from]];
    cost[from] = 0;
    const [tx, ty] = Paths.spot(to);
    const push = (c, k) => {
      let i = heap.length;
      heap.push([c, k]);
      while (i > 0) {
        const p = (i - 1) >> 1;
        if (heap[p][0] <= heap[i][0]) break;
        [heap[p], heap[i]] = [heap[i], heap[p]];
        i = p;
      }
    };
    const pop = () => {
      const top = heap[0], last = heap.pop();
      if (heap.length) {
        heap[0] = last;
        let i = 0;
        for (;;) {
          let s = i;
          for (const c of [2 * i + 1, 2 * i + 2]) if (c < heap.length && heap[c][0] < heap[s][0]) s = c;
          if (s === i) break;
          [heap[s], heap[i]] = [heap[i], heap[s]];
          i = s;
        }
      }
      return top[1];
    };
    while (heap.length) {
      const k = pop();
      if (k === to) break;
      const i = k % n, j = (k / n) | 0, [x, y] = Paths.spot(k), h = Land.at(x, y);
      for (let dj = -1; dj <= 1; dj++) for (let di = -1; di <= 1; di++) {
        if (!di && !dj || i + di < 0 || j + dj < 0 || i + di >= n || j + dj >= n) continue;
        const q = k + dj * n + di, [u, w] = Paths.spot(q), len = di && dj ? 1.414 : 1;
        const climb = Math.abs(Land.at(u, w) - h) / (Paths.STEP * len);
        const c = cost[k] + len * (Paths.hard[q] * (1 - 0.62 * Math.min(1, Paths.worn[q] / 3)) + climb * climb * 40);
        if (c < cost[q]) {
          cost[q] = c;
          back[q] = k;
          push(c + Math.hypot(u - tx, w - ty) / Paths.STEP * 0.45, q);
        }
      }
    }
    if (back[to] < 0) return null;
    const line = [[b[0], b[1]]];
    for (let k = to; k >= 0; k = back[k]) {
      Paths.worn[k] += 1;
      line.push(Paths.spot(k));
    }
    line.push([a[0], a[1]]);
    return soften(soften(line.reverse()));
  },
};

/** The patches of ground each house worked: which slope, how large, and what it grew. */
function plots() {
  const out = [], r = stream(31);
  for (const h of Z.houses) {
    if (h.name === 'school') continue;
    const mine = [];
    for (let tries = 0; tries < 260 && mine.length < 7; tries++) {
      const a = r() * TAU, d = 24 + r() * 78, x = h.x + Math.cos(a) * d, y = h.y + Math.sin(a) * d * 0.8;
      const w = 20 + r() * 26, l = 13 + r() * 14, s = Land.steep(x, y);
      if (s > 19 || Land.toWater(x, y) < 13 || x < Yard.x + 30 || y < Yard.y + 30 || x > Yard.x + Yard.size - 30 || y > Yard.y + Yard.size - 30) continue;
      const clear = (p, q, gap) => Math.hypot(p - x, q - y) > gap;
      if (!Z.houses.every((o) => clear(o.x, o.y, o === h ? 21 : 24)) || !Z.places.every((p) => p.key === 'name' || clear(p.x, p.y, 34))) continue;
      if (!out.every((o) => clear(o.x, o.y, (o.w + w) * 0.44)) || !mine.every((o) => clear(o.x, o.y, (o.w + w) * 0.44))) continue;
      const [e, n] = Land.tilt(x, y, 14);
      mine.push({ x, y, w, l, turn: Math.atan2(e, -n) * 0.8 + (r() - 0.5) * 0.2, house: h, crop: s > 13 ? 'hay' : r() < 0.55 ? 'barley' : r() < 0.55 ? 'cabbage' : 'hay', seed: r() });
    }
    out.push(...mine);
  }
  return out;
}

/** Paints what people did to the ground, as it was on one day. */
function paintYard(c, day, look) {
  const g = c.getContext('2d'), n = c.width, k = n / Yard.size, year = Day.year(day);
  g.setTransform(1, 0, 0, 1, 0, 0);
  g.clearRect(0, 0, n, n);
  g.setTransform(k, 0, 0, k, -Yard.x * k, -Yard.y * k);
  g.lineCap = g.lineJoin = 'round';
  const lived = (h) => Homes.stateOn(h, day) === 'lived';
  const since = (h) => {
    let d = 0;
    for (const [t, s] of h.states) if (t <= day) d = s === 'lived' ? 0 : t;
    return d ? (day - d) / 365 : 0;
  };
  // Fields.
  for (const p of Scene.plots) {
    if (p.house.built > day) continue;
    const gone = since(p.house), alive = lived(p.house);
    const fade = alive ? 1 : clamp(1 - gone / 14);
    if (fade <= 0 || year < 1727 && p.crop !== 'barley') continue;
    const crop = year > 1995 && p.crop === 'barley' ? 'hay' : year > 1795 && p.crop === 'barley' && p.seed < 0.5 ? 'potatoes' : p.crop;
    const palette = { barley: look.barley, potatoes: look.potato, cabbage: look.cabbage, hay: look.hay }[crop];
    g.save();
    g.translate(p.x, p.y);
    g.rotate(p.turn);
    g.globalAlpha = fade * 0.88;
    g.fillStyle = palette[0];
    wobbly(g, p.w, p.l, p.seed);
    g.fill();
    g.save();
    g.clip();
    g.strokeStyle = palette[1];
    g.lineWidth = crop === 'hay' ? 0.8 : 1.3;
    g.globalAlpha = fade * 0.75;
    const gap = crop === 'hay' ? 3.4 : crop === 'cabbage' ? 3 : 2.5;
    for (let y = -p.l; y < p.l; y += gap) {
      g.beginPath();
      g.moveTo(-p.w, y);
      g.quadraticCurveTo(0, y + 1.6 * (p.seed - 0.5) * 4, p.w, y + 0.6);
      g.stroke();
    }
    g.restore();
    // Dry-stone walls outlast everybody.
    g.globalAlpha = clamp((year - Day.year(p.house.built)) / 12) * 0.8;
    g.strokeStyle = 'rgb(150,154,142)';
    g.lineWidth = 0.95;
    g.setLineDash([1.6, 0.8]);
    wobbly(g, p.w, p.l, p.seed);
    g.stroke();
    g.setLineDash([]);
    g.restore();
  }
  // Paths, worn by feet and grown over without them.
  for (const j of Paths.list) {
    if (j.from > day) continue;
    const use = clamp((day - j.from) / 2500, 0.25, 1), gone = day > j.to ? clamp(1 - (day - j.to) / 365 / 22) : 1;
    if (gone <= 0) continue;
    const road = j.road && year >= 1974;
    g.globalAlpha = Math.min(1, use * gone * (road ? 0.95 : 0.5 * j.heavy));
    g.strokeStyle = road ? 'rgb(104,110,106)' : look.path;
    g.lineWidth = road ? 5 : 1.9 + 0.7 * j.heavy;
    g.beginPath();
    j.line.forEach(([x, y], i) => (i ? g.lineTo(x, y) : g.moveTo(x, y)));
    g.stroke();
  }
  // Trodden earth round the doors.
  for (const h of Z.houses) {
    if (h.built > day) continue;
    const alive = lived(h), fade = alive ? 0.7 : clamp(0.6 - since(h) / 20);
    if (fade <= 0) continue;
    const q = g.createRadialGradient(h.x, h.y - 3, 4, h.x, h.y - 3, 17);
    q.addColorStop(0, look.earth);
    q.addColorStop(1, look.earth.replace('rgb', 'rgba').replace(')', ',0)'));
    g.globalAlpha = fade;
    g.fillStyle = q;
    g.fillRect(h.x - 20, h.y - 22, 40, 40);
  }
  g.globalAlpha = 1;
}

function wobbly(g, w, l, seed) {
  g.beginPath();
  const n = 14;
  for (let i = 0; i <= n; i++) {
    const a = i / n * TAU, s = 1 + 0.09 * Math.sin(a * 3 + seed * 20) + 0.05 * Math.sin(a * 5 + seed * 50);
    // Between a rectangle and an egg, like most fields.
    const c = Math.cos(a), t = Math.sin(a), box = 1 / Math.pow(Math.pow(Math.abs(c), 3.5) + Math.pow(Math.abs(t), 3.5), 1 / 3.5);
    const x = c * box * w / 2 * s, y = t * box * l / 2 * s;
    i ? g.lineTo(x, y) : g.moveTo(x, y);
  }
  g.closePath();
}
