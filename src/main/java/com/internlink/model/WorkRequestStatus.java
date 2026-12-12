package com.internlink.model;

public enum WorkRequestStatus implements Labeled {
    PENDING("Pending", Tone.WARNING),
    APPROVED("Approved", Tone.SUCCESS),
    REJECTED("Rejected", Tone.DANGER),
    COMPLETED("Completed", Tone.SUCCESS),
    CANCELLED("Cancelled", Tone.NEUTRAL);

    private final String label;
    private final Tone tone;

    WorkRequestStatus(String label, Tone tone) {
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
