package com.internlink.service;

import com.internlink.dao.ApplicationDao;
import com.internlink.dao.PostingDao;
import com.internlink.dao.UserDao;
import com.internlink.dao.WorkRequestDao;

/** Wires DAOs into services once (simple dependency injection for the whole app). */
public final class Services {

    private static final UserDao USER_DAO = new UserDao();
    private static final PostingDao POSTING_DAO = new PostingDao();
    private static final ApplicationDao APPLICATION_DAO = new ApplicationDao();
    private static final WorkRequestDao WORK_REQUEST_DAO = new WorkRequestDao();

    public static final AuthService AUTH = new AuthService(USER_DAO);
    public static final UserService USERS = new UserService(USER_DAO, APPLICATION_DAO, WORK_REQUEST_DAO);
    public static final PostingService POSTINGS = new PostingService(POSTING_DAO);
    public static final WorkflowService WORKFLOW =
            new WorkflowService(APPLICATION_DAO, POSTING_DAO, USER_DAO, WORK_REQUEST_DAO);
    public static final ReportService REPORTS =
            new ReportService(APPLICATION_DAO, POSTING_DAO, USER_DAO, WORK_REQUEST_DAO);

    private Services() {
    }
}
