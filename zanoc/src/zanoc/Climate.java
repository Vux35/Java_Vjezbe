package zanoc;

/**
 * Weather for every day of three hundred years at about 950 metres. The bad
 * winters, dry summers and volcano years that are known from that part of
 * Europe are placed where they belong; everything between them is drawn.
 */
final class Climate {
    static final int YEARS = 304;
    static final int DAYS = Cal.LAST + 400;

    final float[] temp = new float[DAYS];
    final float[] rain = new float[DAYS];
    final float[] snow = new float[DAYS];
    /** One is an ordinary harvest. */
    final double[] harvest = new double[YEARS];
    /** Deepest snow of the winter that ends in this year, centimetres. */
    final float[] deepest = new float[YEARS];
    final double[] winterMean = new double[YEARS];
    final double[] summerRain = new double[YEARS];

    // {year, winter anomaly in degrees, extra snowfall factor}
    private static final double[][] WINTERS = {
            {1729, -2.2, 1.2}, {1740, -4.6, 1.2}, {1755, -2.4, 1.1}, {1766, -2.4, 1.0}, {1784, -3.8, 1.6}, {1789, -4.1, 1.2},
            {1795, -3.2, 1.2}, {1799, -2.6, 1.3}, {1814, -2.6, 1.2}, {1816, -1.8, 1.4}, {1823, -2.2, 1.0},
            {1830, -4.4, 1.3}, {1838, -2.6, 1.0}, {1845, -2.2, 1.5}, {1850, -2.4, 1.1}, {1864, -2.8, 1.1},
            {1880, -4.2, 1.1}, {1891, -3.4, 1.3}, {1893, -3.0, 1.2}, {1895, -2.4, 1.5}, {1907, -2.2, 1.4},
            {1917, -1.8, 1.3}, {1929, -4.8, 1.8}, {1940, -3.1, 1.2}, {1942, -4.4, 1.4}, {1947, -3.0, 1.2}, {1954, -3.4, 2.1},
            {1956, -3.8, 1.6}, {1963, -3.8, 1.5}, {1985, -3.2, 1.3}, {2005, -1.8, 1.6}, {2012, -2.6, 2.4},
            {2017, -2.0, 1.1}};
    // {year, summer anomaly in degrees, rain factor}
    private static final double[][] SUMMERS = {
            {1746, 1.6, 0.45}, {1761, 1.2, 0.5}, {1779, 1.4, 0.5}, {1783, -0.8, 0.8}, {1794, 1.5, 0.5}, {1802, 1.8, 0.4},
            {1813, -1.4, 1.5}, {1816, -3.6, 1.8}, {1817, -1.6, 1.3}, {1834, 2.0, 0.35}, {1841, 1.2, 0.55}, {1861, 1.5, 0.45},
            {1879, -0.5, 0.6}, {1887, 1.0, 0.5}, {1904, 1.7, 0.4}, {1928, 1.8, 0.35}, {1946, 1.8, 0.35}, {1950, 2.0, 0.3},
            {1952, 1.8, 0.4}, {1990, 1.0, 0.45}, {1993, 1.0, 0.45}, {2000, 1.4, 0.35}, {2003, 1.6, 0.45}, {2007, 1.6, 0.4},
            {2012, 1.6, 0.35}, {2017, 1.4, 0.4}, {2024, 1.8, 0.5}};

    Climate() {
        Rng r = new Rng(9091);
        double[] wAnom = new double[YEARS], wSnow = new double[YEARS], sAnom = new double[YEARS], sRain = new double[YEARS];
        double carry = 0;
        for (int y = 0; y < YEARS; y++) {
            carry = carry * 0.3 + r.gauss() * 1.25;
            wAnom[y] = Math.max(-2.0, carry);
            wSnow[y] = Math.max(0.5, 1 + r.gauss() * 0.22);
            sAnom[y] = r.gauss() * 0.7;
            sRain[y] = Math.max(0.55, 1 + r.gauss() * 0.24);
        }
        for (double[] w : WINTERS) {
            wAnom[(int) w[0] - 1726] = w[1];
            wSnow[(int) w[0] - 1726] = w[2];
        }
        for (double[] s : SUMMERS) {
            sAnom[(int) s[0] - 1726] = s[1];
            sRain[(int) s[0] - 1726] = s[2];
        }
        double drift = 0, depth = 0;
        boolean wet = false;
        for (int d = 0; d < DAYS; d++) {
            int y = Cal.year(d) - 1726, doy = Cal.doy(d);
            double season = Math.cos((doy - 20) / 365.25 * Math.PI * 2); // 1 in January, -1 in July
            double winterness = Math.max(0, season), summerness = Math.max(0, -season);
            int wy = Math.min(YEARS - 1, doy > 300 ? y + 1 : y);
            double anom = wAnom[wy] * winterness + sAnom[y] * summerness;
            drift = drift * 0.78 + r.gauss() * (2.3 + 0.6 * winterness);
            double t = 6.4 - 9.6 * season + trend(1726 + y) + anom + drift;
            double base = 0.31 + 0.07 * Math.cos((doy - 330) / 365.25 * Math.PI * 2);
            double factor = summerness > 0.25 ? sRain[y] : winterness > 0.25 ? 0.4 + 0.6 * wSnow[wy] : 1;
            wet = r.chance((wet ? base + 0.24 : base * 0.86) * Math.min(1.35, Math.sqrt(factor)));
            double mm = wet ? -Math.log(1 - r.unit()) * (7.6 + 1.6 * Math.max(0, Math.cos((doy - 335) / 365.25 * Math.PI * 2))) * Math.sqrt(factor) : 0;
            if (wet && winterness > 0.25) t -= 0.6;
            temp[d] = (float) t;
            rain[d] = (float) mm;
            if (mm > 0 && t < 0.5) depth += mm * 0.92;
            depth *= 0.978;
            double melt = Math.max(0, t + 0.6) * 2.3 + (t > 1 ? mm * 0.2 : 0);
            depth = Math.max(0, depth - melt);
            snow[d] = (float) depth;
            if (wy < YEARS && (doy > 300 || doy < 150)) deepest[wy] = Math.max(deepest[wy], (float) depth);
        }
        for (int y = 0; y < YEARS; y++) {
            int year = 1726 + y;
            double warm = 0, wetness = 0, w = 0;
            int n = 0, m = 0;
            for (int d = Cal.of(year, 5, 1); d < Cal.of(year, 9, 1) && d < DAYS; d++) {
                warm += temp[d];
                wetness += rain[d];
                n++;
            }
            for (int d = Math.max(0, Cal.of(year, 1, 1) - 31); d < Cal.of(year, 3, 1) && d < DAYS; d++) {
                w += temp[d];
                m++;
            }
            warm /= Math.max(1, n);
            winterMean[y] = w / Math.max(1, m);
            summerRain[y] = wetness;
            double byWarmth = 1 - 0.045 * Math.pow(Math.min(0, warm - 13.6), 2) - 0.02 * Math.pow(Math.max(0, warm - 17), 2);
            double byRain = wetness < 270 ? 1 - 0.0040 * (270 - wetness) : 1 - 0.0008 * Math.max(0, wetness - 480);
            harvest[y] = Math.max(0.3, byWarmth * byRain * (1.05 + r.gauss() * 0.09));
        }
    }

    /** The slow change underneath: the end of the cold centuries, then the recent warming. */
    private static double trend(int year) {
        double t = -0.7;
        t += 0.7 * Terrain.smooth(1840, 1935, year);
        t += 1.9 * Terrain.smooth(1978, 2030, year);
        return t;
    }

    double harvestOf(int year) {
        return harvest[year - 1726];
    }

    boolean drought(int year) {
        return summerRain[year - 1726] < 185;
    }

    boolean hardWinter(int year) {
        return winterMean[year - 1726] < -6.4 || deepest[year - 1726] > 185;
    }
}
