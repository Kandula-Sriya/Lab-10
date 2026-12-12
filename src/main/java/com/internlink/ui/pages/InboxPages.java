package com.internlink.ui.pages;

import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestType;
import com.internlink.service.Services;
import com.internlink.ui.UiTasks;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DetailsView;
import com.internlink.ui.components.FormDialog;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Factory for the four admin inboxes; each one is a configured {@link InboxPage}. */
public final class InboxPages {

    private InboxPages() {
    }

    // -------------------------------------------------------------- career office: applications

    public static InboxPage applicationReviews(UserAccount u) {
        return new InboxPage(u, "Application Reviews", "Endorse students and refer them to companies",
                (user, status) -> Services.WORKFLOW.inbox(user, WorkRequestType.APPLICATION, status),
                List.of(
                        Column.of("Student", WorkRequest::getStudentName, 150),
                        Column.of("Program", WorkRequest::getStudentProgram, 160),
                        Column.typed("GPA", WorkRequest::getStudentGpa, BigDecimal.class, 60),
                        Column.of("Internship", WorkRequest::getPostingTitle, 180),
                        Column.of("Company", WorkRequest::getCompanyName, 150),
                        Column.typed("Received", WorkRequest::getCreatedAt, LocalDateTime.class, 140),
                        Column.of("Status", WorkRequest::getStatus, 100)),
                "No applications in this view.",
                w -> DetailsView.builder(w.getStudentName())
                        .row("Program", w.getStudentProgram())
                        .row("GPA", w.getStudentGpa())
                        .row("Internship", w.getPostingTitle())
                        .row("Company", w.getCompanyName())
                        .row("Received", w.getCreatedAt())
                        .row("Request status", w.getStatus())
                        .row("Application", w.getApplicationStatus())
                        .section("Cover note", w.getCoverNote())
                        .section("Career office response", w.getResponse() == null ? "Not reviewed yet" : w.getResponse()),
                List.of(
                        new InboxPage.Action("Endorse & refer", true, w -> true, (page, w) -> {
                            JTextArea note = Inputs.area("", 4);
                            FormPanel form = new FormPanel()
                                    .add("Student", new JLabel(w.getStudentName() + " (" + w.getStudentProgram() + ")"))
                                    .add("Refer to", new JLabel(w.getCompanyName() + " - " + w.getPostingTitle()))
                                    .add("Note to HR", Inputs.scroll(note))
                                    .addHint("Optional. This creates a referral work request in the company's HR inbox.");
                            return FormDialog.show(page, "Endorse and refer", null, form, "Send referral",
                                    () -> Services.WORKFLOW.reviewApplication(page.user(), w.getId(), true, note.getText()))
                                    ? "Referral sent to " + w.getCompanyName() : null;
                        }),
                        new InboxPage.Action("Decline", false, w -> true, (page, w) -> {
                            JTextArea reason = Inputs.area("", 4);
                            FormPanel form = new FormPanel()
                                    .add("Student", new JLabel(w.getStudentName()))
                                    .add("Reason", Inputs.scroll(reason))
                                    .addHint("Required. The student sees this reason on their timeline.");
                            return FormDialog.show(page, "Decline application", null, form, "Decline",
                                    () -> Services.WORKFLOW.reviewApplication(page.user(), w.getId(), false, reason.getText()))
                                    ? "Application declined" : null;
                        })));
    }

    // -------------------------------------------------------------- career office: decisions from companies

    public static InboxPage decisionNotices(UserAccount u) {
        return new InboxPage(u, "Decision Notices", "Outcomes sent back by partner companies",
                (user, status) -> Services.WORKFLOW.inbox(user, WorkRequestType.DECISION_NOTICE, status),
                List.of(
                        Column.of("Student", WorkRequest::getStudentName, 150),
                        Column.of("Internship", WorkRequest::getPostingTitle, 180),
                        Column.of("Company", WorkRequest::getSenderEnterpriseName, 150),
                        Column.of("Outcome", WorkRequest::getApplicationStatus, 150),
                        Column.typed("Received", WorkRequest::getCreatedAt, LocalDateTime.class, 140),
                        Column.of("Status", WorkRequest::getStatus, 100)),
                "No decision notices in this view.",
                w -> DetailsView.builder(w.getStudentName() + " - " + w.getPostingTitle())
                        .row("Company", w.getSenderEnterpriseName())
                        .row("Sent by", w.getSenderName())
                        .row("Outcome", w.getApplicationStatus())
                        .row("Received", w.getCreatedAt())
                        .section("Message from the company", w.getMessage())
                        .section("Your acknowledgement", w.getResponse() == null ? "Not acknowledged yet" : w.getResponse()),
                List.of(new InboxPage.Action("Acknowledge", true, w -> true, (page, w) -> {
                    JTextArea note = Inputs.area("Student informed", 3);
                    FormPanel form = new FormPanel().add("Note", Inputs.scroll(note));
                    return FormDialog.show(page, "Acknowledge decision", "Record that the student has been informed.",
                            form, "Acknowledge",
                            () -> Services.WORKFLOW.acknowledgeDecision(page.user(), w.getId(), note.getText()))
                            ? "Decision acknowledged" : null;
                })));
    }

    // -------------------------------------------------------------- company HR: referrals

    public static InboxPage referrals(UserAccount u) {
        return new InboxPage(u, "Referrals", "Candidates referred by university career offices",
                (user, status) -> Services.WORKFLOW.inbox(user, WorkRequestType.REFERRAL, status),
                List.of(
                        Column.of("Candidate", WorkRequest::getStudentName, 150),
                        Column.of("University", WorkRequest::getSenderEnterpriseName, 160),
                        Column.of("Program", WorkRequest::getStudentProgram, 150),
                        Column.typed("GPA", WorkRequest::getStudentGpa, BigDecimal.class, 60),
                        Column.of("Internship", WorkRequest::getPostingTitle, 170),
                        Column.typed("Received", WorkRequest::getCreatedAt, LocalDateTime.class, 140),
                        Column.of("Status", WorkRequest::getStatus, 100)),
                "No referrals in this view.",
                w -> DetailsView.builder(w.getStudentName())
                        .row("University", w.getSenderEnterpriseName())
                        .row("Referred by", w.getSenderName())
                        .row("Program", w.getStudentProgram())
                        .row("GPA", w.getStudentGpa())
                        .row("Internship", w.getPostingTitle())
                        .row("Received", w.getCreatedAt())
                        .section("Career office note", w.getMessage())
                        .section("Cover note", w.getCoverNote())
                        .section("HR response", w.getResponse() == null ? "Not processed yet" : w.getResponse()),
                List.of(
                        new InboxPage.Action("Schedule interview", true, w -> true, (page, w) -> {
                            List<UserAccount> interviewers;
                            try {
                                interviewers = Services.USERS.listActiveInterviewers(page.user());
                            } catch (RuntimeException ex) {
                                UiTasks.showError(page, ex);
                                return null;
                            }
                            if (interviewers.isEmpty()) {
                                UiTasks.showError(page, new com.internlink.service.ValidationException(
                                        "Add an active interviewer on the Interviewers page first."));
                                return null;
                            }
                            JComboBox<UserAccount> who = new JComboBox<>(interviewers.toArray(new UserAccount[0]));
                            JSpinner when = Inputs.dateTime(LocalDateTime.now().plusDays(2).withHour(10).withMinute(0));
                            JTextArea note = Inputs.area("", 3);
                            FormPanel form = new FormPanel()
                                    .add("Candidate", new JLabel(w.getStudentName() + " - " + w.getPostingTitle()))
                                    .add("Interviewer", who)
                                    .add("Date and time", when)
                                    .add("Note", Inputs.scroll(note))
                                    .addHint("Creates an interview assignment in the interviewer's queue.");
                            return FormDialog.show(page, "Schedule interview", null, form, "Schedule",
                                    () -> Services.WORKFLOW.processReferral(page.user(), w.getId(), true,
                                            ((UserAccount) who.getSelectedItem()).getId(), Inputs.dateTimeOf(when),
                                            note.getText()))
                                    ? "Interview scheduled" : null;
                        }),
                        new InboxPage.Action("Decline", false, w -> true, (page, w) -> {
                            JTextArea reason = Inputs.area("", 4);
                            FormPanel form = new FormPanel()
                                    .add("Candidate", new JLabel(w.getStudentName()))
                                    .add("Reason", Inputs.scroll(reason))
                                    .addHint("Required. A decision notice is sent back to " + w.getSenderEnterpriseName() + ".");
                            return FormDialog.show(page, "Decline referral", null, form, "Decline",
                                    () -> Services.WORKFLOW.processReferral(page.user(), w.getId(), false, null, null,
                                            reason.getText()))
                                    ? "Referral declined and university notified" : null;
                        })));
    }

    // -------------------------------------------------------------- company HR: interview feedback

    public static InboxPage feedback(UserAccount u) {
        return new InboxPage(u, "Interview Feedback", "Decide on candidates after their interview",
                (user, status) -> Services.WORKFLOW.inbox(user, WorkRequestType.INTERVIEW_FEEDBACK, status),
                List.of(
                        Column.of("Candidate", WorkRequest::getStudentName, 150),
                        Column.of("Internship", WorkRequest::getPostingTitle, 170),
                        Column.of("Interviewer", WorkRequest::getSenderName, 140),
                        Column.typed("Score", WorkRequest::getScore, Integer.class, 60),
                        Column.of("Recommendation", w -> w.getMessage() != null && w.getMessage().startsWith("RECOMMENDED")
                                ? "Recommended" : "Not recommended", 130),
                        Column.typed("Received", WorkRequest::getCreatedAt, LocalDateTime.class, 140),
                        Column.of("Status", WorkRequest::getStatus, 100)),
                "No interview feedback in this view.",
                w -> DetailsView.builder(w.getStudentName() + " - " + w.getPostingTitle())
                        .row("Interviewer", w.getSenderName())
                        .row("Score", w.getScore() == null ? "-" : w.getScore() + " / 5")
                        .row("Program", w.getStudentProgram())
                        .row("GPA", w.getStudentGpa())
                        .row("Application", w.getApplicationStatus())
                        .section("Interviewer feedback", w.getMessage())
                        .section("Decision", w.getResponse() == null ? "Not decided yet" : w.getResponse()),
                List.of(
                        new InboxPage.Action("Extend offer", true, w -> true, (page, w) -> decide(page, w, true)),
                        new InboxPage.Action("Not selected", false, w -> true, (page, w) -> decide(page, w, false))));
    }

    private static String decide(InboxPage page, WorkRequest w, boolean offer) {
        JTextArea note = Inputs.area("", 4);
        FormPanel form = new FormPanel()
                .add("Candidate", new JLabel(w.getStudentName() + " - " + w.getPostingTitle()))
                .add(offer ? "Offer details" : "Note", Inputs.scroll(note))
                .addHint("A decision notice goes to the student's career office and the student sees the result.");
        return FormDialog.show(page, offer ? "Extend offer" : "Mark as not selected", null, form,
                offer ? "Send offer" : "Confirm",
                () -> Services.WORKFLOW.decide(page.user(), w.getId(), offer, note.getText()))
                ? (offer ? "Offer sent" : "Decision sent") : null;
    }
}
