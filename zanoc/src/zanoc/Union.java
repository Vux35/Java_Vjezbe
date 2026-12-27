package zanoc;

/** A marriage, or something that was one in all but the book. */
final class Union {
    final Person a, b;
    final int from;
    int to = Person.NEVER;
    final Event event;
    /** Where it started. */
    final Event met;

    Union(Person a, Person b, int from, Event event, Event met) {
        this.a = a;
        this.b = b;
        this.from = from;
        this.event = event;
        this.met = met;
    }

    Person other(Person p) {
        return p == a ? b : a;
    }
}
