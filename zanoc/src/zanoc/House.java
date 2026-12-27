package zanoc;

import java.util.ArrayList;
import java.util.List;

/** A building with a history: built, lived in, emptied, fallen in, sometimes opened again. */
final class House {
    enum State {BUILT, LIVED, EMPTY, ROOFLESS, WALLS, BURNT, BURIED, SEASONAL}

    final int id;
    final double x, y;
    final int built;
    Event origin;
    String name = "";
    /** {day, state ordinal} */
    final List<int[]> states = new ArrayList<>();
    Household household;
    State state = State.BUILT;
    int emptySince = Person.NEVER;
    Event emptied;
    /** Days from the solstice on which the sun leaves and returns; null if it never leaves. */
    int[] dark;
    double land = 1;

    House(int id, double x, double y, int built) {
        this.id = id;
        this.x = x;
        this.y = y;
        this.built = built;
        states.add(new int[]{built, State.BUILT.ordinal()});
    }

    void become(State s, int day) {
        state = s;
        states.add(new int[]{day, s.ordinal()});
    }

    double distance(House o) {
        return Math.hypot(x - o.x, y - o.y);
    }
}
