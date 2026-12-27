package zanoc;

import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * A small deterministic random source (xoshiro256**). The same seed always
 * grows the same village, which is what lets every event be traced and retold.
 */
final class Rng {
    private long a, b, c, d;
    private double spare = Double.NaN;

    Rng(long seed) {
        long s = seed;
        a = mix(s += 0x9E3779B97F4A7C15L);
        b = mix(s += 0x9E3779B97F4A7C15L);
        c = mix(s += 0x9E3779B97F4A7C15L);
        d = mix(s + 0x9E3779B97F4A7C15L);
    }

    /** An independent stream for one purpose, so that touching one subsystem does not reshuffle another. */
    static Rng of(long seed, String purpose) {
        long h = seed ^ 0xCBF29CE484222325L;
        for (int i = 0; i < purpose.length(); i++) h = (h ^ purpose.charAt(i)) * 0x100000001B3L;
        return new Rng(mix(h));
    }

    private static long mix(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    long next() {
        long result = Long.rotateLeft(b * 5, 7) * 9;
        long t = b << 17;
        c ^= a;
        d ^= b;
        b ^= c;
        a ^= d;
        c ^= t;
        d = Long.rotateLeft(d, 45);
        return result;
    }

    /** Uniform in [0, 1). */
    double unit() {
        return (next() >>> 11) * 0x1.0p-53;
    }

    int below(int n) {
        return (int) (unit() * n);
    }

    /** Uniform integer, both ends included. */
    int between(int lo, int hi) {
        return lo + below(hi - lo + 1);
    }

    double range(double lo, double hi) {
        return lo + unit() * (hi - lo);
    }

    boolean chance(double p) {
        return unit() < p;
    }

    /** Standard normal, by the polar method. */
    double gauss() {
        if (!Double.isNaN(spare)) {
            double g = spare;
            spare = Double.NaN;
            return g;
        }
        double u, v, s;
        do {
            u = unit() * 2 - 1;
            v = unit() * 2 - 1;
            s = u * u + v * v;
        } while (s >= 1 || s == 0);
        double m = Math.sqrt(-2 * Math.log(s) / s);
        spare = v * m;
        return u * m;
    }

    <T> T pick(List<T> items) {
        return items.get(below(items.size()));
    }

    @SafeVarargs
    final <T> T pick(T... items) {
        return items[below(items.length)];
    }

    /** Picks in proportion to weight; null when nothing has any weight. */
    <T> T weighted(List<T> items, ToDoubleFunction<T> weight) {
        double total = 0;
        for (T t : items) total += Math.max(0, weight.applyAsDouble(t));
        if (total <= 0) return null;
        double r = unit() * total;
        for (T t : items) {
            r -= Math.max(0, weight.applyAsDouble(t));
            if (r < 0) return t;
        }
        return items.get(items.size() - 1);
    }

    <T> void shuffle(List<T> items) {
        for (int i = items.size() - 1; i > 0; i--) {
            int j = below(i + 1);
            T t = items.get(i);
            items.set(i, items.get(j));
            items.set(j, t);
        }
    }
}
