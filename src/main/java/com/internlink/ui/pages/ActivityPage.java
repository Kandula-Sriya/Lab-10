package com.internlink.ui.pages;

import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestType;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.components.BeanTableModel;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;

import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.RowFilter;
import java.awt.BorderLayout;
import java.time.LocalDateTime;
import java.util.List;

/** Audit log of every work request the enterprise sent or received, across all types. */
public class ActivityPage extends AbstractPage {

    private final DataTable<WorkRequest> table = new DataTable<>(List.of(
            Column.typed("#", WorkRequest::getId, Long.class, 50),
            Column.of("Type", WorkRequest::getType, 150),
            Column.of("From", WorkRequest::getSenderEnterpriseName, 160),
            Column.of("To", WorkRequest::getReceiverEnterpriseName, 160),
            Column.of("Student", WorkRequest::getStudentName, 140),
            Column.of("Internship", WorkRequest::getPostingTitle, 170),
            Column.of("Status", WorkRequest::getStatus, 100),
            Column.typed("Created", WorkRequest::getCreatedAt, LocalDateTime.class, 130),
            Column.typed("Resolved", WorkRequest::getResolvedAt, LocalDateTime.class, 130)),
            "No activity yet.");
    private final JLabel count = new JLabel();

    public ActivityPage(UserAccount user) {
        super(user);
        Object[] types = new Object[WorkRequestType.values().length + 1];
        types[0] = "All request types";
        System.arraycopy(WorkRequestType.values(), 0, types, 1, WorkRequestType.values().length);
        JComboBox<Object> type = new JComboBox<>(types);
        type.addActionListener(e -> {
            Object t = type.getSelectedItem();
            table.setExtraFilter(t instanceof WorkRequestType wt ? new RowFilter<BeanTableModel<WorkRequest>, Integer>() {
                @Override
                public boolean include(Entry<? extends BeanTableModel<WorkRequest>, ? extends Integer> entry) {
                    return entry.getModel().rowAt(entry.getIdentifier()).getType() == wt;
                }
            } : null);
            updateCount();
        });
        JComponent search = searchBox(text -> {
            table.search(text);
            updateCount();
        });
        count.setForeground(com.internlink.ui.Theme.MUTED);
        add(toolbar(new JComponent[]{search, type}, new JComponent[]{count}), BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        table.onDoubleClick(w -> load(() -> Services.WORKFLOW.timeline(user, w.getApplicationId()),
                steps -> TimelineDialog.show(this, w.getStudentName() + " - " + w.getPostingTitle(), steps)));
    }

    private void updateCount() {
        count.setText(table.visibleRowCount() + " request(s)  ·  double-click a row for its timeline");
    }

    @Override
    public String title() {
        return "Activity Log";
    }

    @Override
    public String subtitle() {
        return "Every work request sent or received by " + user.getEnterpriseName();
    }

    @Override
    public void refresh() {
        load(() -> Services.WORKFLOW.enterpriseHistory(user), rows -> {
            table.setRows(rows);
            updateCount();
        });
    }
}
