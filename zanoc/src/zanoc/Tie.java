package zanoc;

/** What two people are to each other. */
final class Tie {
    final Person a, b;
    /** From -100 to 100. */
    double warmth;
    /** From 0 to 100. */
    double flame;
    boolean friends, inLove, refused, kum, settled;
    /** The last thing they were both at. */
    Event shared;
    /** What made them what they are now. */
    Event turned;
    Event love;

    Tie(Person a, Person b) {
        this.a = a;
        this.b = b;
    }

    Person other(Person p) {
        return p == a ? b : a;
    }
}
