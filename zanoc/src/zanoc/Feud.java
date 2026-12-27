package zanoc;

import java.util.ArrayList;
import java.util.List;

/** Two houses that are not on speaking terms. */
final class Feud {
    final Household a, b;
    /** From 0 to 100. Above 45 they do not greet each other. */
    double heat;
    final Event origin;
    final List<Event> steps = new ArrayList<>();
    boolean blood;
    int ended = Person.NEVER;

    Feud(Household a, Household b, double heat, Event origin) {
        this.a = a;
        this.b = b;
        this.heat = heat;
        this.origin = origin;
        steps.add(origin);
    }

    Event last() {
        return steps.get(steps.size() - 1);
    }

    Household other(Household h) {
        return h == a ? b : a;
    }
}
