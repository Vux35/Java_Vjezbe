package zanoc;

import java.util.ArrayList;
import java.util.List;

/** One thing that happened, and what it happened because of. */
final class Event {
    final int id;
    final int day;
    final Kind kind;
    /** The people involved, most involved first. */
    final List<Person> who;
    final List<Event> because = new ArrayList<>(2);
    /** Short free detail whose meaning depends on the kind. */
    String what = "";
    String where = "";
    double amount;
    House house;
    Thing thing;
    Spot spot;
    int weight;
    /** Known to the record but not to the village. */
    boolean secret;
    /** Which one of its sort it was, and how many there were in the end. Only the telling needs this. */
    int nth, outOf = 1;

    Event(int id, int day, Kind kind, List<Person> who) {
        this.id = id;
        this.day = day;
        this.kind = kind;
        this.who = List.copyOf(who);
        this.weight = kind.weight;
    }

    Event what(String s) {
        what = s;
        return this;
    }

    Event where(String s) {
        if (s == null) throw new IllegalArgumentException(kind + " " + who + " happened nowhere");
        where = s;
        return this;
    }

    Event amount(double a) {
        amount = a;
        return this;
    }

    Event house(House h) {
        house = h;
        return this;
    }

    Event thing(Thing t) {
        thing = t;
        if (t != null) t.history.add(this);
        return this;
    }

    Event spot(Spot s) {
        spot = s;
        return this;
    }

    Event weight(int w) {
        weight = w;
        return this;
    }

    Event secret() {
        secret = true;
        return this;
    }

    Person who(int i) {
        return i < who.size() ? who.get(i) : null;
    }

    int year() {
        return Cal.year(day);
    }

    @Override
    public String toString() {
        return Cal.date(day) + " " + kind + " " + who + (what.isEmpty() ? "" : " [" + what + "]");
    }
}
