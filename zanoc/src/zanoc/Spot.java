package zanoc;

/** A place with a name, and the event that made it one. */
final class Spot {
    final int id;
    final String key;
    String name;
    double x, y;
    final int from;
    int to = Person.NEVER;
    Event origin;

    Spot(int id, String key, String name, double x, double y, int from, Event origin) {
        this.id = id;
        this.key = key;
        this.name = name;
        this.x = x;
        this.y = y;
        this.from = from;
        this.origin = origin;
    }
}
