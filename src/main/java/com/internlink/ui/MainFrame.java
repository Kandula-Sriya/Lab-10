package com.internlink.ui;

import com.internlink.model.UserAccount;
import com.internlink.service.Services;
import com.internlink.ui.components.Inputs;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.SwingConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

/** Main window after sign-in: dark sidebar with the role's pages, a header and the page content. */
public class MainFrame extends JFrame {

    private final UserAccount user;
    private final List<AbstractPage> pages;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JLabel pageTitle = new JLabel();
    private final JLabel pageSubtitle = new JLabel();
    private final JLabel pendingBadge = new JLabel();
    private AbstractPage current;

    public MainFrame(UserAccount user) {
        super("InternLink - " + user.getRole().label());
        this.user = user;
        this.pages = Workspace.pagesFor(user);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                App.exit();
            }
        });
        setMinimumSize(new Dimension(1120, 700));
        setSize(1320, 820);
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.add(buildSidebar(), BorderLayout.WEST);
        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BACKGROUND);
        main.add(buildHeader(), BorderLayout.NORTH);
        content.setOpaque(false);
        content.setBorder(BorderFactory.createEmptyBorder(4, 28, 24, 28));
        for (AbstractPage p : pages) {
            p.setDataChangedListener(this::refreshPending);
            content.add(p.view(), p.title());
        }
        main.add(content, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        setContentPane(root);
        App.setIcon(this);
        show(pages.get(0));
    }

    private JComponent buildSidebar() {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(250, 0));
        side.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("InternLink");
        brand.setFont(Theme.font(Font.BOLD, 22f));
        brand.setForeground(Color.WHITE);
        brand.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        JLabel tagline = new JLabel("Internship placement network");
        tagline.setFont(Theme.font(Font.PLAIN, 12f));
        tagline.setForeground(Theme.SIDEBAR_TEXT);
        tagline.setBorder(BorderFactory.createEmptyBorder(2, 8, 20, 0));
        top.add(brand);
        top.add(tagline);
        top.add(userCard());
        top.add(Box.createVerticalStrut(18));

        JLabel menu = new JLabel("MENU");
        menu.setFont(Theme.font(Font.BOLD, 11f));
        menu.setForeground(new Color(0x64748B));
        menu.setBorder(BorderFactory.createEmptyBorder(0, 10, 8, 0));
        top.add(menu);

        ButtonGroup group = new ButtonGroup();
        for (AbstractPage p : pages) {
            JToggleButton b = navButton(p.title());
            group.add(b);
            b.addActionListener(e -> show(p));
            if (p == pages.get(0)) {
                b.setSelected(true);
            }
            top.add(b);
            top.add(Box.createVerticalStrut(4));
        }
        side.add(top, BorderLayout.NORTH);

        JButton logout = new JButton("Sign out");
        logout.setForeground(Theme.SIDEBAR_TEXT);
        logout.setBackground(Theme.SIDEBAR_HOVER);
        logout.setFocusPainted(false);
        logout.setBorder(BorderFactory.createEmptyBorder(10, 12, 10, 12));
        logout.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logout.addActionListener(e -> signOut());
        side.add(logout, BorderLayout.SOUTH);
        return side;
    }

    private JComponent userCard() {
        JPanel card = new JPanel(new BorderLayout(10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.SIDEBAR_HOVER);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        card.setAlignmentX(0f);

        JLabel avatar = new JLabel(user.initials(), SwingConstants.CENTER) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.PRIMARY);
                g2.fillOval(0, 0, getWidth() - 1, getHeight() - 1);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        avatar.setPreferredSize(new Dimension(40, 40));
        avatar.setForeground(Color.WHITE);
        avatar.setFont(Theme.font(Font.BOLD, 14f));

        JPanel text = new JPanel(new BorderLayout());
        text.setOpaque(false);
        JLabel name = new JLabel(user.getFullName());
        name.setForeground(Color.WHITE);
        name.setFont(Theme.font(Font.BOLD, 13f));
        JLabel role = new JLabel(user.getRole().label() + " · " + user.getEnterpriseName());
        role.setForeground(Theme.SIDEBAR_TEXT);
        role.setFont(Theme.font(Font.PLAIN, 11f));
        role.setToolTipText(user.getEnterpriseName());
        text.add(name, BorderLayout.NORTH);
        text.add(role, BorderLayout.SOUTH);
        card.add(avatar, BorderLayout.WEST);
        card.add(text, BorderLayout.CENTER);
        return card;
    }

    private JToggleButton navButton(String text) {
        JToggleButton b = new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (isSelected()) {
                    g2.setColor(Theme.SIDEBAR_ACTIVE);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                    g2.setColor(new Color(0x60A5FA));
                    g2.fillRoundRect(0, 8, 4, getHeight() - 16, 4, 4);
                } else if (getModel().isRollover()) {
                    g2.setColor(Theme.SIDEBAR_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
                }
                g2.setFont(getFont());
                g2.setColor(isSelected() ? Color.WHITE : Theme.SIDEBAR_TEXT);
                int y = (getHeight() + g2.getFontMetrics().getAscent() - g2.getFontMetrics().getDescent()) / 2;
                g2.drawString(getText(), 16, y);
                g2.dispose();
            }
        };
        b.setFont(Theme.font(Font.PLAIN, 14f));
        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(false);
        b.setRolloverEnabled(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        b.setPreferredSize(new Dimension(220, 40));
        b.setAlignmentX(0f);
        return b;
    }

    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(24, 28, 16, 28));
        JPanel titles = new JPanel(new BorderLayout(0, 4));
        titles.setOpaque(false);
        pageTitle.setFont(Theme.font(Font.BOLD, 24f));
        pageTitle.setForeground(Theme.TEXT);
        pageSubtitle.setFont(Theme.font(Font.PLAIN, 13f));
        pageSubtitle.setForeground(Theme.MUTED);
        titles.add(pageTitle, BorderLayout.NORTH);
        titles.add(pageSubtitle, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 6));
        right.setOpaque(false);
        pendingBadge.setOpaque(true);
        pendingBadge.setFont(Theme.font(Font.BOLD, 12f));
        pendingBadge.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        pendingBadge.setVisible(false);
        JButton refresh = Inputs.secondary("Refresh");
        refresh.setToolTipText("Reload data from the database");
        refresh.addActionListener(e -> {
            if (current != null) {
                current.refresh();
            }
            refreshPending();
        });
        right.add(pendingBadge);
        right.add(refresh);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void show(AbstractPage page) {
        current = page;
        pageTitle.setText(page.title());
        pageSubtitle.setText(page.subtitle());
        cards.show(content, page.title());
        page.refresh();
        refreshPending();
    }

    private void refreshPending() {
        UiTasks.run(null, () -> Services.REPORTS.pendingFor(user), count -> {
            boolean student = user.getRole() == com.internlink.model.Role.STUDENT;
            if (count > 0) {
                pendingBadge.setText(student ? count + " offer(s) waiting for your answer" : count + " item(s) need action");
                pendingBadge.setBackground(Theme.toneBackground(com.internlink.model.Tone.WARNING));
                pendingBadge.setForeground(Theme.toneForeground(com.internlink.model.Tone.WARNING));
            } else {
                pendingBadge.setText("All caught up");
                pendingBadge.setBackground(Theme.toneBackground(com.internlink.model.Tone.SUCCESS));
                pendingBadge.setForeground(Theme.toneForeground(com.internlink.model.Tone.SUCCESS));
            }
            pendingBadge.setVisible(true);
        });
    }

    private void signOut() {
        int answer = javax.swing.JOptionPane.showConfirmDialog(this, "Sign out of InternLink?", "Sign out",
                javax.swing.JOptionPane.YES_NO_OPTION);
        if (answer == javax.swing.JOptionPane.YES_OPTION) {
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
