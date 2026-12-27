package zanoc;

/** A tree somebody planted for a reason. */
final class Tree {
    final int id;
    final String species;
    final double x, y;
    final int planted;
    int ended = Person.NEVER;
    final Event origin;
    Event end;
    final Person forWhom;

    Tree(int id, String species, double x, double y, int planted, Event origin, Person forWhom) {
        this.id = id;
        this.species = species;
        this.x = x;
        this.y = y;
        this.planted = planted;
        this.origin = origin;
        this.forWhom = forWhom;
    }
}
