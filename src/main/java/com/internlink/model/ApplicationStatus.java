package com.internlink.model;

/** Life cycle of one student application, from submission to the student's answer to an offer. */
public enum ApplicationStatus implements Labeled {
    SUBMITTED("Awaiting career office", Tone.WARNING, false),
    REFERRED("Referred to company", Tone.INFO, false),
    INTERVIEW_SCHEDULED("Interview scheduled", Tone.INFO, false),
    INTERVIEWED("Interviewed", Tone.INFO, false),
    OFFERED("Offer received", Tone.SUCCESS, false),
    OFFER_ACCEPTED("Offer accepted", Tone.SUCCESS, true),
    OFFER_DECLINED("Offer declined", Tone.NEUTRAL, true),
    REJECTED_BY_UNIVERSITY("Not endorsed", Tone.DANGER, true),
    REJECTED_BY_COMPANY("Not selected", Tone.DANGER, true);

    private final String label;
    private final Tone tone;
    private final boolean finalState;

    ApplicationStatus(String label, Tone tone, boolean finalState) {
        this.label = label;
        this.tone = tone;
        this.finalState = finalState;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public Tone tone() {
        return tone;
    }

    public boolean isFinal() {
        return finalState;
    }

    @Override
    public String toString() {
        return label;
    }
}
