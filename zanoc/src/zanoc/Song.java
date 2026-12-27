package zanoc;

import java.util.ArrayList;
import java.util.List;

/** One person's version of the lullaby. */
final class Song {
    final int id;
    final Song from;
    final Person carrier;
    final int day;
    /** Which verses, in what order. */
    final List<String> verses = new ArrayList<>();
    /** What was lost, added or bent on the way here. */
    final List<String> lost = new ArrayList<>();
    String added = "";
    Event addedBecause;
    /** 0..1: how much of the tune survived the handing over. */
    double faith = 1;
    Song alsoFrom;

    Song(int id, Song from, Person carrier, int day) {
        this.id = id;
        this.from = from;
        this.carrier = carrier;
        this.day = day;
        if (from != null) verses.addAll(from.verses);
    }

    int generation() {
        int n = 0;
        for (Song s = from; s != null; s = s.from) n++;
        return n;
    }
}
