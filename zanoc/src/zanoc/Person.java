package zanoc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

/** Someone who was, at some point, in Zanoć. */
final class Person {
    static final int NEVER = Integer.MAX_VALUE;

    enum Sex {F, M}

    /** Things about a person that a neighbour would mention first. */
    enum Mark {FORELOCK, DEAF, LEFT_HANDED, LIMP, ONE_EYED, SCARRED, SILENT, LONG_LIVED, TWIN, FOUNDLING, SWORN, LITERATE, BLIND}

    final int id;
    String name;
    final Sex sex;
    /** The name they were born under, and the one they answer to now. */
    final String clan;
    String surname;
    final int born;
    int died = NEVER;
    Person mother, father;
    /** Who actually fathered them. Almost always the same as father. */
    Person sire;
    final Genome genome;
    /** Where they came from; null for those born here. */
    String origin;
    Household home;
    /** Where they are when not here; null when here. */
    String away;
    int awaySince;
    boolean goneForGood, missing;
    final List<Union> unions = new ArrayList<>(1);
    Union union;
    final List<Person> children = new ArrayList<>();
    Event birth, death, arrival, departure, craftEvent;
    String craft = "";
    String nick = "";
    Song song;
    final EnumSet<Mark> marks = EnumSet.noneOf(Mark.class);
    Person godparent;
    double health = 1;
    double hazard;
    int due = NEVER;
    Person expectingBy;
    boolean expectingTwins;
    int lastChildDay = -100000;
    final EnumSet<Sickness> immune = EnumSet.noneOf(Sickness.class);
    final List<Event> memory = new ArrayList<>();
    /** {day, house id}; -1 when away or dead. */
    final List<int[]> moves = new ArrayList<>();
    String cause = "";
    /** Everyone this person has dealings with. */
    final List<Tie> ties = new ArrayList<>();
    int friendships;
    /** Ancestors up to great-grandparents, themselves included, with the number of steps to each. */
    int[] kin = {};
    byte[] kinSteps = {};
    long kinMask;

    Person(int id, String name, Sex sex, String clan, int born, Genome genome) {
        this.id = id;
        this.name = name;
        this.sex = sex;
        this.clan = clan;
        this.surname = clan;
        this.born = born;
        this.genome = genome;
        if (genome.forelock()) marks.add(Mark.FORELOCK);
        if (genome.deaf()) marks.add(Mark.DEAF);
        if (genome.leftHanded()) marks.add(Mark.LEFT_HANDED);
    }

    /** Fills in the ancestor table once the parents are known. */
    void traceKin() {
        int[] ids = new int[15];
        byte[] steps = new byte[15];
        int n = climb(this, 0, ids, steps, 0);
        kin = java.util.Arrays.copyOf(ids, n);
        kinSteps = java.util.Arrays.copyOf(steps, n);
        kinMask = 0;
        for (int i = 0; i < n; i++) kinMask |= 1L << (kin[i] & 63);
    }

    private static int climb(Person p, int d, int[] ids, byte[] steps, int n) {
        if (p == null || d > 3) return n;
        ids[n] = p.id;
        steps[n++] = (byte) d;
        n = climb(p.mother, d + 1, ids, steps, n);
        return climb(p.father, d + 1, ids, steps, n);
    }

    boolean man() {
        return sex == Sex.M;
    }

    double trait(Gene g) {
        return genome.trait(g);
    }

    int age(int day) {
        return Cal.years(born, day);
    }

    /** Age in years as a fraction, cheap enough for daily use. */
    double exactAge(int day) {
        return (day - born) / 365.2425;
    }

    boolean dead() {
        return died != NEVER;
    }

    /** Alive and in the village today. */
    boolean here() {
        return !dead() && away == null && home != null;
    }

    boolean is(Mark m) {
        return marks.contains(m);
    }

    boolean married() {
        return union != null;
    }

    Person spouse() {
        return union == null ? null : union.other(this);
    }

    @Override
    public String toString() {
        return name + " " + surname + "#" + id;
    }
}
