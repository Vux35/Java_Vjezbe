package zanoc;

/** Two copies of everything, one from each side. Faces, tempers and the white forelock travel this way. */
final class Genome {
    static final Gene[] GENES = Gene.values();
    final float[] mothers = new float[GENES.length];
    final float[] fathers = new float[GENES.length];
    /** What life adds on top of what was inherited. */
    final float[] chance = new float[GENES.length];

    static Genome stranger(Rng r) {
        Genome g = new Genome();
        for (Gene k : GENES) {
            int i = k.ordinal();
            g.mothers[i] = draw(k, r);
            g.fathers[i] = draw(k, r);
            g.chance[i] = (float) r.gauss();
        }
        return g;
    }

    private static float draw(Gene k, Rng r) {
        if (!k.discrete()) return (float) r.gauss();
        double p = switch (k) {
            case BROWN_EYES -> 0.52;
            case GREEN_EYES -> 0.24;
            case DARK_HAIR -> 0.62;
            case FAIR_HAIR -> 0.24;
            case RED_HAIR -> 0.07;
            case LEFT_HAND -> 0.22;
            case FORELOCK -> 0;     // enters only with one founder
            case DEAF -> 0.004;     // almost always enters with the founders
            default -> 0;
        };
        return r.chance(p) ? 1 : 0;
    }

    static Genome child(Genome mother, Genome father, Rng r) {
        Genome g = new Genome();
        for (Gene k : GENES) {
            int i = k.ordinal();
            g.mothers[i] = r.chance(0.5) ? mother.mothers[i] : mother.fathers[i];
            g.fathers[i] = r.chance(0.5) ? father.mothers[i] : father.fathers[i];
            if (!k.discrete()) {
                g.mothers[i] += (float) (r.gauss() * 0.06);
                g.fathers[i] += (float) (r.gauss() * 0.06);
            }
            g.chance[i] = (float) r.gauss();
        }
        return g;
    }

    /** Number of copies of a discrete allele: 0, 1 or 2. */
    int copies(Gene k) {
        return Math.round(mothers[k.ordinal()]) + Math.round(fathers[k.ordinal()]);
    }

    /** A continuous trait, about standard normal. */
    double trait(Gene k) {
        int i = k.ordinal();
        double inherited = (mothers[i] + fathers[i]) / Math.sqrt(2);
        double share = k.face() ? 0.95 : 0.72;
        return inherited * share + chance[i] * Math.sqrt(1 - share * share);
    }

    boolean forelock() {
        return copies(Gene.FORELOCK) > 0;
    }

    boolean deaf() {
        return copies(Gene.DEAF) == 2;
    }

    boolean leftHanded() {
        return copies(Gene.LEFT_HAND) == 2 || (copies(Gene.LEFT_HAND) == 1 && chance[Gene.LEFT_HAND.ordinal()] > 1.1);
    }

    String eyes() {
        if (copies(Gene.BROWN_EYES) > 0) return "brown";
        return copies(Gene.GREEN_EYES) > 0 ? "green" : "blue";
    }

    String hair() {
        if (copies(Gene.RED_HAIR) == 2) return "red";
        if (copies(Gene.DARK_HAIR) == 2) return "black";
        if (copies(Gene.DARK_HAIR) == 1) return "brown";
        return copies(Gene.FAIR_HAIR) > 0 ? "fair" : "brown";
    }
}
