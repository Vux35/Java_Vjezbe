package zanoc;

import java.util.HashMap;
import java.util.Map;

/**
 * The melody of the lullaby as one person had it: four lines of eight syllables,
 * in steps of the scale. It is worked out after everything else, from its own
 * dice, so that how a song was sung never changes what happened.
 */
final class Tune {
    private static final int[] FIRST = {
            2, 2, 3, 2, 1, 0, 1, 1,
            2, 2, 3, 2, 1, 0, 0, 0,
            3, 3, 4, 3, 2, 1, 2, 2,
            2, 1, 2, 1, 0, -1, 0, 0};

    final int[] steps;
    /** 0: the old narrow tuning nobody wrote down. 1: the scale of the radio. */
    final double tempered;
    /** Syllables a minute. */
    final double pace;

    private Tune(int[] steps, double tempered, double pace) {
        this.steps = steps;
        this.tempered = tempered;
        this.pace = pace;
    }

    static Map<Song, Tune> all(Village v) {
        Map<Song, Tune> out = new HashMap<>();
        for (Song s : v.songs) {
            if (s.from == null) {
                out.put(s, new Tune(FIRST.clone(), 0, 76));
                continue;
            }
            Tune t = out.get(s.from);
            if (s.from.carrier == s.carrier) {
                out.put(s, t);
                continue;
            }
            Rng r = Rng.of(v.seed * 31 + s.id, "tune");
            out.put(s, t.handedOn(s, r, s.alsoFrom == null ? null : out.get(s.alsoFrom)));
        }
        return out;
    }

    private Tune handedOn(Song s, Rng r, Tune also) {
        int[] n = steps.clone();
        double slack = 1 - s.faith;
        // Whoever learned it half asleep, or from a poor singer, fills the gaps with what sounds right.
        int slips = (int) Math.round(slack * 5.5 + r.unit() * 0.9);
        for (int i = 0; i < slips; i++) {
            int at = r.below(31);
            int to = n[at] + (r.chance(0.5) ? 1 : -1);
            if (to < -2 || to > 6) continue;
            int before = at == 0 ? to : n[at - 1], after = n[at + 1];
            if (Math.abs(to - before) > 3 || Math.abs(to - after) > 3) continue;
            n[at] = to;
        }
        // The last note always comes home.
        n[31] = 0;
        double year = Cal.year(s.day);
        double radio = Terrain.smooth(1930, 1990, year);
        double t = Math.min(1, tempered + radio * 0.22 * (0.5 + r.unit()));
        // Under the influence of the radio, lines start to reach upward and end where one expects them to.
        if (radio > 0.3 && r.chance(0.35 * radio)) {
            int line = r.below(3);
            int peak = line * 8 + 2 + r.below(2);
            n[peak] = Math.min(5, n[peak] + 1);
        }
        double p = Math.max(56, Math.min(104, pace + r.gauss() * 4 + (76 - pace) * 0.08));
        if (also != null) {
            // Two versions in one kitchen: the first half as it was, the second as it had become.
            System.arraycopy(also.steps, 0, n, 0, 16);
            t = (t + also.tempered) / 2;
        }
        return new Tune(n, t, p);
    }

    /** Eight letters a line, one per syllable: a is two steps below home, c is home. */
    String letters() {
        StringBuilder s = new StringBuilder();
        for (int k : steps) s.append((char) ('c' + k));
        return s.toString();
    }
}
