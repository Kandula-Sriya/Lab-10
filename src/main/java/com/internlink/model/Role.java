package com.internlink.model;

/** The four system roles: two admin roles and two normal roles, one of each per enterprise type. */
public enum Role implements Labeled {
    UNIVERSITY_ADMIN("Career Office Admin", EnterpriseType.UNIVERSITY, true),
    STUDENT("Student", EnterpriseType.UNIVERSITY, false),
    COMPANY_ADMIN("HR Admin", EnterpriseType.COMPANY, true),
    INTERVIEWER("Interviewer", EnterpriseType.COMPANY, false);

    private final String label;
    private final EnterpriseType enterpriseType;
    private final boolean admin;

    Role(String label, EnterpriseType enterpriseType, boolean admin) {
        this.label = label;
        this.enterpriseType = enterpriseType;
        this.admin = admin;
    }

    @Override
    public String label() {
        return label;
    }

    public EnterpriseType enterpriseType() {
        return enterpriseType;
    }

    public boolean isAdmin() {
        return admin;
    }

    /** The normal role an admin role manages inside its own enterprise. */
    public Role managedRole() {
        return switch (this) {
            case UNIVERSITY_ADMIN -> STUDENT;
            case COMPANY_ADMIN -> INTERVIEWER;
            default -> null;
        };
    }
}
