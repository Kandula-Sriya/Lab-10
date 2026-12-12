package com.internlink.ui.pages;

import com.internlink.model.WorkRequest;
import com.internlink.ui.Formats;

import javax.swing.BorderFactory;
import javax.swing.JEditorPane;
import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.Dimension;
import java.util.List;

/** Shows every work request of one application in order, as a vertical timeline. */
final class TimelineDialog {

    private TimelineDialog() {
    }

    static void show(Component parent, String heading, List<WorkRequest> steps) {
        StringBuilder sb = new StringBuilder("<html><body style='font-family:sans-serif;color:#0F172A'>");
        sb.append("<div style='font-size:14px;font-weight:bold;margin-bottom:10px'>").append(Formats.html(heading)).append("</div>");
        if (steps.isEmpty()) {
            sb.append("<div style='color:#64748B'>No activity yet.</div>");
        }
        int n = 1;
        for (WorkRequest w : steps) {
            sb.append("<table cellpadding='4' cellspacing='0' style='margin-bottom:8px'><tr>")
              .append("<td valign='top' style='background:#DBEAFE;color:#1E40AF;font-weight:bold' width='26' align='center'>")
              .append(n++).append("</td><td>")
              .append("<b>").append(Formats.html(w.getType().label())).append("</b>  ")
              .append("<span style='color:#64748B'>").append(Formats.html(w.getType().route())).append("</span><br>")
              .append("From ").append(Formats.html(w.getSenderName() == null ? "-" : w.getSenderName()))
              .append(" (").append(Formats.html(w.getSenderEnterpriseName())).append(") to ")
              .append(Formats.html(w.getReceiverEnterpriseName())).append("<br>")
              .append("<span style='color:#64748B'>").append(Formats.of(w.getCreatedAt())).append("</span>  ")
              .append("Status: <b>").append(Formats.html(w.getStatus().label())).append("</b>");
            if (w.getScheduledAt() != null) {
                sb.append("<br>Interview: ").append(Formats.of(w.getScheduledAt()));
            }
            if (w.getScore() != null) {
                sb.append("<br>Score: ").append(w.getScore()).append(" / 5");
            }
            if (w.getMessage() != null) {
                sb.append("<br><i>").append(Formats.html(w.getMessage())).append("</i>");
            }
            if (w.getResponse() != null) {
                sb.append("<br>Response: ").append(Formats.html(w.getResponse()));
            }
            sb.append("</td></tr></table>");
        }
        sb.append("</body></html>");
        JEditorPane pane = new JEditorPane("text/html", sb.toString());
        pane.setEditable(false);
        pane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        pane.setCaretPosition(0);
        JScrollPane scroll = new JScrollPane(pane);
        scroll.setPreferredSize(new Dimension(560, 420));
        JOptionPane.showMessageDialog(parent, scroll, "Application timeline", JOptionPane.PLAIN_MESSAGE);
    }
}
