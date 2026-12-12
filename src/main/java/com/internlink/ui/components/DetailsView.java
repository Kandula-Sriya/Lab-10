package com.internlink.ui.components;

import com.internlink.ui.Formats;
import com.internlink.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JScrollPane;

/** Read-only HTML panel used for the "details" side of list pages. */
public class DetailsView extends JScrollPane {

    private final JEditorPane pane = new JEditorPane("text/html", "");

    public DetailsView() {
        pane.setEditable(false);
        pane.putClientProperty(JEditorPane.HONOR_DISPLAY_PROPERTIES, Boolean.TRUE);
        pane.setFont(Theme.font(java.awt.Font.PLAIN, 13f));
        pane.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));
        setViewportView(pane);
        setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        showPlaceholder("Select a row to see its details.");
    }

    public void showPlaceholder(String text) {
        pane.setText("<html><body style='color:#64748B'>" + Formats.html(text) + "</body></html>");
    }

    public void show(Builder b) {
        pane.setText(b.build());
        pane.setCaretPosition(0);
    }

    public static Builder builder(String title) {
        return new Builder(title);
    }

    /** Builds the HTML: a title, then label/value rows and paragraphs. Values are escaped. */
    public static final class Builder {
        private final StringBuilder sb = new StringBuilder();

        private Builder(String title) {
            sb.append("<html><body style='color:#0F172A'>")
              .append("<div style='font-size:15px;font-weight:bold;margin-bottom:8px'>").append(Formats.html(title)).append("</div>")
              .append("<table cellpadding='3' cellspacing='0'>");
        }

        public Builder row(String label, Object value) {
            sb.append("<tr><td style='color:#64748B;padding-right:12px' valign='top'>").append(Formats.html(label))
              .append("</td><td>").append(Formats.html(Formats.of(value))).append("</td></tr>");
            return this;
        }

        private boolean tableClosed;

        public Builder section(String heading, String text) {
            closeTable();
            sb.append("<div style='margin-top:12px;font-weight:bold;color:#334155'>").append(Formats.html(heading)).append("</div>")
              .append("<div style='margin-top:4px;background:#F8FAFC;padding:8px'>").append(Formats.html(text)).append("</div>");
            return this;
        }

        private void closeTable() {
            if (!tableClosed) {
                sb.append("</table>");
                tableClosed = true;
            }
        }

        String build() {
            closeTable();
            return sb.append("</body></html>").toString();
        }
    }
}
