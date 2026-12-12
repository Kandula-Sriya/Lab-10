package com.internlink.ui.components;

import java.util.function.Function;

/** One table column: header, how to read the value from a row object, its type (for sorting) and preferred width. */
public record Column<T>(String header, Function<T, Object> getter, Class<?> type, int width) {

    public static <T> Column<T> of(String header, Function<T, Object> getter, int width) {
        return new Column<>(header, getter, Object.class, width);
    }

    public static <T> Column<T> typed(String header, Function<T, Object> getter, Class<?> type, int width) {
        return new Column<>(header, getter, type, width);
    }
}
