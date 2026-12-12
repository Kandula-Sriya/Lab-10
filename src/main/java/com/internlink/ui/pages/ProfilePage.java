package com.internlink.ui.pages;

import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.Formats;
import com.internlink.ui.Theme;
import com.internlink.ui.UiTasks;
import com.internlink.ui.components.FormPanel;
import com.internlink.ui.components.Inputs;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/** Every user can update their own details and password (UPDATE on users). */
public class ProfilePage extends AbstractPage {

    private final JTextField name = Inputs.text("", "Full name");
    private final JTextField email = Inputs.text("", "Email");
    private final JTextField program = Inputs.text("", "Program");
    private final JPasswordField current = new JPasswordField(24);
    private final JPasswordField next = new JPasswordField(24);
    private final JPasswordField confirmNext = new JPasswordField(24);

    public ProfilePage(UserAccount user) {
        super(user);
        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        FormPanel details = new FormPanel();
        details.addFull(heading("Your details"));
        details.add("Username", readOnly(user.getUsername()));
        details.add("Role", readOnly(user.getRole().label()));
        details.add("Organisation", readOnly(user.getEnterpriseName()));
        if (user.getRole() == Role.STUDENT) {
            details.add("GPA", readOnly(Formats.of(user.getGpa()) + "  (maintained by the career office)"));
        } else {
            details.add("Job title", readOnly(user.getJobTitle()));
        }
        details.add("Full name", name);
        details.add("Email", email);
        if (user.getRole() == Role.STUDENT) {
            details.add("Program", program);
        }
        JButton save = Inputs.primary("Save changes");
        save.addActionListener(e -> {
            if (UiTasks.attempt(this, () -> Services.USERS.updateOwnProfile(user, name.getText(), email.getText(),
                    program.getText()))) {
                dataChanged("Profile saved");
            }
        });
        details.addFull(right(save));

        FormPanel password = new FormPanel();
        password.addFull(heading("Change password"));
        password.add("Current password", current);
        password.add("New password", next);
        password.add("Confirm new", confirmNext);
        password.addHint("At least 8 characters. Passwords are stored as salted SHA-256 hashes.");
        JButton change = Inputs.primary("Update password");
        change.addActionListener(e -> {
            if (UiTasks.attempt(this, () -> Services.AUTH.changePassword(user, new String(current.getPassword()),
                    new String(next.getPassword()), new String(confirmNext.getPassword())))) {
                current.setText("");
                next.setText("");
                confirmNext.setText("");
                dataChanged("Password updated");
            }
        });
        password.addFull(right(change));

        JPanel left = wrap(details);
        JPanel rightCard = wrap(password);
        grid.add(left);
        grid.add(rightCard);
        add(grid, BorderLayout.NORTH);
    }

    private static JPanel wrap(JPanel inner) {
        JPanel card = new JPanel(new BorderLayout());
        Inputs.card(card);
        card.add(inner, BorderLayout.NORTH);
        return card;
    }

    private static JPanel right(JButton b) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(b, BorderLayout.EAST);
        return p;
    }

    private static JLabel heading(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 16f));
        return l;
    }

    private static JLabel readOnly(String text) {
        JLabel l = new JLabel(text == null ? "-" : text);
        l.setForeground(Theme.TEXT);
        return l;
    }

    @Override
    public String title() {
        return "My Profile";
    }

    @Override
    public String subtitle() {
        return "Contact details and password";
    }

    @Override
    public void refresh() {
        name.setText(user.getFullName());
        email.setText(user.getEmail());
        program.setText(user.getProgram() == null ? "" : user.getProgram());
    }
}
