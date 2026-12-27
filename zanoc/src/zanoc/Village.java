package zanoc;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

/**
 * The village and its clock. Everything that happens goes through {@link #log},
 * which is what makes it possible to ask why.
 */
final class Village {
    private record Plan(int day, int order, Runnable act) implements Comparable<Plan> {
        @Override
        public int compareTo(Plan o) {
            return day != o.day ? Integer.compare(day, o.day) : Integer.compare(order, o.order);
        }
    }

    /** People who were in one place for one reason. */
    record Gathering(Event event, BitSet there) {
    }

    final long seed;
    final Terrain land;
    final Sites sites;
    final Climate sky;
    int today = Cal.FIRST;

    final List<Person> people = new ArrayList<>();
    final List<Event> events = new ArrayList<>();
    final List<House> houses = new ArrayList<>();
    final List<Household> homes = new ArrayList<>();
    final List<Spot> spots = new ArrayList<>();
    final List<Thing> things = new ArrayList<>();
    final List<Tree> trees = new ArrayList<>();
    final List<Feud> feuds = new ArrayList<>();
    final List<Song> songs = new ArrayList<>();
    final Map<Long, Tie> ties = new HashMap<>();
    /** Events that later ones lean on: when the mill was built, when the church was, and so on. */
    final Map<String, Event> state = new HashMap<>();
    final Deque<Gathering> gatherings = new ArrayDeque<>();
    final int[] census = new int[Climate.YEARS];
    /** Set when nobody is left. */
    int ended = -1;

    private final PriorityQueue<Plan> agenda = new PriorityQueue<>();
    private int planOrder;
    private List<Person> present = List.of();
    private boolean stale = true;

    final Families families;
    final Hearts hearts;
    final Health health;
    final Hearths hearths;
    final Commons commons;
    final Outside outside;
    final Keepsakes keepsakes;
    final Lullaby lullaby;
    final Quarrels quarrels;

    Village(long seed, Sites sites, Climate sky) {
        this.seed = seed;
        this.sites = sites;
        this.land = sites.land;
        this.sky = sky;
        families = new Families(this);
        hearts = new Hearts(this);
        health = new Health(this);
        hearths = new Hearths(this);
        commons = new Commons(this);
        outside = new Outside(this);
        keepsakes = new Keepsakes(this);
        lullaby = new Lullaby(this);
        quarrels = new Quarrels(this);
    }

    Village run() {
        new Founding(this).settle();
        for (today = Cal.FIRST + 1; today <= Cal.LAST; today++) {
            while (!agenda.isEmpty() && agenda.peek().day <= today) agenda.poll().act.run();
            health.daily();
            outside.daily();
            if (today % 7 == 3) hearts.weekly();
            int m = Cal.month(today), d = Cal.dom(today);
            if (d == 1) {
                health.monthly();
                families.monthly();
            }
            if (d == 6 && m == 3) {
                commons.yearly();
            } else if (d == 23 && m == 4) {
                families.spring();
                outside.spring();
                quarrels.yearly();
            } else if (d == 1 && m == 6) {
                hearths.midsummer();
            } else if (d == 20 && m == 9) {
                hearths.harvest();
            } else if (d == 14 && m == 10) {
                families.autumn();
                keepsakes.yearly();
            } else if (d == 8 && m == 1) {
                hearths.lateWinter();
            } else if (d == 31 && m == 12) {
                census[Cal.year(today) - 1726] = here().size();
            }
            if (here().isEmpty() && agendaQuiet()) {
                ended = today;
                break;
            }
        }
        if (ended < 0) {
            today = Cal.LAST;
            census[300] = here().size();
            keepsakes.tonight();
        }
        Telling.number(events);
        return this;
    }

    private boolean agendaQuiet() {
        for (Person p : people) if (!p.dead() && !p.goneForGood && p.away != null) return false;
        return true;
    }

    // ---- time --------------------------------------------------------------

    void at(int day, Runnable act) {
        agenda.add(new Plan(Math.max(day, today + 1), planOrder++, act));
    }

    void in(int days, Runnable act) {
        at(today + Math.max(1, days), act);
    }

    int year() {
        return Cal.year(today);
    }

    /** Next occurrence of a month and day strictly after today. */
    int next(int month, int dom) {
        int d = Cal.of(year(), month, dom);
        return d > today ? d : Cal.of(year() + 1, month, dom);
    }

    // ---- the record --------------------------------------------------------

    Event log(Kind kind, Collection<Person> who, Event... because) {
        Event e = new Event(events.size(), today, kind, who.stream().filter(java.util.Objects::nonNull).toList());
        for (Event b : because) if (b != null && b != e && !e.because.contains(b)) e.because.add(b);
        events.add(e);
        if (kind.weight >= 2) for (Person p : e.who) p.memory.add(e);
        return e;
    }

    Event log(Kind kind, Person who, Event... because) {
        return log(kind, who == null ? List.of() : List.of(who), because);
    }

    Event since(String key) {
        return state.get(key);
    }

    Event set(String key, Event e) {
        state.put(key, e);
        return e;
    }

    boolean has(String key) {
        return state.containsKey(key);
    }

    /** Remembers who was at an event, so that people can later say where they met. */
    void gather(Event e, Collection<Person> there) {
        BitSet b = new BitSet();
        for (Person p : there) b.set(p.id);
        gatherings.addFirst(new Gathering(e, b));
        while (gatherings.size() > 60) gatherings.removeLast();
    }

    /** Everyone old enough whose house is on terms with this one. */
    List<Person> neighboursOf(Household h, int minAge) {
        List<Person> out = new ArrayList<>();
        for (Person p : here()) {
            if (p.exactAge(today) < minAge) continue;
            if (p.home == h || h == null || !quarrels.notSpeaking(p.home, h)) out.add(p);
        }
        return out;
    }

    /** The most recent occasion both were at, within about two years. */
    Event sharedBy(Person p, Person q) {
        for (Gathering g : gatherings) {
            if (today - g.event.day > 800) return null;
            if (g.there.get(p.id) && g.there.get(q.id)) return g.event;
        }
        return null;
    }

    // ---- people ------------------------------------------------------------

    List<Person> here() {
        if (stale) {
            List<Person> l = new ArrayList<>();
            for (Household h : homes) for (Person p : h.members) if (p.here()) l.add(p);
            present = l;
            stale = false;
        }
        return present;
    }

    void touch() {
        stale = true;
    }

    Person add(String name, Person.Sex sex, String clan, int born, Genome g) {
        Person p = new Person(people.size(), name, sex, clan, born, g);
        p.traceKin();
        people.add(p);
        return p;
    }

    void enter(Person p, Household h) {
        if (p.home == h && h.members.contains(p)) return;
        Household old = p.home;
        if (old != null) {
            old.members.remove(p);
            // Whoever carries the last coat out leaves an empty house behind.
            boolean anyone = false;
            for (Person q : old.members) if (q.here()) anyone = true;
            if (!anyone) in(1, () -> hearths.checkEmpty(old, p.memory.isEmpty() ? null : p.memory.get(p.memory.size() - 1), p));
        }
        p.home = h;
        h.members.add(p);
        p.away = null;
        p.moves.add(new int[]{today, h.house == null ? -1 : h.house.id});
        touch();
    }

    private void remove(Person p) {
        if (p.home != null) p.home.members.remove(p);
        p.home = null;
        p.moves.add(new int[]{today, -1});
        touch();
    }

    Event die(Person p, String cause, Event... because) {
        if (p.dead()) return p.death;
        boolean here = p.here();
        Household h = p.home;
        double age = p.exactAge(today);
        Event e = log(Kind.DEATH, p, because).what(cause).amount(p.age(today));
        e.weight(age < 5 ? 2 : age < 16 ? 4 : age > 80 ? 5 : 4);
        if (h != null) e.house(h.house);
        p.died = today;
        p.death = e;
        p.cause = cause;
        if (p.union != null) {
            Union u = p.union;
            Person s = u.other(p);
            u.to = today;
            s.union = null;
            p.union = null;
        }
        if (h != null && age > 12) h.mourning = today;
        boolean wasHead = h != null && here && h.members.size() > 1 && p.exactAge(today) > 20;
        remove(p);
        if (here) {
            if (age > 3) gather(e, neighboursOf(h, 6));
            commons.bury(p, e);
            keepsakes.onDeath(p, e, h);
            if (h != null) families.afterDeath(p, e, h, wasHead);
        }
        lullaby.onDeath(p, e);
        if (h != null) hearths.checkEmpty(h, e);
        return e;
    }

    /** Someone goes away. If for good, the village stops counting them. */
    Event leave(Person p, String where, boolean forGood, Kind kind, Event... because) {
        Household h = p.home;
        Event e = log(kind, p, because).where(where);
        p.away = where;
        p.awaySince = today;
        touch();
        if (forGood) {
            p.goneForGood = true;
            p.departure = e;
            keepsakes.onLeaving(p, e, h);
            remove(p);
            if (h != null) hearths.checkEmpty(h, e);
            ageFarAway(p, e);
        } else {
            p.moves.add(new int[]{today, -1});
        }
        return e;
    }

    /** They get old out there too, and now and then word of it comes back. */
    private void ageFarAway(Person p, Event left) {
        Rng r = Rng.of(seed + p.id * 977L, "far away");
        double age = p.exactAge(today);
        double span = year() < 1900 ? 58 : year() < 1945 ? 65 : 79;
        int last = p.born + (int) (Math.max(age + 0.5 + r.unit() * 6, Math.min(97, span + r.gauss() * 13)) * 365.25);
        if (last >= Cal.LAST) return;
        at(last, () -> {
            if (p.dead() || !p.goneForGood || p.departure != left) return;
            p.died = today;
            p.cause = "far away";
            if (p.union != null) {
                Person s = p.union.other(p);
                p.union.to = today;
                s.union = null;
                p.union = null;
            }
            for (Person q : here()) {
                if (kinship(p, q) >= 0.5 && r.chance(0.4)) {
                    p.death = log(Kind.NEWS_OF_DEATH, List.of(p, q), left).where(p.away).amount(p.age(today));
                    break;
                }
            }
            lullaby.onDeath(p, p.death);
        });
    }

    void comeHome(Person p, Household h) {
        p.away = null;
        p.goneForGood = false;
        p.missing = false;
        if (p.home != h) {
            enter(p, h);
        } else {
            p.moves.add(new int[]{today, h.house.id});
        }
        touch();
    }

    Household household(String clan) {
        Household h = new Household(homes.size(), clan);
        homes.add(h);
        return h;
    }

    List<Household> livedIn() {
        List<Household> out = new ArrayList<>();
        for (Household h : homes) {
            for (Person p : h.members) {
                if (p.here()) {
                    out.add(h);
                    break;
                }
            }
        }
        return out;
    }

    Tie tie(Person a, Person b) {
        int lo = Math.min(a.id, b.id), hi = Math.max(a.id, b.id);
        return ties.computeIfAbsent(((long) lo << 24) | hi, k -> {
            Tie t = new Tie(a, b);
            a.ties.add(t);
            b.ties.add(t);
            return t;
        });
    }

    Tie tieIfAny(Person a, Person b) {
        int lo = Math.min(a.id, b.id), hi = Math.max(a.id, b.id);
        return ties.get(((long) lo << 24) | hi);
    }

    double warmth(Person a, Person b) {
        Tie t = tieIfAny(a, b);
        return (t == null ? 0 : t.warmth) + (a.home == b.home ? 25 : 0) + 45 * kinship(a, b);
    }

    /** One for parent and child or siblings, falling off quickly beyond cousins. */
    double kinship(Person a, Person b) {
        if (a == b) return 1;
        if (a.mother == b || a.father == b || b.mother == a || b.father == a) return 1;
        if (a.mother != null && a.mother == b.mother || a.father != null && a.father == b.father) return 0.9;
        int d = kinDistance(a, b);
        return d < 0 ? 0 : d <= 3 ? 0.55 : d <= 4 ? 0.35 : 0.12;
    }

    /** Steps up and down the family tree between two people, or -1 if none within three generations. */
    int kinDistance(Person a, Person b) {
        if ((a.kinMask & b.kinMask) == 0) return -1;
        int best = -1;
        for (int i = 0; i < a.kin.length; i++) {
            for (int j = 0; j < b.kin.length; j++) {
                if (a.kin[i] == b.kin[j]) {
                    int d = a.kinSteps[i] + b.kinSteps[j];
                    if (best < 0 || d < best) best = d;
                }
            }
        }
        return best;
    }

    /** How many people this valley can feed, more or less, at a given date. */
    static double room(int year) {
        if (year < 1790) return 34 + (year - 1726) * 0.22;
        if (year < 1860) return 48 + (year - 1790) * 0.30;
        if (year < 1910) return 69 + (year - 1860) * 0.34;
        return 86;
    }

    /** One when the valley is as full as it can comfortably be. */
    double crowding() {
        return here().size() / room(year());
    }

    /** A fixed liking or disliking between two people that neither could explain. */
    double chemistry(Person a, Person b) {
        long h = seed * 31 + (long) Math.min(a.id, b.id) * 1_000_003L + Math.max(a.id, b.id) * 7_368_787L;
        h = (h ^ (h >>> 31)) * 0x9E3779B97F4A7C15L;
        h = (h ^ (h >>> 29)) * 0xBF58476D1CE4E5B9L;
        double u1 = ((h >>> 11) & 0xFFFFFF) / (double) 0x1000000, u2 = ((h >>> 38) & 0xFFFFFF) / (double) 0x1000000;
        return Math.sqrt(-2 * Math.log(1 - u1 * 0.999999)) * Math.cos(u2 * Math.PI * 2);
    }

    Spot spot(String key) {
        for (int i = spots.size() - 1; i >= 0; i--) if (spots.get(i).key.equals(key)) return spots.get(i);
        return null;
    }

    Spot addSpot(String key, String name, double x, double y, Event origin) {
        Spot s = new Spot(spots.size(), key, name, x, y, today, origin);
        spots.add(s);
        return s;
    }

    Thing thing(String key) {
        for (Thing t : things) if (t.key.equals(key)) return t;
        return null;
    }

    Thing addThing(String key, String name) {
        Thing t = new Thing(things.size(), key, name);
        things.add(t);
        return t;
    }

    /** People ever counted as belonging to the village. */
    int everyone() {
        return people.size();
    }

    int[] populationByYear() {
        return Arrays.copyOf(census, 301);
    }
}
