package com.internlink.service;

import com.internlink.config.Database;
import com.internlink.dao.ApplicationDao;
import com.internlink.dao.PostingDao;
import com.internlink.dao.UserDao;
import com.internlink.dao.WorkRequestDao;
import com.internlink.model.Application;
import com.internlink.model.ApplicationStatus;
import com.internlink.model.Posting;
import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestStatus;
import com.internlink.model.WorkRequestType;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * The end-to-end placement workflow. Every step closes one work request and, where needed, opens the next one,
 * inside a single transaction.
 *
 * <pre>
 * Student --APPLICATION--> Career Office --REFERRAL--> Company HR --INTERVIEW_ASSIGNMENT--> Interviewer
 * Interviewer --INTERVIEW_FEEDBACK--> Company HR --DECISION_NOTICE--> Career Office ; student answers the offer
 * </pre>
 */
public class WorkflowService {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEE d MMM yyyy, HH:mm");

    private final ApplicationDao applicationDao;
    private final PostingDao postingDao;
    private final UserDao userDao;
    private final WorkRequestDao workRequestDao;

    public WorkflowService(ApplicationDao applicationDao, PostingDao postingDao, UserDao userDao,
                           WorkRequestDao workRequestDao) {
        this.applicationDao = applicationDao;
        this.postingDao = postingDao;
        this.userDao = userDao;
        this.workRequestDao = workRequestDao;
    }

    // ------------------------------------------------------------------ student

    public List<Application> myApplications(UserAccount student) {
        Validator.requireRole(student, Role.STUDENT);
        return Database.query(c -> applicationDao.findByStudent(c, student.getId()));
    }

    /** Work request 1: the student applies; the request goes to their own career office. */
    public Application apply(UserAccount student, long postingId, String coverNote) {
        Validator.requireRole(student, Role.STUDENT);
        String note = Validator.minLength(coverNote, "Cover note", 20, 2000);
        return Database.inTransaction(c -> {
            Posting posting = postingDao.findById(c, postingId)
                    .orElseThrow(() -> new ValidationException("That internship no longer exists."));
            if (!posting.isAcceptingApplications()) {
                throw new ValidationException("This internship is no longer accepting applications.");
            }
            if (applicationDao.exists(c, student.getId(), postingId)) {
                throw new ValidationException("You have already applied to this internship.");
            }
            Application app = new Application();
            app.setStudentId(student.getId());
            app.setPostingId(postingId);
            app.setCoverNote(note);
            app.setStatus(ApplicationStatus.SUBMITTED);
            applicationDao.insert(c, app);

            WorkRequest wr = newRequest(WorkRequestType.APPLICATION, app.getId(), student,
                    student.getEnterpriseId(), Role.UNIVERSITY_ADMIN);
            wr.setMessage("Application for " + posting.getTitle() + " at " + posting.getCompanyName());
            workRequestDao.insert(c, wr);
            return applicationDao.findById(c, app.getId()).orElse(app);
        });
    }

    /** A student can withdraw while the career office has not acted yet. */
    public void withdraw(UserAccount student, long applicationId) {
        Validator.requireRole(student, Role.STUDENT);
        Database.inTransaction(c -> {
            Application app = ownApplication(c, student, applicationId);
            if (app.getStatus() != ApplicationStatus.SUBMITTED) {
                throw new ValidationException("You can only withdraw an application before the career office reviews it.");
            }
            applicationDao.delete(c, applicationId);
            return null;
        });
    }

    public void respondToOffer(UserAccount student, long applicationId, boolean accept) {
        Validator.requireRole(student, Role.STUDENT);
        Database.inTransaction(c -> {
            Application app = ownApplication(c, student, applicationId);
            if (app.getStatus() != ApplicationStatus.OFFERED) {
                throw new ValidationException("There is no open offer on this application.");
            }
            if (accept) {
                if (!postingDao.fillOneOpening(c, app.getPostingId())) {
                    throw new ValidationException("Sorry, all openings for this internship have already been filled.");
                }
                applicationDao.updateStatus(c, applicationId, ApplicationStatus.OFFER_ACCEPTED);
            } else {
                applicationDao.updateStatus(c, applicationId, ApplicationStatus.OFFER_DECLINED);
            }
            return null;
        });
    }

    public List<WorkRequest> timeline(UserAccount actor, long applicationId) {
        return Database.query(c -> {
            Application app = applicationDao.findById(c, applicationId)
                    .orElseThrow(() -> new ValidationException("That application no longer exists."));
            boolean allowed = switch (actor.getRole()) {
                case STUDENT -> app.getStudentId() == actor.getId();
                case UNIVERSITY_ADMIN -> app.getUniversityId() == actor.getEnterpriseId();
                case COMPANY_ADMIN, INTERVIEWER -> app.getCompanyId() == actor.getEnterpriseId();
            };
            if (!allowed) {
                throw new ValidationException("You do not have access to this application.");
            }
            return workRequestDao.findByApplication(c, applicationId);
        });
    }

    // ------------------------------------------------------------------ career office (university admin)

    public List<WorkRequest> inbox(UserAccount admin, WorkRequestType type, WorkRequestStatus statusOrNull) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        return Database.query(c -> workRequestDao.findInbox(c, admin.getEnterpriseId(), admin.getRole(), type, statusOrNull));
    }

    /** Work request 2 (cross-enterprise): the career office endorses and forwards to the company, or declines. */
    public void reviewApplication(UserAccount admin, long requestId, boolean endorse, String comment) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN);
        String note = Validator.optional(comment, "Comment", 2000);
        if (!endorse && note == null) {
            throw new ValidationException("Give the student a short reason for not endorsing the application.");
        }
        Database.inTransaction(c -> {
            WorkRequest wr = pendingInboxRequest(c, admin, requestId, WorkRequestType.APPLICATION);
            Application app = applicationDao.findById(c, wr.getApplicationId())
                    .orElseThrow(() -> new ValidationException("The application was withdrawn."));
            close(c, wr, endorse ? WorkRequestStatus.APPROVED : WorkRequestStatus.REJECTED, note);
            if (endorse) {
                applicationDao.updateStatus(c, app.getId(), ApplicationStatus.REFERRED);
                WorkRequest referral = newRequest(WorkRequestType.REFERRAL, app.getId(), admin,
                        app.getCompanyId(), Role.COMPANY_ADMIN);
                referral.setMessage(note != null ? note
                        : "Endorsed by " + admin.getEnterpriseName() + " career office for " + app.getPostingTitle());
                workRequestDao.insert(c, referral);
            } else {
                applicationDao.updateStatus(c, app.getId(), ApplicationStatus.REJECTED_BY_UNIVERSITY);
            }
            return null;
        });
    }

    public void acknowledgeDecision(UserAccount admin, long requestId, String note) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN);
        String text = Validator.optional(note, "Note", 2000);
        Database.inTransaction(c -> {
            WorkRequest wr = pendingInboxRequest(c, admin, requestId, WorkRequestType.DECISION_NOTICE);
            close(c, wr, WorkRequestStatus.COMPLETED, text == null ? "Student informed" : text);
            return null;
        });
    }

    // ------------------------------------------------------------------ company HR

    /** Work request 3: HR schedules an interview with one of its interviewers, or declines the referral. */
    public void processReferral(UserAccount hr, long requestId, boolean schedule, Long interviewerId,
                                LocalDateTime when, String comment) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        String note = Validator.optional(comment, "Comment", 2000);
        if (schedule) {
            if (interviewerId == null) {
                throw new ValidationException("Choose an interviewer.");
            }
            if (when == null) {
                throw new ValidationException("Choose the interview date and time.");
            }
            if (when.isBefore(LocalDateTime.now())) {
                throw new ValidationException("The interview time must be in the future.");
            }
        } else if (note == null) {
            throw new ValidationException("Give a short reason for declining the referral.");
        }
        Database.inTransaction(c -> {
            WorkRequest wr = pendingInboxRequest(c, hr, requestId, WorkRequestType.REFERRAL);
            Application app = applicationDao.findById(c, wr.getApplicationId())
                    .orElseThrow(() -> new ValidationException("The application no longer exists."));
            if (schedule) {
                UserAccount interviewer = userDao.findById(c, interviewerId)
                        .orElseThrow(() -> new ValidationException("That interviewer no longer exists."));
                if (interviewer.getRole() != Role.INTERVIEWER || interviewer.getEnterpriseId() != hr.getEnterpriseId()
                        || !interviewer.isActive()) {
                    throw new ValidationException("Choose an active interviewer from your company.");
                }
                close(c, wr, WorkRequestStatus.APPROVED, "Interview on " + WHEN.format(when) + " with "
                        + interviewer.getFullName() + (note == null ? "" : ". " + note));
                applicationDao.updateStatus(c, app.getId(), ApplicationStatus.INTERVIEW_SCHEDULED);
                WorkRequest task = newRequest(WorkRequestType.INTERVIEW_ASSIGNMENT, app.getId(), hr,
                        hr.getEnterpriseId(), Role.INTERVIEWER);
                task.setAssignedUserId(interviewer.getId());
                task.setScheduledAt(when);
                task.setMessage(note != null ? note : "Interview " + app.getStudentName() + " for " + app.getPostingTitle());
                workRequestDao.insert(c, task);
            } else {
                close(c, wr, WorkRequestStatus.REJECTED, note);
                applicationDao.updateStatus(c, app.getId(), ApplicationStatus.REJECTED_BY_COMPANY);
                sendDecision(c, hr, app, "Not shortlisted for interview. " + note);
            }
            return null;
        });
    }

    /** Work request 5 (cross-enterprise): after feedback, HR extends an offer or declines; the university is told. */
    public void decide(UserAccount hr, long feedbackRequestId, boolean offer, String comment) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        String note = Validator.optional(comment, "Comment", 1500);
        Database.inTransaction(c -> {
            WorkRequest wr = pendingInboxRequest(c, hr, feedbackRequestId, WorkRequestType.INTERVIEW_FEEDBACK);
            Application app = applicationDao.findById(c, wr.getApplicationId())
                    .orElseThrow(() -> new ValidationException("The application no longer exists."));
            close(c, wr, WorkRequestStatus.COMPLETED, offer ? "Offer extended" : "Not selected");
            applicationDao.updateStatus(c, app.getId(), offer ? ApplicationStatus.OFFERED : ApplicationStatus.REJECTED_BY_COMPANY);
            String text = offer
                    ? "Offer extended for " + app.getPostingTitle() + "."
                    : "Not selected after interview for " + app.getPostingTitle() + ".";
            sendDecision(c, hr, app, note == null ? text : text + " " + note);
            return null;
        });
    }

    // ------------------------------------------------------------------ interviewer

    public List<WorkRequest> myInterviews(UserAccount interviewer, WorkRequestStatus statusOrNull) {
        Validator.requireRole(interviewer, Role.INTERVIEWER);
        return Database.query(c -> workRequestDao.findAssignedTo(c, interviewer.getId(), statusOrNull));
    }

    /** Work request 4: the interviewer scores the candidate and reports back to HR. */
    public void submitFeedback(UserAccount interviewer, long assignmentId, int score, boolean recommend, String comments) {
        Validator.requireRole(interviewer, Role.INTERVIEWER);
        if (score < 1 || score > 5) {
            throw new ValidationException("Score must be between 1 and 5.");
        }
        String text = Validator.minLength(comments, "Feedback", 10, 1800);
        Database.inTransaction(c -> {
            WorkRequest wr = workRequestDao.findById(c, assignmentId)
                    .orElseThrow(() -> new ValidationException("That interview no longer exists."));
            if (wr.getType() != WorkRequestType.INTERVIEW_ASSIGNMENT || wr.getAssignedUserId() == null
                    || wr.getAssignedUserId() != interviewer.getId()) {
                throw new ValidationException("This interview is not assigned to you.");
            }
            close(c, wr, WorkRequestStatus.COMPLETED, text);
            workRequestDao.setScore(c, wr.getId(), score);
            applicationDao.updateStatus(c, wr.getApplicationId(), ApplicationStatus.INTERVIEWED);

            WorkRequest feedback = newRequest(WorkRequestType.INTERVIEW_FEEDBACK, wr.getApplicationId(), interviewer,
                    interviewer.getEnterpriseId(), Role.COMPANY_ADMIN);
            feedback.setScore(score);
            feedback.setMessage((recommend ? "RECOMMENDED. " : "NOT RECOMMENDED. ") + text);
            workRequestDao.insert(c, feedback);
            return null;
        });
    }

    // ------------------------------------------------------------------ shared

    public List<WorkRequest> enterpriseHistory(UserAccount admin) {
        Validator.requireRole(admin, Role.UNIVERSITY_ADMIN, Role.COMPANY_ADMIN);
        return Database.query(c -> workRequestDao.findByEnterprise(c, admin.getEnterpriseId()));
    }

    private void sendDecision(Connection c, UserAccount hr, Application app, String message) throws SQLException {
        WorkRequest notice = newRequest(WorkRequestType.DECISION_NOTICE, app.getId(), hr,
                app.getUniversityId(), Role.UNIVERSITY_ADMIN);
        notice.setMessage(message);
        workRequestDao.insert(c, notice);
    }

    private WorkRequest newRequest(WorkRequestType type, long applicationId, UserAccount sender,
                                   long receiverEnterpriseId, Role receiverRole) {
        WorkRequest wr = new WorkRequest();
        wr.setType(type);
        wr.setStatus(WorkRequestStatus.PENDING);
        wr.setApplicationId(applicationId);
        wr.setSenderUserId(sender.getId());
        wr.setSenderEnterpriseId(sender.getEnterpriseId());
        wr.setReceiverEnterpriseId(receiverEnterpriseId);
        wr.setReceiverRole(receiverRole);
        return wr;
    }

    private WorkRequest pendingInboxRequest(Connection c, UserAccount admin, long id, WorkRequestType type)
            throws SQLException {
        WorkRequest wr = workRequestDao.findById(c, id)
                .orElseThrow(() -> new ValidationException("That request no longer exists. Refresh the list."));
        if (wr.getType() != type || wr.getReceiverEnterpriseId() != admin.getEnterpriseId()
                || wr.getReceiverRole() != admin.getRole()) {
            throw new ValidationException("This request is not addressed to you.");
        }
        if (!wr.isPending()) {
            throw new ValidationException("This request was already processed. Refresh the list.");
        }
        return wr;
    }

    private void close(Connection c, WorkRequest wr, WorkRequestStatus status, String response) throws SQLException {
        if (!workRequestDao.resolve(c, wr.getId(), status, response)) {
            throw new ValidationException("This request was just processed by someone else. Refresh the list.");
        }
    }

    private Application ownApplication(Connection c, UserAccount student, long applicationId) throws SQLException {
        Application app = applicationDao.findById(c, applicationId)
                .orElseThrow(() -> new ValidationException("That application no longer exists."));
        if (app.getStudentId() != student.getId()) {
            throw new ValidationException("This is not your application.");
        }
        return app;
    }
}
