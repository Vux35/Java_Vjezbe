package zanoc;

import java.nio.file.Path;

/** Draws the bare valley, to see whether anyone would want to live there. */
final class TerrainPreview {
    public static void main(String[] args) throws Exception {
        long t0 = System.currentTimeMillis();
        Terrain t = Terrain.load(Path.of(args[0]));
        System.out.println("terrain in " + (System.currentTimeMillis() - t0) + " ms");
        int n = Terrain.N;
        byte[] px = new byte[n * n * 3];
        for (int j = 0; j < n; j++) {
            for (int i = 0; i < n; i++) {
                int k = j * n + i, o = ((n - 1 - j) * n + i) * 3;
                int l = Math.max(0, i - 1), r = Math.min(n - 1, i + 1), d = Math.max(0, j - 1), u = Math.min(n - 1, j + 1);
                double gx = (t.height[j * n + r] - t.height[j * n + l]) / 10, gy = (t.height[u * n + i] - t.height[d * n + i]) / 10;
                double len = Math.sqrt(gx * gx + gy * gy + 1);
                double light = Math.max(0, (gx * 0.5 - gy * 0.6 + 0.62) / len);
                double w = t.winterSun[(j / 2) * Terrain.M + i / 2];
                double cr = 90 + 120 * light + (w > 0 ? 25 : -25), cg = 95 + 120 * light + (w > 0 ? 15 : -20), cb = 90 + 100 * light + (w > 0 ? -20 : 30);
                if (t.isStream(k)) {
                    cr = 30;
                    cg = 90;
                    cb = 200;
                }
                double av = t.avalanche[k];
                if (av > 0.05) {
                    cr = cr * (1 - av * 0.6) + 255 * av * 0.6;
                    cg *= 1 - av * 0.4;
                    cb *= 1 - av * 0.4;
                }
                double c = t.height[k] % 50;
                if (c < 1.8) {
                    cr *= 0.8;
                    cg *= 0.8;
                    cb *= 0.8;
                }
                px[o] = clamp(cr);
                px[o + 1] = clamp(cg);
                px[o + 2] = clamp(cb);
            }
        }
        Png.rgb(Path.of(args[1]), n, n, px);
        float lo = 1e9f, hi = -1e9f;
        for (float h : t.height) {
            lo = Math.min(lo, h);
            hi = Math.max(hi, h);
        }
        System.out.printf("heights %.0f to %.0f%n", lo, hi);
        int dark = 0;
        for (float w : t.winterSun) if (w == 0) dark++;
        System.out.printf("cells without midwinter sun: %.1f%%%n", 100.0 * dark / t.winterSun.length);
        for (double y = 900; y < 1900; y += 50) {
            StringBuilder s = new StringBuilder(String.format("%5.0f ", y));
            for (double x = 700; x < 2000; x += 100) {
                int k = Terrain.cell(x, y);
                s.append(String.format(" %4.1f/%2.0f", t.winterSunAt(x, y), Math.toDegrees(t.slope[k])));
            }
            System.out.println(s);
        }
    }

    static byte clamp(double v) {
        return (byte) Math.max(0, Math.min(255, v));
    }
}
