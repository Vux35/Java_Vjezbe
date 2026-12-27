// ---- the first minute, and every minute after ---------------------------------------------------------------

const Caption = {
  tell() {
    const day = Scene.day, box = $('#caption');
    if (document.body.classList.contains('opening')) return;
    let e = null;
    if (Clock.playing) {
      const a = Reel.at(Clock.second);
      e = a.shown ? a.item.e : Caption.now && Caption.now.id === a.item.e.id && Clock.second - a.item.at < a.item.stay + 3 ? a.item.e : null;
    } else if (!Clock.flight) {
      // The last thing of any size that happened, unless it is long ago.
      const y = Day.year(day);
      for (const w of [6, 4, 3]) {
        for (const n of [y, y - 1]) for (const x of Z.byYear.get(n) || []) if (x.day <= day && x.w >= w && day - x.day < (w > 5 ? 330 : 120) && (!e || x.day >= e.day)) e = x;
        if (e) break;
      }
    } else return;
    if (Caption.now === e) return;
    Caption.now = e;
    if (!e) return box.replaceChildren();
    const days = day - e.day;
    box.replaceChildren(el('p.when', days < 1 || Clock.playing ? Day.text(e.day) : `${Day.text(e.day)}${days < 60 ? `, ${plural(Math.round(days), 'day')} before` : ''}`), el('p', ...rich(e.text), e.why.length ? el('button.ask', { onclick: () => { Clock.stop(); Page.go(`why-${e.id}`); } }, 'Why?') : null));
  },
};

const Opening = {
  on: false,

  /** The lit window, and one question. */
  begin() {
    Opening.on = true;
    document.body.classList.add('opening');
    const k = keeperOn('lamp', TONIGHT), h = Z.houses[Who.houseOn(k, TONIGHT)], box = $('#opening .words');
    const turn = Look.clear(h.x, h.y, 92, 0.13, h);
    Object.assign(Scene.eye, { x: h.x, y: h.y, far: 300, turn: turn + 0.35, lift: 0.2 });
    Scene.goal = { ...Scene.eye, far: 92, turn, lift: 0.13 };
    Scene.slow = 0.16;
    const say = (when, big, small, ...acts) => {
      box.replaceChildren(...[el('p.when', when), el('h1', big), small ? el('p', small) : null, el('div.acts', ...acts)].filter(Boolean));
      box.animate && !calm() && box.animate([{ opacity: 0, transform: 'translateY(10px)' }, { opacity: 1, transform: 'none' }], { duration: 900, easing: 'ease-out' });
    };
    say('Tonight, 27 December 2026', 'There is a village where one window is lit.', null,
      el('button.act.main', { onclick: () => Opening.why() }, 'Why?'), el('button.act', { onclick: () => Opening.leave() }, 'Look around'));
    Opening.say = say;
  },

  why() {
    // Straight back, by the best road, stopping only at what matters.
    const path = [];
    let e = Z.events[Z.events.length - 1];
    while (e) {
      path.push(e);
      e = Why.next[e.id] >= 0 ? Z.events[Why.next[e.id]] : null;
    }
    Opening.path = path;
    Opening.step(1);
  },

  step(i) {
    const e = Opening.path[i], last = i === Opening.path.length - 1, from = Opening.path[i - 1], link = from.why.find(([c]) => c === e.id)[1];
    Scene.slow = 1.1;
    Page.visit(e);
    Scene.goal.lift = 0.15;
    Scene.goal.turn = Look.clear(Scene.goal.x, Scene.goal.y, Scene.goal.far, 0.15, null, Scene.eye.turn);
    Opening.say(Day.text(e.day), unlink(e.text), link, last ? el('button.act.main', { onclick: () => { Opening.leave(); Clock.hands = false; Clock.play(); } }, 'Now let the three hundred years run') : el('button.act.main', { onclick: () => Opening.step(i + 1) }, 'Why?'), last ? el('button.act', { onclick: () => Opening.leave() }, 'Look around') : el('button.act', { onclick: () => Opening.leave() }, 'Leave it there'));
  },

  leave(quiet) {
    if (!Opening.on) return;
    Opening.on = false;
    document.body.classList.remove('opening');
    $('#opening .words').replaceChildren();
    Scene.slow = null;
    Caption.now = undefined;
    if (!quiet) Object.assign(Scene.goal, { lift: Math.max(0.2, Scene.goal.lift), far: Math.max(170, Scene.goal.far) });
    Caption.tell();
    requestAnimationFrame(() => Ribbon.draw());
  },
};
window.Opening = Opening;

function dress() {
  const day = Scene.looksLike === null ? Scene.day : Scene.looksLike;
  $('#date b').textContent = Clock.playing ? String(Day.year(Scene.day)) : Day.text(Scene.day);
  if (Scene.light) {
    const n = Z.weather[Day.year(Scene.day) - 1726].people || 0;
    $('#date span').textContent = Clock.playing ? `${plural(n, 'person', 'people')}` : dayInWords(day, Scene.hour);
  }
  const b = $('#play');
  if (b.dataset.on !== String(Clock.playing)) {
    b.dataset.on = String(Clock.playing);
    b.setAttribute('aria-label', Clock.playing ? 'Stop' : 'Let time run');
    b.innerHTML = Clock.playing ? '<svg viewBox="0 0 20 20"><path d="M4 3h4v14H4zM12 3h4v14h-4z"/></svg>' : '<svg viewBox="0 0 20 20"><path d="M5 2.5v15l12-7.5z"/></svg>';
  }
}

async function start() {
  const total = 11;
  let got = 0;
  const word = $('#loading p');
  await loadVillage(() => {
    got++;
    word.textContent = got < total ? 'Three hundred years are on their way.' : 'Lighting the lamp.';
  });
  try {
    const r = await fetch('world/lives.json');
    if (r.ok) for (const l of await r.json()) Z.lives.set(l.id, l.text);
  } catch (e) {
    Z.lives = new Map();
  }
  await new Promise((ok) => setTimeout(ok, 30));
  Scene.init($('#valley'));
  Why.begin();
  Reel.cut();
  Page.init();
  Look.init(Scene.canvas);
  Ribbon.init($('#ribbon'));
  Scene.shift = [0, 0];
  Scene.wantShift = [0, 0];
  Clock.listeners.push(() => {
    Scene.need = true;
  });
  Clock.follow = (item) => {
    if (Clock.hands) return;
    const e = item.e, h = e.house !== undefined ? Z.houses[e.house] : null, g = Scene.goal;
    Scene.slow = 0.35;
    g.turn = 0.25 + 1.1 * Math.sin(item.at * 0.021);
    g.lift = 0.17 + 0.06 * Math.sin(item.at * 0.013);
    if (h) {
      g.x = mix(Land.CX, h.x, 0.75);
      g.y = mix(1235, h.y, 0.75);
      g.far = 190;
    } else Object.assign(g, { x: 1140, y: 1235, far: 330 });
  };
  Clock.ended = () => {
    const k = keeperOn('lamp', TONIGHT), h = Z.houses[Who.houseOn(k, TONIGHT)];
    if (!Clock.hands) Look.at(h.x, h.y, 120);
  };
  $('#play').addEventListener('click', () => {
    if (Clock.playing) Clock.stop();
    else {
      Clock.hands = false;
      Page.go('');
      Clock.play();
    }
  });
  $('#title').addEventListener('click', () => {
    Clock.go(TONIGHT, 23.6);
    Page.go('');
    const k = keeperOn('lamp', TONIGHT), h = Z.houses[Who.houseOn(k, TONIGHT)];
    Look.at(h.x, h.y, 150);
  });
  for (const b of document.querySelectorAll('#menu button')) b.addEventListener('click', () => Page.go(b.getAttribute('aria-current') === 'true' ? '' : b.dataset.go));
  for (const b of document.querySelectorAll('#scales button')) b.addEventListener('click', () => {
    Ribbon.scale = b.dataset.scale;
    for (const o of document.querySelectorAll('#scales button')) o.setAttribute('aria-pressed', String(o === b));
    Ribbon.draw();
  });
  window.addEventListener('resize', () => {
    Scene.resize();
    Page.shift();
    Ribbon.draw();
  });
  Scene.day = TONIGHT;
  Scene.hour = 23.6;
  Scene.settle();
  if (Pages[location.hash.slice(1).split('-')[0]]) {
    const k = keeperOn('lamp', TONIGHT), h = Z.houses[Who.houseOn(k, TONIGHT)];
    Look.at(h.x, h.y, 170);
    Page.turn();
  } else Opening.begin();
  let before = performance.now(), names = 0, heavy = 0, count = 0;
  const loop = (now) => {
    const dt = Math.min(0.1, (now - before) / 1000);
    before = now;
    const time = Clock.tick(dt), eye = Scene.glide(dt), s = Scene.shift, w = Scene.wantShift;
    for (const i of [0, 1]) s[i] += (w[i] - s[i]) * (calm() ? 1 : 1 - Math.exp(-dt * 7));
    const alive = !calm() && !document.hidden;
    if (time || Scene.need || eye || alive) {
      Scene.need = false;
      Scene.settle();
      Scene.draw(now / 1000);
      if (time || eye || now - names > 250) {
        names = now;
        Names.show();
        dress();
        Caption.tell();
        Ribbon.draw();
      }
    }
    // If the machine is struggling, paint a smaller picture rather than a slower one.
    if (alive && ++count > 30) {
      heavy = mix(heavy, dt, 0.06);
      if (count > 90 && heavy > 0.042 && (Scene.sharp || 1) > 0.45) {
        Scene.sharp = (Scene.sharp || 1) * 0.8;
        Scene.resize();
        count = 0;
        heavy = 0.02;
      }
    }
    requestAnimationFrame(loop);
  };
  requestAnimationFrame((t) => {
    before = t;
    loop(t);
    $('#loading').classList.add('gone');
    setTimeout(() => $('#loading').remove(), 1600);
    window.started = true;
  });
}

if ($('#valley') && $('#loading')) start().catch((e) => {
  console.error(e);
  $('#loading p').textContent = String(e.message).includes('webgl') ? 'This page needs WebGL 2, which this browser does not offer. The village is still there; try another browser.' : `Something went wrong on the way up: ${e.message}`;
});
