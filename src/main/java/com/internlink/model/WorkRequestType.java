package com.internlink.model;

/**
 * The kinds of work request that move an application through the system.
 * Two of them (REFERRAL, DECISION_NOTICE) cross from one enterprise to another.
 */
public enum WorkRequestType implements Labeled {
    APPLICATION("Application", false, "Student -> Career Office"),
    REFERRAL("Referral", true, "Career Office -> Company HR"),
    INTERVIEW_ASSIGNMENT("Interview Assignment", false, "Company HR -> Interviewer"),
    INTERVIEW_FEEDBACK("Interview Feedback", false, "Interviewer -> Company HR"),
    DECISION_NOTICE("Decision Notice", true, "Company HR -> Career Office");

    private final String label;
    private final boolean crossEnterprise;
    private final String route;

    WorkRequestType(String label, boolean crossEnterprise, String route) {
        this.label = label;
        this.crossEnterprise = crossEnterprise;
        this.route = route;
    }

    @Override
    public String label() {
        return label;
    }

    @Override
    public Tone tone() {
        return crossEnterprise ? Tone.INFO : Tone.NEUTRAL;
    }

    public boolean isCrossEnterprise() {
        return crossEnterprise;
    }

    public String route() {
        return route;
    }

    @Override
    public String toString() {
        return label;
    }
}
