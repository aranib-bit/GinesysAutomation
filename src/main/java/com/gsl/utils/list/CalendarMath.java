package com.gsl.utils.list;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

/**
 * Pure date helpers for driving a month-by-month calendar picker (no UI types): how many Next/Previous clicks reach a
 * month, how a picker's header text and a day cell's label are written.
 */
public final class CalendarMath {

    private static final DateTimeFormatter HEADER = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter CELL_LABEL = DateTimeFormatter.ofPattern("MMMM dd", Locale.ENGLISH);

    private CalendarMath() {
    }

    /** Parses a header such as {@code "November 2026"}. */
    public static YearMonth parseHeader(String headerText) {
        return YearMonth.parse(headerText.trim(), HEADER);
    }

    /** Signed months from {@code shown} to {@code target}: positive = click Next that many times, negative = Previous. */
    public static int monthsToMove(YearMonth shown, YearMonth target) {
        return (int) ChronoUnit.MONTHS.between(shown, target);
    }

    /** The label a picker gives a day cell, e.g. {@code "November 05"} (it carries no year). */
    public static String cellLabel(LocalDate date) {
        return date.format(CELL_LABEL);
    }
}
