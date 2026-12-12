package com.internlink.ui.components;

import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** A white card showing one headline number with a coloured accent bar. */
public class StatCard extends JPanel {

    private final JLabel value = new JLabel("-");
    private final Color accent;

    public StatCard(String title, String hint, Color accent) {
        super(new BorderLayout(0, 4));
        this.accent = accent;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(18, 22, 18, 18));
        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(Theme.font(Font.BOLD, 11f));
        t.setForeground(Theme.MUTED);
        value.setFont(Theme.font(Font.BOLD, 30f));
        value.setForeground(Theme.TEXT);
        JLabel h = new JLabel(hint);
        h.setFont(Theme.font(Font.PLAIN, 12f));
        h.setForeground(Theme.MUTED);
        add(t, BorderLayout.NORTH);
        add(value, BorderLayout.CENTER);
        add(h, BorderLayout.SOUTH);
    }

    public void setValue(long v) {
        value.setText(String.valueOf(v));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(Theme.CARD);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
        g2.setColor(accent);
        g2.fillRoundRect(0, 14, 5, getHeight() - 28, 5, 5);
        g2.dispose();
        super.paintComponent(g);
    }
}
