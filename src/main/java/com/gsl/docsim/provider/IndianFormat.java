package com.gsl.docsim.provider;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Indian number grouping (12,34,567.00) and document date formats. An instance is handed to the templates as {@code fmt}. */
public final class IndianFormat {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    /** Group digits the Indian way: last three, then twos. */
    public String number(BigDecimal value) {
        BigDecimal v = value.setScale(2, RoundingMode.HALF_UP);
        String plain = v.abs().toPlainString();
        String intPart = plain.substring(0, plain.indexOf('.'));
        String frac = plain.substring(plain.indexOf('.'));
        StringBuilder out = new StringBuilder();
        int len = intPart.length();
        if (len <= 3) {
            out.append(intPart);
        } else {
            String last3 = intPart.substring(len - 3);
            String head = intPart.substring(0, len - 3);
            StringBuilder grouped = new StringBuilder();
            for (int i = 0; i < head.length(); i++) {
                grouped.append(head.charAt(i));
                int remaining = head.length() - i - 1;
                if (remaining > 0 && remaining % 2 == 0) grouped.append(',');
            }
            out.append(grouped).append(',').append(last3);
        }
        return (v.signum() < 0 ? "-" : "") + out + frac;
    }

    public String money(BigDecimal value) {
        return "₹ " + number(value);
    }

    public String date(LocalDate d) {
        return d == null ? "" : d.format(DATE);
    }

    public String longDate(LocalDate d) {
        return d == null ? "" : d.format(LONG_DATE);
    }
}
