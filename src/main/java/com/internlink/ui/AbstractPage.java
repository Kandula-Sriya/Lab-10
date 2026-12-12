package com.internlink.ui;

import com.internlink.model.UserAccount;
import com.internlink.ui.components.Inputs;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.concurrent.Callable;
import java.util.function.Consumer;

/** Base class for pages: holds the signed-in user and offers async loading, toasts and confirmations. */
public abstract class AbstractPage extends JPanel implements Page {

    protected final UserAccount user;
    private Runnable dataChangedListener = () -> { };

    protected AbstractPage(UserAccount user) {
        super(new BorderLayout(0, 14));
        this.user = user;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 0));
    }

    public UserAccount user() {
        return user;
    }

    @Override
    public JComponent view() {
        return this;
    }

    public void setDataChangedListener(Runnable listener) {
        this.dataChangedListener = listener == null ? () -> { } : listener;
    }

    /** Call after any successful change: reloads this page and the header counters. */
    protected void dataChanged(String toastMessage) {
        if (toastMessage != null) {
            Toast.show(this, toastMessage);
        }
        refresh();
        dataChangedListener.run();
    }

    protected <T> void load(Callable<T> work, Consumer<T> onSuccess) {
        UiTasks.run(this, work, onSuccess);
    }

    protected boolean confirm(String title, String message) {
        return JOptionPane.showConfirmDialog(this, message, title, JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** A toolbar row: left side for filters, right side for action buttons. */
    protected JPanel toolbar(JComponent[] left, JComponent[] right) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel l = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        l.setOpaque(false);
        for (JComponent c : left) {
            l.add(c);
        }
        JPanel r = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        r.setOpaque(false);
        for (JComponent c : right) {
            r.add(c);
        }
        bar.add(l, BorderLayout.WEST);
        bar.add(r, BorderLayout.EAST);
        return bar;
    }

    protected JTextField searchBox(Consumer<String> onChange) {
        JTextField f = Inputs.search("Search...");
        f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            @Override
            public void insertUpdate(javax.swing.event.DocumentEvent e) {
                onChange.accept(f.getText());
            }

            @Override
            public void removeUpdate(javax.swing.event.DocumentEvent e) {
                onChange.accept(f.getText());
            }

            @Override
            public void changedUpdate(javax.swing.event.DocumentEvent e) {
                onChange.accept(f.getText());
            }
        });
        return f;
    }

    protected static JComponent gap(int w) {
        return (JComponent) Box.createHorizontalStrut(w);
    }
}
