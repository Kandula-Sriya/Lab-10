package com.internlink.model;

public enum EnterpriseType implements Labeled {
    UNIVERSITY("University"),
    COMPANY("Company");

    private final String label;

    EnterpriseType(String label) {
        this.label = label;
    }

    @Override
    public String label() {
        return label;
    }
}
