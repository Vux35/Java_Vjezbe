package zanoc;

/** A look at the weather before anyone has to live in it. */
final class ClimatePreview {
    public static void main(String[] args) {
        long t0 = System.nanoTime();
        Climate c = new Climate();
        System.out.println("climate in " + (System.nanoTime() - t0) / 1_000_000 + " ms");
        int hard = 0, dry = 0;
        for (int y = 1727; y <= 2026; y++) {
            boolean h = c.hardWinter(y), d = c.drought(y);
            if (h) hard++;
            if (d) dry++;
            if (h || d || c.harvestOf(y) < 0.7)
                System.out.printf("%d%s%s/%.0f/%.0fcm/%.0fmm/%.2f  ", y, h ? "H" : "", d ? "D" : "", c.winterMean[y - 1726],
                        c.deepest[y - 1726], c.summerRain[y - 1726], c.harvestOf(y));
        }
        double[] all = new double[300], h = new double[300], rn = new double[300];
        for (int i = 0; i < 300; i++) {
            all[i] = c.deepest[i + 1];
            h[i] = c.harvest[i + 1];
            rn[i] = c.summerRain[i + 1];
        }
        java.util.Arrays.sort(all);
        java.util.Arrays.sort(h);
        java.util.Arrays.sort(rn);
        System.out.printf("%ndeepest p10 %.0f p50 %.0f p90 %.0f max %.0f; harvest p10 %.2f p50 %.2f p90 %.2f; rain p10 %.0f p50 %.0f p90 %.0f",
                all[30], all[150], all[270], all[299], h[30], h[150], h[270], rn[30], rn[150], rn[270]);
        double[] sums = new double[6];
        for (int y = 1727; y <= 2026; y++) sums[(y - 1727) / 50] += c.deepest[y - 1726] / 50.0;
        System.out.printf("%nhard %d dry %d; mean deepest snow by half century: %.0f %.0f %.0f %.0f %.0f %.0f%n", hard, dry, sums[0], sums[1], sums[2], sums[3], sums[4], sums[5]);
    }
}
