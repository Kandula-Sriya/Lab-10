package com.internlink.ui;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Display formatting and HTML escaping helpers. */
public final class Formats {

    public static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm");
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMM yyyy");

    private Formats() {
    }

    public static String of(Object value) {
        if (value == null) {
            return "-";
        }
        if (value instanceof LocalDateTime t) {
            return DATE_TIME.format(t);
        }
        if (value instanceof LocalDate d) {
            return DATE.format(d);
        }
        if (value instanceof BigDecimal b) {
            return b.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString();
        }
        if (value instanceof Boolean b) {
            return b ? "Yes" : "No";
        }
        if (value instanceof com.internlink.model.Labeled l) {
            return l.label();
        }
        return value.toString();
    }

    public static String html(String text) {
        if (text == null) {
            return "-";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
                .replace("\n", "<br>");
    }
}
