package com.internlink.ui;

import com.internlink.model.UserAccount;
import com.internlink.ui.pages.ActivityPage;
import com.internlink.ui.pages.DashboardPage;
import com.internlink.ui.pages.InboxPages;
import com.internlink.ui.pages.InterviewsPage;
import com.internlink.ui.pages.ManagedUsersPage;
import com.internlink.ui.pages.MyApplicationsPage;
import com.internlink.ui.pages.PostingsPage;
import com.internlink.ui.pages.ProfilePage;
import com.internlink.ui.pages.BrowseInternshipsPage;

import java.util.List;

/** The set of pages each role sees. Adding a role or a screen only touches this class. */
public final class Workspace {

    private Workspace() {
    }

    public static List<AbstractPage> pagesFor(UserAccount u) {
        return switch (u.getRole()) {
            case STUDENT -> List.of(
                    DashboardPage.forStudent(u),
                    new BrowseInternshipsPage(u),
                    new MyApplicationsPage(u),
                    new ProfilePage(u));
            case UNIVERSITY_ADMIN -> List.of(
                    DashboardPage.forUniversity(u),
                    InboxPages.applicationReviews(u),
                    InboxPages.decisionNotices(u),
                    new ManagedUsersPage(u),
                    new ActivityPage(u),
                    new ProfilePage(u));
            case COMPANY_ADMIN -> List.of(
                    DashboardPage.forCompany(u),
                    new PostingsPage(u),
                    InboxPages.referrals(u),
                    InboxPages.feedback(u),
                    new ManagedUsersPage(u),
                    new ActivityPage(u),
                    new ProfilePage(u));
            case INTERVIEWER -> List.of(
                    DashboardPage.forInterviewer(u),
                    new InterviewsPage(u),
                    new ProfilePage(u));
        };
    }
}
