package zanoc;

import java.util.ArrayList;
import java.util.List;

/**
 * The first evening and the first year. This part is told, not drawn: twenty-three
 * people, one cow, one cart, and a sequence of small reasons not to leave yet.
 */
final class Founding {
    private final Village v;
    private final Rng r;

    Founding(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "founding");
    }

    private Person person(String name, Person.Sex sex, String clan, int age, Person mother, Person father) {
        int born = Cal.of(1726 - age, 1, 1) + r.below(120) - 5;
        Genome g = mother != null && father != null ? Genome.child(mother.genome, father.genome, r) : Genome.stranger(r);
        Person p = v.add(name, sex, clan, born, g);
        p.origin = "the road";
        p.mother = mother;
        p.father = father;
        p.sire = father;
        if (mother != null) mother.children.add(p);
        if (father != null) father.children.add(p);
        return p;
    }

    private Union wed(Person man, Person woman) {
        Union u = new Union(man, woman, Math.max(man.born, woman.born) + 19 * 365, null, null);
        man.unions.add(u);
        woman.unions.add(u);
        man.union = u;
        woman.union = u;
        woman.surname = man.clan;
        return u;
    }

    void settle() {
        final Person.Sex m = Person.Sex.M, f = Person.Sex.F;
        // Flint: stonecutters. Radule walks with a limp, which will matter.
        Person radule = person("Radule", m, "Kremenović", 47, null, null);
        Person krstinja = person("Krstinja", f, "Bukvić", 44, null, null);
        radule.marks.add(Person.Mark.LIMP);
        wed(radule, krstinja);
        Person vuk = person("Vuk", m, "Kremenović", 23, krstinja, radule);
        Person jela = person("Jela", f, "Drenić", 20, null, null);
        wed(vuk, jela);
        Person mara = person("Mara", f, "Kremenović", 17, krstinja, radule);
        Person todor = person("Todor", m, "Kremenović", 15, krstinja, radule);
        Person milutin = person("Milutin", m, "Kremenović", 9, krstinja, radule);
        // Maple: cart-makers. The cart is theirs. So is the oldest person on the road.
        Person perunika = person("Perunika", f, "Vidrić", 66, null, null);
        Person ilija = person("Ilija", m, "Javorac", 38, null, null);
        ilija.mother = perunika;
        perunika.children.add(ilija);
        perunika.surname = "Javorac";
        Person andja = person("Anđa", f, "Klenić", 34, null, null);
        wed(ilija, andja);
        Person jovana = person("Jovana", f, "Javorac", 14, andja, ilija);
        Person luka = person("Luka", m, "Javorac", 12, andja, ilija);
        Person simo = person("Simo", m, "Javorac", 6, andja, ilija);
        Person neda = person("Neda", f, "Javorac", 3, andja, ilija);
        // Gloom: a widower's house, two mules, packed and ready every morning.
        Person obrad = person("Obrad", m, "Tmušić", 52, null, null);
        Person mijat = person("Mijat", m, "Tmušić", 40, null, null);
        Person savo = person("Savo", m, "Tmušić", 24, null, null);
        Person joka = person("Joka", f, "Tmušić", 21, null, null);
        Person krsto = person("Krsto", m, "Tmušić", 19, null, null);
        for (Person c : List.of(savo, joka, krsto)) {
            c.father = obrad;
            c.sire = obrad;
            obrad.children.add(c);
        }
        // Spring: a widow since Lent, four mouths and a cow.
        Person gorde = person("Gorde", f, "Planić", 36, null, null);
        gorde.surname = "Vrelić";
        Person marko = person("Marko", m, "Vrelić", 17, null, null);
        Person cvijeta = person("Cvijeta", f, "Vrelić", 13, null, null);
        Person novica = person("Novica", m, "Vrelić", 8, null, null);
        for (Person c : List.of(marko, cvijeta, novica)) {
            c.mother = gorde;
            gorde.children.add(c);
        }
        rig(radule, krstinja, ilija, obrad, List.of(savo, joka, krsto), gorde, List.of(marko, cvijeta, novica));

        for (Person p : v.people) p.traceKin();

        // ---- the evening of 4 May 1726
        List<Person> all = new ArrayList<>(v.people);
        Event cow = v.set("cow", v.log(Kind.COW, List.of(gorde)));
        Event stop = v.set("stopped", v.log(Kind.STOPPED, all, cow));
        for (Person p : all) p.arrival = stop;
        v.gather(stop, all);
        v.addSpot("cow", "Šarin Leg", v.sites.cowX, v.sites.cowY, cow);

        v.today = Cal.FIRST;
        String[] clans = {"Kremenović", "Javorac", "Tmušić", "Vrelić"};
        List<List<Person>> groups = List.of(List.of(radule, krstinja, vuk, jela, mara, todor, milutin),
                List.of(ilija, perunika, andja, jovana, luka, simo, neda), List.of(obrad, mijat, savo, joka, krsto),
                List.of(gorde, marko, cvijeta, novica));
        List<Household> homes = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            Household h = v.household(clans[i]);
            h.land = 13 - i;
            h.stores = 0.5;
            homes.add(h);
        }
        // They sleep around the cow. Camp sites become houses over the summer.
        for (int i = 0; i < 4; i++) {
            Household h = homes.get(i);
            Sites.Site s = v.hearths.campSite(i);
            House house = new House(v.houses.size(), s.x(), s.y(), v.today);
            v.houses.add(house);
            house.origin = stop;
            house.household = h;
            h.house = house;
            h.origin = stop;
            for (Person p : groups.get(i)) v.enter(p, h);
        }

        // That same night, Jela.
        v.today = Cal.FIRST;
        jela.expectingBy = vuk;
        Person stana = v.families.deliver(jela, "Stana", stop, cow);
        stana.birth.weight(10);
        v.set("firstborn", stana.birth);
        v.lullaby.first(jela, perunika, stana, cow);

        v.today = Cal.FIRST + 1;
        Event spring = v.set("spring", v.log(Kind.SPRING_FOUND, List.of(novica), stop));
        v.addSpot("spring", "Šarino vrelo", v.sites.cowX + 26, v.sites.cowY + 34, spring);
        Event stone = v.set("stone", v.log(Kind.STONE_SET, List.of(radule, obrad), stop));
        Thing boundary = v.addThing("stone", "the boundary stone");
        stone.thing(boundary);
        v.keepsakes.placeStone(homes.get(0), homes.get(2));

        v.today = Cal.FIRST;
        v.at(Cal.of(1726, 5, 15), () -> v.set("barley", v.log(Kind.BARLEY, List.of(andja, ilija, radule), stana.birth, cow)));
        v.at(Cal.of(1726, 5, 24), () -> {
            Event cart = v.set("cart", v.log(Kind.CART_BROKEN, List.of(ilija, jela, stana), stana.birth, v.since("barley")));
            Thing cradle = v.addThing("cradle", "the cradle");
            cart.thing(cradle);
            cradle.give(jela, v.today);
        });

        for (int i = 0; i < 4; i++) {
            int n = i;
            Household h = homes.get(i);
            v.hearths.shade(h.house);
            v.at(Cal.of(1726, 6, 20) + i * 17, () -> {
                Event built = v.log(Kind.HOUSE_BUILT, groups.get(n).subList(0, 1), n == 3 ? cow : v.since("barley"), n == 0 ? stana.birth : v.since("cart"));
                built.house(h.house).weight(7);
                h.house.origin = built;
                h.house.become(House.State.LIVED, v.today);
            });
        }

        int[] dark = v.sites.dark;
        int solstice = Cal.of(1726, 12, 21);
        v.at(solstice + dark[0] + 1, () -> v.set("sun", v.log(Kind.SUN_GONE, v.here(), v.since("cow"))));
        v.at(Cal.of(1726, 12, 3), () -> v.set("pass", v.log(Kind.PASS_CLOSED, v.here(), v.since("barley"))));
        v.at(solstice + dark[1], () -> v.set("sunback", v.log(Kind.SUN_BACK, v.here(), v.since("sun"))));

        v.commons.begin();
        v.keepsakes.begin(gorde);
        v.outside.begin();
    }

    /** The few inherited things that have to be on the cart for the story to be possible at all. */
    private void rig(Person radule, Person krstinja, Person ilija, Person obrad, List<Person> tmusic, Person gorde, List<Person> vrelic) {
        int fore = Gene.FORELOCK.ordinal(), deaf = Gene.DEAF.ordinal(), red = Gene.RED_HAIR.ordinal();
        obrad.genome.mothers[fore] = 1;
        obrad.marks.add(Person.Mark.FORELOCK);
        // Obrad's children were made without a mother on the record; give each a fair draw from him.
        for (Person c : tmusic) {
            Genome g = Genome.child(Genome.stranger(r), obrad.genome, r);
            copy(g, c);
        }
        ilija.genome.mothers[deaf] = 1;
        for (Person c : ilija.children) if (r.chance(0.5)) c.genome.fathers[deaf] = 1;
        gorde.genome.mothers[deaf] = 1;
        for (Person c : vrelic) {
            Genome g = Genome.child(gorde.genome, Genome.stranger(r), r);
            copy(g, c);
        }
        krstinja.genome.fathers[red] = 1;
        for (Person c : krstinja.children) if (r.chance(0.5)) c.genome.mothers[red] = 1;
    }

    private void copy(Genome from, Person to) {
        System.arraycopy(from.mothers, 0, to.genome.mothers, 0, from.mothers.length);
        System.arraycopy(from.fathers, 0, to.genome.fathers, 0, from.fathers.length);
        System.arraycopy(from.chance, 0, to.genome.chance, 0, from.chance.length);
        to.marks.clear();
        if (to.genome.forelock()) to.marks.add(Person.Mark.FORELOCK);
        if (to.genome.deaf()) to.marks.add(Person.Mark.DEAF);
        if (to.genome.leftHanded()) to.marks.add(Person.Mark.LEFT_HANDED);
    }
}
