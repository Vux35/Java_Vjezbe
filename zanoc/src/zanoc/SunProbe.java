package zanoc;

final class SunProbe {
    public static void main(String[] a) throws Exception {
        Terrain t = Terrain.load(Main.CACHE);
        Sites s = new Sites(t);
        System.out.printf("cow %.0f,%.0f  graves %.0f,%.0f  mill %.0f,%.0f school %.0f,%.0f%n", s.cowX, s.cowY, s.graveX, s.graveY, s.millX, s.millY, s.schoolX, s.schoolY);
        int day = Cal.of(1800, 12, 21);
        double[][] at = {{s.cowX, s.cowY}, {s.graveX, s.graveY}, {s.cowX - 46, s.cowY + 30}, {1250, 1350}, {1250, 1450}, {1250, 1550}, {900, 1300}, {1600, 1300}};
        for (double[] p : at) {
            StringBuilder b = new StringBuilder();
            for (double h = 7; h < 17; h += 0.1) {
                double[] u = Sky.sun(day, h);
                if (u[0] > 0.01 && u[0] > t.skyline(p[0], p[1], Math.sin(u[1]), Math.cos(u[1]))) b.append(String.format("%.1f ", h));
            }
            int[] d = t.darkSeason(p[0], p[1]);
            System.out.printf("%.0f,%.0f sun at: %s dark %s%n", p[0], p[1], b, d == null ? "never" : d[0] + ".." + d[1]);
        }
        StringBuilder b = new StringBuilder("skyline from the meadow, by azimuth: ");
        for (int az = 140; az <= 220; az += 4) b.append(az).append(':').append(String.format("%.1f ", Math.toDegrees(t.skyline(s.cowX, s.cowY, Math.sin(Math.toRadians(az)), Math.cos(Math.toRadians(az))))));
        System.out.println(b);
        System.out.printf("noon altitude %.1f%n", Math.toDegrees(Sky.sun(day, 12)[0]));
    }
}
