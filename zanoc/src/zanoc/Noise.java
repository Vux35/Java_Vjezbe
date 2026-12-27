package zanoc;

/** Gradient noise and the usual sums of it. */
final class Noise {
    private final int seed;

    Noise(int seed) {
        this.seed = seed;
    }

    private double grad(int ix, int iy, double dx, double dy) {
        int h = ix * 374761393 + iy * 668265263 + seed * 1274126177;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        double angle = (h & 0xFFFF) / 65536.0 * Math.PI * 2;
        return Math.cos(angle) * dx + Math.sin(angle) * dy;
    }

    /** Roughly in [-1, 1]. */
    double at(double x, double y) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y);
        double fx = x - ix, fy = y - iy;
        double u = fx * fx * fx * (fx * (fx * 6 - 15) + 10);
        double v = fy * fy * fy * (fy * (fy * 6 - 15) + 10);
        double a = grad(ix, iy, fx, fy), b = grad(ix + 1, iy, fx - 1, fy);
        double c = grad(ix, iy + 1, fx, fy - 1), d = grad(ix + 1, iy + 1, fx - 1, fy - 1);
        return (a + (b - a) * u + ((c + (d - c) * u) - (a + (b - a) * u)) * v) * 1.5;
    }

    double fbm(double x, double y, int octaves) {
        double sum = 0, amp = 0.5;
        for (int i = 0; i < octaves; i++) {
            sum += amp * at(x, y);
            x = x * 2.03 + 17.1;
            y = y * 2.03 - 9.7;
            amp *= 0.5;
        }
        return sum;
    }

    /** Sharp crests, for rock. In [0, 1]. */
    double ridged(double x, double y, int octaves) {
        double sum = 0, amp = 0.5, prev = 1;
        for (int i = 0; i < octaves; i++) {
            double n = 1 - Math.abs(at(x, y));
            n *= n;
            sum += n * amp * prev;
            prev = n;
            x = x * 2.07 + 31.3;
            y = y * 2.07 + 11.9;
            amp *= 0.5;
        }
        return sum;
    }
}
