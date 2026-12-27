package zanoc;

/** Everything known about one person or one house in one village, for reading by eye. */
final class Probe {
    private Probe() {
    }

    public static void main(String[] args) throws Exception {
        Village v = new Village(Long.parseLong(args[0]), new Sites(Terrain.load(Main.CACHE)), new Climate()).run();
        for (int i = 1; i < args.length; i++) {
            if (args[i].startsWith("h")) {
                House h = v.houses.get(Integer.parseInt(args[i].substring(1)));
                System.out.println("house " + h.id + " " + h.state + " " + h.name + " household " + (h.household == null ? null : h.household.members + " " + h.household.clan));
                for (Event e : v.events) if (e.house == h) System.out.println("  " + Main.brief(e));
                for (Person p : v.people) for (int[] m : p.moves) if (m[1] == h.id) System.out.println("  in " + Cal.date(m[0]) + " " + p);
            } else {
                Person p = v.people.get(Integer.parseInt(args[i]));
                System.out.println(p + " born " + Cal.date(p.born) + (p.dead() ? " died " + Cal.date(p.died) : "") + " away=" + p.away + " missing=" + p.missing + " marks=" + p.marks);
                for (int[] m : p.moves) System.out.println("  " + Cal.date(m[0]) + " -> " + m[1]);
                for (Event e : v.events) if (e.who.contains(p)) System.out.println("  " + Main.brief(e));
            }
        }
    }
}
