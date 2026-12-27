// ---- the village, read once and never changed ----------------------------------

const Z = {
  people: [], events: [], houses: [], places: [], trees: [], things: {}, cows: [], songs: [], weather: [], lives: new Map(),
};

async function loadVillage(tell) {
  const get = async (name) => {
    const r = await fetch(`world/${name}.json`);
    if (!r.ok) throw new Error(`${name}: ${r.status}`);
    const j = await r.json();
    tell(name);
    return j;
  };
  const picture = (name) => new Promise((ok, no) => {
    const i = new Image();
    i.onload = () => {
      tell(name);
      ok(i);
    };
    i.onerror = () => no(new Error(name));
    i.src = `world/${name}.png`;
  });
  const [people, events, houses, places, trees, things, cows, songs, weather, height, land] = await Promise.all([
    get('people'), get('events'), get('houses'), get('places'), get('trees'), get('things'), get('cows'), get('songs'), get('weather'), picture('height'), picture('land')]);
  Object.assign(Z, { people, events, houses, places, trees, cows, songs, weather, height, land });
  for (const t of things) Z.things[t.key] = t;
  settle();
}

/** Cross references that would only take up room in the files. */
function settle() {
  for (const p of Z.people) {
    p.children = [];
    p.events = [];
    p.marks = p.marks || [];
    p.wed = p.wed || [];
    p.at = p.at || [];
    p.key = plain(`${p.name} ${p.clan} ${p.later || ''}`);
  }
  for (const h of Z.houses) {
    h.events = [];
    h.people = [];
  }
  for (const e of Z.events) {
    e.who = e.who || [];
    e.why = e.why || [];
    e.led = [];
    for (const i of e.who) Z.people[i].events.push(e);
    if (e.house !== undefined) Z.houses[e.house].events.push(e);
  }
  for (const e of Z.events) for (const [c] of e.why) Z.events[c].led.push(e);
  for (const p of Z.people) {
    if (p.mother !== undefined) Z.people[p.mother].children.push(p);
    if (p.father !== undefined) Z.people[p.father].children.push(p);
    for (let i = 0; i < p.at.length; i++) {
      const [day, h] = p.at[i];
      if (h < 0) continue;
      const until = i + 1 < p.at.length ? p.at[i + 1][0] : p.died !== undefined ? p.died : TONIGHT + 1;
      Z.houses[h].people.push({ p, from: day, to: until });
    }
  }
  for (const h of Z.houses) h.people.sort((a, b) => a.from - b.from);
  Z.byYear = new Map();
  for (const e of Z.events) {
    const y = Day.year(e.day);
    if (!Z.byYear.has(y)) Z.byYear.set(y, []);
    Z.byYear.get(y).push(e);
  }
}

const Who = {
  /** The house somebody was in on a given day, or -1. */
  houseOn(p, day) {
    let at = -1;
    for (const [d, h] of p.at) {
      if (d > day) break;
      at = h;
    }
    return p.died !== undefined && p.died <= day ? -1 : at;
  },
  hereOn: (p, day) => p.born <= day && Who.houseOn(p, day) >= 0,
  alive: (p, day) => p.born <= day && (p.died === undefined || p.died > day),
  /** The surname somebody went by on a given day. */
  surname(p, day) {
    if (p.sex === 'm' || !p.wed.length) return p.sex === 'm' ? p.clan : p.later || p.clan;
    let s = p.clan;
    for (const [q, from] of p.wed) if (day > from && Z.people[q].sex === 'm' && !Z.people[q].clan.startsWith('of ')) s = Z.people[q].clan;
    return s;
  },
  full(p, day = p.died === undefined ? TONIGHT : p.died) {
    const s = Who.surname(p, day);
    return s.startsWith('of ') ? p.name : `${p.name} ${s}`;
  },
  years(p) {
    const b = Day.year(p.born);
    if (p.died !== undefined) return `${b} to ${Day.year(p.died)}`;
    if (p.missing) return `born ${b}, missing`;
    return `born ${b}`;
  },
  spouses: (p) => p.wed.map(([q, from, to]) => ({ p: Z.people[q], from, to })),
  living: (day) => Z.people.filter((p) => Who.hereOn(p, day)),
};

const Homes = {
  stateOn(h, day) {
    let s = null;
    for (const [d, x] of h.states) {
      if (d > day) break;
      s = x;
    }
    return s;
  },
  livingIn: (h, day) => h.people.filter((r) => r.from <= day && r.to > day).map((r) => r.p),
  /** What to call it: by the people in it, or by the last who were. */
  title(h, day) {
    if (h.name === 'school') return 'The school';
    const now = Homes.livingIn(h, day);
    const pool = now.length ? now : h.people.filter((r) => r.from <= day).slice(-1).map((r) => r.p);
    if (!pool.length) return 'A house';
    const men = pool.filter((p) => p.sex === 'm' && Day.age(p.born, day) > 20).sort((a, b) => a.born - b.born);
    const lead = men[0] || pool.slice().sort((a, b) => a.born - b.born)[0];
    return `The house of ${Who.full(lead, day)}`;
  },
};

/** Who had something in their care on a given day. */
function keeperOn(key, day) {
  const t = Z.things[key];
  if (!t || !t.keepers) return null;
  let k = null;
  for (const [d, p] of t.keepers) {
    if (d > day) break;
    k = p;
  }
  return k === null || k < 0 ? null : Z.people[k];
}

const Weather = {
  digit: (s, i) => parseInt(s.charAt(clamp(i, 0, s.length - 1)), 36),
  /** Snow on the ground at the spring, in centimetres. */
  snow(day) {
    const y = Day.year(day), w = Z.weather[y - 1726];
    if (!w) return 0;
    const f = (day - Day.of(y, 1, 1)) / 5, i = Math.floor(f);
    const a = Weather.digit(w.snow, i), next = i + 1 < w.snow.length ? w : Z.weather[y - 1725];
    const b = i + 1 < w.snow.length ? Weather.digit(w.snow, i + 1) : next ? Weather.digit(next.snow, 0) : a;
    return mix(a, b, f - i) * 10;
  },
  temp(day) {
    const y = Day.year(day), w = Z.weather[y - 1726];
    if (!w) return 5;
    const f = (day - Day.of(y, 1, 1)) / 5, i = Math.floor(f);
    return mix(Weather.digit(w.temp, i), Weather.digit(w.temp, i + 1), f - i) * 1.4 - 20;
  },
  rain(day) {
    const y = Day.year(day), w = Z.weather[y - 1726];
    return w ? Weather.digit(w.rain, Math.floor(day) - Day.of(y, 1, 1)) : 0;
  },
};
