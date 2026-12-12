package com.internlink.ui.pages;

import com.internlink.model.Posting;
import com.internlink.model.PostingStatus;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkMode;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.UiTasks;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;
import com.internlink.ui.components.FormDialog;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.time.LocalDate;
import java.util.List;

/** Company HR creates, edits, closes and deletes internship postings. */
public class PostingsPage extends AbstractPage {

    private final DataTable<Posting> table = new DataTable<>(List.of(
            Column.of("Title", Posting::getTitle, 220),
            Column.of("Location", Posting::getLocation, 130),
            Column.of("Mode", Posting::getWorkMode, 90),
            Column.of("Stipend", Posting::getStipend, 100),
            Column.typed("Openings", Posting::getOpenings, Integer.class, 70),
            Column.typed("Deadline", Posting::getDeadline, LocalDate.class, 100),
            Column.typed("Applicants", Posting::getApplicantCount, Integer.class, 80),
            Column.of("Status", Posting::getStatus, 90)),
            "No postings yet. Use New posting to publish your first internship.");
    private final JButton edit = Inputs.secondary("Edit");
    private final JButton delete = Inputs.danger("Delete");

    public PostingsPage(UserAccount user) {
        super(user);
        JButton add = Inputs.primary("New posting");
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> table.selected().ifPresent(this::openForm));
        delete.addActionListener(e -> table.selected().ifPresent(p -> {
            if (confirm("Delete posting", "Delete \"" + p.getTitle() + "\"? This cannot be undone.")
                    && UiTasks.attempt(this, () -> Services.POSTINGS.delete(user, p.getId()))) {
                dataChanged("Posting deleted");
            }
        }));
        add(toolbar(new JComponent[]{searchBox(table::search)}, new JComponent[]{delete, edit, add}), BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        table.onSelectionChange(() -> {
            boolean has = table.selected().isPresent();
            edit.setEnabled(has);
            delete.setEnabled(has);
        });
        table.onDoubleClick(this::openForm);
        edit.setEnabled(false);
        delete.setEnabled(false);
    }

    @Override
    public String title() {
        return "Postings";
    }

    @Override
    public String subtitle() {
        return "Internships published by " + user.getEnterpriseName();
    }

    @Override
    public void refresh() {
        load(() -> Services.POSTINGS.listForCompany(user), rows -> {
            table.setRows(rows);
            boolean has = table.selected().isPresent();
            edit.setEnabled(has);
            delete.setEnabled(has);
        });
    }

    private void openForm(Posting existing) {
        boolean isNew = existing == null;
        JTextField title = Inputs.text(isNew ? "" : existing.getTitle(), "e.g. Backend Developer Intern");
        JTextField location = Inputs.text(isNew ? "" : existing.getLocation(), "City, Province");
        JComboBox<WorkMode> mode = new JComboBox<>(WorkMode.values());
        mode.setSelectedItem(isNew ? WorkMode.HYBRID : existing.getWorkMode());
        JTextField stipend = Inputs.text(isNew ? "" : existing.getStipend(), "e.g. CAD 25/hour");
        JSpinner openings = new JSpinner(new SpinnerNumberModel(isNew ? 1 : existing.getOpenings(), 0, 500, 1));
        LocalDate initialDeadline = isNew || existing.getDeadline() == null ? LocalDate.now().plusMonths(2) : existing.getDeadline();
        JSpinner deadline = Inputs.date(initialDeadline);
        JCheckBox noDeadline = new JCheckBox("No deadline", !isNew && existing.getDeadline() == null);
        noDeadline.setOpaque(false);
        deadline.setEnabled(!noDeadline.isSelected());
        noDeadline.addActionListener(e -> deadline.setEnabled(!noDeadline.isSelected()));
        JPanel deadlineRow = new JPanel(new BorderLayout(10, 0));
        deadlineRow.setOpaque(false);
        deadlineRow.add(deadline, BorderLayout.CENTER);
        deadlineRow.add(noDeadline, BorderLayout.EAST);
        JComboBox<PostingStatus> status = new JComboBox<>(PostingStatus.values());
        status.setSelectedItem(isNew ? PostingStatus.OPEN : existing.getStatus());
        JTextArea description = Inputs.area(isNew ? "" : existing.getDescription(), 6);

        FormPanel form = new FormPanel()
                .add("Title", title)
                .add("Location", location)
                .add("Work mode", mode)
                .add("Stipend", stipend)
                .add("Openings", openings)
                .add("Deadline", deadlineRow)
                .add("Status", status)
                .add("Description", Inputs.scroll(description));

        boolean saved = FormDialog.show(this, isNew ? "New posting" : "Edit posting",
                "Open postings are visible to students of every partner university.", form,
                isNew ? "Publish" : "Save", () -> {
                    Posting draft = new Posting();
                    if (!isNew) {
                        draft.setId(existing.getId());
                    }
                    draft.setTitle(title.getText());
                    draft.setLocation(location.getText());
                    draft.setWorkMode((WorkMode) mode.getSelectedItem());
                    draft.setStipend(stipend.getText());
                    try {
                        openings.commitEdit();
                    } catch (java.text.ParseException ex) {
                        throw new com.internlink.service.ValidationException("Openings must be a whole number.");
                    }
                    draft.setOpenings((Integer) openings.getValue());
                    draft.setDeadline(noDeadline.isSelected() ? null : Inputs.dateOf(deadline));
                    draft.setStatus((PostingStatus) status.getSelectedItem());
                    draft.setDescription(description.getText());
                    Services.POSTINGS.save(user, draft);
                });
        if (saved) {
            dataChanged(isNew ? "Posting published" : "Posting updated");
        }
    }
}
