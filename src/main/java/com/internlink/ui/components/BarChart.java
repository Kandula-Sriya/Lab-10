package com.internlink.ui.components;

import com.internlink.model.Labeled;
import com.internlink.ui.Theme;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/** Horizontal bar chart drawn with Java2D, one bar per status, coloured by the status tone. */
public class BarChart extends JPanel {

    private Map<? extends Labeled, Long> data = new LinkedHashMap<>();
    private final String title;

    public BarChart(String title) {
        this.title = title;
        setOpaque(false);
        setPreferredSize(new Dimension(400, 330));
    }

    public void setData(Map<? extends Labeled, Long> data) {
        this.data = data == null ? new LinkedHashMap<>() : data;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth();
        int h = getHeight();
        g2.setColor(Theme.CARD);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

        g2.setFont(Theme.font(Font.BOLD, 15f));
        g2.setColor(Theme.TEXT);
        g2.drawString(title, 22, 34);

        long max = data.values().stream().mapToLong(Long::longValue).max().orElse(0);
        int top = 56;
        int rows = Math.max(1, data.size());
        int rowHeight = Math.max(22, Math.min(34, (h - top - 16) / rows));
        g2.setFont(Theme.font(Font.PLAIN, 12f));
        FontMetrics fm = g2.getFontMetrics();
        int labelWidth = 170;
        int barLeft = 22 + labelWidth;
        int barMax = Math.max(40, w - barLeft - 60);

        if (max == 0) {
            g2.setColor(Theme.MUTED);
            g2.drawString("No applications yet. Data appears here as soon as work starts flowing.", 22, top + 20);
            g2.dispose();
            return;
        }
        int y = top;
        for (Map.Entry<? extends Labeled, Long> e : data.entrySet()) {
            String label = e.getKey().label();
            g2.setColor(Theme.MUTED);
            g2.drawString(label, 22, y + rowHeight / 2 + fm.getAscent() / 2 - 2);
            int barWidth = (int) Math.round((double) e.getValue() / max * barMax);
            g2.setColor(new java.awt.Color(0xF1F5F9));
            g2.fillRoundRect(barLeft, y + 5, barMax, rowHeight - 10, 8, 8);
            if (barWidth > 0) {
                g2.setColor(Theme.chartColor(e.getKey().tone()));
                g2.fillRoundRect(barLeft, y + 5, Math.max(8, barWidth), rowHeight - 10, 8, 8);
            }
            g2.setColor(Theme.TEXT);
            g2.drawString(String.valueOf(e.getValue()), barLeft + barMax + 10, y + rowHeight / 2 + fm.getAscent() / 2 - 2);
            y += rowHeight;
        }
        g2.dispose();
    }
}
