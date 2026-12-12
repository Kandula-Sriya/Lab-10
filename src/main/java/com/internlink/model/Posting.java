package com.internlink.model;

import java.time.LocalDate;

/** An internship opening published by a company. */
public class Posting extends BaseEntity {

    private long companyId;
    private String companyName;
    private String title;
    private String description;
    private String location;
    private WorkMode workMode = WorkMode.ON_SITE;
    private String stipend;
    private int openings = 1;
    private LocalDate deadline;
    private PostingStatus status = PostingStatus.OPEN;
    private int applicantCount;

    public long getCompanyId() {
        return companyId;
    }

    public void setCompanyId(long companyId) {
        this.companyId = companyId;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public WorkMode getWorkMode() {
        return workMode;
    }

    public void setWorkMode(WorkMode workMode) {
        this.workMode = workMode;
    }

    public String getStipend() {
        return stipend;
    }

    public void setStipend(String stipend) {
        this.stipend = stipend;
    }

    public int getOpenings() {
        return openings;
    }

    public void setOpenings(int openings) {
        this.openings = openings;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public PostingStatus getStatus() {
        return status;
    }

    public void setStatus(PostingStatus status) {
        this.status = status;
    }

    public int getApplicantCount() {
        return applicantCount;
    }

    public void setApplicantCount(int applicantCount) {
        this.applicantCount = applicantCount;
    }

    public boolean isAcceptingApplications() {
        return status == PostingStatus.OPEN && openings > 0
                && (deadline == null || !deadline.isBefore(LocalDate.now()));
    }

    @Override
    public String toString() {
        return title + " - " + companyName;
    }
}
