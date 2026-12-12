package com.internlink.ui.components;

import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/** Two-column label / field form built with GridBagLayout. */
public class FormPanel extends JPanel {

    private int row;

    public FormPanel() {
        super(new GridBagLayout());
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
    }

    public FormPanel add(String label, JComponent field) {
        JLabel l = new JLabel(label);
        l.setFont(Theme.font(Font.BOLD, 12f));
        l.setForeground(Theme.MUTED);
        GridBagConstraints lc = new GridBagConstraints();
        lc.gridx = 0;
        lc.gridy = row;
        lc.anchor = GridBagConstraints.NORTHWEST;
        lc.insets = new Insets(9, 0, 6, 14);
        super.add(l, lc);

        GridBagConstraints fc = new GridBagConstraints();
        fc.gridx = 1;
        fc.gridy = row;
        fc.weightx = 1;
        fc.fill = GridBagConstraints.HORIZONTAL;
        fc.insets = new Insets(4, 0, 4, 0);
        super.add(field, fc);
        row++;
        return this;
    }

    public FormPanel addFull(JComponent component) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridy = row++;
        c.gridwidth = 2;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(6, 0, 6, 0);
        super.add(component, c);
        return this;
    }

    public FormPanel addHint(String text) {
        JLabel hint = new JLabel("<html><div style='width:360px'>" + text + "</div></html>");
        hint.setForeground(Theme.MUTED);
        hint.setFont(Theme.font(Font.PLAIN, 12f));
        return addFull(hint);
    }
}
