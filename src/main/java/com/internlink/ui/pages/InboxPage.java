package com.internlink.ui.pages;

import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestStatus;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;
import com.internlink.ui.components.DetailsView;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Generic work-request inbox: a filterable table, a details panel and role-specific action buttons.
 * Used for every admin and interviewer queue.
 */
public class InboxPage extends AbstractPage {

    /** An action button. The handler returns a toast message when it changed data, or null if cancelled. */
    public record Action(String label, boolean primary, Predicate<WorkRequest> enabledWhen,
                         BiFunction<InboxPage, WorkRequest, String> handler) {
    }

    private static final Object ALL = "All statuses";

    private final String title;
    private final String subtitle;
    private final BiFunction<UserAccount, WorkRequestStatus, List<WorkRequest>> loader;
    private final Function<WorkRequest, DetailsView.Builder> detailsFn;
    private final DataTable<WorkRequest> table;
    private final DetailsView details = new DetailsView();
    private final JComboBox<Object> statusFilter;
    private final List<JButton> buttons = new ArrayList<>();
    private final List<Action> actions;

    public InboxPage(UserAccount user, String title, String subtitle,
                     BiFunction<UserAccount, WorkRequestStatus, List<WorkRequest>> loader,
                     List<Column<WorkRequest>> columns, String emptyMessage,
                     Function<WorkRequest, DetailsView.Builder> detailsFn, List<Action> actions) {
        super(user);
        this.title = title;
        this.subtitle = subtitle;
        this.loader = loader;
        this.detailsFn = detailsFn;
        this.actions = actions;
        this.table = new DataTable<>(columns, emptyMessage);

        List<Object> options = new ArrayList<>();
        options.add(WorkRequestStatus.PENDING);
        options.add(ALL);
        for (WorkRequestStatus s : WorkRequestStatus.values()) {
            if (s != WorkRequestStatus.PENDING) {
                options.add(s);
            }
        }
        statusFilter = new JComboBox<>(options.toArray());
        statusFilter.addActionListener(e -> refresh());
        add(toolbar(new JComponent[]{searchBox(table::search), statusFilter}, new JComponent[]{}), BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        right.add(details, BorderLayout.CENTER);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        bar.setOpaque(false);
        JButton timeline = Inputs.secondary("Timeline");
        timeline.addActionListener(e -> showTimeline());
        bar.add(timeline);
        for (Action a : actions) {
            JButton b = a.primary() ? Inputs.primary(a.label()) : Inputs.secondary(a.label());
            b.addActionListener(e -> table.selected().ifPresent(w -> {
                String toast = a.handler().apply(this, w);
                if (toast != null) {
                    dataChanged(toast);
                }
            }));
            buttons.add(b);
            bar.add(b);
        }
        buttons.add(timeline);
        right.add(bar, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, table, right);
        split.setResizeWeight(0.66);
        right.setMinimumSize(new java.awt.Dimension(340, 200));
        split.setBorder(null);
        add(split, BorderLayout.CENTER);
        table.onSelectionChange(this::updateDetails);
        table.onDoubleClick(w -> showTimeline());
        updateDetails();
    }

    @Override
    public String title() {
        return title;
    }

    @Override
    public String subtitle() {
        return subtitle;
    }

    @Override
    public void refresh() {
        Object f = statusFilter.getSelectedItem();
        WorkRequestStatus status = f instanceof WorkRequestStatus s ? s : null;
        load(() -> loader.apply(user, status), rows -> {
            table.setRows(rows);
            updateDetails();
        });
    }

    private void updateDetails() {
        WorkRequest w = table.selected().orElse(null);
        for (int i = 0; i < actions.size(); i++) {
            buttons.get(i).setEnabled(w != null && w.isPending() && actions.get(i).enabledWhen().test(w));
        }
        buttons.get(buttons.size() - 1).setEnabled(w != null);
        if (w == null) {
            details.showPlaceholder("Select a request to see the candidate and take action.");
        } else {
            details.show(detailsFn.apply(w));
        }
    }

    private void showTimeline() {
        table.selected().ifPresent(w -> load(() -> Services.WORKFLOW.timeline(user, w.getApplicationId()),
                steps -> TimelineDialog.show(this, w.getStudentName() + " - " + w.getPostingTitle(), steps)));
    }
}
