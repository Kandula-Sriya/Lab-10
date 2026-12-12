# InternLink: University and Company Internship Placement Platform

A Java Swing desktop application, backed by MySQL in Docker, that connects **universities** and **companies** so
students can be endorsed, interviewed and placed in internships. Every hand-off between people and organisations
is a tracked **work request**.

> Maven project · Java 17+ · Swing (FlatLaf) · MySQL 8 (Docker) · JDBC + HikariCP · JUnit 5

---

## 1. Problem statement

Internship placement usually runs on scattered emails:

- Students apply directly, and companies cannot tell whether the university actually endorses them.
- Career offices lose track of where each student stands.
- Interview feedback lives in private inboxes, and offers are made without a record.
- The university rarely learns the outcome, so it cannot report placement rates.

**InternLink** puts every step into one system. Each step is a work request with a sender, a receiver, a status
and a timestamp, so nothing is lost and every party sees the state it needs to see.

## 2. Enterprises and roles

| Enterprise | Admin role | Normal role | Why it is essential |
|---|---|---|---|
| **University** (Career Office) | Career Office Admin | Student | Verifies students and their GPA, endorses candidates and keeps placement records. Companies only receive vetted candidates. |
| **Company** | HR Admin | Interviewer | Owns the internship postings, runs interviews and makes the hiring decision. |

Neither enterprise can complete a placement alone. The university has the candidates and the trust; the
company has the jobs and the evaluation. The seed data includes **2 universities and 3 companies**, and the
schema supports any number of each.

## 3. Work requests

| # | Work request | From → To | Crosses enterprises? | Effect |
|---|---|---|---|---|
| 1 | `APPLICATION` | Student → Career Office Admin | No | Student applies to a posting |
| 2 | `REFERRAL` | Career Office Admin → Company HR | **Yes** | University endorses and forwards the candidate |
| 3 | `INTERVIEW_ASSIGNMENT` | HR → Interviewer | No | Interview scheduled with date and time |
| 4 | `INTERVIEW_FEEDBACK` | Interviewer → HR | No | Score (1-5), recommendation and comments |
| 5 | `DECISION_NOTICE` | HR → Career Office Admin | **Yes** | Offer or rejection reported to the university |

That makes 5 work request types, 2 of them between enterprises (the rubric asks for at least 4 in total and at
least 2 between enterprises). Each step closes the current request and opens the next one **inside a single
database transaction**. A request can only be processed while it is `PENDING`, so two admins cannot act on the
same request twice.

## 4. Features by role

| Role | Screens | CRUD |
|---|---|---|
| Student | Dashboard, Browse Internships, My Applications (timeline, withdraw, accept/decline offer), Profile | Create application · Read postings · Update profile/offer · Delete (withdraw) |
| Career Office Admin | Dashboard + chart, Application Reviews, Decision Notices, Students, Activity Log, Profile | Full CRUD on students |
| HR Admin | Dashboard + chart, Postings, Referrals, Interview Feedback, Interviewers, Activity Log, Profile | Full CRUD on postings and interviewers |
| Interviewer | Dashboard, My Interviews (submit feedback), Profile | Create feedback · Update assignment |

The UI includes a modern flat theme, colour-coded status badges, search and filters on every table, a
details panel, an application timeline, success toasts, a "needs action" badge in the header and inline
validation in every form. Database errors appear as friendly messages instead of crashing the app.

## 5. Quick start (Windows)

Prerequisites: **Java 17+** and **Docker Desktop** (running). From this folder:

```bat
docker compose up -d
mvnw.cmd clean package
java -jar target\internlink.jar
```

The first `docker compose up -d` downloads the MySQL 8 image (about 150 MB) and loads the schema and demo data.

### Manual start (any OS)

```bash
docker compose up -d                 # MySQL on localhost:3307, schema and demo data load automatically
./mvnw clean package                 # Windows: mvnw.cmd clean package   (runs tests, builds target/internlink.jar)
java -jar target/internlink.jar
```

### Demo accounts (password `password123`)

| Username | Role | Organisation |
|---|---|---|
| `student1` … `student3` | Student | Lakeview University |
| `student4` | Student | Harbor State College |
| `uadmin` / `uadmin2` | Career Office Admin | Lakeview University / Harbor State College |
| `hradmin` / `hradmin2` / `hradmin3` | HR Admin | Brightpath Technologies / Cedar Analytics / Summit Cloud Systems |
| `interviewer1`, `interviewer2` / `interviewer3` | Interviewer | Brightpath Technologies / Cedar Analytics |

## 6. Database

| Setting | Value |
|---|---|
| Host / port | `127.0.0.1` / `3307` (3307 avoids clashing with a local MySQL) |
| Database | `internlink` |
| App user | `internlink_app` / `internlink_pass` |
| Root | `root` / `rootpass` |

Tables: `enterprises`, `users`, `postings`, `applications`, `work_requests`, with foreign keys, CHECK constraints,
unique keys and indexes for the inbox queries. Schema and seed data: [`db/init.sql`](db/init.sql).

**Use a different MySQL server:** create `config/db.properties` (copy `src/main/resources/db.properties`) in the
folder you run the jar from, or set the `INTERNLINK_DB_URL`, `INTERNLINK_DB_USER` and `INTERNLINK_DB_PASSWORD`
environment variables.

**MySQL Workbench:** add a connection to `127.0.0.1:3307` with user `internlink_app`. Queries for the CRUD
screenshots are in [`docs/workbench-crud-queries.sql`](docs/workbench-crud-queries.sql).

## 7. Architecture

```
com.internlink
├── App.java                 entry point
├── config/                  AppConfig (settings), Database (HikariCP pool, transactions, friendly errors)
├── model/                   BaseEntity (abstract), Enterprise, UserAccount, Posting, Application, WorkRequest,
│                            enums Role, WorkRequestType, WorkRequestStatus, ApplicationStatus, ... (Labeled interface)
├── dao/                     CrudDao<T> (interface), JdbcSupport (abstract), UserDao, PostingDao, ApplicationDao,
│                            WorkRequestDao, EnterpriseDao   - plain JDBC with PreparedStatements
├── service/                 AuthService, UserService, PostingService, WorkflowService, ReportService,
│                            Validator, PasswordHasher (salted SHA-256), Services (wiring)
└── ui/                      Theme, LoginFrame, MainFrame, Workspace (pages per role), Page / AbstractPage
    ├── components/          DataTable, BeanTableModel, CellRenderer (badges), StatCard, BarChart, FormDialog, ...
    └── pages/               DashboardPage, InboxPage (+ InboxPages factory), InterviewsPage, PostingsPage,
                             ManagedUsersPage, BrowseInternshipsPage, MyApplicationsPage, ActivityPage, ProfilePage
```

**OOP concepts used**
- *Abstraction*: `BaseEntity`, `JdbcSupport` and `AbstractPage` are abstract; `CrudDao<T>`, `Page` and `Labeled` are interfaces.
- *Inheritance*: all entities extend `BaseEntity`; DAOs extend `JdbcSupport`; `InterviewsPage` extends `InboxPage`.
- *Polymorphism*: one `InboxPage` class serves 5 different queues through configured actions; enums implement `Labeled`; `Workspace` builds a different set of pages per role.
- *Encapsulation*: private fields with getters and setters; permission checks live inside the services, not the UI.
- *Generics*: `CrudDao<T>`, `DataTable<T>`, `BeanTableModel<T>`, `Column<T>`.

**Built to grow**
- A connection pool (HikariCP) lets many users work at once; every multi-step change is one transaction.
- Optimistic concurrency: a work request is only resolved `WHERE status = 'PENDING'`.
- Indexed inbox queries; any number of universities and companies.
- Settings come from a file or the environment, so the same jar can point at any MySQL server.
- Layered design: changing the UI never touches SQL, and a new role or page only changes `Workspace`.

## 8. Tests

```bash
./mvnw test
```

`WorkflowTest` loads the **same `db/init.sql`** into an in-memory database in MySQL mode and checks:
- the full five-step placement workflow across both enterprises;
- rejection paths and the notices they send;
- withdraw rules and duplicate-application protection;
- posting CRUD;
- user CRUD;
- permission checks across enterprises and roles;
- password change and profile updates;
- the dashboard numbers;
- that date-times are stored in UTC and shown in local time (demo rows and app rows agree).

## 9. Documentation

- [`docs/diagrams.md`](docs/diagrams.md): use case, class, sequence, state and ER diagrams (Mermaid source).
- [`docs/diagrams/`](docs/diagrams): the same diagrams as images, as used in the presentation.
- [`docs/DEMO_SCRIPT.md`](docs/DEMO_SCRIPT.md): a 10-15 minute presentation and demo walkthrough.
- [`docs/screenshots/`](docs/screenshots): the screenshots the course requires (list of what to capture inside).

## 10. Troubleshooting

| Problem | Fix |
|---|---|
| Login screen shows "Cannot reach the database" | Start Docker Desktop, run `docker compose up -d` in this folder, then click Sign in again |
| Port 3307 already in use | Change `"3307:3306"` in `docker-compose.yml` and the port in `config/db.properties` |
| Want fresh demo data | `docker compose down -v`, then `docker compose up -d` (deletes all data and reloads `init.sql`) |
| `java` not found or version below 17 | Install Java 17 or later, for example Temurin JDK 21 from https://adoptium.net |
