package com.parcelhub.core;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Small formatting helpers shared by the GUI, labels and reports. */
public final class Fmt {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT = DateTimeFormatter.ofPattern("dd MMM HH:mm", Locale.ENGLISH);
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEE dd MMM yyyy", Locale.ENGLISH);

    private Fmt() {
    }

    public static String money(double value) {
        return String.format(Locale.ENGLISH, "EGP %,.2f", value);
    }

    public static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public static String dateTime(LocalDateTime t) {
        return t == null ? "-" : DATE_TIME.format(t);
    }

    public static String shortDateTime(LocalDateTime t) {
        return t == null ? "-" : SHORT.format(t);
    }

    public static String date(LocalDate d) {
        return d == null ? "-" : DATE.format(d);
    }

    public static String kg(double kg) {
        return String.format(Locale.ENGLISH, "%.2f kg", kg);
    }
}
