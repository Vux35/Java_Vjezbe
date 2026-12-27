package zanoc;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * One lullaby, handed from whoever sings to whoever is falling asleep. Verses are
 * made out of things that happened, and lost when the last person who knew them dies.
 */
final class Lullaby {
    private final Village v;
    private final Rng r;
    private final Set<String> made = new HashSet<>();
    private final Set<String> gone = new HashSet<>();
    private final Map<Song, Event> origins = new java.util.LinkedHashMap<>();
    Song disc;

    Lullaby(Village v) {
        this.v = v;
        this.r = Rng.of(v.seed, "lullaby");
    }

    private Song version(Song from, Person carrier) {
        Song s = new Song(v.songs.size(), from, carrier, v.today);
        v.songs.add(s);
        carrier.song = s;
        return s;
    }

    Event eventOf(Song s) {
        for (Song q = s; q != null; q = q.from) if (origins.containsKey(q)) return origins.get(q);
        return null;
    }

    /** The first night. The oldest woman there made it up to keep the cow lying down and the child quiet. */
    void first(Person mother, Person old, Person child, Event cow) {
        Event e = v.set("song", v.log(Kind.SONG_SUNG, List.of(old, child, mother), cow, child.birth));
        Song s = version(null, old);
        s.verses.add("cow");
        s.verses.add("road");
        made.add("cow");
        made.add("road");
        origins.put(s, e);
        version(s, mother);
        // By the second evening everyone on that meadow could sing it.
        for (Person p : v.people) if (p.song == null && !p.man() && p.exactAge(v.today) > 5) version(s, p);
        v.at(Cal.of(1726, 11, 29), () -> {
            Person p = mother.here() ? mother : null;
            if (p != null && r.chance(0.85)) addVerse(p, "sun", v.since("sun"));
        });
    }

    /** Called each month for children of an age to remember, and for new mothers. */
    void learn(Person c) {
        if (c.song != null || c.is(Person.Mark.DEAF)) return;
        Person singer = singerFor(c);
        if (singer == null) return;
        Song s = version(singer.song, c);
        double age = c.exactAge(v.today);
        boolean early = singer.dead() || age < 4.5;
        s.faith = Math.max(0.2, Math.min(1, 0.80 + 0.07 * c.trait(Gene.VOICE) + 0.05 * singer.trait(Gene.VOICE) - (early ? 0.3 : 0)));
        for (String verse : new ArrayList<>(s.verses)) {
            double p = (early ? 0.30 : 0.075) * (verse.equals("cow") ? 0.12 : verse.equals("quiet") ? 0.45 : 1) + (s.verses.size() > 5 ? 0.12 : 0);
            if (s.verses.size() > 1 && r.chance(p)) {
                s.verses.remove(verse);
                s.lost.add(verse);
            }
        }
        if (s.verses.size() > 2 && r.chance(0.06)) {
            int i = 1 + r.below(s.verses.size() - 1);
            s.verses.add(1 + r.below(s.verses.size() - 1), s.verses.remove(i));
        }
    }

    private Person singerFor(Person c) {
        if (c.mother != null && c.mother.song != null && c.mother.here() && c.mother.home == c.home) return c.mother;
        Person best = null;
        double top = 0;
        for (Person p : v.here()) {
            if (p.song == null || p == c || p.exactAge(v.today) < 13) continue;
            double s = (p.home == c.home ? 50 : 0) + 30 * v.kinship(p, c) + 0.2 * v.warmth(p, c) + 6 * p.trait(Gene.VOICE) + (p.man() ? -25 : 0) + 5;
            if (s > top) {
                top = s;
                best = p;
            }
        }
        return best;
    }

    /** A woman with a first child to put to sleep learns what is sung in that house, and may put something of her own in. */
    void onFirstChild(Person mother) {
        if (mother.is(Person.Mark.DEAF)) return;
        if (mother.song == null) learn(mother);
        if (mother.song == null) return;
        double gift = 0.13 * Math.exp(0.55 * mother.trait(Gene.VOICE) + 0.35 * mother.trait(Gene.WITTY));
        if (!r.chance(Math.min(0.6, gift))) return;
        Event because = moved(mother);
        if (because != null) addVerse(mother, verseFor(because), because);
    }

    /** A deaf child is sung to with the flat of the hand. */
    void quiet(Person mother, Person child) {
        if (made.contains("quiet") || mother.song == null || !mother.here() || !child.here()) return;
        addVerse(mother, "quiet", child.birth);
    }

    private void addVerse(Person p, String verse, Event because) {
        if (verse == null || made.contains(verse) || p.song == null) return;
        made.add(verse);
        Song s = version(p.song, p);
        s.verses.add(verse);
        s.added = verse;
        s.addedBecause = because;
        Event e = v.log(Kind.VERSE_ADDED, List.of(p), because).what(verse);
        origins.put(s, e);
    }

    /** The thing in her own life most likely to end up in a song. */
    private Event moved(Person p) {
        List<Event> pool = new ArrayList<>();
        for (Event e : v.events) {
            if (e.day < p.born + 5 * 365 || v.today - e.day > 24 * 365) continue;
            String verse = verseFor(e);
            if (verse == null || made.contains(verse)) continue;
            boolean own = e.who.contains(p);
            boolean near = false;
            for (Person q : e.who) if (v.kinship(p, q) >= 0.5) near = true;
            boolean common = e.who.isEmpty() || e.who.size() > 5 || e.kind == Kind.WOLVES || e.kind == Kind.BELL_HUNG || e.kind == Kind.WONDER || e.kind == Kind.MILL_BUILT;
            if (own || near || common) pool.add(e);
        }
        return r.weighted(pool, e -> e.weight * (e.who.contains(p) ? 3 : 1) * (e.kind == Kind.TREE_PLANTED ? 0.5 : 1));
    }

    static String verseFor(Event e) {
        return switch (e.kind) {
            case AVALANCHE, HARD_WINTER, GREAT_SNOW -> "snow";
            case WOLVES -> "wolf";
            case MISSING, LAMP_LIT -> "lamp";
            case CALLED_UP -> "war";
            case LEFT -> e.year() > 1850 && e.year() < 1941 ? "ship" : e.year() >= 1941 ? "bus" : null;
            case HUNGER, HELP -> "bread";
            case FLOOD, BRIDGE_LOST -> "water";
            case FIRE -> "fire";
            case BELL_HUNG, BELL_BURIED, BELL_FOUND -> "bell";
            case TREE_PLANTED -> e.what.equals("walnut") ? "walnut" : null;
            case WONDER -> e.where.equals("comet") ? "star" : null;
            case SICKNESS -> "white";
            case ELECTRICITY -> "bulb";
            case FOUNDLING -> "stranger";
            case EARTHQUAKE -> "quake";
            case MILL_BUILT -> "mill";
            case NO_SUMMER -> "grey";
            case STONE_MOVED -> "stone";
            default -> null;
        };
    }

    void onDeath(Person p, Event e) {
        if (p.song == null) return;
        for (String verse : p.song.verses) {
            if (gone.contains(verse)) continue;
            boolean known = false;
            for (Person q : v.people) {
                if (q != p && !q.dead() && !q.missing && q.song != null && q.song.verses.contains(verse)) {
                    known = true;
                    break;
                }
            }
            if (!known) {
                gone.add(verse);
                v.log(Kind.VERSE_LOST, List.of(p), e, originOf(verse)).what(verse);
            }
        }
    }

    Event originOf(String verse) {
        for (Map.Entry<Song, Event> m : origins.entrySet()) {
            if (m.getKey().added.equals(verse) || m.getKey().from == null && m.getKey().verses.contains(verse)) return m.getValue();
        }
        return null;
    }

    void recorded(Person singer) {
        disc = singer.song;
    }

    /** The song as it is still sung in the valley, and the song as it was in 1936, in one kitchen. */
    void twoVersionsMeet(Person mother, Event heard) {
        Person old = null;
        double top = -1e9;
        for (Person p : v.here()) {
            if (p.song == null || p == mother) continue;
            double s = p.song.verses.size() * 10 + p.exactAge(v.today) * 0.3 + (p.man() ? -8 : 0);
            if (s > top) {
                top = s;
                old = p;
            }
        }
        if (disc == null) return;
        Song s = version(old == null ? disc : old.song, mother);
        s.alsoFrom = disc;
        for (String verse : disc.verses) {
            if (s.verses.contains(verse)) continue;
            s.verses.add(Math.min(s.verses.size(), disc.verses.indexOf(verse)), verse);
            if (gone.contains(verse)) {
                gone.remove(verse);
                v.log(Kind.VERSE_RETURNED, List.of(mother), heard, originOf(verse)).what(verse);
            }
        }
    }
}
