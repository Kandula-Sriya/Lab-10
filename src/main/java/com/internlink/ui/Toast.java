package com.internlink.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JWindow;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Window;

/** Small confirmation message that appears at the bottom-right of the window and fades away. */
public final class Toast {

    private Toast() {
    }

    public static void show(Component owner, String message) {
        Window window = owner instanceof Window w ? w : SwingUtilities.getWindowAncestor(owner);
        if (window == null || !window.isShowing()) {
            return;
        }
        JWindow toast = new JWindow(window);
        JLabel label = new JLabel("✓  " + message);
        label.setForeground(java.awt.Color.WHITE);
        label.setFont(Theme.font(java.awt.Font.BOLD, 13f));
        label.setOpaque(true);
        label.setBackground(new java.awt.Color(0x0F172A));
        label.setBorder(BorderFactory.createEmptyBorder(12, 18, 12, 18));
        toast.add(label);
        toast.pack();
        int x = window.getX() + window.getWidth() - toast.getWidth() - 28;
        int y = window.getY() + window.getHeight() - toast.getHeight() - 28;
        toast.setLocation(x, y);
        toast.setFocusableWindowState(false);
        toast.setVisible(true);
        Timer timer = new Timer(2600, e -> toast.dispose());
        timer.setRepeats(false);
        timer.start();
    }
}
