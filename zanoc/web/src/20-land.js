// ---- the ground: heights, water, wood, and how far from everything everything is ----

const Land = {
  N: 512, CELL: 5, SIZE: 2560,
  /** The middle of the village; the mesh is finest here. */
  CX: 1165, CY: 1300,
  h: null, flow: null, slide: null, sun: null, wet: null,

  read(heightImage, landImage) {
    const n = Land.N, c = document.createElement('canvas');
    c.width = c.height = n;
    const g = c.getContext('2d', { willReadFrequently: true });
    g.drawImage(heightImage, 0, 0);
    const a = g.getImageData(0, 0, n, n).data;
    Land.h = new Float32Array(n * n);
    Land.wet = new Uint8Array(n * n);
    for (let k = 0; k < n * n; k++) {
      Land.h[k] = (a[k * 4] * 256 + a[k * 4 + 1]) / 60 + 800;
      Land.wet[k] = a[k * 4 + 2];
    }
    g.clearRect(0, 0, n, n);
    g.drawImage(landImage, 0, 0);
    const b = g.getImageData(0, 0, n, n).data;
    Land.flow = new Uint8Array(n * n);
    Land.slide = new Uint8Array(n * n);
    Land.sun = new Uint8Array(n * n);
    for (let k = 0; k < n * n; k++) {
      Land.flow[k] = b[k * 4];
      Land.slide[k] = b[k * 4 + 1];
      Land.sun[k] = b[k * 4 + 2];
    }
  },

  cell: (x, y) => clamp(Math.floor(y / 5), 0, 511) * 512 + clamp(Math.floor(x / 5), 0, 511),

  /** Height above the sea, smoothly, anywhere. */
  at(x, y) {
    const n = Land.N, px = clamp(x / 5 - 0.5, 0, n - 1.001), py = clamp(y / 5 - 0.5, 0, n - 1.001);
    const i = Math.floor(px), j = Math.floor(py), f = px - i, g = py - j, h = Land.h, k = j * n + i;
    return mix(mix(h[k], h[k + 1], f), mix(h[k + n], h[k + n + 1], f), g);
  },

  /** Which way is up, and how steeply: [east, north] rise per metre. */
  tilt(x, y, d = 6) {
    return [(Land.at(x + d, y) - Land.at(x - d, y)) / (2 * d), (Land.at(x, y + d) - Land.at(x, y - d)) / (2 * d)];
  },

  steep(x, y) {
    const [a, b] = Land.tilt(x, y);
    return Math.atan(Math.hypot(a, b)) * 180 / Math.PI;
  },

  /** A point on the ground in the coordinates of the picture: east, up, south. */
  point: (x, y, up = 0) => [x, Land.at(x, y) + up, -y],

  /** Metres to the nearest running water, up to eighty-five. */
  toWater: (x, y) => Land.wet[Land.cell(x, y)] / 3,

  /** Follows every stream from where it starts to where it joins another. */
  streams() {
    const n = Land.N, on = (k) => Land.flow[k] >= 164, seen = new Uint8Array(n * n), lines = [];
    const near = [-1, 1, -n, n, -n - 1, -n + 1, n - 1, n + 1];
    const down = (k) => {
      let best = -1, low = Land.h[k] + 0.4, most = -1;
      for (const d of near) {
        const q = k + d, i = q % n;
        if (q < 0 || q >= n * n || Math.abs(i - (k % n)) > 1 || !on(q)) continue;
        if (Land.h[q] < low && Land.flow[q] >= Land.flow[k] - 6 && Land.flow[q] * 10 - Land.h[q] > most) {
          most = Land.flow[q] * 10 - Land.h[q];
          best = q;
        }
      }
      return best;
    };
    const fed = new Uint8Array(n * n);
    for (let k = 0; k < n * n; k++) if (on(k)) {
      const d = down(k);
      if (d >= 0) fed[d] = 1;
    }
    const heads = [];
    for (let k = 0; k < n * n; k++) if (on(k) && !fed[k]) heads.push(k);
    heads.sort((a, b) => Land.h[b] - Land.h[a]);
    for (const head of heads) {
      const line = [];
      let k = head;
      for (let s = 0; s < 1200 && k >= 0; s++) {
        line.push([(k % n + 0.5) * 5, (Math.floor(k / n) + 0.5) * 5, Land.flow[k]]);
        if (seen[k]) break;
        seen[k] = 1;
        k = down(k);
      }
      if (line.length > 5) lines.push(soften(wander(line)));
    }
    return lines;
  },
};

/** Water does not run in the eight directions of a grid: average the corners away, then let it find its own way a little. */
function wander(line) {
  let l = line;
  for (let round = 0; round < 3; round++) {
    l = l.map((p, i) => {
      const w = Math.min(5, i, l.length - 1 - i);
      let x = 0, y = 0;
      for (let k = -w; k <= w; k++) {
        x += l[i + k][0];
        y += l[i + k][1];
      }
      return [x / (2 * w + 1), y / (2 * w + 1), p[2]];
    });
  }
  return l.map(([x, y, f], i) => {
    const e = Math.min(1, i / 6, (l.length - 1 - i) / 6), k = 4.2 * e;
    return [x + k * noise2(x / 21, y / 21, 61), y + k * noise2(x / 21, y / 21, 62), f];
  });
}

/** Cuts the corners off a line. */
function soften(line) {
  if (line.length < 3) return line;
  const out = [line[0]];
  for (let i = 0; i < line.length - 1; i++) {
    const a = line[i], b = line[i + 1];
    out.push(a.map((v, k) => v * 0.75 + b[k] * 0.25), a.map((v, k) => v * 0.25 + b[k] * 0.75));
  }
  out.push(line[line.length - 1]);
  return out;
}

/**
 * The wood. In 1726 it covered everything but the meadow where the cow lay down.
 * It was pushed back for two hundred years and has been coming back ever since.
 */
const Wood = {
  /** How far from the middle the clearing reached, by year. */
  reach: [[1726, 95], [1740, 150], [1760, 205], [1800, 290], [1850, 395], [1890, 480], [1910, 520], [1950, 540]],

  clearedIn(d) {
    const r = Wood.reach;
    if (d <= r[0][1]) return 1700;
    for (let i = 1; i < r.length; i++) if (d <= r[i][1]) return mix(r[i - 1][0], r[i][0], (d - r[i - 1][1]) / (r[i][1] - r[i - 1][1]));
    return 9999;
  },

  /** How well trees like it here, from 0 to 1. */
  suits(x, y) {
    const k = Land.cell(x, y), h = Land.at(x, y), s = Land.steep(x, y);
    if (Land.toWater(x, y) < 4.5) return 0;
    let w = smooth(1690, 1560, h + 40 * noise2(x / 60, y / 60, 5));
    w *= smooth(50, 41, s);
    w *= 1 - smooth(70, 150, Land.slide[k]) * 0.96;
    w *= smooth(-0.75, -0.35, noise2(x / 130, y / 130, 9) + (h > 1250 ? 0.25 : 0));
    return w;
  },

  plant(scale) {
    const out = [], r = stream(1726), taken = [];
    for (const h of Z.houses) taken.push([h.x, h.y, 17]);
    for (const p of Z.places) if (p.key !== 'name') taken.push([p.x, p.y, p.key === 'church' || p.key === 'graves' ? 34 : p.key === 'cow' ? 40 : 15]);
    const put = (step, inside, outside) => {
      for (let gx = step / 2; gx < Land.SIZE; gx += step) for (let gy = step / 2; gy < Land.SIZE; gy += step) {
        const x = gx + (r() - 0.5) * step * 0.95, y = gy + (r() - 0.5) * step * 0.95, pick = r(), size = r(), phase = r();
        if (x < 4 || y < 4 || x > 2556 || y > 2556) continue;
        const d = Math.hypot((x - Land.CX) * 0.86, y - Land.CY - 30);
        if (d < inside || d >= outside) continue;
        const w = Wood.suits(x, y);
        if (w < 0.25 || pick > w * 1.1) continue;
        const h = Land.at(x, y);
        const far = d * (1 + 0.2 * noise2(x / 75, y / 75, 3)) + 26 * noise2(x / 22, y / 22, 4) + (Land.steep(x, y) > 27 ? 90 : 0) - (y < 1120 ? 40 : 0);
        const cleared = Wood.clearedIn(far);
        // It comes back from the edge inward, first where the ground is steep and nobody mows.
        let back = cleared > 9000 ? 9999 : 1953 + (1 - clamp(far / 545)) * 68 + 16 * noise2(x / 40, y / 40, 6) - (Land.steep(x, y) > 20 ? 9 : 0);
        for (const [hx, hy, gap] of taken) {
          const e = Math.hypot(x - hx, y - hy);
          if (e < gap) back = Math.max(back, e < 8 && gap === 17 ? 2006 : 9999);
        }
        const high = smooth(1150, 1390, h + 60 * noise2(x / 45, y / 45, 2)) + (y < 1080 ? 0.18 : 0);
        const conifer = phase < high * 0.92 + 0.05;
        out.push({ x, y, h, size: (conifer ? 17 + size * 11 : 13 + size * 8) * scale * mix(1, 0.62, smooth(1450, 1660, h)), kind: conifer ? Math.floor(pick * 97) % 3 : 3 + (Math.floor(pick * 89) % 3), cleared, back, phase });
      }
    };
    put(11.5 * scale, 0, 640);
    put(17.5 * scale, 640, 9999);
    return out;
  },
};
