package com.internlink.ui;

import com.internlink.config.Database;
import com.internlink.model.UserAccount;
import com.internlink.service.Services;
import com.internlink.ui.components.Inputs;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Sign-in window with a branded panel and a live database status indicator. */
public class LoginFrame extends JFrame {

    private final JTextField username = Inputs.text("", "Username");
    private final JPasswordField password = new JPasswordField(26);
    private final JButton signIn = Inputs.primary("Sign in");
    private final JLabel error = new JLabel(" ");
    private final JLabel dbStatus = new JLabel("Checking database connection...");

    public LoginFrame() {
        super("InternLink - Sign in");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                App.exit();
            }
        });
        setSize(980, 620);
        setMinimumSize(new Dimension(860, 560));
        setLocationRelativeTo(null);
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        setContentPane(root);
        App.setIcon(this);
        checkDatabase();
    }

    private JComponent brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x1E3A8A), getWidth(), getHeight(), new Color(0x0F172A)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(getWidth() - 220, -80, 320, 320);
                g2.fillOval(-120, getHeight() - 200, 300, 300);
                g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(BorderFactory.createEmptyBorder(70, 56, 50, 40));
        JLabel title = new JLabel("InternLink");
        title.setFont(Theme.font(Font.BOLD, 40f));
        title.setForeground(Color.WHITE);
        JLabel sub = new JLabel("<html>Universities and companies working together<br>to place students in internships.</html>");
        sub.setFont(Theme.font(Font.PLAIN, 16f));
        sub.setForeground(new Color(0xBFDBFE));
        p.add(title);
        p.add(Box.createVerticalStrut(10));
        p.add(sub);
        p.add(Box.createVerticalStrut(40));
        String[][] steps = {
                {"1", "Students apply to open internships"},
                {"2", "Career offices endorse and refer candidates"},
                {"3", "Company HR schedules interviews"},
                {"4", "Interviewers send feedback, HR decides"},
                {"5", "Decisions flow back to the university"}};
        for (String[] s : steps) {
            p.add(step(s[0], s[1]));
            p.add(Box.createVerticalStrut(12));
        }
        return p;
    }

    private JComponent step(String number, String text) {
        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(420, 30));
        JLabel n = new JLabel(number, JLabel.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(255, 255, 255, 40));
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        n.setPreferredSize(new Dimension(28, 28));
        n.setForeground(Color.WHITE);
        n.setFont(Theme.font(Font.BOLD, 13f));
        JLabel t = new JLabel(text);
        t.setForeground(Color.WHITE);
        t.setFont(Theme.font(Font.PLAIN, 14f));
        row.add(n, BorderLayout.WEST);
        row.add(t, BorderLayout.CENTER);
        return row;
    }

    private JComponent formPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);
        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(340, 440));

        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(Theme.font(Font.BOLD, 26f));
        JLabel hint = new JLabel("Sign in with your InternLink account");
        hint.setForeground(Theme.MUTED);

        password.putClientProperty("JTextField.placeholderText", "Password");
        password.putClientProperty("JPasswordField.showRevealButton", true);
        for (JComponent c : new JComponent[]{username, password, signIn}) {
            c.setMaximumSize(new Dimension(340, 40));
            c.setPreferredSize(new Dimension(340, 40));
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        error.setForeground(Theme.DANGER);
        error.setFont(Theme.font(Font.BOLD, 12f));
        dbStatus.setFont(Theme.font(Font.PLAIN, 12f));
        dbStatus.setForeground(Theme.MUTED);

        JLabel demo = new JLabel("<html><div style='width:300px;color:#64748B'><b>Demo accounts</b> (password: password123)<br>"
                + "student1 &middot; uadmin &middot; hradmin &middot; interviewer1</div></html>");
        demo.setFont(Theme.font(Font.PLAIN, 12f));

        for (JComponent c : new JComponent[]{welcome, hint, error, dbStatus, demo}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        form.add(welcome);
        form.add(Box.createVerticalStrut(4));
        form.add(hint);
        form.add(Box.createVerticalStrut(28));
        form.add(label("Username"));
        form.add(username);
        form.add(Box.createVerticalStrut(14));
        form.add(label("Password"));
        form.add(password);
        form.add(Box.createVerticalStrut(10));
        form.add(error);
        form.add(Box.createVerticalStrut(10));
        form.add(signIn);
        form.add(Box.createVerticalStrut(20));
        form.add(dbStatus);
        form.add(Box.createVerticalStrut(18));
        form.add(demo);
        outer.add(form);

        signIn.addActionListener(e -> doLogin());
        username.addActionListener(e -> password.requestFocusInWindow());
        password.addActionListener(e -> doLogin());
        return outer;
    }

    private JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(Font.BOLD, 12f));
        l.setForeground(Theme.MUTED);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 6, 0));
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        return l;
    }

    private void checkDatabase() {
        UiTasks.run(null, () -> {
            String problem = Database.checkConnection();
            return problem == null ? "" : problem;
        }, problem -> {
            if (problem.isEmpty()) {
                dbStatus.setText("●  Database connected");
                dbStatus.setForeground(Theme.SUCCESS);
            } else {
                dbStatus.setText("<html><div style='width:320px'>●  " + Formats.html(problem) + "</div></html>");
                dbStatus.setForeground(Theme.DANGER);
            }
        });
    }

    private void doLogin() {
        error.setText(" ");
        String user = username.getText();
        String pass = new String(password.getPassword());
        signIn.setEnabled(false);
        signIn.setText("Signing in...");
        new javax.swing.SwingWorker<UserAccount, Void>() {
            @Override
            protected UserAccount doInBackground() {
                return Services.AUTH.login(user, pass);
            }

            @Override
            protected void done() {
                signIn.setEnabled(true);
                signIn.setText("Sign in");
                try {
                    UserAccount account = get();
                    dispose();
                    new MainFrame(account).setVisible(true);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (java.util.concurrent.ExecutionException e) {
                    error.setText("<html><div style='width:330px'>" + Formats.html(UiTasks.messageOf(e.getCause()))
                            + "</div></html>");
                    password.selectAll();
                    password.requestFocusInWindow();
                    checkDatabase();
                }
            }
        }.execute();
    }
}
