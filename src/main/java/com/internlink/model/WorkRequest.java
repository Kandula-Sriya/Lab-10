package com.internlink.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * A unit of work sent from one role/enterprise to another about an application.
 * Joined display fields (names, titles) are filled in by the DAO.
 */
public class WorkRequest extends BaseEntity {

    private WorkRequestType type;
    private WorkRequestStatus status = WorkRequestStatus.PENDING;
    private long applicationId;
    private Long senderUserId;
    private long senderEnterpriseId;
    private long receiverEnterpriseId;
    private Role receiverRole;
    private Long assignedUserId;
    private String message;
    private String response;
    private LocalDateTime scheduledAt;
    private Integer score;
    private LocalDateTime resolvedAt;

    // joined, read-only display fields
    private String senderName;
    private String senderEnterpriseName;
    private String receiverEnterpriseName;
    private String assignedName;
    private String studentName;
    private String studentProgram;
    private BigDecimal studentGpa;
    private String postingTitle;
    private String companyName;
    private ApplicationStatus applicationStatus;
    private String coverNote;

    public WorkRequestType getType() {
        return type;
    }

    public void setType(WorkRequestType type) {
        this.type = type;
    }

    public WorkRequestStatus getStatus() {
        return status;
    }

    public void setStatus(WorkRequestStatus status) {
        this.status = status;
    }

    public long getApplicationId() {
        return applicationId;
    }

    public void setApplicationId(long applicationId) {
        this.applicationId = applicationId;
    }

    public Long getSenderUserId() {
        return senderUserId;
    }

    public void setSenderUserId(Long senderUserId) {
        this.senderUserId = senderUserId;
    }

    public long getSenderEnterpriseId() {
        return senderEnterpriseId;
    }

    public void setSenderEnterpriseId(long senderEnterpriseId) {
        this.senderEnterpriseId = senderEnterpriseId;
    }

    public long getReceiverEnterpriseId() {
        return receiverEnterpriseId;
    }

    public void setReceiverEnterpriseId(long receiverEnterpriseId) {
        this.receiverEnterpriseId = receiverEnterpriseId;
    }

    public Role getReceiverRole() {
        return receiverRole;
    }

    public void setReceiverRole(Role receiverRole) {
        this.receiverRole = receiverRole;
    }

    public Long getAssignedUserId() {
        return assignedUserId;
    }

    public void setAssignedUserId(Long assignedUserId) {
        this.assignedUserId = assignedUserId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getResponse() {
        return response;
    }

    public void setResponse(String response) {
        this.response = response;
    }

    public LocalDateTime getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(LocalDateTime scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public String getSenderName() {
        return senderName;
    }

    public void setSenderName(String senderName) {
        this.senderName = senderName;
    }

    public String getSenderEnterpriseName() {
        return senderEnterpriseName;
    }

    public void setSenderEnterpriseName(String senderEnterpriseName) {
        this.senderEnterpriseName = senderEnterpriseName;
    }

    public String getReceiverEnterpriseName() {
        return receiverEnterpriseName;
    }

    public void setReceiverEnterpriseName(String receiverEnterpriseName) {
        this.receiverEnterpriseName = receiverEnterpriseName;
    }

    public String getAssignedName() {
        return assignedName;
    }

    public void setAssignedName(String assignedName) {
        this.assignedName = assignedName;
    }

    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }

    public String getStudentProgram() {
        return studentProgram;
    }

    public void setStudentProgram(String studentProgram) {
        this.studentProgram = studentProgram;
    }

    public BigDecimal getStudentGpa() {
        return studentGpa;
    }

    public void setStudentGpa(BigDecimal studentGpa) {
        this.studentGpa = studentGpa;
    }

    public String getPostingTitle() {
        return postingTitle;
    }

    public void setPostingTitle(String postingTitle) {
        this.postingTitle = postingTitle;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public ApplicationStatus getApplicationStatus() {
        return applicationStatus;
    }

    public void setApplicationStatus(ApplicationStatus applicationStatus) {
        this.applicationStatus = applicationStatus;
    }

    public String getCoverNote() {
        return coverNote;
    }

    public void setCoverNote(String coverNote) {
        this.coverNote = coverNote;
    }

    public boolean isPending() {
        return status == WorkRequestStatus.PENDING;
    }
}
