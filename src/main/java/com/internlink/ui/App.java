package com.internlink.ui;

import com.internlink.config.Database;

import javax.swing.JFrame;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;

/** UI bootstrap helpers shared by the frames. */
public final class App {

    private static BufferedImage icon;

    private App() {
    }

    public static void exit() {
        Database.shutdown();
        System.exit(0);
    }

    /** Draws the window icon in code so no image files are needed. */
    public static synchronized void setIcon(JFrame frame) {
        if (icon == null) {
            icon = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = icon.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setColor(Theme.PRIMARY);
            g.fillRoundRect(0, 0, 64, 64, 18, 18);
            g.setColor(Color.WHITE);
            g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 30));
            g.drawString("IL", 14, 43);
            g.dispose();
        }
        frame.setIconImage(icon);
    }
}
