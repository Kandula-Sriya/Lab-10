package com.internlink.service;

import com.internlink.config.Database;
import com.internlink.dao.ApplicationDao;
import com.internlink.dao.PostingDao;
import com.internlink.dao.UserDao;
import com.internlink.dao.WorkRequestDao;
import com.internlink.model.ApplicationStatus;
import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkRequestStatus;
import com.internlink.model.WorkRequestType;

import java.util.Map;

/** Dashboard numbers for each role. */
public class ReportService {

    /** Headline figures plus applications grouped by status. */
    public record Summary(long first, long second, long third, long fourth, Map<ApplicationStatus, Long> byStatus) {
    }

    private final ApplicationDao applicationDao;
    private final PostingDao postingDao;
    private final UserDao userDao;
    private final WorkRequestDao workRequestDao;

    public ReportService(ApplicationDao applicationDao, PostingDao postingDao, UserDao userDao,
                         WorkRequestDao workRequestDao) {
        this.applicationDao = applicationDao;
        this.postingDao = postingDao;
        this.userDao = userDao;
        this.workRequestDao = workRequestDao;
    }

    /** total applications, in progress, offers, open internships. */
    public Summary student(UserAccount s) {
        Validator.requireRole(s, Role.STUDENT);
        return Database.query(c -> {
            Map<ApplicationStatus, Long> by = applicationDao.countByStatusForStudent(c, s.getId());
            long total = by.values().stream().mapToLong(Long::longValue).sum();
            long active = applicationDao.countActiveForStudent(c, s.getId());
            long offers = by.get(ApplicationStatus.OFFERED) + by.get(ApplicationStatus.OFFER_ACCEPTED);
            return new Summary(total, active, offers, postingDao.countOpen(c), by);
        });
    }

    /** students, pending applications, pending decision notices, placed students. */
    public Summary university(UserAccount a) {
        Validator.requireRole(a, Role.UNIVERSITY_ADMIN);
        return Database.query(c -> {
            Map<ApplicationStatus, Long> by = applicationDao.countByStatusForUniversity(c, a.getEnterpriseId());
            return new Summary(
                    userDao.countByEnterpriseAndRole(c, a.getEnterpriseId(), Role.STUDENT),
                    workRequestDao.countPending(c, a.getEnterpriseId(), Role.UNIVERSITY_ADMIN, WorkRequestType.APPLICATION),
                    workRequestDao.countPending(c, a.getEnterpriseId(), Role.UNIVERSITY_ADMIN, WorkRequestType.DECISION_NOTICE),
                    by.get(ApplicationStatus.OFFER_ACCEPTED),
                    by);
        });
    }

    /** open postings, pending referrals, pending feedback, offers made. */
    public Summary company(UserAccount hr) {
        Validator.requireRole(hr, Role.COMPANY_ADMIN);
        return Database.query(c -> {
            Map<ApplicationStatus, Long> by = applicationDao.countByStatusForCompany(c, hr.getEnterpriseId());
            return new Summary(
                    postingDao.countOpenByCompany(c, hr.getEnterpriseId()),
                    workRequestDao.countPending(c, hr.getEnterpriseId(), Role.COMPANY_ADMIN, WorkRequestType.REFERRAL),
                    workRequestDao.countPending(c, hr.getEnterpriseId(), Role.COMPANY_ADMIN, WorkRequestType.INTERVIEW_FEEDBACK),
                    by.get(ApplicationStatus.OFFERED) + by.get(ApplicationStatus.OFFER_ACCEPTED)
                            + by.get(ApplicationStatus.OFFER_DECLINED),
                    by);
        });
    }

    /** upcoming interviews, completed interviews. */
    public Summary interviewer(UserAccount i) {
        Validator.requireRole(i, Role.INTERVIEWER);
        return Database.query(c -> new Summary(
                workRequestDao.countAssigned(c, i.getId(), WorkRequestStatus.PENDING),
                workRequestDao.countAssigned(c, i.getId(), WorkRequestStatus.COMPLETED),
                0, 0, Map.of()));
    }

    /** Number shown in the header bell for the signed-in user. */
    public long pendingFor(UserAccount u) {
        return Database.query(c -> switch (u.getRole()) {
            case UNIVERSITY_ADMIN, COMPANY_ADMIN -> workRequestDao.countPending(c, u.getEnterpriseId(), u.getRole());
            case INTERVIEWER -> workRequestDao.countAssigned(c, u.getId(), WorkRequestStatus.PENDING);
            case STUDENT -> applicationDao.countByStatusForStudent(c, u.getId()).get(ApplicationStatus.OFFERED);
        });
    }
}
