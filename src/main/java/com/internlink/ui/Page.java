package com.internlink.ui;

import javax.swing.JComponent;

/** One screen in the sidebar navigation. */
public interface Page {

    String title();

    String subtitle();

    JComponent view();

    /** Reload data from the database. Called every time the page is opened and after changes. */
    void refresh();
}
