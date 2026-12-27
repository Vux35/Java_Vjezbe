package zanoc;

import java.util.ArrayList;
import java.util.List;

/** Boundary stones, goats, water, words said at weddings. */
final class Quarrels {
    private final Village v;
    private final Rng r;
    private int killings;

    Quarrels(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "quarrels");
    }

    Feud between(Household a, Household b) {
        if (a == null || b == null || a == b) return null;
        Feud f = a.feuds.get(b);
        return f != null && f.ended == Person.NEVER ? f : null;
    }

    private Feud open(Household a, Household b, double heat, Event why) {
        Feud f = new Feud(a, b, heat, why);
        v.feuds.add(f);
        a.feuds.put(b, f);
        b.feuds.put(a, f);
        return f;
    }

    private void close(Feud f) {
        f.ended = v.today;
        f.a.feuds.remove(f.b, f);
        f.b.feuds.remove(f.a, f);
    }

    boolean notSpeaking(Household a, Household b) {
        Feud f = between(a, b);
        return f != null && f.heat > 45;
    }

    void end(Feud f, Event e) {
        f.steps.add(e);
        close(f);
        f.heat = 0;
    }

    /** Adds heat between two houses, opening a feud if there was none. */
    Feud provoke(Household a, Household b, double heat, Event why) {
        if (a == null || b == null || a == b) return null;
        Feud f = between(a, b);
        if (f == null) {
            f = open(a, b, heat, why);
        } else {
            f.heat = Math.min(100, f.heat + heat);
            f.steps.add(why);
        }
        return f;
    }

    /** When a house divides, the new one inherits the old one's enemies at a discount. */
    void inherit(Household from, Household to) {
        for (Feud f : new ArrayList<>(from.feuds.values())) {
            Household o = f.other(from);
            if (o == to || f.heat < 18 || between(to, o) != null) continue;
            open(to, o, f.heat * 0.6, f.last());
        }
    }

    void personal(Person p, Person q, Tie t) {
        Household a = p.home, b = q.home;
        if (between(a, b) != null && between(a, b).heat > 60) return;
        int m = Cal.month(v.today);
        List<String> pool = new ArrayList<>(List.of("words", "debt", "dog"));
        if (m >= 5 && m <= 10) pool.addAll(List.of("goat", "goat", "boundary", "hay"));
        if (v.year() < 1960) pool.addAll(List.of("wood", "trough"));
        if (v.year() > 1955) pool.addAll(List.of("wire", "parking", "party"));
        if (v.year() < 1965) pool.remove("parking");
        String what = r.pick(pool);
        Event cause = v.sharedBy(p, q);
        if (cause != null && v.today - cause.day < 60 && (cause.kind == Kind.MARRIAGE || cause.kind == Kind.DEATH)) what = cause.kind == Kind.MARRIAGE ? "wedding" : "funeral";
        else cause = what.equals("boundary") ? v.since("stone") : t.turned;
        Event e = v.log(Kind.QUARREL, List.of(p, q), cause);
        e.what(what);
        t.turned = e;
        t.warmth = Math.max(-100, t.warmth - 18);
        provoke(a, b, 24 + 5 * Math.max(0, p.trait(Gene.STUBBORN)) + 5 * Math.max(0, q.trait(Gene.STUBBORN)), e);
    }

    /** Once a year the old heat is taken out and looked at. */
    void yearly() {
        int year = v.year();
        List<Household> homes = v.livedIn();
        Event dry = v.since("drought");
        boolean thirsty = dry != null && v.today - dry.day < 330;
        // After a dry year the spring is still talked about.
        if (thirsty && homes.size() > 2 && r.chance(0.16)) {
            Household a = r.pick(homes), b = r.pick(homes);
            Person p = a.head(v.today), q = b.head(v.today);
            if (a != b && p != null && q != null && v.warmth(p, q) < 45) {
                Event e = v.log(Kind.QUARREL, List.of(p, q), dry, v.since("springMoved") != null ? v.since("springMoved") : v.since("spring")).what("water");
                Tie t = v.tie(p, q);
                t.warmth -= 22;
                t.turned = e;
                provoke(a, b, 26, e);
            }
        }
        for (Feud f : new ArrayList<>(v.feuds)) {
            if (f.ended != Person.NEVER) continue;
            Person p = f.a.head(v.today), q = f.b.head(v.today);
            if (p == null || q == null) {
                if (f.a.members.isEmpty() || f.b.members.isEmpty()) close(f);
                continue;
            }
            f.heat *= 0.955;
            if (f.heat < 9) {
                close(f);
                continue;
            }
            double push = f.heat / 100 * (1 + 0.25 * (p.trait(Gene.STUBBORN) + q.trait(Gene.STUBBORN)));
            if (f.heat > 46 && r.chance(0.11 * push)) {
                v.in(r.between(1, 330), () -> {
                    Person now = f.a.head(v.today), then = f.b.head(v.today);
                    if (f.ended == Person.NEVER && now != null && then != null) escalate(f, now, then, v.year());
                });
            } else if (r.chance(0.05 + (f.heat < 45 ? 0.05 : 0))) {
                v.in(r.between(1, 330), () -> {
                    Person now = f.a.head(v.today), then = f.b.head(v.today);
                    if (f.ended == Person.NEVER && now != null && then != null) settle(f, now, then);
                });
            }
        }
    }

    private void escalate(Feud f, Person p, Person q, int year) {
        if (r.chance(0.5)) {
            Person t = p;
            p = q;
            q = t;
        }
        Household theirs = q.home;
        double deadly = year < 1880 ? 0.17 : year < 1950 ? 0.05 : 0;
        if (f.heat > 66 && killings < 3 && r.chance(deadly)) {
            Person doer = angryMan(p.home), victim = angryMan(theirs);
            if (doer != null && victim != null) {
                killings++;
                Event e = v.log(Kind.KILLING, List.of(doer, victim), f.last(), f.origin);
                e.what(year < 1850 ? r.pick("knife", "axe") : r.pick("rifle", "knife"));
                v.die(victim, "killed by " + doer.name + " " + doer.surname, e);
                f.steps.add(e);
                f.blood = true;
                f.heat = 100;
                Event away = v.leave(doer, r.pick("the far side of the mountain", "Trieste", "nobody would say"), true, Kind.EXILE, e);
                Feud blood = f;
                // It ends, if it ends, with forty men, a table, and a cradle.
                v.in(r.between(900, 4200), () -> peace(blood, away));
                return;
            }
        }
        if (r.chance(0.42)) {
            Person doer = angryMan(p.home), victim = angryMan(theirs);
            if (doer != null && victim != null) {
                Event e = v.log(Kind.BLOW, List.of(doer, victim), f.last());
                e.what(r.pick("a spade", "a fist", "a stone", "the handle of a scythe", "a milking stool"));
                if (r.chance(0.35)) victim.marks.add(r.chance(0.5) ? Person.Mark.SCARRED : Person.Mark.ONE_EYED);
                f.steps.add(e);
                f.heat = Math.min(100, f.heat + 20);
                return;
            }
        }
        Event e = v.log(Kind.QUARREL, List.of(p, q), f.last());
        e.what(r.pick("hay burned", "well fouled", "dog poisoned", "fence down", "ram gone", "trees barked"));
        f.steps.add(e);
        f.heat = Math.min(100, f.heat + 16);
    }

    private Person angryMan(Household h) {
        List<Person> pool = new ArrayList<>();
        for (Person p : h.members) if (p.here() && (p.man() || p.is(Person.Mark.SWORN)) && p.exactAge(v.today) > 17 && p.exactAge(v.today) < 65) pool.add(p);
        return r.weighted(pool, p -> Math.exp(0.7 * p.trait(Gene.STUBBORN) + 0.4 * p.trait(Gene.BRAVE) - 0.3 * p.trait(Gene.WARM)));
    }

    private void settle(Feud f, Person p, Person q) {
        Event because = null;
        int m = Cal.month(v.today);
        List<String> ways = new ArrayList<>(List.of("a handshake", "a shared bottle", "a returned ram", "a joke", "the children", "tiredness", "a tool"));
        if (v.has("priest")) ways.add("the priest");
        if (m >= 12 || m <= 3) ways.addAll(List.of("the snow", "the snow", "a calving"));
        if (m >= 6 && m <= 9) ways.addAll(List.of("the rain", "the hay", "the spring"));
        if (v.has("still")) ways.add("the still");
        if (v.today - f.origin.day > 22 * 365) ways.addAll(List.of("nobody remembered", "nobody remembered", "nobody remembered"));
        String how = r.pick(ways);
        Event shared = v.sharedBy(p, q);
        if (shared != null && shared.kind == Kind.DEATH && v.today - shared.day < 200 && r.chance(0.45)) {
            how = "a funeral";
            because = shared;
        }
        Event e = v.log(Kind.RECONCILED, List.of(p, q), f.origin, because);
        e.what(how);
        Tie t = v.tie(p, q);
        t.warmth = Math.max(t.warmth, 8);
        t.turned = e;
        end(f, e);
    }

    private void peace(Feud f, Event exile) {
        if (f.ended != Person.NEVER) return;
        Person p = f.a.head(v.today), q = f.b.head(v.today);
        if (p == null || q == null) return;
        Person child = null;
        for (Person c : v.here()) {
            if (c.exactAge(v.today) < 1.2 && (c.home == f.a || c.home == f.b)) child = c;
        }
        Event e = v.log(Kind.GODFATHER_PEACE, child == null ? List.of(p, q) : List.of(child.home == f.a ? q : p, child.home == f.a ? p : q, child), f.last(), exile);
        e.what("blood").weight(9);
        end(f, e);
    }

    /** One house does another a good turn at the right moment. */
    void soften(Household a, Household b, Event e, double by) {
        Feud f = between(a, b);
        if (f == null) return;
        f.heat -= by;
        f.steps.add(e);
        if (f.heat < 20) {
            Person p = a.head(v.today), q = b.head(v.today);
            if (p != null && q != null) {
                Event s = v.log(Kind.RECONCILED, List.of(p, q), e, f.origin).what("a debt of another kind");
                end(f, s);
            }
        }
    }
}
