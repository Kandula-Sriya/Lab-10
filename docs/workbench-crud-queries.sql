-- =====================================================================
-- MySQL Workbench queries for the CRUD screenshots
-- Connection: Hostname 127.0.0.1, Port 3307, Username internlink_app, Password internlink_pass
-- Run each query BEFORE and AFTER the matching action in the app and screenshot both results.
-- =====================================================================
USE internlink;

-- CREATE  (HR Admin -> Postings -> New posting)
SELECT id, title, location, work_mode, openings, deadline, status, created_at
FROM postings ORDER BY id DESC;

-- CREATE  (Student -> Browse Internships -> Apply now): a new application plus an APPLICATION work request
SELECT a.id, s.full_name AS student, p.title AS internship, a.status, a.created_at
FROM applications a JOIN users s ON s.id = a.student_id JOIN postings p ON p.id = a.posting_id
ORDER BY a.id DESC;

-- READ  (any inbox): the work requests moving between roles and enterprises
SELECT w.id, w.type, w.status, se.name AS from_enterprise, re.name AS to_enterprise,
       w.receiver_role, w.scheduled_at, w.score, w.created_at, w.resolved_at
FROM work_requests w
JOIN enterprises se ON se.id = w.sender_enterprise_id
JOIN enterprises re ON re.id = w.receiver_enterprise_id
ORDER BY w.id DESC;

-- UPDATE  (Career Office -> Students -> Edit, or My Profile -> Save)
SELECT id, username, full_name, email, program, gpa, active FROM users WHERE role = 'STUDENT' ORDER BY id;

-- UPDATE  (Student -> My Applications -> Accept offer): status changes and openings drop by one
SELECT a.id, a.status, p.title, p.openings, p.status AS posting_status
FROM applications a JOIN postings p ON p.id = a.posting_id ORDER BY a.updated_at DESC;

-- DELETE  (HR Admin -> Interviewers -> Delete, or Career Office -> Students -> Delete)
SELECT id, username, full_name, role, job_title, active FROM users WHERE role IN ('INTERVIEWER', 'STUDENT') ORDER BY id;

-- DELETE  (Student -> My Applications -> Withdraw): application and its work request disappear
SELECT COUNT(*) AS applications FROM applications;
SELECT COUNT(*) AS work_requests FROM work_requests;

-- Summary used on the dashboards
SELECT status, COUNT(*) FROM applications GROUP BY status;
