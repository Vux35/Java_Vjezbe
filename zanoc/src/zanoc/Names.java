package zanoc;

import java.util.List;
import java.util.Map;

/** What people were called, and where the people who were not from here came from. */
final class Names {
    private Names() {
    }

    static final List<String> OLD_MEN = List.of("Radule", "Vuk", "Todor", "Milutin", "Ilija", "Luka", "Simo", "Obrad", "Savo", "Krsto",
            "Mijat", "Marko", "Novica", "Stojan", "Jovan", "Petar", "Nikola", "Lazar", "Miloš", "Gavro", "Arsenije", "Pavle", "Mitar",
            "Vasilije", "Janko", "Vidak", "Boško", "Drago", "Risto", "Špiro", "Stevan", "Bogdan", "Radoje", "Milić", "Tomo", "Andrija",
            "Ognjen", "Golub", "Blagoje", "Đuro", "Mirko", "Aleksa", "Vuksan", "Živko", "Tadija", "Sekule", "Puniša", "Jakov", "Stanko");
    static final List<String> OLD_WOMEN = List.of("Stana", "Jela", "Mara", "Anđa", "Joka", "Gorde", "Jovana", "Neda", "Cvijeta", "Krstinja",
            "Perunika", "Milica", "Ruža", "Savka", "Vidosava", "Petruša", "Marija", "Sofija", "Zorka", "Milena", "Đurđa", "Kata", "Simana",
            "Novka", "Stoja", "Bosiljka", "Velika", "Rosa", "Višnja", "Kosana", "Ikonija", "Janja", "Jaglika", "Vukosava", "Zlatana",
            "Draginja", "Ljubica", "Stanija", "Tijana", "Magda", "Ana", "Dunja", "Mileva", "Darinka", "Miruna", "Plana", "Jelisava");
    static final List<String> MID_MEN = List.of("Dušan", "Branko", "Milan", "Vojin", "Momčilo", "Radomir", "Veselin", "Slobodan", "Blažo",
            "Božidar", "Velimir", "Danilo", "Mihailo", "Ratko", "Miodrag", "Ljubomir", "Tomislav", "Vladimir", "Milorad", "Dragutin");
    static final List<String> MID_WOMEN = List.of("Desanka", "Radmila", "Nada", "Vera", "Olga", "Slavka", "Danica", "Ljeposava", "Vukica",
            "Milosava", "Rada", "Stanka", "Koviljka", "Dobrila", "Persida", "Milka", "Natalija", "Zagorka", "Jelena", "Bojana");
    static final List<String> NEW_MEN = List.of("Dragan", "Zoran", "Goran", "Željko", "Nebojša", "Predrag", "Dejan", "Nenad", "Darko",
            "Igor", "Saša", "Ranko", "Vlado", "Marko", "Aleksandar", "Ivan", "Milan");
    static final List<String> NEW_WOMEN = List.of("Dragica", "Snježana", "Gordana", "Vesna", "Biljana", "Jasna", "Svetlana", "Tanja",
            "Mirjana", "Ljiljana", "Slavica", "Sanja", "Ivana", "Branka", "Zorica", "Nataša");
    static final List<String> LATE_MEN = List.of("Stefan", "Filip", "Luka", "Andrej", "Vuk", "Pavle", "Nikola", "Matija", "Danilo", "Lazar", "Petar");
    static final List<String> LATE_WOMEN = List.of("Teodora", "Milica", "Anđela", "Una", "Sara", "Mia", "Jana", "Lena", "Tara", "Iva", "Nina", "Dunja");

    /** The villages within a day's walk, each with its few families. */
    static final Map<String, List<String>> NEIGHBOURS = Map.of(
            "Podkuk", List.of("Bukvić", "Grabić", "Trnić"),
            "Rastovac", List.of("Drenić", "Klenić", "Rakitić"),
            "Dugi Do", List.of("Planić", "Kosorić", "Travić"),
            "Crna Voda", List.of("Vidrić", "Šljukić", "Barić"),
            "Jezera", List.of("Omorić", "Smrekić", "Jezerac"));
    static final List<String> NEIGHBOUR_NAMES = List.of("Podkuk", "Rastovac", "Dugi Do", "Crna Voda", "Jezera");
    static final List<String> TOWN_CLANS = List.of("Lončar", "Terzić", "Sarić", "Pisarević", "Kazandžić", "Barjamović");

    static List<String> pool(Person.Sex sex, int year, Rng r) {
        boolean m = sex == Person.Sex.M;
        if (year < 1895) return m ? OLD_MEN : OLD_WOMEN;
        if (year < 1945) return r.chance(0.55) ? (m ? OLD_MEN : OLD_WOMEN) : (m ? MID_MEN : MID_WOMEN);
        if (year < 1958) return r.chance(0.25) ? (m ? OLD_MEN : OLD_WOMEN) : (m ? MID_MEN : MID_WOMEN);
        if (year < 1988) return r.chance(0.15) ? (m ? MID_MEN : MID_WOMEN) : (m ? NEW_MEN : NEW_WOMEN);
        return r.chance(0.2) ? (m ? OLD_MEN : OLD_WOMEN) : (m ? LATE_MEN : LATE_WOMEN);
    }

    /** Where people went when they went far, by the fashion of the time. */
    static String far(int year, Person.Sex sex, Rng r) {
        if (year < 1800) return r.pick("Varoš", "the coast", "Trieste");
        if (year < 1850) return r.pick("Varoš", "the coast", "Trieste", "Odessa", "Constantinople");
        if (year < 1884) return r.pick("Constantinople", "Constantinople", "Trieste", "the coast", "Varoš");
        if (year < 1915) return r.pick("Butte, Montana", "Butte, Montana", "Anaconda, Montana", "Douglas Island, Alaska", "Bisbee, Arizona",
                "Chicago", "Buenos Aires", "the Chaco, Argentina", "San Francisco");
        if (year < 1945) return r.pick("Detroit", "the mines in Lorraine", "Belgrade", "Buenos Aires", "Varoš", "the coast");
        if (year < 1948) return r.pick("the plains in the north", "the plains in the north", "Belgrade", "Varoš");
        if (year < 1966) return r.pick("Varoš", "Varoš", "the steelworks", "the steelworks", "Belgrade", "the coast");
        if (year < 1992) return r.pick("Stuttgart", "Vienna", "Luxembourg", "Belgrade", "the coast", "the capital", "the steelworks", "New York");
        return r.pick("Luxembourg", "the capital", "the capital", "the coast", "Ljubljana", "Malmö", "Chicago", "Vienna");
    }
}
