package zanoc;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Looks for things that cannot have happened: the dead quarrelling, children older than their mothers, effects before causes. */
final class Check {
    private Check() {
    }

    /** Events that are allowed to mention somebody who is dead, away, or only remembered. */
    private static final Set<Kind> REMEMBERS = EnumSet.of(Kind.TREE_FELL, Kind.TREE_FELLED, Kind.SIGNAL, Kind.VERSE_LOST, Kind.LAMP_LIT, Kind.LAMP_PASSED,
            Kind.BOOK_PASSED, Kind.CRADLE_PASSED, Kind.NEWS_OF_DEATH, Kind.LETTER, Kind.MONEY, Kind.MISSING, Kind.RECORDING_HEARD, Kind.RETURNED, Kind.CAME_HOME,
            Kind.LEFT, Kind.MARRIED_OUT, Kind.CALLED_UP, Kind.EXILE, Kind.TEACHER_LEFT, Kind.DEATH, Kind.KILLING, Kind.WIDOW_BACK, Kind.FOUNDLING, Kind.HOUSE_EMPTY, Kind.SWORN);

    public static void main(String[] args) throws Exception {
        long from = Long.parseLong(args[0]), to = Long.parseLong(args[1]);
        Terrain land = Terrain.load(Main.CACHE);
        Sites sites = new Sites(land);
        Climate sky = new Climate();
        Map<String, Integer> count = new TreeMap<>();
        Map<String, String> example = new TreeMap<>();
        for (long seed = from; seed < to; seed++) {
            Village v = new Village(seed, sites, sky).run();
            for (String[] f : faults(v)) {
                count.merge(f[0], 1, Integer::sum);
                example.putIfAbsent(f[0], "seed " + seed + ": " + f[1]);
            }
        }
        count.forEach((k, n) -> System.out.println(n + "\t" + k + "\t" + example.get(k)));
        System.out.println(count.isEmpty() ? "Nothing impossible happened." : count.size() + " kinds of impossible thing");
    }

    static List<String[]> faults(Village v) {
        List<String[]> out = new java.util.ArrayList<>();
        int before = 0;
        for (Event e : v.events) {
            String s = Main.brief(e);
            if (e.day < before) out.add(new String[]{"out of order", s});
            before = e.day;
            for (Event b : e.because) if (b.day > e.day) out.add(new String[]{"cause after effect", s});
            for (Person p : e.who) {
                if (p.born > e.day && e.kind != Kind.MARRIAGE) out.add(new String[]{e.kind + " before birth", s});
                if (p.died < e.day && !REMEMBERS.contains(e.kind)) out.add(new String[]{e.kind + " after death", s});
                if (!REMEMBERS.contains(e.kind) && p.died >= e.day && !present(p, e.day)) out.add(new String[]{e.kind + " while away", s});
            }
            Person a = e.who(0), b = e.who(1);
            switch (e.kind) {
                case MARRIAGE, MARRIED_IN, ELOPEMENT, MARRIED_OUT -> {
                    for (Person p : e.who) if (p.exactAge(e.day) < 16) out.add(new String[]{e.kind + " too young", s});
                    if (b != null && a.sex == b.sex) out.add(new String[]{"odd couple", s});
                }
                case BIRTH -> {
                    double m = b.exactAge(e.day);
                    if (m < 16 || m > 48) out.add(new String[]{"mother aged " + (int) m, s});
                    if (b.died < e.day) out.add(new String[]{"born to a dead mother", s});
                    if (a.father != null && a.father.died < e.day - 300) out.add(new String[]{"father long dead", s});
                }
                case HOUSE_BUILT, MILL_BUILT, BRIDGE_BUILT, SPLIT, STILL, CLOCK, RADIO, TELEVISION -> {
                    if (a != null && a.exactAge(e.day) < 15) out.add(new String[]{e.kind + " by a child", s});
                }
                case QUARREL, BLOW, RECONCILED, HELP, LOVE -> {
                    if (a == b) out.add(new String[]{e.kind + " with oneself", s});
                    if (a != null && b != null && Math.min(a.exactAge(e.day), b.exactAge(e.day)) < 11) out.add(new String[]{e.kind + " with a child", s});
                }
                default -> {
                }
            }
            if (e.kind != Kind.BIRTH && e.because.size() > 1 && e.because.get(0) == e.because.get(1)) out.add(new String[]{"same cause twice", s});
        }
        for (Person p : v.people) {
            if (p.death != null && p.died != p.death.day && p.death.kind == Kind.DEATH) out.add(new String[]{"two deaths", p.toString()});
            if (p.unions.size() > 1) {
                for (int i = 1; i < p.unions.size(); i++) {
                    if (p.unions.get(i).from < p.unions.get(i - 1).to) out.add(new String[]{"married twice at once", p.toString()});
                }
            }
            if (!p.dead() && !p.goneForGood && !p.missing && p.home == null) out.add(new String[]{"alive and nowhere", p.toString() + " away=" + p.away});
            if (!p.dead() && !p.missing && p.exactAge(Cal.LAST) > 106) out.add(new String[]{"older than anybody", p + " born " + Cal.year(p.born) + " away=" + p.away + " missing=" + p.missing});
        }
        for (House h : v.houses) {
            if (h.state == House.State.LIVED) {
                boolean any = false;
                if (h.household != null) for (Person p : h.household.members) if (p.here()) any = true;
                if (!any && !h.name.equals("school")) out.add(new String[]{"lived in by nobody", "house " + h.id});
            }
        }
        return out;
    }

    /** Where the moves say somebody was. */
    static boolean present(Person p, int day) {
        int at = -1;
        for (int[] m : p.moves) if (m[0] <= day) at = m[1];
        if (at >= 0) return true;
        // Leaving and arriving on the same day counts as having been there.
        for (int[] m : p.moves) if (m[0] == day) return true;
        return false;
    }
}
