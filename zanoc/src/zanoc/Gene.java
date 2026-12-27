package zanoc;

/** What can be inherited. Each person carries two copies of each of these. */
enum Gene {
    // discrete: an allele is 0 or 1
    BROWN_EYES, GREEN_EYES, DARK_HAIR, FAIR_HAIR, RED_HAIR, FORELOCK, DEAF, LEFT_HAND,
    // the face: alleles are drawn from a bell curve
    FACE_WIDTH, FACE_LENGTH, JAW, CHIN, NOSE_LENGTH, NOSE_WIDTH, NOSE_HOOK, EYE_SIZE, EYE_SPACE, EYE_TILT,
    BROW_WEIGHT, BROW_ARCH, LIPS, MOUTH_WIDTH, EARS, CHEEKS, SKIN, CURL, FRECKLES, HEIGHT, BUILD,
    // temper and gifts
    STUBBORN, WARM, RESTLESS, BRAVE, WITTY, GLOOMY, PIOUS, THRIFTY, VOICE, HANDS, VIGOUR, TWINS;

    boolean discrete() {
        return ordinal() <= LEFT_HAND.ordinal();
    }

    boolean face() {
        return ordinal() >= FACE_WIDTH.ordinal() && ordinal() <= BUILD.ordinal();
    }
}
