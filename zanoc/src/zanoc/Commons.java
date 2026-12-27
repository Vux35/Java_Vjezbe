package zanoc;

import java.util.ArrayList;
import java.util.List;

/** What belongs to nobody and so to everyone: the graves, the church, the bell, the mill, the bridge, the school. */
final class Commons {
    private final Village v;
    private final Rng r;
    private int graves, bellKnowers;
    private List<Person> buriers = List.of();
    private Person priest, teacher;
    private int teacherUntil;

    Commons(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "commons");
    }

    void begin() {
        int mill = Cal.of(1731 + r.below(9), 6, 10) + r.below(80);
        v.at(mill, () -> buildMill(v.since("hunger") != null ? v.since("hunger") : v.since("barley")));
        v.at(Cal.of(1734 + r.below(12), 7, 1) + r.below(60), () -> buildBridge(v.since("mill") != null ? v.since("mill") : v.since("stopped")));
        int church = Cal.of(1746 + r.below(18), 5, 20) + r.below(90);
        v.at(church, this::buildChurch);
        v.at(Cal.of(1789 + r.below(10), 4, 10) + r.below(40), this::potatoes);
        v.at(Cal.of(1816, 7, 14), () -> v.set("noSummer", v.log(Kind.NO_SUMMER, v.here())));
        v.at(Cal.of(1893 + r.below(12), 9, 10), this::openSchool);
        v.at(Cal.of(1919, 1, 28), () -> v.log(Kind.CALENDAR, v.here()));
        v.at(Cal.of(1979, 4, 15), this::earthquake);
        for (Sky.Wonder w : Sky.WONDERS) {
            v.at(w.from() + (w.to() - w.from()) / 3, () -> {
                if (v.here().size() < 2) return;
                List<Person> saw = new ArrayList<>();
                for (Person p : v.here()) if (p.exactAge(v.today) > 5) saw.add(p);
                Person first = r.weighted(saw, p -> Math.exp(p.trait(Gene.RESTLESS)));
                if (first != null) v.set("wonder", v.log(Kind.WONDER, List.of(first)).what(w.name()).where(w.kind()));
            });
        }
        for (int y = 1950; y <= 1994; y++) {
            int year = y;
            v.at(Cal.of(y, 6, 20), () -> {
                if (v.has("school") && !v.has("schoolClosed") && pupils() < (year < 1968 ? 2 : 3)) closeSchool();
            });
        }
    }

    // ---- graves and their names -------------------------------------------

    void bury(Person p, Event e) {
        graves++;
        if (graves == 1) {
            v.addSpot("graves", "the graveyard", v.sites.graveX - 16, v.sites.graveY + 4, e);
            v.set("graves", e);
            e.weight(8);
        }
    }

    int graves() {
        return graves;
    }

    void nameAfter(Person p, String kind, Event e) {
        if (r.chance(0.55) || v.today < 0) return;
        double[] at = placeFor(kind);
        if (at == null) return;
        String name = switch (kind) {
            case "fall" -> possessive(p) + (r.chance(0.5) ? " Skok" : " Kam");
            case "hay" -> possessive(p) + " Strana";
            case "frost" -> possessive(p) + (r.chance(0.5) ? " Krst" : " Zastanak");
            default -> possessive(p) + " Gaz";
        };
        v.addSpot("name", name, at[0], at[1], e);
        e.spot = v.spots.get(v.spots.size() - 1);
    }

    /** Jovan's, Mara's, Ilija's: how a place takes a person's name. */
    static String possessive(Person p) {
        String n = p.name;
        char last = n.charAt(n.length() - 1);
        if (last == 'a' || last == 'e') return n.substring(0, n.length() - 1) + "in";
        if (last == 'o') return n.substring(0, n.length() - 1) + "ov";
        if (last == 'j' || last == 'š' || last == 'ž' || last == 'ć' || last == 'č' || last == 'đ') return n + "ev";
        return n + "ov";
    }

    private double[] placeFor(String kind) {
        for (int i = 0; i < 400; i++) {
            double x = r.range(400, 2100), y = kind.equals("ford") ? Terrain.axis(x) + r.range(-30, 30) : r.range(1150, 2100);
            int k = Terrain.cell(x, y);
            double deg = Math.toDegrees(v.land.slope[k]);
            boolean fits = switch (kind) {
                case "fall" -> deg > 38;
                case "hay" -> deg > 24 && deg < 36;
                case "ford" -> v.land.toWater[k] < 12;
                default -> x < 700 && deg < 28;
            };
            if (!fits) continue;
            boolean clear = true;
            for (Spot s : v.spots) if (s.key.equals("name") && Math.hypot(s.x - x, s.y - y) < 110) clear = false;
            if (clear) return new double[]{x, y};
        }
        return null;
    }

    // ---- building ----------------------------------------------------------

    private Person skilled(String craft, Gene g) {
        List<Person> pool = new ArrayList<>();
        for (Person p : v.here()) if (p.man() && p.exactAge(v.today) > 20 && p.exactAge(v.today) < 66) pool.add(p);
        return r.weighted(pool, p -> Math.exp(p.trait(g) + (p.craft.equals(craft) ? 2 : 0)));
    }

    private void buildMill(Event why) {
        Person miller = skilled("carpenter", Gene.HANDS);
        if (miller == null) return;
        Event e = v.log(Kind.MILL_BUILT, List.of(miller), why);
        v.set("mill", e);
        if (v.spot("mill") == null) v.addSpot("mill", "the mill", v.sites.millX, v.sites.millY, e);
        miller.craft = "miller";
    }

    private void buildBridge(Event why) {
        Person p = skilled("mason", Gene.HANDS);
        if (p == null) return;
        Event e = v.log(Kind.BRIDGE_BUILT, List.of(p), why);
        v.set("bridge", e);
        if (v.spot("bridge") == null) v.addSpot("bridge", "the bridge", v.sites.millX + 34, v.sites.millY - 9, e);
    }

    private void buildChurch() {
        if (v.here().size() < 14) {
            v.in(900, this::buildChurch);
            return;
        }
        Event why = v.since("sickness") != null ? v.since("sickness") : v.since("graves");
        List<Person> who = new ArrayList<>();
        Person mason = skilled("mason", Gene.HANDS);
        if (mason != null) who.add(mason);
        Event e = v.log(Kind.CHURCH_BUILT, who, why, v.since("graves"));
        v.set("church", e);
        v.addSpot("church", "the church", v.sites.graveX, v.sites.graveY, e);
        v.in(r.between(300, 2600), this::priestComes);
        v.in(r.between(3 * 365, 26 * 365), this::hangBell);
    }

    private void hangBell() {
        if (v.has("bell") || v.here().size() < 12) return;
        List<Person> carriers = new ArrayList<>();
        for (Person p : v.here()) if (p.man() && p.exactAge(v.today) > 17 && p.exactAge(v.today) < 48) carriers.add(p);
        r.shuffle(carriers);
        while (carriers.size() > 6) carriers.remove(carriers.size() - 1);
        Event e = v.log(Kind.BELL_HUNG, carriers, v.since("church"));
        v.set("bell", e);
        Thing bell = v.addThing("bell", "the bell");
        e.thing(bell);
        v.in(r.between(25 * 365, 90 * 365), () -> {
            Event cold = v.since("winter");
            Event c = v.log(Kind.BELL_CRACKED, List.of(), cold != null && v.today - cold.day < 400 ? cold : null).thing(bell);
            v.in(r.between(300, 9 * 365), () -> {
                Person smith = skilled("smith", Gene.HANDS);
                Event money = v.since("money");
                v.log(Kind.BELL_RECAST, smith == null ? List.of() : List.of(smith), c, money).thing(bell);
            });
        });
        // Armies took bells for cannon. This one was in the ground before they arrived.
        v.at(Cal.of(1916, 2, 11) + r.below(40), () -> buryBell(bell));
    }

    private void buryBell(Thing bell) {
        List<Person> men = new ArrayList<>();
        for (Person p : v.here()) if (p.exactAge(v.today) > 15 && p.exactAge(v.today) < 78) men.add(p);
        r.shuffle(men);
        men.sort((a, b) -> Boolean.compare(b.man(), a.man()));
        buriers = new ArrayList<>(men.subList(0, Math.min(3, men.size())));
        if (buriers.isEmpty()) return;
        Event e = v.log(Kind.BELL_BURIED, buriers, v.since("war")).thing(bell);
        v.set("bellBuried", e);
        v.at(Cal.of(1919, 4, 20) + r.below(60), () -> {
            for (Person p : buriers) {
                if (!p.dead() && !p.goneForGood) {
                    v.log(Kind.BELL_DUG_UP, List.of(p), e).thing(bell);
                    return;
                }
            }
            bell.lost = true;
            v.set("bellLost", e);
            lookForBell(bell, e);
        });
    }

    /** All three who knew are dead. Now it is a matter of who digs where. */
    private void lookForBell(Thing bell, Event buried) {
        v.in(365, () -> {
            if (!bell.lost) return;
            boolean plough = r.chance(0.012) && v.year() > 1926;
            if (plough && !v.here().isEmpty()) {
                Person p = r.pick(v.here());
                findBell(bell, buried, p, null, "a plough");
            } else {
                lookForBell(bell, buried);
            }
        });
    }

    private void findBell(Thing bell, Event buried, Person p, Event because, String how) {
        bell.lost = false;
        v.set("bellFound", v.log(Kind.BELL_FOUND, p == null ? List.of() : List.of(p), because, buried).thing(bell).what(how));
    }

    private void priestComes() {
        if (v.year() > 1938) return;
        List<Person> locals = new ArrayList<>();
        for (Person p : v.here()) if (p.man() && p.exactAge(v.today) > 21 && p.exactAge(v.today) < 45 && p.trait(Gene.PIOUS) > 0.4) locals.add(p);
        Person p = r.weighted(locals, q -> Math.exp(q.trait(Gene.PIOUS)));
        Event why = priest != null && priest.death != null ? priest.death : v.since("church");
        if (p == null || r.chance(0.35)) {
            int born = v.today - r.between(27, 44) * 365;
            p = v.add(r.pick(Names.OLD_MEN), Person.Sex.M, r.pick(Names.TOWN_CLANS), born, Genome.stranger(r));
            p.origin = "Varoš";
            Household h = roomiest();
            if (h == null) return;
            Event e = v.log(Kind.PRIEST_CAME, List.of(p), why).what("stranger");
            p.arrival = e;
            v.enter(p, h);
            v.set("priest", e);
        } else {
            v.set("priest", v.log(Kind.PRIEST_CAME, List.of(p), why).what("local"));
        }
        p.craft = "priest";
        p.marks.add(Person.Mark.LITERATE);
        p.craftEvent = v.since("priest");
        priest = p;
        v.keepsakes.book(p, v.since("priest"));
        Person now = p;
        watchPriest(now);
    }

    private void watchPriest(Person p) {
        v.in(120, () -> {
            if (p.dead() || p.goneForGood) v.in(r.between(200, 3200), this::priestComes);
            else watchPriest(p);
        });
    }

    Household roomiest() {
        Household best = null;
        for (Household h : v.livedIn()) if (best == null || h.stores - 0.1 * h.size() > best.stores - 0.1 * best.size()) best = h;
        return best;
    }

    private void potatoes() {
        List<Person> pool = new ArrayList<>();
        for (Person p : v.here()) if (p.exactAge(v.today) > 18 && p.exactAge(v.today) < 60) pool.add(p);
        Person p = r.weighted(pool, q -> Math.exp(0.8 * q.trait(Gene.RESTLESS) + 0.4 * q.trait(Gene.BRAVE)));
        if (p == null) return;
        v.set("potatoes", v.log(Kind.POTATOES, List.of(p), v.since("hunger")));
    }

    // ---- school ------------------------------------------------------------

    int pupils() {
        int n = 0;
        for (Person p : v.here()) {
            double a = p.exactAge(v.today);
            if (a >= 7 && a < 12) n++;
        }
        return n;
    }

    private void openSchool() {
        if (v.has("school")) return;
        if (pupils() < 6) {
            if (v.year() < 1938) v.in(900, this::openSchool);
            return;
        }
        Event e = v.log(Kind.SCHOOL_OPENED, List.of(), v.since("money"), v.since("lamp"));
        v.set("school", e);
        v.addSpot("school", "the school", v.sites.schoolX, v.sites.schoolY, e);
        teacherComes(e);
        v.set("vaccine", v.log(Kind.VACCINE, teacher == null ? List.of() : List.of(teacher), e));
    }

    private void teacherComes(Event why) {
        if (v.has("schoolClosed")) return;
        int year = v.year();
        Person.Sex sex = r.chance(year < 1920 ? 0.3 : 0.6) ? Person.Sex.F : Person.Sex.M;
        int born = v.today - r.between(21, 31) * 365 - r.below(365);
        Person t = v.add(r.pick(Names.pool(sex, Cal.year(born), r)), sex, r.pick(Names.TOWN_CLANS), born, Genome.stranger(r));
        t.origin = "Varoš";
        t.craft = "teacher";
        t.marks.add(Person.Mark.LITERATE);
        Household h = v.household(t.clan);
        House building = v.houses.stream().filter(q -> q.name.equals("school")).findFirst().orElse(null);
        if (building == null) {
            building = new House(v.houses.size(), v.sites.schoolX, v.sites.schoolY, v.today);
            building.name = "school";
            building.origin = why;
            v.houses.add(building);
            shade(building);
        }
        building.household = h;
        building.become(House.State.LIVED, v.today);
        h.house = building;
        h.land = 2;
        h.origin = why;
        Event e = v.log(Kind.TEACHER_CAME, List.of(t), why).where("Varoš");
        t.arrival = e;
        t.craftEvent = e;
        v.set("teacher", e);
        v.enter(t, h);
        teacher = t;
        teacherUntil = v.today + r.between(2 * 365, 14 * 365);
        v.keepsakes.book(t, e);
        watchTeacher(t);
    }

    private void shade(House h) {
        v.hearths.shade(h);
    }

    private void watchTeacher(Person t) {
        v.in(60, () -> {
            boolean out = t.dead() || t.goneForGood || v.has("schoolClosed");
            if (!out && v.today > teacherUntil && !t.married() && Cal.month(v.today) >= 6 && Cal.month(v.today) <= 8) {
                v.leave(t, "Varoš", true, Kind.TEACHER_LEFT, t.arrival);
                out = true;
            }
            if (out) {
                if (!v.has("schoolClosed")) {
                    int next = v.next(9, 5);
                    v.at(next, () -> {
                        if (!v.has("schoolClosed") && v.has("school")) teacherComes(v.since("school"));
                    });
                }
            } else {
                watchTeacher(t);
            }
        });
    }

    private void closeSchool() {
        Event why = null;
        for (int i = v.events.size() - 1; i >= 0 && why == null; i--) if (v.events.get(i).kind == Kind.LEFT) why = v.events.get(i);
        Person last = null;
        for (Person p : v.here()) {
            double a = p.exactAge(v.today);
            if (a >= 6 && a < 13 && (last == null || p.born > last.born)) last = p;
        }
        Event e = v.log(Kind.SCHOOL_CLOSED, last == null ? List.of() : List.of(last), why);
        v.set("schoolClosed", e);
        Person t = teacher;
        if (t != null && t.here() && !t.married()) v.leave(t, "Varoš", true, Kind.TEACHER_LEFT, e);
    }

    // ---- the ground moves, the sky falls ----------------------------------

    void yearly() {
        int y = v.year();
        // High water, when the snow goes all at once.
        double deep = v.sky.deepest[y - 1726];
        if (r.chance(deep > 170 ? 0.32 : 0.012)) v.in(r.between(14, 60), this::flood);
        crafts();
        if (v.has("mill") && !v.has("millClosed") && y > 1951 && r.chance(0.12)) v.in(r.between(30, 250), this::closeMill);
        if (v.has("church") && !v.has("feast") && y > 1750 && r.chance(0.08)) v.at(Cal.of(y, 12, 21) + v.sites.dark[1], this::feast);
    }

    private void feast() {
        House first = null;
        for (Household h : v.livedIn()) if (h.house.dark != null && (first == null || h.house.dark[1] < first.dark[1])) first = h.house;
        if (first != null && first.household.head(v.today) != null && !v.has("feast"))
            v.set("feast", v.log(Kind.SUN_FEAST, List.of(first.household.head(v.today)), v.since("sunback")).house(first));
    }

    private void closeMill() {
        if (v.has("mill") && !v.has("millClosed")) {
            Spot s = v.spot("mill");
            Event e = v.log(Kind.MILL_CLOSED, List.of(), v.since("electricity") != null ? v.since("electricity") : null);
            v.set("millClosed", e);
            if (s != null) s.to = v.today;
        }
    }

    private void flood() {
        Event winter = v.since("winter");
        Event why = winter != null && v.today - winter.day < 120 ? winter : null;
        Event e = v.log(Kind.FLOOD, List.of(), why);
        v.set("flood", e);
        if (v.has("bridge") && r.chance(0.55)) {
            Event lost = v.log(Kind.BRIDGE_LOST, List.of(), e);
            v.set("bridgeLost", lost);
            v.state.remove("bridge");
            v.in(r.between(60, 1500), () -> buildBridge(lost));
        }
        if (v.has("mill") && !v.has("millClosed") && r.chance(0.35) && v.year() < 1950) {
            Event lost = v.log(Kind.MILL_LOST, List.of(), e);
            v.state.remove("mill");
            v.in(r.between(100, 900), () -> buildMill(lost));
        }
        // Somebody goes in after somebody.
        if (r.chance(0.35)) rescue(e, "the water");
    }

    void rescue(Event danger, String from) {
        List<Person> here = new ArrayList<>(v.here());
        here.removeIf(p -> p.exactAge(v.today) < 4);
        if (here.size() < 4) return;
        Person saved = r.pick(here);
        List<Person> able = new ArrayList<>();
        for (Person p : here) if (p.exactAge(v.today) > 14 && p.exactAge(v.today) < 60 && p.home != saved.home) able.add(p);
        Person hero = r.weighted(able, p -> Math.exp(1.2 * p.trait(Gene.BRAVE) + 0.4 * p.trait(Gene.WARM)));
        if (hero == null) return;
        Event e = v.log(Kind.RESCUE, List.of(hero, saved), danger).what(from);
        Tie t = v.tie(hero, saved);
        t.warmth = Math.min(100, t.warmth + 45);
        t.turned = e;
        t.shared = e;
        v.quarrels.soften(hero.home, saved.home, e, 45);
        List<Person> both = List.of(hero, saved);
        v.gather(e, both);
    }

    void avalanche(Event winter) {
        House hit = null;
        double worst = 0.03;
        for (Household h : v.livedIn()) {
            double a = v.land.avalanche[Terrain.cell(h.house.x, h.house.y)];
            if (a * r.range(0.4, 1.6) > worst) {
                worst = a;
                hit = h.house;
            }
        }
        Event e = v.log(Kind.AVALANCHE, List.of(), winter);
        v.set("avalanche", e);
        if (hit == null) {
            e.weight(4);
            if (r.chance(0.5)) rescue(e, "the snow");
            return;
        }
        e.house(hit).weight(9);
        List<Person> inside = new ArrayList<>(hit.household.members);
        inside.removeIf(p -> !p.here());
        List<Person> alive = new ArrayList<>();
        Household gone = hit.household;
        for (Person p : inside) {
            if (r.chance(0.42)) v.die(p, "the avalanche", e);
            else alive.add(p);
        }
        hit.become(House.State.BURIED, v.today);
        hit.emptySince = v.today;
        if (!alive.isEmpty()) rescue(e, "the snow");
        alive.removeIf(p -> !p.here());
        rehouse(gone, alive, e);
    }

    /** A family without a roof goes to kin, then builds again somewhere else. */
    private void rehouse(Household h, List<Person> alive, Event why) {
        if (alive.isEmpty()) return;
        Household host = null;
        double best = -1e9;
        for (Household o : v.livedIn()) {
            if (o == h) continue;
            Person a = o.head(v.today), b = alive.get(0);
            double w = (a == null ? 0 : v.warmth(a, b)) - 2 * o.size();
            if (w > best) {
                best = w;
                host = o;
            }
        }
        if (host == null) return;
        Household hosts = host;
        Person a = hosts.head(v.today), b = alive.get(0);
        for (Person p : new ArrayList<>(alive)) v.enter(p, hosts);
        if (a != null) {
            Event help = v.log(Kind.HELP, List.of(a, b), why).house(hosts.house).what("roof");
            v.tie(a, b).warmth += 25;
            v.quarrels.soften(h, hosts, help, 40);
        }
        int when = v.next(6, 1) + r.below(60);
        v.at(when, () -> {
            List<Person> back = new ArrayList<>(alive);
            back.removeIf(p -> !p.here() || p.home != hosts);
            Person builder = null;
            for (Person p : back) if (p.exactAge(v.today) > 17 && (builder == null || p.man() && !builder.man())) builder = p;
            if (builder == null) return;
            House house = v.hearths.build(builder, hosts, List.of(why), false);
            Household n = v.household(h.clan);
            n.origin = why;
            v.hearths.occupy(n, house, hosts, back);
            n.land = Math.max(n.land, h.land * 0.8);
        });
    }

    void fire(House house, Event why, String how) {
        Household h = house.household;
        if (h == null) return;
        List<Person> inside = new ArrayList<>(h.members);
        inside.removeIf(p -> !p.here());
        Event e = v.log(Kind.FIRE, inside.isEmpty() ? List.of() : List.of(inside.get(0)), why).house(house).what(how);
        v.set("fire", e);
        List<Person> alive = new ArrayList<>();
        for (Person p : inside) {
            double a = p.exactAge(v.today);
            if (r.chance(a < 5 || a > 70 ? 0.10 : 0.02)) v.die(p, "the fire", e);
            else alive.add(p);
        }
        house.become(House.State.BURNT, v.today);
        house.emptySince = v.today;
        alive.removeIf(p -> !p.here());
        rehouse(h, alive, e);
    }

    void lightning() {
        List<Household> homes = v.livedIn();
        if (homes.isEmpty()) return;
        Event e = v.log(Kind.LIGHTNING, List.of());
        if (r.chance(0.3) && v.year() < 1967) {
            fire(r.pick(homes).house, e, "lightning");
            e.what("house");
        } else if (r.chance(0.25)) {
            Person p = r.pick(v.here());
            if (p.exactAge(v.today) > 9) {
                v.die(p, "lightning, on the open ground", e);
                e.what("person");
            }
        } else {
            v.keepsakes.strikeTree(e);
            e.what("tree");
        }
    }

    void wolves(Event winter) {
        List<Person> out = new ArrayList<>();
        for (Person p : v.here()) if (p.exactAge(v.today) > 8 && p.exactAge(v.today) < 66) out.add(p);
        if (out.isEmpty()) return;
        Person p = r.weighted(out, q -> Math.exp(0.7 * q.trait(Gene.BRAVE)) * (q.man() ? 1.6 : 1));
        Event e = v.log(Kind.WOLVES, List.of(p), winter);
        v.set("wolves", e);
        double u = r.unit();
        if (u < 0.14) {
            v.die(p, "wolves", e);
            e.what("killed");
        } else if (u < 0.4) {
            p.marks.add(Person.Mark.SCARRED);
            e.what("bitten");
        } else if (u < 0.7) {
            e.what("stood");
        } else {
            e.what("sheep");
            if (p.home != null) p.home.sheep /= 2;
        }
        if (r.chance(0.3)) rescue(e, "the wolves");
    }

    private void earthquake() {
        if (v.here().isEmpty()) return;
        Event e = v.log(Kind.EARTHQUAKE, v.here());
        v.set("quake", e);
        Event dried = v.log(Kind.SPRING_DRIED, List.of(), e);
        Spot old = v.spot("spring");
        if (old != null) old.to = v.today;
        List<House> empties = new ArrayList<>();
        for (House h : v.houses) if (h.state == House.State.EMPTY || h.state == House.State.LIVED) empties.add(h);
        v.in(r.between(3, 9), () -> {
            House h = empties.isEmpty() ? null : r.pick(empties);
            if (h == null) return;
            Person who = h.household != null && h.state == House.State.LIVED ? h.household.head(v.today) : v.here().isEmpty() ? null : r.pick(v.here());
            Event moved = v.log(Kind.SPRING_MOVED, who == null ? List.of() : List.of(who), dried).house(h);
            v.set("springMoved", moved);
            v.addSpot("spring", "the spring in the cellar", h.x + 6, h.y - 5, moved);
        });
        Thing bell = v.thing("bell");
        if (bell != null && bell.lost && r.chance(0.65)) v.in(1, () -> findBell(bell, v.since("bellBuried"), v.here().isEmpty() ? null : r.pick(v.here()), e, "the earthquake"));
        for (Household h : v.livedIn()) {
            if (!r.chance(0.10) || h.house.name.equals("school")) continue;
            List<Person> who = new ArrayList<>(h.members);
            who.removeIf(p -> !p.here());
            for (Person p : who) v.leave(p, "the coast", true, Kind.LEFT, e).what("quake");
        }
    }

    // ---- trades ------------------------------------------------------------

    private void crafts() {
        int y = v.year();
        for (Person p : v.here()) {
            if (!p.craft.isEmpty()) continue;
            double age = p.exactAge(v.today);
            if (age < 17 || age > 40) continue;
            Person parent = p.man() ? p.father : p.mother;
            double hands = p.trait(Gene.HANDS), voice = p.trait(Gene.VOICE), warm = p.trait(Gene.WARM), wit = p.trait(Gene.WITTY), rest = p.trait(Gene.RESTLESS);
            String c = "";
            if (parent != null && !parent.craft.isEmpty() && !parent.craft.equals("priest") && r.chance(0.5)) c = parent.craft;
            else if (p.man()) {
                if (hands > 0.9) c = y < 1950 ? r.pick("mason", "carpenter", "smith") : r.pick("carpenter", "mechanic", "electrician");
                else if (rest > 0.9) c = y < 1960 ? r.pick("hunter", "shepherd") : r.pick("driver", "hunter");
                else if (voice > 1.0 && y < 1950) c = "singer";
                else if (r.chance(0.25)) c = r.pick("shepherd", "beekeeper", y < 1960 ? "shepherd" : "forester");
            } else {
                if (warm > 0.8 && wit > 0) c = y < 1950 ? "midwife" : "nurse";
                else if (hands > 0.9) c = "weaver";
                else if (voice > 1.0) c = "singer";
                else if (r.chance(0.12)) c = r.pick("healer", "beekeeper", "weaver");
            }
            if (c.isEmpty()) continue;
            if ((c.equals("miller") || c.equals("smith") || c.equals("midwife")) && count(c) > 1) c = "";
            p.craft = c;
        }
    }

    private int count(String craft) {
        int n = 0;
        for (Person p : v.here()) if (p.craft.equals(craft)) n++;
        return n;
    }
}
