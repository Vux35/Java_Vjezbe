package zanoc;

/** Diseases that came through, with how fast they moved and how many they took. */
enum Sickness {
    //          name            house  village  incubation  length  child  adult  old
    SMALLPOX("smallpox", 0.10, 0.030, 12, 16, 0.32, 0.20, 0.30, true),
    MEASLES("measles", 0.18, 0.050, 11, 9, 0.07, 0.015, 0.02, true),
    DIPHTHERIA("the choking sickness", 0.06, 0.012, 4, 12, 0.30, 0.04, 0.05, true),
    TYPHUS("typhus", 0.07, 0.014, 11, 15, 0.06, 0.19, 0.42, true),
    CHOLERA("cholera", 0.09, 0.014, 2, 5, 0.42, 0.38, 0.55, false),
    DYSENTERY("the bloody flux", 0.06, 0.012, 3, 9, 0.12, 0.03, 0.10, false),
    SPANISH_FLU("the Spanish fever", 0.16, 0.045, 2, 8, 0.05, 0.11, 0.09, true),
    FLU("influenza", 0.14, 0.035, 2, 7, 0.004, 0.003, 0.05, false),
    COVID("the virus", 0.14, 0.020, 4, 12, 0.0, 0.004, 0.13, true);

    final String said;
    final double atHome, outside;
    final int hides, lasts;
    final double child, adult, old;
    final boolean once;

    Sickness(String said, double atHome, double outside, int hides, int lasts, double child, double adult, double old, boolean once) {
        this.said = said;
        this.atHome = atHome;
        this.outside = outside;
        this.hides = hides;
        this.lasts = lasts;
        this.child = child;
        this.adult = adult;
        this.old = old;
        this.once = once;
    }

    double deadly(double age) {
        return age < 10 ? child : age < 55 ? adult : old;
    }
}
