package zanoc;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Runs many villages and says which of them would be worth telling. Nothing is
 * changed in any of them; the only choice made here is which one to visit.
 */
final class Search {
    private Search() {
    }

    /** What was found in one village, and what it adds up to. */
    record Finding(long seed, double score, Map<String, Object> notes) {
        String line() {
            StringBuilder s = new StringBuilder(String.format("%.1f\t%d", score, seed));
            notes.forEach((k, x) -> s.append('\t').append(k).append('=').append(x));
            return s.toString();
        }
    }

    public static void main(String[] args) throws Exception {
        long from = Long.parseLong(args[0]), to = Long.parseLong(args[1]);
        int threads = args.length > 2 ? Integer.parseInt(args[2]) : 3;
        Path out = Path.of(args.length > 3 ? args[3] : "search.tsv");
        Terrain land = Terrain.load(Main.CACHE);
        Sites sites = new Sites(land);
        Climate sky = new Climate();
        AtomicLong next = new AtomicLong(from);
        List<Finding> best = new ArrayList<>();
        List<Thread> all = new ArrayList<>();
        try (PrintStream p = new PrintStream(Files.newOutputStream(out), true, StandardCharsets.UTF_8)) {
            for (int t = 0; t < threads; t++) {
                Thread th = new Thread(() -> {
                    long seed;
                    while ((seed = next.getAndIncrement()) < to) {
                        Finding f;
                        try {
                            f = judge(new Village(seed, sites, sky).run());
                        } catch (RuntimeException e) {
                            f = new Finding(seed, -99, Map.of("error", e.toString()));
                        }
                        synchronized (best) {
                            best.add(f);
                            if (f.score > 30 || f.score == -99) p.println(f.line());
                        }
                    }
                });
                th.start();
                all.add(th);
            }
            for (Thread th : all) th.join();
        }
        best.sort((a, b) -> Double.compare(b.score, a.score));
        for (int i = 0; i < Math.min(15, best.size()); i++) System.out.println(best.get(i).line());
        System.out.println(best.size() + " villages, " + best.stream().filter(f -> f.score > 30).count() + " worth a second look");
    }

    static Finding judge(Village v) {
        Map<String, Object> n = new TreeMap<>();
        double s = 0;
        int total = v.people.size();
        n.put("people", total);
        s += total < 520 ? -(520 - total) / 12.0 : total > 720 ? -(total - 720) / 12.0 : 4;
        if (v.ended >= 0) return new Finding(v.seed, -50, Map.of("ended", Cal.year(v.ended)));

        int tonight = v.here().size();
        n.put("tonight", tonight);
        s += tonight >= 4 && tonight <= 8 ? 6 : tonight == 3 || tonight <= 11 && tonight > 8 ? 2 : -8;

        // The child in the last scene.
        Event last = v.since("lastborn");
        Person baby = last == null ? null : last.who(0);
        boolean born = baby != null && baby.here();
        s += born ? 14 : -20;
        n.put("baby", born ? baby.name + (baby.is(Person.Mark.FORELOCK) ? "*" : "") : "none");

        Map<Kind, Integer> k = new HashMap<>();
        for (Event e : v.events) k.merge(e.kind, 1, Integer::sum);

        // The lamp.
        Thing lamp = v.thing("lamp");
        if (lamp == null || lamp.lost || lamp.keeper == null) {
            s -= 25;
            n.put("lamp", "out");
        } else {
            Event lit = v.since("lamp");
            int y = lit.year();
            int passed = k.getOrDefault(Kind.LAMP_PASSED, 0);
            n.put("lamp", y + "/" + passed);
            s += y < 1800 ? 10 : y < 1860 ? 9 : y < 1880 ? 6 : 0;
            s += Math.min(6, passed * 0.6);
            Person keeper = lamp.keeper;
            double age = keeper.exactAge(v.today);
            n.put("keeper", keeper.name + "_" + keeper.surname + "," + (int) age);
            s += age > 72 ? 6 : age > 60 ? 3 : 0;
            if (!keeper.man()) s += 1.5;
            if (born && keeper.home == baby.home) s -= 3;
        }

        // The song.
        if (born) {
            Person sings = baby.mother;
            if (sings.song != null) {
                List<String> verses = sings.song.verses;
                n.put("song", String.join("+", verses));
                if (verses.contains("cow")) s += 5;
                if (verses.contains("quiet")) s += 8;
                s += Math.min(5, verses.size());
                if (verses.size() > 8) s -= verses.size() - 8;
            }
            s += Math.min(4, 2.5 * k.getOrDefault(Kind.VERSE_RETURNED, 0));
            n.put("returned", k.getOrDefault(Kind.VERSE_RETURNED, 0));
        }

        // Who the child goes back to.
        Event heard = v.since("heard");
        if (born && heard != null) {
            Person root = heard.who(1);
            Set<Person> up = new HashSet<>();
            climb(root, up);
            Event col = v.since("collector");
            Person singer = col == null ? null : col.who(0);
            if (singer != null && up.contains(singer)) {
                s += 9;
                n.put("singer", "ancestor");
            } else if (singer != null && v.kinship(root, singer) > 0.3) {
                s += 3;
                n.put("singer", "kin");
            }
            Event lit = v.since("lamp");
            if (lit != null && lit.who(1) != null && up.contains(lit.who(1))) {
                s += 7;
                n.put("missing", "ancestor");
            } else if (lit != null && up.contains(lit.who(0))) {
                s += 5;
                n.put("missing", "lamp lighter is ancestor");
            }
            int founders = 0;
            for (Person p : up) if (p.arrival != null && p.arrival.kind == Kind.STOPPED || p.birth != null && p.birth.year() == 1726) founders++;
            n.put("founders", founders);
            s += Math.min(4, founders * 0.4);
            if (baby.is(Person.Mark.FORELOCK)) s += 6;
            n.put("root", root.name + "_" + root.clan);
        }

        // The stone.
        int moves = k.getOrDefault(Kind.STONE_MOVED, 0);
        n.put("stone", moves + (v.has("stoneSettled") ? "s" + v.keepsakes.stoneAt : ""));
        s += Math.min(5, moves * 0.3);
        if (v.has("stoneSettled")) s += 6;

        if (v.has("bellFound")) {
            s += 6;
            n.put("bell", v.since("bellFound").year() + " " + v.since("bellFound").what);
        }
        for (Person p : v.people) {
            if (p.clan.equals("Nahod") && p.origin == null && p.birth == null && !p.children.isEmpty()) {
                s += 3;
                n.put("foundling", p.name + "/" + p.children.size());
            }
        }
        int companions = k.getOrDefault(Kind.COMPANIONS, 0), elope = k.getOrDefault(Kind.ELOPEMENT, 0), kill = k.getOrDefault(Kind.KILLING, 0), sworn = k.getOrDefault(Kind.SWORN, 0);
        n.put("cesk", companions + "/" + elope + "/" + sworn + "/" + kill);
        s += Math.min(3, companions * 2) + Math.min(4, elope) + Math.min(3, sworn * 2);
        s += kill == 0 ? 0 : kill == 1 ? 3 : kill == 2 ? 1 : -4;
        boolean late = false, blood = false;
        for (Event e : v.events) {
            if (e.kind == Kind.CAME_HOME && e.what.equals("late")) late = true;
            if (e.kind == Kind.GODFATHER_PEACE && e.what.equals("blood")) blood = true;
        }
        if (late) {
            s += 3;
            n.put("late", "yes");
        }
        if (kill > 0 && blood) s += 3;

        // Names: no one family should swallow the rest.
        Map<String, Integer> clans = new HashMap<>();
        int bornHere = 0;
        for (Person p : v.people) {
            if (p.origin == null) {
                clans.merge(p.clan, 1, Integer::sum);
                bornHere++;
            }
        }
        int top = 0;
        for (int c : clans.values()) top = Math.max(top, c);
        double share = top / (double) Math.max(1, bornHere);
        n.put("top", Math.round(share * 100));
        s -= Math.max(0, share - 0.27) * 45;
        int old = 0;
        for (String f : List.of("Kremenović", "Javorac", "Tmušić", "Vrelić")) if (v.census[270] > 0 && clans.getOrDefault(f, 0) > 25) old++;
        s += old * 1.5;
        Set<String> now = new HashSet<>();
        for (Person p : v.here()) now.add(p.clan);
        boolean founding = now.contains("Kremenović") || now.contains("Javorac") || now.contains("Tmušić") || now.contains("Vrelić");
        s += founding ? 4 : 0;
        n.put("names", String.join(",", now));

        // The first child of the place.
        Person firstborn = null;
        for (Person p : v.people) if (p.birth != null && p.birth.weight >= 10 && p.birth.year() == 1726) firstborn = p;
        if (firstborn != null) {
            int age = firstborn.dead() ? firstborn.age(firstborn.died) : -1;
            n.put("first", firstborn.name + "," + age);
            s += age > 75 ? 5 : age > 55 ? 3 : age < 15 ? -5 : 0;
        }
        Event photo = v.since("photograph");
        if (photo != null) n.put("photo", photo.who.size());
        s += photo != null && photo.who.size() >= 60 && photo.who.size() <= 115 ? 2 : 0;
        return new Finding(v.seed, s, n);
    }

    static void climb(Person p, Set<Person> seen) {
        if (p == null || !seen.add(p)) return;
        climb(p.mother, seen);
        climb(p.father, seen);
    }
}
