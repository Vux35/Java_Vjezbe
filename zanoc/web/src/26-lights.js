// ---- windows, and why each of them is lit -------------------------------------------------

const Lights = {
  events: new Map(),

  begin() {
    // A light at three in the morning always has a reason.
    const night = { birth: 'is being born', death: null, fell_ill: null };
    for (const e of Z.events) if (e.house !== undefined && e.kind in night) {
      for (let d = -1; d <= (e.kind === 'fell_ill' ? 5 : 1); d++) {
        const k = (e.day + d) * 64 + e.house;
        if (!Lights.events.has(k)) Lights.events.set(k, e);
      }
    }
    const of = (kind) => Z.events.find((e) => e.kind === kind);
    Lights.electric = (of('electricity') || { day: 1e9 }).day;
    Lights.television = of('television') || { day: 1e9 };
  },

  /** {lit, reason, event} for a house on a day at an hour. */
  why(h, day, hour, light) {
    const state = Homes.stateOn(h, day), dark = smooth(0.03, -0.09, light.sun.alt) || light.eclipse > 0.9;
    if (!dark || !h.plan) return { lit: 0 };
    const keeper = keeperOn('lamp', day), p = h.plan, d = Math.floor(day);
    if (keeper && Who.houseOn(keeper, day) === h.id) return { lit: dark, lamp: true, reason: 'the lamp', who: keeper };
    if (state !== 'lived' && !(state === 'seasonal' && light.sun && [6, 7, 8].includes(Day.month(day)))) return { lit: 0 };
    if (h.name === 'school') return { lit: hour > 12 && hour < 18.5 && dice(d, h.id, 4) < 0.4 ? dark : 0, reason: 'the teacher is still marking' };
    const bed = p.bed + (dice(d, h.id, 1) - 0.5) * 1.6 + (day > Lights.electric ? 0.9 : 0), up = p.up + (dice(d, h.id, 2) - 0.5) * 0.8;
    const night = hour > 12 ? d : d - 1, e = Lights.events.get(night * 64 + h.id);
    if (hour > 12 && hour < bed) return { lit: dark * smooth(bed, bed - 0.05, hour), reason: 'they are still up' };
    if (hour < 12 && hour > up) return { lit: dark, reason: 'somebody is up already' };
    if (e) return { lit: dark, reason: e.kind, event: e };
    return { lit: 0 };
  },

  colour(h, day, why) {
    if (why.lamp) return [1.0, 0.63, 0.24];
    if (day > Lights.electric) return day > Lights.television.day && Lights.television.house === h.id ? [0.75, 0.86, 0.86] : [1.0, 0.8, 0.47];
    return Day.year(day) < 1880 ? [0.95, 0.45, 0.15] : [1.0, 0.6, 0.24];
  },
};

const PANE_V = `
layout(location = 0) in vec3 aPlace;
layout(location = 1) in vec2 aOn;
layout(location = 2) in vec4 aLight;
out vec2 vOn;
out vec4 vLight;
out vec3 vPlace;
uniform mat4 uAll;
void main() { vOn = aOn; vLight = aLight; vPlace = aPlace; gl_Position = uAll * vec4(aPlace, 1.0); }`;
const PANE_F = `
in vec2 vOn;
in vec4 vLight;
in vec3 vPlace;
out vec4 color;
${AIR}
uniform float uTime;
void main() {
  vec2 b = abs(vOn - 0.5) * 2.0;
  float frame = max(step(0.84, max(b.x, b.y)), max(step(b.x, 0.09), step(b.y, 0.08)));
  vec3 glass = mix(uZenith * 0.35, uHorizon * 0.5, vOn.y) * (0.55 + 0.45 * uDay);
  vec3 warm = vLight.rgb * (0.82 + 0.4 * (1.0 - length(vOn - vec2(0.5, 0.35)))) * 1.25;
  vec3 c = mix(glass, warm, vLight.a);
  c = mix(c, mix(vec3(0.36, 0.31, 0.24) * uShade * 1.3, vLight.rgb * 0.26, vLight.a), frame);
  color = vec4(distance_(c, vPlace), 1.0);
}`;

/** Soft round lights and puffs of smoke. */
const GLOW_V = `
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aPlace;     // where, how wide
layout(location = 2) in vec4 aLight;
out vec2 vAt;
out vec4 vLight;
uniform mat4 uAll;
uniform vec3 uEye, uSide, uTop;
void main() {
  vAt = aCorner;
  vLight = aLight;
  vec3 p = aPlace.xyz + normalize(uEye - aPlace.xyz) * min(1.4, aPlace.w * 0.4);
  float far = distance(uEye, p);
  float size = aPlace.w * (1.0 + far * 0.0022);
  gl_Position = uAll * vec4(p + (uSide * aCorner.x + uTop * aCorner.y) * size, 1.0);
}`;
const GLOW_F = `
in vec2 vAt;
in vec4 vLight;
out vec4 color;
void main() {
  float r = length(vAt);
  float g = pow(max(0.0, 1.0 - r), 2.4);
  color = vec4(vLight.rgb * g * vLight.a, 0.0);
}`;
const PUFF_F = `
in vec2 vAt;
in vec4 vLight;
out vec4 color;
uniform sampler2D uBrush;
void main() {
  float r = length(vAt);
  float n = texture(uBrush, vAt * 0.23 + vLight.a * 3.0).b - 0.5;
  float a = smoothstep(1.0, 0.25, r + n * 0.6) * vLight.a;
  color = vec4(vLight.rgb * a, a);
}`;

/** Snow and rain, falling through a box that travels with whoever is looking. */
const FALL_V = `
layout(location = 0) in vec2 aCorner;
layout(location = 1) in vec4 aSeed;
out vec2 vAt;
out float vFade;
uniform mat4 uAll;
uniform vec3 uEye, uSide, uTop, uAhead;
uniform float uTime, uRain, uAmount;
void main() {
  float box = 46.0;
  float speed = mix(1.3 + aSeed.w, 17.0 + 5.0 * aSeed.w, uRain);
  vec3 p = aSeed.xyz * box;
  p.y -= uTime * speed;
  p.x += uTime * (0.7 + aSeed.w * 0.5) + sin(uTime * (0.6 + aSeed.w) + aSeed.x * 40.0) * 0.7 * (1.0 - uRain);
  vec3 mid = uEye + uAhead * box * 0.46;
  p = mod(p - mid, box) - box * 0.5 + mid;
  float size = mix(0.045 + 0.05 * aSeed.w, 0.012, uRain);
  vec3 at = p + uSide * aCorner.x * size + (uRain > 0.5 ? vec3(0.02, 1.0, 0.0) * aCorner.y * 0.5 : uTop * aCorner.y * size);
  gl_Position = aSeed.w > uAmount ? vec4(2.0, 2.0, 2.0, 1.0) : uAll * vec4(at, 1.0);
  vAt = aCorner;
  vFade = smoothstep(1.0, 4.0, distance(at, uEye)) * smoothstep(box * 0.62, box * 0.3, distance(at, uEye));
}`;
const FALL_F = `
in vec2 vAt;
in float vFade;
out vec4 color;
uniform vec3 uShade, uSunlight;
uniform float uRain;
void main() {
  float a = smoothstep(1.0, 0.3, length(vAt)) * vFade * mix(0.9, 0.35, uRain);
  color = vec4((uShade * 1.35 + uSunlight * 0.25) * a, a);
}`;

/** The last pass: the picture is laid under glass. */
const LAST_F = `
in vec2 vAt;
out vec4 color;
uniform sampler2D uPicture, uBrush;
uniform vec2 uSize;
uniform float uFade, uNight;
uniform vec3 uVeil;
void main() {
  vec2 uv = vAt * 0.5 + 0.5, px = 1.0 / uSize;
  vec3 c = texture(uPicture, uv).rgb;
  // A brush leaves edges: pull each point a little toward its lightest or darkest neighbour.
  vec3 a = texture(uPicture, uv + vec2(px.x * 1.4, 0.0)).rgb, b = texture(uPicture, uv - vec2(px.x * 1.4, 0.0)).rgb;
  vec3 d = texture(uPicture, uv + vec2(0.0, px.y * 1.4)).rgb, e = texture(uPicture, uv - vec2(0.0, px.y * 1.4)).rgb;
  c += (c - (a + b + d + e) * 0.25) * 0.32;
  vec2 paper = vAt * uSize / 1180.0;
  float grain = texture(uBrush, paper).g - 0.5;
  c *= 1.0 + grain * 0.075;
  c = c * (1.0 + 0.1 * c) / (1.0 + 0.1);
  vec2 q = vAt * vec2(0.92, 0.86);
  c *= 1.0 - 0.3 * smoothstep(0.65, 1.5, dot(q, q));
  c = mix(c, uVeil, uFade);
  color = vec4(c, 1.0);
}`;
