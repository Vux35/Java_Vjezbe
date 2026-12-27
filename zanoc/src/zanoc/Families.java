package zanoc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Births, names, weddings, godparents, divided houses, orphans. */
final class Families {
    private final Village v;
    private final Rng r;
    private int sworn, foundlings;

    Families(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "families");
    }

    // ---- children ----------------------------------------------------------

    void monthly() {
        int year = v.year();
        double crowd = v.crowding();
        for (Person p : v.here()) {
            double a = p.exactAge(v.today);
            if (p.song == null && a > 3.4 && a < 13) {
                boolean motherless = p.mother == null || p.mother.dead();
                if (a > 5.6 || motherless && a > 3.4) v.lullaby.learn(p);
            }
        }
        for (Person w : new ArrayList<>(v.here())) {
            if (w.man() || w.due != Person.NEVER || w.union == null) continue;
            Person h = w.union.other(w);
            if (h.dead() || h.away != null) continue;
            double age = w.exactAge(v.today);
            if (age < 16.5 || age > 46) continue;
            int since = v.today - w.lastChildDay;
            if (since < 330) continue;
            double p = 0.088 * fertility(age);
            if (since < 620) p *= 0.35;
            if (w.home.hungry != null) p *= 0.4;
            p *= restraint(w, year);
            if (year < 1950) p *= Math.min(1, 1.55 - 0.62 * crowd);
            if (!r.chance(p)) continue;
            w.expectingBy = h;
            Tie old = secretLove(w, h);
            if (old != null) {
                w.expectingBy = old.other(w);
            }
            w.expectingTwins = r.chance(0.011 * Math.exp(0.7 * w.trait(Gene.TWINS)));
            w.due = v.today + 266 + r.between(-9, 9) - (w.expectingTwins ? 14 : 0);
            v.at(w.due, () -> labour(w));
        }
    }

    private static double fertility(double age) {
        if (age < 20) return 0.65;
        if (age < 30) return 1;
        if (age < 36) return 0.8;
        if (age < 41) return 0.45;
        return 0.14;
    }

    /** Families start to be planned, first a little, then a lot. */
    private double restraint(Person w, int year) {
        int living = 0;
        for (Person c : w.children) if (!c.dead()) living++;
        double want = year < 1890 ? 11 : year < 1930 ? 11 - (year - 1890) * 0.13 : year < 1970 ? 5.8 - (year - 1930) * 0.082 : 2.3;
        if (living >= want) return 0.06;
        if (living >= want - 1) return 0.5;
        return 1;
    }

    /** A flame that a wedding to somebody else did not put out. */
    private Tie secretLove(Person w, Person husband) {
        for (Tie t : w.ties) {
            if (t.flame < 42) continue;
            Person o = t.other(w);
            if (o == husband || !o.man() || !o.here() || o.exactAge(v.today) < 17 || o.exactAge(v.today) > 60) continue;
            if (r.chance(0.22 * Math.min(1.6, t.flame / 50) * (1 - 0.18 * w.trait(Gene.PIOUS)))) {
                Event e = v.log(Kind.LOVE, List.of(w, o), t.love, t.refused ? t.turned : null).what("secret").secret();
                e.weight(6);
                return t;
            }
        }
        return null;
    }

    private void labour(Person w) {
        w.due = Person.NEVER;
        if (w.dead() || w.goneForGood || w.home == null) return;
        int n = w.expectingTwins ? 2 : 1;
        Event because = w.unions.isEmpty() ? null : w.unions.get(w.unions.size() - 1).event;
        Person last = null;
        for (int i = 0; i < n; i++) {
            Person c = deliver(w, null, because);
            if (n == 2) c.marks.add(Person.Mark.TWIN);
            last = c;
        }
        Person first = last;
        double danger = (v.year() < 1890 ? 0.0085 : v.year() < 1950 ? 0.0085 - (v.year() - 1890) * 0.00012 : 0.0003) * (n == 2 ? 2.2 : 1)
                * (w.exactAge(v.today) > 38 ? 1.8 : 1) * (w.home.hungry != null ? 1.6 : 1);
        if (r.chance(danger)) {
            v.in(r.between(1, 11), () -> {
                if (w.here()) v.die(w, "childbed", first.birth);
            });
        }
    }

    /** Brings a child into the house of its mother. A name can be given, or left to custom. */
    Person deliver(Person w, String given, Event... because) {
        Person husband = w.unions.isEmpty() ? null : w.unions.get(w.unions.size() - 1).other(w);
        Person sire = w.expectingBy == null ? husband : w.expectingBy;
        Person.Sex sex = given != null ? Person.Sex.F : r.chance(0.512) ? Person.Sex.M : Person.Sex.F;
        String clan = husband == null ? w.home.clan : w.surname.startsWith("of ") ? husband.clan : w.surname;
        Genome g = Genome.child(w.genome, sire.genome, r);
        String name = given != null ? given : nameFor(sex, w, husband);
        Person c = v.add(name, sex, clan, v.today, g);
        c.mother = w;
        c.father = husband;
        c.sire = sire;
        c.traceKin();
        w.children.add(c);
        if (husband != null) husband.children.add(c);
        w.lastChildDay = v.today;
        v.enter(c, w.home);
        Person kum = chooseGodparent(c, w, husband);
        c.godparent = kum;
        c.birth = v.log(Kind.BIRTH, List.of(c, w), because);
        c.birth.house(w.home.house).what(sire == husband ? "" : "sire");
        Event before = v.since("birth");
        if (before != null && v.today - before.day > 3 * 365) c.birth.amount((v.today - before.day) / 365).weight(7);
        v.set("birth", c.birth);
        if (kum != null && husband != null) peaceThrough(kum, c, w, husband);
        v.keepsakes.onBirth(c);
        if (v.has("song") && w.children.size() <= 1) v.lullaby.onFirstChild(w);
        if (c.is(Person.Mark.DEAF)) v.in(r.between(300, 700), () -> v.lullaby.quiet(w, c));
        return c;
    }

    private String nameFor(Person.Sex sex, Person mother, Person father) {
        Set<String> taken = new HashSet<>();
        int buried = 0;
        for (Person s : mother.children) {
            if (s.dead()) buried++;
            else taken.add(s.name);
        }
        for (Person p : mother.home.members) taken.add(p.name);
        // A child born after others have died is given a name that asks it to stay, or one that frightens illness off.
        if (buried >= 2 && v.year() < 1930 && r.chance(0.42)) {
            String s = sex == Person.Sex.M ? r.pick("Vuk", "Stojan", "Stanko", "Živko") : r.pick("Stana", "Stanija", "Stoja", "Stojna");
            if (!taken.contains(s)) return s;
        }
        // After the dead of the family, most often.
        if (r.chance(v.year() < 1940 ? 0.45 : v.year() < 1990 ? 0.18 : 0.28)) {
            List<Person> pool = new ArrayList<>();
            for (Person p : new Person[]{mother, father}) {
                if (p == null) continue;
                for (Person up : new Person[]{p.mother, p.father}) {
                    if (up == null) continue;
                    if (up.dead() || v.year() > 1900) pool.add(up);
                    for (Person s : up.children) if (s.dead() && s != p) pool.add(s);
                }
            }
            pool.removeIf(q -> q.sex != sex || taken.contains(q.name));
            if (!pool.isEmpty()) return r.pick(pool).name;
        }
        List<String> pool = Names.pool(sex, v.year(), r);
        String best = null;
        int fewest = 99;
        for (int i = 0; i < 5; i++) {
            String s = r.pick(pool);
            if (taken.contains(s)) continue;
            int n = 0;
            for (Person p : v.here()) if (p.name.equals(s)) n++;
            if (n < fewest) {
                fewest = n;
                best = s;
            }
        }
        return best == null ? r.pick(pool) : best;
    }

    private Person chooseGodparent(Person c, Person w, Person husband) {
        if (husband == null && v.today < Cal.FIRST + 3) return null;
        List<Person> pool = new ArrayList<>();
        for (Person p : v.here()) {
            if (p.home == w.home || p.exactAge(v.today) < 18) continue;
            if (husband != null && v.kinship(p, husband) > 0.3 || v.kinship(p, w) > 0.3) continue;
            pool.add(p);
        }
        return r.weighted(pool, p -> {
            double t = v.warmth(p, w) + (husband == null ? 0 : v.warmth(p, husband));
            boolean cold = v.quarrels.notSpeaking(p.home, w.home);
            return cold ? 0.4 : Math.exp(t / 45);
        });
    }

    /** Holding an enemy's child at the font ends a quarrel. It is the oldest treaty there is. */
    private void peaceThrough(Person kum, Person c, Person w, Person husband) {
        Tie t = v.tie(kum, husband);
        t.kum = true;
        t.warmth = Math.min(100, t.warmth + 12);
        Feud f = v.quarrels.between(kum.home, w.home);
        if (f != null && f.heat > 30) {
            Event e = v.log(Kind.GODFATHER_PEACE, List.of(kum, husband.here() ? husband : w, c), f.last(), c.birth);
            v.quarrels.end(f, e);
            t.warmth = Math.max(t.warmth, 35);
        }
    }

    // ---- courting ----------------------------------------------------------

    /** Two people have made up their minds. Now everyone else gets a say. */
    void propose(Tie t) {
        Person man = t.a.man() ? t.a : t.b, woman = t.other(man);
        if (man.sex == woman.sex) {
            companions(t);
            return;
        }
        if (!man.here() || !woman.here() || man.married() || woman.married()) return;
        // She swore before witnesses. Most of them keep it, and nobody ever hears what it cost.
        if (woman.is(Person.Mark.SWORN) && r.chance(0.7)) return;
        int year = v.year();
        Person hm = man.home.head(v.today), hw = woman.home.head(v.today);
        Feud f = v.quarrels.between(man.home, woman.home);
        double consent = 0.86 - (f == null ? 0 : f.heat / 60) - (hw == null || hw == woman ? 0 : 0.07 * Math.max(0, hw.trait(Gene.STUBBORN)))
                - (hm == null || hm == man ? 0 : 0.05 * Math.max(0, hm.trait(Gene.STUBBORN)));
        if (man.home.hungry != null) consent -= 0.2;
        if (year > 1945) consent += 0.25;
        if (year > 1975) consent = 1;
        if (r.chance(consent)) {
            scheduleWedding(man, woman, t.love);
            return;
        }
        boolean hers = r.chance(0.7);
        Person against = hers ? hw : hm;
        if (against == null || against == man || against == woman) {
            scheduleWedding(man, woman, t.love);
            return;
        }
        Event no = v.log(Kind.REFUSED, List.of(woman, man, against), t.love, f == null ? null : f.last());
        no.what(f != null && f.heat > 30 ? "feud" : man.home.hungry != null ? "poor" : r.pick("too soon", "another", "pride", "land"));
        t.refused = true;
        t.turned = no;
        v.tie(against, hers ? man : woman).warmth -= 30;
        v.quarrels.provoke(man.home, woman.home, 10, no);
        double nerve = 0.34 + 0.13 * (man.trait(Gene.BRAVE) + woman.trait(Gene.BRAVE)) + 0.08 * woman.trait(Gene.RESTLESS);
        if (r.chance(nerve)) {
            v.in(r.between(12, 110), () -> elope(t, man, woman, no));
        }
    }

    private void elope(Tie t, Person man, Person woman, Event no) {
        if (!man.here() || !woman.here() || man.married() || woman.married()) return;
        Household hers = woman.home, his = man.home;
        Event e = v.log(Kind.ELOPEMENT, List.of(woman, man), no, t.love);
        e.where(r.pick(Names.NEIGHBOUR_NAMES));
        join(man, woman, e, t.love);
        v.quarrels.provoke(his, hers, 26, e);
        // His house takes them in, or they build where nobody asked them to.
        boolean welcome = r.chance(0.6);
        if (welcome) {
            v.enter(woman, his);
        } else {
            House h = v.hearths.build(man, his, List.of(e), true);
            Household n = v.household(man.surname);
            v.hearths.occupy(n, h, his, List.of(man, woman));
            n.origin = e;
        }
    }

    private void companions(Tie t) {
        Person a = t.a, b = t.b;
        if (!a.here() || !b.here() || a.married() || b.married()) return;
        if (v.today - Math.max(a.born, b.born) < 22 * 365) return;
        Event e = v.log(Kind.COMPANIONS, List.of(a, b), t.love);
        Household to = a.home.size() <= b.home.size() ? a.home : b.home;
        v.enter(a, to);
        v.enter(b, to);
        Union u = new Union(a, b, v.today, e, t.love);
        a.unions.add(u);
        b.unions.add(u);
        a.union = u;
        b.union = u;
    }

    private void scheduleWedding(Person man, Person woman, Event love) {
        int when;
        if (v.year() < 1950) {
            int start = v.next(11, 9);
            when = start + r.below(100);
        } else {
            when = v.today + r.between(40, 300);
        }
        v.at(when, () -> {
            if (!man.here() || !woman.here() || man.married() || woman.married()) return;
            if (v.families.inMourning(man.home) || v.families.inMourning(woman.home)) {
                v.in(150, () -> {
                    if (man.here() && woman.here() && !man.married() && !woman.married()) wedding(man, woman, love);
                });
            } else {
                wedding(man, woman, love);
            }
        });
    }

    boolean inMourning(Household h) {
        return v.today - h.mourning < 180;
    }

    void wedding(Person man, Person woman, Event... because) {
        Household from = woman.home, to = man.home;
        Event e = v.log(Kind.MARRIAGE, List.of(man, woman), because);
        e.house(to.house);
        join(man, woman, e, because.length > 0 ? because[0] : null);
        // A house with no sons may ask the groom to move in instead.
        boolean sonless = from != to && from != null && heirless(from, woman) && spareSon(man);
        if (sonless) {
            e.what("domazet");
            e.house(from.house);
            v.enter(man, from);
        } else {
            v.enter(woman, to);
        }
        List<Person> guests = new ArrayList<>(v.neighboursOf(to, 5));
        v.gather(e, guests);
        Person a = from == null ? null : from.head(v.today), b = to.head(v.today);
        if (a != null && b != null) v.tie(a, b).warmth += 18;
    }

    private void join(Person man, Person woman, Event e, Event met) {
        Union u = new Union(man, woman, v.today, e, met);
        man.unions.add(u);
        woman.unions.add(u);
        man.union = u;
        woman.union = u;
        woman.surname = man.surname;
        if (woman.marks.remove(Person.Mark.SWORN)) e.what("vow").weight(8);
    }

    private boolean heirless(Household h, Person daughter) {
        for (Person p : h.members) if (p != daughter && p.man() && p.exactAge(v.today) < 40) return false;
        return h.members.size() > 1;
    }

    private boolean spareSon(Person man) {
        int brothers = 0;
        for (Person p : man.home.members) if (p != man && p.man() && p.exactAge(v.today) > 6 && p.exactAge(v.today) < 45) brothers++;
        return brothers > 0;
    }

    // ---- the season of matchmaking ----------------------------------------

    void autumn() {
        int year = v.year();
        double crowd = v.crowding();
        List<Person> men = new ArrayList<>(), women = new ArrayList<>();
        for (Person p : v.here()) {
            if (p.married() || p.is(Person.Mark.SWORN)) continue;
            double age = p.exactAge(v.today);
            if (p.man() && age >= 20 && age < (year < 1950 ? 48 : 58)) men.add(p);
            if (!p.man() && age >= 17.5 && age < 31) women.add(p);
        }
        r.shuffle(men);
        for (Person m : men) {
            if (m.married() || m.home == null) continue;
            double age = m.exactAge(v.today);
            Tie own = flame(m);
            if (own != null && !own.refused && own.flame > 45) continue;
            boolean widower = !m.unions.isEmpty();
            double want = (age < 23 ? 0.12 : age < 30 ? 0.34 : age < 38 ? 0.22 : 0.09) * (widower && hasSmall(m) ? 2.2 : 1);
            if (m.home.hungry != null) want *= 0.4;
            // No land, no wedding.
            if (year < 1950) want *= Math.max(0.12, Math.min(1.25, 2.1 - 1.25 * crowd));
            // From the middle of the last century on, fewer and fewer brides would come up here.
            if (year > 1948) want *= Math.max(0.03, 1 - (year - 1948) / 34.0);
            if (m.is(Person.Mark.DEAF)) want *= 0.6;
            if (!r.chance(want)) continue;
            Person local = r.chance(0.42) ? localBride(m, women) : null;
            if (local != null) {
                Event met = v.sharedBy(m, local);
                scheduleWedding(m, local, met != null ? met : v.hearts.meeting(m, local));
            } else {
                int when = year < 1950 ? v.next(11, 9) + r.below(95) : v.today + r.between(20, 250);
                v.at(when, () -> brideFromOutside(m));
            }
        }
        for (Person w : women) {
            if (w.married() || !w.here() || w.home == null) continue;
            double age = w.exactAge(v.today);
            Tie own = flame(w);
            double p = age < 19 ? 0.10 : age < 24 ? 0.27 : 0.22;
            if (own != null && !own.refused) p *= 0.12;
            if (year > 1950) p *= 0.6;
            else p *= Math.max(0.5, Math.min(1.7, 0.2 + crowd));
            int othersAtHome = 0;
            for (Person q : w.home.members) if (!q.man() && q != w && q.exactAge(v.today) > 14 && q.exactAge(v.today) < 60) othersAtHome++;
            if (othersAtHome == 0) p *= 0.4;
            boolean sentAway = own != null && own.refused;
            if (sentAway) p = 0.42;
            if (w.is(Person.Mark.DEAF)) p *= 0.4;
            if (!r.chance(p)) continue;
            if (heirless(w.home, w) && r.chance(0.55)) {
                groomFromOutside(w);
                continue;
            }
            String to = r.pick(Names.NEIGHBOUR_NAMES);
            Event link = marriageLink(to);
            int when = v.next(11, 9) + r.below(95);
            Event why = sentAway ? own.turned : link != null ? link : w.birth != null ? w.birth : w.arrival;
            v.at(when, () -> {
                if (!w.here() || w.married()) return;
                v.leave(w, to, true, Kind.MARRIED_OUT, why);
            });
        }
        swornDaughter();
        returnToWork();
    }

    private boolean hasSmall(Person m) {
        for (Person c : m.children) if (!c.dead() && c.exactAge(v.today) < 12) return true;
        return false;
    }

    /** The strongest flame a single person still carries for someone single. */
    private Tie flame(Person p) {
        Tie best = null;
        for (Tie t : p.ties) {
            if (t.flame < 40) continue;
            Person o = t.other(p);
            if (o.dead() || !o.here() || o.married()) continue;
            if (best == null || t.flame > best.flame) best = t;
        }
        return best;
    }

    private Person localBride(Person m, List<Person> women) {
        List<Person> pool = new ArrayList<>();
        for (Person w : women) {
            if (w.married() || !w.here() || w.home == m.home || !allowed(m, w)) continue;
            if (v.quarrels.notSpeaking(m.home, w.home)) continue;
            Tie own = flame(w);
            if (own != null && !own.refused) continue;
            if (m.exactAge(v.today) - w.exactAge(v.today) > 17) continue;
            pool.add(w);
        }
        return r.weighted(pool, w -> Math.exp((v.warmth(m, w) + 10 * v.chemistry(m, w)) / 25));
    }

    /** No marriage inside a name, nor between second cousins or nearer, nor across a godparent's tie. */
    boolean allowed(Person m, Person w) {
        if (m.clan.equals(w.clan) && v.year() < 1960) return false;
        int d = v.kinDistance(m, w);
        if (d >= 0 && d < (v.year() < 1900 ? 6 : 7)) {
            // In a village this small, sometimes nobody mentions it until afterwards.
            if (d < 5 || !r.chance(0.35)) return false;
        }
        Tie t = v.tieIfAny(m, w);
        return t == null || !t.kum;
    }

    /** The last bride who came from a given village; the next one usually follows her. */
    private Event marriageLink(String village) {
        for (int i = v.events.size() - 1; i >= 0; i--) {
            Event e = v.events.get(i);
            if ((e.kind == Kind.MARRIAGE && e.who.size() > 1 && village.equals(e.who.get(1).origin)) && !e.who.get(1).dead()) return e;
            if (v.today - e.day > 60 * 365) return null;
        }
        return null;
    }

    private void brideFromOutside(Person m) {
        if (!m.here() || m.married()) return;
        int year = v.year();
        String from = null;
        Event link = null;
        if (r.chance(0.72)) {
            for (Person p : v.here()) {
                if (!p.man() && p.origin != null && Names.NEIGHBOURS.containsKey(p.origin) && r.chance(0.3)) {
                    from = p.origin;
                    link = p.unions.isEmpty() ? null : p.unions.get(0).event;
                }
            }
        }
        if (from == null) {
            from = r.pick(Names.NEIGHBOUR_NAMES);
            link = marriageLink(from);
        }
        String clan = r.pick(Names.NEIGHBOURS.get(from));
        if (year > 1965 && r.chance(0.5)) {
            from = "Varoš";
            clan = r.pick(Names.TOWN_CLANS);
            link = v.since("road");
        }
        double age = Math.max(17, Math.min(m.exactAge(v.today) + 2, 18 + Math.abs(r.gauss()) * 4 + (m.exactAge(v.today) > 34 ? 5 : 0)));
        int born = v.today - (int) (age * 365.25) - r.below(300);
        Person w = v.add(r.pick(Names.pool(Person.Sex.F, Cal.year(born), r)), Person.Sex.F, clan, born, Genome.stranger(r));
        w.origin = from;
        if (link == null) {
            Person dead = recentlyDeadMother(m);
            link = dead != null ? dead.death : m.birth != null ? m.birth : m.arrival;
        }
        w.home = null;
        Event e = v.log(Kind.MARRIAGE, List.of(m, w), link);
        e.house(m.home.house).what("from outside").where(from);
        w.arrival = e;
        join(m, w, e, link);
        v.enter(w, m.home);
        v.gather(e, v.neighboursOf(m.home, 5));
    }

    private Person recentlyDeadMother(Person m) {
        Person d = m.mother;
        return d != null && d.dead() && v.today - d.died < 5 * 365 ? d : null;
    }

    private void groomFromOutside(Person w) {
        int when = v.next(11, 9) + r.below(95);
        v.at(when, () -> {
            if (!w.here() || w.married() || !heirless(w.home, w)) return;
            String from = r.pick(Names.NEIGHBOUR_NAMES);
            String clan = r.pick(Names.NEIGHBOURS.get(from));
            int born = v.today - (int) ((21 + Math.abs(r.gauss()) * 4) * 365.25);
            Person m = v.add(r.pick(Names.pool(Person.Sex.M, Cal.year(born), r)), Person.Sex.M, clan, born, Genome.stranger(r));
            m.origin = from;
            Person father = w.father;
            Event e = v.log(Kind.MARRIED_IN, List.of(m, w), father != null && father.dead() ? father.death : w.birth != null ? w.birth : w.arrival);
            e.house(w.home.house).where(from).what(w.home.clan);
            m.arrival = e;
            join(m, w, e, null);
            v.enter(m, w.home);
            w.home.clan = clan;
            v.gather(e, v.neighboursOf(w.home, 5));
        });
    }

    /** In a house without sons a daughter could swear to stay, take a man's seat at the table, and never marry. */
    private void swornDaughter() {
        if (v.year() > 1912 || sworn >= 2) return;
        for (Household h : v.livedIn()) {
            Person father = null;
            for (Person p : h.members) if (p.man() && p.exactAge(v.today) > 48) father = p;
            Person girl = null;
            boolean son = false;
            for (Person p : h.members) {
                double a = p.exactAge(v.today);
                if (p.man() && a < 45) son = true;
                if (!p.man() && a > 14 && a < 23 && !p.married() && flame(p) == null) girl = p;
            }
            if (girl == null || son || !r.chance(0.045 + 0.03 * Math.max(0, girl.trait(Gene.BRAVE)))) continue;
            Event why = null;
            for (int i = v.events.size() - 1; i >= 0 && why == null; i--) {
                Event e = v.events.get(i);
                if (e.kind == Kind.DEATH && e.house == h.house && e.who.get(0).man()) why = e;
                if (v.today - e.day > 9000) break;
            }
            if (why == null) why = father != null ? girl.birth : null;
            sworn++;
            Person who = girl, dad = father;
            Event cause = why;
            v.in(r.between(5, 90), () -> {
                if (!who.here() || who.married()) return;
                Event e = v.log(Kind.SWORN, dad == null ? List.of(who) : List.of(who, dad), cause);
                who.marks.add(Person.Mark.SWORN);
                e.house(who.home.house);
            });
            return;
        }
    }

    // ---- houses divide -----------------------------------------------------

    void spring() {
        for (Household h : new ArrayList<>(v.livedIn())) {
            List<Person> married = new ArrayList<>();
            for (Person p : h.members) if (p.here() && p.man() && p.married() && p.union.other(p).here()) married.add(p);
            if (married.size() < 2) continue;
            married.sort((a, b) -> Integer.compare(a.born, b.born));
            Person head = h.head(v.today);
            // The eldest line keeps the house; a younger brother, or a son under a living father, moves out.
            Person goes = married.get(1 + r.below(married.size() - 1));
            if (goes == head) continue;
            boolean fatherAlive = goes.father != null && goes.father.here() && goes.father.home == h;
            double p = 0.05 + 0.028 * Math.max(0, h.size() - 7) + (fatherAlive ? 0 : 0.12);
            Tie t = head == null ? null : v.tieIfAny(head, goes);
            boolean quarrelled = t != null && t.warmth < -10;
            if (quarrelled) p += 0.25;
            if (v.year() > 1960) p *= 0.4;
            p *= v.livedIn().size() > 15 ? 0.35 : 0.8;
            if (!r.chance(p)) continue;
            v.in(r.between(3, 120), () -> divide(h, goes, quarrelled, fatherAlive, t));
        }
        foundling();
    }

    private void divide(Household h, Person goes, boolean quarrelled, boolean fatherAlive, Tie t) {
        Person head = h.head(v.today);
        if (!goes.here() || goes.home != h || !goes.married() || goes == head) return;
        {
            Event why;
            String what;
            if (quarrelled && t.turned != null) {
                why = t.turned;
                what = "quarrel";
            } else if (!fatherAlive && goes.father != null && goes.father.death != null && v.today - goes.father.died < 12 * 365) {
                why = goes.father.death;
                what = "inheritance";
            } else {
                Person youngest = null;
                for (Person q : h.members) if (youngest == null || q.born > youngest.born) youngest = q;
                why = youngest.birth != null ? youngest.birth : h.origin;
                what = "room";
            }
            Event split = v.log(Kind.SPLIT, List.of(goes, head == null ? goes : head), why);
            split.what(what).amount(h.size()).house(h.house);
            List<Person> leaving = new ArrayList<>();
            leaving.add(goes);
            Person wife = goes.union.other(goes);
            if (wife.here()) leaving.add(wife);
            for (Person c : goes.children) if (c.home == h && !c.married() && c.here()) leaving.add(c);
            for (Person c : wife.children) if (c.home == h && !c.married() && c.here() && !leaving.contains(c)) leaving.add(c);
            House empty = v.hearths.familyHouse(goes);
            if (empty != null) {
                Household n = v.household(goes.surname);
                v.hearths.reopen(n, empty, h, leaving, split);
                n.origin = split;
                return;
            }
            House house = v.hearths.build(goes, h, List.of(split), what.equals("quarrel"));
            Household n = v.household(goes.surname);
            n.origin = split;
            v.hearths.occupy(n, house, h, leaving);
        }
    }

    // ---- those left over ---------------------------------------------------

    void afterDeath(Person p, Event e, Household h, boolean wasHead) {
        boolean grown = false;
        List<Person> children = new ArrayList<>();
        for (Person q : h.members) {
            if (q.exactAge(v.today) >= 16 && (q.here() || q.away != null && !q.missing)) grown = true;
            else if (q.here()) children.add(q);
        }
        if (grown || children.isEmpty()) return;
        // Children alone. Someone has to come and get them the same day.
        for (Person c : children) {
            Person taker = null;
            double best = 0;
            for (Person q : v.here()) {
                double a = q.exactAge(v.today);
                if (a < 19 || a > 66 || q.home == h) continue;
                double s = 60 * v.kinship(q, c) + 0.3 * v.warmth(q, p) + 12 * q.trait(Gene.WARM) - 2.2 * q.home.size() + (c.godparent == q ? 45 : 0) + 20;
                if (q.home.hungry != null) s -= 15;
                if (s > best) {
                    best = s;
                    taker = q;
                }
            }
            if (taker != null) {
                Event a = v.log(Kind.ADOPTED, List.of(c, taker), e);
                a.house(taker.home.house).what(v.kinship(taker, c) > 0.1 ? "kin" : c.godparent == taker ? "godparent" : "neighbour");
                a.weight(v.kinship(taker, c) > 0.1 ? 4 : 6);
                v.enter(c, taker.home);
                Tie t = v.tie(taker, c);
                t.warmth = 60;
                t.turned = a;
            } else {
                v.leave(c, r.pick(Names.NEIGHBOUR_NAMES), true, Kind.LEFT, e).what("orphan");
            }
        }
    }

    private void foundling() {
        int y = v.year();
        if (y < 1738 || y > 1932 || foundlings >= 2 || !(v.has("mill") || v.has("church"))) return;
        if (!r.chance(0.0075)) return;
        foundlings++;
        v.in(r.between(5, 330), () -> {
            List<Person> women = new ArrayList<>();
            for (Person p : v.here()) if (!p.man() && p.exactAge(v.today) > 20 && p.exactAge(v.today) < 60) women.add(p);
            if (women.isEmpty()) return;
            Person finder = r.weighted(women, p -> Math.exp(p.trait(Gene.WARM)));
            boolean mill = v.has("mill") && r.chance(0.6);
            Person.Sex sex = r.chance(0.5) ? Person.Sex.M : Person.Sex.F;
            Person c = v.add(sex == Person.Sex.M ? r.pick("Nahod", "Stojan", "Bogdan") : r.pick("Stojna", "Bogdana", "Nahoda"), sex, "Nahod",
                    v.today - r.between(2, 40), Genome.stranger(r));
            c.marks.add(Person.Mark.FOUNDLING);
            c.origin = "nobody knows where";
            Event e = v.log(Kind.FOUNDLING, List.of(c, finder), v.since(mill ? "mill" : "church"));
            e.where(mill ? "mill" : "church");
            c.arrival = e;
            v.enter(c, finder.home);
            v.tie(finder, c).warmth = 70;
            Event a = v.log(Kind.ADOPTED, List.of(c, finder), e);
            a.house(finder.home.house).what("foundling");
            v.keepsakes.onBirth(c);
        });
    }

    /** Widows married out sometimes come back up the path with children and a bundle. */
    private void returnToWork() {
        if (!r.chance(v.year() < 1930 ? 0.055 : 0.01)) return;
        List<Person> pool = new ArrayList<>();
        for (Person p : v.people) {
            if (p.goneForGood && !p.dead() && !p.man() && p.departure != null && p.departure.kind == Kind.MARRIED_OUT
                    && v.today - p.departure.day > 3 * 365 && p.exactAge(v.today) < 58 && home(p) != null) pool.add(p);
        }
        if (pool.isEmpty()) return;
        Person w = r.pick(pool);
        v.in(r.between(20, 200), () -> {
            Household h = home(w);
            if (h == null || w.dead()) return;
            Event e = v.log(Kind.WIDOW_BACK, List.of(w), w.departure).where(w.away).house(h.house);
            v.comeHome(w, h);
            w.surname = w.clan;
            int n = r.below(3);
            for (int i = 0; i < n; i++) {
                double a = r.range(1, Math.min(14, w.exactAge(v.today) - 18));
                if (a < 1) break;
                Person.Sex sex = r.chance(0.5) ? Person.Sex.M : Person.Sex.F;
                int born = v.today - (int) (a * 365);
                Person c = v.add(r.pick(Names.pool(sex, Cal.year(born), r)), sex, r.pick(Names.NEIGHBOURS.getOrDefault(e.where, Names.TOWN_CLANS)), born,
                        Genome.child(w.genome, Genome.stranger(r), r));
                c.mother = w;
                c.traceKin();
                w.children.add(c);
                c.origin = e.where;
                c.arrival = e;
                v.enter(c, h);
            }
        });
    }

    /** A lived-in house where someone's parent or sibling is. */
    Household home(Person p) {
        for (Person q : v.here()) if (v.kinship(p, q) >= 0.9) return q.home;
        return null;
    }
}
