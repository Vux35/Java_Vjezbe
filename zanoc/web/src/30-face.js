// ---- faces, painted from what people inherited ----------------------------------------------------

const TRAITS = ['wide', 'long', 'jaw', 'chin', 'nose', 'nostril', 'hook', 'eye', 'space', 'tilt', 'brow', 'arch', 'lips', 'mouth', 'ears', 'cheeks', 'skin', 'curl', 'freckles', 'height', 'build'];
const TEMPER = ['stubborn', 'warm', 'restless', 'brave', 'witty', 'gloomy', 'pious', 'thrifty', 'voice', 'hands', 'vigour', 'twins'];
const HAIR = { black: '#26211f', brown: '#4d3423', dark: '#33261d', chestnut: '#6b3d22', fair: '#b98d4c', blond: '#c69a55', red: '#a4482a', auburn: '#7d3a22' };
const EYES = { brown: '#6a4425', green: '#5d7f4b', blue: '#5a8aa3', grey: '#7d8c8c', hazel: '#87703a', black: '#33261c' };

const traitsOf = (p) => {
  if (!p.trait) {
    p.trait = {};
    TRAITS.forEach((n, i) => (p.trait[n] = p.face ? (parseInt(p.face[i], 36) - 17.5) / 6 : 0));
    TEMPER.forEach((n, i) => (p.trait[n] = p.temper ? (parseInt(p.temper[i], 36) - 17.5) / 6 : 0));
  }
  return p.trait;
};

const Face = {
  /** Paints somebody as they were on a day of their life. The sheet is 200 by 240. */
  paint(canvas, p, day) {
    const k = canvas.width / 200, g = canvas.getContext('2d'), t = traitsOf(p), year = Day.year(day), age = clamp((day - p.born) / 365.25, 0, 110);
    const r = stream(p.id * 7919 + 13), woman = p.sex === 'f', sworn = p.marks.includes('sworn'), dress = sworn ? 'm' : p.sex;
    g.setTransform(k, 0, 0, k, 0, 0);
    g.lineCap = g.lineJoin = 'round';
    const grown = smooth(2, 19, age), old = smooth(42, 82, age), child = 1 - grown, baby = age < 1.6;
    const ink = 'rgba(38,28,24,.85)', col = (c) => `rgb(${c.map((v) => Math.round(clamp(v) * 255)).join(',')})`;
    const skin = V3.mix(V3.mix(hex('#f1cdac'), hex('#c78c60'), clamp(0.42 + t.skin * 0.16)), hex('#d9a583'), 0.25 + 0.2 * old), shade = V3.mix(skin, hex('#8a4f3a'), 0.36), light = V3.mix(skin, hex('#fff0d8'), 0.45);
    const born = hex(HAIR[p.hair] || HAIR.brown), grey = smooth(38 + t.vigour * 4, 68 + t.vigour * 4, age), hair = V3.mix(V3.mix(born, hex('#d9b070'), child * (p.hair === 'black' ? 0.05 : 0.3)), hex('#dcdcd4'), grey), hairDark = V3.scale(hair, 0.66), hairLight = V3.mix(hair, hex('#ffe8c0'), 0.3);
    Face.behind(g, p, r, year);

    // The shape of the head.
    const cx = 100, W = (39 + 3.6 * t.wide + 1.6 * t.build) * mix(0.93, 1, grown), top = 58 - 2 * t.long, eyeY = mix(116, 107, grown) + t.long * 0.8;
    const chinY = mix(148, 163, grown) + 4.2 * t.long * grown + 2.4 * t.chin * grown, jawW = W * (0.77 + 0.055 * t.jaw * grown + (dress === 'm' ? 0.045 : -0.02) * grown + child * 0.1), jawY = mix(eyeY, chinY, 0.68), chinW = (10.5 + 2.2 * t.jaw + (dress === 'm' ? 2 : 0)) * mix(1.15, 1, grown);
    const head = () => {
      g.beginPath();
      g.moveTo(cx, top);
      g.bezierCurveTo(cx + W * 0.75, top, cx + W * 1.03, eyeY - 32, cx + W, eyeY + 2);
      g.bezierCurveTo(cx + W * 0.99, eyeY + 22, cx + jawW * 1.04, jawY - 8, cx + jawW * 0.9, jawY + 2);
      g.bezierCurveTo(cx + jawW * 0.72, chinY - 6, cx + chinW, chinY, cx, chinY);
      g.bezierCurveTo(cx - chinW, chinY, cx - jawW * 0.72, chinY - 6, cx - jawW * 0.9, jawY + 2);
      g.bezierCurveTo(cx - jawW * 1.04, jawY - 8, cx - W * 0.99, eyeY + 22, cx - W, eyeY + 2);
      g.bezierCurveTo(cx - W * 1.03, eyeY - 32, cx - W * 0.75, top, cx, top);
      g.closePath();
    };
    const wear = Face.wardrobe(p, day, year, age, r, dress), braid = woman && !sworn;

    if (baby) return Face.swaddled(g, p, { cx, skin, shade, light, hair, ink, col, age, t, r, year });

    // Long hair hangs behind everything else.
    if (braid && wear.head !== 'scarf') {
      g.fillStyle = col(hairDark);
      g.beginPath();
      if (wear.hair === 'long') g.ellipse(cx, eyeY + 14, W * 1.24, 58, 0, 0, TAU);
      else if (wear.hair === 'bob') g.ellipse(cx, eyeY - 2, W * 1.22, 45, 0, 0, TAU);
      else g.ellipse(cx, eyeY - 12, W * 1.08, 43, 0, 0, TAU);
      g.fill();
      if (wear.hair === 'plaits') for (const s of [-1, 1]) Face.plait(g, cx + s * W * 0.94, eyeY + 14, s, col, hair, hairDark);
    }
    if (wear.head === 'scarf') Face.scarfBehind(g, cx, eyeY, W, chinY, wear, col);
    Face.body(g, cx, chinY, W, t, wear, col, skin, shade, grown, dress, age, r);

    // Ears.
    if (wear.head !== 'scarf') for (const s of [-1, 1]) {
      const e = 7.4 + 1.5 * t.ears + old * 1.4;
      g.fillStyle = col(V3.mix(skin, shade, s < 0 ? 0.5 : 0.15));
      g.strokeStyle = ink;
      g.lineWidth = 1;
      g.beginPath();
      g.ellipse(cx + s * (W + 1.6), eyeY + 6, e * 0.62, e * 1.3, s * 0.16, 0, TAU);
      g.fill();
      g.stroke();
      g.strokeStyle = col(shade);
      g.beginPath();
      g.arc(cx + s * (W + 2), eyeY + 5, e * 0.42, 0, TAU);
      g.stroke();
    }

    head();
    g.fillStyle = col(skin);
    g.fill();
    g.save();
    g.clip();
    // Light from the right, built up in dabs.
    for (let i = 0; i < 150; i++) {
      const x = cx + (r() * 2 - 1) * W, y = mix(top, chinY, r()), s = (x - cx) / W, v = s * 0.8 + (0.5 - (y - top) / (chinY - top)) * 0.5 + (r() - 0.5) * 0.5;
      g.fillStyle = col(v > 0 ? light : shade);
      g.globalAlpha = Math.min(0.2, Math.abs(v) * 0.17);
      g.beginPath();
      g.ellipse(x, y, 7 + r() * 8, 3 + r() * 4, 0.5 + r(), 0, TAU);
      g.fill();
    }
    const cheek = 0.2 + 0.1 * t.cheeks + child * 0.16 + (year < 1950 ? 0.05 : 0);
    for (const s of [-1, 1]) {
      const q = g.createRadialGradient(cx + s * W * 0.56, eyeY + 24, 0, cx + s * W * 0.56, eyeY + 24, 17 + 2 * t.cheeks);
      q.addColorStop(0, `rgba(206,74,56,${clamp(cheek, 0.06, 0.5)})`);
      q.addColorStop(1, 'rgba(206,74,56,0)');
      g.globalAlpha = 1;
      g.fillStyle = q;
      g.fillRect(cx - W, eyeY, 2 * W, 60);
    }
    // Under the chin and along the left it is always a little darker.
    g.globalAlpha = 0.35;
    g.strokeStyle = col(shade);
    g.lineWidth = 11;
    g.beginPath();
    g.moveTo(cx - W, eyeY - 20);
    g.bezierCurveTo(cx - W, eyeY + 30, cx - jawW * 0.8, chinY, cx, chinY + 2);
    g.stroke();
    g.globalAlpha = 1;
    if (t.freckles > 0.7 || p.hair === 'red') for (let i = 0; i < 34; i++) {
      g.fillStyle = 'rgba(150,84,48,.38)';
      g.beginPath();
      g.arc(cx + (r() * 2 - 1) * W * 0.72, eyeY + 10 + r() * 20, 0.6 + r() * 0.7, 0, TAU);
      g.fill();
    }
    g.restore();
    head();
    g.strokeStyle = ink;
    g.lineWidth = 1.5;
    g.stroke();

    Face.features(g, p, { cx, W, eyeY, chinY, top, t, age, old, child, grown, ink, col, skin, shade, light, hair, hairDark, r, day, year, dress, woman });
    if (dress === 'm' && !sworn && age > 17) Face.beard(g, p, { cx, W, jawW, eyeY, chinY, jawY, t, age, col, hair, hairDark, hairLight, r, year, head });
    Face.top(g, p, { cx, W, eyeY, top, chinY, t, age, old, child, col, hair, hairDark, hairLight, r, year, wear, dress, grey, ink });
    Face.glass(g, r);
  },

  /** What is behind somebody depends on whose they are. */
  behind(g, p, r, year) {
    const by = { Kremenović: ['#4e6a70', '#93aba6'], Javorac: ['#7c4a2c', '#cf9550'], Tmušić: ['#1d3f3c', '#56806f'], Vrelić: ['#28605f', '#8fc0b2'], Nahod: ['#4d4a63', '#a39bab'] };
    const c = by[p.clan] || [['#5b6540', '#a9aa6c'], ['#6b4f45', '#b58f72'], ['#39584c', '#8caa86'], ['#4b5a6b', '#9aaeb0']][Math.floor(dice(p.clan.length, p.clan.charCodeAt(0), p.clan.charCodeAt(1)) * 4)];
    const q = g.createLinearGradient(0, 0, 0, 240);
    q.addColorStop(0, c[0]);
    q.addColorStop(1, c[1]);
    g.globalAlpha = 1;
    g.fillStyle = q;
    g.fillRect(0, 0, 200, 240);
    for (let i = 0; i < 90; i++) {
      g.fillStyle = r() < 0.5 ? 'rgba(255,255,240,.05)' : 'rgba(0,20,18,.07)';
      g.beginPath();
      g.ellipse(r() * 200, r() * 240, 12 + r() * 26, 3 + r() * 5, -0.1 + r() * 0.2, 0, TAU);
      g.fill();
    }
    // The ridge, and the notch in it.
    g.fillStyle = 'rgba(8,30,28,.4)';
    g.beginPath();
    g.moveTo(0, 240);
    g.lineTo(0, 120);
    const s = dice(p.id, 4) * 9;
    for (let x = 0; x <= 200; x += 8) g.lineTo(x, 112 + 13 * wave(x / 34 + s, 5) + 5 * wave(x / 11 + s, 6) + (Math.abs(x - 150) < 9 ? 13 : 0));
    g.lineTo(200, 240);
    g.fill();
  },

  /** What people wore, near enough. */
  wardrobe(p, day, year, age, r, dress) {
    const widow = p.wed.some(([q, , to]) => to >= 0 && to < day && Z.people[q].died === to) && !p.wed.some(([, from, to]) => from <= day && (to < 0 || to > day));
    const wed = p.wed.some(([, from]) => from <= day), pick = (...a) => a[Math.floor(r() * a.length)], w = { widow, wed };
    if (dress === 'm') {
      w.body = year < 1885 ? 'waistcoat' : year < 1962 ? 'jacket' : year < 1992 ? pick('jumper', 'shirt', 'jacket') : pick('jumper', 'fleece', 'shirt', 'fleece');
      w.color = w.body === 'waistcoat' ? pick('#7b2c26', '#2f3d45', '#5a3a26', '#7b2c26') : w.body === 'jacket' ? pick('#46423c', '#3c4648', '#5a5142') : w.body === 'jumper' ? pick('#7a4b2e', '#3f5f5a', '#6d6f57', '#89463a') : w.body === 'fleece' ? pick('#2f5c66', '#7c3b32', '#4b5a41', '#38424f') : pick('#8f9d9a', '#a9825b', '#6b7f8c');
      w.head = age < 6 ? 'none' : year < 1905 ? (r() < 0.78 ? 'cap' : r() < 0.5 ? 'fur' : 'none') : year < 1968 ? (r() < 0.62 && age > 14 ? 'flat' : 'none') : year < 1990 && age > 58 ? 'flat' : year > 2000 && r() < 0.2 ? 'wool' : 'none';
    } else {
      w.body = year < 1925 ? 'bodice' : year < 1968 ? 'blouse' : year < 1995 ? pick('blouse', 'jumper') : pick('jumper', 'fleece', 'blouse');
      w.color = widow && year < 1990 ? '#2b2b2c' : w.body === 'bodice' ? pick('#8a2f2b', '#33584f', '#6d3350', '#8a2f2b', '#3b4a68') : w.body === 'blouse' ? pick('#b9c7bd', '#8f4a3c', '#5f7f86', '#c4a767') : pick('#8b4a5a', '#4d7a73', '#b98344', '#5a5f7c');
      const covered = year < 1935 ? wed || age > 26 : year < 1972 ? (wed && r() < 0.75) || age > 50 : age > 66 && year < 2008;
      w.head = covered ? 'scarf' : 'none';
      w.scarf = widow ? '#29282a' : year < 1860 ? pick('#efe8d6', '#efe8d6', '#b23b2e', '#e2c27a') : pick('#f0ead9', '#b8402f', '#355f58', '#d9a441', '#6d4a6a');
      w.hair = age < 14 ? 'plaits' : year < 1928 ? (age < 24 ? 'plaits' : 'crown') : year < 1968 ? pick('crown', 'bob', 'bob') : year < 1988 ? pick('bob', 'long', 'bob') : age > 55 ? 'bob' : pick('long', 'bob', 'long', 'crown');
    }
    return w;
  },

  body(g, cx, chinY, W, t, wear, col, skin, shade, grown, dress, age, r) {
    const neck = (dress === 'm' ? 19 : 14.5) * mix(0.72, 1, grown) + t.build * 1.4, sh = mix(47, dress === 'm' ? 76 : 65, grown) + 4 * t.build, y = chinY + mix(12, 20, grown);
    g.fillStyle = col(V3.mix(skin, shade, 0.62));
    g.beginPath();
    g.moveTo(cx - neck, chinY - 22);
    g.lineTo(cx - neck - 3, y + 12);
    g.lineTo(cx + neck + 3, y + 12);
    g.lineTo(cx + neck, chinY - 22);
    g.fill();
    const trunk = () => {
      g.beginPath();
      g.moveTo(cx - sh - 8, 242);
      g.bezierCurveTo(cx - sh - 5, y + 22, cx - sh * 0.75, y + 12, cx - neck - 2, y - 1);
      g.quadraticCurveTo(cx, y + 17, cx + neck + 2, y - 1);
      g.bezierCurveTo(cx + sh * 0.75, y + 12, cx + sh + 5, y + 22, cx + sh + 8, 242);
      g.closePath();
    };
    const linen = '#e9e2cd', c = wear.color;
    trunk();
    g.fillStyle = ['waistcoat', 'bodice'].includes(wear.body) ? linen : c;
    g.fill();
    g.save();
    trunk();
    g.clip();
    for (let i = 0; i < 46; i++) {
      g.fillStyle = r() < 0.5 ? 'rgba(255,250,230,.09)' : 'rgba(20,14,10,.1)';
      g.beginPath();
      g.ellipse(cx + (r() * 2 - 1) * sh, y + r() * 60, 4 + r() * 5, 16 + r() * 18, (r() - 0.5) * 0.5, 0, TAU);
      g.fill();
    }
    const v = (deep, wide) => {
      g.beginPath();
      g.moveTo(cx - wide, y - 6);
      g.lineTo(cx, y + deep);
      g.lineTo(cx + wide, y - 6);
    };
    if (wear.body === 'waistcoat' || wear.body === 'bodice') {
      for (const s of [-1, 1]) {
        g.fillStyle = c;
        g.beginPath();
        g.moveTo(cx + s * (neck + 9), y);
        g.quadraticCurveTo(cx + s * (neck + 2), y + 40, cx + s * 5, 242);
        g.lineTo(cx + s * sh * 0.86, 242);
        g.quadraticCurveTo(cx + s * sh * 0.72, y + 30, cx + s * sh * 0.62, y + 8);
        g.closePath();
        g.fill();
        g.strokeStyle = '#d8ab4a';
        g.lineWidth = 1.7;
        g.beginPath();
        g.moveTo(cx + s * (neck + 9), y + 1);
        g.quadraticCurveTo(cx + s * (neck + 2), y + 40, cx + s * 5, 242);
        g.stroke();
        for (let i = 0; i < 5; i++) {
          g.fillStyle = '#d8ab4a';
          g.beginPath();
          g.arc(cx + s * (neck + 11 - i * 2.5), y + 14 + i * 12, 1.5, 0, TAU);
          g.fill();
        }
      }
      g.strokeStyle = wear.widow ? '#444' : '#b23b2e';
      g.lineWidth = 1.5;
      g.setLineDash([2, 2.4]);
      g.beginPath();
      g.moveTo(cx - neck - 1, y + 2);
      g.quadraticCurveTo(cx, y + 20, cx + neck + 1, y + 2);
      g.stroke();
      g.setLineDash([]);
    } else if (wear.body === 'jacket') {
      g.fillStyle = linen;
      v(46, neck + 6);
      g.fill();
      g.strokeStyle = 'rgba(20,16,12,.7)';
      g.lineWidth = 1.6;
      v(48, neck + 7);
      g.stroke();
      g.strokeStyle = 'rgba(30,25,20,.35)';
      g.lineWidth = 1;
      g.beginPath();
      g.moveTo(cx, y + 14);
      g.lineTo(cx, y + 46);
      g.stroke();
    } else if (wear.body === 'blouse' || wear.body === 'shirt') {
      g.fillStyle = 'rgba(255,255,255,.22)';
      for (const s of [-1, 1]) {
        g.beginPath();
        g.moveTo(cx + s * (neck + 3), y - 3);
        g.lineTo(cx + s * 2, y + 17);
        g.lineTo(cx + s * (neck + 11), y + 17);
        g.closePath();
        g.fill();
      }
      for (let i = 0; i < 3; i++) {
        g.fillStyle = 'rgba(30,25,20,.5)';
        g.beginPath();
        g.arc(cx, y + 28 + i * 15, 1.6, 0, TAU);
        g.fill();
      }
    } else {
      g.strokeStyle = 'rgba(20,16,12,.35)';
      g.lineWidth = 6;
      g.beginPath();
      g.moveTo(cx - neck - 1, y);
      g.quadraticCurveTo(cx, y + 18, cx + neck + 1, y);
      g.stroke();
      if (wear.body === 'fleece') {
        g.lineWidth = 1.6;
        g.beginPath();
        g.moveTo(cx, y + 12);
        g.lineTo(cx, 242);
        g.stroke();
      }
    }
    g.restore();
    trunk();
    g.strokeStyle = 'rgba(38,28,24,.8)';
    g.lineWidth = 1.5;
    g.stroke();
  },

  features(g, p, o) {
    const { cx, W, eyeY, chinY, t, age, old, child, grown, ink, col, skin, shade, light, hair, hairDark, r, dress } = o;
    const gap = 17.5 + 1.5 * t.space - child * 0.5, size = (8 + 0.95 * t.eye) * mix(1.12, 1, grown) * (1 - old * 0.1), open = (4.5 + 0.55 * t.eye) * mix(1.24, 1, grown) * (1 - old * 0.28), tilt = -0.05 * t.tilt;
    const one = p.marks.includes('one eyed'), blind = p.marks.includes('blind'), iris = EYES[p.eyes] || EYES.brown, mood = clamp(t.warm * 0.4 + t.witty * 0.35 - t.gloomy * 0.55, -1.3, 1.3);
    for (const s of [-1, 1]) {
      const x = cx + s * gap, bad = one && s === (p.id % 2 ? 1 : -1);
      // The hollow the eye sits in.
      g.fillStyle = col(shade);
      g.globalAlpha = 0.2 + 0.24 * old;
      g.beginPath();
      g.ellipse(x, eyeY + 0.5, size * 1.32, open * 1.95, tilt * s, 0, TAU);
      g.fill();
      g.globalAlpha = 1;
      g.save();
      g.translate(x, eyeY);
      g.rotate(tilt * s);
      if (bad) {
        g.strokeStyle = ink;
        g.lineWidth = 1.7;
        g.beginPath();
        g.moveTo(-size, 1);
        g.quadraticCurveTo(0, open * 0.9, size, 1);
        g.stroke();
      } else {
        const almond = () => {
          g.beginPath();
          g.moveTo(-size, s * 0.6);
          g.quadraticCurveTo(-size * 0.2, -open * 1.75, size, -s * 0.2);
          g.quadraticCurveTo(size * 0.1, open * 1.55, -size, s * 0.6);
        };
        almond();
        g.fillStyle = '#f3ece0';
        g.fill();
        g.save();
        g.clip();
        g.fillStyle = blind ? '#c9d2cd' : iris;
        g.beginPath();
        g.arc(0.4, -0.2, open * 0.98, 0, TAU);
        g.fill();
        if (!blind) {
          g.fillStyle = '#17120f';
          g.beginPath();
          g.arc(0.4, -0.2, open * 0.48, 0, TAU);
          g.fill();
          g.fillStyle = 'rgba(255,255,245,.95)';
          g.beginPath();
          g.arc(open * 0.4, -open * 0.42, 1.05, 0, TAU);
          g.fill();
        }
        g.fillStyle = 'rgba(40,24,18,.28)';
        g.fillRect(-size, -open * 2, size * 2, open * 1.35);
        g.restore();
        g.strokeStyle = ink;
        g.lineWidth = dress === 'm' ? 1.7 : 2;
        g.beginPath();
        g.moveTo(-size - 0.5, s * 0.6);
        g.quadraticCurveTo(-size * 0.2, -open * 1.78, size + 0.5, -s * 0.2);
        g.stroke();
        g.lineWidth = 0.8;
        g.globalAlpha = 0.6;
        g.beginPath();
        g.moveTo(-size, s * 0.6);
        g.quadraticCurveTo(size * 0.1, open * 1.6, size, -s * 0.2);
        g.stroke();
        g.beginPath();
        g.moveTo(-size * 0.85, -open * 0.75);
        g.quadraticCurveTo(-size * 0.1, -open * 2.25, size * 0.9, -open * 0.95);
        g.stroke();
        g.globalAlpha = 1;
      }
      g.restore();
      // Brows.
      const by = eyeY - 13 - child * 0.6 - t.arch * 0.9 + (mood < 0 ? -0.6 : 0), bw = (2.3 + 0.75 * t.brow + (dress === 'm' ? 0.9 : 0)) * mix(0.62, 1, grown);
      g.strokeStyle = col(V3.mix(hairDark, hair, 0.35));
      for (let i = 0; i < 9; i++) {
        const u = i / 8, bx = x + s * mix(-size * 0.88, size * 1.28, u), y = by - Math.sin(u * Math.PI * 0.86) * (3 + 1.2 * t.arch) + u * 2.2 + (1 - u) * (t.stubborn > 0.8 ? 1.7 : 0);
        g.lineWidth = Math.max(0.6, bw * (1 - u * 0.55));
        g.beginPath();
        g.moveTo(bx - s * 1.8, y + 1);
        g.lineTo(bx + s * 2.6, y - 0.9 + u * 1.6);
        g.stroke();
      }
      if (old > 0.05) {
        g.strokeStyle = col(shade);
        g.lineWidth = 0.9;
        g.globalAlpha = Math.min(0.85, old * 1.1);
        for (let i = 0; i < 3; i++) {
          g.beginPath();
          g.moveTo(x + s * (size + 2.5), eyeY + (i - 1) * 2.2);
          g.lineTo(x + s * (size + 6.5 + old * 2), eyeY + (i - 1) * 5);
          g.stroke();
        }
        g.beginPath();
        g.moveTo(x - size * 0.8, eyeY + open * 1.9);
        g.quadraticCurveTo(x, eyeY + open * 2.7, x + size * 0.8, eyeY + open * 1.8);
        g.stroke();
        g.globalAlpha = 1;
      }
    }
    // Nose.
    const nl = mix(16, 27, grown) + 2.6 * t.nose * grown + old * 2, nw = (6.4 + 0.95 * t.nostril) * mix(0.82, 1, grown) + old * 0.8, ny = eyeY + nl, hook = t.hook * grown;
    g.fillStyle = col(light);
    g.globalAlpha = 0.42;
    g.beginPath();
    g.ellipse(cx + 1, eyeY + nl * 0.52, 2.5, nl * 0.44, 0, 0, TAU);
    g.fill();
    g.globalAlpha = 1;
    g.strokeStyle = 'rgba(92,48,34,.72)';
    g.lineWidth = 1.4;
    g.beginPath();
    g.moveTo(cx - 5, eyeY - 4);
    g.bezierCurveTo(cx - 3.2 - Math.max(0, hook) * 1.7, eyeY + nl * 0.38, cx - 3.5 - Math.max(0, hook) * 1.2, eyeY + nl * 0.62, cx - nw * 0.95, ny - 2.5);
    g.quadraticCurveTo(cx - nw * 1.15, ny + 2.4, cx - nw * 0.4, ny + 1.6);
    g.quadraticCurveTo(cx, ny + 4 + Math.max(0, hook) * 1.8, cx + nw * 0.4, ny + 1.6);
    g.quadraticCurveTo(cx + nw * 1.15, ny + 2.2, cx + nw * 0.95, ny - 2.5);
    g.stroke();
    g.fillStyle = 'rgba(70,34,26,.6)';
    for (const s of [-1, 1]) {
      g.beginPath();
      g.ellipse(cx + s * nw * 0.52, ny + 1.3, 1.6, 0.95, s * 0.4, 0, TAU);
      g.fill();
    }
    // Mouth.
    const mw = (12.2 + 1.6 * t.mouth) * mix(0.8, 1, grown), my = mix(ny + 10, mix(ny, chinY, 0.44), 0.75), full = (2.9 + 0.75 * t.lips) * (1 - old * 0.42), smile = mood * 1.7 + child * 1.2;
    const red = V3.mix(hex('#b04a3f'), V3.mix(skin, shade, 0.7), dress === 'm' ? 0.5 : 0.18 + old * 0.35);
    g.fillStyle = col(red);
    g.beginPath();
    g.moveTo(cx - mw, my - smile);
    g.quadraticCurveTo(cx - mw * 0.4, my - full * 1.35, cx, my - full * 0.72);
    g.quadraticCurveTo(cx + mw * 0.4, my - full * 1.35, cx + mw, my - smile);
    g.quadraticCurveTo(cx, my + full * 2.5, cx - mw, my - smile);
    g.fill();
    g.strokeStyle = 'rgba(74,26,22,.82)';
    g.lineWidth = 1.3;
    g.beginPath();
    g.moveTo(cx - mw - 0.6, my - smile);
    g.quadraticCurveTo(cx, my + smile * 1.1 + 0.4, cx + mw + 0.6, my - smile);
    g.stroke();
    g.fillStyle = 'rgba(255,225,205,.4)';
    g.beginPath();
    g.ellipse(cx + 2, my + full * 0.72, mw * 0.32, full * 0.3, 0, 0, TAU);
    g.fill();
    if (old > 0.02) {
      g.strokeStyle = col(shade);
      g.globalAlpha = Math.min(0.9, old * 1.15);
      g.lineWidth = 1.2;
      for (const s of [-1, 1]) {
        g.beginPath();
        g.moveTo(cx + s * (nw + 2.5), ny - 2);
        g.quadraticCurveTo(cx + s * (mw + 5), my - 7, cx + s * (mw + 4), my + 4 + old * 3);
        g.stroke();
      }
      for (let i = 0; i < 3; i++) {
        g.beginPath();
        g.moveTo(cx - 17, eyeY - 24 - i * 5);
        g.quadraticCurveTo(cx, eyeY - 27 - i * 5.4 + r() * 2, cx + 17, eyeY - 24 - i * 5);
        g.stroke();
      }
      g.globalAlpha = 1;
    }
    if (p.marks.includes('scarred')) {
      g.strokeStyle = 'rgba(158,72,60,.85)';
      g.lineWidth = 1.8;
      g.beginPath();
      g.moveTo(cx + W * 0.36, eyeY + 12);
      g.quadraticCurveTo(cx + W * 0.62, eyeY + 22, cx + W * 0.5, eyeY + 39);
      g.stroke();
    }
  },

  beard(g, p, o) {
    const { cx, W, jawW, eyeY, chinY, jawY, t, age, col, hair, hairDark, hairLight, r, year, head } = o, d = dice(p.id, 31), e = dice(p.id, 32);
    const chance = year < 1850 ? [0.86, 0.34] : year < 1918 ? [0.92, 0.2] : year < 1946 ? [0.5, 0.08] : year < 1985 ? [0.24, 0.05] : year < 2008 ? [0.14, 0.08] : [0.3, 0.3];
    const moustache = age > 21 && d < chance[0], beard = age > 26 && e < chance[1] + (age > 58 && year < 1930 ? 0.3 : 0);
    const nl = 27 + 2.6 * t.nose, ny = eyeY + nl, my = mix(ny + 10, mix(ny, chinY, 0.44), 0.75), tones = [hairDark, hair, hair, hairLight];
    if (!beard && age > 18) {
      g.save();
      head();
      g.clip();
      g.fillStyle = col(V3.mix(hair, hex('#3f4644'), 0.5));
      g.globalAlpha = 0.13;
      g.beginPath();
      g.ellipse(cx, chinY - 8, jawW * 0.86, 25, 0, 0, TAU);
      g.fill();
      g.restore();
      g.globalAlpha = 1;
    }
    if (beard) {
      const long = 5 + e * 60 * (year < 1930 ? 1 : 0.2);
      g.fillStyle = col(hair);
      g.beginPath();
      g.moveTo(cx - W * 0.985, eyeY + 12);
      g.bezierCurveTo(cx - W * 1.02, jawY + 6, cx - jawW * 0.72, chinY + long * 0.8, cx, chinY + 4 + long);
      g.bezierCurveTo(cx + jawW * 0.72, chinY + long * 0.8, cx + W * 1.02, jawY + 6, cx + W * 0.985, eyeY + 12);
      g.bezierCurveTo(cx + W * 0.8, my - 1, cx + 21, my - 7, cx + 14, my - 5);
      g.quadraticCurveTo(cx, my + 9, cx - 14, my - 5);
      g.bezierCurveTo(cx - 21, my - 7, cx - W * 0.8, my - 1, cx - W * 0.985, eyeY + 12);
      g.fill();
      for (let i = 0; i < 130; i++) {
        const a = (r() * 2 - 1), x = cx + a * W * 0.9, y0 = mix(my + 4, eyeY + 20, Math.abs(a) ** 1.4), y = y0 + r() * (chinY + long * (1 - Math.abs(a)) - y0);
        if (Math.abs(a) < 0.3 && y < my + 8) continue;
        g.strokeStyle = col(tones[Math.floor(r() * 4)]);
        g.globalAlpha = 0.6;
        g.lineWidth = 0.9;
        g.beginPath();
        g.moveTo(x, y);
        g.quadraticCurveTo(x + a * 2, y + 5, x + a * -1.5 + (r() - 0.5) * 3, y + 9);
        g.stroke();
      }
      g.globalAlpha = 1;
    }
    if (moustache || beard) {
      const big = year < 1920 ? 1 + 0.5 * dice(p.id, 33) : 0.62, m = 15 * big + t.mouth;
      for (const s of [-1, 1]) {
        g.fillStyle = col(V3.mix(hair, hairDark, 0.35));
        g.beginPath();
        g.moveTo(cx, my - 8.5);
        g.bezierCurveTo(cx + s * m * 0.4, my - 10, cx + s * m * 0.9, my - 5, cx + s * (m + 3), my - 4 + (big > 1.2 ? -4 : 2));
        g.bezierCurveTo(cx + s * m * 0.8, my + 1.5, cx + s * m * 0.35, my - 0.5, cx, my - 3.4);
        g.fill();
        for (let i = 0; i < 9; i++) {
          g.strokeStyle = col(tones[Math.floor(r() * 4)]);
          g.lineWidth = 0.8;
          const u = i / 9;
          g.beginPath();
          g.moveTo(cx + s * u * m * 0.8, my - 8.5 + u * 2.5);
          g.quadraticCurveTo(cx + s * (u * m * 0.8 + 3), my - 5, cx + s * (u * m * 0.8 + 5), my - 3 + u);
          g.stroke();
        }
      }
    }
  },

  plait(g, x, y, s, col, hair, dark) {
    for (let i = 0; i < 9; i++) {
      const w = 7.4 - i * 0.32, px = x + s * (i * 0.4 + 2), py = y + i * 9.2;
      g.fillStyle = col(i % 2 ? hair : V3.mix(hair, dark, 0.4));
      g.strokeStyle = 'rgba(38,28,24,.55)';
      g.lineWidth = 0.8;
      g.beginPath();
      g.ellipse(px, py, w, 6.6, (i % 2 ? 0.5 : -0.5), 0, TAU);
      g.fill();
      g.stroke();
    }
    g.fillStyle = '#b23b2e';
    g.fillRect(x + s * 5.6 - 4, y + 78, 8, 4.5);
  },

  scarfBehind(g, cx, eyeY, W, chinY, wear, col) {
    const c = hex(wear.scarf);
    g.fillStyle = col(V3.scale(c, 0.72));
    g.beginPath();
    g.moveTo(cx - W * 1.22, eyeY - 8);
    g.bezierCurveTo(cx - W * 1.5, chinY + 10, cx - W * 1.3, chinY + 36, cx - W * 0.6, chinY + 44);
    g.lineTo(cx + W * 0.6, chinY + 44);
    g.bezierCurveTo(cx + W * 1.3, chinY + 36, cx + W * 1.5, chinY + 10, cx + W * 1.22, eyeY - 8);
    g.fill();
  },

  /** Hair, forelock, and whatever is worn on top. */
  top(g, p, o) {
    const { cx, W, eyeY, top, chinY, t, age, old, child, col, hair, hairDark, hairLight, r, year, wear, dress, grey, ink } = o;
    const lock = p.marks.includes('forelock'), tones = [hairDark, hair, hair, hairLight], line = eyeY - 31 + child * 2, bald = dress === 'm' && dice(p.id, 41) < 0.4 ? smooth(34, 62, age) : 0;
    const strands = (n, f) => {
      for (let i = 0; i < n; i++) {
        g.strokeStyle = col(tones[Math.floor(r() * 4)]);
        g.lineWidth = 1 + r() * 1.3;
        g.globalAlpha = 0.75;
        g.beginPath();
        f(i / (n - 1));
        g.stroke();
      }
      g.globalAlpha = 1;
    };
    if (wear.head !== 'scarf') {
      g.fillStyle = col(hair);
      if (dress === 'm' || age < 5) {
        const side = eyeY - 2 + (year < 1850 ? 12 : 0);
        g.beginPath();
        g.moveTo(cx - W - 2, side);
        g.bezierCurveTo(cx - W - 9, line - 12, cx - W * 0.72, top - 15, cx + 2, top - 13);
        g.bezierCurveTo(cx + W * 0.76, top - 14, cx + W + 9, line - 10, cx + W + 2, side);
        g.lineTo(cx + W * 0.93, eyeY - 10);
        g.bezierCurveTo(cx + W * 0.88, line, cx + W * 0.62, line - 4 - bald * 13, cx + W * 0.3, line - 3 - bald * 17);
        g.quadraticCurveTo(cx - W * 0.2, line - 7 - bald * 18, cx - W * 0.6, line + 2 - bald * 16);
        g.quadraticCurveTo(cx - W * 0.86, line + 7, cx - W * 0.93, eyeY - 10);
        g.closePath();
        g.fill();
        strands(34, (u) => {
          const x = cx + (u * 2 - 1) * W * 0.98, a = (u * 2 - 1), y = top - 11 + a * a * 21, c = t.curl > 0.6 ? 6 : 1.5;
          g.moveTo(x * 0.96 + cx * 0.04, y);
          g.bezierCurveTo(x + c, y + 6, x - c, y + 9, x + a * 5, Math.max(y + 13, line - 4 - bald * 15 + a * a * 9));
        });
      } else {
        // Parted in the middle and drawn back.
        const low = wear.hair === 'bob' ? eyeY + 22 : wear.hair === 'long' ? eyeY + 38 : eyeY + 2;
        for (const s of [-1, 1]) {
          g.beginPath();
          g.moveTo(cx - s * 1, top - 9);
          g.bezierCurveTo(cx + s * W * 0.8, top - 13, cx + s * (W + 11), line, cx + s * (W + 5), low);
          g.quadraticCurveTo(cx + s * (W - 1), low + 4, cx + s * (W - 4), low - 6);
          g.bezierCurveTo(cx + s * W * 0.98, line + 16, cx + s * W * 0.68, line + 2, cx, line - 11);
          g.closePath();
          g.fill();
        }
        strands(40, (u) => {
          const s = u < 0.5 ? -1 : 1, v = (u % 0.5) * 2, w = t.curl > 0.6 ? 4 : 0;
          g.moveTo(cx + s * (1 + v * 4), top - 8 + v * 13);
          g.bezierCurveTo(cx + s * W * (0.55 + 0.35 * v), top - 6 + v * 12 + w, cx + s * (W + 6 - v * 4), line + 4 - w, cx + s * (W + 3 - v * 4), low - 8 + v * 4);
        });
        if (wear.hair === 'crown') {
          for (let i = 0; i < 13; i++) {
            const a = Math.PI * (1.06 + 0.88 * i / 12), x = cx + Math.cos(a) * (W * 0.98), y = eyeY - 24 + Math.sin(a) * 31;
            g.fillStyle = col(i % 2 ? hair : V3.mix(hair, hairDark, 0.5));
            g.strokeStyle = 'rgba(38,28,24,.5)';
            g.lineWidth = 0.8;
            g.beginPath();
            g.ellipse(x, y, 8.6, 5.6, a + Math.PI / 2 + (i % 2 ? 0.45 : -0.45), 0, TAU);
            g.fill();
            g.stroke();
          }
        }
      }
      if (lock) Face.lock(g, cx, line, top, false);
    }
    if (wear.head === 'scarf') {
      const c = hex(wear.scarf), dark = V3.scale(c, 0.74), pale = V3.mix(c, [1, 1, 0.92], 0.35);
      if (!wear.widow || lock) {
        g.fillStyle = col(hair);
        g.beginPath();
        g.moveTo(cx - W * 0.72, line + 9);
        g.quadraticCurveTo(cx - W * 0.3, line - 12, cx, line - 13);
        g.quadraticCurveTo(cx + W * 0.3, line - 12, cx + W * 0.72, line + 9);
        g.quadraticCurveTo(cx, line - 14, cx - W * 0.72, line + 9);
        g.fill();
      }
      const cloth = () => {
        g.beginPath();
        g.moveTo(cx - W * 0.95, eyeY + 18);
        g.bezierCurveTo(cx - W * 1.02, line + 4, cx - W * 0.66, line - 7, cx, line - 10);
        g.bezierCurveTo(cx + W * 0.66, line - 7, cx + W * 1.02, line + 4, cx + W * 0.95, eyeY + 18);
        g.bezierCurveTo(cx + W * 0.9, chinY - 12, cx + W * 0.4, chinY + 5, cx + 6, chinY + 12);
        g.lineTo(cx + W * 0.55, chinY + 20);
        g.bezierCurveTo(cx + W * 1.5, chinY - 10, cx + W * 1.52, top + 12, cx + W * 0.8, top - 11);
        g.quadraticCurveTo(cx, top - 27, cx - W * 0.8, top - 11);
        g.bezierCurveTo(cx - W * 1.52, top + 12, cx - W * 1.5, chinY - 10, cx - W * 0.55, chinY + 20);
        g.lineTo(cx - 6, chinY + 12);
        g.bezierCurveTo(cx - W * 0.4, chinY + 5, cx - W * 0.9, chinY - 12, cx - W * 0.95, eyeY + 18);
        g.closePath();
      };
      cloth();
      g.fillStyle = col(c);
      g.fill();
      g.save();
      cloth();
      g.clip();
      for (let i = 0; i < 70; i++) {
        const a = r() * TAU, d = W * (1 + r() * 0.5);
        g.strokeStyle = col(r() < 0.55 ? dark : pale);
        g.globalAlpha = 0.28;
        g.lineWidth = 2 + r() * 3;
        g.beginPath();
        g.moveTo(cx + Math.cos(a) * d, eyeY - 8 + Math.sin(a) * d * 1.2);
        g.quadraticCurveTo(cx + Math.cos(a + 0.2) * d * 0.98, eyeY - 8 + Math.sin(a + 0.2) * d * 1.2, cx + Math.cos(a + 0.42) * d * 0.92, eyeY - 8 + Math.sin(a + 0.42) * d * 1.14);
        g.stroke();
      }
      g.globalAlpha = 1;
      if (!wear.widow && dice(p.id, 51) < 0.6) for (let i = 0; i < 15; i++) {
        // A row of painted flowers along the edge.
        const a = Math.PI * (0.92 + 1.16 * i / 14), x = cx + Math.cos(a) * W * 1.12, y = eyeY - 6 + Math.sin(a) * 45;
        g.fillStyle = c[0] > 0.8 && c[2] > 0.6 ? '#b23b2e' : '#f0dfae';
        for (let j = 0; j < 5; j++) {
          g.beginPath();
          g.arc(x + Math.cos(j * 1.257) * 2.1, y + Math.sin(j * 1.257) * 2.1, 1.35, 0, TAU);
          g.fill();
        }
        g.fillStyle = '#4d7c4c';
        g.beginPath();
        g.arc(x, y, 1, 0, TAU);
        g.fill();
      }
      g.restore();
      cloth();
      g.strokeStyle = ink;
      g.lineWidth = 1.4;
      g.stroke();
      // The knot.
      g.fillStyle = col(V3.mix(c, dark, 0.4));
      g.beginPath();
      g.ellipse(cx, chinY + 14, 6.5, 5, 0, 0, TAU);
      g.fill();
      g.stroke();
      for (const s of [-1, 1]) {
        g.beginPath();
        g.moveTo(cx + s * 3, chinY + 17);
        g.quadraticCurveTo(cx + s * 10, chinY + 26, cx + s * 9, chinY + 40);
        g.lineTo(cx + s * 1.5, chinY + 34);
        g.closePath();
        g.fill();
        g.stroke();
      }
      if (lock) Face.lock(g, cx, line - 1, line - 11, true);
    } else if (wear.head === 'cap') {
      const red = dice(p.id, 52) < 0.5;
      g.fillStyle = red ? '#7e2622' : '#2d2b2c';
      g.beginPath();
      g.moveTo(cx - W * 0.95, line - 6);
      g.bezierCurveTo(cx - W * 0.9, top - 25, cx + W * 0.9, top - 25, cx + W * 0.95, line - 6);
      g.quadraticCurveTo(cx, line - 21, cx - W * 0.95, line - 6);
      g.fill();
      g.strokeStyle = ink;
      g.stroke();
      g.strokeStyle = '#1f1d1f';
      g.lineWidth = 6;
      g.beginPath();
      g.moveTo(cx - W * 0.94, line - 7);
      g.quadraticCurveTo(cx, line - 22, cx + W * 0.94, line - 7);
      g.stroke();
      if (lock) Face.lock(g, cx, line, line - 14, true);
    } else if (wear.head === 'fur') {
      g.fillStyle = '#4a3b2f';
      g.beginPath();
      g.moveTo(cx - W * 1.06, line);
      g.bezierCurveTo(cx - W * 1.1, top - 36, cx + W * 1.1, top - 36, cx + W * 1.06, line);
      g.quadraticCurveTo(cx, line - 13, cx - W * 1.06, line);
      g.fill();
      for (let i = 0; i < 150; i++) {
        const a = r() * 2 - 1, x = cx + a * W * 1.05, y = mix(top - 26, line - 7, r()) + a * a * 6;
        g.strokeStyle = r() < 0.5 ? '#382b22' : '#7a634c';
        g.lineWidth = 1.2;
        g.beginPath();
        g.moveTo(x, y);
        g.quadraticCurveTo(x + 2, y + 2, x + (r() - 0.5) * 7, y + 5);
        g.stroke();
      }
      if (lock) Face.lock(g, cx, line + 1, line - 8, true);
    } else if (wear.head === 'flat') {
      g.fillStyle = dice(p.id, 53) < 0.5 ? '#4c4a42' : '#3a4448';
      g.beginPath();
      g.moveTo(cx - W * 1.08, line - 4);
      g.bezierCurveTo(cx - W * 1.32, top - 20, cx + W * 1.1, top - 32, cx + W * 1.16, line - 6);
      g.quadraticCurveTo(cx, line - 16, cx - W * 1.08, line - 4);
      g.fill();
      g.strokeStyle = ink;
      g.lineWidth = 1.3;
      g.stroke();
      g.fillStyle = '#2d2f2e';
      g.beginPath();
      g.moveTo(cx - W * 0.98, line - 4);
      g.quadraticCurveTo(cx, line + 9, cx + W * 1.02, line - 6);
      g.quadraticCurveTo(cx, line - 15, cx - W * 0.98, line - 4);
      g.fill();
      if (lock) Face.lock(g, cx - 14, line + 3, line - 6, true);
    } else if (wear.head === 'wool') {
      const c = ['#a34a35', '#35625f', '#c79a3f'][Math.floor(dice(p.id, 54) * 3)];
      g.fillStyle = c;
      g.beginPath();
      g.moveTo(cx - W * 1.04, line + 4);
      g.bezierCurveTo(cx - W * 1.05, top - 34, cx + W * 1.05, top - 34, cx + W * 1.04, line + 4);
      g.quadraticCurveTo(cx, line - 8, cx - W * 1.04, line + 4);
      g.fill();
      g.strokeStyle = 'rgba(0,0,0,.25)';
      for (let i = -6; i <= 6; i++) {
        g.beginPath();
        g.moveTo(cx + i * 6.6, line - 6 + i * i * 0.2);
        g.quadraticCurveTo(cx + i * 6, top, cx + i * 3, top - 18);
        g.stroke();
      }
      if (lock) Face.lock(g, cx, line + 4, line - 5, true);
    }
  },

  /** The white lock that came up the road with Obrad Tmušić. */
  lock(g, cx, line, top, tucked) {
    g.fillStyle = '#f4f0e2';
    g.strokeStyle = 'rgba(120,110,95,.8)';
    g.lineWidth = 0.8;
    g.beginPath();
    g.moveTo(cx - 6, top - (tucked ? 0 : 7));
    g.bezierCurveTo(cx - 16, line - 8, cx - 15, line + 3, cx - 7, line + (tucked ? 9 : 6));
    g.bezierCurveTo(cx - 9, line - 1, cx + 2, line - 5, cx + 7, top - (tucked ? 0 : 6));
    g.closePath();
    g.fill();
    g.stroke();
    g.beginPath();
    g.moveTo(cx - 1, top - 2);
    g.quadraticCurveTo(cx - 10, line - 6, cx - 9, line + 3);
    g.stroke();
  },

  swaddled(g, p, o) {
    const { cx, skin, shade, light, hair, ink, col, t, r } = o, y = 122;
    g.save();
    g.translate(cx, y);
    g.rotate(-0.12);
    g.fillStyle = '#ece4cf';
    g.beginPath();
    g.ellipse(0, 40, 58, 92, 0, 0, TAU);
    g.fill();
    g.strokeStyle = ink;
    g.lineWidth = 1.4;
    g.stroke();
    for (let i = 0; i < 7; i++) {
      g.strokeStyle = i % 2 ? 'rgba(178,59,46,.75)' : 'rgba(120,108,84,.55)';
      g.lineWidth = i % 2 ? 3 : 1.6;
      g.beginPath();
      g.moveTo(-57, 34 + i * 14);
      g.quadraticCurveTo(0, 58 + i * 14, 57, 26 + i * 14);
      g.stroke();
    }
    g.fillStyle = col(skin);
    g.beginPath();
    g.ellipse(0, -4, 35 + t.wide * 1.5, 36 + t.long * 1.2, 0, 0, TAU);
    g.fill();
    g.stroke();
    g.fillStyle = 'rgba(214,84,66,.32)';
    for (const s of [-1, 1]) {
      g.beginPath();
      g.arc(s * 19, 10, 9, 0, TAU);
      g.fill();
    }
    g.strokeStyle = ink;
    g.lineWidth = 1.7;
    for (const s of [-1, 1]) {
      g.beginPath();
      g.moveTo(s * 14 - 7, 0);
      g.quadraticCurveTo(s * 14, 5, s * 14 + 7, 0);
      g.stroke();
      g.lineWidth = 0.9;
      g.beginPath();
      g.moveTo(s * 14 - 6, -9);
      g.quadraticCurveTo(s * 14, -12, s * 14 + 6, -9);
      g.stroke();
      g.lineWidth = 1.7;
    }
    g.lineWidth = 1.2;
    g.beginPath();
    g.arc(0, 8, 3, 0.3, Math.PI - 0.3);
    g.stroke();
    g.fillStyle = '#b8564a';
    g.beginPath();
    g.ellipse(0, 19, 6, 2.6, 0, 0, TAU);
    g.fill();
    g.strokeStyle = col(V3.mix(hair, light, 0.25));
    g.lineWidth = 1.4;
    for (let i = 0; i < 14; i++) {
      const a = (i / 13 - 0.5) * 1.5;
      g.beginPath();
      g.moveTo(Math.sin(a) * 30, -36 + a * a * 9);
      g.quadraticCurveTo(Math.sin(a) * 27, -30 + a * a * 8, Math.sin(a) * 25 + 3, -26 + a * a * 8);
      g.stroke();
    }
    if (p.marks.includes('forelock')) Face.lock(g, 0, -28, -38, false);
    g.restore();
    Face.glass(g, r);
  },

  /** The shine and the small flaws of a picture painted on the back of a pane. */
  glass(g, r) {
    g.globalAlpha = 1;
    const q = g.createLinearGradient(0, 0, 200, 240);
    q.addColorStop(0, 'rgba(255,255,240,.13)');
    q.addColorStop(0.32, 'rgba(255,255,240,0)');
    q.addColorStop(1, 'rgba(0,16,14,.2)');
    g.fillStyle = q;
    g.fillRect(0, 0, 200, 240);
  },
};
