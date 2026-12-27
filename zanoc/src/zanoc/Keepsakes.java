package zanoc;

import java.util.ArrayList;
import java.util.List;

/** The lamp, the cradle, the boundary stone, the book, the clock, the trees, and one line of cows. */
final class Keepsakes {
    /** A cow descended from Šara through her mothers. */
    record Cow(int number, String name, int born, int mother, String house, Event event) {
    }

    private static final List<String> COWS = List.of("Šarulja", "Rumena", "Milava", "Galava", "Zekulja", "Bijela", "Jagoda", "Šarka", "Vidra",
            "Lasta", "Peruša", "Srna", "Višnja", "Zora", "Cvjetka", "Brezulja", "Mrkulja", "Dikulja", "Ruža", "Sivka", "Garka", "Zlata");

    private final Village v;
    private final Rng r;
    final List<Cow> cows = new ArrayList<>();
    private Household cowHouse;
    private Household stoneA, stoneB;
    /** Centimetres from where Radule paced it, positive toward the second house. */
    int stoneAt;
    final List<int[]> stoneLog = new ArrayList<>();
    private int cradleBusyUntil;

    Keepsakes(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "keepsakes");
    }

    void begin(Person gorde) {
        cowHouse = gorde.home;
        cows.add(new Cow(0, "Šara", Cal.of(1726, 1, 1) - 6 * 365, -1, "Vrelić", v.since("cow")));
        calving(Cal.of(1728, 3, 20) + r.below(40));
        v.at(Cal.of(1815 + r.below(30), 10, 2), () -> {
            Household h = v.commons.roomiest();
            if (h == null || h.head(v.today) == null) return;
            Thing still = v.addThing("still", "the still");
            v.set("still", v.log(Kind.STILL, List.of(h.head(v.today)), v.since("money")).thing(still));
            still.give(h.head(v.today), v.today);
        });
    }

    // ---- the cow's line ----------------------------------------------------

    private void calving(int day) {
        v.at(day, () -> {
            if (v.here().isEmpty()) return;
            Cow m = cows.get(cows.size() - 1);
            Household h = cowHouse;
            boolean lives = false;
            for (Person p : h.members) if (p.here()) lives = true;
            Event moved = m.event;
            String how = "";
            if (!lives || r.chance(0.10)) {
                Household to = v.commons.roomiest();
                Household needy = null;
                for (Household q : v.livedIn()) if (q.hungry != null && q != h) needy = q;
                if (needy != null) {
                    to = needy;
                    how = "given";
                } else {
                    how = lives ? "sold" : "left";
                }
                if (to != null) cowHouse = to;
            }
            String name;
            do {
                name = r.pick(COWS);
            } while (name.equals(m.name));
            Person head = cowHouse.head(v.today);
            Event e = v.log(Kind.COW_LINE, head == null ? List.of() : List.of(head), moved).what(name).where(how).amount(cows.size());
            e.house(cowHouse.house);
            cows.add(new Cow(cows.size(), name, v.today, m.number, cowHouse.clan, e));
            calving(v.today + r.between(4 * 365, 9 * 365));
        });
    }

    // ---- the stone ---------------------------------------------------------

    void placeStone(Household a, Household b) {
        stoneA = a;
        stoneB = b;
        stoneLog.add(new int[]{v.today, 0, -1});
    }

    private Household holder(Household original) {
        for (Person p : original.members) if (p.here()) return original;
        Household best = null;
        for (Household h : v.livedIn()) {
            if (!h.clan.equals(original.clan) || h.house == null) continue;
            if (best == null || h.house.distance(original.house) < best.house.distance(original.house)) best = h;
        }
        return best;
    }

    void yearly() {
        Household a = holder(stoneA), b = holder(stoneB);
        if (a == null || b == null || a == b || v.has("stoneSettled")) return;
        if (v.year() > 1985 && r.chance(0.035)) {
            v.in(r.between(150, 320), () -> {
                Person p = a.head(v.today), q = b.head(v.today);
                if (p != null && q != null) v.set("stoneSettled", v.log(Kind.STONE_SETTLED, List.of(p, q), v.thing("stone").last()).thing(v.thing("stone")).amount(stoneAt));
            });
            return;
        }
        Feud f = v.quarrels.between(a, b);
        double p = 0.055 + (f == null ? 0 : f.heat / 100 * 0.16);
        if (r.chance(p)) v.in(r.between(1, 300), () -> moveStone(a, b));
    }

    private void moveStone(Household a, Household b) {
        // Whoever lost ground last is likelier to go out with a crowbar.
        boolean byA = r.chance(stoneAt < 0 ? 0.78 : stoneAt > 0 ? 0.22 : 0.5);
        Household by = byA ? a : b;
        List<Person> pool = new ArrayList<>();
        for (Person q : by.members) if (q.here() && q.exactAge(v.today) > 11 && q.exactAge(v.today) < 84) pool.add(q);
        Person who = r.weighted(pool, q -> Math.exp(0.7 * q.trait(Gene.STUBBORN) + 0.4 * q.trait(Gene.THRIFTY) - 0.6 * q.trait(Gene.PIOUS)));
        if (who == null) return;
        int cm = r.between(3, 24) * (byA ? 1 : -1);
        stoneAt += cm;
        Thing stone = v.thing("stone");
        Event e = v.log(Kind.STONE_MOVED, List.of(who), stone.last()).amount(cm);
        e.thing(stone);
        stoneLog.add(new int[]{v.today, stoneAt, who.id});
        if (r.chance(0.45)) {
            Person one = who, other = (byA ? b : a).head(v.today);
            if (other != null) {
                v.in(r.between(1, 40), () -> {
                    if (!one.here() || !other.here() || one.home == other.home) return;
                    Event q = v.log(Kind.QUARREL, List.of(other, one), e).what("stone");
                    v.tie(one, other).warmth -= 16;
                    v.tie(one, other).turned = q;
                    v.quarrels.provoke(one.home, other.home, 22, q);
                });
            }
        }
    }

    // ---- births ------------------------------------------------------------

    void onBirth(Person c) {
        Thing cradle = v.thing("cradle");
        if (cradle != null && c.mother != null && v.today > cradleBusyUntil && cradle.keeper != c.mother) {
            Person from = cradle.keeper;
            boolean across = from != null && from.home != null && c.mother.home != null && v.quarrels.notSpeaking(from.home, c.mother.home);
            boolean longRest = v.today - cradleBusyUntil > 12 * 365;
            cradle.give(c.mother, v.today);
            cradleBusyUntil = v.today + r.between(240, 420);
            if (across || longRest) {
                Event e = v.log(Kind.CRADLE_PASSED, from == null ? List.of(c.mother, c) : List.of(c.mother, c, from), c.birth);
                e.thing(cradle).what(longRest ? "attic" : "enemy").weight(longRest ? 8 : 5);
            }
        }
        if (c.home == null || c.home.house == null || !r.chance(c.man() ? 0.17 : 0.11)) return;
        String species = r.pick("walnut", "walnut", "pear", "plum", "cherry", "linden", "apple");
        double a = r.range(0, Math.PI * 2), d = r.range(11, 24);
        Person planter = c.father != null && c.father.here() ? c.father : c.mother;
        Event e = v.log(Kind.TREE_PLANTED, planter == null ? List.of(c) : List.of(c, planter), c.birth != null ? c.birth : c.arrival).what(species);
        e.house(c.home.house);
        Tree t = new Tree(v.trees.size(), species, c.home.house.x + Math.cos(a) * d, c.home.house.y + Math.sin(a) * d, v.today, e, c);
        v.trees.add(t);
        v.in((int) (r.range(35, 190) * 365), () -> fell(t, null, "age"));
    }

    private void fell(Tree t, Event because, String how) {
        if (t.ended != Person.NEVER) return;
        t.ended = v.today;
        t.end = v.log(Kind.TREE_FELL, List.of(t.forWhom), because != null ? because : t.origin).what(t.species).where(how);
    }

    void strikeTree(Event e) {
        List<Tree> up = new ArrayList<>();
        for (Tree t : v.trees) if (t.ended == Person.NEVER && v.today - t.planted > 15 * 365) up.add(t);
        if (!up.isEmpty()) fell(r.pick(up), e, "lightning");
    }

    // ---- deaths and departures --------------------------------------------

    void onDeath(Person p, Event e, Household h) {
        pass(p, e, h);
        for (Tree t : v.trees) {
            if (t.forWhom == p && t.ended == Person.NEVER && p.exactAge(v.today) > 30 && r.chance(0.34)) {
                t.ended = v.today;
                t.end = v.log(Kind.TREE_FELLED, List.of(p), e, t.origin).what(t.species).where("coffin").weight(6);
            }
        }
    }

    void onLeaving(Person p, Event e, Household h) {
        pass(p, e, h);
    }

    private void pass(Person p, Event e, Household h) {
        for (Thing t : v.things) {
            if (t.keeper != p || t.lost) continue;
            Person to = heir(t, p, h);
            if (t.key.equals("lamp")) {
                if (to == null) {
                    t.lost = true;
                    continue;
                }
                Event q = v.log(Kind.LAMP_PASSED, List.of(to, p), e, t.last());
                q.what(to.home == h ? "house" : "neighbour").thing(t);
                if (to.home != h) q.weight(6);
                t.give(to, v.today);
            } else if (to != null) {
                t.give(to, v.today);
                if (t.key.equals("book")) v.log(Kind.BOOK_PASSED, List.of(to, p), e).thing(t);
            }
        }
    }

    private Person heir(Thing t, Person p, Household h) {
        boolean lamp = t.key.equals("lamp");
        List<Person> pool = new ArrayList<>();
        for (Person q : v.here()) if (q != p && q.exactAge(v.today) > 8) pool.add(q);
        Person best = null;
        double top = -1e9;
        for (Person q : pool) {
            double a = q.exactAge(v.today);
            double s = (q.home == h ? 60 : 0) + 45 * v.kinship(p, q) + 0.5 * v.warmth(p, q) + (a > 14 && a < 70 ? 14 : 0);
            if (lamp) s += 9 * q.trait(Gene.PIOUS) + 9 * q.trait(Gene.WARM) - 12 * q.trait(Gene.RESTLESS) + (q.man() ? 0 : 14);
            if (t.key.equals("book")) s += q.is(Person.Mark.LITERATE) ? 70 : 0;
            if (t.key.equals("cradle")) s += q.man() ? -30 : 0;
            if (s > top) {
                top = s;
                best = q;
            }
        }
        return best;
    }

    // ---- the lamp ----------------------------------------------------------

    void waitFor(Person missing, Person waits, Event e) {
        Thing lamp = v.thing("lamp");
        if (lamp != null) return;
        lamp = v.addThing("lamp", "the lamp");
        Event lit = v.log(Kind.LAMP_LIT, List.of(waits, missing), e).thing(lamp).house(waits.home == null ? null : waits.home.house);
        lamp.give(waits, v.today);
        v.set("lamp", lit);
    }

    // ---- the book ----------------------------------------------------------

    void book(Person p, Event e) {
        Thing b = v.thing("book");
        if (b == null) {
            b = v.addThing("book", "the book");
            v.set("book", v.log(Kind.BOOK_BEGUN, List.of(p), e).thing(b));
        } else if (b.keeper != p) {
            Person from = b.keeper;
            v.log(Kind.BOOK_PASSED, from == null ? List.of(p) : List.of(p, from), e).thing(b);
        }
        b.give(p, v.today);
    }

    void sellSomething(Household h, Event hunger) {
        for (Thing t : v.things) {
            if (t.keeper == null || t.keeper.home != h || !(t.key.equals("clock") || t.key.equals("still"))) continue;
            Household rich = v.commons.roomiest();
            if (rich == null || rich == h || rich.head(v.today) == null) return;
            v.log(Kind.SOLD, List.of(t.keeper, rich.head(v.today)), hunger).thing(t).what(t.name);
            t.give(rich.head(v.today), v.today);
            return;
        }
        Person p = h.head(v.today);
        if (p != null) v.log(Kind.SOLD, List.of(p), hunger).what(r.pick("a silver belt", "the good knife", "a wedding coat", "two ewes in lamb", "a door", "a copper pot"));
    }

    // ---- tonight -----------------------------------------------------------

    void tonight() {
        Thing lamp = v.thing("lamp");
        List<Person> who = new ArrayList<>();
        if (lamp != null && !lamp.lost && lamp.keeper != null) who.add(lamp.keeper);
        for (Person p : v.here()) if (!who.contains(p)) who.add(p);
        v.log(Kind.TONIGHT, who, lamp == null ? null : lamp.last(), v.since("lastborn"));
    }
}
