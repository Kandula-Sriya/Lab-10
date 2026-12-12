package com.internlink.model;

/** Anything with a human readable label and a badge tone (implemented by the status enums). */
public interface Labeled {
    String label();

    default Tone tone() {
        return Tone.NEUTRAL;
    }
}
