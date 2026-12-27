package zanoc;

import java.util.ArrayList;
import java.util.List;

/** Everywhere on the bench where a house could stand, and what each place is worth. */
final class Sites {
    record Site(double x, double y, double slope, double winterSun, double yearSun, double slide) {
    }

    final Terrain land;
    final List<Site> all = new ArrayList<>();
    /** Where the cow lay down. */
    final double cowX, cowY;
    /** When the sun leaves that meadow and when it returns, in days from the solstice. */
    final int[] dark;
    final double graveX, graveY, millX, millY, eastX, eastY, westX, westY, schoolX, schoolY;

    Sites(Terrain land) {
        this.land = land;
        for (double y = 1010; y < 1880; y += 12) {
            for (double x = 480; x < 2100; x += 12) {
                int k = Terrain.cell(x, y);
                double slope = Math.toDegrees(steepest(x, y));
                if (slope > 17 || land.toWater[k] < 22 || land.aboveWater[k] < 3.5) continue;
                all.add(new Site(x, y, slope, land.winterSunAt(x, y), land.yearSunAt(x, y), land.avalanche[k]));
            }
        }
        // A flat meadow by the water, halfway along, in what May made look like a fine spot.
        Site cow = best(s -> Math.abs(s.x - 1260) > 170 || s.y > 1300 || s.y < 1170 ? -1e9
                : -s.slope * 2 - s.winterSun * 8 - Math.abs(s.x - 1260) * 0.02);
        cowX = cow.x;
        cowY = cow.y;
        dark = land.darkSeason(cowX, cowY);
        Site grave = best(s -> {
            double d = Math.hypot(s.x - cowX, s.y - cowY);
            return d < 90 || d > 330 || s.slide > 0.02 ? -1e9 : s.winterSun * 3 + s.yearSun - s.slope * 0.4 - d * 0.012;
        });
        graveX = grave.x;
        graveY = grave.y;
        Site school = best(s -> {
            double d = Math.hypot(s.x - graveX, s.y - graveY);
            return d < 60 || d > 260 || s.slide > 0.02 ? -1e9 : s.winterSun * 1.5 + s.yearSun - s.slope * 0.5 - d * 0.01;
        });
        schoolX = school.x;
        schoolY = school.y;
        double bx = 0, by = 0, bd = 1e9;
        for (double x = cowX - 260; x < cowX + 260; x += 5) {
            for (double y = 900; y < cowY; y += 5) {
                if (!land.isStream(Terrain.cell(x, y))) continue;
                double d = Math.hypot(x - cowX, y - cowY);
                if (d < bd) {
                    bd = d;
                    bx = x;
                    by = y;
                }
            }
        }
        millX = bx;
        millY = by + 9;
        eastX = Terrain.SIZE - 20;
        eastY = Terrain.axis(eastX) + 45;
        westX = 60;
        westY = Terrain.axis(60) + 420;
    }

    /** Steepest ground within a house's width. */
    private double steepest(double x, double y) {
        double m = 0;
        for (int d = -1; d <= 1; d++) for (int e = -1; e <= 1; e++) m = Math.max(m, land.slope[Terrain.cell(x + d * 6, y + e * 6)]);
        return m;
    }

    Site best(java.util.function.ToDoubleFunction<Site> score) {
        Site top = null;
        double high = -1e18;
        for (Site s : all) {
            double v = score.applyAsDouble(s);
            if (v > high) {
                high = v;
                top = s;
            }
        }
        return top;
    }
}
