// ---- sun, moon and stars over 43 degrees north -----------------------------------

const Sky = {
  LAT: 42.95 * Math.PI / 180,
  LON: 19.3,

  /** Days since noon on 1 January 2000. */
  n: (day, hour) => Math.floor(day) + DAY0 + 2440587.5 - 2451545 + (hour - Sky.LON / 15) / 24,

  horizontal(lambda, beta, n) {
    const r = Math.PI / 180, s = (d) => Math.sin(d * r), c = (d) => Math.cos(d * r), eps = 23.439 - 0.0000004 * n;
    const x = c(beta) * c(lambda), y = c(eps) * c(beta) * s(lambda) - s(eps) * s(beta), z = s(eps) * c(beta) * s(lambda) + c(eps) * s(beta);
    return Sky.place(Math.atan2(y, x), Math.asin(z), n);
  },

  /** Right ascension and declination, in radians, to {altitude, azimuth}. */
  place(ra, dec, n) {
    const ha = Sky.turn(n) - ra, L = Sky.LAT;
    const alt = Math.asin(Math.sin(L) * Math.sin(dec) + Math.cos(L) * Math.cos(dec) * Math.cos(ha));
    const az = Math.atan2(-Math.cos(dec) * Math.sin(ha), Math.sin(dec) * Math.cos(L) - Math.cos(dec) * Math.cos(ha) * Math.sin(L));
    return { alt, az: (az + TAU) % TAU };
  },

  /** How far the stars have turned. */
  turn: (n) => ((280.46061837 + 360.98564736629 * n + Sky.LON) % 360) * Math.PI / 180,

  sun(day, hour) {
    const n = Sky.n(day, hour), r = Math.PI / 180, g = (357.528 + 0.9856003 * n) * r;
    return Sky.horizontal(280.46 + 0.9856474 * n + 1.915 * Math.sin(g) + 0.02 * Math.sin(2 * g), 0, n);
  },

  moon(day, hour) {
    const n = Sky.n(day, hour), t = n / 36525, r = Math.PI / 180, s = (d) => Math.sin(d * r);
    const lambda = 218.32 + 481267.881 * t + 6.29 * s(135 + 477198.87 * t) - 1.27 * s(259.3 - 413335.36 * t) + 0.66 * s(235.7 + 890534.22 * t)
      + 0.21 * s(269.9 + 954397.74 * t) - 0.19 * s(357.5 + 35999.05 * t) - 0.11 * s(186.5 + 966404.03 * t);
    const beta = 5.13 * s(93.3 + 483202.02 * t) + 0.28 * s(228.2 + 960400.89 * t) - 0.28 * s(318.3 + 6003.15 * t) - 0.17 * s(217.6 - 407332.21 * t);
    const g = 357.528 + 0.9856003 * n, sun = 280.46 + 0.9856474 * n + 1.915 * s(g) + 0.02 * s(2 * g);
    const p = Sky.horizontal(lambda, beta, n), elong = (((lambda - sun) % 360) + 360) % 360;
    p.lit = (1 - Math.cos(elong * r) * Math.cos(beta * r)) / 2;
    p.age = elong / 360 * 29.530589;
    return p;
  },

  /** A direction in the picture: east, up, south. */
  toward: ({ alt, az }) => [Math.cos(alt) * Math.sin(az), Math.sin(alt), -Math.cos(alt) * Math.cos(az)],

  phaseName(age) {
    const names = ['new moon', 'a young moon', 'a half moon, growing', 'a moon nearly full', 'full moon', 'a moon just past full', 'a half moon, shrinking', 'an old moon'];
    return names[Math.floor(((age + 29.53 / 16) % 29.53) / 29.53 * 8)];
  },

  WONDERS: [['comet', 1744, 1, 10, 1744, 3, 14], ['comet', 1759, 4, 20, 1759, 5, 28], ['comet', 1769, 8, 20, 1769, 10, 5], ['haze', 1783, 6, 20, 1783, 8, 30],
    ['comet', 1811, 9, 1, 1811, 12, 20], ['eclipse', 1820, 9, 7, 1820, 9, 7, 15.2], ['comet', 1835, 10, 5, 1835, 11, 1], ['eclipse', 1842, 7, 8, 1842, 7, 8, 6.9], ['comet', 1843, 3, 5, 1843, 4, 2],
    ['comet', 1858, 9, 10, 1858, 10, 28], ['aurora', 1859, 9, 2, 1859, 9, 3], ['comet', 1861, 6, 29, 1861, 7, 20], ['aurora', 1870, 10, 24, 1870, 10, 26], ['comet', 1882, 9, 17, 1882, 11, 5],
    ['glow', 1883, 11, 28, 1884, 2, 20], ['bright', 1908, 6, 30, 1908, 7, 2], ['comet', 1910, 5, 5, 1910, 6, 5], ['eclipse', 1914, 8, 21, 1914, 8, 21, 13.6], ['eclipse', 1936, 6, 19, 1936, 6, 19, 5.2],
    ['aurora', 1938, 1, 25, 1938, 1, 26], ['eclipse', 1961, 2, 15, 1961, 2, 15, 8.75], ['comet', 1976, 3, 1, 1976, 3, 25], ['comet', 1997, 3, 10, 1997, 4, 25],
    ['eclipse', 1999, 8, 11, 1999, 8, 11, 12.6], ['aurora', 2003, 11, 20, 2003, 11, 20], ['comet', 2020, 7, 10, 2020, 7, 25], ['aurora', 2024, 5, 10, 2024, 5, 11]],

  wonder(day) {
    for (const w of Sky.WONDERS) {
      const a = Day.of(w[1], w[2], w[3]), b = Day.of(w[4], w[5], w[6]);
      if (day >= a && day < b + 1) return { kind: w[0], through: (day - a) / Math.max(1, b - a), hour: w[7], year: w[1] };
    }
    return null;
  },

  // Name, right ascension in hours, declination in degrees, brightness.
  BRIGHT: [[6.752, -16.72, -1.46], [14.261, 19.18, -0.05], [18.616, 38.78, 0.03], [5.278, 46, 0.08], [5.242, -8.2, 0.13], [7.655, 5.22, 0.34], [5.919, 7.41, 0.5],
    [19.846, 8.87, 0.76], [4.599, 16.51, 0.86], [13.42, -11.16, 0.97], [16.49, -26.43, 1.06], [7.755, 28.03, 1.14], [22.961, -29.62, 1.16], [20.69, 45.28, 1.25],
    [10.139, 11.97, 1.39], [7.577, 31.89, 1.58], [5.419, 6.35, 1.64], [5.438, 28.61, 1.65], [5.604, -1.2, 1.69], [5.679, -1.94, 1.77], [5.533, -0.3, 2.23],
    [5.796, -9.67, 2.07], [12.9, 55.96, 1.76], [11.062, 61.75, 1.79], [11.031, 56.38, 2.34], [11.897, 53.69, 2.41], [12.257, 57.03, 3.31], [13.399, 54.93, 2.23],
    [13.792, 49.31, 1.85], [2.53, 89.26, 1.97], [14.845, 74.16, 2.07], [15.345, 71.83, 3], [3.405, 49.86, 1.79], [3.136, 40.96, 2.12], [0.675, 56.54, 2.24],
    [0.153, 59.15, 2.28], [0.945, 60.72, 2.15], [1.43, 60.24, 2.68], [1.907, 63.67, 3.35], [0.14, 29.09, 2.07], [1.162, 35.62, 2.07], [2.065, 42.33, 2.1],
    [23.079, 15.21, 2.49], [23.063, 28.08, 2.44], [0.221, 15.18, 2.83], [21.736, 9.88, 2.38], [2.12, 23.46, 2.01], [0.727, -17.99, 2.04], [3.038, 4.09, 2.54],
    [11.818, 14.57, 2.14], [10.333, 19.84, 2.01], [9.46, -8.66, 1.99], [6.629, 16.4, 1.93], [7.14, -26.39, 1.83], [6.977, -28.97, 1.5], [6.378, -17.96, 1.98],
    [5.995, 44.95, 1.9], [15.578, 26.71, 2.22], [17.582, 12.56, 2.08], [17.943, 51.49, 2.24], [20.37, 40.26, 2.23], [20.77, 33.97, 2.48], [19.512, 27.96, 3.05],
    [19.75, 45.13, 2.87], [18.921, -26.3, 2.05], [18.403, -34.38, 1.79], [17.56, -37.1, 1.62], [16.006, -22.62, 2.29], [16.091, -19.81, 2.56], [15.283, -9.38, 2.61],
    [14.75, 27.07, 2.35], [3.791, 24.11, 2.85], [3.819, 24.05, 3.62], [3.748, 24.11, 3.7], [3.763, 24.37, 3.87], [3.772, 23.95, 4.14], [3.753, 24.47, 4.29],
    [4.33, 15.63, 3.65], [4.382, 17.54, 3.76], [4.477, 19.18, 3.53], [4.478, 15.87, 3.4], [5.545, -17.82, 2.58], [7.453, 8.29, 2.89], [13.036, 10.96, 2.85],
    [12.934, 38.32, 2.89], [14.073, 64.38, 3.67], [21.31, 62.59, 2.45]],
};

// ---- what all this does to the colours -------------------------------------------

/** Colours at certain heights of the sun, in degrees: zenith, horizon, glow around the sun, light in the shade, sunlight. */
const LIGHT = [
  [-16, '#071917', '#12352f', '#12352f', [0.115, 0.185, 0.185], [0, 0, 0]],
  [-9, '#0b2928', '#25524b', '#3b6457', [0.16, 0.235, 0.235], [0, 0, 0]],
  [-4, '#1c474b', '#7f8a77', '#cf8258', [0.24, 0.295, 0.3], [0, 0, 0]],
  [0, '#386b73', '#d3a67d', '#ee9c5c', [0.33, 0.37, 0.38], [0.45, 0.2, 0.07]],
  [5, '#5a9094', '#e6cda2', '#f7cd86', [0.43, 0.47, 0.47], [0.95, 0.62, 0.34]],
  [14, '#70a5a6', '#dfe2cb', '#f3e6bd', [0.5, 0.555, 0.555], [1.02, 0.88, 0.68]],
  [40, '#7aaead', '#dde8db', '#eef0d8', [0.54, 0.6, 0.6], [1.08, 1.01, 0.88]],
].map(([a, z, h, g, amb, sun]) => [a, hex(z), hex(h), hex(g), amb, sun]);

function lightAt(day, hour, overcast = 0) {
  const sun = Sky.sun(day, hour), moon = Sky.moon(day, hour), a = sun.alt * 180 / Math.PI, w = Sky.wonder(day);
  let i = 0;
  while (i < LIGHT.length - 2 && a > LIGHT[i + 1][0]) i++;
  const t = clamp((a - LIGHT[i][0]) / (LIGHT[i + 1][0] - LIGHT[i][0]));
  const pick = (k) => V3.mix(LIGHT[i][k], LIGHT[i + 1][k], t);
  const o = { sun, moon, sunDir: Sky.toward(sun), moonDir: Sky.toward(moon), zenith: pick(1), horizon: pick(2), glow: pick(3), shade: pick(4), sunlight: pick(5), day: smooth(-8, 4, a), dark: smooth(-5, -12, a) };
  const moonUp = smooth(-0.02, 0.12, moon.alt) * (0.15 + 0.85 * moon.lit) * o.dark;
  o.moonlight = V3.scale([0.2, 0.31, 0.315], moonUp * (1 - overcast * 0.8));
  o.shade = V3.add(o.shade, V3.scale([0.05, 0.08, 0.08], moonUp));
  o.eclipse = 0;
  if (w && w.kind === 'eclipse') o.eclipse = smooth(1.25, 0.12, Math.abs(hour - w.hour)) * (w.year === 1961 ? 0.97 : 0.8);
  if (w && w.kind === 'bright') {
    const k = o.dark * 0.8;
    o.zenith = V3.mix(o.zenith, hex('#5f8f8c'), k * 0.55);
    o.horizon = V3.mix(o.horizon, hex('#d9cfa6'), k * 0.75);
    o.shade = V3.mix(o.shade, [0.38, 0.41, 0.38], k);
  }
  if (w && (w.kind === 'glow' || w.kind === 'haze')) {
    const k = w.kind === 'glow' ? smooth(8, 0, Math.abs(a + 1)) : o.day * 0.6;
    o.horizon = V3.mix(o.horizon, hex(w.kind === 'glow' ? '#b8322a' : '#c9a07a'), k * 0.8);
    o.glow = V3.mix(o.glow, hex('#d8432b'), k * 0.7);
    if (w.kind === 'haze') o.sunlight = V3.scale(o.sunlight, 0.55);
  }
  if (o.eclipse) {
    const k = 1 - o.eclipse * 0.93;
    for (const n of ['zenith', 'horizon', 'glow', 'shade']) o[n] = V3.mix(V3.scale(o[n], k), LIGHT[1][n === 'shade' ? 4 : 1], o.eclipse * 0.5);
    o.sunlight = V3.scale(o.sunlight, k);
  }
  if (overcast > 0) {
    const grey = V3.mix(hex('#0d2321'), hex('#a9bcb4'), o.day), low = V3.mix(hex('#17322e'), hex('#c4d0c6'), o.day);
    o.zenith = V3.mix(o.zenith, grey, overcast * 0.85);
    o.horizon = V3.mix(o.horizon, low, overcast * 0.8);
    o.glow = V3.mix(o.glow, low, overcast * 0.9);
    o.sunlight = V3.scale(o.sunlight, 1 - overcast * 0.85);
    o.shade = V3.mix(o.shade, V3.scale(o.shade, 1.06), overcast);
  }
  o.aurora = w && w.kind === 'aurora' ? o.dark : 0;
  o.comet = w && w.kind === 'comet' ? { strength: o.dark * Math.sin(Math.PI * clamp(w.through, 0.08, 0.92)), through: w.through, year: w.year } : null;
  o.starlight = o.dark * (1 - overcast) * (w && w.kind === 'bright' ? 0.15 : 1) + (o.eclipse > 0.9 ? 0.4 : 0);
  return o;
}

const SKY_V = `
in vec2 aAt;
out vec2 vAt;
void main() { vAt = aAt; gl_Position = vec4(aAt, 0.9999, 1.0); }`;

const SKY_F = `
in vec2 vAt;
out vec4 color;
uniform mat4 uBack;
uniform vec3 uEye, uZenith, uHorizon, uGlow, uSunDir, uMoonDir, uCometDir;
uniform float uDark, uLit, uAge, uAurora, uOvercast, uTime, uEclipse, uSnow, uDay, uComet;
uniform sampler2D uBrush;

float hash(float n) { return fract(sin(n * 127.1) * 43758.5453); }
float wave(float x, float s) { float i = floor(x), f = fract(x); f = f * f * (3.0 - 2.0 * f); return mix(hash(i + s), hash(i + 1.0 + s), f); }
/** Height of a far ridge, as an angle, going round the horizon. */
float ridge(float a, float s, float k) {
  float x = a / 6.2831853;
  return (wave(x * k, s) * 0.55 + wave(x * k * 2.0 + 3.0, s + 9.0) * 0.28 + wave(x * k * 5.0, s + 31.0) * 0.12 + wave(x * k * 11.0, s + 57.0) * 0.05);
}
void main() {
  vec4 far = uBack * vec4(vAt, 1.0, 1.0);
  vec3 dir = normalize(far.xyz / far.w - uEye);
  float up = dir.y;
  float az = atan(dir.x, -dir.z);
  if (az < 0.0) az += 6.2831853;
  vec2 dome = dir.xz / (0.28 + max(up, 0.0));
  vec4 stroke = texture(uBrush, vec2(az * 1.9, up * 3.2));
  float bands = up + (stroke.r - 0.5) * 0.045;
  vec3 c = mix(uHorizon, uZenith, pow(smoothstep(-0.02, 0.72, bands), 0.72));
  // The glow sits low and wide around wherever the sun is.
  float toward = max(dot(normalize(vec3(dir.x, 0.0, dir.z) + 1e-4), normalize(vec3(uSunDir.x, 0.0, uSunDir.z) + 1e-4)), 0.0);
  float low = smoothstep(0.55, -0.02, bands);
  c = mix(c, uGlow, pow(toward, 2.2) * low * smoothstep(-0.32, 0.02, uSunDir.y) * 0.85);
  float s = dot(dir, uSunDir);
  float disc = smoothstep(0.99955, 0.99972, s);
  float bite = uEclipse > 0.0 ? smoothstep(0.99955, 0.99972, dot(dir, normalize(uSunDir + vec3((1.0 - uEclipse) * 0.035, 0.0, 0.0)))) : 0.0;
  c += vec3(1.0, 0.86, 0.6) * (pow(max(s, 0.0), 260.0) * 0.5 + pow(max(s, 0.0), 18.0) * 0.13) * step(-0.05, uSunDir.y) * (1.0 - uOvercast) * (1.0 - uEclipse * 0.8);
  c = mix(c, vec3(1.0, 0.95, 0.8), disc * (1.0 - bite) * (1.0 - uOvercast));
  if (uEclipse > 0.9) c += vec3(0.9, 0.95, 0.85) * smoothstep(0.9985, 0.9997, s) * (1.0 - disc) * 0.6;
  // The moon, with the right part of it lit.
  float m = dot(dir, uMoonDir);
  if (m > 0.99965 && uLit > 0.01) {
    vec3 side = normalize(cross(vec3(0.0, 1.0, 0.0), uMoonDir)), top = cross(uMoonDir, side);
    vec2 q = vec2(dot(dir, side), dot(dir, top)) / 0.0225;
    vec2 toSun = normalize(vec2(dot(uSunDir, side), dot(uSunDir, top)) + 1e-5);
    float r = length(q);
    float along = dot(q, toSun), across = dot(q, vec2(-toSun.y, toSun.x));
    float edge = (1.0 - 2.0 * uLit) * sqrt(max(0.0, 1.0 - across * across));
    float shine = smoothstep(edge - 0.06, edge + 0.06, along);
    float face = 0.93 - 0.13 * smoothstep(0.35, 0.0, length(q - vec2(0.25, 0.2))) - 0.1 * smoothstep(0.3, 0.0, length(q - vec2(-0.2, -0.15)));
    float body = smoothstep(1.0, 0.94, r);
    c = mix(c, mix(c + 0.03, vec3(0.97, 0.95, 0.83) * face, shine * mix(0.45, 1.0, uDark)), body * (1.0 - uOvercast * 0.9));
  }
  c += vec3(0.32, 0.45, 0.42) * pow(max(m, 0.0), 900.0) * 0.55 * uLit * uDark * (1.0 - uOvercast);
  if (uAurora > 0.0) {
    float n = pow(max(-dir.z, 0.0), 1.2) * smoothstep(0.02, 0.22, up) * smoothstep(0.85, 0.3, up);
    float rays = 0.55 + 0.45 * wave(az * 24.0 + uTime * 0.02, 3.0) * wave(az * 7.0 - uTime * 0.013, 11.0) * 2.0;
    c += vec3(0.62, 0.1, 0.1) * n * rays * uAurora;
  }
  if (uComet > 0.0) {
    // The tail points away from the sun, and curves.
    vec3 away = normalize(uCometDir * dot(uCometDir, uSunDir) - uSunDir);
    vec3 off = cross(uCometDir, away);
    vec2 q = vec2(dot(dir - uCometDir, away), dot(dir - uCometDir, off));
    float along = q.x / 0.42;
    float bent = q.y - q.x * q.x * 0.35;
    float width = 0.006 + 0.075 * max(along, 0.0);
    float tail = step(0.0, dot(dir, uCometDir)) * smoothstep(-0.01, 0.03, along) * smoothstep(1.0, 0.0, along) * smoothstep(width, 0.0, abs(bent)) * (0.6 + 0.4 * stroke.g);
    float head = smoothstep(0.013, 0.0, length(q)) * step(0.0, dot(dir, uCometDir));
    c += vec3(0.93, 0.92, 0.75) * (tail * 0.55 + head * 1.2) * uComet;
  }
  // Clouds, in long flat strokes.
  float cover = texture(uBrush, dome * 0.11 + vec2(uTime * 0.0006, 0.0)).b * 0.65 + texture(uBrush, dome * 0.31 + vec2(uTime * 0.001, 0.13)).b * 0.35;
  float cloud = smoothstep(0.62 - uOvercast * 0.42, 0.80 - uOvercast * 0.3, cover) * smoothstep(0.03, 0.16, up);
  vec3 cloudy = mix(uHorizon * 1.06 + 0.02, uGlow * 1.05, pow(toward, 3.0) * 0.5);
  c = mix(c, mix(cloudy, uZenith, 0.25), cloud * 0.62);
  // Three far ridges, each paler than the one in front of it.
  for (int i = 2; i >= 0; i--) {
    float k = float(i);
    float top = 0.012 + 0.03 * k + ridge(az, 13.0 + k * 71.0, 9.0 + k * 4.0) * (0.085 + 0.018 * k) - 0.02;
    float edge = smoothstep(0.0025, -0.0025, up - top);
    vec3 stone = mix(vec3(0.19, 0.33, 0.31), vec3(0.72, 0.80, 0.78), uSnow * smoothstep(top - 0.06, top - 0.005, up + (stroke.r - 0.5) * 0.05));
    vec3 lit = stone * (uHorizon * 0.55 + uZenith * 0.45) * mix(1.5, 1.15, uDay);
    c = mix(c, mix(lit, uHorizon, 0.35 + 0.18 * k), edge);
  }
  color = vec4(c, 1.0);
}`;

const STAR_V = `
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aStar;
uniform mat4 uAll;
uniform vec3 uEye;
uniform float uTurn, uLat, uTime, uShow, uPixel, uAspect;
out vec2 vAt;
out float vShine;
void main() {
  float ha = uTurn - aStar.x, dec = aStar.y;
  float s = sin(uLat) * sin(dec) + cos(uLat) * cos(dec) * cos(ha);
  float north = sin(dec) * cos(uLat) - cos(dec) * cos(ha) * sin(uLat);
  float east = -cos(dec) * sin(ha);
  vec4 p = uAll * vec4(uEye + vec3(east, s, -north) * 1000.0, 1.0);
  float size = aStar.z * uPixel;
  gl_Position = p + vec4(aCorner * vec2(size / uAspect, size) * p.w, 0.0, 0.0);
  gl_Position.z = gl_Position.w * 0.9998;
  vAt = aCorner;
  vShine = uShow * smoothstep(0.02, 0.22, s) * (0.72 + 0.28 * sin(uTime * (1.5 + aStar.w * 3.0) + aStar.w * 40.0)) * (aStar.w > 2.0 ? 0.5 : 1.0);
}`;
const STAR_F = `
in vec2 vAt;
in float vShine;
out vec4 color;
void main() {
  float r = length(vAt);
  color = vec4(vec3(1.0, 0.97, 0.86) * vShine * smoothstep(1.0, 0.1, r), 0.0);
}`;

function starField() {
  const out = [], r = stream(43);
  for (const [ra, dec, mag] of Sky.BRIGHT) out.push(ra / 12 * Math.PI, dec * Math.PI / 180, clamp(2.5 - mag * 0.42, 1, 3.2), r());
  for (let i = 0; i < 1400; i++) {
    const z = r() * 1.75 - 0.75;
    out.push(r() * TAU, Math.asin(clamp(z, -1, 1)), 0.45 + Math.pow(r(), 5) * 0.8, r());
  }
  return new Float32Array(out);
}
