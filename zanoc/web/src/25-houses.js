// ---- houses, the church, the mill, the graves ------------------------------------------

/** Collects walls. Every corner has a place, a direction, a position on the wall in metres, a colour and a material. */
class Shape {
  constructor() {
    this.v = [];
  }

  /** Four corners, counter-clockwise when seen from outside. */
  wall(a, b, c, d, color, mat = 0, uv) {
    const n = V3.unit(V3.cross(V3.sub(b, a), V3.sub(d, a)));
    const w = V3.len(V3.sub(b, a)), h = V3.len(V3.sub(d, a)), t = uv || [[0, 0], [w, 0], [w, h], [0, h]];
    const p = [a, b, c, d];
    for (const i of [0, 1, 2, 0, 2, 3]) this.v.push(...p[i], ...n, ...t[i], ...color, mat);
  }

  three(a, b, c, color, mat = 0, uv) {
    const n = V3.unit(V3.cross(V3.sub(b, a), V3.sub(c, a))), w = V3.len(V3.sub(b, a)), t = uv || [[0, 0], [w, 0], [w / 2, V3.len(V3.sub(c, a))]];
    [a, b, c].forEach((q, i) => this.v.push(...q, ...n, ...t[i], ...color, mat));
  }

  /** A box in a frame. o: corner function (along, up, across) to a place. */
  box(o, x0, x1, y0, y1, z0, z1, color, mat, top = true) {
    this.wall(o(x0, y0, z1), o(x1, y0, z1), o(x1, y1, z1), o(x0, y1, z1), color, mat);
    this.wall(o(x1, y0, z0), o(x0, y0, z0), o(x0, y1, z0), o(x1, y1, z0), color, mat);
    this.wall(o(x1, y0, z1), o(x1, y0, z0), o(x1, y1, z0), o(x1, y1, z1), color, mat);
    this.wall(o(x0, y0, z0), o(x0, y0, z1), o(x0, y1, z1), o(x0, y1, z0), color, mat);
    if (top) this.wall(o(x0, y1, z1), o(x1, y1, z1), o(x1, y1, z0), o(x0, y1, z0), color, mat);
  }

  data() {
    return new Float32Array(this.v);
  }
}

const MAT = { stone: 0, wood: 1, shingle: 2, tile: 3, tin: 4, hole: 5, plaster: 6, hay: 7, snow: 8, grave: 9, burnt: 10 };
const PAINT = {
  stone: hex('#a3a598'), stone2: hex('#bdb9a4'), wood: hex('#85633f'), wood2: hex('#a57c4c'), oldwood: hex('#8f8874'), shingle: hex('#8d887a'), shingle2: hex('#7d705f'), tile: hex('#b44a38'), tile2: hex('#c25a3f'),
  tin: hex('#8fa3a0'), hole: hex('#1a2422'), plaster: hex('#efe9d4'), hay: hex('#c9ac59'), burnt: hex('#2c2a28'), snow: hex('#e6f0ea'), grave: hex('#a9ada3'), door: hex('#5a3d2b'), door2: hex('#3f6b62'),
};

/** The frame a house stands in: which way it faces and how its ground falls. */
function frameOf(x, y, turn, l, w) {
  const c = Math.cos(turn), s = Math.sin(turn);
  const at = (a, b) => [x + a * c - b * s, y + a * s + b * c];
  let low = 1e9, high = -1e9;
  for (const a of [-l / 2, 0, l / 2]) for (const b of [-w / 2, 0, w / 2]) {
    const h = Land.at(...at(a, b));
    low = Math.min(low, h);
    high = Math.max(high, h);
  }
  const floor = mix(low, high, 0.62);
  // Along the house, up from the floor, across it.
  const o = (a, up, b) => {
    const [px, py] = at(a, -b);
    return [px, floor + up, -py];
  };
  o.low = low - floor - 0.8;
  o.floor = floor;
  o.at = at;
  return o;
}

const Houses = {
  /** What does not change about a house from the day it was laid out. */
  plan(h) {
    if (h.plan) return h.plan;
    const [e, n] = Land.tilt(h.x, h.y, 12), down = Math.atan2(-n, -e), r = (k) => dice(h.id, k, 77), school = h.name === 'school';
    const gable = r(1) < 0.62 && !school;
    const p = {
      turn: (gable ? down : down + Math.PI / 2) + (r(2) - 0.5) * 0.35, gable,
      l: school ? 13 : 8.2 + r(3) * 2.8, w: school ? 6.6 : 5.6 + r(4) * 1.3, wall: school ? 3.5 : 3.5 + r(5) * 0.7, base: school ? 0.4 : 1.4 + r(6) * 0.5,
      pitch: school ? 0.62 : 0.86 + r(7) * 0.22, tiled: school ? 1900 : 1957 + r(8) * 14, tin: r(9) < 0.25 ? 1994 + r(10) * 10 : 9999,
      white: school ? 1800 : r(11) < 0.55 ? 1880 + r(12) * 60 : 1962, chimney: school ? 1800 : 1835 + r(13) * 45, bed: 20.6 + r(14) * 1.9, up: 4.1 + r(15) * 1.3,
      barn: school ? null : [r(16) < 0.5 ? -1 : 1, 0.6 + r(17)], door: r(18) < 0.5 ? PAINT.door : PAINT.door2,
    };
    // The gable that people see looks down the slope.
    h.plan = p;
    h.up = Land.at(h.x, h.y);
    return p;
  },

  windows(h, o, p) {
    const out = [], y0 = p.base + 0.75, y1 = y0 + (h.name === 'school' ? 1.6 : 0.95), big = h.name === 'school' ? 1.2 : 0.62;
    const n = h.name === 'school' ? 4 : 3, L = p.l / 2 + 0.04, W = p.w / 2 + 0.04;
    for (const side of [1, -1]) for (let i = 0; i < n; i++) {
      const a = ((i + 0.5) / n - 0.5) * p.l * 0.86;
      if (side === 1 && i === 1 && !p.gable && h.name !== 'school') continue;
      out.push([o(a - side * big / 2, y0, side * W), o(a + side * big / 2, y0, side * W), o(a + side * big / 2, y1, side * W), o(a - side * big / 2, y1, side * W)]);
    }
    for (const b of h.name === 'school' ? [0] : [-0.25, 0.25]) {
      const z = b * p.w;
      out.push([o(L, y0, z + big / 2), o(L, y0, z - big / 2), o(L, y1, z - big / 2), o(L, y1, z + big / 2)]);
    }
    if (h.name !== 'school') {
      const y = p.wall + p.w * 0.24;
      out.push([o(L, y, 0.3), o(L, y, -0.3), o(L, y + 0.65, -0.3), o(L, y + 0.65, 0.3)]);
    }
    return out;
  },

  build(shape, h, day, panes) {
    const state = Homes.stateOn(h, day);
    if (!state) return;
    const p = Houses.plan(h), year = Day.year(day), o = frameOf(h.x, h.y, p.turn, p.l, p.w), r = (k) => dice(h.id, k, 5);
    const L = p.l / 2, W = p.w / 2, top = p.wall, peak = top + p.w * p.pitch * 0.5 + 0.55;
    let since = day;
    for (const [d, s] of h.states) if (d <= day) since = d;
    const gone = (day - since) / 365;
    const whole = state === 'lived' || state === 'built' || state === 'seasonal' || state === 'empty';
    const white = year >= p.white, upper = white ? PAINT.plaster : V3.mix(PAINT.wood, PAINT.wood2, r(1)), mat = white ? MAT.plaster : MAT.wood;
    const stone = V3.mix(PAINT.stone, PAINT.stone2, r(2));
    if (state === 'buried') {
      const s = 1 - clamp(gone * 3) * 0.55;
      Houses.heap(shape, h.x, h.y, 9, 3.4 * s, gone < 0.4 ? PAINT.snow : PAINT.stone, gone < 0.4 ? MAT.snow : MAT.stone, h.id);
      return;
    }
    if (whole) {
      const sag = state === 'empty' ? clamp((gone - 6) / 18) * 0.55 : 0;
      shape.box(o, -L, L, o.low, p.base, -W, W, stone, MAT.stone, false);
      shape.box(o, -L, L, p.base, top, -W, W, upper, mat, false);
      const gableColour = year >= p.white && h.name === 'school' ? upper : V3.mix(PAINT.wood, PAINT.oldwood, 0.3 + 0.4 * r(3));
      for (const s of [1, -1]) shape.three(o(s * L, top, s * W), o(s * L, top, -s * W), o(s * L, peak - 0.45, 0), h.name === 'school' ? upper : gableColour, h.name === 'school' ? MAT.plaster : MAT.wood);
      Houses.roof(shape, o, L, W, top, peak, sag, year >= p.tin ? 'tin' : year >= p.tiled && !(state === 'empty' && Day.year(since) < p.tiled) ? 'tile' : 'shingle', h.id);
      // A door, on the side that has the path.
      const da = p.gable ? 0 : 0, door = p.gable ? [o(L + 0.05, o.low < -1.6 ? 0 : 0.05, 0.5), o(L + 0.05, 0.05, -0.5), o(L + 0.05, 1.9, -0.5), o(L + 0.05, 1.9, 0.5)] : [o(da - 0.5, 0.05, W + 0.05), o(da + 0.5, 0.05, W + 0.05), o(da + 0.5, 1.9, W + 0.05), o(da - 0.5, 1.9, W + 0.05)];
      shape.wall(...door, state === 'empty' ? V3.scale(p.door, 0.6) : p.door, MAT.wood);
      const smokes = year >= p.chimney;
      if (smokes) {
        const a = L * (0.25 + 0.4 * r(4)), y = peak - 0.9;
        shape.box((u, v, w) => o(a + u, v, w), -0.36, 0.36, y, peak + 0.85, -0.05, 0.62, stone, MAT.stone);
        h.smoke = o(a, peak + 1, 0.3);
      } else h.smoke = o(L * 0.1, peak + 0.2, 0);
      for (const w of Houses.windows(h, o, p)) {
        const mid = V3.scale(V3.add(V3.add(w[0], w[1]), V3.add(w[2], w[3])), 0.25);
        panes.push({ h, w, mid, n: V3.unit(V3.cross(V3.sub(w[1], w[0]), V3.sub(w[3], w[0]))) });
      }
      if (p.barn && state !== 'seasonal') Houses.barn(shape, h, p, day, state);
      if (state === 'lived' && h.name !== 'school' && year < 1975) Houses.hay(shape, h, p, day);
      return;
    }
    // Ruins. Height left standing, a little less every year.
    const left = state === 'roofless' ? 1 - clamp(gone / 60) * 0.25 : state === 'burnt' ? 0.62 : clamp(0.55 - gone / 260, 0.16, 0.55);
    const color = state === 'burnt' ? V3.mix(PAINT.burnt, stone, clamp(gone / 9) * 0.6) : V3.mix(stone, hex('#7f8f6f'), clamp(gone / 60) * 0.45);
    const m = state === 'burnt' ? MAT.burnt : MAT.stone, T = 0.55, full = (p.base + 0.9) * 1.25;
    const jag = (s, i) => Math.max(0.12, full * left * (0.62 + 0.55 * dice(h.id, s, i + Math.floor(gone / 25))) + (state === 'roofless' ? 1.1 : 0));
    const side = (along, from, to, across, dir, s) => {
      const n = 6;
      for (let i = 0; i < n; i++) {
        const a0 = mix(from, to, i / n), a1 = mix(from, to, (i + 1) / n), h0 = jag(s, i), h1 = jag(s, i + 1);
        const f = along ? (a, y, d) => o(a, y, across + d * dir) : (a, y, d) => o(across + d * dir, y, a);
        const q = [f(a0, o.low, 0), f(a1, o.low, 0), f(a1, h1, 0), f(a0, h0, 0)], b = [f(a0, o.low, -T), f(a1, o.low, -T), f(a1, h1, -T), f(a0, h0, -T)];
        const flip = along ? dir < 0 : dir > 0;
        const face = (w) => shape.wall(...(flip ? [w[1], w[0], w[3], w[2]] : w), color, m);
        face(q);
        face([b[1], b[0], b[3], b[2]]);
        face([q[3], q[2], b[2], b[3]]);
      }
    };
    side(true, -L, L, W, 1, 1);
    side(true, -L, L, -W, -1, 2);
    side(false, -W, W, L, 1, 3);
    side(false, -W, W, -L, -1, 4);
    if (state === 'roofless' && gone < 40) {
      // A few rafters, fewer each decade.
      for (let i = 0; i < 7; i++) if (r(20 + i) > 0.25 + gone / 45) {
        const a = mix(-L, L, (i + 0.5) / 7), tilt = (r(30 + i) - 0.5) * 0.8;
        for (const s of [1, -1]) if (r(40 + i * 2 + s) > gone / 60) shape.wall(o(a - 0.09, full, s * W), o(a + 0.09, full, s * W), o(a + 0.09 + tilt, peak - 0.6 - gone / 40, 0), o(a - 0.09 + tilt, peak - 0.6 - gone / 40, 0), PAINT.oldwood, MAT.wood);
      }
    }
  },

  roof(shape, o, L, W, top, peak, sag, kind, id) {
    const over = 0.62, slope = (peak - top) / W, y = top - over * slope, n = 5, S = L + 0.55;
    const color = kind === 'tile' ? V3.mix(PAINT.tile, PAINT.tile2, dice(id, 9)) : kind === 'tin' ? PAINT.tin : V3.mix(PAINT.shingle, PAINT.shingle2, dice(id, 9));
    const mat = MAT[kind], ridge = (a) => peak - sag * (1 - (a / S) * (a / S)) + 0.06 * Math.sin(a * 1.7 + id);
    for (let i = 0; i < n; i++) {
      const a = mix(-S, S, i / n), b = mix(-S, S, (i + 1) / n), len = Math.hypot(W + over, peak - y), dip = (q) => sag * 0.4 * (1 - (q / S) * (q / S));
      shape.wall(o(a, y - dip(a), W + over), o(b, y - dip(b), W + over), o(b, ridge(b), 0), o(a, ridge(a), 0), color, mat, [[a, 0], [b, 0], [b, len], [a, len]]);
      shape.wall(o(b, y - dip(b), -W - over), o(a, y - dip(a), -W - over), o(a, ridge(a), 0), o(b, ridge(b), 0), color, mat, [[b, 0], [a, 0], [a, len], [b, len]]);
    }
    // The edge of the roof, so that it has a thickness.
    const under = V3.scale(PAINT.wood, 0.62);
    for (const s of [1, -1]) for (const e of [1, -1]) {
      const q = [o(s * S, y, e * (W + over)), o(s * S, peak, 0), o(s * S, peak - 0.24, 0), o(s * S, y - 0.24, e * (W + over))];
      shape.wall(...(s * e > 0 ? q : [q[1], q[0], q[3], q[2]]), under, MAT.wood);
    }
  },

  barn(shape, h, p, day, state) {
    const [side, far] = p.barn, c = Math.cos(p.turn), s = Math.sin(p.turn), d = p.w / 2 + 5.4 + far * 2, x = h.x - side * s * d - c * 1.5, y = h.y + side * c * d - s * 1.5;
    if (Land.steep(x, y) > 24) return;
    const o = frameOf(x, y, p.turn + 0.12 * side, 4.6, 3.8), wood = V3.mix(PAINT.oldwood, PAINT.wood, 0.45);
    shape.box(o, -2.3, 2.3, o.low, 0.5, -1.9, 1.9, PAINT.stone, MAT.stone, false);
    shape.box(o, -2.3, 2.3, 0.5, 2.2, -1.9, 1.9, wood, MAT.wood, false);
    for (const e of [1, -1]) shape.three(o(e * 2.3, 2.2, e * 1.9), o(e * 2.3, 2.2, -e * 1.9), o(e * 2.3, 4.1, 0), wood, MAT.wood);
    Houses.roof(shape, o, 2.3, 1.9, 2.2, 4.3, state === 'empty' ? 0.5 : 0, 'shingle', h.id + 100);
    shape.wall(o(2.36, 0.2, 0.55), o(2.36, 0.2, -0.55), o(2.36, 1.8, -0.55), o(2.36, 1.8, 0.55), V3.scale(PAINT.door, 0.8), MAT.wood);
  },

  /** Haystacks round a pole: built in August, eaten by April. */
  hay(shape, h, p, day) {
    const y = Day.year(day), d = day - Day.of(y, 1, 1), left = d > 205 ? smooth(205, 235, d) : 1 - d / 112;
    const n = Math.round(3 * clamp(left));
    for (let i = 0; i < n; i++) {
      const a = p.turn + Math.PI + (i - 1) * 0.55 + dice(h.id, i, 61) * 0.3, far = 13 + dice(h.id, i, 62) * 5, x = h.x + Math.cos(a) * far, z = h.y + Math.sin(a) * far;
      if (Land.steep(x, z) > 25) continue;
      const g = Land.at(x, z), sides = 9, prof = [[1.25, 0], [1.5, 0.9], [1.25, 1.9], [0.55, 3], [0.06, 3.7]];
      for (let k = 0; k < prof.length - 1; k++) for (let j = 0; j < sides; j++) {
        const u = j / sides * TAU, v = (j + 1) / sides * TAU, [r0, y0] = prof[k], [r1, y1] = prof[k + 1];
        const q = (w, r, up) => [x + Math.cos(w) * r, g - 0.2 + up, -z - Math.sin(w) * r];
        shape.wall(q(u, r0, y0), q(v, r0, y0), q(v, r1, y1), q(u, r1, y1), PAINT.hay, MAT.hay);
      }
    }
  },

  heap(shape, x, y, size, high, color, mat, id) {
    const n = 12, m = 4;
    for (let k = 0; k < m; k++) for (let j = 0; j < n; j++) {
      const q = (a, t) => {
        const r = size * t * (0.8 + 0.4 * dice(id, a % n, 3)), u = a / n * TAU, px = x + Math.cos(u) * r, py = y + Math.sin(u) * r;
        return [px, Land.at(px, py) - 0.3 + high * Math.pow(1 - t * t, 1.4), -py];
      };
      shape.wall(q(j, (k + 1) / m), q(j + 1, (k + 1) / m), q(j + 1, k / m + 0.001), q(j, k / m + 0.001), color, mat);
    }
  },

  church(shape, day) {
    const s = Z.places.find((p) => p.key === 'church');
    if (!s || s.from > day) return;
    const [e, n] = Land.tilt(s.x, s.y, 14), down = Math.atan2(-n, -e), o = frameOf(s.x, s.y, down, 9.5, 5.4), L = 4.75, W = 2.7, top = 3.3, peak = 6.6, c = PAINT.stone2;
    shape.box(o, -L, L, o.low, top, -W, W, c, MAT.stone, false);
    for (const f of [1, -1]) shape.three(o(f * L, top, f * W), o(f * L, top, -f * W), o(f * L, peak - 0.2, 0), c, MAT.stone);
    Houses.roof(shape, o, L - 0.5, W, top, peak - 0.1, 0, 'shingle', 900);
    // The bell hangs in the front wall, above the roof.
    const b = (x0, x1, y0, y1) => shape.box((a, y, z) => o(L + a, y, z), -0.7, 0, y0, y1, x0, x1, c, MAT.stone);
    b(-1.15, -0.5, 5, 8);
    b(0.5, 1.15, 5, 8);
    b(-1.15, 1.15, 8, 8.6);
    b(-0.75, 0.75, 8.6, 9.05);
    b(-0.09, 0.09, 9.05, 10);
    b(-0.32, 0.32, 9.5, 9.68);
    const bell = Houses.bellOn(day);
    if (bell) {
      const m = 8, prof = [[0.4, 6.35], [0.3, 6.75], [0.24, 7.2], [0.08, 7.5]];
      for (let k = 0; k < prof.length - 1; k++) for (let j = 0; j < m; j++) {
        const q = (i, [r, y]) => o(L - 0.35 + Math.cos(i / m * TAU) * r, y, -Math.sin(i / m * TAU) * r);
        shape.wall(q(j, prof[k]), q(j + 1, prof[k]), q(j + 1, prof[k + 1]), q(j, prof[k + 1]), hex('#8c7a45'), MAT.tin);
      }
    }
    shape.wall(o(L + 0.05, o.low < -1 ? 0 : 0, 0.6), o(L + 0.05, 0, -0.6), o(L + 0.05, 2.1, -0.6), o(L + 0.05, 2.1, 0.6), PAINT.door, MAT.wood);
    shape.wall(o(L + 0.05, 3.4, 0.3), o(L + 0.05, 3.4, -0.3), o(L + 0.05, 4.1, -0.3), o(L + 0.05, 4.1, 0.3), PAINT.hole, MAT.hole);
  },

  /** Whether the bell is in its place: hung, taken down, buried, dug up. */
  bellOn(day) {
    let up = false;
    for (const i of (Z.things.bell && Z.things.bell.events) || []) {
      const e = Z.events[i];
      if (e.day > day) break;
      if (['bell_hung', 'bell_recast', 'bell_dug_up', 'bell_found'].includes(e.kind)) up = true;
      if (['bell_buried', 'bell_taken', 'bell_lost'].includes(e.kind)) up = false;
    }
    return up;
  },

  standing(day, built, lost) {
    let up = false;
    for (const e of Z.events) {
      if (e.day > day) break;
      if (built.includes(e.kind)) up = true;
      if (lost.includes(e.kind)) up = false;
    }
    return up;
  },

  mill(shape, day) {
    const s = Z.places.find((p) => p.key === 'mill');
    if (!s || s.from > day) return;
    const o = frameOf(s.x, s.y, 0.2, 4.4, 3.6), up = Houses.standing(day, ['mill_built'], ['mill_lost']), over = s.to !== undefined && day > s.to, late = over ? (day - s.to) / 365 : 0;
    shape.box(o, -2.2, 2.2, o.low - 1.5, 0.7, -1.8, 1.8, PAINT.stone, MAT.stone, true);
    if (!up || late > 45) return;
    const wood = V3.mix(PAINT.wood2, PAINT.oldwood, 0.4 + 0.5 * clamp(late / 20));
    shape.box(o, -2.2, 2.2, 0.7, 2.5, -1.8, 1.8, wood, MAT.wood, false);
    for (const e of [1, -1]) shape.three(o(e * 2.2, 2.5, e * 1.8), o(e * 2.2, 2.5, -e * 1.8), o(e * 2.2, 4.3, 0), wood, MAT.wood);
    if (late < 25) Houses.roof(shape, o, 2.2, 1.8, 2.5, 4.5, clamp(late / 20) * 0.7, 'shingle', 901);
    // The chute that brings the water down on the wheel underneath.
    if (late < 12) shape.box((a, y, z) => o(a, y + (a + 2.2) * -0.32, z), -9, -2.2, 0.45, 0.75, -0.25, 0.25, PAINT.oldwood, MAT.wood);
  },

  bridge(shape, day) {
    const s = Z.places.find((p) => p.key === 'bridge');
    if (!s || s.from > day || !Houses.standing(day, ['bridge_built'], ['bridge_lost'])) return;
    // Across the water, wherever that runs here.
    let best = 0, narrow = 1e9;
    for (let a = 0; a < Math.PI; a += 0.13) {
      let wet = 0;
      for (let d = -14; d <= 14; d += 2) wet += Land.toWater(s.x + Math.cos(a) * d, s.y + Math.sin(a) * d) < 3 ? 1 : 0;
      if (wet > 0 && wet < narrow) {
        narrow = wet;
        best = a;
      }
    }
    const c = Math.cos(best), t = Math.sin(best), ends = [-9, 9].map((d) => Land.at(s.x + c * d, s.y + t * d)), y = Math.max(...ends) + 0.5;
    const stone = Day.year(day) >= 1903, o = (a, up, b) => [s.x + c * a - t * -b, y + up + (stone ? 1.1 * (1 - a * a / 81) : 0), -(s.y + t * a + c * -b)];
    const n = 8;
    for (let i = 0; i < n; i++) {
      const a = mix(-9, 9, i / n), b = mix(-9, 9, (i + 1) / n);
      shape.box(o, a, b, stone ? -0.9 : -0.35, 0, -1.4, 1.4, stone ? PAINT.stone2 : PAINT.oldwood, stone ? MAT.stone : MAT.wood);
      if (!stone && i % 2 === 0) for (const e of [-1.35, 1.35]) shape.box(o, a, a + 0.14, 0, 0.9, e - 0.07, e + 0.07, PAINT.oldwood, MAT.wood);
    }
  },

  spring(shape, day) {
    for (const s of Z.places) if (s.key === 'spring' && s.from <= day && (s.to === undefined || day < s.to + 20000) && s.name.startsWith('Šar')) {
      const [e, n] = Land.tilt(s.x, s.y, 8), o = frameOf(s.x, s.y, Math.atan2(-n, -e), 1.6, 1.2);
      shape.box(o, -0.8, -0.2, -0.4, 1.3, -0.9, 0.9, PAINT.stone, MAT.stone);
      shape.box(o, -0.2, 1.6, -0.3, 0.35, -0.45, 0.45, PAINT.oldwood, MAT.wood);
    }
  },
};

// ---- the graveyard: one stone for everybody who is buried here ---------------------------

const Graves = {
  list: [],

  dig() {
    const s = Z.places.find((p) => p.key === 'graves'), ch = Z.places.find((p) => p.key === 'church') || { x: 1e9, y: 1e9 };
    if (!s) return;
    const here = Z.people.filter((p) => p.died !== undefined && !p.missing && p.at.length > 1 && p.at[p.at.length - 1][0] === p.died).sort((a, b) => a.died - b.died);
    const [e, n] = Land.tilt(s.x, s.y, 25), down = Math.atan2(-n, -e), along = down + Math.PI / 2;
    const spots = [];
    for (let row = -14; row <= 14; row++) for (let col = -17; col <= 17; col++) {
      const a = col * 2.35 + (row % 2) * 0.8 + (dice(row, col, 1) - 0.5) * 0.7, b = row * 3.1 + (dice(row, col, 2) - 0.5) * 0.7 + 0.018 * a * a * (row < 0 ? 0.3 : -0.3);
      const x = s.x + Math.cos(along) * a + Math.cos(down) * b, y = s.y + Math.sin(along) * a + Math.sin(down) * b;
      if (Math.hypot(x - ch.x, y - ch.y) < 9.5 || Land.steep(x, y) > 24) continue;
      spots.push([x, y, Math.hypot(a * 0.8, b) + dice(row, col, 3) * 9]);
    }
    spots.sort((p, q) => p[2] - q[2]);
    // Married people lie next to each other if there was still room.
    const taken = new Set();
    for (const p of here) {
      let best = -1, want = null;
      for (const w of p.wed) {
        const q = Z.people[w[0]];
        if (q.grave) want = q.grave;
      }
      if (want) {
        let near = 6.5;
        spots.forEach(([x, y], i) => {
          const d = Math.hypot(x - want.x, y - want.y);
          if (!taken.has(i) && d < near) {
            near = d;
            best = i;
          }
        });
      }
      for (let i = 0; best < 0 && i < spots.length; i++) if (!taken.has(i)) best = i;
      if (best < 0) break;
      taken.add(best);
      p.grave = { x: spots[best][0], y: spots[best][1], p };
      Graves.list.push(p.grave);
    }
    const shape = new Shape(), ends = [];
    for (const g of Graves.list) {
      Graves.stone(shape, g, down);
      ends.push(shape.v.length / 12);
    }
    Graves.ends = ends;
    Graves.mesh = GL.mesh(shape.data(), [3, 3, 2, 3, 1]);
  },

  stone(shape, g, down) {
    const p = g.p, year = Day.year(p.died), r = (k) => dice(p.id, k, 19), child = p.died - p.born < 365 * 12, k = child ? 0.55 : 1;
    const o = frameOf(g.x, g.y, down + (r(1) - 0.5) * 0.3, 0.4, 0.8), lean = (year < 1950 ? (r(2) - 0.5) * 0.36 : (r(2) - 0.5) * 0.06);
    const f = (a, y, b) => o(a + y * lean * 0.5, y - 0.15, b + y * lean);
    const old = V3.mix(PAINT.grave, PAINT.stone, r(3) * 0.8);
    if (year < 1790) shape.box(f, -0.13, 0.13, 0, (0.55 + r(4) * 0.4) * k, -0.28 * k, (0.2 + r(5) * 0.15) * k, old, MAT.grave);
    else if (year < 1912 && r(6) < 0.7) {
      const h = (1 + r(4) * 0.35) * k;
      shape.box(f, -0.1, 0.1, 0, h, -0.12 * k, 0.12 * k, old, MAT.grave);
      shape.box(f, -0.1, 0.1, h * 0.55, h * 0.78, -0.36 * k, 0.36 * k, old, MAT.grave);
    } else if (year < 1965) {
      shape.box(f, -0.11, 0.11, 0, 0.85 * k, -0.34 * k, 0.34 * k, V3.mix(old, PAINT.plaster, 0.25), MAT.grave);
      shape.box(f, -0.11, 0.11, 0.85 * k, 1.02 * k, -0.2 * k, 0.2 * k, V3.mix(old, PAINT.plaster, 0.25), MAT.grave);
    } else shape.box(f, -0.09, 0.09, 0, 1.05 * k, -0.42 * k, 0.42 * k, r(7) < 0.5 ? hex('#4a5553') : hex('#d5d8cf'), MAT.grave);
  },

  /** How many of them are there on a day. */
  count(day) {
    let lo = 0, hi = Graves.list.length;
    while (lo < hi) {
      const m = (lo + hi) >> 1;
      if (Graves.list[m].p.died <= day) lo = m + 1;
      else hi = m;
    }
    return lo;
  },
};

const HOUSE_V = `
layout(location = 0) in vec3 aPlace;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aOn;
layout(location = 3) in vec3 aColor;
layout(location = 4) in float aMat;
out vec3 vPlace, vNormal, vColor;
out vec2 vOn;
flat out float vMat;
uniform mat4 uAll;
void main() {
  vPlace = aPlace; vNormal = aNormal; vColor = aColor; vOn = aOn; vMat = aMat;
  gl_Position = uAll * vec4(aPlace, 1.0);
}`;

const HOUSE_F = `
in vec3 vPlace, vNormal, vColor;
in vec2 vOn;
flat in float vMat;
out vec4 color;
${AIR}
uniform sampler2D uBrush;
uniform float uSnow;
float line(float x, float w) { float f = abs(fract(x) - 0.5) * 2.0; float d = fwidth(x) * 1.5; return smoothstep(1.0 - w - d, 1.0 - w + d, f) * smoothstep(1.2, 0.2, d); }
void main() {
  vec3 n = normalize(vNormal);
  vec3 c = vColor;
  float grain = texture(uBrush, vOn * vec2(0.11, 0.27) + vPlace.xz * 0.003).r - 0.5;
  float fine = texture(uBrush, vOn * vec2(0.35, 0.5)).g - 0.5;
  if (vMat < 0.5 || (vMat > 8.5 && vMat < 9.5)) {                       // stone, course on course
    float course = vOn.y * 3.1, shift = floor(course) * 0.37;
    float joint = max(line(course, 0.13), line(vOn.x * 1.7 + shift + sin(floor(course) * 7.0) * 0.4, 0.09)) * step(vMat, 0.5);
    float one = fract(sin(floor(course) * 12.9 + floor(vOn.x * 1.7 + shift + 0.5) * 78.2) * 43758.5);
    c *= 1.0 + grain * 0.35 + (one - 0.5) * 0.28 * step(vMat, 0.5);
    c = mix(c, c * 0.55, joint * 0.75);
  } else if (vMat < 1.5) {                                              // planks
    c *= 1.0 + fine * 0.5 + (fract(sin(floor(vOn.x * 3.2) * 41.3) * 953.1) - 0.5) * 0.25;
    c = mix(c, c * 0.5, line(vOn.x * 3.2, 0.12) * 0.8);
  } else if (vMat < 3.5) {                                              // shingles and tiles
    float rows = vMat < 2.5 ? 2.2 : 2.8, row = floor(vOn.y * rows), cols = vMat < 2.5 ? 4.0 : 4.6;
    float one = fract(sin(row * 31.7 + floor(vOn.x * cols + row * 0.5) * 17.3) * 7919.7);
    c *= 1.0 + (one - 0.5) * 0.42 + grain * 0.3;
    c = mix(c, c * 0.5, line(vOn.y * rows, 0.2) * 0.7);
    c = mix(c, c * 0.7, line(vOn.x * cols + row * 0.5, 0.1) * 0.6);
  } else if (vMat < 4.5) {
    c *= 1.0 + grain * 0.2;
    c = mix(c, c * 0.8, line(vOn.x * 1.6, 0.1));
  } else if (vMat > 5.5 && vMat < 6.5) {
    c *= 1.0 + grain * 0.22 + fine * 0.08 - smoothstep(1.0, 0.0, vOn.y) * 0.13;
  } else if (vMat > 6.5) {
    c *= 1.0 + fine * 0.7 + grain * 0.3;
  }
  float white = smoothstep(0.25, 0.65, n.y) * smoothstep(0.08, 0.3, uSnow - 0.1 + grain * 0.45);
  if (vMat > 7.5 && vMat < 8.5) white = 1.0;
  c = mix(c, vec3(0.90, 0.945, 0.915) * (1.0 + grain * 0.1), white);
  if (!gl_FrontFacing) { n = -n; c *= 0.62; }
  float lit = sunAt(vPlace);
  float sun = max(dot(n, uSunDir), 0.0) * lit;
  vec3 light = uShade * (0.74 + 0.26 * n.y + 0.1 * n.z) + uSunlight * sun + uMoonlight * max(dot(n, uMoonDir), 0.0) * 1.3;
  vec3 cool = mix(vec3(1.0), vec3(0.86, 1.0, 1.04), white * (1.0 - min(1.0, sun * 1.6)));
  c = c * light * cool + c * windowsAt(vPlace) * 0.55 * (1.0 - abs(n.y) * 0.4);
  color = vec4(distance_(c, vPlace), 1.0);
}`;
