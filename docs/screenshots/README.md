# Screenshots

The course requires screenshots stored in the repository. Save them here with these names.

## `app/`: every screen of the running application

| File | What to capture |
|---|---|
| `01-login.png` | Sign-in window showing "Database connected" |
| `02-student-dashboard.png` | Student dashboard (student1) |
| `03-student-browse.png` | Browse Internships with a posting selected |
| `04-student-apply-dialog.png` | Apply dialog with a cover note |
| `05-student-applications.png` | My Applications with status badges |
| `06-student-timeline.png` | Application timeline dialog |
| `07-career-dashboard.png` | Career Office dashboard (uadmin) |
| `08-career-reviews.png` | Application Reviews inbox |
| `09-career-endorse-dialog.png` | Endorse & refer dialog |
| `10-career-students.png` | Students page (CRUD) |
| `11-career-decisions.png` | Decision Notices inbox |
| `12-hr-dashboard.png` | HR dashboard (hradmin) |
| `13-hr-postings.png` | Postings page plus the New posting dialog |
| `14-hr-referrals.png` | Referrals inbox plus the Schedule interview dialog |
| `15-hr-feedback.png` | Interview Feedback inbox |
| `16-hr-interviewers.png` | Interviewers page (CRUD) |
| `17-interviewer-queue.png` | My Interviews (interviewer1) plus the feedback dialog |
| `18-activity-log.png` | Activity Log with cross-enterprise requests |
| `19-profile.png` | My Profile page |

## `db-crud/`: MySQL Workbench evidence

Connect MySQL Workbench to `127.0.0.1:3307` as `internlink_app` / `internlink_pass`, then run the queries in
`../workbench-crud-queries.sql`. Take a screenshot before and after each action:

| File | Operation |
|---|---|
| `01-create-posting-before.png` / `02-create-posting-after.png` | CREATE a posting |
| `03-create-application.png` | CREATE an application and its work request |
| `04-read-work-requests.png` | READ the work_requests table during the workflow |
| `05-update-student-before.png` / `06-update-student-after.png` | UPDATE a student (GPA or name) |
| `07-update-offer-accepted.png` | UPDATE: offer accepted, openings reduced |
| `08-delete-before.png` / `09-delete-after.png` | DELETE an interviewer or student |
