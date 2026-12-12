package com.internlink.ui.components;

import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerDateModel;
import java.awt.Color;
import java.awt.Dimension;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;

/** Factory methods for consistently styled inputs and buttons. */
public final class Inputs {

    private Inputs() {
    }

    public static JTextField text(String value, String placeholder) {
        JTextField f = new JTextField(value == null ? "" : value, 26);
        f.putClientProperty("JTextField.placeholderText", placeholder);
        f.putClientProperty("JTextField.showClearButton", true);
        return f;
    }

    public static JTextArea area(String value, int rows) {
        JTextArea a = new JTextArea(value == null ? "" : value, rows, 32);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        return a;
    }

    public static JScrollPane scroll(JTextArea area) {
        JScrollPane s = new JScrollPane(area);
        s.setPreferredSize(new Dimension(380, area.getRows() * 22 + 16));
        return s;
    }

    public static JButton primary(String text) {
        JButton b = new JButton(text);
        b.setBackground(Theme.PRIMARY);
        b.setForeground(Color.WHITE);
        b.setFont(Theme.font(java.awt.Font.BOLD, 13f));
        b.setFocusPainted(false);
        return b;
    }

    public static JButton secondary(String text) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        return b;
    }

    public static JButton danger(String text) {
        JButton b = new JButton(text);
        b.setForeground(Theme.DANGER);
        b.setFocusPainted(false);
        return b;
    }

    public static JTextField search(String placeholder) {
        JTextField f = text("", placeholder);
        f.setColumns(22);
        f.putClientProperty("JTextField.leadingIcon", null);
        return f;
    }

    public static JSpinner dateTime(LocalDateTime initial) {
        SpinnerDateModel model = new SpinnerDateModel(toDate(initial), null, null, java.util.Calendar.MINUTE);
        JSpinner s = new JSpinner(model);
        s.setEditor(new JSpinner.DateEditor(s, "yyyy-MM-dd HH:mm"));
        return s;
    }

    public static JSpinner date(LocalDate initial) {
        SpinnerDateModel model = new SpinnerDateModel(toDate(initial.atStartOfDay()), null, null, java.util.Calendar.DAY_OF_MONTH);
        JSpinner s = new JSpinner(model);
        s.setEditor(new JSpinner.DateEditor(s, "yyyy-MM-dd"));
        return s;
    }

    public static LocalDateTime dateTimeOf(JSpinner spinner) {
        commit(spinner);
        Date d = (Date) spinner.getValue();
        return LocalDateTime.ofInstant(d.toInstant(), ZoneId.systemDefault()).withSecond(0).withNano(0);
    }

    public static LocalDate dateOf(JSpinner spinner) {
        return dateTimeOf(spinner).toLocalDate();
    }

    private static void commit(JSpinner spinner) {
        try {
            spinner.commitEdit();
        } catch (java.text.ParseException e) {
            throw new com.internlink.service.ValidationException("Enter the date in the format shown, for example 2027-03-15.");
        }
    }

    private static Date toDate(LocalDateTime t) {
        return Date.from(t.atZone(ZoneId.systemDefault()).toInstant());
    }

    public static void card(JComponent c) {
        c.setBackground(Theme.CARD);
        c.setOpaque(true);
        c.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(Theme.BORDER),
                BorderFactory.createEmptyBorder(18, 20, 18, 20)));
    }
}
