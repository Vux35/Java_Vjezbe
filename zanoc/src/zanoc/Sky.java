package zanoc;

import java.util.List;

/**
 * The real sky over 43° north, 19° east. Sun and moon follow the short series of
 * the Astronomical Almanac, which are good to a fraction of a degree across the
 * three centuries needed here.
 */
final class Sky {
    static final double LAT = Math.toRadians(42.95);
    static final double LON = 19.3; // degrees east

    private Sky() {
    }

    private static double sind(double d) {
        return Math.sin(Math.toRadians(d));
    }

    private static double cosd(double d) {
        return Math.cos(Math.toRadians(d));
    }

    /** Sun's {altitude, azimuth from north through east}, in radians. Hours are local mean time. */
    static double[] sun(int day, double hour) {
        double n = Cal.julian(day) - 2451545.0 + (hour - LON / 15) / 24;
        double l = 280.460 + 0.9856474 * n, g = 357.528 + 0.9856003 * n;
        double lambda = l + 1.915 * sind(g) + 0.020 * sind(2 * g);
        return horizontal(lambda, 0, n, hour);
    }

    /** Moon's {altitude, azimuth, lit fraction 0..1, age in days since new}. */
    static double[] moon(int day, double hour) {
        double n = Cal.julian(day) - 2451545.0 + (hour - LON / 15) / 24;
        double t = n / 36525;
        double lambda = 218.32 + 481267.881 * t
                + 6.29 * sind(135.0 + 477198.87 * t) - 1.27 * sind(259.3 - 413335.36 * t)
                + 0.66 * sind(235.7 + 890534.22 * t) + 0.21 * sind(269.9 + 954397.74 * t)
                - 0.19 * sind(357.5 + 35999.05 * t) - 0.11 * sind(186.5 + 966404.03 * t);
        double beta = 5.13 * sind(93.3 + 483202.02 * t) + 0.28 * sind(228.2 + 960400.89 * t)
                - 0.28 * sind(318.3 + 6003.15 * t) - 0.17 * sind(217.6 - 407332.21 * t);
        double g = 357.528 + 0.9856003 * n;
        double sun = 280.460 + 0.9856474 * n + 1.915 * sind(g) + 0.020 * sind(2 * g);
        double[] h = horizontal(lambda, beta, n, hour);
        double elong = ((lambda - sun) % 360 + 360) % 360;
        double lit = (1 - Math.cos(Math.toRadians(elong)) * cosd(beta)) / 2;
        return new double[]{h[0], h[1], lit, elong / 360 * 29.530589};
    }

    private static double[] horizontal(double lambda, double beta, double n, double hour) {
        double eps = 23.439 - 0.0000004 * n;
        double x = cosd(beta) * cosd(lambda);
        double y = cosd(eps) * cosd(beta) * sind(lambda) - sind(eps) * sind(beta);
        double z = sind(eps) * cosd(beta) * sind(lambda) + cosd(eps) * sind(beta);
        double ra = Math.atan2(y, x), dec = Math.asin(z);
        double gmst = 280.46061837 + 360.98564736629 * n;
        double ha = Math.toRadians(gmst + LON) - ra;
        double alt = Math.asin(Math.sin(LAT) * Math.sin(dec) + Math.cos(LAT) * Math.cos(dec) * Math.cos(ha));
        double az = Math.atan2(-Math.cos(dec) * Math.sin(ha),
                Math.sin(dec) * Math.cos(LAT) - Math.cos(dec) * Math.cos(ha) * Math.sin(LAT));
        return new double[]{alt, (az + Math.PI * 2) % (Math.PI * 2)};
    }

    /** Local mean time at which the sun crosses the level horizon, {rise, set}. */
    static double[] riseSet(int day) {
        double rise = Double.NaN, set = Double.NaN, before = sun(day, 0)[0];
        double edge = Math.toRadians(-0.83);
        for (double t = 0.05; t <= 24; t += 0.05) {
            double now = sun(day, t)[0];
            if (before < edge && now >= edge) rise = t;
            if (before >= edge && now < edge) set = t;
            before = now;
        }
        return new double[]{rise, set};
    }

    /** Things that were truly in the sky and that a shepherd would have noticed. */
    record Wonder(String kind, int from, int to, String name) {
    }

    static final List<Wonder> WONDERS = List.of(
            new Wonder("comet", Cal.of(1744, 1, 10), Cal.of(1744, 3, 14), "the comet with six tails"),
            new Wonder("comet", Cal.of(1759, 4, 20), Cal.of(1759, 5, 28), "Halley's comet, the first time anyone had been told to expect it"),
            new Wonder("comet", Cal.of(1769, 8, 20), Cal.of(1769, 10, 5), "a comet with a tail longer than the valley"),
            new Wonder("haze", Cal.of(1783, 6, 20), Cal.of(1783, 8, 30), "a dry fog that would not lift, from a volcano in Iceland nobody here had heard of"),
            new Wonder("comet", Cal.of(1811, 9, 1), Cal.of(1811, 12, 20), "the great comet, which stayed all autumn"),
            new Wonder("eclipse", Cal.of(1820, 9, 7), Cal.of(1820, 9, 7), "an eclipse that bit most of the sun away in the afternoon"),
            new Wonder("comet", Cal.of(1835, 10, 5), Cal.of(1835, 11, 1), "Halley's comet"),
            new Wonder("eclipse", Cal.of(1842, 7, 8), Cal.of(1842, 7, 8), "an eclipse early in the morning, with the sheep still in the pen"),
            new Wonder("comet", Cal.of(1843, 3, 5), Cal.of(1843, 4, 2), "a comet seen first by daylight"),
            new Wonder("comet", Cal.of(1858, 9, 10), Cal.of(1858, 10, 28), "a comet with a curved tail, like a scythe"),
            new Wonder("aurora", Cal.of(1859, 9, 2), Cal.of(1859, 9, 3), "a red sky at midnight"),
            new Wonder("comet", Cal.of(1861, 6, 29), Cal.of(1861, 7, 20), "a comet that appeared overnight at full size"),
            new Wonder("aurora", Cal.of(1870, 10, 24), Cal.of(1870, 10, 26), "a red sky two nights running"),
            new Wonder("comet", Cal.of(1882, 9, 17), Cal.of(1882, 11, 5), "a comet before sunrise, bright enough to milk by"),
            new Wonder("glow", Cal.of(1883, 11, 28), Cal.of(1884, 2, 20), "sunsets the colour of a cut throat, from another volcano"),
            new Wonder("bright night", Cal.of(1908, 6, 30), Cal.of(1908, 7, 2), "three nights that never got dark"),
            new Wonder("comet", Cal.of(1910, 5, 5), Cal.of(1910, 6, 5), "Halley's comet"),
            new Wonder("eclipse", Cal.of(1914, 8, 21), Cal.of(1914, 8, 21), "an eclipse, three weeks into the war"),
            new Wonder("eclipse", Cal.of(1936, 6, 19), Cal.of(1936, 6, 19), "a sun that rose already eaten"),
            new Wonder("aurora", Cal.of(1938, 1, 25), Cal.of(1938, 1, 26), "a red sky that people later said they had understood"),
            new Wonder("satellite", Cal.of(1957, 10, 12), Cal.of(1957, 10, 20), "a star that walked"),
            new Wonder("eclipse", Cal.of(1961, 2, 15), Cal.of(1961, 2, 15), "the total eclipse, at a quarter to nine in the morning"),
            new Wonder("comet", Cal.of(1976, 3, 1), Cal.of(1976, 3, 25), "a comet before dawn that the newspapers had not mentioned"),
            new Wonder("comet", Cal.of(1997, 3, 10), Cal.of(1997, 4, 25), "the comet of 1997, which hung over the ridge for weeks"),
            new Wonder("eclipse", Cal.of(1999, 8, 11), Cal.of(1999, 8, 11), "an eclipse at midday, nearly whole"),
            new Wonder("aurora", Cal.of(2003, 11, 20), Cal.of(2003, 11, 20), "a red glow low in the north"),
            new Wonder("comet", Cal.of(2020, 7, 10), Cal.of(2020, 7, 25), "a comet under the Bear"),
            new Wonder("aurora", Cal.of(2024, 5, 10), Cal.of(2024, 5, 11), "pink light in the north, photographed"));
}
