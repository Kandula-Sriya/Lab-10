package com.internlink.ui.pages;

import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.service.Services;
import com.internlink.service.ValidationException;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.UiTasks;
import com.internlink.ui.components.Column;
import com.internlink.ui.components.DataTable;
import com.internlink.ui.components.FormDialog;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Full CRUD on the users an admin manages: students (career office) or interviewers (company HR). */
public class ManagedUsersPage extends AbstractPage {

    private final boolean students;
    private final DataTable<UserAccount> table;
    private final JButton edit = Inputs.secondary("Edit");
    private final JButton delete = Inputs.danger("Delete");

    public ManagedUsersPage(UserAccount admin) {
        super(admin);
        this.students = admin.getRole().managedRole() == Role.STUDENT;
        List<Column<UserAccount>> cols = new ArrayList<>();
        cols.add(Column.of("Name", UserAccount::getFullName, 160));
        cols.add(Column.of("Username", UserAccount::getUsername, 110));
        cols.add(Column.of("Email", UserAccount::getEmail, 210));
        if (students) {
            cols.add(Column.of("Program", UserAccount::getProgram, 170));
            cols.add(Column.typed("GPA", UserAccount::getGpa, BigDecimal.class, 60));
        } else {
            cols.add(Column.of("Job title", UserAccount::getJobTitle, 190));
        }
        cols.add(Column.of("Active", UserAccount::isActive, 60));
        cols.add(Column.typed("Created", UserAccount::getCreatedAt, LocalDateTime.class, 130));
        table = new DataTable<>(cols, "No " + noun() + "s yet. Use Add to create one.");

        JButton add = Inputs.primary("Add " + noun());
        add.addActionListener(e -> openForm(null));
        edit.addActionListener(e -> table.selected().ifPresent(this::openForm));
        delete.addActionListener(e -> table.selected().ifPresent(u -> {
            if (confirm("Delete " + noun(), "Permanently delete " + u.getFullName() + "?")
                    && UiTasks.attempt(this, () -> Services.USERS.deleteManagedUser(user, u.getId()))) {
                dataChanged(u.getFullName() + " deleted");
            }
        }));
        add(toolbar(new JComponent[]{searchBox(table::search)}, new JComponent[]{delete, edit, add}), BorderLayout.NORTH);
        add(table, BorderLayout.CENTER);
        table.onSelectionChange(this::updateButtons);
        table.onDoubleClick(this::openForm);
        updateButtons();
    }

    private String noun() {
        return students ? "student" : "interviewer";
    }

    @Override
    public String title() {
        return students ? "Students" : "Interviewers";
    }

    @Override
    public String subtitle() {
        return students ? "Student accounts of " + user.getEnterpriseName()
                : "Interviewer accounts of " + user.getEnterpriseName();
    }

    @Override
    public void refresh() {
        load(() -> Services.USERS.listManagedUsers(user), rows -> {
            table.setRows(rows);
            updateButtons();
        });
    }

    private void updateButtons() {
        boolean has = table.selected().isPresent();
        edit.setEnabled(has);
        delete.setEnabled(has);
    }

    private void openForm(UserAccount existing) {
        boolean isNew = existing == null;
        JTextField name = Inputs.text(isNew ? "" : existing.getFullName(), "Full name");
        JTextField username = Inputs.text(isNew ? "" : existing.getUsername(), "e.g. jsmith");
        JTextField email = Inputs.text(isNew ? "" : existing.getEmail(), "name@example.com");
        JTextField program = Inputs.text(isNew ? "" : existing.getProgram(), "e.g. MS Software Engineering");
        JTextField gpa = Inputs.text(isNew || existing.getGpa() == null ? "" : existing.getGpa().toPlainString(), "0.00 - 4.00");
        JTextField jobTitle = Inputs.text(isNew ? "" : existing.getJobTitle(), "e.g. Senior Engineer");
        JCheckBox active = new JCheckBox("Account is active", isNew || existing.isActive());
        active.setOpaque(false);
        JPasswordField password = new JPasswordField(24);
        password.putClientProperty("JTextField.placeholderText", isNew ? "At least 8 characters" : "Leave blank to keep current");

        FormPanel form = new FormPanel()
                .add("Full name", name)
                .add("Username", username)
                .add("Email", email);
        if (students) {
            form.add("Program", program).add("GPA", gpa);
        } else {
            form.add("Job title", jobTitle);
        }
        form.add("Password", password).add("", active);

        boolean saved = FormDialog.show(this, (isNew ? "Add " : "Edit ") + noun(),
                isNew ? "The new user signs in with this username and password." : null, form,
                isNew ? "Create" : "Save", () -> {
                    UserAccount draft = new UserAccount();
                    draft.setFullName(name.getText());
                    draft.setUsername(username.getText());
                    draft.setEmail(email.getText());
                    draft.setProgram(program.getText());
                    draft.setJobTitle(jobTitle.getText());
                    draft.setActive(active.isSelected());
                    if (students) {
                        draft.setGpa(parseGpa(gpa.getText()));
                    }
                    String pass = new String(password.getPassword());
                    if (isNew) {
                        Services.USERS.createManagedUser(user, draft, pass);
                    } else {
                        draft.setId(existing.getId());
                        Services.USERS.updateManagedUser(user, draft, pass);
                    }
                });
        if (saved) {
            dataChanged(isNew ? noun().substring(0, 1).toUpperCase() + noun().substring(1) + " created" : "Changes saved");
        }
    }

    private static BigDecimal parseGpa(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("GPA must be a number such as 3.50.");
        }
    }
}
