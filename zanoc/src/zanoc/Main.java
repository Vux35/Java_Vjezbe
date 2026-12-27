package zanoc;

import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;

/** Runs one village and says what became of it. */
final class Main {
    static final Path CACHE = Path.of(System.getProperty("terrain", System.getProperty("java.io.tmpdir") + "/zanoc-terrain.bin"));

    public static void main(String[] args) throws Exception {
        long seed = args.length > 0 ? Long.parseLong(args[0]) : 1726;
        int minWeight = args.length > 1 ? Integer.parseInt(args[1]) : 99;
        Village v = new Village(seed, new Sites(Terrain.load(CACHE)), new Climate()).run();
        report(v);
        boolean plain = args.length > 2;
        for (Event e : v.events) {
            if (e.weight < minWeight) continue;
            System.out.println(plain ? Cal.date(e.day) + "  " + strip(Telling.tell(e)) : brief(e));
        }
    }

    static void report(Village v) {
        int infants = 0, born = 0, old = 0, in = 0;
        double ages = 0;
        int adults = 0;
        for (Person p : v.people) {
            if (p.origin == null) born++;
            else in++;
            if (p.dead() && p.death != null && p.death.kind == Kind.DEATH) {
                double a = p.exactAge(p.died);
                if (a < 5) infants++;
                if (a >= 20) {
                    adults++;
                    ages += a;
                }
                if (a > 85) old++;
            }
        }
        System.out.printf("seed %d: %d people (%d born here, %d came), %d events, %d houses, tonight %d, ended %s; died under five %.0f%%, mean adult age at death %.0f, past 85: %d%n",
                v.seed, v.people.size(), born, in, v.events.size(), v.houses.size(), v.here().size(), v.ended < 0 ? "no" : Cal.text(v.ended),
                100.0 * infants / born, ages / Math.max(1, adults), old);
        StringBuilder s = new StringBuilder("population");
        for (int y = 1726; y <= 2026; y += 10) s.append(' ').append(v.census[y - 1726]);
        System.out.println(s);
        Map<Kind, Integer> n = new EnumMap<>(Kind.class);
        for (Event e : v.events) n.merge(e.kind, 1, Integer::sum);
        System.out.println(n);
    }

    /** Turns [name|12] into name. */
    static String strip(String s) {
        return s.replaceAll("\\[([^|\\]]*)\\|\\d+\\]", "$1");
    }

    static String brief(Event e) {
        StringBuilder s = new StringBuilder("#" + e.id + " " + Cal.date(e.day) + " " + e.kind + " ");
        if (e.who.size() > 6) s.append(e.who.size()).append(" people");
        else s.append(e.who);
        if (!e.what.isEmpty()) s.append(" what=").append(e.what);
        if (!e.where.isEmpty()) s.append(" where=").append(e.where);
        if (e.amount != 0) s.append(" n=").append(Math.round(e.amount * 10) / 10.0);
        if (!e.because.isEmpty()) {
            s.append("  <=");
            for (Event b : e.because) s.append(" #").append(b.id).append(' ').append(b.kind);
        }
        return s.toString();
    }
}
