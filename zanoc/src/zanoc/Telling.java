package zanoc;

import java.util.List;

/**
 * Puts events into words. People are written as [name|id] so that a page can turn
 * them into links and a book can leave them alone.
 */
final class Telling {
    private Telling() {
    }

    // ---- names and small grammar ------------------------------------------

    /** The surname somebody went by on a given day. */
    static String surname(Person p, int day) {
        if (p.man()) return p.clan;
        if (p.unions.isEmpty()) return p.surname;
        String s = p.clan;
        for (Union u : p.unions) {
            Person o = u.other(p);
            if (day > u.from && o.man()) s = o.clan;
        }
        if (p.arrival != null && p.arrival.kind == Kind.WIDOW_BACK && day >= p.arrival.day) s = p.clan;
        return s;
    }

    static String full(Person p, int day) {
        String s = surname(p, day);
        return "[" + p.name + (s.startsWith("of ") ? "" : " " + s) + "|" + p.id + "]";
    }

    static String first(Person p) {
        return "[" + p.name + "|" + p.id + "]";
    }

    static String he(Person p) {
        return p.man() ? "he" : "she";
    }

    static String him(Person p) {
        return p.man() ? "him" : "her";
    }

    static String his(Person p) {
        return p.man() ? "his" : "her";
    }

    static String cap(String s) {
        return s.isEmpty() ? s : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static final String[] SMALL = {"no", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "eleven", "twelve",
            "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen", "twenty"};
    private static final String[] ORDER = {"", "first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth", "eleventh",
            "twelfth", "thirteenth", "fourteenth", "fifteenth"};

    static String number(long n) {
        if (n >= 0 && n <= 20) return SMALL[(int) n];
        if (n < 100) {
            String[] tens = {"", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety"};
            return tens[(int) (n / 10)] + (n % 10 == 0 ? "" : "-" + SMALL[(int) (n % 10)]);
        }
        return Long.toString(n);
    }

    static String order(int n) {
        return n < ORDER.length ? ORDER[n] : n + "th";
    }

    private static String list(List<Person> who, int day) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < who.size(); i++) {
            if (i > 0) s.append(i == who.size() - 1 ? " and " : ", ");
            s.append(full(who.get(i), day));
        }
        return s.toString();
    }

    /** Chooses among several ways of saying the same thing, always the same way for the same event. */
    private static String say(Event e, String... ways) {
        int h = e.id * 0x9E3779B1;
        return ways[Math.floorMod(h ^ (h >>> 15), ways.length)];
    }

    private static String years(Person p, int day) {
        return Integer.toString(p.age(day));
    }

    // ---- events ------------------------------------------------------------

    static String tell(Event e) {
        int d = e.day;
        Person a = e.who(0), b = e.who(1), c = e.who(2);
        String A = a == null ? "" : full(a, d), B = b == null ? "" : full(b, d), C = c == null ? "" : full(c, d);
        switch (e.kind) {
            case COW:
                return "The cow lay down and would not get up. " + A + " owned her and not much else, and said she was not going on without her.";
            case STOPPED:
                return cap(number(e.who.size())) + " people stopped for the night.";
            case SPRING_FOUND:
                return A + ", eight years old, was sent to look for water and came back so quickly that nobody believed him.";
            case STONE_SET:
                return "To keep the animals from mixing, " + A + " paced out the meadow and set a stone between his grass and that of " + B
                        + ". It only had to hold until morning. " + first(a) + " had one leg shorter than the other, and the line came out crooked.";
            case BARLEY:
                return "They sowed some barley, to have something to do until the mother could travel. Barley takes a hundred days.";
            case CART_BROKEN:
                return A + " took the side boards off the cart and made a cradle of them. It was not much of a cart after that.";
            case PASS_CLOSED:
                return "Snow closed the pass. Leaving was put off until spring.";
            case SUN_GONE:
                return "The sun went behind Mrkuša and did not come out the next day either. They had chosen the meadow in May, and it had not occurred to anyone to ask where the sun would be in November.";
            case SUN_BACK:
                return "A little before noon the sun came back, through the gap in the ridge, for about as long as it takes to eat a piece of bread. Everyone stood in it.";
            case BIRTH:
                return birth(e, a, b);
            case DEATH:
                return death(e, a);
            case LOVE:
                if (e.secret) return A + " and " + B + " met where nobody would see them. Nobody did.";
                return a.sex == b.sex ? A + " and " + B + " found that they would rather be with each other than anywhere else."
                        : say(e, A + " and " + B + " fell in love.", A + " and " + B + " began finding reasons to be in the same place.",
                        "It was noticed that " + A + " and " + B + " had stopped teasing each other.", A + " looked at " + B + " a moment longer than " + he(a) + " had meant to.");
            case MET:
                return A + " and " + B + " got talking " + e.what + ".";
            case MARRIAGE:
                return marriage(e, a, b);
            case MARRIED_IN:
                return A + " came from " + e.where + " and married " + B + " in her own house, which had no sons. From that day it was called the house of " + a.clan + ".";
            case ELOPEMENT:
                return A + " and " + B + " ran away to " + e.where + " in the night and came back married.";
            case REFUSED:
                return refused(e, a, b, c);
            case MARRIED_OUT:
                return say(e, A + " was married to a man in " + e.where + " and went over the hill with her chest on a mule.",
                        A + " married into " + e.where + ".", A + " left for " + e.where + " as a bride.", "They walked " + A + " to " + e.where + ", handed her over and walked back quieter.");
            case COMPANIONS:
                return A + " moved into the house where " + B + " lived. They shared it from then on. The book has no word for this, so the book says nothing.";
            case SWORN:
                return A + " cut her hair, put on " + (b == null ? "a man's coat" : "her father's coat") + " and swore before witnesses never to marry. From then on she sat with the men, and the house had an heir.";
            case ADOPTED:
                return switch (e.what) {
                    case "foundling" -> B + " kept the child. Nobody had expected anything else.";
                    case "kin" -> B + " took in " + A + ", " + ageWord(a, d) + ", who had nobody left at home.";
                    case "godparent" -> B + " had held " + A + " at the font, and now came and took " + him(a) + " home.";
                    default -> A + ", " + ageWord(a, d) + ", was left alone in the house. " + B + " from across the way came and fetched " + him(a) + ".";
                };
            case FOUNDLING:
                return B + (e.where.equals("mill") ? " found a newborn on the flour chest in the mill" : " found a newborn on the church step")
                        + ", wrapped in a coat sleeve. Nobody ever said whose. The child was called " + A + ". The surname means found.";
            case WIDOW_BACK:
                return A + " came back from " + e.where + " a widow, on foot, the way she had gone.";
            case LEARNED_CRAFT, LOST_CHILD, WAR_DEATH:
                return A;
            case FRIENDSHIP:
                return say(e, A + " and " + B + " became friends.", A + " and " + B + " were seen together so often that people began saying the two names as one.",
                        A + " and " + B + " became the kind of friends who do not need to talk.", "From about then " + A + " and " + B + " did everything together.");
            case QUARREL:
                return quarrel(e, a, b);
            case BLOW:
                return A + " struck " + B + " with " + e.what + ".";
            case KILLING:
                return A + " killed " + B + " with " + (e.what.equals("axe") ? "an axe" : "a " + e.what) + ". It took less time than it takes to say.";
            case EXILE:
                return A + " left the same night and did not come back. " + (e.where.startsWith("nobody") ? "Nobody would say where to." : "It was said " + he(a) + " had gone to " + e.where + ".");
            case RECONCILED:
                return reconciled(e, A, B);
            case GODFATHER_PEACE:
                if (e.what.equals("blood"))
                    return "The blood between the two houses was closed. " + A + " and " + B + (c == null ? " kissed in front of forty men." : " kissed in front of forty men, and one became godfather to the other's child, " + C + ".");
                return A + " stood godparent to " + C + ", child of " + B + ". You cannot keep a quarrel with a house whose child you have held, so that was the end of it.";
            case RESCUE:
                return A + " pulled " + B + " out of " + (e.what.equals("the wolves") ? "reach of the wolves" : e.what) + ".";
            case HELP:
                if (e.what.equals("roof")) return A + " took in " + B + " and everyone who was left.";
                return say(e, A + " carried a sack of flour to " + B + " after dark, so that it would not have to be mentioned.",
                        A + " lent grain to " + B + " and did not say when it was due.",
                        A + " sent a child over to " + B + " with bread, and the child was told to say it was too much for them anyway.",
                        A + " asked " + B + " to come and help with the threshing, in February, and paid in flour.",
                        "There was a sack at the door of " + B + " one morning. The tracks in the snow led to the house of " + A + " and nobody followed them.",
                        A + " told " + B + " that the mice would get it if somebody did not take it.",
                        A + " had " + B + " and the whole house over to eat, four Sundays running, and each time called it a name day.",
                        A + " sold " + B + " a measure of grain for a price that made both of them look at the floor.",
                        A + " sent over a cheese to " + B + " and asked for an opinion on it.");
            case DOOR_CLOSED:
                return B + " came to " + A + " to borrow grain. " + first(a) + " said there was none. There was.";
            case HOUSE_BUILT:
                return built(e, A, a);
            case SPLIT:
                return switch (e.what) {
                    case "quarrel" -> A + " could no longer eat at the same table as " + B + " and moved out.";
                    case "inheritance" -> "The brothers divided. " + A + " got the copper pot and a piece of the slope.";
                    default -> "There were " + number(Math.round(e.amount)) + " in the house. " + A + " took " + his(a) + " family and moved out.";
                };
            case FIRE:
                return "The house of " + (a == null ? "nobody in particular" : A) + " burned down" + (e.what.equals("lightning") ? " after lightning struck the roof." : ".");
            case HOUSE_EMPTY:
                return a == null ? "The house was left empty." : say(e, "With " + A + " gone the house was empty.", A + " was the last to live in that house. Somebody went in and put out the fire.",
                        "After " + A + " nobody lit the hearth there again.", "The house of " + A + " was locked, and the key was hung where everyone knew.",
                        "Nobody was left in the house of " + A + ". The neighbours took the hens.", "The door of " + A + " was tied shut with wire, against the goats.",
                        "The house of " + A + " stood empty. For a while people still walked round it as if somebody were asleep inside.",
                        "The last thing " + A + " had put on the stove was still there when they came in.");
            case ROOF_FELL:
                return say(e, "The roof of the empty house came down in the night.", "Snow took the roof of the empty house. It was heard across the village.", "The roof fell in. There had been nobody to climb up and mend it.",
                        "The ridge beam of the empty house gave way. By spring there were nettles in the kitchen.", "One corner of the roof went first, and then there was no reason for the rest to stay up.");
            case HOUSE_REOPENED:
                return say(e, A + " opened the old house again and swept out the leaves.", A + " moved into the empty house and spent the first week on the roof.",
                        "There was smoke again from a chimney that had been cold for years. " + A + " had moved in.", A + " took the wire off the door of the old house. Something had been nesting in the oven.");
            case HOUSE_MOVED:
                return A;
            case CHURCH_BUILT:
                return "They built a church beside the graves" + (a == null ? "." : ", out of the same stone as the houses. " + A + " did the arch.");
            case BELL_HUNG:
                return "A bell came over the pass on a pole, carried by " + list(e.who, d) + ". It could be heard in " + (e.id % 2 == 0 ? "Podkuk" : "Rastovac") + ".";
            case BELL_CRACKED:
                return "The bell cracked in the frost. For years it said tock.";
            case BELL_RECAST:
                return "The bell was taken down, melted and cast again" + (a == null ? "." : ". " + A + " put a silver coin in the metal. People said they could hear which one.");
            case BELL_BURIED:
                return "Armies were taking bells for cannon. " + list(e.who, d) + " took this one down at night and buried it, and agreed not to tell anyone where.";
            case BELL_DUG_UP:
                return A + " remembered where the bell was, and they dug it up.";
            case BELL_FOUND:
                return e.what.equals("a plough") ? A + " was ploughing and struck the bell. It rang." : "The ground had opened a hand's width below the church, and in the crack was the bell. " + (a == null ? "" : A + " saw it first.");
            case MILL_BUILT:
                return A + (e.because.isEmpty() || e.because.get(0).kind != Kind.MILL_LOST ? " built a mill on the stream. Until then they had ground barley between two stones, by hand, at night." : " built the mill again, a little higher up.");
            case MILL_LOST:
                return "The water took the mill.";
            case MILL_CLOSED:
                return "The mill stopped. Flour came from the shop by then, already white.";
            case BRIDGE_BUILT:
                return A + (e.because.isEmpty() || e.because.get(0).kind != Kind.BRIDGE_LOST ? " built a bridge, wide enough for one mule or two people who get along." : " built the bridge again.");
            case BRIDGE_LOST:
                return "The bridge went down the river in one piece and was last seen passing Podkuk.";
            case PRIEST_CAME:
                return e.what.equals("local") ? A + " went away to learn to be a priest and came back one." : A + " came up from Varoš as priest.";
            case BOOK_BEGUN:
                return A + " opened a book and began writing down who was born and who died. Everything before that date is what people told him.";
            case BOOK_PASSED:
                return "The book passed to " + A + ".";
            case SCHOOL_OPENED:
                return "A school was opened, with one room, one stove and one map.";
            case SCHOOL_CLOSED:
                return a == null ? "The school closed." : "The school closed. Its last pupil was " + A + ", aged " + years(a, d) + ".";
            case TEACHER_CAME:
                return A + ", " + number(a.age(d)) + ", came up from Varoš to teach.";
            case TEACHER_LEFT:
                return A + " went back to Varoš. The children walked " + him(a) + " as far as the pass.";
            case SUN_FEAST:
                return "The day the sun comes back was made a feast. It is held at the house it reaches first, which was that of " + A + ".";
            case HARD_WINTER:
                return "A hard winter. The snow lay " + Math.round(e.amount / 5) * 5 + " centimetres deep at the spring.";
            case GREAT_SNOW:
                return "The great snow of " + e.year() + ". It came to " + Math.round(e.amount / 10) * 10 + " centimetres. People left their houses by the attic window.";
            case DROUGHT:
                return say(e, "It did not rain from June to September.", "A dry summer. The spring ran as thin as a pencil.", "The hay burned on the stalk that summer.");
            case NO_SUMMER:
                return "There was no summer. It snowed on 14 July. A mountain had exploded on the other side of the world the year before, but nobody here would learn of it for a century.";
            case HAIL:
                return "Hail took the barley a week before it was due to be cut.";
            case FLOOD:
                return say(e, "The snow went all at once and the stream came up into the lower meadow.", "Three days of warm rain on old snow. In the morning the lower meadow was a lake with fence posts in it.",
                        "The river came out of its bed at night. It could be heard moving stones.");
            case AVALANCHE:
                return e.house == null ? "An avalanche came down. It hit nobody's house." : "An avalanche came down in the night onto a house.";
            case LIGHTNING:
                return e.what.equals("house") ? "Lightning struck a roof." : e.what.equals("person") ? "Lightning struck on the open pasture." : "Lightning struck a tree.";
            case EARTHQUAKE:
                return "At nineteen minutes past seven on a Sunday morning the ground shook for ten seconds. The bell rang by itself.";
            case SPRING_DRIED:
                return "The spring stopped. It had run since before there was anyone to hear it.";
            case SPRING_MOVED:
                return "The water came up again in a cellar. " + (a == null ? "" : A + " heard it running in the night.");
            case WOLVES:
                return switch (e.what) {
                    case "killed" -> "Wolves came down to the houses. " + A + " had gone out to the pen.";
                    case "bitten" -> "Wolves came down to the houses. " + A + " got between them and the sheep, and had the scars to show for it.";
                    case "stood" -> "Wolves came down to the houses. " + A + " stood in the gate of the pen with a burning branch until it was light.";
                    default -> "Wolves came down in the night and took half the sheep of " + A + ".";
                };
            case HUNGER:
                return "By February there was no flour left in the house of " + A + ".";
            case WONDER:
                return cap(e.what) + ". " + A + " saw it first.";
            case POTATOES:
                return A + " planted something called potatoes. The first year they ate the leaves, and were ill.";
            case SICKNESS:
                return cap(e.what) + " came to the village" + (e.where.isEmpty() ? ", and " + A + " had it first." : " " + e.where + ". " + A + " had it first.") + (e.amount > 1 ? " " + cap(number(Math.round(e.amount))) + " fell ill." : "");
            case FELL_ILL:
                return A + " fell ill with " + e.what + ".";
            case VACCINE:
                return a == null ? "The children were vaccinated against smallpox." : A + " lined up the children and scratched every arm with a needle. That was the end of smallpox here.";
            case WAR:
                return say(e, "There was a war.", "A war began, somewhere below.", "There was a war. The news of it took a week to walk up here.");
            case CALLED_UP:
                return A + " was called up.";
            case CAME_HOME:
                return cameHome(e, a, A);
            case MISSING:
                return "The others came home. " + A + " was not with them, and nobody had seen " + him(a) + " fall.";
            case LETTER:
                return say(e, "A letter came from " + A + " in " + e.where + ", addressed to " + B + ".", A + " wrote to " + B + " from " + e.where + ".");
            case LEFT:
                return left(e, a, A);
            case MONEY:
                return A + " sent money from " + e.where + " to " + B + ".";
            case RETURNED:
                return returned(e, a, A, B);
            case VISIT:
                return A + " came to visit.";
            case NEWS_OF_DEATH:
                return "Word reached " + B + " that " + A + " had died in " + e.where + ", aged " + Math.round(e.amount) + ".";
            case PEDDLER:
                return "A peddler came over the pass. " + switch (e.what) {
                    case "clock" -> "At the bottom of his pack there was a clock.";
                    case "news" -> "He had nothing left to sell but news, and " + A + " bought him supper for it.";
                    default -> A + " bought " + e.what + ".";
                };
            case SURVEYOR:
                return "A man with a brass instrument stood on the bridge for two days and drew the valley. He asked " + A + " what the place was called. That is how Zanoć got onto a map.";
            case PHOTOGRAPH:
                return "A photographer passing through stood the whole village against the church wall at half past nine in the evening. The sky had not gone dark for two nights and he wanted to see whether it could be done. There are " + number(e.who.size()) + " people in the picture.";
            case COLLECTOR:
                return "A man from a university was lost on the pass after dark, saw a light in a window and walked toward it. He had a machine for recording songs in his pack. " + A + " sang him the one she sang to children.".replace("she sang", he(a) + " sang");
            case RECORDING_HEARD:
                return A + ", in " + e.where + ", came across an old recording of a woman singing to a cow. " + cap(he(a)) + " had never heard it before and knew what came next.";
            case CALENDAR:
                return "The state changed the calendar. The village went to bed on the fourteenth of January and got up on the twenty-eighth.";
            case ROAD:
                return "The road arrived. " + A + " had been asking for it for years. It was built so that people could come here.";
            case ELECTRICITY:
                return "Electricity was switched on. Everyone went outside to look at their own windows.";
            case RADIO:
                return A + " brought home a radio. It was given the place by the window.";
            case TELEVISION:
                return A + " bought a television. The whole village came to watch it, and brought their own chairs.";
            case TELEPHONE:
                return "The first telephone was put in at the house of " + A + ". It rang the same evening. Wrong number.";
            case SIGNAL:
                return B + " found that a mobile telephone works in one place in the village, on the grave of " + A + ".";
            case HELICOPTER:
                return "A helicopter dropped bread, candles and insulin. The village was shown on the evening news, from above, for eleven seconds.";
            case PANDEMIC:
                return "The world closed.";
            case CABLE:
                return A + " had a cable laid up the valley. The village has the fastest connection in the district and seven people to use it.".replace("seven people", "a handful of people");
            case LAMP_LIT:
                return A + " put a lamp in the window so that " + B + " would be able to find the house. " + cap(he(b)) + " had not come back from the war.";
            case LAMP_PASSED:
                return e.what.equals("house") ? "The lamp in the window passed from " + B + " to " + A + "." : "There was nobody left in that house to light the lamp. " + A + " carried it home and put it in " + his(a) + " own window.";
            case CRADLE_PASSED:
                return e.what.equals("attic") ? "The cradle was brought down from the attic for " + full(b, d) + "." : "There was only one cradle, and the two houses were not speaking. It was left on the doorstep of " + A + " without a word.";
            case STONE_MOVED:
                return A + " went out at night with a crowbar and moved the boundary stone " + number(Math.round(Math.abs(e.amount))) + " centimetres.";
            case STONE_SETTLED:
                return A + " and " + B + " carried two chairs out to the boundary stone, measured, argued, and gave up. " + settledBy(e.amount);
            case CLOCK:
                return e.what.equals("war") ? A + " brought a clock home from the war. It was wrong, but it was the only one, so it was right." : A + " bought the clock. Until then it had been morning, noon or dark.";
            case STILL:
                return A + " bought a copper still, and became popular.";
            case SOLD:
                return e.thing != null ? A + " sold " + e.what + " to " + B + " for flour." : A + " sold " + e.what + " for flour.";
            case CALF:
                return "A calf was born.";
            case COW_LINE:
                return switch (e.where) {
                    case "given" -> e.what + " was given to " + A + ", who had nothing in the house. She was " + cow(e.amount) + " in the line from Šara.";
                    case "sold" -> A + " bought " + e.what + ", " + cow(e.amount) + " in the line from Šara.";
                    case "left" -> A + " took in " + e.what + ", " + cow(e.amount) + " in the line from Šara, because she was standing at an empty house.";
                    default -> e.what + " was born in the shed of " + A + ", " + cow(e.amount) + " in the line from Šara.";
                };
            case LAST_COW:
                return "The last cow.";
            case TREE_PLANTED:
                return (b == null ? "Somebody" : B) + " planted a " + e.what + (b == null || b == a ? "." : " for " + A + ".");
            case TREE_FELLED:
                return "The " + e.what + " that had been planted for " + A + " was cut down to make " + his(a) + " coffin.";
            case TREE_FELL:
                return "The " + e.what + " that had been planted for " + A + (e.where.equals("lightning") ? " was split by lightning." : " came down.");
            case SONG_SUNG:
                return A + " was sixty-six, the oldest of them. The cow and the baby were lying side by side, and she sang to both.";
            case VERSE_ADDED:
                return e.what.equals("quiet") ? A + " made a new verse for the lullaby. It has no words and no tune. You tap it on the child's back with the flat of your hand."
                        : A + " made a new verse for the lullaby, about " + verseName(e.what) + ".";
            case VERSE_LOST:
                return "With " + A + " died the last person who knew the verse about " + verseName(e.what) + ".";
            case VERSE_RETURNED:
                return A + " sang the verse about " + verseName(e.what) + ". Nobody had sung it here in living memory. She had it from the recording.";
            case TONIGHT:
                return "Snow. One window is lit.";
            default:
                return A + " " + e.kind;
        }
    }

    private static String built(Event e, String A, Person a) {
        House h = e.house;
        if (h == null) return A + " built a house.";
        if (h.dark == null) return say(e, A + " built a house high enough to keep the sun all winter.", A + " built a house up where the sun does not leave. It was a long way to carry water, and " + he(a) + " said it was worth it.");
        int days = h.dark[1] - h.dark[0];
        if (days < 12) return A + " built a house that loses the sun for only " + number(days) + " days of the year. " + cap(he(a)) + " had counted.";
        if (e.year() < 1728) return say(e, A + " built a house. It was meant to last until spring.", A + " put up four walls and a roof, for the time being.", A + " built a house, a small one, since they were leaving.");
        return say(e, A + " built a house. The winter sun misses it for " + number(days) + " days.", A + " built a house and lived in it before the roof was finished.",
                A + " built a house, and everyone came to carry stones and give advice.", A + " built a house. The sun leaves it on " + shortDay(h.dark[0]) + " and comes back on " + shortDay(h.dark[1]) + ".");
    }

    /** The date a given number of days from the solstice. */
    private static String shortDay(int fromSolstice) {
        int d = Cal.of(2001, 12, 21) + fromSolstice;
        String[] m = {"", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};
        return Cal.dom(d) + " " + m[Cal.month(d)];
    }

    private static String settledBy(double cm) {
        long n = Math.round(Math.abs(cm));
        if (n == 0) return "It turned out to be standing exactly where it had been put in 1726.";
        return "After " + "all that time it stood " + number(n) + " centimetre" + (n == 1 ? "" : "s") + " from where it had been put in 1726.";
    }

    private static String cow(double n) {
        return "the " + ordinal((int) Math.round(n));
    }

    static String ordinal(int n) {
        if (n < 16) return order(n);
        int t = n % 100;
        String s = t > 10 && t < 14 ? "th" : n % 10 == 1 ? "st" : n % 10 == 2 ? "nd" : n % 10 == 3 ? "rd" : "th";
        return n + s;
    }

    static String verseName(String v) {
        return switch (v) {
            case "cow" -> "the cow";
            case "road" -> "going on tomorrow";
            case "sun" -> "the sun behind the mountain";
            case "snow" -> "the snow";
            case "wolf" -> "the wolf";
            case "lamp" -> "the lamp";
            case "war" -> "the one who was called away";
            case "ship" -> "the ship";
            case "bus" -> "the morning bus";
            case "bread" -> "the bread";
            case "water" -> "the water";
            case "fire" -> "the fire";
            case "bell" -> "the bell";
            case "walnut" -> "the walnut tree";
            case "star" -> "the star with hair";
            case "white" -> "the white guest";
            case "bulb" -> "the glass pear";
            case "stranger" -> "the child from nowhere";
            case "quake" -> "the ground turning over";
            case "mill" -> "the mill";
            case "grey" -> "the grey summer";
            case "stone" -> "the stone that walks";
            case "quiet" -> "nothing, the one without words";
            default -> v;
        };
    }

    private static String ageWord(Person p, int day) {
        int y = p.age(day);
        return y == 0 ? "not yet one" : number(y) + (y == 1 ? " year old" : " years old");
    }

    private static String birth(Event e, Person a, Person m) {
        int d = e.day;
        if (e.weight >= 10 && e.year() == 1726) return "The same night, between the cart and the cow, " + first(m) + " gave birth. They called the child " + first(a) + ", a name that asks its owner to stay.";
        if (e.amount > 3) return full(a, d) + " was born. It was the first birth in Zanoć in " + quietYears(e) + ".";
        Person f = a.father;
        int n = 0;
        for (Person s : m.children) {
            n++;
            if (s == a) break;
        }
        String by = full(m, d) + (f == null ? "" : " and " + full(f, d));
        if (a.is(Person.Mark.TWIN)) return full(a, d) + " was born, one of twins, to " + by + ".";
        return switch (n) {
            case 1 -> full(a, d) + " was born, the first child of " + by + ".";
            default -> say(e, full(a, d) + " was born, the " + order(n) + " child of " + by + ".", full(a, d) + " was born to " + by + ".");
        };
    }

    private static String quietYears(Event e) {
        return e.amount > 1 ? number(Math.round(e.amount)) + " years" : "a long time";
    }

    private static String death(Event e, Person a) {
        int age = a.age(e.day);
        String A = full(a, e.day);
        String how = e.what;
        if (age < 1) {
            int days = e.day - a.born;
            String lived = days < 2 ? "a day" : days < 14 ? number(days) + " days" : days < 60 ? number(days / 7) + " weeks" : number(days / 30) + " months";
            if (days < 60 && a.death.because.isEmpty()) return A + " lived " + lived + ".";
            return A + " died" + of(how) + ", at " + lived + ".";
        }
        if (how.equals("sleep")) return A + " went to sleep and did not wake up, at " + age + ".";
        if (how.equals("old age")) return A + " died of old age, at " + age + ".";
        if (how.startsWith("no illness")) return A + " died at " + age + ", of " + how + ".";
        if (how.equals("the war")) return A + " was killed in the war, at " + age + ".";
        if (how.equals("childbed")) return A + " died after the birth, at " + age + ".";
        if (how.startsWith("killed by")) return A + " was dead before anyone reached him, at " + age + ".";
        if (how.equals("the road")) return A + " was killed on the road, at " + age + ".";
        if (how.equals("the well")) return A + " fell into the well, at " + age + ".";
        if (how.equals("wolves")) return A + " was killed by wolves, at " + age + ".";
        if (how.equals("the fire") || how.equals("the avalanche")) return A + " died in " + how + ", at " + age + ".";
        if (how.startsWith("drowning")) return A + " drowned at the ford, at " + age + ".";
        return A + " died" + of(how) + ", at " + age + ".";
    }

    private static String of(String how) {
        if (how.startsWith("nothing anyone")) return " of nothing anyone could name";
        return " of " + how;
    }

    private static String marriage(Event e, Person a, Person b) {
        int d = e.day - 1;
        String A = full(a, d), B = full(b, d);
        if (e.what.equals("vow")) return B + " had sworn before witnesses never to marry, and now she married " + A + ". The roof did not fall in, which surprised several people.";
        if (e.what.equals("domazet")) return A + " married " + B + " and moved into her house, which had no sons.";
        if (e.what.equals("from outside"))
            return say(e, A + " brought " + B + " home from " + e.where + ".", B + " came from " + e.where + " to marry " + A + ".", A + " married " + B + ", from " + e.where + ". They had seen each other once.");
        return say(e, A + " and " + B + " were married.", A + " married " + B + ".", "The wedding of " + A + " and " + B + ".");
    }

    private static String refused(Event e, Person w, Person m, Person c) {
        int d = e.day;
        String W = full(w, d), M = full(m, d), C = full(c, d);
        String start = M + " asked for " + W + ", and " + C + " said no. ";
        return start + switch (e.what) {
            case "feud" -> "The two houses were not speaking.";
            case "poor" -> "There was not enough bread there for the people it already had.";
            case "too soon" -> "It was too soon, " + he(c) + " said.";
            case "another" -> cap(he(c)) + " had someone else in mind.";
            case "land" -> "It came down to a strip of hay meadow.";
            default -> cap(he(c)) + " gave no reason.";
        };
    }

    private static String quarrel(Event e, Person a, Person b) {
        int d = e.day;
        String A = full(a, d), B = full(b, d);
        return switch (e.what) {
            case "words" -> A + " and " + B + " had words. Afterwards each remembered different ones.";
            case "debt" -> A + " said that " + B + " owed " + him(a) + " for a ram. " + first(b) + " said the ram had been a gift.";
            case "dog" -> "The dog of " + A + " bit " + B + ", or the other way round, depending on whom you asked.";
            case "goat" -> "A goat belonging to " + A + " spent an afternoon in the cabbages of " + B + ".";
            case "boundary" -> A + " mowed two scythe-widths into the meadow of " + B + ".";
            case "hay" -> A + " and " + B + " both raked the same hay.";
            case "wood" -> A + " found " + his(a) + " firewood stacked against the wall of " + B + ".";
            case "trough" -> A + " turned the sheep of " + B + " away from the trough.";
            case "wire" -> A + " strung a wire across the path, and " + B + " found it in the dark.";
            case "parking" -> B + " left a car where " + A + " turns the tractor.";
            case "party" -> A + " and " + B + " fell out over politics.";
            case "water" -> A + " and " + B + " fought over whose turn it was at the spring.";
            case "wedding" -> "At the wedding " + A + " made a joke about " + B + ". It was a good joke.";
            case "funeral" -> A + " did not take off " + his(a) + " cap at the grave, and " + B + " saw it.";
            case "stone" -> A + " found the boundary stone moved and went to the door of " + B + " with a piece of string.";
            case "hay burned" -> "The hay of " + B + " burned. Nobody could prove anything about " + A + ".";
            case "well fouled" -> "Somebody threw a dead crow into the water of " + B + ". " + A + " was seen laughing.";
            case "dog poisoned" -> "The dog of " + B + " was poisoned.";
            case "fence down" -> "The fence of " + B + " was down in the morning, all of it, neatly.";
            case "ram gone" -> "The best ram of " + B + " was found grazing in Rastovac with a different mark on its ear.";
            case "trees barked" -> "Somebody ringed the plum trees of " + B + " with a knife.";
            default -> A + " and " + B + " quarrelled.";
        };
    }

    private static String reconciled(Event e, String A, String B) {
        return switch (e.what) {
            case "the priest" -> "The priest sat " + A + " and " + B + " at one table and locked the door.";
            case "a handshake" -> say(e, A + " and " + B + " shook hands. Neither said sorry, and both noticed.", A + " said good morning to " + B + ", for the first time in years, and " + B + " said it back.");
            case "nobody remembered" -> A + " and " + B + " found that neither could say any longer what it had been about.";
            case "a shared bottle" -> A + " and " + B + " made it up over a bottle.";
            case "a returned ram" -> "A ram appeared in the pen of " + B + " one morning. " + A + " said nothing, and " + B + " said thank you.";
            case "a funeral" -> say(e, A + " and " + B + " found themselves carrying the same coffin, and let the rest go.",
                    "At the graveside " + A + " handed " + B + " the shovel. That was all, and it was enough.",
                    "After the funeral " + A + " and " + B + " walked home by the same path and did not notice until they were there.");
            case "a joke" -> A + " said something at the mill and " + B + " laughed before remembering not to.";
            case "the children" -> "The children of the two houses had never stopped playing together, and in the end " + A + " and " + B + " felt foolish.";
            case "tiredness" -> A + " and " + B + " got tired of taking the long way round.";
            case "a tool" -> A + " returned a saw that " + B + " had lent out before the quarrel. It had been sharpened.";
            case "the snow" -> "Snow had closed both doors. " + A + " and " + B + " each dug a path outwards, and the two paths met.";
            case "a calving" -> A + " had a cow in trouble in the night and there was only one pair of hands in the village that knew what to do, and they belonged to " + B + ".";
            case "the rain" -> "It started to rain on the hay of " + B + ". " + A + " came over the wall with a rake.";
            case "the hay" -> A + " and " + B + " reached the end of their rows at the same moment, with one tree to sit under.";
            case "the spring" -> A + " and " + B + " met at the spring, and one held the other's bucket.";
            case "the still" -> "There was only one still. " + A + " and " + B + " sat up with it all night, and by morning neither could find the quarrel.";
            default -> say(e, "After that, " + A + " and " + B + " could not very well go on not speaking.", "It is hard to go on hating a house you owe something to. " + A + " and " + B + " gave it up.",
                    A + " came to say thank you, which is difficult to do without speaking, and that was the end of the quarrel with " + B + ".");
        };
    }

    private static String cameHome(Event e, Person a, String A) {
        return switch (e.what) {
            case "late" -> A + " walked in at the door. " + cap(he(a)) + " had been missing for years. " + cap(he(a)) + " asked whether there was anything to eat.";
            case "limp" -> A + " came home from the war with a limp.";
            case "eye" -> A + " came home from the war with one eye.";
            case "silent" -> A + " came home from the war whole, and did not say anything about it, or about anything.";
            default -> A + " came home from the war.";
        };
    }

    private static String left(Event e, Person a, String A) {
        return switch (e.what) {
            case "orphan" -> A + ", " + ageWord(a, e.day) + ", had nobody here any more and was sent to people in " + e.where + ".";
            case "taken" -> A + " was taken to live in " + e.where + ". " + cap(he(a)) + " left the beans soaking.";
            case "quake" -> A + " left for " + e.where + " after the earthquake.";
            case "household" -> A + " left for " + e.where + " with the whole house.";
            case "spouse", "child" -> A + " went too.";
            default -> say(e, A + " left for " + e.where + ".", A + " went to " + e.where + ".", A + " left for " + e.where + ". " + cap(he(a)) + " said it would be for a year or two.");
        };
    }

    private static String returned(Event e, Person a, String A, String B) {
        return switch (e.what) {
            case "grandchild" -> A + " and " + first(e.who(1)) + " drove up from " + e.where + " with a van and a dog, and unlocked a house that had no roof.";
            case "money" -> A + " came back from " + e.where + " with money and a coat nobody could find the end of.";
            case "cough" -> A + " came back from " + e.where + " with a cough.";
            case "gold tooth" -> A + " came back from " + e.where + " with a gold tooth and not much else.";
            case "hat" -> A + " came back from " + e.where + " with a hat, and wore it to the well.";
            default -> A + " came back from " + e.where + ".";
        };
    }
}
