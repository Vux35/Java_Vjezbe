// ---- trees, painted once on a sheet and planted eighteen thousand times ----------------

/**
 * The sheet has ten columns and two rows: in leaf above, bare below. It does not hold
 * colours but instructions. Red: light and dark. Green: how much of it is leaf rather
 * than wood. Blue: where snow would lie. The season decides the rest.
 */
const TREE_COLUMNS = 10;
const TREE_KINDS = { spruce: 0, fir: 1, pine: 2, beech: 3, maple: 4, ash: 5, walnut: 6, linden: 7, plum: 8, apple: 9, pear: 9, cherry: 8 };

function treeSheet() {
  const W = 200, H = 280, c = document.createElement('canvas');
  c.width = W * TREE_COLUMNS;
  c.height = H * 2;
  const g = c.getContext('2d'), r = stream(1908);
  const paint = (light, leaf, snow, a = 1) => `rgba(${Math.round(clamp(light) * 255)},${Math.round(clamp(leaf) * 255)},${Math.round(clamp(snow) * 255)},${a})`;
  const cell = (col, row, draw) => {
    g.save();
    g.beginPath();
    g.rect(col * W + 1, row * H + 1, W - 2, H - 2);
    g.clip();
    g.translate(col * W + W / 2, (row + 1) * H - 7);
    draw();
    g.restore();
  };

  const conifer = (droop, wide, tiers, gappy) => {
    g.fillStyle = paint(0.32, 0, 0);
    g.beginPath();
    g.moveTo(-5, 2);
    g.lineTo(-1.5, -H * 0.9);
    g.lineTo(1.5, -H * 0.9);
    g.lineTo(5, 2);
    g.fill();
    for (let t = 0; t < tiers; t++) {
      const u = t / (tiers - 1), y = -26 - (H - 46) * u, half = wide * Math.pow(1 - u, 0.82) + 5;
      const layers = [[0.34, 0, 5, 1.0], [0.55, 0, 0, 0.94], [0.72, 0.9, -5, 0.8]];
      for (const [light, snow, dy, reach] of layers) {
        const n = Math.max(5, Math.round(half * 0.62));
        for (let i = 0; i < n; i++) {
          const s = (i / (n - 1)) * 2 - 1, x = s * half * reach;
          if (gappy && r() < 0.16) continue;
          const len = (15 + r() * 9) * (1 - u * 0.55), fall = droop * Math.abs(s) * 13 * (1 - u * 0.4) + dy;
          g.strokeStyle = paint(light + (r() - 0.5) * 0.17, 1, snow * (0.5 + 0.5 * r()));
          g.lineWidth = (2.1 + r() * 2.1) * (1 - u * 0.35);
          g.lineCap = 'round';
          g.beginPath();
          g.moveTo(x * 0.72, y + fall - 4);
          g.quadraticCurveTo(x * 0.95, y + fall - 1, x + s * len * 0.35, y + fall + len * 0.42);
          g.stroke();
        }
      }
    }
    g.strokeStyle = paint(0.6, 1, 0.6);
    g.lineWidth = 2.2;
    g.beginPath();
    g.moveTo(0, -H + 26);
    g.lineTo(0, -H + 12);
    g.stroke();
  };

  /** Branches that divide the way coral does, as the village painters did them. */
  const limb = (x, y, a, len, w, depth, spread, tips, snowy) => {
    const bend = (r() - 0.5) * 0.5, x1 = x + Math.cos(a) * len, y1 = y + Math.sin(a) * len;
    const mx = x + Math.cos(a + bend) * len * 0.5, my = y + Math.sin(a + bend) * len * 0.5;
    g.strokeStyle = paint(0.34 + r() * 0.16, 0, 0);
    g.lineWidth = w;
    g.lineCap = 'round';
    g.beginPath();
    g.moveTo(x, y);
    g.quadraticCurveTo(mx, my, x1, y1);
    g.stroke();
    if (snowy && w > 0.9 && Math.abs(Math.cos(a)) > 0.3) {
      g.strokeStyle = paint(0.8, 0, 1);
      g.lineWidth = w * 0.55;
      g.beginPath();
      g.moveTo(x, y - w * 0.4);
      g.quadraticCurveTo(mx, my - w * 0.5, x1, y1 - w * 0.4);
      g.stroke();
    }
    if (depth === 0) {
      tips.push([x1, y1]);
      return;
    }
    const n = depth > 3 ? 3 : 2 + (r() < 0.5 ? 1 : 0);
    for (let i = 0; i < n; i++) {
      const s = n === 1 ? 0 : (i / (n - 1)) * 2 - 1;
      limb(x1, y1, a + s * spread * (0.75 + r() * 0.5) + (r() - 0.5) * 0.2 + (-Math.PI / 2 - a) * 0.1, len * (0.66 + r() * 0.16), w * 0.62, depth - 1, spread, tips, snowy);
    }
  };

  /** A crown is a heap of round clumps, each dark below and dabbed with light above. */
  const leafy = (trunk, limbs, wide, high, count, dab, seed, w) => {
    const run = stream(seed), clumps = [], mid = -trunk - high * 0.86;
    for (const a of limbs) {
      g.strokeStyle = paint(0.36, 0, 0);
      g.lineCap = 'round';
      g.lineWidth = w * 0.6;
      g.beginPath();
      g.moveTo(0, -trunk * 0.8);
      g.quadraticCurveTo(Math.sin(a) * high * 0.4, -trunk - high * 0.3, Math.sin(a) * wide * 0.8, mid);
      g.stroke();
    }
    g.strokeStyle = paint(0.34, 0, 0);
    g.lineWidth = w;
    g.beginPath();
    g.moveTo(0, 0);
    g.quadraticCurveTo(w * 0.3, -trunk * 0.5, 0, -trunk - high * 0.4);
    g.stroke();
    g.fillStyle = paint(0.34, 0, 0);
    g.beginPath();
    g.moveTo(-w * 1.15, 3);
    g.quadraticCurveTo(-w * 0.4, -trunk * 0.16, -w * 0.45, -trunk * 0.4);
    g.lineTo(w * 0.45, -trunk * 0.4);
    g.quadraticCurveTo(w * 0.4, -trunk * 0.16, w * 1.15, 3);
    g.fill();
    for (let i = 0; i < count; i++) {
      // Even over the disc, a little fuller below the middle than above it.
      const t = (i + 0.5) / count, d = Math.sqrt(t) * 0.9, a = i * 2.39996 + run() * 0.7;
      const x = Math.cos(a) * d * wide, y = mid - Math.sin(a) * d * high * (Math.sin(a) > 0 ? 1 : 0.8);
      clumps.push([x, y, dab * (3.1 + run() * 1.5) * (1 - 0.25 * d)]);
    }
    clumps.sort((p, q) => q[1] - p[1] + (run() - 0.5) * 12);
    for (const [x, y, size] of clumps) {
      const up = clamp(0.5 - (y - mid) / (2.1 * high)), side = clamp(0.5 + x / (2.2 * wide));
      const base = 0.2 + 0.3 * up - 0.1 * side;
      g.fillStyle = paint(base, 1, 0);
      g.beginPath();
      g.ellipse(x, y + size * 0.1, size * 1.04, size * 0.96, 0, 0, TAU);
      g.fill();
      const dabs = [];
      for (let i = 0; i < 26; i++) {
        const a = run() * TAU, d = Math.sqrt(run()) * size, px = Math.cos(a) * d, py = Math.sin(a) * d;
        dabs.push([x + px, y + py, base + 0.02 + 0.6 * clamp(0.4 - py / size * 0.66 - px / size * 0.3) + (run() - 0.5) * 0.12, py / size]);
      }
      dabs.sort((p, q) => p[2] - q[2]);
      for (const [px, py, v, h] of dabs) {
        g.fillStyle = paint(v, 1, h < -0.2 ? 0.55 : 0);
        g.beginPath();
        g.ellipse(px, py, dab * (0.62 + run() * 0.4), dab * (0.36 + run() * 0.22), run() * 3, 0, TAU);
        g.fill();
      }
    }
  };
  /** Bare: a leader with limbs up its length, longest a third of the way, so that the outline is an egg. */
  const bare = (trunk, limbs, wide, high, count, dab, seed, w) => {
    const tips = [], top = trunk + high * 1.72;
    const lean = (r() - 0.5) * 10;
    g.fillStyle = paint(0.34, 0, 0);
    g.beginPath();
    g.moveTo(-w * 1.05, 3);
    g.quadraticCurveTo(-w * 0.42, -trunk * 0.2, -w * 0.42, -trunk * 0.7);
    g.lineTo(lean - 1, -top * 0.86);
    g.lineTo(lean + 1, -top * 0.86);
    g.lineTo(w * 0.42, -trunk * 0.7);
    g.quadraticCurveTo(w * 0.42, -trunk * 0.2, w * 1.05, 3);
    g.fill();
    const n = 11 + Math.round(wide / 12);
    for (let i = 0; i < n; i++) {
      const u = i / (n - 1), y = -trunk * 0.92 - (top * 0.86 - trunk * 0.92) * Math.pow(u, 0.9), side = i % 2 ? 1 : -1;
      const reach = wide * 0.62 * Math.sin(Math.PI * (0.2 + 0.74 * u)) * (0.85 + r() * 0.3), a = -Math.PI / 2 + side * (1.05 - 0.62 * u + (r() - 0.5) * 0.2);
      limb(lean * (-y / top), y, a, Math.max(9, reach * 0.5), w * (0.52 - 0.36 * u), 3, 0.42, tips, true);
    }
    limb(lean, -top * 0.85, -Math.PI / 2, high * 0.14, w * 0.2, 2, 0.4, tips, true);
    for (const [x, y] of tips) for (let i = 0; i < 2; i++) {
      const a = Math.atan2(y + trunk + high * 0.6, x) + (r() - 0.5) * 1.3;
      g.strokeStyle = paint(0.42, 0, 0.35);
      g.lineWidth = 0.8;
      g.beginPath();
      g.moveTo(x, y);
      g.lineTo(x + Math.cos(a) * 7, y + Math.sin(a) * 7);
      g.stroke();
    }
  };

  // Trunk, first limbs, how wide and how high the crown is, clumps, size of a dab, seed, thickness.
  const crowns = [
    [62, [-0.7, 0.7], 62, 88, 30, 5.6, 40, 11], [46, [-0.8, 0.1, 0.8], 78, 84, 34, 6.2, 41, 12], [70, [-0.6, 0.5], 56, 84, 26, 5.4, 42, 10],
    [36, [-1, -0.3, 0.9], 88, 78, 36, 6.6, 43, 17], [44, [-0.8, 0, 0.8], 76, 96, 38, 6, 44, 15], [28, [-0.9, 0.2, 0.9], 66, 62, 24, 5.8, 45, 8], [32, [-0.8, 0.8], 68, 72, 26, 5.8, 46, 10],
  ];
  const cone = [[1.0, 50, 15, false], [0.45, 45, 18, false], [0.75, 57, 11, true]];
  for (let row = 0; row < 2; row++) cone.forEach((a, i) => cell(i, row, () => conifer(...a)));
  crowns.forEach((a, i) => cell(3 + i, 0, () => leafy(...a)));
  crowns.forEach((a, i) => cell(3 + i, 1, () => bare(...a)));
  return c;
}

const TREE_V = `
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aPlace;     // where, how tall
layout(location = 2) in vec4 aKind;      // column, chance, year cleared, year it came back
layout(location = 3) in vec2 aMore;      // how wide for its height, the year it fell
out vec2 vAt;
out vec3 vPlace;
out float vChance, vKind, vHigh;
flat out float vLit;
uniform mat4 uAll;
uniform vec3 uEye;
uniform float uYear, uAutumn, uBare, uTime, uWind;
uniform sampler2D uShadow;
float grown() {
  float old = uYear < aKind.z ? 1.0 : 0.0;
  float young = uYear > aKind.w ? min(1.0, 0.12 + (uYear - aKind.w) / 38.0) : 0.0;
  return uYear > aMore.y ? 0.0 : max(old, young);
}
void main() {
  float size = grown() * aPlace.w;
  vec3 root = aPlace.xyz;
  vec3 away = root - uEye;
  vec2 side = normalize(vec2(-away.z, away.x));
  float w = size * aMore.x * (0.92 + 0.16 * aKind.y);
  float mirror = fract(aKind.y * 7.0) < 0.5 ? -1.0 : 1.0;
  float sway = sin(uTime * (0.9 + aKind.y) + aKind.y * 40.0) * uWind * aCorner.y * aCorner.y * size * 0.012;
  vec3 p = root + vec3(side.x, 0.0, side.y) * (aCorner.x * w + sway) + vec3(0.0, aCorner.y * size - size * 0.02, 0.0);
  gl_Position = size < 0.3 ? vec4(2.0, 2.0, 2.0, 1.0) : uAll * vec4(p, 1.0);
  float fallen = step(3.0, aKind.x) * smoothstep(aKind.y * 0.7, aKind.y * 0.7 + 0.3, uBare);
  vAt = vec2((aKind.x + 0.5 + aCorner.x * mirror * 0.985) / ${TREE_COLUMNS}.0, 1.0 - (aCorner.y * 0.99 + 0.005) * 0.5 - (fallen < 0.5 ? 0.5 : 0.0));
  vPlace = p;
  vChance = aKind.y;
  vKind = aKind.x;
  vHigh = aCorner.y;
  vLit = texture(uShadow, vec2(root.x, -root.z) / 2560.0).r;
}`;

const TREE_F = `
in vec2 vAt;
in vec3 vPlace;
in float vChance, vKind, vHigh;
flat in float vLit;
out vec4 color;
${AIR}
uniform sampler2D uSheet;
uniform float uYear, uAutumn, uBare, uSnow, uTreeSnow, uSpring;
void main() {
  vec4 t = texture(uSheet, vAt);
  if (t.a < 0.35) discard;
  t.rgb /= t.a;
  float v = t.r;
  vec3 leaf;
  if (vKind < 2.5) {
    leaf = mix(vec3(0.085, 0.20, 0.155), vec3(0.255, 0.42, 0.30), v);
    leaf = mix(leaf, leaf * vec3(1.18, 1.05, 0.8), vChance * 0.5);
  } else {
    vec3 green = mix(vec3(0.13, 0.27, 0.15), vec3(0.47, 0.60, 0.28), v);
    green = mix(green, mix(vec3(0.32, 0.45, 0.16), vec3(0.72, 0.80, 0.42), v), uSpring);
    green *= 0.88 + 0.24 * fract(vChance * 13.0);
    float turn = smoothstep(vChance * 0.55, vChance * 0.55 + 0.35, uAutumn);
    vec3 fire = fract(vChance * 5.0) < 0.33 ? vec3(0.70, 0.20, 0.10) : fract(vChance * 5.0) < 0.7 ? vec3(0.86, 0.47, 0.13) : vec3(0.88, 0.68, 0.24);
    vec3 warm = fire * (0.42 + 0.78 * v);
    leaf = mix(green, warm, turn);
    if (vKind > 7.5) leaf = mix(leaf, mix(vec3(0.75, 0.66, 0.62), vec3(1.0, 0.96, 0.93), v), uSpring * step(0.5, v + 0.2));   // fruit trees in flower
  }
  vec3 wood = mix(vec3(0.16, 0.17, 0.15), vec3(0.45, 0.43, 0.37), v);
  if (vKind > 2.5 && vKind < 3.5) wood = mix(wood, vec3(0.56, 0.58, 0.54), 0.45);
  vec3 c = mix(wood, leaf, t.g);
  c = mix(c, vec3(0.89, 0.94, 0.91), smoothstep(1.02 - uTreeSnow, 1.25 - uTreeSnow, t.b * (0.75 + 0.5 * v) + 0.12));
  float body = 0.62 + 0.55 * vHigh;
  float facing = clamp(0.72 + 0.4 * dot(normalize(uSunDir.xz + 1e-5), normalize(uEye.xz - vPlace.xz)), 0.3, 1.1);
  vec3 light = uShade * (0.7 + 0.42 * vHigh) + uSunlight * vLit * facing * body * 0.85 + uMoonlight * 0.75;
  c = c * light + c * windowsAt(vPlace) * (1.0 - vHigh) * 1.3;
  color = vec4(distance_(c, vPlace), clamp((t.a - 0.35) * 3.0, 0.0, 1.0));
}`;

/** Everything that decides how the year looks on one day of it. */
function seasonOf(day) {
  const snow = Weather.snow(day), y = Day.year(day), d = day - Day.of(y, 1, 1);
  // A cold September brings the colour forward and a warm one holds it back.
  const shift = clamp((Weather.temp(Day.of(y, 9, 15)) - 11) * 1.6, -9, 9), late = clamp((6 - Weather.temp(Day.of(y, 4, 10))) * 1.8, -10, 12);
  const s = {
    snow: clamp(1 - Math.exp(-snow / 34)) * 1.12,
    autumn: d > 200 ? smooth(262 + shift, 296 + shift, d) : 0,
    bare: d > 200 ? smooth(290 + shift, 318 + shift, d) : 1 - smooth(110 + late, 136 + late, d),
    spring: smooth(112 + late, 126 + late, d) * (1 - smooth(140 + late, 165 + late, d)),
    green: smooth(88 + late, 130 + late, d) * (1 - smooth(255, 300, d)),
    gold: Math.max(smooth(212, 262, d), 1 - smooth(80 + late, 122 + late, d)),
    cm: snow,
  };
  s.treeSnow = clamp(snow > 4 ? 0.35 + snow / 130 + wave(day / 9, 3) * 0.35 : 0) * (d > 100 && d < 290 ? 0.5 : 1);
  const lush = hex('#66904a'), may = hex('#86ad4e'), late_ = hex('#85924a'), dead = hex('#a99d62');
  let grass = V3.mix(dead, may, smooth(92 + late, 128 + late, d));
  grass = V3.mix(grass, lush, smooth(140, 175, d));
  grass = V3.mix(grass, late_, smooth(205, 260, d));
  grass = V3.mix(grass, dead, smooth(275, 320, d));
  s.grass = grass;
  s.straw = hex('#c2ae68');
  // What grows in the fields.
  const ripe = smooth(172, 205, d), cut = smooth(214, 222, d), up = smooth(105 + late, 150 + late, d), rgb = (c) => `rgb(${c.map((v) => Math.round(clamp(v) * 255)).join(',')})`;
  const soil = hex('#7a6248'), dark = hex('#5d4a37');
  const barley = V3.mix(V3.mix(V3.mix(soil, hex('#7da04e'), up), hex('#d6b255'), ripe), hex('#c0a869'), cut);
  const potato = V3.mix(V3.mix(soil, hex('#55803f'), smooth(140, 170, d)), hex('#8a7a4c'), smooth(228, 262, d));
  const cabbage = V3.mix(V3.mix(soil, hex('#86aa8a'), smooth(150, 185, d)), soil, smooth(285, 300, d));
  const hay = V3.mix(V3.mix(grass, hex('#9cb457'), smooth(130, 160, d) * 0.7), hex('#bdb266'), smooth(183, 196, d) * (1 - smooth(225, 262, d)));
  s.fields = {
    key: Math.floor(d / 6),
    barley: [rgb(barley), rgb(V3.mix(barley, dark, 0.35))], potato: [rgb(V3.mix(potato, soil, 0.25)), rgb(V3.mix(potato, hex('#35592c'), 0.5 * smooth(140, 170, d)))],
    cabbage: [rgb(V3.mix(cabbage, soil, 0.45)), rgb(cabbage)], hay: [rgb(hay), rgb(V3.scale(hay, 0.86))], path: 'rgb(196,178,126)', earth: 'rgb(178,160,112)',
  };
  return s;
}
