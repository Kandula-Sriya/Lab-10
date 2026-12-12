package com.internlink.ui.components;

import com.internlink.model.Labeled;
import com.internlink.ui.Formats;
import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.math.BigDecimal;

/** Formats dates and numbers, and draws coloured pill badges for status values. */
public class CellRenderer extends DefaultTableCellRenderer {

    private Labeled badge;

    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
                                                   int row, int column) {
        JLabel label = (JLabel) super.getTableCellRendererComponent(table, Formats.of(value), isSelected, false, row, column);
        label.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
        label.setHorizontalAlignment(value instanceof Number || value instanceof BigDecimal
                ? SwingConstants.RIGHT : SwingConstants.LEFT);
        badge = value instanceof Labeled l ? l : null;
        if (badge != null) {
            label.setForeground(Theme.toneForeground(badge.tone()));
            label.setFont(Theme.font(java.awt.Font.BOLD, 12f));
        } else {
            label.setForeground(Theme.TEXT);
            label.setFont(table.getFont());
        }
        return label;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (badge != null) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setColor(getBackground());
            g2.fillRect(0, 0, getWidth(), getHeight());
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int textWidth = g2.getFontMetrics(getFont()).stringWidth(getText());
            int pillWidth = Math.min(getWidth() - 12, textWidth + 20);
            int pillHeight = 22;
            int y = (getHeight() - pillHeight) / 2;
            g2.setColor(Theme.toneBackground(badge.tone()));
            g2.fillRoundRect(6, y, pillWidth, pillHeight, pillHeight, pillHeight);
            g2.dispose();
            setOpaque(false);
            super.paintComponent(g);
            setOpaque(true);
        } else {
            super.paintComponent(g);
        }
    }
}
