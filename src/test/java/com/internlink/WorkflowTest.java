package com.internlink;

import com.internlink.config.Database;
import com.internlink.model.Application;
import com.internlink.model.ApplicationStatus;
import com.internlink.model.Posting;
import com.internlink.model.PostingStatus;
import com.internlink.model.Role;
import com.internlink.model.UserAccount;
import com.internlink.model.WorkMode;
import com.internlink.model.WorkRequest;
import com.internlink.model.WorkRequestStatus;
import com.internlink.model.WorkRequestType;
import com.internlink.service.ReportService;
import com.internlink.service.Services;
import com.internlink.service.ValidationException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Runs db/init.sql (the same file Docker uses) on an in-memory database in MySQL mode,
 * then walks the whole placement workflow through every role, plus the CRUD and permission rules.
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class WorkflowTest {

    private static final String PASSWORD = "password123";

    @BeforeAll
    static void setUpDatabase() throws Exception {
        System.setProperty("internlink.db.url",
                "jdbc:h2:mem:internlink;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1");
        System.setProperty("internlink.db.user", "sa");
        System.setProperty("internlink.db.password", "");
        String sql = Files.readString(Path.of("db", "init.sql"));
        StringBuilder clean = new StringBuilder();
        for (String line : sql.split("\n")) {
            if (!line.trim().startsWith("--")) {
                clean.append(line).append('\n');
            }
        }
        try (Connection c = Database.getConnection(); Statement st = c.createStatement()) {
            // Like MySQL in Docker, load the demo data with the database clock in UTC.
            st.execute("SET TIME ZONE 'UTC'");
            for (String stmt : clean.toString().split(";\\s*\n")) {
                if (!stmt.isBlank()) {
                    st.execute(stmt);
                }
            }
        }
    }

    private static UserAccount login(String username) {
        return Services.AUTH.login(username, PASSWORD);
    }

    @Test
    @Order(1)
    void seedDataAndLoginWork() {
        UserAccount s = login("student1");
        assertEquals(Role.STUDENT, s.getRole());
        assertEquals("Lakeview University", s.getEnterpriseName());
        assertThrows(ValidationException.class, () -> Services.AUTH.login("student1", "wrong-password"));
        assertThrows(ValidationException.class, () -> Services.AUTH.login("nobody", PASSWORD));
        assertEquals(5, Services.POSTINGS.browseOpen("").size());
        assertEquals(1, Services.POSTINGS.browseOpen("power bi").size());
        // seeded pending application for student2
        assertEquals(1, Services.WORKFLOW.inbox(login("uadmin"), WorkRequestType.APPLICATION, WorkRequestStatus.PENDING).size());
    }

    @Test
    @Order(2)
    void fullPlacementWorkflowAcrossTwoEnterprises() {
        UserAccount student = login("student1");
        UserAccount careerOffice = login("uadmin");
        UserAccount hr = login("hradmin");
        UserAccount interviewer = login("interviewer1");

        Posting backend = Services.POSTINGS.browseOpen("Backend Developer").get(0);
        int openingsBefore = backend.getOpenings();

        // 1. Student applies -> APPLICATION request to own career office
        Application app = Services.WORKFLOW.apply(student, backend.getId(),
                "I enjoy backend development and have built Java and MySQL projects.");
        assertEquals(ApplicationStatus.SUBMITTED, app.getStatus());
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.apply(student, backend.getId(),
                "Applying a second time to the same posting must fail."));

        // 2. Career office endorses -> REFERRAL request crosses to the company
        WorkRequest appReq = Services.WORKFLOW.inbox(careerOffice, WorkRequestType.APPLICATION, WorkRequestStatus.PENDING)
                .stream().filter(w -> w.getApplicationId() == app.getId()).findFirst().orElseThrow();
        Services.WORKFLOW.reviewApplication(careerOffice, appReq.getId(), true, "Strong candidate");
        assertThrows(ValidationException.class,
                () -> Services.WORKFLOW.reviewApplication(careerOffice, appReq.getId(), true, "twice"));

        List<WorkRequest> referrals = Services.WORKFLOW.inbox(hr, WorkRequestType.REFERRAL, WorkRequestStatus.PENDING);
        WorkRequest referral = referrals.stream().filter(w -> w.getApplicationId() == app.getId()).findFirst().orElseThrow();
        assertEquals("Lakeview University", referral.getSenderEnterpriseName());
        assertEquals("Brightpath Technologies", referral.getReceiverEnterpriseName());

        // another company's HR cannot see or act on it
        UserAccount otherHr = login("hradmin2");
        assertTrue(Services.WORKFLOW.inbox(otherHr, WorkRequestType.REFERRAL, null).isEmpty());
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.processReferral(otherHr, referral.getId(), false,
                null, null, "not mine"));

        // 3. HR schedules interview -> INTERVIEW_ASSIGNMENT to interviewer
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.processReferral(hr, referral.getId(), true,
                interviewer.getId(), LocalDateTime.now().minusDays(1), null));
        Services.WORKFLOW.processReferral(hr, referral.getId(), true, interviewer.getId(),
                LocalDateTime.now().plusDays(3), "Technical round");
        List<WorkRequest> interviews = Services.WORKFLOW.myInterviews(interviewer, WorkRequestStatus.PENDING);
        assertEquals(1, interviews.size());
        assertTrue(Services.WORKFLOW.myInterviews(login("interviewer2"), null).isEmpty());

        // 4. Interviewer submits feedback -> INTERVIEW_FEEDBACK to HR
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.submitFeedback(interviewer,
                interviews.get(0).getId(), 9, true, "Out of range score"));
        Services.WORKFLOW.submitFeedback(interviewer, interviews.get(0).getId(), 5, true,
                "Excellent problem solving and clear communication.");

        // 5. HR extends offer -> DECISION_NOTICE crosses back to the university
        WorkRequest fb = Services.WORKFLOW.inbox(hr, WorkRequestType.INTERVIEW_FEEDBACK, WorkRequestStatus.PENDING).get(0);
        assertEquals(5, fb.getScore());
        Services.WORKFLOW.decide(hr, fb.getId(), true, "Start date in May");

        WorkRequest notice = Services.WORKFLOW.inbox(careerOffice, WorkRequestType.DECISION_NOTICE, WorkRequestStatus.PENDING).get(0);
        assertEquals(ApplicationStatus.OFFERED, notice.getApplicationStatus());
        Services.WORKFLOW.acknowledgeDecision(careerOffice, notice.getId(), null);

        // student accepts -> one opening is filled
        Services.WORKFLOW.respondToOffer(student, app.getId(), true);
        Application finalApp = Services.WORKFLOW.myApplications(student).stream()
                .filter(a -> a.getId() == app.getId()).findFirst().orElseThrow();
        assertEquals(ApplicationStatus.OFFER_ACCEPTED, finalApp.getStatus());
        Posting after = Services.POSTINGS.listForCompany(hr).stream()
                .filter(p -> p.getId() == backend.getId()).findFirst().orElseThrow();
        assertEquals(openingsBefore - 1, after.getOpenings());

        List<WorkRequest> timeline = Services.WORKFLOW.timeline(student, app.getId());
        assertEquals(5, timeline.size());
        assertTrue(timeline.stream().allMatch(w -> !w.isPending()));
        assertEquals(2, timeline.stream().filter(w -> w.getType().isCrossEnterprise()).count());

        ReportService.Summary uni = Services.REPORTS.university(careerOffice);
        assertEquals(1, uni.fourth()); // one student placed
        assertTrue(Services.WORKFLOW.enterpriseHistory(hr).size() >= 4);
    }

    @Test
    @Order(3)
    void rejectionPathsNotifyTheUniversity() {
        UserAccount student = login("student3");
        UserAccount careerOffice = login("uadmin");
        UserAccount hr = login("hradmin2");
        Posting data = Services.POSTINGS.browseOpen("Data Analyst").get(0);
        Application app = Services.WORKFLOW.apply(student, data.getId(), "I love SQL, Excel and building dashboards.");
        WorkRequest req = Services.WORKFLOW.inbox(careerOffice, WorkRequestType.APPLICATION, WorkRequestStatus.PENDING)
                .stream().filter(w -> w.getApplicationId() == app.getId()).findFirst().orElseThrow();
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.reviewApplication(careerOffice, req.getId(), false, " "));
        Services.WORKFLOW.reviewApplication(careerOffice, req.getId(), true, null);
        WorkRequest ref = Services.WORKFLOW.inbox(hr, WorkRequestType.REFERRAL, WorkRequestStatus.PENDING).get(0);
        Services.WORKFLOW.processReferral(hr, ref.getId(), false, null, null, "Position requires Power BI experience");
        assertTrue(Services.WORKFLOW.inbox(careerOffice, WorkRequestType.DECISION_NOTICE, WorkRequestStatus.PENDING)
                .stream().anyMatch(w -> w.getApplicationId() == app.getId()));
        assertEquals(ApplicationStatus.REJECTED_BY_COMPANY, Services.WORKFLOW.myApplications(student).get(0).getStatus());
    }

    @Test
    @Order(4)
    void withdrawOnlyBeforeReview() {
        UserAccount student = login("student4");
        Posting cloud = Services.POSTINGS.browseOpen("Cloud Operations").get(0);
        Application app = Services.WORKFLOW.apply(student, cloud.getId(), "Linux and scripting are my strengths.");
        Services.WORKFLOW.withdraw(student, app.getId());
        assertTrue(Services.WORKFLOW.myApplications(student).isEmpty());
        assertThrows(ValidationException.class, () -> Services.WORKFLOW.apply(student, cloud.getId(), "short"));
    }

    @Test
    @Order(5)
    void postingCrud() {
        UserAccount hr = login("hradmin3");
        Posting draft = new Posting();
        draft.setTitle("Security Analyst Intern");
        draft.setDescription("Monitor alerts, triage incidents and improve detection rules with the SOC team.");
        draft.setLocation("Ottawa, ON");
        draft.setWorkMode(WorkMode.REMOTE);
        draft.setOpenings(2);
        draft.setDeadline(LocalDate.now().plusMonths(1));
        Posting created = Services.POSTINGS.save(hr, draft);
        assertTrue(created.getId() > 0);

        created.setStatus(PostingStatus.CLOSED);
        created.setOpenings(0);
        Services.POSTINGS.save(hr, created);
        assertFalse(Services.POSTINGS.browseOpen("Security Analyst").stream().anyMatch(p -> p.getId() == created.getId()));

        assertThrows(ValidationException.class, () -> Services.POSTINGS.delete(login("hradmin"), created.getId()));
        Services.POSTINGS.delete(hr, created.getId());
        assertTrue(Services.POSTINGS.listForCompany(hr).stream().noneMatch(p -> p.getId() == created.getId()));

        Posting used = Services.POSTINGS.listForCompany(login("hradmin")).stream()
                .filter(p -> p.getApplicantCount() > 0).findFirst().orElseThrow();
        assertThrows(ValidationException.class, () -> Services.POSTINGS.delete(login("hradmin"), used.getId()));
    }

    @Test
    @Order(6)
    void userCrudAndPermissions() {
        UserAccount careerOffice = login("uadmin");
        UserAccount draft = new UserAccount();
        draft.setFullName("Test Student");
        draft.setUsername("teststudent");
        draft.setEmail("test.student@lakeview.example.edu");
        draft.setProgram("BSc Software Engineering");
        draft.setGpa(new BigDecimal("3.5"));
        UserAccount created = Services.USERS.createManagedUser(careerOffice, draft, "secret123");
        assertEquals(Role.STUDENT, created.getRole());
        assertEquals(Role.STUDENT, Services.AUTH.login("teststudent", "secret123").getRole());

        assertThrows(RuntimeException.class, () -> Services.USERS.createManagedUser(careerOffice, draft, "secret123"));
        draft.setGpa(new BigDecimal("5.0"));
        assertThrows(ValidationException.class, () -> Services.USERS.createManagedUser(careerOffice, draft, "secret123"));

        created.setFullName("Renamed Student");
        created.setGpa(new BigDecimal("3.9"));
        Services.USERS.updateManagedUser(careerOffice, created, "");
        assertEquals("Renamed Student", Services.AUTH.login("teststudent", "secret123").getFullName());

        // another university cannot manage this student; HR cannot manage students
        assertThrows(ValidationException.class, () -> Services.USERS.deleteManagedUser(login("uadmin2"), created.getId()));
        assertThrows(ValidationException.class, () -> Services.USERS.deleteManagedUser(login("hradmin"), created.getId()));
        // students cannot call admin services
        assertThrows(ValidationException.class, () -> Services.USERS.listManagedUsers(login("student1")));

        Services.USERS.deleteManagedUser(careerOffice, created.getId());
        assertThrows(ValidationException.class, () -> Services.AUTH.login("teststudent", "secret123"));

        // a student with an application in progress cannot be deleted
        UserAccount student2 = login("student2");
        assertThrows(ValidationException.class, () -> Services.USERS.deleteManagedUser(careerOffice, student2.getId()));
    }

    @Test
    @Order(7)
    void passwordChangeAndProfile() {
        UserAccount s = login("student4");
        assertThrows(ValidationException.class, () -> Services.AUTH.changePassword(s, "wrong", "newpassword1", "newpassword1"));
        assertThrows(ValidationException.class, () -> Services.AUTH.changePassword(s, PASSWORD, "short", "short"));
        Services.AUTH.changePassword(s, PASSWORD, "newpassword1", "newpassword1");
        UserAccount again = Services.AUTH.login("student4", "newpassword1");
        Services.USERS.updateOwnProfile(again, "Leo M. Martins", "leo.m@harbor.example.edu", "Diploma Cloud Computing");
        assertEquals("Leo M. Martins", Services.AUTH.login("student4", "newpassword1").getFullName());
        assertThrows(ValidationException.class, () -> Services.USERS.updateOwnProfile(again, "Leo", "not-an-email", null));
    }

    @Test
    @Order(8)
    void dashboardsLoadForEveryRole() {
        for (String u : new String[]{"student1", "uadmin", "hradmin", "interviewer1"}) {
            UserAccount user = login(u);
            assertTrue(Services.REPORTS.pendingFor(user) >= 0);
        }
        assertEquals(1, Services.REPORTS.interviewer(login("interviewer1")).second());
        assertTrue(Services.REPORTS.company(login("hradmin")).first() >= 1);
        assertTrue(Services.REPORTS.student(login("student1")).first() >= 1);
    }

    @Test
    @Order(9)
    void timestampsShowInLocalTimeForSeedAndAppRows() {
        // Regression: demo rows (database clock, UTC) showed hours in the future next to rows the app wrote.
        java.util.TimeZone original = java.util.TimeZone.getDefault();
        java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("America/Toronto"));
        try {
            UserAccount careerOffice = login("uadmin");
            LocalDateTime now = LocalDateTime.now();
            for (UserAccount u : Services.USERS.listManagedUsers(careerOffice)) {
                assertFalse(u.getCreatedAt().isAfter(now.plusMinutes(1)),
                        "Seed row " + u.getUsername() + " is in the future: " + u.getCreatedAt());
                assertTrue(u.getCreatedAt().isAfter(now.minusHours(1)),
                        "Seed row " + u.getUsername() + " is hours in the past: " + u.getCreatedAt());
            }
            UserAccount draft = new UserAccount();
            draft.setFullName("Clock Student");
            draft.setUsername("clockstudent");
            draft.setEmail("clock.student@lakeview.example.edu");
            draft.setProgram("BSc Software Engineering");
            draft.setGpa(new BigDecimal("3.0"));
            UserAccount created = Services.USERS.createManagedUser(careerOffice, draft, "secret123");
            UserAccount reloaded = Services.USERS.listManagedUsers(careerOffice).stream()
                    .filter(u -> u.getId() == created.getId()).findFirst().orElseThrow();
            assertTrue(java.time.Duration.between(reloaded.getCreatedAt(), LocalDateTime.now()).abs().toMinutes() < 2,
                    "App-written time did not round-trip: " + reloaded.getCreatedAt());
            Services.USERS.deleteManagedUser(careerOffice, created.getId());
        } finally {
            java.util.TimeZone.setDefault(original);
        }
    }
}
