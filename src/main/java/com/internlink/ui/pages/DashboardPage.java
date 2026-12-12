package com.internlink.ui.pages;

import com.internlink.model.UserAccount;
import com.internlink.service.ReportService.Summary;
import com.internlink.service.Services;
import com.internlink.ui.AbstractPage;
import com.internlink.ui.Theme;
import com.internlink.ui.components.BarChart;
import com.internlink.ui.components.StatCard;

import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.util.function.Function;

/** Role dashboard: four headline numbers and a chart of applications by status. */
public class DashboardPage extends AbstractPage {

    private final StatCard[] cards;
    private final BarChart chart;
    private final Function<UserAccount, Summary> loader;
    private final String subtitle;

    private DashboardPage(UserAccount user, String subtitle, String[][] cardText, String chartTitle,
                          Function<UserAccount, Summary> loader) {
        super(user);
        this.subtitle = subtitle;
        this.loader = loader;
        Color[] accents = {Theme.PRIMARY, new Color(0xF59E0B), new Color(0x8B5CF6), Theme.SUCCESS};
        JPanel row = new JPanel(new GridLayout(1, cardText.length, 16, 0));
        row.setOpaque(false);
        cards = new StatCard[cardText.length];
        for (int i = 0; i < cardText.length; i++) {
            cards[i] = new StatCard(cardText[i][0], cardText[i][1], accents[i % accents.length]);
            row.add(cards[i]);
        }
        add(row, BorderLayout.NORTH);
        chart = chartTitle == null ? null : new BarChart(chartTitle);
        if (chart != null) {
            add(chart, BorderLayout.CENTER);
        }
    }

    public static DashboardPage forStudent(UserAccount u) {
        return new DashboardPage(u, "Your internship search at a glance", new String[][]{
                {"Applications", "all time"}, {"In progress", "awaiting a decision"},
                {"Offers", "received or accepted"}, {"Open internships", "across all companies"}},
                "My applications by status", Services.REPORTS::student);
    }

    public static DashboardPage forUniversity(UserAccount u) {
        return new DashboardPage(u, "Placement activity for " + u.getEnterpriseName(), new String[][]{
                {"Students", "registered"}, {"Applications to review", "waiting for endorsement"},
                {"Decision notices", "from companies, unacknowledged"}, {"Students placed", "offers accepted"}},
                "Student applications by status", Services.REPORTS::university);
    }

    public static DashboardPage forCompany(UserAccount u) {
        return new DashboardPage(u, "Hiring pipeline for " + u.getEnterpriseName(), new String[][]{
                {"Open postings", "accepting applications"}, {"Referrals", "from universities, to review"},
                {"Interview feedback", "waiting for a decision"}, {"Offers made", "all time"}},
                "Candidates by status", Services.REPORTS::company);
    }

    public static DashboardPage forInterviewer(UserAccount u) {
        return new DashboardPage(u, "Your interview schedule", new String[][]{
                {"Upcoming interviews", "feedback not yet submitted"}, {"Completed interviews", "feedback submitted"}},
                null, Services.REPORTS::interviewer);
    }

    @Override
    public String title() {
        return "Dashboard";
    }

    @Override
    public String subtitle() {
        return subtitle;
    }

    @Override
    public void refresh() {
        load(() -> loader.apply(user), s -> {
            long[] values = {s.first(), s.second(), s.third(), s.fourth()};
            for (int i = 0; i < cards.length; i++) {
                cards[i].setValue(values[i]);
            }
            if (chart != null) {
                chart.setData(s.byStatus());
            }
        });
    }
}
