package zanoc;

import java.util.ArrayList;
import java.util.List;

/** The people who eat from one pot. */
final class Household {
    final int id;
    /** The name the house goes by. */
    String clan;
    House house;
    final List<Person> members = new ArrayList<>();
    double land;
    double stores = 1;
    int sheep = 6;
    Event origin;
    Event hungry;
    boolean wealthy;
    /** Last grown death in the house. */
    int mourning = -100000;
    int lastSale = -100000;
    /** Open quarrels, by the other house. */
    final java.util.Map<Household, Feud> feuds = new java.util.LinkedHashMap<>();

    Household(int id, String clan) {
        this.id = id;
        this.clan = clan;
    }

    int size() {
        return members.size();
    }

    /** Whoever speaks for the house: the eldest grown man who is home, or else the eldest woman. */
    Person head(int day) {
        Person best = null;
        for (Person p : members) {
            if (!p.here() || p.exactAge(day) < 17) continue;
            if (best == null || rank(p, day) > rank(best, day)) best = p;
        }
        return best;
    }

    private static double rank(Person p, int day) {
        double age = Math.min(74, p.exactAge(day));
        boolean leads = p.man() || p.is(Person.Mark.SWORN);
        return age + (leads ? 40 : 0);
    }

    int grown(int day) {
        int n = 0;
        for (Person p : members) if (p.here() && p.exactAge(day) >= 15 && p.exactAge(day) < 70) n++;
        return n;
    }

    @Override
    public String toString() {
        return "house of " + clan + "#" + id;
    }
}
