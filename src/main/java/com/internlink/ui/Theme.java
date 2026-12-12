package com.internlink.ui;

import com.formdev.flatlaf.FlatLightLaf;
import com.internlink.model.Tone;

import javax.swing.UIManager;
import java.awt.Color;
import java.awt.Font;

/** Colours, fonts and look-and-feel setup used across the whole UI. */
public final class Theme {

    public static final Color PRIMARY = new Color(0x2563EB);
    public static final Color PRIMARY_DARK = new Color(0x1D4ED8);
    public static final Color SIDEBAR = new Color(0x0F172A);
    public static final Color SIDEBAR_HOVER = new Color(0x1E293B);
    public static final Color SIDEBAR_ACTIVE = new Color(0x1E3A8A);
    public static final Color SIDEBAR_TEXT = new Color(0xCBD5E1);
    public static final Color BACKGROUND = new Color(0xF1F5F9);
    public static final Color CARD = Color.WHITE;
    public static final Color BORDER = new Color(0xE2E8F0);
    public static final Color TEXT = new Color(0x0F172A);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color DANGER = new Color(0xDC2626);
    public static final Color SUCCESS = new Color(0x16A34A);

    private Theme() {
    }

    public static void install() {
        try {
            FlatLightLaf.setup();
            UIManager.put("Component.arc", 10);
            UIManager.put("Button.arc", 10);
            UIManager.put("TextComponent.arc", 8);
            UIManager.put("ScrollBar.thumbArc", 999);
            UIManager.put("ScrollBar.width", 10);
            UIManager.put("Table.rowHeight", 34);
            UIManager.put("Table.showHorizontalLines", true);
            UIManager.put("Table.showVerticalLines", false);
            UIManager.put("Table.intercellSpacing", new java.awt.Dimension(0, 1));
            UIManager.put("Table.selectionBackground", new Color(0xDBEAFE));
            UIManager.put("Table.selectionForeground", TEXT);
            UIManager.put("TableHeader.height", 34);
            UIManager.put("TableHeader.background", new Color(0xF8FAFC));
            UIManager.put("Component.focusWidth", 1);
            UIManager.put("Button.default.background", PRIMARY);
            UIManager.put("Button.default.foreground", Color.WHITE);
            // FlatLaf paints a focused default button almost white, which hid the white label
            // (blank "Yes"/"OK"/"Close" buttons in dialogs). Keep every state blue.
            UIManager.put("Button.default.focusedBackground", PRIMARY);
            UIManager.put("Button.default.hoverBackground", PRIMARY_DARK);
            UIManager.put("Button.default.pressedBackground", PRIMARY_DARK);
            UIManager.put("Button.default.borderColor", PRIMARY_DARK);
            UIManager.put("Button.default.focusedBorderColor", PRIMARY_DARK);
            UIManager.put("Component.accentColor", PRIMARY);
            UIManager.put("TabbedPane.selectedBackground", Color.WHITE);
        } catch (Exception e) {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // default Swing look and feel
            }
        }
    }

    /**
     * Sizes a window to the preferred size, shrunk to the usable screen area (the taskbar excluded),
     * and centres it there. On small screens the window opens maximized so nothing is cut off.
     */
    public static void fitToScreen(java.awt.Frame window, int width, int height) {
        java.awt.Rectangle area = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        java.awt.Dimension min = window.getMinimumSize();
        int w = Math.min(width, area.width);
        int h = Math.min(height, area.height);
        window.setSize(w, h);
        window.setLocation(area.x + (area.width - w) / 2, area.y + (area.height - h) / 2);
        if (w < width || h < height || w < min.width || h < min.height) {
            window.setMinimumSize(new java.awt.Dimension(Math.min(min.width, area.width), Math.min(min.height, area.height)));
            window.setExtendedState(window.getExtendedState() | java.awt.Frame.MAXIMIZED_BOTH);
        }
    }

    public static Font font(int style, float size) {
        Font base = UIManager.getFont("defaultFont");
        if (base == null) {
            base = UIManager.getFont("Label.font");
        }
        if (base == null) {
            base = new Font(Font.SANS_SERIF, Font.PLAIN, 13);
        }
        return base.deriveFont(style, size);
    }

    public static Color toneBackground(Tone tone) {
        return switch (tone) {
            case SUCCESS -> new Color(0xDCFCE7);
            case WARNING -> new Color(0xFEF3C7);
            case DANGER -> new Color(0xFEE2E2);
            case INFO -> new Color(0xDBEAFE);
            case NEUTRAL -> new Color(0xE2E8F0);
        };
    }

    public static Color toneForeground(Tone tone) {
        return switch (tone) {
            case SUCCESS -> new Color(0x166534);
            case WARNING -> new Color(0x92400E);
            case DANGER -> new Color(0x991B1B);
            case INFO -> new Color(0x1E40AF);
            case NEUTRAL -> new Color(0x334155);
        };
    }

    public static Color chartColor(Tone tone) {
        return switch (tone) {
            case SUCCESS -> new Color(0x22C55E);
            case WARNING -> new Color(0xF59E0B);
            case DANGER -> new Color(0xEF4444);
            case INFO -> new Color(0x3B82F6);
            case NEUTRAL -> new Color(0x94A3B8);
        };
    }
}
