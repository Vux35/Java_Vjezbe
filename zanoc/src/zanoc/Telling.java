package zanoc;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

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
            if (day > u.from && o.man() && !o.clan.startsWith("of ")) s = o.clan;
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

    /** Kinds that are told in a different way for each value of their detail. */
    private static final Set<Kind> DETAILED = EnumSet.of(Kind.QUARREL, Kind.RECONCILED, Kind.LEFT, Kind.RETURNED, Kind.RESCUE, Kind.HELP, Kind.CAME_HOME,
            Kind.SPLIT, Kind.LAMP_PASSED, Kind.WOLVES, Kind.REFUSED, Kind.LIGHTNING, Kind.ADOPTED);

    /** Counts the events of each sort, so that no way of saying a thing is worn out before the others have had a turn. */
    static void number(List<Event> events) {
        Map<String, List<Event>> sorts = new HashMap<>();
        for (Event e : events) sorts.computeIfAbsent(e.kind + (DETAILED.contains(e.kind) ? e.what : ""), k -> new ArrayList<>()).add(e);
        for (List<Event> same : sorts.values()) {
            for (int i = 0; i < same.size(); i++) {
                same.get(i).nth = i;
                same.get(i).outOf = same.size();
            }
        }
    }

    private static int scramble(int h) {
        h *= 0x9E3779B1;
        return h ^ (h >>> 15);
    }

    /** Several ways of saying the same thing, in turn, in an order that changes with every round. */
    private static String say(Event e, String... ways) {
        int round = e.nth / ways.length;
        return ways[Math.floorMod(e.nth + scramble(round * 31 + e.kind.ordinal()), ways.length)];
    }

    /** As above, with some that can only be said once in three hundred years. Those are given in the order in which they are used up. */
    private static String say(Event e, String[] once, String... ways) {
        int gap = Math.max(1, e.outOf / once.length), k = e.nth / gap;
        if (k < once.length && e.nth % gap == Math.floorMod(scramble(e.kind.ordinal() * 31 + k), gap)) return once[k];
        return say(e, ways);
    }

    /** Whether a day falls in the months from one to another, round the turn of the year if need be. */
    private static boolean inMonths(int day, int from, int to) {
        int m = Cal.month(day);
        return from <= to ? m >= from && m <= to : m >= from || m <= to;
    }

    private static String[] once(String... ways) {
        return ways;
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
                if (e.secret) return e.nth % 2 == 0 ? A + " and " + B + " met where nobody would see them. Nobody did." : A + " and " + B + " began meeting at the empty house, by different paths. Nobody noticed, then or later.";
                if (a.sex == b.sex) return A + " and " + B + " found that they would rather be with each other than anywhere else.";
                return say(e, once(A + " walked past the house of " + B + " four times in one afternoon, carrying the same bucket.",
                                "Somebody noticed that " + A + " had begun washing on weekdays. " + first(b) + " had noticed first.",
                                A + " and " + B + " danced three dances in a row, and the whole village could count to three.",
                                A + " and " + B + " were sent to look for the same lost sheep, and were a long time finding it.",
                                A + " laughed at something " + B + " said. It had not been funny, and everybody else at the table knew it.",
                                A + " taught " + B + " to ride the only bicycle. It took all summer. " + first(b) + " had known how since Easter."),
                        A + " and " + B + " fell in love.", A + " and " + B + " began finding reasons to be in the same place.",
                        "It was noticed that " + A + " and " + B + " had stopped teasing each other.", A + " looked at " + B + " a moment longer than " + he(a) + " had meant to.");
            case MET:
                return A + " and " + B + " got talking " + e.what + ".";
            case MARRIAGE:
                return marriage(e, a, b);
            case MARRIED_IN:
                return A + " came from " + e.where + " and married " + B + " in her own house, which had no sons. From that day it was called the house of " + a.clan + ".";
            case ELOPEMENT:
                return say(e, once(A + " and " + B + " ran away to " + e.where + " in the night and came back married.",
                                A + " and " + B + " were gone one morning, and so was a mule. They came back from " + e.where + " married, with the mule.",
                                A + " went out one evening to see to the animals and came back three days later from " + e.where + ", married to " + B + ".",
                                A + " and " + B + " ran away to " + e.where + ". The dogs knew them both and did not bark.",
                                A + " and " + B + " climbed out of two windows and walked to " + e.where + " by moonlight. They came back married and used the doors."),
                        A + " and " + B + " ran away to " + e.where + " in the night and came back married.");
            case REFUSED:
                return refused(e, a, b, c);
            case MARRIED_OUT:
                return say(e, once(A + " went to " + e.where + " as a bride and looked back once, which you are not supposed to do.",
                                A + " was married into " + e.where + ". The sheets were counted out loud at both ends.",
                                A + " went to " + e.where + " as a bride. The mule refused at the ford and had to be talked to.",
                                A + " married into " + e.where + ". It snowed all the way there, which is said to be lucky by people who are not walking in it.",
                                A + " married a man in " + e.where + " whom she had met at a fair, and was the only one who was not surprised."),
                        A + " was married to a man in " + e.where + " and went over the hill with her chest on a mule.",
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
                return say(e, once(A + " came back from " + e.where + " a widow, on foot, the way she had gone.",
                                A + " came back from " + e.where + " a widow, and sat down at her old place at the table before anyone could offer it."),
                        A + " came back from " + e.where + " a widow.", A + " was widowed in " + e.where + " and came home. Somebody had already lit the stove.",
                        A + " came back from " + e.where + " a widow, with the same chest, which was lighter now.");
            case LEARNED_CRAFT, LOST_CHILD, WAR_DEATH:
                return A;
            case FRIENDSHIP:
                return say(e, once(A + " gave " + B + " a knife and took a coin for it, so that the knife would not cut the friendship.",
                                A + " taught " + B + " to whistle with two fingers, and the village did not forgive either of them.",
                                A + " and " + B + " were found asleep in one haystack, and the sheep were found in Podkuk.",
                                A + " and " + B + " agreed about everything except the weather, and that gave them something to talk about.",
                                A + " and " + B + " began sitting on the same wall in the evenings. After a time nobody else sat there.",
                                A + " and " + B + " both began to laugh at a funeral, and could not look at each other for a week.",
                                A + " and " + B + " built a raft for the river. It is the only one anybody here has built."),
                        A + " and " + B + " became friends.", A + " and " + B + " were seen together so often that people began saying the two names as one.",
                        A + " and " + B + " became the kind of friends who do not need to talk.", "From about then " + A + " and " + B + " did everything together.",
                        A + " and " + B + " took to each other, and that was settled for life.");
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
                return say(e, A + " stood godparent to " + C + ", child of " + B + ". You cannot keep a quarrel with a house whose child you have held, so that was the end of it.",
                        B + " asked " + A + " to hold " + C + " at the font. It was the one way of ending it that neither of them could refuse.",
                        A + " held " + C + ", child of " + B + ", at the font. The two houses were related from then on, and had to behave.",
                        A + " became godparent to " + C + ", child of " + B + ", and so the quarrel was over. The child was the only one who had not been told what it was for.",
                        "When " + C + " was born, " + B + " sent for " + A + ". " + first(a) + " came and held the child, and nothing more was said about the rest.");
            case RESCUE:
                return switch (e.what) {
                    case "the water" -> say(e, once(B + " went under at the ford, and " + A + " went in after " + him(b) + ", boots and all.", A + " held out a rake to " + B + ", who had gone into the river, and " + he(b) + " had the sense to hold on.",
                                    A + " caught " + B + " by the hair at the second bend of the stream."), A + " pulled " + B + " out of the water.", A + " got " + B + " out of the river. Both of them had lost their shoes.");
                    case "the snow" -> say(e, once(A + " saw a cap lying on the snow, and dug, and under it was " + B + ".", B + " had sat down in the snow to rest. " + A + " kicked " + him(b) + " until " + he(b) + " got up.",
                                    A + " dug " + B + " out of the snow with a frying pan."), A + " pulled " + B + " out of the snow.");
                    case "the wolves" -> say(e, once(B + " was up a tree and there were wolves under it. " + A + " came with a pan and a spoon and made such a noise that everyone left.", A + " went out with a burning branch and came back with " + B + "."),
                            A + " pulled " + B + " out of reach of the wolves.", A + " stood back to back with " + B + " until the wolves had thought better of it.");
                    default -> A + " pulled " + B + " out of " + e.what + ".";
                };
            case HELP:
                if (e.what.equals("roof")) return A + " took in " + B + " and everyone who was left.";
                return say(e, once("Whoever came from the house of " + B + " to borrow a sieve from " + A + " went home with something in it.",
                                A + " had lost a bet, " + he(a) + " said, and so " + B + " was owed a sack of barley. " + first(b) + " could not remember any bet.",
                                A + " asked " + B + " to keep a ham for " + him(a) + ", because of the mice, and never asked for it back.",
                                A + " paid " + B + " for a day of mowing that had been paid for three years before.",
                                A + " told " + B + " that the lock on the store was broken. It was not, but after that it was not locked either.",
                                A + " gave " + B + " a sack of barley for a knife that would not cut."),
                        A + " carried a sack of flour to " + B + " after dark, so that it would not have to be mentioned.",
                        A + " lent grain to " + B + " and did not say when it was due.",
                        A + " sent a child over to " + B + " with bread, and the child was told to say it was too much for them anyway.",
                        A + " asked " + B + " to come and help with the threshing, in the middle of winter, and paid in flour.",
                        "There was a sack at the door of " + B + " one morning. The tracks in the snow led to the house of " + A + " and nobody followed them.",
                        A + " told " + B + " that the mice would get it if somebody did not take it.",
                        A + " had " + B + " and the whole house over to eat, four Sundays running, and each time called it a name day.",
                        A + " sold " + B + " a measure of grain for a price that made both of them look at the floor.",
                        A + " sent over a cheese to " + B + " and asked for an opinion on it.",
                        "A jug of milk went over from " + A + " to " + B + " every evening and came back washed.",
                        A + " halved a loaf and sent the bigger half to " + B + ".");
            case DOOR_CLOSED:
                return B + " came to " + A + " to borrow grain. " + first(a) + " said there was none. There was.";
            case HOUSE_BUILT:
                return built(e, A, a);
            case SPLIT:
                return switch (e.what) {
                    case "quarrel" -> A + " could no longer eat at the same table as " + B + " and moved out.";
                    case "inheritance" -> say(e, "The brothers divided. " + A + " got the copper pot and a piece of the slope.", "The brothers divided what there was. " + A + " got two goats, the lower field and the loom.",
                            "The brothers divided. They cut the long table in half, and " + A + " carried away the end with the drawer.", "The brothers divided. " + A + " took the ox, and the other took the yoke.");
                    default -> say(e, once("There were " + number(Math.round(e.amount)) + " in the house and one door. " + A + " went to build another.", "There were " + number(Math.round(e.amount)) + " in the house, and they ate in two shifts. " + A + " took the second shift and moved out."),
                            "There were " + number(Math.round(e.amount)) + " in the house. " + A + " took " + his(a) + " family and moved out.", "The house had " + number(Math.round(e.amount)) + " people in it, and " + A + " moved out with " + his(a) + " family.",
                            "There were " + number(Math.round(e.amount)) + " in the house, and " + A + " wanted a hearth of " + his(a) + " own.");
                };
            case FIRE:
                return "The house of " + (a == null ? "nobody in particular" : A) + " burned down" + (e.what.equals("lightning") ? " after lightning struck the roof." : ".");
            case HOUSE_EMPTY:
                return a == null ? "The house was left empty." : say(e, once("The last thing " + A + " had put on the stove was still there when they came in.",
                                "The house of " + A + " stood empty. For a while people still walked round it as if somebody were asleep inside.",
                                "With " + A + " gone the house was empty. The cat stayed for one more winter.",
                                "Somebody stopped the clock in the house of " + A + " and closed the shutters. There was nobody left to open them."),
                        "With " + A + " gone the house was empty.", A + " was the last to live in that house. Somebody went in and put out the fire.",
                        "After " + A + " nobody lit the hearth there again.", "The house of " + A + " was locked, and the key was hung where everyone knew.",
                        "Nobody was left in the house of " + A + ". The neighbours took the hens.", "The door of " + A + " was tied shut with wire, against the goats.");
            case ROOF_FELL:
                return say(e, once("The empty house lost its roof in a wind that nobody else noticed.", "The roof of the empty house sat down slowly. It took about a year."),
                        "The roof of the empty house came down in the night.", "Snow took the roof of the empty house. It was heard across the village.", "The roof fell in. There had been nobody to climb up and mend it.",
                        "The ridge beam of the empty house gave way. By spring there were nettles in the kitchen.", "One corner of the roof went first, and then there was no reason for the rest to stay up.",
                        "The roof of the empty house fell in.");
            case HOUSE_REOPENED:
                return say(e, A + " opened the old house again and swept out the leaves.", A + " moved into the empty house and spent the first week on the roof.",
                        "There was smoke again from a chimney that had been cold for years. " + A + " had moved in.", A + " took the wire off the door of the old house. Something had been nesting in the oven.",
                        A + " cut an elder tree out of the kitchen of the old house and lit the stove.", A + " scraped open the door of the old house. It had grown into the step.",
                        A + " went up to the empty house with a ladder and a cat, and stayed.", A + " put glass back into the windows of the empty house and moved in behind it.");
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
                if (e.because.isEmpty() || e.because.get(0).kind != Kind.MILL_LOST) return A + " built a mill on the stream. Until then they had ground barley between two stones, by hand, at night.";
                return say(e, A + " built the mill again, a little higher up.", A + " found the millstone two bends down the river. They hauled it back with eight oxen and built the mill around it.",
                        "The mill went up again. " + A + " said it was for the last time.", A + " built the mill again, on legs.", A + " built the mill again. Everyone gave a beam and an opinion.",
                        A + " set the millstones on a new floor, above the line the water had left on the bank.", "The mill was built again by " + A + ", who asked the water for nothing and got a dry summer.",
                        A + " built the mill again, smaller. There was less to grind.");
            case MILL_LOST:
                return say(e, "The water took the mill.", "The stream came down brown in the night, and the mill went with it.", "The mill went in the flood, with a sack of somebody's barley still in the hopper.",
                        "In the morning there was a wheel and no mill.", "The water took the mill again.", "The flood took the mill. The two stones stayed where they were, one on the other.",
                        "The mill was gone. For some days there was flour on the willows, a long way down.");
            case MILL_CLOSED:
                return "The mill stopped. Flour came from the shop by then, already white.";
            case BRIDGE_BUILT:
                if (e.because.isEmpty() || e.because.get(0).kind != Kind.BRIDGE_LOST) return A + " built a bridge, wide enough for one mule or two people who get along.";
                return say(e, A + " built the bridge again.", A + " laid two new beams across the stream, and that was the bridge.", A + " built the bridge again, higher, and in larch, since oak had not impressed the water.",
                        "The bridge was built again. Everyone carried, and " + A + " said where.", A + " built the bridge again. The old one had lasted long enough for people to have forgotten how.");
            case BRIDGE_LOST:
                return say(e, once("The bridge went down the river in one piece and was last seen passing Podkuk.", "The river took the bridge, and for a month people on the two sides shouted.",
                                "The flood took the bridge and left both its ends, which was somehow worse."),
                        "The water took the bridge.", "The bridge went in the night. It could be heard going.", "The stream came up and lifted the bridge off its stones.");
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
                String deep = Math.round(e.amount / 5) * 5 + " centimetres";
                return say(e, "A hard winter. The snow lay " + deep + " deep at the spring.", "It snowed for nine days, and at the spring it lay " + deep + " deep.", "A hard winter, with " + deep + " at the spring. Birds were found under the eaves.",
                        "The snow came to " + deep + " at the spring and stayed until April.", "A hard winter. There were " + deep + " of snow at the spring, and one path from door to door.");
            case GREAT_SNOW:
                return "The great snow of " + e.year() + ". It came to " + Math.round(e.amount / 10) * 10 + " centimetres. People left their houses by the attic window.";
            case DROUGHT:
                return say(e, once("It rained twice that summer, once at night.", "The leaves came off the beeches in August.", "The ground in the lower fields opened, wide enough to lose a spoon in.", "People queued at the spring and brought something to sit on."),
                        "It did not rain from June to September.", "A dry summer. The spring ran as thin as a pencil.", "The hay burned on the stalk that summer.", "A dry summer. You could cross the river in house shoes.", "There was no rain, and then there was no barley.");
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
                    case "bitten" -> say(e, "Wolves came down to the houses. " + A + " got between them and the sheep, and had the scars to show for it.", "There were wolves in the pen. " + A + " went in with a hay fork, and was bitten, and stayed in.",
                            A + " was bitten by a wolf and bit it back. That is how it was told, by everybody except " + first(a) + ".");
                    case "stood" -> say(e, once("Wolves came down to the houses. " + A + " stood in the gate of the pen with a burning branch until it was light.", "Wolves came down to the houses. " + A + " sat on the roof of the pen all night and sang, since that was the only thing they seemed to mind."),
                            "Wolves came down to the houses. " + A + " heard them first, and was out there with a torch before the dogs were.", "Wolves came as far as the pen. " + A + " stood in front of it and shouted until there was a light in every house.");
                    default -> say(e, "Wolves came down in the night and took half the sheep of " + A + ".", "Wolves got into the pen of " + A + ". They did not eat most of what they killed.", A + " counted the sheep in the morning, and then the places where sheep had been.",
                            "Wolves came for the sheep of " + A + " two nights running, and on the third night there was nothing left to come for.");
                };
            case HUNGER:
                return say(e, once("In the house of " + A + " the seed barley was weighed, and looked at, and eaten.", "The house of " + A + " had turnips. It had had turnips since December.",
                                "In the house of " + A + " the children were told that the calf needed the milk.", "In the house of " + A + " they went to bed while it was still light, because one is less hungry lying down."),
                        "By " + month(d) + " there was no flour left in the house of " + A + ".", "In the house of " + A + " they were mixing bran into the bread, and then bark.",
                        "The flour chest in the house of " + A + " was turned over and beaten on the bottom.", "There was nothing left to eat in the house of " + A + " but what could be borrowed.",
                        "By " + month(d) + " the house of " + A + " was counting the days until nettles.");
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
                return say(e, "There was a war. The news of it took a week to walk up here.", "A war began, somewhere below.", "There was a war. Up here people knew it first by the price of salt.",
                        "There was a war. Two people explained it at the spring, differently.", "War again. The paper with the names was read out in front of the church.",
                        "There was a war. In the village it began with somebody counting the horses.", "Another war.", "There was a war.");
            case CALLED_UP:
                return say(e, once(A + " was called up, and put on the good shirt, and was told that it would be taken away.", A + " was called up. " + cap(he(a)) + " mended the gate first."), A + " was called up.", "They came with a paper for " + A + ".", A + " was called up and went down with the others, on foot.");
            case CAME_HOME:
                return cameHome(e, a, A);
            case MISSING:
                return "The others came home. " + A + " was not with them, and nobody had seen " + him(a) + " fall.";
            case LETTER:
                return say(e, once(A + " wrote to " + B + " from " + e.where + ". Half of it was greetings, and some of those were to animals.", "A letter from " + A + " in " + e.where + " had to be read out three times, the last time with everyone sitting down.",
                                "A letter from " + A + " took five months from " + e.where + ". Everything in it was already over.", A + " wrote to " + B + " from " + e.where + " and asked who had died and what the hay was like.",
                                "A letter came from " + A + " in " + e.where + ". Nobody could make out the last line, and they argued about it until " + (inMonths(d, 11, 3) ? "Easter." : "the next one came."), A + " sent " + B + " a picture from " + e.where + ", standing next to a chair.",
                                A + " wrote to " + B + " from " + e.where + ". It was mostly about the food."),
                        "A letter came from " + A + " in " + e.where + ", addressed to " + B + ".", A + " wrote to " + B + " from " + e.where + ".", "There was a letter for " + B + ", from " + A + " in " + e.where + ".",
                        A + " wrote from " + e.where + " that everything was well. " + first(b) + " read it as everyone reads that.");
            case LEFT:
                return left(e, a, A);
            case MONEY:
                return say(e, A + " sent money from " + e.where + " to " + B + ".", "Money came for " + B + " from " + A + " in " + e.where + ".", A + " sent " + B + " a money order from " + e.where + ". It took a day to walk to Varoš and back and turn it into coins.");
            case RETURNED:
                return returned(e, a, A, B);
            case VISIT:
                return A + " came to visit.";
            case NEWS_OF_DEATH:
                String at = Long.toString(Math.round(e.amount));
                return say(e, once(A + " had died in " + e.where + ", aged " + at + ". " + B + " learned it from a man selling salt, who had thought everyone knew.", "Nobody told " + B + " for a week that " + A + " had died in " + e.where + ", aged " + at + ". Everybody else had heard.",
                                "A letter with a black edge came for " + B + ". " + A + " had died in " + e.where + ", aged " + at + ".", inMonths(d, 6, 8) ? "Word came in the middle of the haymaking that " + A + " had died in " + e.where + ", aged " + at + ". " + B + " went on to the end of the row."
                                        : A + " had died in " + e.where + ", aged " + at + ". " + B + " listened to the whole of it standing up, holding a bucket."),
                        "Word reached " + B + " that " + A + " had died in " + e.where + ", aged " + at + ".", A + " had died in " + e.where + ", aged " + at + ". " + B + " was told in the evening.", "News came to " + B + " from " + e.where + ". " + A + " was dead, at " + at + ".");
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
                return A + ", in " + e.where.replace("the mines in ", "") + ", came across an old recording of a woman singing to a cow. " + cap(he(a)) + " had never heard it before and knew what came next.";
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
                return e.what.equals("house") ? say(e, "The evening after " + B + " was gone, " + A + " filled the lamp and lit it.", "The lamp in the window passed from " + B + " to " + A + ".", "After " + B + ", " + A + " lit the lamp. " + cap(he(a)) + " had been trimming the wick for some years already.",
                                A + " took over the lamp from " + B + ". Nobody had discussed it.")
                        : say(e, "There was nobody left in that house to light the lamp. " + A + " carried it home and put it in " + his(a) + " own window.", "The house was going to be locked. " + A + " went in for the lamp and came out with it lit.",
                                A + " went to fetch the lamp in the afternoon, so that there would not be an evening without it.", "There was no one in that house any more. " + A + " put the lamp in a basket, with hay round the glass, and carried it to " + his(a) + " own window.",
                                A + " carried the lamp across the village after dark. It was seen from several houses, moving, and people came to their doors.");
            case CRADLE_PASSED:
                return e.what.equals("attic") ? "The cradle was brought down from the attic for " + full(b, d) + "." : "There was only one cradle, and the two houses were not speaking. It was left on the doorstep of " + A + " without a word.";
            case STONE_MOVED:
                String cm = number(Math.round(Math.abs(e.amount))) + " centimetre" + (Math.round(Math.abs(e.amount)) == 1 ? "" : "s");
                return say(e, once(A + " went out at night with a crowbar and moved the boundary stone " + cm + ".", "The boundary stone moved " + cm + " in the night. " + A + " slept late the next day.", A + " moved the boundary stone " + cm + ", and put the grass back over the place where it had been.",
                                (inMonths(d, 11, 3) ? "It snowed on the night when " + A + " moved the boundary stone " + cm + ", which covered everything. " : "It rained on the night when " + A + " moved the boundary stone " + cm + ", which washed everything flat again. ") + cap(he(a)) + " had waited three weeks for it."),
                        A + " went out at night with a crowbar and moved the boundary stone " + cm + ".", A + " moved the boundary stone " + cm + " in the dark, by feel.", "The boundary stone was moved " + cm + ". It was " + A + ", though nobody ever proved it.",
                        A + " moved the boundary stone " + cm + " and went home by the long way.", A + " moved the stone " + cm + ". It is heavier than it looks.");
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
                    default -> say(e, e.what + " was born in the shed of " + A + ", " + cow(e.amount) + " in the line from Šara.", "A calf stood up in the shed of " + A + ". They called her " + e.what + ", and she was " + cow(e.amount) + " in the line from Šara.",
                            A + " had a heifer calf in the shed, " + cow(e.amount) + " in the line from Šara, and named her " + e.what + ".");
                };
            case LAST_COW:
                return "The last cow.";
            case TREE_PLANTED:
                return (b == null ? "Somebody" : B) + " planted a " + e.what + (b == null || b == a ? "." : " for " + A + ".");
            case TREE_FELLED:
                return say(e, "The " + e.what + " that had been planted for " + A + " was cut down to make " + his(a) + " coffin.", "They cut down the " + e.what + " that had been planted for " + A + ", and it was long enough for the coffin, with some left over for a stool.",
                        "The coffin of " + A + " was made from the " + e.what + " that had been planted when " + he(a) + " was born.");
            case TREE_FELL:
                if (e.where.equals("lightning")) return "The " + e.what + " that had been planted for " + A + " was split by lightning.";
                return say(e, once("The " + e.what + " that had been planted for " + A + " fell on a day without wind.", "The " + e.what + " that had been planted for " + A + " was found lying down one morning, with a nest still in it.",
                                "The " + e.what + " of " + A + " gave out at last. Somebody made spoons of it.", "The " + e.what + " that had been planted for " + A + " fell across the path, and for a year people climbed over it."),
                        "The " + e.what + " that had been planted for " + A + " came down.", "The wind took the " + e.what + " that had been planted for " + A + ".", inMonths(d, 4, 8) ? "The " + e.what + " that had been planted for " + A + " did not come into leaf." : "The " + e.what + " that had been planted for " + A + " had died standing, and was taken down.");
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

    private static final String[] MONTHS = {"", "January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December"};

    private static String month(int day) {
        return MONTHS[Cal.month(day)];
    }

    /** The date a given number of days from the solstice. */
    private static String shortDay(int fromSolstice) {
        int d = Cal.of(2001, 12, 21) + fromSolstice;
        return Cal.dom(d) + " " + month(d);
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
        int until = untilSun(e.house, d);
        if (until > 0) {
            // About one child in six is born while the sun is behind the mountain.
            boolean saw = !a.dead() || a.died - a.born > until;
            String A = full(a, d);
            if (!saw) return A + " was born to " + by + " while the sun was behind Mrkuša.";
            String old = until == 1 ? "one day" : number(until) + " days";
            return say(e, A + " was born to " + by + ", and first saw the sun at " + old + " old.", A + " was born to " + by + " while the sun was behind Mrkuša. It came back when " + he(a) + " was " + old + " old.",
                    A + " was born, the " + order(n) + " child of " + by + ". For the first " + (until == 1 ? "day" : old) + " there was no sun, and " + he(a) + " took this to be normal.");
        }
        if (a.is(Person.Mark.TWIN)) return full(a, d) + " was born, one of twins, to " + by + ".";
        return switch (n) {
            case 1 -> full(a, d) + " was born, the first child of " + by + ".";
            default -> say(e, full(a, d) + " was born, the " + order(n) + " child of " + by + ".", full(a, d) + " was born to " + by + ".");
        };
    }

    /** Days until the sun next reaches a house, or 0 if it is not away. */
    private static int untilSun(House h, int day) {
        if (h == null || h.dark == null) return 0;
        int since = day - Cal.of(Cal.year(day) - (Cal.month(day) > 6 ? 0 : 1), 12, 21);
        return since < h.dark[0] || since > h.dark[1] ? 0 : h.dark[1] - since + 1;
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
            if (a.birth != null && days < untilSun(a.birth.house, a.born)) return A + " lived " + lived + ", and the sun was not back yet.";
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
            return say(e, A + " brought " + B + " home from " + e.where + ".", B + " came from " + e.where + " to marry " + A + ".", A + " married " + B + ", from " + e.where + ". They had seen each other once.",
                    A + " married " + B + ", from " + e.where + ". She brought a chest, a cockerel and a way of saying things that everyone copied within a year.", B + " came over the hill from " + e.where + " and was married to " + A + " the same day.");
        return say(e, once(A + " and " + B + " were married. The fiddler had been brought from Rastovac, and fell asleep at four.", A + " and " + B + " were married, and for once nobody was insulted at the table.",
                        A + " and " + B + " were married. The smallest guests were carried home, and then some of the larger ones."),
                A + " and " + B + " were married.", A + " married " + B + ".", "The wedding of " + A + " and " + B + ".");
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
            case "words" -> say(e, once(A + " asked " + B + " how the roof was. " + first(b) + " heard something in it.", A + " called " + B + " stingy, at the spring, in front of four people and a mule.",
                            B + " had asked " + A + " to keep something quiet. It was all over the village by evening.", A + " gave " + B + " advice about sheep.",
                            A + " said that the house of " + B + " smelled of fox. It did, and that was the trouble."),
                    A + " and " + B + " had words. Afterwards each remembered different ones.", A + " and " + B + " stopped greeting each other. If there was a reason, neither of them gave it.",
                    "Something " + A + " had said about " + B + " reached " + him(b) + " by way of three other houses, and had grown.");
            case "debt" -> say(e, once("There was the matter of a hoe. " + A + " had lent it to " + B + ", and " + first(b) + " had lent it on, and now it was in Rastovac.", B + " paid " + A + " back in eggs. " + first(a) + " held each one up to the light.",
                            A + " said it was eleven coins. " + B + " said ten, counted ten out onto the wall, and left.", B + " gave a cooking pot back to " + A + " with a hole in it, and said that the hole had come with the pot."),
                    A + " said that " + B + " owed " + him(a) + " for a ram. " + first(b) + " said the ram had been a gift.", A + " counted the sacks that " + B + " had brought back and came out one short. " + first(b) + " counted them again and did not.",
                    A + " reminded " + B + " of a loan in front of guests.");
            case "dog" -> say(e, once(B + " threw a stone at the dog of " + A + " and hit it, which surprised all three of them.", "The dog of " + A + " moved in with " + B + ". " + first(a) + " said it had been lured. " + first(b) + " said it had been hungry.",
                            "The dog of " + A + " barked at " + B + " every morning for a month. " + first(b) + " said that a dog has to have learned that somewhere.", "There were five puppies at the house of " + B + ", and all of them looked like the dog of " + A + ". It was the tone in which this was mentioned."),
                    "The dog of " + A + " bit " + B + ", or the other way round, depending on whom you asked.", "The dog of " + A + " killed two hens at the house of " + B + ". " + first(a) + " said it had been a fox.",
                    "The dogs of " + A + " and " + B + " fought, and then so did " + first(a) + " and " + first(b) + ", with words.");
            case "goat" -> say(e, once("A goat belonging to " + A + " was found standing on the roof of " + B + ", eating it.", "The goats of " + A + " ate a shirt off the fence of " + B + ". It was the good shirt.",
                            B + " kept a goat of " + A + " shut up for a night as a hostage. It ate the rope and part of the door."),
                    "A goat belonging to " + A + " spent an afternoon in the cabbages of " + B + ".", "The goats of " + A + " ate the young beans of " + B + " down to the ground.", B + " drove a goat of " + A + " home with a stick through the whole village, shouting.");
            case "boundary" -> say(e, once(A + " and " + B + " walked the line between their fields together, to settle the matter, and came back by different paths.", A + " built a wall along the edge of the field. " + B + " had nothing against the wall, only against where it was.",
                            B + " planted beans along the edge of the field. " + A + " said they were fine beans, and thanked " + him(b) + " for planting them on someone else's land."),
                    A + " mowed two scythe-widths into the meadow of " + B + ".", A + " ploughed one furrow too many, and " + B + " came out and stood in it.");
            case "hay" -> say(e, once(B + " had promised " + A + " a day of mowing. When the day came it did not rain, and " + first(b) + " was mowing at home.", A + " said that the weather would hold. " + B + " believed it, and lost the hay."),
                    A + " and " + B + " both raked the same hay.", "One of the haystacks of " + B + " was smaller than it had been on Sunday. " + A + " had been seen with hay in " + his(a) + " hair.");
            case "wood" -> say(e, once(A + " and " + B + " found that they had both marked the same tree, each on the side that the other could not see.", A + " said that eleven logs were missing, and described them one by one, outside the house of " + B + ".",
                            "A tree felled by " + A + " came down on the fence of " + B + ", who had just mended it.", A + " borrowed the long saw from " + B + " and gave it back with a tooth missing."),
                    A + " found " + his(a) + " firewood stacked against the wall of " + B + ".", B + " felled a beech that " + A + " had been keeping for a roof beam.", A + " recognised the log that " + B + " was splitting.");
            case "trough" -> say(e, once("The trough was tipped over. " + A + " said that the ox of " + B + " had done it, and " + first(b) + " said that the ox had been provoked.", A + " washed a blanket in the trough. The cows of " + B + " would not touch the water until evening, and " + first(b) + " had things to say on their behalf."),
                    A + " turned the sheep of " + B + " away from the trough.", A + " and " + B + " both came to water their animals at the same hour, and neither would wait.", A + " said that the sheep of " + B + " had the scab and should drink last.");
            case "wire" -> say(e, A + " strung a wire across the path, and " + B + " found it in the dark.", A + " put a chain across the old path. " + B + " had the right of way from a grandfather, and no paper.", B + " cut a wire that " + A + " had put up, with cutters bought for the purpose.");
            case "parking" -> say(e, B + " left a car where " + A + " turns the tractor.", A + " and " + B + " met on the road, which is one car wide, and each waited for the other to reverse.", A + " put a note under the wiper of " + B + ". It was a polite note, and that was what did it.");
            case "party" -> say(e, A + " and " + B + " fell out over politics.", B + " put up a flag, and " + A + " took it down.", "It came out how " + A + " had voted. " + B + " had voted the other way.");
            case "water" -> say(e, A + " and " + B + " fought over whose turn it was at the spring.", A + " turned the ditch toward " + his(a) + " own beans an hour early, and " + B + " turned it back.", A + " filled nine buckets while " + B + " stood there with one.");
            case "wedding" -> say(e, once("At the wedding " + B + " was seated by the door, in the draught. " + A + " had arranged the tables.", "At the wedding " + A + " danced with somebody " + B + " had been walking toward.",
                            "At the wedding " + A + " began to sing, and " + B + " went out to see to the horses. There were no horses.", "At the wedding " + A + " said in a toast that the house of " + B + " had always been generous with other people's brandy."),
                    "At the wedding " + A + " made a joke about " + B + ". It was a good joke.", "At the wedding " + A + " was put at a better table than " + B + ".");
            case "funeral" -> say(e, once("At the funeral " + A + " said a kind word about the dead that " + B + " thought had taken a little long to arrive.", A + " laughed at the funeral. It was from nerves, but " + B + " did not ask.",
                            B + " brought a small loaf to the wake. " + A + " weighed it in one hand, in front of people.", A + " and " + B + " both wanted to carry the front left corner.",
                            "The brandy ran out at the wake. " + A + " said aloud whose job it had been, and " + B + " had been hoping that nobody would."),
                    a.man() ? A + " did not take off his cap at the grave, and " + B + " saw it." : A + " talked at the graveside, and " + B + " heard every word.", A + " came late to the funeral, and " + B + " said so.",
                    B + " was not told about the funeral until it was over. " + A + " was supposed to have told everybody.");
            case "stone" -> say(e, once("Next to the boundary stone there was a bare patch in the grass, in the shape of the stone. " + A + " showed it to " + B + ", who looked at it with interest.", A + " had scratched a mark on the rock behind the boundary stone, years before, for exactly this occasion, and now took " + B + " to see it.",
                            A + " and " + B + " stood on either side of the boundary stone, and each described where it had stood when they were children."),
                    A + " found the boundary stone moved and went to the door of " + B + " with a piece of string.", A + " stood at the door of " + B + " and asked whether stones had legs.");
            case "hay burned" -> say(e, "The hay of " + B + " burned. Nobody could prove anything about " + A + ".", "The haystack of " + B + " burned down to the pole. " + A + " came with a bucket, rather slowly.", "The hay of " + B + " caught fire on a night without lightning, and people looked at the house of " + A + ".");
            case "well fouled" -> "Somebody threw a dead crow into the water of " + B + ". " + A + " was seen laughing.";
            case "dog poisoned" -> "The dog of " + B + " was poisoned.";
            case "fence down" -> "The fence of " + B + " was down in the morning, all of it, neatly.";
            case "ram gone" -> "The best ram of " + B + " was found grazing in Rastovac with a different mark on its ear.";
            case "trees barked" -> say(e, "Somebody ringed the plum trees of " + B + " with a knife.", "The pear tree at the house of " + B + " died standing. Somebody had driven copper nails into it.", "In the morning the young plum trees of " + B + " were lying in a row, cut cleanly.",
                    "The oldest apple tree of " + B + " had been sawn halfway through in the night, and left for the wind to finish.");
            default -> A + " and " + B + " quarrelled.";
        };
    }

    private static String reconciled(Event e, String A, String B) {
        Person a = e.who(0), b = e.who(1);
        return switch (e.what) {
            case "the priest" -> say(e, "The priest sat " + A + " and " + B + " at one table and locked the door.", "The priest read out the names of all who were not speaking to each other. " + A + " and " + B + " met at the door afterwards, both red.",
                    "The priest asked " + A + " and " + B + " to hold the two sides of one ladder, and took his time on it.");
            case "a handshake" -> say(e, A + " and " + B + " shook hands. Neither said sorry, and both noticed.", A + " said good morning to " + B + ", for the first time in years, and " + first(b) + " said it back.", A + " held out a hand. " + B + " looked at it for a while and took it.");
            case "nobody remembered" -> say(e, A + " and " + B + " found that neither could say any longer what it had been about.", "Somebody asked " + A + " what the trouble with " + B + " had been. " + first(a) + " went home to think about it, and the next day they were on speaking terms.");
            case "a shared bottle" -> say(e, once(A + " and " + B + " drank to the health of everyone they could think of, and in the end there was only each other left."),
                    A + " and " + B + " made it up over a bottle.", A + " came to " + B + " with a bottle and said that it was open already and would not keep.", A + " and " + B + " were the last two left at the table after a name day, with one bottle between them.");
            case "a returned ram" -> say(e, once(A + " left a lamb at the door of " + B + ". It was the best one, and " + first(b) + " knew that it was."),
                    "A ram appeared in the pen of " + B + " one morning. " + A + " said nothing, and " + first(b) + " said thank you.", A + " brought back the ram, and a second one with it. " + B + " kept only the first.", A + " came and paid " + B + " for the ram. " + first(b) + " said it had been a poor ram anyway.");
            case "a funeral" -> say(e, once("There were not enough people to carry the coffin. " + A + " and " + B + " made up the number, one on each side.", "The grave had to be dug in hard ground. " + A + " and " + B + " took turns with the pick, and one cannot take turns without speaking.",
                            A + " and " + B + " stayed at the grave after the others had gone down. Nobody knows what was said, but they came down together."),
                    A + " and " + B + " found themselves carrying the same coffin, and let the rest go.", "At the graveside " + A + " handed " + B + " the shovel. That was all, and it was enough.",
                    "After the funeral " + A + " and " + B + " walked home by the same path and did not notice until they were there.");
            case "a joke" -> say(e, A + " said something at the mill and " + B + " laughed before remembering not to.", A + " stepped into a bucket in front of " + B + ", and walked on with it as if that had been the plan.",
                    B + " was telling a story about " + (b.man() ? "himself" : "herself") + ". " + A + ", who was not supposed to be listening, corrected a detail.");
            case "the children" -> say(e, once("A child from one house was found asleep in the other. When " + A + " came to fetch it, " + B + " had already put a blanket over it."),
                    "The children of the two houses had never stopped playing together, and in the end " + A + " and " + B + " felt foolish.", "The children of the two houses had been carrying messages back and forth, and improving them. " + A + " and " + B + " found that they had already made it up.",
                    "The children of the two houses had built a dam together, and " + A + " and " + B + " had to take it down together.");
            case "tiredness" -> say(e, once("Keeping up the quarrel took more out of " + A + " and " + B + " than the haymaking did, and in the end they let it drop.", A + " sat down on the wall next to " + B + ". They sat there for some time."),
                    A + " and " + B + " got tired of taking the long way round.", A + " and " + B + " had run out of other people to talk to.", A + " and " + B + " had both forgotten to be angry, and by the time they noticed it was too late.");
            case "a tool" -> say(e, once(A + " found a hammer behind the stove that belonged to " + B + ", thought for a week about how to give it back, and then simply gave it back.", A + " put an edge on every blade in the house of " + B + " and would not take anything for it."),
                    A + " returned a saw that " + B + " had lent out before the quarrel. It had been sharpened.", "An axe that " + A + " had borrowed before the quarrel came back to " + B + " with a new handle.", A + " needed somebody for the other end of the long saw, and " + B + " was the only one free.");
            case "the snow" -> say(e, "Snow had closed both doors. " + A + " and " + B + " each dug a path outwards, and the two paths met.", A + " and " + B + " were each shovelling a roof, and there was nobody else up there to talk to.",
                    A + " went through the snow to see whether " + B + " was all right, and stayed for three days, because by then the path had closed again.");
            case "a calving" -> say(e, A + " had a cow in trouble in the night and there was only one pair of hands in the village that knew what to do, and they belonged to " + B + ".", "A cow was calving badly at the house of " + B + ". " + A + " knew the sound, and came over without being asked.");
            case "the rain" -> "It started to rain on the hay of " + B + ". " + A + " came over the wall with a rake.";
            case "the hay" -> say(e, A + " and " + B + " reached the end of their rows at the same moment, with one tree to sit under.", A + " and " + B + " found themselves at the two ends of one load of hay, and that cannot be carried in silence.");
            case "the spring" -> say(e, A + " and " + B + " met at the spring, and one held the other's bucket.", "The spring was running thin, and " + A + " and " + B + " had to stand side by side until two buckets were full.");
            case "the still" -> say(e, "There was only one still. " + A + " and " + B + " sat up with it all night, and by morning neither could find the quarrel.", A + " could not get the still to run, and " + B + ", who could not bear to watch, came over and did it.",
                    "The first cup out of the still goes to a neighbour. " + A + " carried it across to " + B + ".");
            default -> say(e, "After that, " + A + " and " + B + " could not very well go on not speaking.", "It is hard to go on hating a house you owe something to. " + A + " and " + B + " gave it up.",
                    A + " came to say thank you, which is difficult to do without speaking, and that was the end of the quarrel with " + B + ".");
        };
    }

    private static String cameHome(Event e, Person a, String A) {
        return switch (e.what) {
            case "late" -> A + " walked in at the door. " + cap(he(a)) + " had been missing for years. " + cap(he(a)) + " asked whether there was anything to eat.";
            case "limp" -> say(e, A + " came home from the war with a limp.", A + " came home from the war with a stick, and later without the stick but not without the limp.");
            case "eye" -> A + " came home from the war with one eye.";
            case "silent" -> say(e, A + " came home from the war whole, and did not say anything about it, or about anything.", A + " came home from the war. People asked " + him(a) + " what it had been like, and after some years they stopped asking.",
                    A + " came home from the war and began, the same afternoon, to repair the wall. " + cap(he(a)) + " did not speak while doing it, or much afterwards.");
            default -> say(e, once(A + " came home from the war and slept for two days.", A + " came home from the war in somebody else's boots.", A + " came up the path from the war. The dog knew " + him(a) + " before the people did."), A + " came home from the war.", A + " came back from the war.");
        };
    }

    private static String left(Event e, Person a, String A) {
        String X = e.where;
        return switch (e.what) {
            case "orphan" -> say(e, A + ", " + ageWord(a, e.day) + ", had nobody here any more and was sent to people in " + X + ".", A + ", " + ageWord(a, e.day) + ", was fetched by relations from " + X + ", who had not met " + him(a) + " before.");
            case "taken" -> say(e, A + " was taken to live in " + X + ". " + cap(he(a)) + " left the beans soaking.", A + " was taken to live in " + X + ", for the winter. Nobody said which winter.", A + " was taken to live in " + X + ". On the first evening " + he(a) + " asked which direction the mountain was in.",
                    A + " was taken to live in " + X + ". " + cap(he(a)) + " locked the door, put the key in " + his(a) + " pocket, and would not say that " + he(a) + " had it.", A + " was taken to live in " + X + ". The neighbours stood in the road until the car had gone round the second bend.");
            case "quake" -> A + " left for " + X + " after the earthquake.";
            case "household" -> say(e, once("The whole house of " + A + " went to " + X + ". They swept the floor before they left."), A + " left for " + X + " with the whole house.", A + " left for " + X + " and took everybody along.", A + " left for " + X + " with the whole house, and the key was left with a neighbour.");
            case "spouse" -> say(e, A + " went too.", A + " went along.", "So did " + A + ".");
            case "child" -> a.age(e.day) < 3 ? say(e, A + " went too, on somebody's back.", A + " went too, asleep.") : say(e, A + " went too.", A + " went as well, and was not asked.", "So did " + A + ".");
            default -> say(e, once(A + " left for " + X + " with " + his(a) + " shoes tied round " + his(a) + " neck, to save the soles.", A + " left for " + X + ". Nobody knew exactly where it was, and the others pointed in several directions.",
                            A + " left for " + X + " and asked them not to give the bed away before spring.", A + " left for " + X + " with an address on a piece of paper. The paper had been to " + X + " before.",
                            A + " went to " + X + " with a wooden suitcase, made by somebody who had only heard of suitcases.", A + " left for " + X + ". The others came along as far as the pass, and stood there until there was nothing left to look at."),
                    A + " left for " + X + ".", A + " went to " + X + ".", A + " left for " + X + ". " + cap(he(a)) + " said it would be for a year or two.", A + " went over the pass, bound for " + X + ".");
        };
    }

    private static String returned(Event e, Person a, String A, String B) {
        String start = A + " came back from " + e.where + " with ";
        return switch (e.what) {
            case "grandchild" -> A + " and " + first(e.who(1)) + " drove up from " + e.where.replace("the mines in ", "") + " with a van and a dog, and unlocked a house that had no roof.";
            case "money" -> say(e, once(start + "money and a coat nobody could find the end of.", start + "money in a belt, and slept in the belt.", start + "savings, an accent and a tin of pineapple, which was opened on a Sunday in front of guests.",
                            start + "money, and stood everyone a drink, one at a time, and asked after their mothers."), start + "money.", start + "money, and looked at the price of land before " + he(a) + " had sat down.");
            case "cough" -> say(e, start + "a cough.", start + "a cough, and enough money for one cow.", start + "a cough, and from then on slept sitting up.");
            case "gold tooth" -> say(e, start + "a gold tooth and not much else.", start + "a gold tooth, and smiled more than before.");
            case "hat" -> say(e, start + "a hat, and wore it to the well.", start + "a hat. The dogs did not accept it.", start + "a hat, and in the course of the evening the whole village tried it on.", start + "a hat and eleven words of the language.",
                    start + "a hat, and hung it on the nail where " + his(a) + " cap was still hanging.");
            default -> say(e, A + " came back from " + e.where + ".", A + " came back from " + e.where + " and said that it was the same there, only flatter.", A + " came back from " + e.where + " with one suitcase. It was the one " + he(a) + " had left with.",
                    A + " came back from " + e.where + " and asked for sour milk.");
        };
    }
}
