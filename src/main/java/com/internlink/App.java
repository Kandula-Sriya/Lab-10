package com.internlink;

import com.internlink.ui.LoginFrame;
import com.internlink.ui.Theme;
import com.internlink.ui.UiTasks;

import javax.swing.SwingUtilities;

/** Application entry point. */
public final class App {

    private App() {
    }

    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((t, e) -> UiTasks.showError(null, e));
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            new LoginFrame().setVisible(true);
        });
    }
}
