package zanoc;

import java.util.ArrayList;
import java.util.List;

/** The world beyond the ridge: it takes people, sends letters, and now and then climbs up to have a look. */
final class Outside {
    /** Wars are given only dates and weights. The village never called them anything but "the war". */
    private record War(int from, int to, double call, double death, double lost, int cap) {
    }

    private static final List<War> WARS = List.of(
            new War(Cal.of(1796, 7, 2), Cal.of(1796, 10, 9), 0.34, 0.14, 0.10, 7),
            new War(Cal.of(1852, 12, 1), Cal.of(1853, 3, 10), 0.32, 0.10, 0.06, 8),
            new War(Cal.of(1862, 4, 14), Cal.of(1862, 9, 20), 0.32, 0.13, 0.06, 8),
            new War(Cal.of(1876, 6, 30), Cal.of(1878, 3, 12), 0.46, 0.17, 0.06, 12),
            new War(Cal.of(1912, 10, 8), Cal.of(1913, 8, 20), 0.46, 0.12, 0.04, 12),
            new War(Cal.of(1914, 8, 6), Cal.of(1918, 11, 20), 0.52, 0.17, 0.07, 13),
            new War(Cal.of(1941, 4, 6), Cal.of(1945, 5, 20), 0.44, 0.20, 0.07, 12),
            new War(Cal.of(1991, 10, 1), Cal.of(1992, 5, 25), 0.30, 0.03, 0.02, 2));

    private final Village v;
    private final Rng r;

    Outside(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "outside");
    }

    void begin() {
        for (War w : WARS) v.at(w.from, () -> call(w));
        for (int y = 1741; y < 1912; y += 3) {
            if (r.chance(0.42)) v.at(Cal.of(y, 5, 20) + r.below(140), this::peddler);
        }
        v.at(Cal.of(1838 + r.below(24), 8, 3), this::surveyor);
        v.at(Cal.of(1908, 7, 1), this::photograph);
        v.at(Cal.of(1936, 8, 9) + r.below(20), this::collector);
        v.at(Cal.of(1951 + r.below(5), 12, 5), () -> gadget("radio", Kind.RADIO));
        v.at(Cal.of(1967, 11, 26), this::electricity);
        v.at(Cal.of(1970 + r.below(3), 2, 8), () -> gadget("television", Kind.TELEVISION));
        v.at(Cal.of(1974, 10, 5) + r.below(20), this::road);
        v.at(Cal.of(1988 + r.below(3), 5, 12), () -> gadget("telephone", Kind.TELEPHONE));
        v.at(Cal.of(2003, 8, 17) + r.below(60), this::signal);
        v.at(Cal.of(2019, 9, 3) + r.below(300), this::homecoming);
    }

    void daily() {
        // Nothing outside runs on a daily clock; everything is planned ahead.
    }

    // ---- war ---------------------------------------------------------------

    private void call(War w) {
        List<Person> men = new ArrayList<>();
        for (Person p : v.here()) {
            double a = p.exactAge(v.today);
            if ((p.man() || p.is(Person.Mark.SWORN)) && a >= 18 && a < 45 && !p.is(Person.Mark.DEAF) && !p.is(Person.Mark.BLIND) && !p.craft.equals("priest")) men.add(p);
        }
        Event war = v.log(Kind.WAR, List.of()).amount(men.size());
        v.set("war", war);
        r.shuffle(men);
        int n = Math.min(w.cap, (int) Math.round(men.size() * w.call));
        for (int i = 0; i < n; i++) {
            Person p = men.get(i);
            int go = v.today + r.between(1, Math.max(4, (w.to - w.from) / 3));
            v.at(go, () -> {
                if (!p.here()) return;
                Household h = p.home;
                Event left = v.leave(p, "the war", false, Kind.CALLED_UP, war);
                // Whatever was in his care is in somebody else's from that evening.
                v.keepsakes.onLeaving(p, left, h);
                fate(w, p, left);
            });
        }
    }

    private void fate(War w, Person p, Event left) {
        double u = r.unit();
        int end = Math.max(w.to, v.today + 30);
        if (u < w.death) {
            v.at(r.between(v.today + 10, end), () -> v.die(p, "the war", left));
        } else if (u < w.death + w.lost) {
            v.at(end + r.between(20, 160), () -> missing(p, left));
        } else {
            v.at(end + r.between(3, 70) - (r.chance(0.3) ? r.below(Math.max(1, (end - v.today) / 2)) : 0), () -> back(p, left));
        }
    }

    private void missing(Person p, Event left) {
        Person waits = null;
        for (Person q : v.here()) {
            if (q.home != p.home && q != p.mother) continue;
            int rank = q == p.mother ? 5 : p.union != null && q == p.union.other(p) ? 4 : q.mother == p.mother && p.mother != null ? 3 : q.mother == p || q.father == p ? 2 : 1;
            int best = waits == null ? 0 : waits == p.mother ? 5 : p.union != null && waits == p.union.other(p) ? 4 : waits.mother == p.mother && p.mother != null ? 3 : waits.mother == p || waits.father == p ? 2 : 1;
            if (rank > best && q.exactAge(v.today) > 7) waits = q;
        }
        p.missing = true;
        Event e = v.log(Kind.MISSING, waits == null ? List.of(p) : List.of(p, waits), left);
        if (waits != null) v.keepsakes.waitFor(p, waits, e);
        Household h = p.home;
        if (h != null) v.hearths.checkEmpty(h, e);
        // Seven years, and then the priest would let her marry again.
        v.in(7 * 365, () -> {
            if (p.missing && p.union != null) {
                Person s = p.union.other(p);
                p.union.to = v.today;
                s.union = null;
                p.union = null;
            }
        });
        if (r.chance(0.07)) {
            v.in(r.between(3 * 365, 13 * 365), () -> {
                if (!p.missing || p.home == null) return;
                Event home = v.log(Kind.CAME_HOME, List.of(p), e).what("late").weight(9);
                v.comeHome(p, livable(p, home));
            });
        }
    }

    private Household livable(Person p, Event why) {
        Household h = p.home;
        if (h != null && h.house.state == House.State.LIVED) return h;
        Household kin = v.families.home(p);
        if (kin != null) return kin;
        if (h != null && h.house.household == h) {
            h.house.become(House.State.LIVED, v.today);
            h.house.emptySince = Person.NEVER;
            v.log(Kind.HOUSE_REOPENED, List.of(p), why).house(h.house);
            return h;
        }
        return v.commons.roomiest();
    }

    private void back(Person p, Event left) {
        if (p.dead() || p.goneForGood) return;
        Event e = v.log(Kind.CAME_HOME, List.of(p), left);
        String how = "";
        double u = r.unit();
        if (u < 0.12) {
            how = "limp";
            p.marks.add(Person.Mark.LIMP);
        } else if (u < 0.18) {
            how = "eye";
            p.marks.add(Person.Mark.ONE_EYED);
        } else if (u < 0.30) {
            how = "silent";
            p.marks.add(Person.Mark.SILENT);
        }
        e.what(how);
        Household h = livable(p, e);
        if (h == null) return;
        v.comeHome(p, h);
        if (r.chance(0.09) && !v.has("clock")) {
            Thing c = v.addThing("clock", "the clock");
            v.set("clock", v.log(Kind.CLOCK, List.of(p), e).thing(c).what("war"));
            c.give(p, v.today);
        }
    }

    // ---- going -------------------------------------------------------------

    private static double pull(int y, Person p, double age) {
        boolean m = p.man();
        double young = age < 32 ? 1 : age < 40 ? 0.5 : 0.18;
        double rate;
        if (y < 1800) rate = m ? 0.002 : 0;
        else if (y < 1850) rate = m ? 0.004 : 0.0004;
        else if (y < 1885) rate = m ? 0.008 : 0.001;
        else if (y < 1914) rate = m ? 0.033 : 0.004;
        else if (y < 1919) rate = 0.001;
        else if (y < 1941) rate = m ? 0.018 : 0.010;
        else if (y < 1945) rate = 0.001;
        else if (y < 1948) rate = 0.050;
        else if (y < 1966) rate = m ? 0.050 : 0.055;
        else if (y < 1976) rate = m ? 0.070 : 0.085;
        else if (y < 1992) rate = m ? 0.060 : 0.095;
        else rate = m ? 0.050 : 0.080;
        return rate * young;
    }

    void spring() {
        int y = v.year();
        double crowd = v.crowding();
        for (Person p : new ArrayList<>(v.here())) {
            double a = p.exactAge(v.today);
            if (a < 16 || !p.here()) continue;
            if (a > 58) {
                elder(p, a, y);
                continue;
            }
            double rate = pull(y, p, a) * Math.exp(0.55 * p.trait(Gene.RESTLESS) - 0.25 * p.trait(Gene.STUBBORN));
            Event hunger = p.home.hungry;
            if (hunger != null) rate *= y < 1885 ? 3 : 2;
            if (y < 1945) rate *= Math.max(0.3, Math.min(4, 1 + 4 * (crowd - 1)));
            if (p.married() && y < 1950) rate *= 0.3;
            if (p.is(Person.Mark.SWORN) || p.craft.equals("priest") || p.craft.equals("teacher")) rate *= 0.05;
            Thing lamp = v.thing("lamp");
            if (lamp != null && lamp.keeper == p) rate *= 0.12;
            if (!r.chance(rate)) continue;
            v.in(r.between(1, 240), () -> {
                if (p.here()) go(p, v.year(), hunger);
            });
        }
        familiesMove(y);
    }

    /** After the war whole houses went at once, stove and all. */
    private void familiesMove(int y) {
        if (y < 1945 || y > 2004) return;
        double p = y < 1948 ? 0.10 : y < 1966 ? 0.018 : y < 1990 ? 0.030 : 0.015;
        for (Household h : new ArrayList<>(v.livedIn())) {
            Person head = h.head(v.today);
            if (head == null || head.exactAge(v.today) > 60 || h.house.name.equals("school")) continue;
            if (!r.chance(p * Math.exp(-0.3 * head.trait(Gene.STUBBORN)))) continue;
            String where = Names.far(y, head.sex, r);
            v.in(r.between(1, 200), () -> {
                if (!head.here()) return;
                Event why = reason(head, y);
                for (Person q : new ArrayList<>(h.members)) {
                    if (!q.here()) continue;
                    // The old ones were asked, and said they would come in the autumn.
                    if (q.exactAge(v.today) > 60 && r.chance(0.72)) continue;
                    v.leave(q, where, true, Kind.LEFT, why).what("household");
                }
            });
        }
    }

    private void elder(Person p, double a, int y) {
        if (y < 1968) return;
        boolean alone = p.home.members.size() == 1;
        double rate = 0.012 * (alone ? 1.8 : 0.7) * (a > 76 ? 1.7 : 1) * Math.exp(-0.75 * p.trait(Gene.STUBBORN));
        Thing lamp = v.thing("lamp");
        if (lamp != null && lamp.keeper == p) rate *= 0.06;
        if (!r.chance(rate)) return;
        boolean child = false;
        for (Person c : p.children) if (!c.dead() && c.goneForGood) child = true;
        if (child) v.in(r.between(1, 220), () -> {
            if (p.here()) v.leave(p, "a child's flat in town", true, Kind.LEFT, v.since("road")).what("taken");
        });
    }

    private Event reason(Person p, int y) {
        for (int i = p.memory.size() - 1; i >= 0; i--) {
            Event e = p.memory.get(i);
            if (v.today - e.day > 1100) break;
            if (e.kind == Kind.REFUSED || e.kind == Kind.LETTER) return e;
        }
        Event letter = null;
        for (int i = v.events.size() - 1; i >= 0; i--) {
            Event e = v.events.get(i);
            if (v.today - e.day > 1500) break;
            if (e.kind == Kind.LETTER && (e.who(1) != null && (e.who(1).home == p.home || r.chance(0.3)))) {
                letter = e;
                break;
            }
        }
        if (letter != null) return letter;
        if (p.home != null && p.home.hungry != null) return p.home.hungry;
        if (y >= 1974 && v.has("road")) return v.since("road");
        if (y >= 1948 && v.has("school") && p.is(Person.Mark.LITERATE)) return v.since("school");
        if (v.has("fire") && v.today - v.since("fire").day < 1000) return v.since("fire");
        return p.birth != null ? p.birth : p.arrival;
    }

    private void go(Person p, int y, Event hunger) {
        Event why = hunger != null && r.chance(0.6) ? hunger : reason(p, y);
        String where = why != null && why.kind == Kind.LETTER && r.chance(0.8) ? why.where : Names.far(y, p.sex, r);
        boolean wife = p.married() && y < 1950;
        Event left = v.leave(p, where, true, Kind.LEFT, why);
        if (p.married() && y >= 1950) {
            Person s = p.union.other(p);
            if (s.here()) v.leave(s, where, true, Kind.LEFT, left).what("spouse");
            for (Person c : p.children) if (c.here() && c.exactAge(v.today) < 17) v.leave(c, where, true, Kind.LEFT, left).what("child");
        }
        write(p, left, where);
        double comesBack = y < 1885 ? 0.30 : y < 1915 ? 0.34 : y < 1941 ? 0.25 : y < 1992 ? 0.05 : 0.04;
        if (wife) comesBack += 0.25;
        if (r.chance(comesBack)) {
            int after = y < 1945 ? r.between(3 * 365, 16 * 365) : Math.max(900, (int) ((63 - p.exactAge(v.today)) * 365) + r.below(1500));
            v.in(after, () -> comeBack(p, left));
        } else if (wife) {
            // Some wives waited for good.
            v.in(12 * 365, () -> {
                if (p.goneForGood && p.union != null) {
                    Person s = p.union.other(p);
                    p.union.to = v.today;
                    s.union = null;
                    p.union = null;
                }
            });
        }
    }

    private void comeBack(Person p, Event left) {
        if (p.dead() || !p.goneForGood || v.here().isEmpty()) return;
        Household h = v.families.home(p);
        Event e = v.log(Kind.RETURNED, List.of(p), left).where(p.away);
        if (h == null) {
            House old = v.hearths.familyHouse(p);
            if (old == null) old = anyEmpty();
            if (old == null) {
                v.events.remove(v.events.size() - 1);
                p.memory.remove(e);
                return;
            }
            Household n = v.household(p.surname);
            n.origin = e;
            p.away = null;
            p.goneForGood = false;
            v.hearths.reopen(n, old, null, List.of(p), e);
        } else {
            v.comeHome(p, h);
        }
        boolean rich = r.chance(0.5);
        e.what(rich ? "money" : r.pick("cough", "nothing", "gold tooth", "hat"));
        if (rich) {
            v.set("money", e);
            if (p.home != null) {
                p.home.wealthy = true;
                p.home.stores += 0.5;
            }
        }
    }

    House anyEmpty() {
        for (House h : v.houses) if (h.state == House.State.EMPTY && !h.name.equals("school")) return h;
        return null;
    }

    private void write(Person p, Event left, String where) {
        int y = v.year();
        int n = y < 1850 ? (r.chance(0.3) ? 1 : 0) : r.below(4);
        int day = v.today;
        for (int i = 0; i < n; i++) {
            day += r.between(200, 1700);
            v.at(day, () -> {
                if (p.dead() || !p.goneForGood) return;
                Person to = null;
                for (Person q : v.here()) {
                    if (q.exactAge(v.today) < 10) continue;
                    if (q == p.mother || q == p.father) {
                        to = q;
                        break;
                    }
                    if (v.kinship(p, q) >= 0.9 && to == null) to = q;
                    if (p.union != null && q == p.union.other(p)) to = q;
                }
                if (to == null) return;
                boolean money = v.year() > 1886 && v.year() < 1932 && r.chance(0.42);
                Event e = v.log(money ? Kind.MONEY : Kind.LETTER, List.of(p, to), left).where(where);
                if (money) {
                    v.set("money", e);
                    to.home.stores += 0.4;
                    to.home.wealthy = true;
                }
            });
        }
    }

    // ---- those who climbed up here ----------------------------------------

    private void peddler() {
        if (v.here().size() < 6) return;
        Person p = r.pick(v.here());
        if (p.exactAge(v.today) < 9) return;
        boolean clock = !v.has("clock") && v.year() > 1785 && r.chance(0.16);
        Event e = v.log(Kind.PEDDLER, List.of(p), clock ? v.since("money") : null);
        e.what(clock ? "clock" : r.pick("needles", "a mirror", "news", "salt", "a song about a drowned king", "ribbon", "spectacles", "pepper"));
        if (clock) {
            Household h = v.commons.roomiest();
            Person owner = h == null ? p : h.head(v.today);
            Thing c = v.addThing("clock", "the clock");
            v.set("clock", v.log(Kind.CLOCK, List.of(owner), e).thing(c).what("peddler"));
            c.give(owner, v.today);
        }
    }

    private void surveyor() {
        if (v.here().size() < 10) return;
        Person p = v.commons.roomiest() == null ? null : v.commons.roomiest().head(v.today);
        v.set("surveyor", v.log(Kind.SURVEYOR, p == null ? List.of() : List.of(p), v.since("stopped")));
    }

    private void photograph() {
        List<Person> all = new ArrayList<>(v.here());
        if (all.size() < 6) return;
        Event e = v.log(Kind.PHOTOGRAPH, all, v.since("wonder") != null && v.today - v.since("wonder").day < 20 ? v.since("wonder") : null);
        v.set("photograph", e);
        v.gather(e, all);
        Thing t = v.addThing("photograph", "the photograph");
        e.thing(t);
        Household h = v.commons.roomiest();
        if (h != null && h.head(v.today) != null) t.give(h.head(v.today), v.today);
    }

    private void collector() {
        if (v.here().size() < 8) return;
        Person singer = null;
        double best = -9;
        for (Person p : v.here()) {
            if (p.song == null || p.exactAge(v.today) < 16) continue;
            double s = p.trait(Gene.VOICE) + p.song.verses.size() * 0.35 + (p.man() ? -0.8 : 0) + p.exactAge(v.today) / 55;
            if (s > best) {
                best = s;
                singer = p;
            }
        }
        if (singer == null) return;
        Thing lamp = v.thing("lamp");
        Event led = lamp == null || lamp.lost ? null : lamp.last();
        Event e = v.log(Kind.COLLECTOR, List.of(singer), led, singer.song == null ? null : v.lullaby.eventOf(singer.song));
        for (Event first : v.events) if (first.kind == Kind.SONG_SUNG) {
            if (!e.because.contains(first)) e.because.add(first);
            break;
        }
        v.set("collector", e);
        Thing disc = v.addThing("disc", "the recording");
        e.thing(disc);
        v.lullaby.recorded(singer);
    }

    private void gadget(String key, Kind kind) {
        if (v.here().size() < 2) return;
        Household h = null;
        for (Household q : v.livedIn()) if (q.head(v.today) != null && (h == null || q.wealthy && !h.wealthy || r.chance(0.25))) h = q;
        if (h == null) return;
        v.set(key, v.log(kind, List.of(h.head(v.today)), key.equals("television") ? v.since("electricity") : null).house(h.house));
    }

    private void electricity() {
        if (v.here().isEmpty()) return;
        v.set("electricity", v.log(Kind.ELECTRICITY, v.here()));
    }

    private void road() {
        if (v.here().isEmpty()) return;
        Person asked = null;
        for (Person p : v.here()) if (asked == null || p.exactAge(v.today) > asked.exactAge(v.today)) asked = p;
        v.set("road", v.log(Kind.ROAD, asked == null ? List.of() : List.of(asked), v.since("electricity")));
    }

    /** One spot in the whole valley where a mobile telephone finds a mast, and it is on somebody. */
    private void signal() {
        if (v.here().isEmpty()) return;
        List<Person> dead = new ArrayList<>();
        for (Person p : v.people) if (p.dead() && p.death != null && p.death.kind == Kind.DEATH && !p.cause.equals("the war") && p.death.amount > 20) dead.add(p);
        Person under = r.weighted(dead, p -> (p.is(Person.Mark.SILENT) ? 40 : p.is(Person.Mark.DEAF) ? 30 : 1) * Math.exp(0.6 * p.trait(Gene.GLOOMY) + 0.6 * p.trait(Gene.STUBBORN)));
        Person found = r.pick(v.here());
        if (under == null) return;
        v.set("signal", v.log(Kind.SIGNAL, List.of(under, found), under.death));
    }

    // ---- the way back ------------------------------------------------------

    /** Somebody, somewhere, hears an old recording of a woman singing to a cow. */
    private void homecoming() {
        if (v.here().isEmpty() || !v.has("collector")) return;
        List<Person> roots = new ArrayList<>();
        for (Person p : v.people) {
            if (p.origin != null || !p.goneForGood && !p.dead() || p.departure == null || p.departure.kind != Kind.LEFT) continue;
            int left = Cal.year(p.departure.day);
            int age = Cal.years(p.born, v.today);
            if (left < 1948 || left > 2004 || age < 47 || age > 92) continue;
            roots.add(p);
        }
        Person root = r.weighted(roots, p -> 1 + (p.song != null ? 2 : 0) + (p.genome.forelock() ? 1.5 : 0));
        if (root == null || !r.chance(0.92)) return;
        int rootAge = Cal.years(root.born, v.today);
        int gap = rootAge > 66 ? r.between(48, 58) : r.between(23, 31);
        int born = root.born + gap * 365 + r.below(365);
        int age = Cal.years(born, v.today);
        if (age < 22 || age > 37) {
            born = v.today - r.between(25, 33) * 365;
        }
        Person.Sex sex = r.chance(0.68) ? Person.Sex.F : Person.Sex.M;
        boolean grandchild = gap > 40;
        String clan = root.man() ? root.clan : r.pick(Names.TOWN_CLANS);
        Genome g = Genome.child(root.genome, Genome.stranger(r), r);
        if (grandchild) g = Genome.child(g, Genome.stranger(r), r);
        List<String> pool = sex == Person.Sex.F ? Names.LATE_WOMEN : Names.LATE_MEN;
        Person p = v.add(r.pick(pool), sex, clan, born, g);
        p.origin = root.departure.where;
        // Until they turn up, they are somebody else's neighbour.
        p.away = p.origin;
        p.goneForGood = true;
        p.craft = r.pick("programmer", "translator", "sound engineer", "geologist", "nurse", "bookbinder");
        p.marks.add(Person.Mark.LITERATE);
        if (!grandchild) {
            if (root.man()) p.father = root;
            else p.mother = root;
            root.children.add(p);
            p.traceKin();
        } else {
            p.nick = root.man() ? "grandfather:" + root.id : "grandmother:" + root.id;
        }
        Event heard = v.log(Kind.RECORDING_HEARD, List.of(p, root), v.since("collector"), root.departure).where(p.origin);
        v.set("heard", heard);
        v.at(Math.max(Cal.of(2021, 4, 10), v.today + 300) + r.below(420), () -> arrive(p, root, heard));
    }

    private void arrive(Person p, Person root, Event heard) {
        if (v.here().isEmpty()) return;
        String[][] women = {{"Marta", "Kraków"}, {"Nora", "Dublin"}, {"Inês", "Porto"}, {"Katja", "Ljubljana"}, {"Milica", "the capital"}, {"Elif", "Istanbul"}};
        String[][] men = {{"Jonas", "Malmö"}, {"Tomás", "Porto"}, {"Matej", "Ljubljana"}, {"Nikola", "the capital"}, {"Pieter", "Ghent"}, {"Ivan", "the coast"}};
        String[] who = p.man() ? r.pick(women) : r.pick(men);
        Person s = v.add(who[0], p.man() ? Person.Sex.F : Person.Sex.M, "of " + who[1], p.born + r.between(-1400, 1400), Genome.stranger(r));
        s.origin = who[1];
        s.craft = r.pick("carpenter", "translator", "illustrator", "programmer", "beekeeper", "physiotherapist");
        s.marks.add(Person.Mark.LITERATE);
        // Their own people's house first, whatever is left of it.
        House house = null;
        int bestScore = -1;
        for (House h : v.houses) {
            if (h.name.equals("school") || h.state == House.State.LIVED || h.household == null || h.state == House.State.BURIED) continue;
            boolean family = false;
            for (int[] m : root.moves) if (m[1] == h.id) family = true;
            int score = (family ? 100 : 0) + (h.household.clan.equals(root.clan) ? 30 : 0) + (h.state == House.State.EMPTY ? 20 : h.state == House.State.ROOFLESS ? 10 : 0);
            if (score > bestScore) {
                bestScore = score;
                house = h;
            }
        }
        if (house == null) return;
        Event back = v.log(Kind.RETURNED, List.of(p, s), heard).where(p.origin).what("grandchild").weight(9).house(house);
        p.arrival = back;
        s.arrival = back;
        p.away = null;
        p.goneForGood = false;
        v.set("return", back);
        Household n = v.household(p.clan);
        n.origin = back;
        v.hearths.reopen(n, house, null, List.of(p, s), back);
        Union u = new Union(p.man() ? p : s, p.man() ? s : p, v.today - 400, back, null);
        p.unions.add(u);
        s.unions.add(u);
        p.union = u;
        s.union = u;
        v.at(Cal.of(2022, 3, 3) + r.below(200), () -> {
            if (p.here()) v.set("cable", v.log(Kind.CABLE, List.of(p), back));
        });
        v.lullaby.twoVersionsMeet(p.man() ? s : p, heard);
        Person mother = p.man() ? s : p, father = p.man() ? p : s;
        mother.lastChildDay = Cal.LAST;
        if (r.chance(0.8)) {
            int due = Cal.of(2026, 9, 25) + r.below(78);
            v.at(due, () -> {
                if (!mother.here() || !father.here()) return;
                mother.expectingBy = father;
                Person c = v.families.deliver(mother, null, back);
                c.birth.weight(10);
                v.set("lastborn", c.birth);
            });
        }
    }
}
