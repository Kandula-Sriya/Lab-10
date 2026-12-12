package com.internlink.ui;

import com.internlink.config.DataAccessException;
import com.internlink.service.ValidationException;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.Component;
import java.awt.Cursor;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Runs database work off the UI thread and turns every failure into a friendly dialog instead of a crash. */
public final class UiTasks {

    private UiTasks() {
    }

    public static <T> void run(Component owner, Callable<T> work, Consumer<T> onSuccess) {
        Cursor previous = owner == null ? null : owner.getCursor();
        if (owner != null) {
            owner.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        }
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return work.call();
            }

            @Override
            protected void done() {
                if (owner != null) {
                    owner.setCursor(previous);
                }
                try {
                    T result = get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    showError(owner, e.getCause() == null ? e : e.getCause());
                } catch (RuntimeException e) {
                    showError(owner, e);
                }
            }
        }.execute();
    }

    /** Runs a quick action on the UI thread, reporting validation and database problems in a dialog. */
    public static boolean attempt(Component owner, Runnable action) {
        try {
            action.run();
            return true;
        } catch (RuntimeException e) {
            showError(owner, e);
            return false;
        }
    }

    public static String messageOf(Throwable t) {
        if (t instanceof ValidationException || t instanceof DataAccessException) {
            return t.getMessage();
        }
        return "Something went wrong: " + (t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage());
    }

    public static void showError(Component owner, Throwable t) {
        boolean expected = t instanceof ValidationException || t instanceof DataAccessException;
        if (!expected) {
            t.printStackTrace();
        }
        Runnable show = () -> JOptionPane.showMessageDialog(
                owner == null ? null : SwingUtilities.getWindowAncestor(owner) != null
                        ? SwingUtilities.getWindowAncestor(owner) : owner,
                messageOf(t),
                t instanceof ValidationException ? "Please check" : "Problem",
                t instanceof ValidationException ? JOptionPane.WARNING_MESSAGE : JOptionPane.ERROR_MESSAGE);
        if (SwingUtilities.isEventDispatchThread()) {
            show.run();
        } else {
            SwingUtilities.invokeLater(show);
        }
    }
}
