-- =====================================================================
-- InternLink database schema + demo seed data
-- Runs automatically the first time the Docker MySQL container starts.
-- All demo accounts use the password: password123
-- =====================================================================

-- ---------- Enterprises (universities and companies) ----------
CREATE TABLE IF NOT EXISTS enterprises (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(120) NOT NULL UNIQUE,
    type        VARCHAR(20)  NOT NULL,
    city        VARCHAR(80),
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_enterprise_type CHECK (type IN ('UNIVERSITY', 'COMPANY'))
);

-- ---------- Users (all four roles) ----------
CREATE TABLE IF NOT EXISTS users (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    username       VARCHAR(50)  NOT NULL UNIQUE,
    password_hash  VARCHAR(120) NOT NULL,
    full_name      VARCHAR(120) NOT NULL,
    email          VARCHAR(120) NOT NULL UNIQUE,
    role           VARCHAR(30)  NOT NULL,
    enterprise_id  BIGINT       NOT NULL,
    program        VARCHAR(120),
    gpa            DECIMAL(3,2),
    job_title      VARCHAR(120),
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_enterprise FOREIGN KEY (enterprise_id) REFERENCES enterprises(id),
    CONSTRAINT chk_users_role CHECK (role IN ('UNIVERSITY_ADMIN', 'STUDENT', 'COMPANY_ADMIN', 'INTERVIEWER'))
);
CREATE INDEX idx_users_enterprise_role ON users (enterprise_id, role);

-- ---------- Internship postings (owned by companies) ----------
CREATE TABLE IF NOT EXISTS postings (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    company_id   BIGINT        NOT NULL,
    title        VARCHAR(150)  NOT NULL,
    description  VARCHAR(4000) NOT NULL,
    location     VARCHAR(120)  NOT NULL,
    work_mode    VARCHAR(20)   NOT NULL,
    stipend      VARCHAR(60),
    openings     INT           NOT NULL,
    deadline     DATE,
    status       VARCHAR(20)   NOT NULL,
    created_at   DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_postings_company FOREIGN KEY (company_id) REFERENCES enterprises(id),
    CONSTRAINT chk_postings_mode CHECK (work_mode IN ('ON_SITE', 'HYBRID', 'REMOTE')),
    CONSTRAINT chk_postings_status CHECK (status IN ('OPEN', 'CLOSED'))
);
CREATE INDEX idx_postings_company ON postings (company_id);
CREATE INDEX idx_postings_status ON postings (status);

-- ---------- Applications (student -> posting) ----------
CREATE TABLE IF NOT EXISTS applications (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    student_id  BIGINT        NOT NULL,
    posting_id  BIGINT        NOT NULL,
    cover_note  VARCHAR(2000) NOT NULL,
    status      VARCHAR(30)   NOT NULL,
    created_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_application UNIQUE (student_id, posting_id),
    CONSTRAINT fk_app_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_app_posting FOREIGN KEY (posting_id) REFERENCES postings(id) ON DELETE CASCADE
);
CREATE INDEX idx_applications_status ON applications (status);

-- ---------- Work requests (the messages that move work between roles/enterprises) ----------
CREATE TABLE IF NOT EXISTS work_requests (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,
    type                    VARCHAR(30)  NOT NULL,
    status                  VARCHAR(20)  NOT NULL,
    application_id          BIGINT       NOT NULL,
    sender_user_id          BIGINT,
    sender_enterprise_id    BIGINT       NOT NULL,
    receiver_enterprise_id  BIGINT       NOT NULL,
    receiver_role           VARCHAR(30)  NOT NULL,
    assigned_user_id        BIGINT,
    message                 VARCHAR(2000),
    response                VARCHAR(2000),
    scheduled_at            DATETIME,
    score                   INT,
    created_at              DATETIME DEFAULT CURRENT_TIMESTAMP,
    resolved_at             DATETIME,
    CONSTRAINT fk_wr_application FOREIGN KEY (application_id) REFERENCES applications(id) ON DELETE CASCADE,
    CONSTRAINT fk_wr_sender FOREIGN KEY (sender_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_wr_sender_ent FOREIGN KEY (sender_enterprise_id) REFERENCES enterprises(id),
    CONSTRAINT fk_wr_receiver_ent FOREIGN KEY (receiver_enterprise_id) REFERENCES enterprises(id),
    CONSTRAINT fk_wr_assigned FOREIGN KEY (assigned_user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT chk_wr_type CHECK (type IN ('APPLICATION', 'REFERRAL', 'INTERVIEW_ASSIGNMENT', 'INTERVIEW_FEEDBACK', 'DECISION_NOTICE')),
    CONSTRAINT chk_wr_status CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED', 'COMPLETED', 'CANCELLED'))
);
CREATE INDEX idx_wr_inbox ON work_requests (receiver_enterprise_id, receiver_role, type, status);
CREATE INDEX idx_wr_assigned ON work_requests (assigned_user_id, status);
CREATE INDEX idx_wr_application ON work_requests (application_id);

-- =====================================================================
-- Demo data
-- =====================================================================
INSERT INTO enterprises (name, type, city) VALUES
    ('Lakeview University',     'UNIVERSITY', 'Toronto'),
    ('Harbor State College',    'UNIVERSITY', 'Vancouver'),
    ('Brightpath Technologies', 'COMPANY',    'Toronto'),
    ('Cedar Analytics',         'COMPANY',    'Montreal'),
    ('Summit Cloud Systems',    'COMPANY',    'Ottawa');

-- Career office admins
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'uadmin', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Jordan Lee', 'careers@lakeview.example.edu', 'UNIVERSITY_ADMIN', id, 'Career Office Manager'
FROM enterprises WHERE name = 'Lakeview University';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'uadmin2', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Riley Ford', 'careers@harbor.example.edu', 'UNIVERSITY_ADMIN', id, 'Co-op Coordinator'
FROM enterprises WHERE name = 'Harbor State College';

-- Students
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, program, gpa)
SELECT 'student1', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Maya Chen', 'maya.chen@lakeview.example.edu', 'STUDENT', id, 'MS Software Engineering', 3.80
FROM enterprises WHERE name = 'Lakeview University';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, program, gpa)
SELECT 'student2', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Daniel Brooks', 'daniel.brooks@lakeview.example.edu', 'STUDENT', id, 'MS Data Analytics', 3.45
FROM enterprises WHERE name = 'Lakeview University';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, program, gpa)
SELECT 'student3', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Aisha Rahman', 'aisha.rahman@lakeview.example.edu', 'STUDENT', id, 'BSc Computer Science', 3.92
FROM enterprises WHERE name = 'Lakeview University';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, program, gpa)
SELECT 'student4', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Leo Martins', 'leo.martins@harbor.example.edu', 'STUDENT', id, 'Diploma Cloud Computing', 3.20
FROM enterprises WHERE name = 'Harbor State College';

-- Company HR admins
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'hradmin', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Olivia Grant', 'hr@brightpath.example.com', 'COMPANY_ADMIN', id, 'Talent Acquisition Lead'
FROM enterprises WHERE name = 'Brightpath Technologies';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'hradmin2', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Marcus Hale', 'hr@cedar.example.com', 'COMPANY_ADMIN', id, 'HR Manager'
FROM enterprises WHERE name = 'Cedar Analytics';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'hradmin3', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Nina Patel', 'hr@summit.example.com', 'COMPANY_ADMIN', id, 'People Partner'
FROM enterprises WHERE name = 'Summit Cloud Systems';

-- Interviewers
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'interviewer1', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Ethan Clarke', 'ethan.clarke@brightpath.example.com', 'INTERVIEWER', id, 'Senior Software Engineer'
FROM enterprises WHERE name = 'Brightpath Technologies';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'interviewer2', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Sofia Rossi', 'sofia.rossi@brightpath.example.com', 'INTERVIEWER', id, 'Engineering Manager'
FROM enterprises WHERE name = 'Brightpath Technologies';
INSERT INTO users (username, password_hash, full_name, email, role, enterprise_id, job_title)
SELECT 'interviewer3', 'a1b2c3d4e5f60718$b90f4bebd6a802058aa94ae1342fa683358e42caa59b78f1c1fbbe854ff18c07',
       'Noah Kim', 'noah.kim@cedar.example.com', 'INTERVIEWER', id, 'Lead Data Scientist'
FROM enterprises WHERE name = 'Cedar Analytics';

-- Internship postings
INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, deadline, status)
SELECT id, 'Backend Developer Intern',
       'Build REST services in Java and Spring, write SQL against MySQL and join code reviews with the platform team. Skills: Java, SQL, Git.',
       'Toronto, ON', 'HYBRID', 'CAD 28/hour', 3, '2027-06-30', 'OPEN'
FROM enterprises WHERE name = 'Brightpath Technologies';
INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, deadline, status)
SELECT id, 'QA Automation Intern',
       'Automate regression tests for desktop and web products, maintain CI pipelines and report defects. Skills: Java or Python, testing basics.',
       'Toronto, ON', 'ON_SITE', 'CAD 25/hour', 2, '2027-05-31', 'OPEN'
FROM enterprises WHERE name = 'Brightpath Technologies';
INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, deadline, status)
SELECT id, 'Data Analyst Intern',
       'Clean and model business data, build Power BI dashboards and present insights to stakeholders. Skills: SQL, Excel, Power BI.',
       'Montreal, QC', 'REMOTE', 'CAD 26/hour', 2, '2027-04-30', 'OPEN'
FROM enterprises WHERE name = 'Cedar Analytics';
INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, deadline, status)
SELECT id, 'Machine Learning Intern',
       'Prototype forecasting models, evaluate experiments and document results for the analytics team. Skills: Python, statistics.',
       'Montreal, QC', 'HYBRID', 'CAD 30/hour', 1, '2027-03-31', 'OPEN'
FROM enterprises WHERE name = 'Cedar Analytics';
INSERT INTO postings (company_id, title, description, location, work_mode, stipend, openings, deadline, status)
SELECT id, 'Cloud Operations Intern',
       'Support cloud infrastructure, write automation scripts and monitor production services with the SRE team. Skills: Linux, scripting.',
       'Ottawa, ON', 'ON_SITE', 'CAD 27/hour', 2, '2027-05-15', 'OPEN'
FROM enterprises WHERE name = 'Summit Cloud Systems';

-- One application already waiting for the Lakeview career office
INSERT INTO applications (student_id, posting_id, cover_note, status)
SELECT s.id, p.id,
       'I have built two Java and MySQL projects and enjoy backend work. I would like to grow my skills on a production platform team.',
       'SUBMITTED'
FROM users s, postings p
WHERE s.username = 'student2' AND p.title = 'Backend Developer Intern';

INSERT INTO work_requests (type, status, application_id, sender_user_id, sender_enterprise_id,
                           receiver_enterprise_id, receiver_role, message)
SELECT 'APPLICATION', 'PENDING', a.id, s.id, s.enterprise_id, s.enterprise_id, 'UNIVERSITY_ADMIN',
       'Application for Backend Developer Intern at Brightpath Technologies'
FROM applications a JOIN users s ON s.id = a.student_id
WHERE s.username = 'student2';
