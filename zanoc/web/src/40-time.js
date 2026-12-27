// ---- time: where we are in it and how we move through it --------------------------------------

/** At what hour of the day a thing is best looked at. */
const HOURS = {
  cow: 19.2, stopped: 20.2, birth: 5.2, song_sung: 21.6, spring_found: 6.3, stone_set: 10, barley: 9, cart_broken: 16, pass_closed: 15, sun_gone: 11.7, sun_back: 11.9, sun_feast: 11.9,
  death: 6.4, killed: 18.2, marriage: 11, elopement: 22.5, avalanche: 7.4, great_snow: 8, hard_winter: 16.4, wolves: 22, lamp_lit: 19.4, lamp_passed: 19.6, war: 18.6, called_up: 7, missing: 19, returned: 17,
  came_home: 17.3, fire: 21.5, flood: 7, lightning: 18, earthquake: 7.3, collector: 20.6, electricity: 20.2, radio: 20.4, television: 20.5, photograph: 11.5, bell_hung: 11, bell_buried: 22.4, helicopter: 13,
  recording_heard: 21, verse_returned: 20, tonight: 23.6, wonder: 21.8, mill_built: 10.5, church_built: 10, school_opened: 8.6, school_closed: 14, road: 15, bridge_lost: 8, left: 6.6, peace: 12, stone_moved: 23, stone_settled: 12,
};

const Reel = {
  items: [], length: 0,

  /** Chooses what to stop for on the way through three centuries. */
  cut() {
    const seen = new Map(), out = [];
    let last = -1e9;
    const worth = (e) => {
      const n = seen.get(e.kind) || 0, days = e.day - (n ? last : -1e9);
      return e.w * Math.pow(0.93, n) - (n ? 1.6 * Math.exp(-days / 1500) : 0) + dice(e.id, 3) * 0.4;
    };
    const every = 365 * 2.7;
    for (let a = FIRST; a < TONIGHT; a += every) {
      const pool = Z.events.filter((e) => e.day >= a && e.day < a + every && e.text && !e.secret && e.w >= 4 && e.kind !== 'tonight' && !(e.kind === 'birth' && e.w < 6));
      if (a < FIRST + 380) pool.push(...Z.events.filter((e) => e.day >= FIRST && e.day < FIRST + 330 && e.w >= 6));
      const best = [...new Set(pool)].map((e) => [worth(e), e]).sort((p, q) => q[0] - p[0]).slice(0, a < FIRST + 380 ? 9 : 1);
      for (const [, e] of best.sort((p, q) => p[1].id - q[1].id)) {
        if (out.includes(e)) continue;
        out.push(e);
        seen.set(e.kind, (seen.get(e.kind) || 0) + 1);
        last = e.day;
      }
    }
    out.push(Z.events[Z.events.length - 1]);
    let s = 0;
    Reel.items = out.map((e, i) => {
      const words = unlink(e.text).split(/\s+/).length, stay = clamp(1.4 + words * 0.24, 2.8, 8.5), next = out[i + 1];
      const o = { e, day: e.day, hour: HOURS[e.kind] !== undefined ? HOURS[e.kind] : 9 + 7 * dice(e.id, 9), at: s, stay };
      s += Math.max(stay, next ? (next.day - e.day) / 365 * 0.85 : 4);
      return o;
    });
    Reel.length = s;
  },

  /** What it looks like that many seconds in. */
  at(s) {
    const it = Reel.items;
    let i = 0;
    while (i < it.length - 1 && it[i + 1].at <= s) i++;
    const a = it[i], b = it[i + 1];
    if (!b) return { item: a, day: a.day, look: a.day, hour: a.hour };
    const hold = Math.min(a.stay * 0.45, (b.at - a.at) * 0.5), t = clamp((s - a.at - hold) / (b.at - a.at - hold)), u = t * t * (3 - 2 * t);
    const day = mix(a.day, b.day, u), pa = Day.ofYear(a.day) / 365.25, pb = Day.ofYear(b.day) / 365.25;
    let d = pb - pa;
    if (b.day - a.day > 200) d -= Math.round(d);
    else d = 0;
    const year = Day.year(day), phase = ((pa + d * u) % 1 + 1) % 1;
    const look = b.day - a.day > 200 ? clamp(Day.of(year, 1, 1) + phase * 365, FIRST, TONIGHT) : day;
    let h = b.hour - a.hour;
    h -= Math.round(h / 24) * 24;
    return { item: a, next: b, day, look, hour: (a.hour + h * u + 24) % 24, shown: s - a.at < a.stay + 0.8 || b.at - a.at < a.stay + 1.5 };
  },

  secondsAt(day) {
    const it = Reel.items;
    let i = 0;
    while (i < it.length - 1 && it[i + 1].day <= day) i++;
    const b = it[i + 1];
    return b ? it[i].at + (b.at - it[i].at) * clamp((day - it[i].day) / Math.max(1, b.day - it[i].day)) : it[i].at;
  },
};

const Clock = {
  playing: false, second: 0, flight: null, listeners: [],

  /** Goes to a day, through all the days in between. */
  go(day, hour, how = {}) {
    Clock.stop();
    day = clamp(day, FIRST, TONIGHT);
    if (hour === undefined || hour === null) hour = Scene.hour;
    if (how.now || calm()) {
      Scene.day = day;
      Scene.hour = hour;
      Scene.looksLike = null;
      Clock.flight = null;
    } else {
      const years = Math.abs(day - Scene.day) / 365;
      Clock.flight = { from: Scene.day, to: day, h0: Scene.hour, h1: hour, t: 0, long: clamp(0.5 + Math.sqrt(years) * 0.16, 0.5, 2.4) };
    }
    Clock.said = null;
    Scene.need = true;
    Clock.told();
  },

  play() {
    if (Scene.day >= TONIGHT - 1) Clock.second = 0;
    else Clock.second = Reel.secondsAt(Scene.day);
    Clock.playing = true;
    Clock.flight = null;
    Clock.told();
  },

  stop() {
    if (!Clock.playing) return;
    Clock.playing = false;
    // Whatever the light looked like when we stopped is the day we have stopped on.
    if (Scene.looksLike !== null) Scene.day = clamp(Math.floor(Scene.looksLike), FIRST, TONIGHT);
    Scene.looksLike = null;
    Clock.told();
  },

  tick(dt) {
    if (Clock.playing) {
      Clock.second += dt;
      const a = Reel.at(Clock.second);
      Scene.day = a.day;
      Scene.looksLike = a.look;
      Scene.hour = a.hour;
      if (a.item !== Clock.item) {
        Clock.item = a.item;
        if (Clock.follow) Clock.follow(a.item);
      }
      Clock.told();
      if (Clock.second >= Reel.length) {
        Scene.day = TONIGHT;
        Scene.looksLike = TONIGHT;
        Clock.stop();
        if (Clock.ended) Clock.ended();
      }
      return true;
    }
    const f = Clock.flight;
    if (f) {
      f.t = Math.min(1, f.t + dt / f.long);
      const u = f.t * f.t * (3 - 2 * f.t);
      Scene.day = Math.round(mix(f.from, f.to, u));
      let h = f.h1 - f.h0;
      h -= Math.round(h / 24) * 24;
      Scene.hour = (f.h0 + h * u + 24) % 24;
      // Over a long flight the seasons are not shown one by one.
      if (Math.abs(f.to - f.from) > 700) {
        const a = Day.ofYear(f.from) / 365.25, b = Day.ofYear(f.to) / 365.25;
        let d = b - a;
        d -= Math.round(d);
        Scene.looksLike = clamp(Day.of(Day.year(Scene.day), 1, 1) + (((a + d * u) % 1 + 1) % 1) * 365, FIRST, TONIGHT);
      } else Scene.looksLike = null;
      if (f.t >= 1) {
        Scene.day = f.to;
        Scene.looksLike = null;
        Scene.hour = f.h1;
        Clock.flight = null;
      }
      Clock.told();
      return true;
    }
    return false;
  },

  told() {
    for (const f of Clock.listeners) f();
  },
};

/** What sort of day it is, in a few words. */
function dayInWords(day, hour) {
  const l = Scene.light, a = l ? l.sun.alt * 180 / Math.PI : 0, snow = Weather.snow(day), rain = Weather.rain(day), t = Weather.temp(day), out = [];
  const w = Sky.wonder(day);
  let when = a > 12 ? (hour < 11 ? 'morning' : hour < 14 ? 'midday' : 'afternoon') : a > -0.8 ? (hour < 12 ? 'early morning' : 'evening') : a > -9 ? (hour < 12 ? 'before sunrise' : 'dusk') : hour > 12 ? 'night' : 'the small hours';
  out.push(when);
  if (rain > 0 && t < 1.5) out.push(rain > 3 ? 'heavy snow' : 'snow falling');
  else if (rain > 0) out.push(rain > 4 ? 'heavy rain' : 'rain');
  if (snow > 6) out.push(`${Math.round(snow / 5) * 5} cm of snow`);
  else if (Math.abs(t) < 40 && rain === 0) out.push(`${Math.round(t)}°`);
  if (l && l.dark > 0.5 && l.moon.alt > 0.03 && !rain) out.push(Sky.phaseName(l.moon.age));
  if (w && w.kind === 'comet' && l.dark > 0.5) out.push('a comet');
  if (w && w.kind === 'aurora' && l.dark > 0.5) out.push('a red sky');
  return out.join(', ');
}

/** The strip along the bottom: three hundred years, or this year, or this day. */
const Ribbon = {
  scale: 'years',

  init(canvas) {
    Ribbon.c = canvas;
    let held = false;
    const at = (e) => {
      const r = canvas.getBoundingClientRect(), u = clamp((e.clientX - r.left - Ribbon.pad) / (r.width - 2 * Ribbon.pad));
      if (Ribbon.scale === 'years') {
        const y = mix(1726.34, 2026.99, u), d = Day.fromDecimal(y), keep = Day.ofYear(Ribbon.season === undefined ? Scene.day : Ribbon.season);
        Scene.day = Math.floor(clamp(Day.of(Math.floor(y), 1, 1) + keep, FIRST, TONIGHT));
        if (u > 0.996) Scene.day = TONIGHT;
        if (u < 0.002) Scene.day = FIRST;
      } else if (Ribbon.scale === 'months') {
        const y = Day.year(Scene.day), a = Day.of(y, 1, 1), b = Day.of(y + 1, 1, 1) - 1;
        Scene.day = Math.round(clamp(mix(a, b, u), FIRST, TONIGHT));
      } else Scene.hour = clamp(u * 24, 0, 23.98);
      Scene.need = true;
      Clock.said = null;
      Clock.told();
    };
    canvas.addEventListener('pointerdown', (e) => {
      Clock.stop();
      Clock.flight = null;
      Scene.looksLike = null;
      held = true;
      Ribbon.season = Scene.day;
      canvas.setPointerCapture(e.pointerId);
      at(e);
    });
    canvas.addEventListener('pointermove', (e) => held && at(e));
    for (const n of ['pointerup', 'pointercancel']) canvas.addEventListener(n, () => {
      held = false;
      Ribbon.season = undefined;
    });
    canvas.addEventListener('keydown', (e) => {
      const k = { ArrowLeft: -1, ArrowRight: 1, ArrowDown: -1, ArrowUp: 1, PageUp: 10, PageDown: -10 }[e.key];
      if (!k && e.key !== 'Home' && e.key !== 'End') return;
      e.preventDefault();
      Clock.stop();
      if (e.key === 'Home') Clock.go(FIRST, Scene.hour);
      else if (e.key === 'End') Clock.go(TONIGHT, Scene.hour);
      else if (Ribbon.scale === 'years') Clock.go(Scene.day + k * 365.25, Scene.hour, { now: true });
      else if (Ribbon.scale === 'months') Clock.go(Scene.day + k, Scene.hour, { now: true });
      else Clock.go(Scene.day, (Scene.hour + k * 0.25 + 24) % 24, { now: true });
    });
    Ribbon.draw();
  },

  pad: 10,

  /** Everything on the strip that does not move, painted once for every size and scale. */
  paint(w, h, k) {
    const c = document.createElement('canvas'), g = c.getContext('2d'), p = Ribbon.pad, year = Day.year(Scene.day);
    c.width = w * k;
    c.height = h * k;
    g.scale(k, k);
    const X = (u) => p + u * (w - 2 * p), foot = h - 17;
    g.font = `500 13px 'Alegreya Sans', 'Gill Sans', sans-serif`;
    g.textAlign = 'center';
    if (Ribbon.scale === 'years') {
      const most = Math.max(...Z.weather.map((y) => y.people || 0)), x = (y) => X((y - 1726.34) / 300.65);
      // One stroke for every year, as tall as there were people.
      for (let y = 1726; y <= 2026; y++) {
        const n = Z.weather[y - 1726].people || (y === 1726 ? 24 : 0), a = x(y), b = Math.max(1.2, x(y + 1) - a - 0.35), t = n / most * (foot - 13), war = Ribbon.war(y);
        g.fillStyle = war ? '#b8604f' : '#5f9384';
        g.globalAlpha = 0.78 + 0.22 * dice(y, 2);
        g.fillRect(a, foot - t, b, t);
      }
      g.globalAlpha = 1;
      const lamp = Z.things.lamp;
      if (lamp) {
        const from = x(Day.decimal(lamp.keepers[0][0]));
        g.fillStyle = '#f4b63f';
        g.fillRect(from, foot + 1.5, X(1) - from, 2);
      }
      g.fillStyle = '#9dbbae';
      for (const y of w > 520 ? [1750, 1775, 1800, 1825, 1850, 1875, 1900, 1925, 1950, 1975, 2000] : [1750, 1800, 1850, 1900, 1950, 2000]) g.fillText(y, x(y), h - 2);
    } else if (Ribbon.scale === 'months') {
      const a = Day.of(year, 1, 1), n = Day.of(year + 1, 1, 1) - a;
      for (let i = 0; i < n; i += 2) {
        const s = seasonOf(a + i), x = X(i / n), b = (w - 2 * p) / n * 2 + 0.5, cm = Math.min(1, s.cm / 170) * (foot - 22);
        g.fillStyle = `rgb(${V3.mix(s.grass, hex('#c2ae68'), s.gold * 0.5).map((v) => Math.round(v * 215)).join(',')})`;
        if (s.autumn > 0.2 && s.bare < 0.9) g.fillStyle = '#b9763a';
        g.fillRect(x, foot - 8, b, 8);
        g.fillStyle = '#dfeee6';
        g.fillRect(x, foot - 8 - cm, b, cm + (s.cm > 5 ? 8 : 0));
      }
      for (const e of Z.byYear.get(year) || []) {
        if (e.w < 3) continue;
        g.fillStyle = e.w >= 6 ? '#f4b63f' : '#e8705a';
        g.beginPath();
        g.arc(X((e.day - a) / n), 9, e.w >= 6 ? 3.4 : 2.4, 0, TAU);
        g.fill();
      }
      g.fillStyle = '#9dbbae';
      for (let m = 0; m < 12; m++) g.fillText(w > 640 ? MONTHS[m].slice(0, 3) : MONTHS[m][0], X((Day.of(year, m + 1, 15) - a) / n), h - 2);
    } else {
      for (let i = 0; i < 96; i++) {
        const l = lightAt(Scene.day, i / 4, 0), q = g.createLinearGradient(0, 4, 0, foot), css = (v) => `rgb(${v.map((t) => Math.round(clamp(t) * 255)).join(',')})`;
        q.addColorStop(0, css(l.zenith));
        q.addColorStop(1, css(l.horizon));
        g.fillStyle = q;
        g.fillRect(X(i / 96), 4, (w - 2 * p) / 96 + 0.6, foot - 4);
        const alt = l.sun.alt / 1.3;
        if (alt > 0) {
          g.fillStyle = '#ffe9b0';
          g.beginPath();
          g.arc(X((i + 0.5) / 96), foot - alt * (foot - 12), 1.3, 0, TAU);
          g.fill();
        }
      }
      g.fillStyle = '#9dbbae';
      for (const t of [0, 6, 12, 18, 24]) g.fillText(['midnight', '6', 'noon', '18', 'midnight'][t / 6], clamp(X(t / 24), 28, w - 28), h - 2);
    }
    return c;
  },

  war(y) {
    if (!Ribbon.wars) {
      Ribbon.wars = [];
      for (const e of Z.events) if (e.kind === 'war') Ribbon.wars.push(Day.year(e.day));
    }
    return Ribbon.wars.some((w) => y >= w && y <= w + 3 && !Ribbon.wars.includes(y - 4));
  },

  draw() {
    const c = Ribbon.c, k = Math.min(2, window.devicePixelRatio || 1), w = c.clientWidth, h = c.clientHeight;
    if (!w) return;
    if (c.width !== Math.round(w * k) || c.height !== Math.round(h * k)) {
      c.width = Math.round(w * k);
      c.height = Math.round(h * k);
      Ribbon.key = null;
    }
    const key = `${w}/${Ribbon.scale}/${Ribbon.scale === 'years' ? '' : Ribbon.scale === 'months' ? Day.year(Scene.day) : Math.floor(Scene.day)}`;
    if (Ribbon.key !== key) {
      Ribbon.key = key;
      Ribbon.still = Ribbon.paint(w, h, k);
    }
    const g = c.getContext('2d');
    g.setTransform(1, 0, 0, 1, 0, 0);
    g.clearRect(0, 0, c.width, c.height);
    g.drawImage(Ribbon.still, 0, 0);
    g.scale(k, k);
    const y = Day.year(Scene.day), a = Day.of(y, 1, 1);
    const u = Ribbon.scale === 'years' ? (Day.decimal(Scene.day) - 1726.34) / 300.65 : Ribbon.scale === 'months' ? (Scene.day - a) / (Day.of(y + 1, 1, 1) - a) : Scene.hour / 24;
    const x = Ribbon.pad + clamp(u) * (w - 2 * Ribbon.pad);
    g.fillStyle = 'rgba(7,25,23,.55)';
    g.fillRect(x - 2.5, 0, 5, h - 15);
    g.fillStyle = '#ffdc93';
    g.fillRect(x - 1.25, 2, 2.5, h - 18);
    g.beginPath();
    g.arc(x, 6, 5.5, 0, TAU);
    g.fill();
    c.setAttribute('aria-valuetext', Ribbon.scale === 'hours' ? `${Math.floor(Scene.hour)}:${String(Math.floor(Scene.hour % 1 * 60)).padStart(2, '0')}` : Day.text(Scene.day));
    c.setAttribute('aria-valuenow', Ribbon.scale === 'hours' ? Scene.hour.toFixed(1) : y);
  },
};
