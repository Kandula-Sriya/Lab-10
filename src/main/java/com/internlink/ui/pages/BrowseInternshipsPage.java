package com.internlink.ui.pages;

import com.internlink.model.Application;
import com.internlink.model.Posting;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkMode;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;
import com.internlink.ui.components.DetailsView;
import com.internlink.ui.components.FormDialog;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.RowFilter;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Students browse open internships from every company and apply (CREATE on applications). */
public class BrowseInternshipsPage extends AbstractPage {

    private final DataTable<Posting> table = new DataTable<>(List.of(
            Column.of("Internship", Posting::getTitle, 220),
            Column.of("Company", Posting::getCompanyName, 170),
            Column.of("Location", Posting::getLocation, 120),
            Column.of("Mode", Posting::getWorkMode, 90),
            Column.of("Stipend", Posting::getStipend, 100),
            Column.typed("Openings", Posting::getOpenings, Integer.class, 70),
            Column.typed("Deadline", Posting::getDeadline, LocalDate.class, 100)),
            "No open internships match your search.");
    private final DetailsView details = new DetailsView();
    private final JButton apply = Inputs.primary("Apply now");
    private final JComboBox<Object> mode = new JComboBox<>(new Object[]{"All work modes", WorkMode.ON_SITE, WorkMode.HYBRID, WorkMode.REMOTE});
    private Set<Long> appliedPostingIds = new HashSet<>();

    public BrowseInternshipsPage(UserAccount user) {
        super(user);
        JComponent search = searchBox(table::search);
        mode.addActionListener(e -> {
            Object m = mode.getSelectedItem();
            table.setExtraFilter(m instanceof WorkMode wm ? new RowFilter<>() {
                @Override
                public boolean include(Entry<? extends com.internlink.ui.components.BeanTableModel<Posting>, ? extends Integer> entry) {
                    return entry.getModel().rowAt(entry.getIdentifier()).getWorkMode() == wm;
                }
            } : null);
        });
        add(toolbar(new JComponent[]{search, mode}, new JComponent[]{}), BorderLayout.NORTH);

        JPanel right = new JPanel(new BorderLayout(0, 10));
        right.setOpaque(false);
        right.add(details, BorderLayout.CENTER);
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(apply, BorderLayout.EAST);
        right.add(actions, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, table, right);
        split.setResizeWeight(0.66);
        right.setMinimumSize(new java.awt.Dimension(340, 200));
        split.setBorder(null);
        split.setOpaque(false);
        add(split, BorderLayout.CENTER);

        apply.setEnabled(false);
        table.onSelectionChange(this::updateDetails);
        table.onDoubleClick(p -> applyTo());
        apply.addActionListener(e -> applyTo());
    }

    @Override
    public String title() {
        return "Browse Internships";
    }

    @Override
    public String subtitle() {
        return "Open positions from every partner company";
    }

    @Override
    public void refresh() {
        load(() -> {
            List<Posting> postings = Services.POSTINGS.browseOpen("");
            Set<Long> applied = new HashSet<>();
            for (Application a : Services.WORKFLOW.myApplications(user)) {
                applied.add(a.getPostingId());
            }
            return new Object[]{postings, applied};
        }, result -> {
            @SuppressWarnings("unchecked") List<Posting> postings = (List<Posting>) result[0];
            @SuppressWarnings("unchecked") Set<Long> applied = (Set<Long>) result[1];
            appliedPostingIds = applied;
            table.setRows(postings);
            updateDetails();
        });
    }

    private void updateDetails() {
        Posting p = table.selected().orElse(null);
        if (p == null) {
            details.showPlaceholder("Select an internship to read the full description.");
            apply.setEnabled(false);
            apply.setText("Apply now");
            return;
        }
        details.show(DetailsView.builder(p.getTitle())
                .row("Company", p.getCompanyName())
                .row("Location", p.getLocation())
                .row("Work mode", p.getWorkMode())
                .row("Stipend", p.getStipend())
                .row("Openings", p.getOpenings())
                .row("Apply by", p.getDeadline())
                .section("About the role", p.getDescription()));
        boolean already = appliedPostingIds.contains(p.getId());
        apply.setEnabled(!already);
        apply.setText(already ? "Already applied" : "Apply now");
    }

    private void applyTo() {
        Posting p = table.selected().orElse(null);
        if (p == null || appliedPostingIds.contains(p.getId())) {
            return;
        }
        JTextArea note = Inputs.area("", 7);
        FormPanel form = new FormPanel()
                .add("Internship", new javax.swing.JLabel(p.getTitle() + " at " + p.getCompanyName()))
                .add("Cover note", Inputs.scroll(note))
                .addHint("Your career office reviews this first and refers you to the company. Minimum 20 characters.");
        boolean saved = FormDialog.show(this, "Apply for internship",
                "Tell the career office and the company why you are a good fit.", form, "Submit application",
                () -> Services.WORKFLOW.apply(user, p.getId(), note.getText()));
        if (saved) {
            dataChanged("Application submitted to your career office");
        }
    }
}
