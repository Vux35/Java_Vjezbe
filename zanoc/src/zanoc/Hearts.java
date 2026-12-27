package zanoc;

import java.util.ArrayList;
import java.util.List;

/** Who keeps running into whom, and what comes of it. */
final class Hearts {
    private final Village v;
    private final Rng r;

    Hearts(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "hearts");
    }

    void weekly() {
        List<Person> here = v.here();
        int n = here.size();
        if (n < 2) return;
        int meetings = Math.max(1, (int) Math.round(n * 0.42));
        for (int i = 0; i < meetings; i++) {
            Person p = here.get(r.below(n));
            if (p.exactAge(v.today) < 5) continue;
            Person best = null;
            double total = 0;
            for (int k = 0; k < 6; k++) {
                Person q = here.get(r.below(n));
                if (q == p || q.exactAge(v.today) < 5) continue;
                double w = affinityOfAge(p, q) * (q.home == p.home ? 0.5 : 1 / (1 + distance(p, q) / 160));
                if (v.quarrels.notSpeaking(p.home, q.home)) w *= 0.22;
                total += w;
                if (r.unit() * total < w) best = q;
            }
            if (best != null) encounter(p, best);
        }
        cool();
    }

    private static double distance(Person p, Person q) {
        return p.home.house == null || q.home.house == null ? 100 : p.home.house.distance(q.home.house);
    }

    private double affinityOfAge(Person p, Person q) {
        double a = p.exactAge(v.today), b = q.exactAge(v.today);
        double gap = Math.abs(a - b);
        double w = Math.exp(-gap / 14);
        if (a > 15 && a < 32 && b > 15 && b < 32 && p.sex != q.sex && !p.married() && !q.married()) w *= 2.2;
        return w + 0.12;
    }

    private void encounter(Person p, Person q) {
        Tie t = v.tie(p, q);
        double chem = v.chemistry(p, q);
        double kin = v.kinship(p, q);
        double like = 1.5 * chem + 0.9 * (p.trait(Gene.WARM) + q.trait(Gene.WARM))
                - 1.3 * Math.max(0, p.trait(Gene.STUBBORN)) * Math.max(0, q.trait(Gene.STUBBORN))
                + 0.5 * Math.min(p.trait(Gene.WITTY), q.trait(Gene.WITTY)) + (kin > 0 ? 0.8 : 0) + (p.home == q.home ? 0.6 : 0);
        t.warmth = clamp(t.warmth * 0.975 + like * 1.7 + r.gauss() * 2.6);
        spark(t, p, q, chem);
        if (t.warmth > 46 && !t.friends && kin < 0.3 && p.home != q.home && Math.abs(p.born - q.born) < 14 * 365
                && p.exactAge(v.today) > 9 && q.exactAge(v.today) > 9 && !t.inLove && p.friendships < 3 && q.friendships < 3 && r.chance(0.016)) {
            t.friends = true;
            p.friendships++;
            q.friendships++;
            t.turned = v.log(Kind.FRIENDSHIP, List.of(p, q), meeting(p, q));
        }
        if (t.warmth < -24 && p.home != q.home && p.exactAge(v.today) > 13 && q.exactAge(v.today) > 13 && r.chance(0.0042)) {
            v.quarrels.personal(p, q, t);
        }
    }

    private void spark(Tie t, Person p, Person q, double chem) {
        double a = p.exactAge(v.today), b = q.exactAge(v.today);
        if (a < 16 || b < 16 || a > 60 || b > 60 || Math.abs(a - b) > (a > 40 ? 16 : 11)) return;
        boolean same = p.sex == q.sex;
        if (same && !(leans(p) && leans(q))) return;
        if (!same && (leans(p) || leans(q)) && r.chance(0.9)) return;
        if (v.kinship(p, q) > 0) return;
        if (!same && !v.families.allowed(p.man() ? p : q, p.man() ? q : p)) return;
        double add = Math.max(-3, chem * 8.5 + 2.5 + r.gauss() * 6 + t.warmth * 0.05);
        if (p.married() || q.married()) add *= 0.10;
        if (a > 34 || b > 34) add *= 0.5;
        t.flame = Math.max(0, Math.min(100, t.flame * 0.97 + add));
        if (t.flame > 50 && !t.inLove && !p.married() && !q.married()) {
            t.inLove = true;
            t.love = v.log(Kind.LOVE, List.of(p, q), meeting(p, q));
            v.in(r.between(50, 320), () -> v.families.propose(t));
        }
    }

    /** A few people in every century loved their own sex. The parish book has no column for it. */
    private boolean leans(Person p) {
        return p.genome.chance[Gene.TWINS.ordinal()] > 1.75;
    }

    /** Where these two got to know each other: a real occasion if there was one, else an everyday place. */
    Event meeting(Person p, Person q) {
        Event shared = v.sharedBy(p, q);
        if (shared != null && v.today - shared.day < 240 && r.chance(0.5)) return shared;
        int m = Cal.month(v.today), year = v.year();
        List<String[]> places = new ArrayList<>();
        if (v.has("spring") && year < 1968) places.add(new String[]{"spring", "at the spring, waiting for a bucket to fill"});
        if (v.has("mill") && year < 1958) places.add(new String[]{"mill", "in the queue at the mill"});
        if (v.has("church")) places.add(new String[]{"church", "on the wall outside the church"});
        if (v.has("bridge")) places.add(new String[]{"bridge", "on the bridge, where one of them had to step aside"});
        if (v.has("school") && p.exactAge(v.today) < 25 && year < 1985) places.add(new String[]{"school", "on the same school bench"});
        if (m >= 6 && m <= 8) places.add(new String[]{"barley", "at the mowing"});
        if (m >= 11 || m <= 2) places.add(new String[]{"pass", "at the winter spinning, with the pass closed"});
        if (v.has("road") && year < 2000) places.add(new String[]{"road", "at the bus stop"});
        if (v.has("television") && year < 1995) places.add(new String[]{"television", "in front of the only television"});
        if (v.has("signal")) places.add(new String[]{"signal", "at the grave where the telephones work"});
        places.add(new String[]{"stopped", "over the fence"});
        String[] c = r.pick(places);
        return v.log(Kind.MET, List.of(p, q), v.since(c[0])).what(c[1]);
    }

    private int coolFrom;

    /** Feelings fade a little every week; a slice of the pairs is visited each time. */
    private void cool() {
        if (++coolFrom % 13 != 0) return;
        v.ties.values().removeIf(t -> {
            // Two people who are both under the ground, or gone, keep whatever they had.
            if (t.settled) return false;
            t.settled = (t.a.dead() || t.a.goneForGood) && (t.b.dead() || t.b.goneForGood) && (t.friends || t.inLove || t.kum);
            t.flame *= t.refused ? 0.985 : 0.93;
            boolean drop = t.a.dead() && t.b.dead() || Math.abs(t.warmth) < 1.5 && t.flame < 1 && !t.friends && !t.inLove && !t.kum;
            if (drop) {
                t.a.ties.remove(t);
                t.b.ties.remove(t);
            }
            return drop;
        });
    }

    static double clamp(double x) {
        return Math.max(-100, Math.min(100, x));
    }
}
