package zanoc;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.PriorityQueue;

/**
 * The valley: 2560 by 2560 metres on a 5 metre grid. X runs east, Y runs north.
 * A stream runs west to east. South of it stands the wall of Mrkuša, high enough
 * to hide the midwinter sun; north of it lies a gentle bench that faces south.
 * There is one valley for every possible village: only the people differ.
 */
final class Terrain {
    static final int N = 512;
    static final double CELL = 5.0;
    static final double SIZE = N * CELL;
    static final int AZIMUTHS = 72;
    /** Horizon and exposure maps are kept at half resolution. */
    static final int M = N / 2;

    final float[] height = new float[N * N];
    final float[] flow = new float[N * N];
    final float[] slope = new float[N * N];
    /** Distance to the nearest stream cell, in metres, and height above it. */
    final float[] toWater = new float[N * N];
    final float[] aboveWater = new float[N * N];
    /** Angle of the skyline, per half-resolution cell and direction, in radians. */
    final float[] horizon = new float[M * M * AZIMUTHS];
    /** Hours of direct sun around midwinter and over the whole year, per day. */
    final float[] winterSun = new float[M * M];
    final float[] yearSun = new float[M * M];
    /** How often a slide starting anywhere above would run through this cell, 0..1. */
    final float[] avalanche = new float[N * N];

    static final double STREAM_AREA = 9000;

    private Terrain() {
    }

    static Terrain load(Path cache) throws IOException {
        Terrain t = new Terrain();
        if (cache != null && Files.exists(cache)) {
            t.read(cache);
            return t;
        }
        t.raise();
        t.rain(260_000);
        t.relax();
        t.drain();
        t.measure();
        t.lookAround();
        t.sunlight();
        t.slides();
        if (cache != null) t.write(cache);
        return t;
    }

    // ---- shape -------------------------------------------------------------

    /** Northing of the valley axis at a given easting. */
    static double axis(double x) {
        double u = x / SIZE;
        return 960 + 70 * Math.sin(u * 5.6 + 0.5) + 150 * u - 60 * Math.exp(-u * 6)
                + 26 * Math.sin(u * 19 + 1.1) + 13 * Math.sin(u * 41 + 0.4);
    }

    /** Elevation of the valley floor at a given easting. */
    static double floor(double x) {
        double u = x / SIZE;
        return 1010 - 120 * u + 240 * Math.exp(-Math.pow(u / 0.13, 2));
    }

    private void raise() {
        Noise big = new Noise(1726), fine = new Noise(2026), warp = new Noise(77);
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                double x = (i + 0.5) * CELL, y = (j + 0.5) * CELL;
                double wx = x + 70 * warp.fbm(x / 420, y / 420, 3);
                double wy = y + 70 * warp.fbm(x / 420 + 40, y / 420 - 13, 3);
                double s = wy - axis(x);
                double base = floor(wx);
                double lift;
                if (s < 0) {
                    // The shaded side: a wall with a crest that wanders, and one notch in it.
                    double d = -s;
                    double crest = 628 + 60 * big.fbm(wx / 520, 3.3, 3) * 2
                            + 60 * Math.exp(-Math.pow((wx - 860) / 260, 2))
                            + 45 * Math.exp(-Math.pow((wx - 1750) / 230, 2))
                            - 120 * smooth(1900, 2560, wx);
                    crest -= 74 * Math.exp(-Math.pow((wx - 1290) / 58, 2));
                    lift = crest * Math.pow(smooth(20, 900, d), 1.12);
                    lift -= 0.10 * Math.max(0, d - 900);
                } else {
                    // The sunny side: bank, bench, then pasture up to the north ridge.
                    double edge = 455 + 130 * big.fbm(wx / 380, 7.7, 3);
                    lift = 13 * smooth(8, 60, s)
                            + 62 * smooth(60, 520, s)
                            + 345 * Math.pow(smooth(edge, 1500, s), 1.22)
                            + 26 * smooth(40, 220, s) * big.fbm(wx / 240 + 5, wy / 240, 3);
                    // Three brooks come down through it.
                    lift -= brook(x, s, 560, 15, 60, 0.2) + brook(x, s, 1245, 11, 38, 1.9)
                            + brook(x, s, 2010, 16, 64, 4.0);
                }
                double wild = smooth(40, 260, lift);
                double rock = big.ridged(wx / 330, wy / 330, 5) - 0.45;
                double bumps = fine.fbm(x / 130, y / 130, 4);
                double swell = 46 * big.fbm(wx / 560 - 9, wy / 560 + 4, 3) * smooth(120, 420, lift);
                height[j * N + i] = (float) (base + lift + swell + wild * (165 * rock) * (s < 0 ? 1.0 : 0.66)
                        + bumps * (5 + 24 * wild));
            }
        }
    }

    /** Depth of a side gully that wanders as it climbs. */
    private static double brook(double x, double s, double at, double depth, double width, double phase) {
        double centre = at + 55 * Math.sin(s / 170 + phase) + 0.10 * s;
        double q = (x - centre) / width;
        return depth * Math.exp(-q * q) * smooth(20, 240, s) * (1 - 0.4 * smooth(700, 1300, s));
    }

    static double smooth(double lo, double hi, double v) {
        double t = Math.max(0, Math.min(1, (v - lo) / (hi - lo)));
        return t * t * (3 - 2 * t);
    }

    /** Hydraulic erosion: many drops of rain, each carrying a little of the mountain with it. */
    private void rain(int drops) {
        Rng r = new Rng(43);
        int radius = 3;
        int side = radius * 2 + 1;
        double[] brush = new double[side * side];
        double total = 0;
        for (int q = 0; q < brush.length; q++) {
            double dx = q % side - radius, dy = q / side - radius;
            brush[q] = Math.max(0, radius - Math.hypot(dx, dy));
            total += brush[q];
        }
        for (int q = 0; q < brush.length; q++) brush[q] /= total;

        for (int n = 0; n < drops; n++) {
            double px = r.range(1, N - 2), py = r.range(1, N - 2);
            double dx = 0, dy = 0, speed = 1, water = 1, load = 0;
            for (int life = 0; life < 64; life++) {
                int cx = (int) px, cy = (int) py;
                double u = px - cx, v = py - cy;
                int k = cy * N + cx;
                double nw = height[k], ne = height[k + 1], sw = height[k + N], se = height[k + N + 1];
                double gx = (ne - nw) * (1 - v) + (se - sw) * v;
                double gy = (sw - nw) * (1 - u) + (se - ne) * u;
                double here = nw * (1 - u) * (1 - v) + ne * u * (1 - v) + sw * (1 - u) * v + se * u * v;
                dx = dx * 0.08 - gx * 0.92;
                dy = dy * 0.08 - gy * 0.92;
                double len = Math.hypot(dx, dy);
                if (len < 1e-9) break;
                dx /= len;
                dy /= len;
                px += dx;
                py += dy;
                if (px < 1 || py < 1 || px >= N - 2 || py >= N - 2) break;
                double there = bilinear(px, py);
                double drop = there - here;
                double capacity = Math.max(-drop, 0.05) * speed * water * 1.6;
                if (load > capacity || drop > 0) {
                    double lay = drop > 0 ? Math.min(drop, load) : (load - capacity) * 0.28;
                    load -= lay;
                    height[k] += (float) (lay * (1 - u) * (1 - v));
                    height[k + 1] += (float) (lay * u * (1 - v));
                    height[k + N] += (float) (lay * (1 - u) * v);
                    height[k + N + 1] += (float) (lay * u * v);
                } else {
                    double take = Math.min((capacity - load) * 0.24, -drop);
                    for (int q = 0; q < brush.length; q++) {
                        if (brush[q] == 0) continue;
                        int bx = cx + q % side - radius, by = cy + q / side - radius;
                        if (bx < 0 || by < 0 || bx >= N || by >= N) continue;
                        height[by * N + bx] -= (float) (take * brush[q]);
                    }
                    load += take;
                }
                speed = Math.sqrt(Math.max(0, speed * speed - drop * 0.9));
                speed = Math.min(speed, 6);
                water *= 0.985;
            }
        }
    }

    double bilinear(double px, double py) {
        px = Math.max(0, Math.min(N - 1.001, px));
        py = Math.max(0, Math.min(N - 1.001, py));
        int cx = (int) px, cy = (int) py;
        double u = px - cx, v = py - cy;
        int k = cy * N + cx;
        return height[k] * (1 - u) * (1 - v) + height[k + 1] * u * (1 - v)
                + height[k + N] * (1 - u) * v + height[k + N + 1] * u * v;
    }

    /** Height in metres at a position in metres. */
    double at(double x, double y) {
        return bilinear(x / CELL - 0.5, y / CELL - 0.5);
    }

    /** Loose rock slides until no slope is steeper than it can hold. */
    private void relax() {
        double hold = Math.tan(Math.toRadians(52)) * CELL;
        for (int pass = 0; pass < 12; pass++) {
            for (int j = 1; j < N - 1; j++) {
                for (int i = 1; i < N - 1; i++) {
                    int k = j * N + i;
                    for (int d : new int[]{1, -1, N, -N}) {
                        double diff = height[k] - height[k + d];
                        if (diff > hold) {
                            float move = (float) ((diff - hold) * 0.25);
                            height[k] -= move;
                            height[k + d] += move;
                        }
                    }
                }
            }
        }
    }

    /** Fills hollows so that water always finds a way out, then follows it. */
    private void drain() {
        boolean[] done = new boolean[N * N];
        PriorityQueue<long[]> open = new PriorityQueue<>((p, q) -> Long.compare(p[0], q[0]));
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                if (i == 0 || j == 0 || i == N - 1 || j == N - 1) {
                    int k = j * N + i;
                    done[k] = true;
                    open.add(new long[]{(long) (height[k] * 1e5), k});
                }
            }
        }
        int[] order = new int[N * N];
        int n = 0;
        int[] di = {1, -1, 0, 0, 1, 1, -1, -1}, dj = {0, 0, 1, -1, 1, -1, 1, -1};
        while (!open.isEmpty()) {
            int k = (int) open.poll()[1];
            order[n++] = k;
            int i = k % N, j = k / N;
            for (int d = 0; d < 8; d++) {
                int a = i + di[d], b = j + dj[d];
                if (a < 0 || b < 0 || a >= N || b >= N) continue;
                int q = b * N + a;
                if (done[q]) continue;
                done[q] = true;
                if (height[q] <= height[k]) height[q] = height[k] + 0.004f;
                open.add(new long[]{(long) (height[q] * 1e5), q});
            }
        }
        java.util.Arrays.fill(flow, 1);
        for (int o = n - 1; o >= 0; o--) {
            int k = order[o], i = k % N, j = k / N, best = -1;
            double steep = 0;
            for (int d = 0; d < 8; d++) {
                int a = i + di[d], b = j + dj[d];
                if (a < 0 || b < 0 || a >= N || b >= N) continue;
                int q = b * N + a;
                double g = (height[k] - height[q]) / (d < 4 ? 1 : 1.41421356);
                if (g > steep) {
                    steep = g;
                    best = q;
                }
            }
            if (best >= 0) flow[best] += flow[k];
        }
        // Streams cut themselves a bed.
        for (int k = 0; k < N * N; k++) {
            if (flow[k] > 1500) height[k] -= (float) Math.min(2.2, 0.35 * Math.log(flow[k] / 1500.0) + 0.3);
        }
    }

    boolean isStream(int k) {
        return flow[k] > STREAM_AREA;
    }

    private void measure() {
        for (int j = 0; j < N; j++) {
            for (int i = 0; i < N; i++) {
                int l = Math.max(0, i - 1), r = Math.min(N - 1, i + 1);
                int d = Math.max(0, j - 1), u = Math.min(N - 1, j + 1);
                double gx = (height[j * N + r] - height[j * N + l]) / ((r - l) * CELL);
                double gy = (height[u * N + i] - height[d * N + i]) / ((u - d) * CELL);
                slope[j * N + i] = (float) Math.atan(Math.hypot(gx, gy));
            }
        }
        // Distance to water by a two-pass sweep that also carries the water's height along.
        float[] level = new float[N * N];
        for (int k = 0; k < N * N; k++) {
            toWater[k] = isStream(k) ? 0 : 1e9f;
            level[k] = height[k];
        }
        for (int pass = 0; pass < 2; pass++) {
            for (int j = 0; j < N; j++) for (int i = 0; i < N; i++) sweep(level, i, j, -1);
            for (int j = N - 1; j >= 0; j--) for (int i = N - 1; i >= 0; i--) sweep(level, i, j, 1);
        }
        for (int k = 0; k < N * N; k++) aboveWater[k] = height[k] - level[k];
    }

    private void sweep(float[] level, int i, int j, int s) {
        int k = j * N + i;
        int[][] near = {{s, 0}, {0, s}, {s, s}, {-s, s}};
        for (int[] n : near) {
            int a = i + n[0], b = j + n[1];
            if (a < 0 || b < 0 || a >= N || b >= N) continue;
            int q = b * N + a;
            float d = toWater[q] + (float) (CELL * (n[0] != 0 && n[1] != 0 ? 1.41421356 : 1));
            if (d < toWater[k]) {
                toWater[k] = d;
                level[k] = level[q];
            }
        }
    }

    // ---- sky ---------------------------------------------------------------

    private void lookAround() {
        for (int a = 0; a < AZIMUTHS; a++) {
            double az = Math.toRadians(a * 360.0 / AZIMUTHS); // from north, clockwise
            double dx = Math.sin(az), dy = Math.cos(az);
            for (int j = 0; j < M; j++) {
                for (int i = 0; i < M; i++) {
                    double x = (i * 2 + 1) * CELL, y = (j * 2 + 1) * CELL;
                    horizon[(j * M + i) * AZIMUTHS + a] = (float) skyline(x, y, dx, dy);
                }
            }
        }
    }

    /** Angle above level at which the land gives way to sky, looking one way from one place. */
    double skyline(double x, double y, double dx, double dy) {
        double h0 = at(x, y) + 1.6, best = 0;
        for (double d = 12; d < 2600; d += 6 + d * 0.022) {
            double px = x + dx * d, py = y + dy * d;
            if (px < 0 || py < 0 || px >= SIZE || py >= SIZE) break;
            best = Math.max(best, (at(px, py) - h0) / d);
        }
        return Math.atan(best);
    }

    double horizonAt(int cell, double azimuth) {
        double f = azimuth / (Math.PI * 2) * AZIMUTHS;
        f = ((f % AZIMUTHS) + AZIMUTHS) % AZIMUTHS;
        int a = (int) f;
        double t = f - a;
        return horizon[cell * AZIMUTHS + a] * (1 - t) + horizon[cell * AZIMUTHS + (a + 1) % AZIMUTHS] * t;
    }

    private void sunlight() {
        int midwinter = Cal.of(1800, 12, 21);
        int[] sample = {midwinter, midwinter + 45, midwinter + 90, midwinter + 135, midwinter + 182};
        double step = 1 / 6.0;
        for (int s = 0; s < sample.length; s++) {
            for (double t = 3; t < 21; t += step) {
                double[] sun = Sky.sun(sample[s], t);
                if (sun[0] <= 0) continue;
                for (int c = 0; c < M * M; c++) {
                    if (sun[0] > horizonAt(c, sun[1])) {
                        if (s == 0) winterSun[c] += (float) step;
                        yearSun[c] += (float) (step / sample.length);
                    }
                }
            }
        }
    }

    double winterSunAt(double x, double y) {
        return winterSun[half(x, y)];
    }

    double yearSunAt(double x, double y) {
        return yearSun[half(x, y)];
    }

    static int half(double x, double y) {
        int i = (int) Math.max(0, Math.min(M - 1, x / (CELL * 2)));
        int j = (int) Math.max(0, Math.min(M - 1, y / (CELL * 2)));
        return j * M + i;
    }

    static int cell(double x, double y) {
        int i = (int) Math.max(0, Math.min(N - 1, x / CELL));
        int j = (int) Math.max(0, Math.min(N - 1, y / CELL));
        return j * N + i;
    }

    /**
     * On which days of the dark season the sun fails to clear the ridge at a spot.
     * Returns {last day seen, first day seen again} as day-of-winter offsets from
     * 21 December, or null where it never hides.
     */
    int[] darkSeason(double x, double y) {
        long key = Math.round(x * 8) << 20 | Math.round(y * 8);
        int[] known = shade.computeIfAbsent(key, k -> measureDarkSeason(x, y));
        return known.length == 0 ? null : known.clone();
    }

    /** The answer for a spot never changes, and it takes a while to work out. */
    private final java.util.Map<Long, int[]> shade = new java.util.concurrent.ConcurrentHashMap<>();

    private int[] measureDarkSeason(double x, double y) {
        int solstice = Cal.of(1800, 12, 21);
        if (sunMinutes(x, y, solstice) > 0) return new int[0];
        int gone = 0, back = 0;
        while (gone > -80 && sunMinutes(x, y, solstice + gone) == 0) gone--;
        while (back < 80 && sunMinutes(x, y, solstice + back) == 0) back++;
        return new int[]{gone, back};
    }

    /** Minutes of direct sun on one day at one spot. */
    int sunMinutes(double x, double y, int day) {
        int minutes = 0;
        for (double t = 5; t < 19; t += 1 / 30.0) {
            double[] s = Sky.sun(day, t);
            if (s[0] <= 0.01) continue;
            if (s[0] > skyline(x, y, Math.sin(s[1]), Math.cos(s[1]))) minutes += 2;
        }
        return minutes;
    }

    // ---- snow --------------------------------------------------------------

    /** Lets a few thousand slides go and counts where they run. */
    private void slides() {
        Rng r = new Rng(1929);
        int released = 0;
        for (int tries = 0; tries < 2_000_000 && released < 24_000; tries++) {
            double x = r.range(30, SIZE - 30), y = r.range(30, SIZE - 30);
            int k = cell(x, y);
            double deg = Math.toDegrees(slope[k]);
            if (deg < 31 || deg > 50) continue;
            released++;
            double vx = 0, vy = 0;
            for (int step = 0; step < 900; step++) {
                int c = cell(x, y);
                avalanche[c] += 1;
                double e = 6;
                double gx = (at(x + e, y) - at(x - e, y)) / (2 * e), gy = (at(x, y + e) - at(x, y - e)) / (2 * e);
                vx += (-gx * 9.8 + r.gauss() * 1.2) * 0.35;
                vy += (-gy * 9.8 + r.gauss() * 1.2) * 0.35;
                double v = Math.hypot(vx, vy);
                double drag = 0.30 * 9.8 * 0.35 + 0.006 * v * v * 0.35;
                if (v <= drag) break;
                vx *= (v - drag) / v;
                vy *= (v - drag) / v;
                x += vx * 0.35;
                y += vy * 0.35;
                if (x < 5 || y < 5 || x > SIZE - 5 || y > SIZE - 5) break;
            }
        }
        float[] blur = avalanche.clone();
        for (int j = 2; j < N - 2; j++) {
            for (int i = 2; i < N - 2; i++) {
                float s = 0;
                for (int b = -2; b <= 2; b++) for (int a = -2; a <= 2; a++) s += avalanche[(j + b) * N + i + a];
                blur[j * N + i] = s / 25;
            }
        }
        float top = 0;
        for (float f : blur) top = Math.max(top, f);
        for (int k = 0; k < blur.length; k++) avalanche[k] = (float) Math.min(1, blur[k] / (top * 0.25));
    }

    // ---- cache -------------------------------------------------------------

    private float[][] fields() {
        return new float[][]{height, flow, slope, toWater, aboveWater, horizon, winterSun, yearSun, avalanche};
    }

    private void write(Path file) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        try (DataOutputStream out = new DataOutputStream(new BufferedOutputStream(Files.newOutputStream(file), 1 << 20))) {
            for (float[] f : fields()) for (float v : f) out.writeFloat(v);
        }
    }

    private void read(Path file) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(Files.newInputStream(file), 1 << 20))) {
            for (float[] f : fields()) for (int i = 0; i < f.length; i++) f[i] = in.readFloat();
        }
    }
}
