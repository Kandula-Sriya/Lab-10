package com.internlink.model;

public enum PostingStatus implements Labeled {
    OPEN("Open", Tone.SUCCESS),
    CLOSED("Closed", Tone.NEUTRAL);

    private final String label;
    private final Tone tone;

    PostingStatus(String label, Tone tone) {
        this.label = label;
        this.tone = tone;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public Tone tone() {
        return tone;
    }

    @Override
    public String toString() {
        return label;
    }
}
