package com.internlink.ui.components;

import com.internlink.ui.Theme;
import com.internlink.ui.UiTasks;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Window;
import java.awt.event.KeyEvent;

/**
 * Modal dialog around a form. The primary button runs the save action; if it throws, the message is shown
 * inside the dialog and the dialog stays open so the user can fix the input.
 */
public final class FormDialog {

    private FormDialog() {
    }

    public static boolean show(Component parent, String title, String subtitle, JComponent form, String okText,
                               Runnable onOk) {
        Window owner = parent instanceof Window w ? w : SwingUtilities.getWindowAncestor(parent);
        JDialog dialog = new JDialog(owner, title, java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        boolean[] saved = {false};

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 18, 26));
        root.setBackground(java.awt.Color.WHITE);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(Theme.font(Font.BOLD, 18f));
        header.add(t, BorderLayout.NORTH);
        if (subtitle != null) {
            JLabel s = new JLabel("<html><div style='width:380px'>" + subtitle + "</div></html>");
            s.setForeground(Theme.MUTED);
            header.add(s, BorderLayout.CENTER);
        }
        root.add(header, BorderLayout.NORTH);
        root.add(form, BorderLayout.CENTER);

        JLabel error = new JLabel(" ");
        error.setForeground(Theme.DANGER);
        error.setFont(Theme.font(Font.BOLD, 12f));

        JButton cancel = new JButton("Cancel");
        JButton ok = new JButton(okText);
        ok.putClientProperty("JButton.buttonType", "default");
        ok.setBackground(Theme.PRIMARY);
        ok.setForeground(java.awt.Color.WHITE);
        cancel.addActionListener(e -> dialog.dispose());
        ok.addActionListener(e -> {
            try {
                onOk.run();
                saved[0] = true;
                dialog.dispose();
            } catch (RuntimeException ex) {
                error.setText("<html><div style='width:380px'>" + com.internlink.ui.Formats.html(UiTasks.messageOf(ex))
                        + "</div></html>");
                if (!(ex instanceof com.internlink.service.ValidationException)
                        && !(ex instanceof com.internlink.config.DataAccessException)) {
                    ex.printStackTrace();
                }
                dialog.pack();
            }
        });

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancel);
        buttons.add(ok);
        JPanel south = new JPanel(new BorderLayout(0, 10));
        south.setOpaque(false);
        south.add(error, BorderLayout.NORTH);
        south.add(buttons, BorderLayout.SOUTH);
        root.add(south, BorderLayout.SOUTH);

        dialog.setContentPane(root);
        dialog.getRootPane().setDefaultButton(form instanceof JComponent && containsTextArea(form) ? null : ok);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JRootPane.WHEN_IN_FOCUSED_WINDOW);
        dialog.pack();
        dialog.setMinimumSize(new java.awt.Dimension(460, dialog.getHeight()));
        dialog.setResizable(true);
        dialog.setLocationRelativeTo(owner);
        dialog.setVisible(true);
        return saved[0];
    }

    private static boolean containsTextArea(Component c) {
        if (c instanceof javax.swing.JTextArea) {
            return true;
        }
        if (c instanceof java.awt.Container container) {
            for (Component child : container.getComponents()) {
                if (containsTextArea(child)) {
                    return true;
                }
            }
        }
        return false;
    }
}
