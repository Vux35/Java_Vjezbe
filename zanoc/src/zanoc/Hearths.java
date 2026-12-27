package zanoc;

import java.util.ArrayList;
import java.util.List;

/** Bread, roofs, and what happens to roofs when nobody climbs up to mend them. */
final class Hearths {
    private final Village v;
    private final Rng r;

    Hearths(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "hearths");
    }

    // ---- ground ------------------------------------------------------------

    Sites.Site campSite(int i) {
        double cx = v.sites.cowX, cy = v.sites.cowY;
        double[][] off = {{-46, 30}, {12, 62}, {-92, 6}, {58, 18}};
        double tx = cx + off[i][0], ty = cy + off[i][1];
        return v.sites.best(s -> -Math.hypot(s.x() - tx, s.y() - ty) - s.slope() * 1.5 - (crowded(s, 20) ? 1000 : 0));
    }

    private boolean crowded(Sites.Site s, double gap) {
        for (House h : v.houses) if (Math.hypot(h.x - s.x(), h.y - s.y()) < gap && h.state != House.State.WALLS) return true;
        for (Spot p : v.spots) {
            if ((p.key.equals("church") || p.key.equals("school") || p.key.equals("graves")) && Math.hypot(p.x - s.x(), p.y - s.y()) < 34) return true;
            if (p.key.equals("cow") && Math.hypot(p.x - s.x(), p.y - s.y()) < 24) return true;
        }
        return Math.hypot(v.sites.graveX - s.x(), v.sites.graveY - s.y()) < 38 || Math.hypot(v.sites.schoolX - s.x(), v.sites.schoolY - s.y()) < 26;
    }

    /** Chooses ground and puts a house on it. Close to one's own, far from one's enemies, and in the sun if it can be had. */
    House build(Person builder, Household from, List<Event> because, boolean estranged) {
        House home = from.house;
        double greed = 0.8 + 0.25 * builder.trait(Gene.THRIFTY);
        boolean slides = v.has("avalanche");
        Sites.Site s = v.sites.best(c -> {
            if (crowded(c, 21)) return -1e9;
            double score = 1.15 * Math.min(4.5, c.winterSun()) * greed + 0.32 * c.yearSun() - 0.13 * Math.max(0, c.slope() - 5);
            score -= 0.0075 * Math.hypot(c.x() - v.sites.cowX, c.y() - v.sites.cowY);
            double d = Math.hypot(c.x() - home.x, c.y() - home.y);
            score += estranged ? 0.010 * Math.min(d, 260) : -0.0125 * d;
            if (slides) score -= 14 * c.slide();
            for (Household h : v.livedIn()) {
                if (h == from || h.house == null) continue;
                Feud f = v.quarrels.between(from, h);
                double e = Math.hypot(c.x() - h.house.x, c.y() - h.house.y);
                if (f != null && f.heat > 25 && e < 150) score -= (150 - e) * 0.02;
            }
            return score;
        });
        House house = new House(v.houses.size(), s.x(), s.y(), v.today);
        v.houses.add(house);
        house.land = 0.85 + 0.025 * Math.min(12, s.yearSun());
        Event e = v.log(Kind.HOUSE_BUILT, List.of(builder), because.toArray(Event[]::new));
        e.house(house);
        house.origin = e;
        shade(house);
        if (house.dark != null) e.what("dark");
        v.set("lastHouse", e);
        return house;
    }

    void shade(House h) {
        h.dark = v.land.darkSeason(h.x, h.y);
    }

    void occupy(Household n, House house, Household from, List<Person> who) {
        n.house = house;
        house.household = n;
        house.become(House.State.LIVED, v.today);
        double share = Math.min(0.5, (double) who.size() / Math.max(1, from.size()));
        n.land = from.land * share + newGround();
        from.land *= 1 - share * 0.85;
        n.stores = from.stores;
        n.sheep = (int) (from.sheep * share);
        for (Person p : who) if (p.here()) v.enter(p, n);
        v.quarrels.inherit(from, n);
        checkEmpty(from, n.origin);
    }

    /** Every new house clears a little more of the wood, until there is no more to clear. */
    private double newGround() {
        double all = 0;
        for (Household h : v.livedIn()) all += h.land;
        return Math.max(0, Math.min(4.5, (92 - all) * 0.16));
    }

    /** An empty house belonging to one's own people, still worth opening. */
    House familyHouse(Person p) {
        for (House h : v.houses) {
            if (h.state != House.State.EMPTY || h.household == null) continue;
            if (h.household.clan.equals(p.surname) && r.chance(0.75)) return h;
        }
        return null;
    }

    void reopen(Household n, House house, Household from, List<Person> who, Event why) {
        n.house = house;
        house.household = n;
        house.emptySince = Person.NEVER;
        house.become(House.State.LIVED, v.today);
        n.land = 7;
        if (from != null) {
            double share = Math.min(0.4, (double) who.size() / Math.max(1, from.size()));
            n.land += from.land * share * 0.6;
            from.land *= 1 - share * 0.5;
            n.stores = from.stores;
        }
        Event e = v.log(Kind.HOUSE_REOPENED, List.of(who.get(0)), why, house.emptied);
        e.house(house);
        for (Person p : who) if (!p.dead() && p.away == null) v.enter(p, n);
        if (from != null) {
            v.quarrels.inherit(from, n);
            checkEmpty(from, why);
        }
    }

    void checkEmpty(Household h, Event because) {
        checkEmpty(h, because, because == null ? null : because.who(0));
    }

    void checkEmpty(Household h, Event because, Person last) {
        if (h.house == null || h.house.household != h) return;
        for (Person p : h.members) if (p.here() || p.away != null && !p.missing) return;
        House house = h.house;
        if (house.state == House.State.EMPTY || house.state.ordinal() > House.State.EMPTY.ordinal()) return;
        house.become(House.State.EMPTY, v.today);
        house.emptySince = v.today;
        Event e = v.log(Kind.HOUSE_EMPTY, last == null ? List.of() : List.of(last), because);
        e.house(house);
        house.emptied = e;
        rot(house, e);
    }

    /** Fifteen winters, give or take, and the roof is in the kitchen. */
    private void rot(House house, Event emptied) {
        v.in(r.between(12 * 365, 30 * 365), () -> {
            if (house.state != House.State.EMPTY || house.emptied != emptied) return;
            int winter = v.next(1, 5) + r.below(70);
            v.at(winter, () -> {
                if (house.state != House.State.EMPTY || house.emptied != emptied) return;
                house.become(House.State.ROOFLESS, v.today);
                v.log(Kind.ROOF_FELL, List.of(), emptied, recent("winter", 90)).house(house);
                v.in(r.between(25 * 365, 45 * 365), () -> {
                    if (house.state == House.State.ROOFLESS) house.become(House.State.WALLS, v.today);
                });
            });
        });
    }

    private Event recent(String key, int days) {
        Event e = v.since(key);
        return e != null && v.today - e.day < days ? e : null;
    }

    // ---- bread -------------------------------------------------------------

    void midsummer() {
        int y = v.year();
        if (v.sky.drought(y)) {
            v.at(Cal.of(y, 7, 20) + r.below(40), () -> v.set("drought", v.log(Kind.DROUGHT, List.of()).amount(v.sky.summerRain[y - 1726])));
        }
        if (r.chance(0.035) && y < 2000) v.at(Cal.of(y, 7, 25) + r.below(35), () -> v.set("hail", v.log(Kind.HAIL, List.of())));
        // A storm finds the tallest thing.
        if (r.chance(0.02)) v.in(r.between(5, 85), v.commons::lightning);
    }

    double plenty(int year) {
        double t = 1;
        if (v.has("potatoes")) t += 0.42;
        if (year > 1850) t += 0.10;
        if (v.has("money") && v.today - v.since("money").day < 6 * 365) t += 0.18;
        if (year > 1950) t += 1.0;
        return t;
    }

    void harvest() {
        int y = v.year();
        Event hail = recent("hail", 90);
        double luck = v.sky.harvestOf(y) * (hail != null ? 0.72 : 1);
        for (Household h : v.livedIn()) {
            double eaters = 0;
            for (Person p : h.members) if (p.here()) eaters += p.exactAge(v.today) < 12 ? 0.6 : 1;
            double hands = 0.6 + h.grown(v.today) * 1.75;
            double grown = Math.min(hands, h.land * h.house.land) * luck * plenty(y) * 1.28;
            h.stores = Math.min(2.2, Math.max(0, h.stores - 1) * 0.5 + grown / Math.max(1, eaters));
            h.sheep = Math.max(0, Math.min(90, (int) (h.sheep * (luck > 0.8 ? 1.12 : 0.86) + 1)));
            h.hungry = null;
        }
    }

    /** By February everyone knows who has bread and who does not. */
    void lateWinter() {
        int y = v.year();
        if (v.sky.hardWinter(y)) v.in(r.between(4, 34), () -> hardWinter(y));
        if (y > 1949) return;
        for (Household h : v.livedIn()) {
            if (h.stores < 0.52) v.in(r.between(12, 70), () -> emptyChest(h));
        }
    }

    private void emptyChest(Household h) {
        Person head = h.head(v.today);
        if (head == null || h.stores >= 0.52) return;
        {
            List<Household> homes = v.livedIn();
            Event why = recent("drought", 330);
            if (why == null) why = recent("hail", 330);
            if (why == null) why = recent("noSummer", 400);
            if (why == null) why = recent("winter", 90);
            Event e = v.log(Kind.HUNGER, List.of(head), why).house(h.house).amount(h.stores);
            h.hungry = e;
            v.set("hunger", e);
            v.at(v.next(7, 10), () -> {
                if (h.hungry == e) h.hungry = null;
            });
            ask(h, head, e, homes);
        }
    }

    private void ask(Household h, Person head, Event e, List<Household> homes) {
        Household giver = null, richest = null;
        double best = 0;
        for (Household o : homes) {
            if (o == h || o.stores < 0.95) continue;
            Person q = o.head(v.today);
            if (q == null) continue;
            if (richest == null || o.stores > richest.stores) richest = o;
            double w = v.warmth(head, q) + 22 * q.trait(Gene.WARM) + 40 * (o.stores - 1) + r.gauss() * 15;
            if (v.quarrels.notSpeaking(h, o)) w -= 50;
            if (w > best) {
                best = w;
                giver = o;
            }
        }
        if (giver != null && best > 14) {
            Person q = giver.head(v.today);
            Event help = v.log(Kind.HELP, List.of(q, head), e).house(h.house);
            giver.stores -= 0.25;
            h.stores += 0.35;
            if (h.stores >= 0.62 && r.chance(0.7)) h.hungry = null;
            Tie t = v.tie(head, q);
            t.warmth = Math.min(100, t.warmth + 24);
            t.turned = help;
            v.quarrels.soften(h, giver, help, 40);
        } else if (richest != null && r.chance(0.5)) {
            Person q = richest.head(v.today);
            Event no = v.log(Kind.DOOR_CLOSED, List.of(q, head), e).house(richest.house);
            Tie t = v.tie(head, q);
            t.warmth -= 30;
            t.turned = no;
            v.quarrels.provoke(h, richest, 24, no);
        }
        if (h.hungry != null && h.stores < 0.45 && v.today - h.lastSale > 12 * 365 && r.chance(0.35)) {
            h.lastSale = v.today;
            v.keepsakes.sellSomething(h, e);
        }
    }

    private void hardWinter(int y) {
        Event e = v.log(y == 1929 || y == 1954 || y == 2012 ? Kind.GREAT_SNOW : Kind.HARD_WINTER, List.of()).amount(v.sky.deepest[y - 1726]);
        v.set("winter", e);
        if (r.chance(0.6) && y < 1965) v.in(r.between(2, 20), () -> v.commons.wolves(e));
        if (v.sky.deepest[y - 1726] > 175 && r.chance(0.55)) v.in(r.between(15, 45), () -> v.commons.avalanche(e));
        if (y == 2012) v.in(6, () -> v.log(Kind.HELICOPTER, v.here(), e));
    }
}
