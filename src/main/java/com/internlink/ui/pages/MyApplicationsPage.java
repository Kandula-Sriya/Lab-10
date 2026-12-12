package com.internlink.ui.pages;

import com.internlink.model.Application;
import com.internlink.model.ApplicationStatus;
import com.internlink.model.UserAccount;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.UiTasks;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;
import com.internlink.ui.components.DetailsView;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.time.LocalDateTime;
import java.util.List;

/** Students track applications, withdraw them (DELETE) and answer offers (UPDATE). */
public class MyApplicationsPage extends AbstractPage {

    private final DataTable<Application> table = new DataTable<>(List.of(
            Column.of("Internship", Application::getPostingTitle, 200),
            Column.of("Company", Application::getCompanyName, 160),
            Column.of("Status", Application::getStatus, 170),
            Column.typed("Applied", Application::getCreatedAt, LocalDateTime.class, 140),
            Column.typed("Last update", Application::getUpdatedAt, LocalDateTime.class, 140)),
            "You have not applied to any internship yet. Open Browse Internships to start.");
    private final DetailsView details = new DetailsView();
    private final JButton timeline = Inputs.secondary("View timeline");
    private final JButton withdraw = Inputs.danger("Withdraw");
    private final JButton accept = Inputs.primary("Accept offer");
    private final JButton decline = Inputs.secondary("Decline offer");

    public MyApplicationsPage(UserAccount user) {
        super(user);
        add(toolbar(new JComponent[]{searchBox(table::search)}, new JComponent[]{}), BorderLayout.NORTH);
        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        right.add(details, BorderLayout.CENTER);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(timeline);
        buttons.add(withdraw);
        buttons.add(decline);
        buttons.add(accept);
        right.add(buttons, BorderLayout.SOUTH);
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, table, right);
        split.setResizeWeight(0.66);
        right.setMinimumSize(new java.awt.Dimension(340, 200));
        split.setBorder(null);
        add(split, BorderLayout.CENTER);

        table.onSelectionChange(this::updateDetails);
        table.onDoubleClick(a -> showTimeline());
        timeline.addActionListener(e -> showTimeline());
        withdraw.addActionListener(e -> table.selected().ifPresent(a -> {
            if (confirm("Withdraw application", "Withdraw your application for " + a.getPostingTitle() + "?")
                    && UiTasks.attempt(this, () -> Services.WORKFLOW.withdraw(user, a.getId()))) {
                dataChanged("Application withdrawn");
            }
        }));
        accept.addActionListener(e -> table.selected().ifPresent(a -> {
            if (confirm("Accept offer", "Accept the offer for " + a.getPostingTitle() + " at " + a.getCompanyName() + "?")
                    && UiTasks.attempt(this, () -> Services.WORKFLOW.respondToOffer(user, a.getId(), true))) {
                dataChanged("Offer accepted. Congratulations!");
            }
        }));
        decline.addActionListener(e -> table.selected().ifPresent(a -> {
            if (confirm("Decline offer", "Decline the offer for " + a.getPostingTitle() + "? This cannot be undone.")
                    && UiTasks.attempt(this, () -> Services.WORKFLOW.respondToOffer(user, a.getId(), false))) {
                dataChanged("Offer declined");
            }
        }));
        updateDetails();
    }

    @Override
    public String title() {
        return "My Applications";
    }

    @Override
    public String subtitle() {
        return "Track every application from submission to offer";
    }

    @Override
    public void refresh() {
        load(() -> Services.WORKFLOW.myApplications(user), rows -> {
            table.setRows(rows);
            updateDetails();
        });
    }

    private void updateDetails() {
        Application a = table.selected().orElse(null);
        timeline.setEnabled(a != null);
        withdraw.setEnabled(a != null && a.getStatus() == ApplicationStatus.SUBMITTED);
        accept.setEnabled(a != null && a.getStatus() == ApplicationStatus.OFFERED);
        decline.setEnabled(a != null && a.getStatus() == ApplicationStatus.OFFERED);
        if (a == null) {
            details.showPlaceholder("Select an application to see its status and next step.");
            return;
        }
        details.show(DetailsView.builder(a.getPostingTitle())
                .row("Company", a.getCompanyName())
                .row("Status", a.getStatus())
                .row("Applied", a.getCreatedAt())
                .row("Last update", a.getUpdatedAt())
                .section("What happens next", nextStep(a.getStatus()))
                .section("Your cover note", a.getCoverNote()));
    }

    private static String nextStep(ApplicationStatus s) {
        return switch (s) {
            case SUBMITTED -> "Your career office is reviewing the application. You can still withdraw it.";
            case REFERRED -> "Your career office endorsed you and referred you to the company's HR team.";
            case INTERVIEW_SCHEDULED -> "An interview has been scheduled. Open the timeline for the date and time.";
            case INTERVIEWED -> "The interviewer has submitted feedback. HR will decide soon.";
            case OFFERED -> "You have an offer. Accept or decline it with the buttons below.";
            case OFFER_ACCEPTED -> "You accepted this offer. Congratulations!";
            case OFFER_DECLINED -> "You declined this offer.";
            case REJECTED_BY_UNIVERSITY -> "The career office did not endorse this application. See the timeline for the reason.";
            case REJECTED_BY_COMPANY -> "The company did not select you for this role. Keep applying!";
        };
    }

    private void showTimeline() {
        table.selected().ifPresent(a -> load(() -> Services.WORKFLOW.timeline(user, a.getId()),
                steps -> TimelineDialog.show(this, a.getPostingTitle() + " at " + a.getCompanyName(), steps)));
    }
}
