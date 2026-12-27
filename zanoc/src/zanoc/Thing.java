package zanoc;

import java.util.ArrayList;
import java.util.List;

/** An object that outlives the people who hold it. */
final class Thing {
    final int id;
    final String key;
    final String name;
    Person keeper;
    Household at;
    boolean lost;
    final List<Event> history = new ArrayList<>();
    /** {day, person id} each time it changed hands. */
    final List<int[]> keepers = new ArrayList<>();

    Thing(int id, String key, String name) {
        this.id = id;
        this.key = key;
        this.name = name;
    }

    void give(Person p, int day) {
        keeper = p;
        at = p == null ? null : p.home;
        keepers.add(new int[]{day, p == null ? -1 : p.id});
    }

    Event last() {
        return history.isEmpty() ? null : history.get(history.size() - 1);
    }
}
