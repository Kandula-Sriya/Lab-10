package com.internlink.ui.pages;

import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequest;
import com.internlink.service.Services;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DetailsView;
import com.internlink.ui.components.FormDialog;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JSlider;
import javax.swing.JTextArea;
import java.awt.FlowLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Hashtable;
import java.util.List;

/** The interviewer's queue of assigned interviews, with feedback submission. */
public class InterviewsPage extends InboxPage {

    public InterviewsPage(UserAccount user) {
        super(user, "My Interviews", "Interviews assigned to you by HR",
                (u, status) -> Services.WORKFLOW.myInterviews(u, status),
                List.of(
                        Column.of("Candidate", WorkRequest::getStudentName, 150),
                        Column.of("Program", WorkRequest::getStudentProgram, 160),
                        Column.typed("GPA", WorkRequest::getStudentGpa, BigDecimal.class, 60),
                        Column.of("Internship", WorkRequest::getPostingTitle, 170),
                        Column.typed("Scheduled", WorkRequest::getScheduledAt, LocalDateTime.class, 140),
                        Column.typed("Score", WorkRequest::getScore, Integer.class, 60),
                        Column.of("Status", WorkRequest::getStatus, 100)),
                "No interviews in this view.",
                w -> DetailsView.builder(w.getStudentName())
                        .row("Internship", w.getPostingTitle())
                        .row("Scheduled", w.getScheduledAt())
                        .row("Program", w.getStudentProgram())
                        .row("GPA", w.getStudentGpa())
                        .row("Assigned by", w.getSenderName())
                        .section("Note from HR", w.getMessage())
                        .section("Candidate cover note", w.getCoverNote())
                        .section("Your feedback", w.getResponse() == null ? "Not submitted yet" : w.getResponse()),
                List.of(new Action("Submit feedback", true, w -> true, (page, w) -> {
                    JSlider score = new JSlider(1, 5, 3);
                    score.setMajorTickSpacing(1);
                    score.setPaintTicks(true);
                    score.setPaintLabels(true);
                    score.setSnapToTicks(true);
                    score.setOpaque(false);
                    Hashtable<Integer, JLabel> labels = new Hashtable<>();
                    String[] names = {"", "1 Poor", "2", "3 Good", "4", "5 Excellent"};
                    for (int i = 1; i <= 5; i++) {
                        labels.put(i, new JLabel(names[i]));
                    }
                    score.setLabelTable(labels);
                    JRadioButton yes = new JRadioButton("Recommend", true);
                    JRadioButton no = new JRadioButton("Do not recommend");
                    yes.setOpaque(false);
                    no.setOpaque(false);
                    ButtonGroup g = new ButtonGroup();
                    g.add(yes);
                    g.add(no);
                    JPanel rec = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
                    rec.setOpaque(false);
                    rec.add(yes);
                    rec.add(no);
                    JTextArea comments = Inputs.area("", 6);
                    FormPanel form = new FormPanel()
                            .add("Candidate", new JLabel(w.getStudentName() + " - " + w.getPostingTitle()))
                            .add("Score", score)
                            .add("Recommendation", rec)
                            .add("Comments", Inputs.scroll(comments))
                            .addHint("Sent to HR as an interview feedback work request. Minimum 10 characters.");
                    return FormDialog.show(page, "Interview feedback", null, form, "Submit feedback",
                            () -> Services.WORKFLOW.submitFeedback(page.user(), w.getId(), score.getValue(),
                                    yes.isSelected(), comments.getText()))
                            ? "Feedback sent to HR" : null;
                })));
    }
}
