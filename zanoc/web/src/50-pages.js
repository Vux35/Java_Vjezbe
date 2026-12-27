// ---- what is written about everything ---------------------------------------------------------------

/** "[Stana Kremenović|23]" becomes something that can be pressed. */
const LINK = /\[([^\]|]+)\|(\d+)\]/g;
const unlink = (s) => s.replace(LINK, '$1');

function rich(text) {
  const out = [];
  let at = 0;
  for (const m of text.matchAll(LINK)) {
    out.push(text.slice(at, m.index), whoButton(Z.people[+m[2]], m[1]));
    at = m.index + m[0].length;
  }
  out.push(text.slice(at));
  return out;
}

const whoButton = (p, name = Who.full(p)) => el('button.who', { onclick: () => Page.go(`person-${p.id}`) }, name);
const dayButton = (day, hour, label = Day.text(day)) => el('button.when', { title: 'Go there', onclick: () => Clock.go(day, hour) }, label);

// ---- why: following one reason to the next until there is none ----------------------------------------

const Why = {
  /** Works out, once, which way leads back to the first evening and which way is most worth telling. */
  begin() {
    const n = Z.events.length;
    Why.next = new Int32Array(n).fill(-1);
    Why.home = new Uint8Array(n);
    const worth = new Float32Array(n);
    Why.home[0] = 1;
    for (const e of Z.events) {
      if (!e.why.length) continue;
      let best = -1e9;
      for (const [c] of e.why) {
        const v = worth[c] * 0.9 + Z.events[c].w - 3 + (Why.home[c] ? 6 : 0) - (Z.events[c].kind === e.kind ? 1.5 : 0);
        if (v > best) {
          best = v;
          Why.next[e.id] = c;
        }
      }
      worth[e.id] = best - (Why.home[Why.next[e.id]] ? 6 : 0);
      Why.home[e.id] = Why.home[Why.next[e.id]];
    }
  },

  /** What to say when there is no further reason. */
  end(e) {
    if (e.id === 0) return 'That is as far back as it goes. Nobody ever found out why the cow lay down.';
    const says = {
      death: () => {
        const p = Z.people[e.who[0]], a = Day.age(p.born, e.day);
        return a > 74 ? `${Who.full(p)} was ${words(a)}. No other reason is given.` : 'No reason is written down.';
      },
      drought: () => 'It did not rain. That is as far as reasons go with weather.', hail: () => 'Hail has no reason.', flood: () => 'It rained. Rain is nobody\'s doing.', hard_winter: () => 'It was a cold year everywhere. Nobody here was asked.',
      great_snow: () => 'It snowed. There is nothing behind that.', lightning: () => 'It has to strike somewhere.', earthquake: () => 'The ground moved. It has done it before.', war: () => 'The reasons for the war were not kept in this village.',
      sickness: () => 'It had come up the road with somebody, and nobody knows who.', quarrel: () => 'What it was really about, neither of them said.', wonder: () => 'It was in the sky over everybody.', hunger: () => 'The harvest was poor. The weather that did it is not in the book.',
      no_summer: () => 'A volcano had gone off on the other side of the world the year before. Nobody here ever knew.', peddler: () => 'He was going from door to door, and there were doors here.',
    };
    return says[e.kind] ? says[e.kind]() : 'The reasons stop here, or they were never written down.';
  },

  /** A list that starts with one event and grows by one reason each time somebody asks. */
  chain(e, travel) {
    const list = el('ul.chain');
    const step = (x, phrase) => {
      const li = el('li', phrase ? el('p.link', phrase) : null, el('time', dayButton(x.day, HOURS[x.kind])), el('p.text', ...rich(x.text)));
      const next = Why.next[x.id];
      if (next < 0) li.append(el('p.note', Why.end(x)));
      else {
        const row = el('div.others'), ask = (c, label, main) => el(main ? 'button.act' : 'button.why', {
          onclick: () => {
            row.remove();
            for (const o of list.querySelectorAll('.stay')) o.remove();
            const link = x.why.find(([i]) => i === c)[1], to = Z.events[c], got = step(to, link);
            got.scrollIntoView({ behavior: calm() ? 'auto' : 'smooth', block: 'nearest' });
            if (travel !== false) Page.visit(to);
          },
        }, label);
        row.append(ask(next, 'Why?', true));
        for (const [c, link] of x.why) if (c !== next) row.append(ask(c, `Or: ${link.replace(/\.$/, '')}`, false));
        li.append(row);
      }
      list.append(li);
      return li;
    };
    step(e);
    return list;
  },
};

// ---- the page beside the valley ------------------------------------------------------------------------

const Page = {
  open: false,

  init() {
    Page.box = $('#page');
    Page.leaf = $('#leaf');
    $('#shut').addEventListener('click', () => Page.go(''));
    $('#back').addEventListener('click', () => history.back());
    window.addEventListener('hashchange', () => Page.turn());
    document.addEventListener('keydown', (e) => e.key === 'Escape' && Page.open && Page.go(''));
    // On a phone the page can be pulled up and down by its edge.
    const grip = $('#grip');
    let y0 = null;
    grip.addEventListener('pointerdown', (e) => {
      y0 = e.clientY;
      grip.setPointerCapture(e.pointerId);
    });
    grip.addEventListener('pointerup', (e) => {
      if (y0 === null) return;
      const d = e.clientY - y0;
      y0 = null;
      if (d > 50) Page.box.classList.contains('tall') ? Page.box.classList.remove('tall') : Page.go('');
      else Page.box.classList.toggle('tall', d < -30 || !Page.box.classList.contains('tall'));
      Page.shift();
    });
  },

  go(route) {
    if (route) Page.steps = (Page.steps || 0) + 1;
    if (location.hash.slice(1) === route) return Page.turn();
    if (route) location.hash = route;
    else {
      history.replaceState(null, '', location.pathname + location.search);
      Page.turn();
    }
  },

  turn() {
    const route = location.hash.slice(1), [name, id] = route.split('-');
    const make = Pages[name];
    if (!make || (id !== undefined && !/^\d+$/.test(id))) return Page.close();
    const body = make(id === undefined ? undefined : +id);
    if (!body) return Page.close();
    if (window.Opening && Opening.on) Opening.leave(true);
    Page.leaf.replaceChildren(...body);
    Page.leaf.scrollTop = 0;
    Page.box.classList.add('open');
    document.body.classList.add('reading');
    if (!Page.open) Page.leaf.focus({ preventScroll: true });
    Page.open = true;
    $('#back').hidden = (Page.steps || 0) < 2;
    for (const b of document.querySelectorAll('#menu button')) b.setAttribute('aria-current', String(b.dataset.go === name));
    Page.shift();
  },

  close() {
    Page.box.classList.remove('open', 'tall');
    document.body.classList.remove('reading');
    Page.open = false;
    Page.steps = 0;
    for (const b of document.querySelectorAll('#menu button')) b.setAttribute('aria-current', 'false');
    Page.shift();
  },

  /** Moves the middle of the picture into the part of the window that is still free. */
  shift() {
    const w = window.innerWidth, h = window.innerHeight;
    Scene.wantShift = !Page.open ? [0, 0] : w > 860 ? [430 / w, 0] : [0, Page.box.classList.contains('tall') ? 0 : -0.62];
    if (Ribbon.c) requestAnimationFrame(() => Ribbon.draw());
    Scene.need = true;
  },

  /** Takes the valley to where and when something happened. */
  visit(e) {
    const h = e.house !== undefined ? Z.houses[e.house] : null, s = e.spot !== undefined ? Z.places[e.spot] : null;
    Clock.go(e.day, HOURS[e.kind] !== undefined ? HOURS[e.kind] : 10 + 6 * dice(e.id, 9));
    const p = !h && !s && e.who.length ? Z.people[e.who[0]] : null, at = p ? Who.houseOn(p, e.day - (e.kind === 'death' ? 1 : 0)) : -1;
    const to = h || s || (at >= 0 ? Z.houses[at] : null);
    if (to) Look.at(to.x, to.y, e.day < FIRST + 200 ? 100 : 130);
    else Look.at(Land.CX, 1240, 330);
  },
};

const life = (p) => {
  const text = Z.lives.get(p.id);
  if (!text) return el('p.note', 'Nobody has written about this person yet.');
  return el('div.life', text.split(/\n\n+/).map((t) => el('p', ...rich(t))));
};

/** One dated line with its reason. */
function dayLine(e, me) {
  const li = el('li', el('time', dayButton(e.day, HOURS[e.kind])), el('p', ...rich(e.text)));
  if (e.why.length) li.append(el('button.why', { 'aria-label': `Why? ${unlink(e.text)}`, onclick: () => Page.go(`why-${e.id}`) }, 'Why?'));
  return li;
}

const Pages = {
  person(id) {
    const p = Z.people[id];
    if (!p) return null;
    const last = p.died !== undefined ? p.died : TONIGHT, here = Who.hereOn(p, Scene.day), age = last - p.born;
    const then = here && !Clock.playing ? Scene.day : Math.round(p.born + age * (age > 365 * 30 ? 0.55 : 0.8));
    const face = el('canvas', { width: 396, height: 474, role: 'img', 'aria-label': `Portrait of ${Who.full(p)}` });
    const show = (day) => Face.paint(face, p, day);
    show(then);
    const slider = el('input', { type: 'range', min: 0, max: Math.max(1, Math.floor(age / 365.25)), value: Math.round((then - p.born) / 365.25), 'aria-label': 'Age in the portrait' });
    const says = el('span', ageWords((then - p.born) / 365.25));
    slider.addEventListener('input', () => {
      const y = +slider.value, d = Math.min(last, p.born + y * 365.25 + 40);
      show(d);
      says.textContent = ageWords((d - p.born) / 365.25);
    });
    const marks = p.marks.filter((m) => !['twin', 'foundling'].includes(m)), sort = [p.craft, ...marks].filter(Boolean).join(', ');
    const named = Who.full(p), was = p.sex === 'f' && Who.surname(p, last) !== p.clan && !p.clan.startsWith('of ') ? `, born ${p.clan}` : '';
    const facts = el('dl'), fact = (k, ...v) => v.flat().some(Boolean) && facts.append(el('dt', k), el('dd', ...v));
    const list = (ps, f = (q) => whoButton(q)) => ps.flatMap((q, i) => (i ? [', ', f(q)] : [f(q)]));
    fact('Born', dayButton(p.born, 5), p.from ? ` in ${p.from === 'the road' ? 'some other place, before the cow' : p.from}` : '');
    if (p.died !== undefined) fact('Died', dayButton(p.died, 6), p.cause ? `, ${p.cause}` : '');
    else if (p.missing) fact('Died', 'never written down');
    if (p.gone) fact('Went to', p.gone);
    if (p.mother !== undefined || p.father !== undefined) fact('Parents', list([p.mother, p.father].filter((i) => i !== undefined).map((i) => Z.people[i])));
    if (p.sire !== undefined) fact('But', whoButton(Z.people[p.sire]), ' knew better');
    if (p.wed.length) fact('Married', Who.spouses(p).flatMap(({ p: q, from }, i) => [i ? ', then ' : '', whoButton(q), ` in ${Day.year(from)}`]));
    if (p.children.length) fact('Children', list(p.children.slice().sort((a, b) => a.born - b.born), (q) => whoButton(q, q.name)));
    if (p.godparent !== undefined) fact('Godparent', whoButton(Z.people[p.godparent]));
    const homes = [...new Set(p.at.map(([, h]) => h).filter((h) => h >= 0))].map((h) => Z.houses[h]);
    if (homes.length) fact('Lived in', homes.flatMap((h, i) => [i ? ', then ' : '', el('button.who', { onclick: () => Page.go(`house-${h.id}`) }, `house ${h.id + 1}`)]));
    const things = [['lamp', 'the lamp'], ['cradle', 'the cradle'], ['book', 'the book'], ['still', 'the still'], ['clock', 'the clock'], ['photograph', 'the photograph']].filter(([k]) => Z.things[k] && (Z.things[k].keepers || []).some(([, q]) => q === p.id));
    if (things.length) fact('Kept', things.flatMap(([k, n], i) => [i ? ', ' : '', k === 'lamp' ? el('button.who', { onclick: () => Page.go('lamp') }, n) : n]));
    const acts = el('div.acts');
    if (homes.length) acts.append(el('button.act', {
      onclick: () => {
        const day = here ? Scene.day : then, h = Who.houseOn(p, day) >= 0 ? Z.houses[Who.houseOn(p, day)] : homes[0];
        Clock.go(day, 17);
        Look.at(h.x, h.y, 85);
      },
    }, here ? 'Go to the house' : `See the house in ${Day.year(then)}`));
    if (p.grave) acts.append(el('button.act', {
      onclick: () => {
        if (Scene.day < p.died) Clock.go(p.died + 20, 15);
        Look.at(p.grave.x, p.grave.y, 16);
      },
    }, 'Find the grave'));
    if (p.song !== undefined && window.Voice) acts.append(el('button.act', { onclick: () => Voice.sing(p.song, p) }, `Hear ${p.sex === 'm' ? 'him' : 'her'} sing`));
    const what = p.events.filter((e) => e.text && !(e.kind === 'met' || e.w < 2 && e.kind !== 'death'));
    return [
      el('div.face', face, el('div', el('h1', named), el('p.sub', `${Who.years(p)}${was}`), sort ? el('p.sub', cap(sort)) : null)),
      el('label.sub', slider, ' ', says), life(p), acts, facts,
      el('h2', 'What is written in the book'), el('ul.days', what.map((e) => dayLine(e, p))),
    ];
  },

  house(id) {
    const h = Z.houses[id];
    if (!h) return null;
    const day = Scene.day, now = Homes.livingIn(h, day), state = Homes.stateOn(h, day);
    Look.at(h.x, h.y, 95);
    if (h.built > day) Clock.go(h.built + 200, 11);
    const says = { lived: 'lived in', built: 'being built', empty: 'empty', roofless: 'without a roof', walls: 'only walls', burnt: 'burnt', buried: 'under the snow', seasonal: 'open in summer' };
    const dark = h.dark ? ` The sun does not reach it from ${Day.text(Day.of(2001, 12, 21) + h.dark[0]).slice(0, -5)} to ${Day.text(Day.of(2001, 12, 21) + h.dark[1]).slice(0, -5)}.` : ' The sun reaches it all winter.';
    const all = [...new Map(h.people.map((r) => [r.p.id, r])).values()];
    const why = Lights.why(h, day, Scene.hour, Scene.light);
    return [
      el('h1', h.name === 'school' ? 'The school' : `House ${h.id + 1}`),
      el('p.sub', `Built ${Day.year(h.built)}. On ${Day.text(day)}, ${says[state] || 'not built yet'}.${dark}`),
      why.lit > 0.1 ? el('p', why.lamp ? ['There is a light in the window: the lamp. ', whoButton(why.who), ` ${day > TONIGHT - 2 ? 'lights' : 'lit'} it. `, el('button.why', { onclick: () => Page.go('lamp') }, 'Why?')] : why.event ? ['There is a light in the window at this hour because something is happening. ', el('button.why', { onclick: () => Page.go(`why-${why.event.id}`) }, 'What?')] : `There is a light in the window: ${why.reason}.`) : null,
      now.length ? [el('h2', 'Who is at home'), faces(now, day)] : null,
      stay(h),
      h.origin !== undefined ? el('div.acts', el('button.act', { onclick: () => Page.go(`why-${h.origin}`) }, 'Why was it built?')) : null,
      el('h2', `Everybody who lived here (${all.length})`), people(all.map((r) => r.p), (p) => Who.years(p)),
      el('h2', 'What happened here'), el('ul.days', h.events.filter((e) => e.w >= 3).map((e) => dayLine(e))),
    ].flat().filter(Boolean);
  },

  why(id) {
    const e = Z.events[id];
    if (!e) return null;
    Page.visit(e);
    const led = e.led.filter((x) => x.w >= 3).slice(0, 12);
    return [el('h1', 'Why?'), Why.chain(e), led.length ? [el('h2', 'And because of it'), el('ul.days', led.map((x) => dayLine(x)))] : null].flat().filter(Boolean);
  },

  people() {
    const list = el('ul.folk'), input = el('input.find', { type: 'search', placeholder: 'A name, a surname, a craft or a year', 'aria-label': 'Search the people of the village' }), note = el('p.sub');
    const show = () => {
      const q = plain(input.value.trim()), year = /^\d{4}$/.test(q) ? +q : 0;
      const day = Scene.day;
      const found = !q ? Who.living(day) : year ? Z.people.filter((p) => Day.year(p.born) === year || (p.died !== undefined && Day.year(p.died) === year)) : Z.people.filter((p) => q.split(' ').every((w) => p.key.includes(w) || (p.craft || '').includes(w) || p.marks.some((m) => m.includes(w))));
      note.textContent = !q ? `Living in the village on ${Day.text(day)}: ${found.length}` : `${cap(plural(found.length, 'person', 'people'))} found`;
      list.replaceChildren(...found.slice(0, 160).map((p) => el('li', el('button', { onclick: () => Page.go(`person-${p.id}`) }, Who.full(p), el('span', q ? Who.years(p) : `${Day.age(p.born, day)}`)))));
      if (!found.length) list.append(el('li', el('p.note', 'Nobody by that name ever stopped here.')));
    };
    input.addEventListener('input', show);
    show();
    return [el('h1', 'Everybody'), el('p.sub', `${Z.people.length} people have lived in Zanoć or belonged to it.`), input, note, list];
  },

  lamp() {
    const t = Z.things.lamp;
    if (!t) return null;
    const first = Z.events[t.events[0]], k = t.keepers;
    const rows = k.map(([day, id], i) => {
      const to = i + 1 < k.length ? k[i + 1][0] : TONIGHT, p = Z.people[id];
      return el('li', el('button', { onclick: () => { Clock.go(day, 19.5); const h = Who.houseOn(p, day); if (h >= 0) Look.at(Z.houses[h].x, Z.houses[h].y, 90); } }, Who.full(p, day), el('span', `${Day.year(day)} to ${i + 1 < k.length ? Day.year(to) : 'tonight'}`)));
    });
    return [el('h1', 'The lamp'), el('p.sub', `Lit every night since ${Day.text(k[0][0])}. That is ${(TONIGHT - k[0][0]).toLocaleString('en')} nights.`), Z.lives.get('lamp') ? el('div.life', Z.lives.get('lamp').split(/\n\n+/).map((x) => el('p', ...rich(x)))) : null,
      Why.chain(first), el('h2', 'Who has kept it'), el('ul.folk', rows)].filter(Boolean);
  },

  day() {
    const out = el('div'), d = el('input.find', { inputMode: 'numeric', placeholder: 'Day', 'aria-label': 'Day' }), m = el('input.find', { inputMode: 'numeric', placeholder: 'Month', 'aria-label': 'Month' }), y = el('input.find', { inputMode: 'numeric', placeholder: 'Year', 'aria-label': 'Year' });
    const look = () => {
      const [dd, mm, yy] = [+d.value, +m.value, +y.value], day = Day.of(yy, mm, dd);
      if (!(dd && mm && yy) || Day.month(day) !== mm || day < FIRST || day > TONIGHT) return out.replaceChildren(el('p.note', 'The book runs from 4 May 1726 to 27 December 2026. Try a day in between.'));
      out.replaceChildren(...thatDay(day));
      Clock.go(day, 10);
      return undefined;
    };
    for (const i of [d, m, y]) i.addEventListener('keydown', (e) => e.key === 'Enter' && look());
    return [el('h1', 'Your day'), el('p', 'Any day in the last three hundred years was an ordinary day in Zanoć. Put in the day you were born, or any other, and see who was there.'), el('div.fields', d, m, y), el('div.acts', el('button.act.main', { onclick: look }, 'Show me that day')), out];
  },

  book() {
    const y = Day.year(Scene.day), box = el('div'), input = el('input', { type: 'range', min: 1726, max: 2026, value: y, 'aria-label': 'Year', style: 'width:100%' }), h = el('h1');
    const show = (n) => {
      const es = (Z.byYear.get(n) || []).filter((e) => e.w >= 2 || e.kind === 'death'), w = Z.weather[n - 1726];
      h.textContent = `The year ${n}`;
      box.replaceChildren(el('p.sub', `${cap(plural(w.people || 0, 'person', 'people'))} at the end of it. The deepest snow was ${w.deepest || 0} cm.`), el('ul.days', es.map((e) => dayLine(e))));
    };
    input.addEventListener('input', () => show(+input.value));
    input.addEventListener('change', () => Clock.go(clamp(Day.of(+input.value, Day.month(Scene.day), 15), FIRST, TONIGHT), Scene.hour));
    show(y);
    return [h, input, box];
  },
};

function ageWords(a) {
  return a < 1 ? (a < 0.1 ? 'newborn' : `${words(Math.max(1, Math.round(a * 12)))} months old`) : `at ${words(Math.floor(a))}`;
}

function people(ps, note) {
  return el('ul.folk', ps.map((p) => el('li', el('button', { onclick: () => Page.go(`person-${p.id}`) }, Who.full(p), el('span', note(p))))));
}

/** A row of the people who are in, with their faces. */
function faces(ps, day) {
  return el('div.row', ps.slice(0, 14).map((p) => {
    const c = el('canvas', { width: 150, height: 180 });
    Face.paint(c, p, day);
    return el('button', { onclick: () => Page.go(`person-${p.id}`) }, c, el('span', p.name), el('span.sub', String(Day.age(p.born, day))));
  }));
}

/** Who lived in a house and when, as threads. */
function stay(h) {
  const rows = h.people, a = h.built, b = TONIGHT, W = 380, rh = Math.max(2.2, Math.min(7, 230 / Math.max(1, rows.length))), H = rows.length * rh + 22;
  const c = el('canvas', { width: W * 2, height: H * 2, role: 'img', 'aria-label': 'When each person lived in this house' }), g = c.getContext('2d');
  g.scale(2, 2);
  const X = (d) => (d - a) / (b - a) * W;
  h.states.forEach(([d, s], i) => {
    const e = i + 1 < h.states.length ? h.states[i + 1][0] : b;
    g.fillStyle = { lived: '#1d4640', built: '#1d4640', seasonal: '#1d4640', empty: '#12312c', roofless: '#0d2824', walls: '#0b2320', burnt: '#4a231c', buried: '#8aa79d' }[s] || '#0b2320';
    g.fillRect(X(d), 0, X(e) - X(d), H - 18);
  });
  rows.forEach((r, i) => {
    g.fillStyle = r.p.sex === 'f' ? '#e0a56a' : '#8fc0b2';
    g.fillRect(X(r.from), i * rh + rh * 0.14, Math.max(1.4, X(Math.min(b, r.to)) - X(r.from)), rh * 0.68);
  });
  g.fillStyle = '#9dbbae';
  g.font = "500 13px 'Alegreya Sans', sans-serif";
  for (let y = Math.ceil(Day.year(a) / 50) * 50; y < 2020; y += 50) g.fillText(y, clamp(X(Day.of(y, 1, 1)) - 14, 0, W - 30), H - 3);
  g.fillStyle = '#ffdc93';
  g.fillRect(X(Scene.day), 0, 1.4, H - 18);
  return el('figure', c, el('figcaption', 'Everybody who has lived here, one thread each. The ground darkens where the house stood empty.'));
}

/** One day in the village: who was there, how old, what the weather was, what had just happened. */
function thatDay(day) {
  const here = Who.living(day).sort((p, q) => p.born - q.born), y = Day.year(day);
  const on = Z.events.filter((e) => e.day === day && e.text), near = Z.events.filter((e) => Math.abs(e.day - day) < 40 && e.day !== day && e.w >= 3), same = Z.people.filter((p) => Day.month(p.born) === Day.month(day) && Day.dom(p.born) === Day.dom(day) && p.born > 0);
  const oldest = here[0], youngest = here[here.length - 1], keeper = keeperOn('lamp', day), snow = Weather.snow(day), rain = Weather.rain(day), t = Weather.temp(day);
  const sky = rain > 0 ? (t < 1.5 ? 'It was snowing' : 'It rained') : 'It was dry', out = [];
  out.push(el('h2', `${Day.weekday(day)}, ${Day.text(day)}`));
  if (!here.length) out.push(el('p', 'There was nobody in the village.'));
  else {
    out.push(el('p', `${sky}, about ${Math.round(t)} degrees${snow > 5 ? `, with ${Math.round(snow)} centimetres of snow on the ground` : ''}. ${cap(plural(here.length, 'person was', 'people were'))} in the village.`));
    out.push(el('p', 'The oldest was ', whoButton(oldest), `, ${words(Day.age(oldest.born, day))}. The youngest was `, whoButton(youngest), Day.age(youngest.born, day) < 1 ? `, ${ageWords((day - youngest.born) / 365.25)}.` : `, ${words(Day.age(youngest.born, day))}.`, keeper ? [' The lamp was in the window of ', whoButton(keeper), '.'] : ''));
  }
  if (on.length) out.push(el('h3', 'On that very day'), el('ul.days', on.map((e) => dayLine(e))));
  if (near.length) out.push(el('h3', 'In the weeks around it'), el('ul.days', near.map((e) => dayLine(e))));
  if (same.length) out.push(el('h3', `Born on the same date in another year`), people(same, (p) => String(Day.year(p.born))));
  if (here.length) out.push(el('h3', 'Everybody who was there'), people(here, (p) => String(Day.age(p.born, day))));
  return out;
}
