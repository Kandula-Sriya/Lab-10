package com.internlink.model;

/** A participating organisation: a university (career office) or a hiring company. */
public class Enterprise extends BaseEntity {

    private String name;
    private EnterpriseType type;
    private String city;

    public Enterprise() {
    }

    public Enterprise(long id, String name, EnterpriseType type, String city) {
        this.id = id;
        this.name = name;
        this.type = type;
        this.city = city;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public EnterpriseType getType() {
        return type;
    }

    public void setType(EnterpriseType type) {
        this.type = type;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    @Override
    public String toString() {
        return name;
    }
}
