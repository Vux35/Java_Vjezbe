package zanoc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** How long people last, what goes round, and what goes wrong on ordinary days. */
final class Health {
    private final class Case {
        final Person who;
        final int from;
        final Event caught;
        boolean doomed;

        Case(Person who, Event caught) {
            this.who = who;
            this.from = v.today;
            this.caught = caught;
        }
    }

    private final class Outbreak {
        final Sickness what;
        final Event start;
        final Map<Person, Case> cases = new LinkedHashMap<>();
        /** Exposed like everyone else and never ill. There are always some, and nobody has ever found out why. */
        final Set<Person> spared = new HashSet<>();
        int struck, dead;

        Outbreak(Sickness what, Event start) {
            this.what = what;
            this.start = start;
        }
    }

    // {first year, last year, chance, sickness ordinal}
    private static final Object[][] CALENDAR = {
            {1732, 1.0 * 0.6, Sickness.SMALLPOX}, {1738, 0.35, Sickness.TYPHUS}, {1743, 0.5, Sickness.MEASLES}, {1757, 0.65, Sickness.SMALLPOX},
            {1769, 0.5, Sickness.MEASLES}, {1783, 0.75, Sickness.SMALLPOX}, {1795, 0.5, Sickness.MEASLES}, {1806, 0.7, Sickness.SMALLPOX},
            {1813, 0.4, Sickness.TYPHUS}, {1817, 0.6, Sickness.DYSENTERY}, {1824, 0.5, Sickness.MEASLES}, {1831, 0.7, Sickness.SMALLPOX},
            {1837, 0.4, Sickness.CHOLERA}, {1848, 0.5, Sickness.MEASLES}, {1855, 0.4, Sickness.CHOLERA}, {1858, 0.6, Sickness.SMALLPOX},
            {1862, 0.45, Sickness.DIPHTHERIA}, {1867, 0.4, Sickness.CHOLERA}, {1873, 0.55, Sickness.SMALLPOX}, {1878, 0.6, Sickness.TYPHUS},
            {1881, 0.5, Sickness.DIPHTHERIA}, {1887, 0.45, Sickness.MEASLES}, {1894, 0.5, Sickness.DIPHTHERIA}, {1903, 0.5, Sickness.MEASLES},
            {1913, 0.35, Sickness.CHOLERA}, {1915, 0.65, Sickness.TYPHUS}, {1918, 0.97, Sickness.SPANISH_FLU}, {1927, 0.5, Sickness.MEASLES},
            {1935, 0.3, Sickness.DIPHTHERIA}, {1957, 0.8, Sickness.FLU}, {1968, 0.6, Sickness.FLU}, {2020, 0.75, Sickness.COVID}};

    private final Village v;
    private final Rng r;
    private final List<Outbreak> outbreaks = new ArrayList<>();

    Health(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "health");
        for (Object[] c : CALENDAR) {
            if (!r.chance((double) c[1])) continue;
            Sickness s = (Sickness) c[2];
            int day = s == Sickness.SPANISH_FLU ? Cal.of(1918, 10, 14) + r.below(30) : s == Sickness.COVID ? Cal.of(2020, 11, 3) + r.below(40)
                    : s == Sickness.CHOLERA || s == Sickness.DYSENTERY ? Cal.of((int) c[0], 7, 20) + r.below(50) : Cal.of((int) c[0], 1, 10) + r.below(330);
            v.at(day, () -> breakOut(s));
        }
    }

    // ---- ordinary mortality ------------------------------------------------

    void monthly() {
        for (Person p : v.here()) p.hazard = daily(p);
    }

    private static double fade(int year, int from, int to) {
        return Terrain.smooth(from, to, year);
    }

    private double daily(Person p) {
        int year = v.year();
        double age = p.exactAge(v.today);
        double modern = fade(year, 1880, 1972);
        double yearly;
        if (age < 1.0 / 12) yearly = 0.95 * (1 - 0.975 * modern);
        else if (age < 1) yearly = 0.125 * (1 - 0.985 * modern);
        else if (age < 5) yearly = 0.024 * (1 - 0.985 * modern);
        else if (age < 15) yearly = 0.0042 * (1 - 0.95 * modern);
        else {
            double old = 0.00019 * Math.exp(0.0845 * age), now = 0.000035 * Math.exp(0.0965 * age);
            double background = 0.0042 * (1 - 0.88 * modern);
            yearly = old * (1 - modern) + now * modern + background;
        }
        double vigour = Math.exp(-0.20 * p.trait(Gene.VIGOUR));
        double winter = Cal.winter(v.today) ? (age > 60 || age < 2 ? 1.7 : 1.2) : 0.85;
        double hungry = p.home.hungry != null ? (age < 6 || age > 60 ? 2.6 : 1.5) : 1;
        double bereaved = p.unions.isEmpty() || p.union != null || v.today - p.unions.get(p.unions.size() - 1).to > 400 ? 1 : 1.35;
        return yearly * vigour * winter * hungry * bereaved * p.health / 365;
    }

    void daily() {
        // Nobody died that first summer. They remarked on it afterwards.
        if (v.today < Cal.of(1726, 10, 20)) return;
        spread();
        List<Person> dying = null;
        for (Person p : v.here()) {
            if (r.unit() < p.hazard) {
                if (dying == null) dying = new ArrayList<>();
                dying.add(p);
            }
        }
        if (dying != null) for (Person p : dying) if (p.here()) naturalDeath(p);
    }

    private void naturalDeath(Person p) {
        double age = p.exactAge(v.today);
        int year = v.year();
        Event hunger = p.home.hungry;
        if (hunger != null && r.chance(0.55)) {
            v.die(p, age < 8 ? "hunger" : "weakness, in a hungry spring", hunger);
            return;
        }
        Event winter = Cal.winter(v.today) ? v.since("winter") : null;
        if (winter != null && v.today - winter.day > 90) winter = null;
        if (age < 1) {
            v.die(p, r.pick("fever", "a cough", "nothing anyone could name", "weakness"), winter != null ? winter : null);
            return;
        }
        if (age < 15) {
            if (r.chance(0.34) && age > 2) accident(p);
            else v.die(p, year < 1950 ? r.pick("fever", "a cough", "a swelling of the throat", "the lungs") : "an illness the hospital had a name for", winter);
            return;
        }
        double accident = age < 45 ? 0.42 : age < 65 ? 0.2 : 0.07;
        if (r.chance(accident)) {
            accident(p);
            return;
        }
        if (!p.unions.isEmpty() && p.union == null) {
            Union u = p.unions.get(p.unions.size() - 1);
            Person o = u.other(p);
            if (o.dead() && v.today - o.died < 200 && age > 50) {
                v.die(p, "no illness. " + (o.man() ? "He" : "She") + " had gone first", o.death);
                return;
            }
        }
        if (age > 76) {
            v.die(p, r.pick("old age", "old age", "sleep"), p.birth != null ? p.birth : p.arrival);
            return;
        }
        String[] slow = year < 1930 ? new String[]{"the lungs", "fever", "a wasting illness", "the heart", "a stone in the side", "a chill"}
                : new String[]{"the heart", "a stroke", "cancer", "the lungs", "the liver"};
        v.die(p, r.pick(slow), winter);
    }

    /** Falls, water, trees, frost. Each has a place, and some places keep the name. */
    private void accident(Person p) {
        int m = Cal.month(v.today), year = v.year();
        double age = p.exactAge(v.today);
        List<Runnable> ways = new ArrayList<>();
        Event dry = v.since("drought");
        Event high = dry != null && v.today - dry.day < 200 ? dry : null;
        if (m >= 5 && m <= 10) {
            ways.add(() -> mishap(p, "a fall from the rocks, after a goat", "fall", high));
            ways.add(() -> mishap(p, age < 15 ? "a fall from a walnut tree" : "a fall while cutting hay on the steep ground", "hay", high));
            if (year < 1960) ways.add(() -> mishap(p, "a snakebite", "snake", null));
        }
        if (m >= 11 || m <= 3) {
            Event w = v.since("winter");
            Event hard = w != null && v.today - w.day < 80 ? w : null;
            ways.add(() -> mishap(p, "the cold, on the way back from the pass", "frost", hard));
            ways.add(() -> mishap(p, "a small slide of snow above the wood", "snow", hard));
        }
        if (m == 3 || m == 4 || m == 11) {
            Event b = v.since("bridgeLost");
            ways.add(() -> mishap(p, "drowning at the ford", "ford", b != null && v.today - b.day < 900 ? b : null));
        }
        if (p.man() && age > 14) {
            Event house = v.since("lastHouse");
            ways.add(() -> mishap(p, "a beech that fell the wrong way", "tree", house != null && v.today - house.day < 500 ? house : null));
        }
        if (year > 1974) ways.add(() -> mishap(p, "the road", "car", v.since("road")));
        if (age < 12) ways.add(() -> mishap(p, "the well", "well", null));
        r.pick(ways).run();
    }

    private void mishap(Person p, String cause, String kind, Event because) {
        Event e = v.die(p, cause, because);
        e.what(cause).where(kind);
        if (kind.equals("fall") || kind.equals("frost") || kind.equals("ford") || kind.equals("hay")) v.commons.nameAfter(p, kind, e);
    }

    // ---- what goes round ---------------------------------------------------

    private void breakOut(Sickness s) {
        List<Person> pool = new ArrayList<>();
        for (Person p : v.here()) if (p.exactAge(v.today) > 15 && !p.immune.contains(s)) pool.add(p);
        if (pool.isEmpty()) return;
        Person first = r.pick(pool);
        Event via = null;
        String how = r.pick("from the market at Varoš", "from the market at Varoš", "with a load of salt", "from a funeral in Rastovac");
        for (int i = v.events.size() - 1; i >= 0; i--) {
            Event e = v.events.get(i);
            if (v.today - e.day > 60) break;
            if (e.kind == Kind.CAME_HOME || e.kind == Kind.PEDDLER || e.kind == Kind.MARRIAGE && !e.what.isEmpty() || e.kind == Kind.RETURNED || e.kind == Kind.VISIT) {
                Person q = e.who(e.kind == Kind.MARRIAGE ? 1 : 0);
                if (q != null && q.here()) {
                    first = q;
                    via = e;
                    how = "";
                    break;
                }
            }
        }
        if (s == Sickness.SPANISH_FLU && how.length() > 0) how = "with the first of the men who came back";
        if (s == Sickness.COVID) how = "from a birthday in the capital";
        Event e = v.log(Kind.SICKNESS, List.of(first), via).what(s.said).where(how);
        v.set("sickness", e);
        Outbreak o = new Outbreak(s, e);
        outbreaks.add(o);
        infect(o, first, e);
    }

    private void infect(Outbreak o, Person p, Event from) {
        if (o.cases.containsKey(p) || o.spared.contains(p) || p.immune.contains(o.what)) return;
        if (o.struck > 0 && r.chance(0.36 + 0.05 * p.trait(Gene.VIGOUR))) {
            o.spared.add(p);
            return;
        }
        Event caught = v.log(Kind.FELL_ILL, List.of(p), from).what(o.what.said);
        Case c = new Case(p, caught);
        double age = p.exactAge(v.today);
        double risk = o.what.deadly(age) * Math.exp(-0.25 * p.trait(Gene.VIGOUR)) * (p.home != null && p.home.hungry != null ? 1.5 : 1);
        if (o.what == Sickness.DIPHTHERIA && v.year() > 1930) risk *= 0.3;
        c.doomed = r.chance(risk);
        o.cases.put(p, c);
        o.struck++;
    }

    private void spread() {
        if (outbreaks.isEmpty()) return;
        for (Iterator<Outbreak> it = outbreaks.iterator(); it.hasNext(); ) {
            Outbreak o = it.next();
            boolean active = false;
            for (Case c : new ArrayList<>(o.cases.values())) {
                int t = v.today - c.from;
                int end = o.what.hides + o.what.lasts;
                if (t > end || c.who.dead()) continue;
                active = true;
                if (!c.who.here()) continue;
                if (t >= o.what.hides) {
                    for (Person q : new ArrayList<>(c.who.home.members)) {
                        if (q.here() && !o.cases.containsKey(q) && r.chance(o.what.atHome)) infect(o, q, c.caught);
                    }
                    if (r.chance(o.what.outside * 6)) {
                        Person q = r.pick(v.here());
                        if (!o.cases.containsKey(q) && q.home != c.who.home && r.chance(0.55)) infect(o, q, c.caught);
                    }
                }
                if (t == o.what.hides + o.what.lasts * 2 / 3 && c.doomed) {
                    o.dead++;
                    v.die(c.who, o.what.said, c.caught);
                } else if (t == end) {
                    if (o.what.once) c.who.immune.add(o.what);
                    if (o.what == Sickness.SMALLPOX && r.chance(0.4)) c.who.marks.add(Person.Mark.SCARRED);
                    if (o.what == Sickness.SMALLPOX && r.chance(0.02)) c.who.marks.add(Person.Mark.BLIND);
                }
            }
            if (!active) {
                o.start.amount(o.struck);
                o.start.weight(Math.min(9, 4 + o.dead));
                it.remove();
            }
        }
    }

    /** Dead of one outbreak so far, for those who like to count. */
    int deadOf(Event start) {
        int n = 0;
        for (Person p : v.people) if (p.death != null && !p.death.because.isEmpty() && p.death.because.get(0).kind == Kind.FELL_ILL
                && Math.abs(p.died - start.day) < 400 && p.cause.equals(start.what)) n++;
        return n;
    }
}
