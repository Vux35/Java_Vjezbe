package zanoc;

import java.time.LocalDate;

/** Days are plain ints counted from 1 January 1726, new style. */
final class Cal {
    private static final long BASE = LocalDate.of(1726, 1, 1).toEpochDay();
    private static final String[] MONTHS = {"January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"};

    /** The evening the cow lay down. */
    static final int FIRST = of(1726, 5, 4);
    /** The night this was written. */
    static final int LAST = of(2026, 12, 27);

    // Year and month lookups happen millions of times per run, so they are tabulated.
    private static final short[] YEAR = new short[LAST + 800];
    private static final byte[] MONTH = new byte[LAST + 800];
    private static final byte[] DOM = new byte[LAST + 800];
    private static final short[] DOY = new short[LAST + 800];

    static {
        LocalDate d = LocalDate.of(1726, 1, 1);
        for (int i = 0; i < YEAR.length; i++) {
            YEAR[i] = (short) d.getYear();
            MONTH[i] = (byte) d.getMonthValue();
            DOM[i] = (byte) d.getDayOfMonth();
            DOY[i] = (short) d.getDayOfYear();
            d = d.plusDays(1);
        }
    }

    private Cal() {
    }

    static int of(int year, int month, int day) {
        return (int) (LocalDate.of(year, month, day).toEpochDay() - BASE);
    }

    static LocalDate date(int day) {
        return LocalDate.ofEpochDay(BASE + day);
    }

    static int year(int day) {
        return day >= 0 && day < YEAR.length ? YEAR[day] : date(day).getYear();
    }

    static int month(int day) {
        return day >= 0 && day < MONTH.length ? MONTH[day] : date(day).getMonthValue();
    }

    static int dom(int day) {
        return day >= 0 && day < DOM.length ? DOM[day] : date(day).getDayOfMonth();
    }

    static int doy(int day) {
        return day >= 0 && day < DOY.length ? DOY[day] : date(day).getDayOfYear();
    }

    /** Whole years between two days. */
    static int years(int from, int to) {
        LocalDate a = date(from), b = date(to);
        int y = b.getYear() - a.getYear();
        if (b.getMonthValue() < a.getMonthValue()
                || (b.getMonthValue() == a.getMonthValue() && b.getDayOfMonth() < a.getDayOfMonth())) y--;
        return y;
    }

    static double julian(int day) {
        return BASE + day + 2440587.5;
    }

    static String text(int day) {
        LocalDate d = date(day);
        return d.getDayOfMonth() + " " + MONTHS[d.getMonthValue() - 1] + " " + d.getYear();
    }

    static String monthYear(int day) {
        LocalDate d = date(day);
        return MONTHS[d.getMonthValue() - 1] + " " + d.getYear();
    }

    static String monthName(int month) {
        return MONTHS[month - 1];
    }

    static boolean winter(int day) {
        int m = month(day);
        return m == 12 || m <= 2;
    }
}
