# Demo Script (10-15 minutes)

All demo accounts use the password `password123`. Start from a fresh database (`docker compose down -v`, then
`docker compose up -d`) so the data matches this script.

## 0. Opening (1 min)
- Problem: internship placement runs on email chains between students, career offices and HR. Nothing is
  tracked, endorsements get lost and the university never hears the outcome.
- Solution: InternLink, a shared platform where every hand-off is a **work request** with an owner and a status.
- Show the **use case** and **class** diagrams from `docs/diagrams.md`.

## 1. Student applies: WR1 APPLICATION (2 min) — `student1`
1. Dashboard: point out the stat cards and the chart.
2. Browse Internships: search "backend", select **Backend Developer Intern** and read the details.
3. **Apply now**, type a cover note, submit. *(CREATE on `applications` and `work_requests`)*
4. My Applications: the status reads "Awaiting career office". Open the **Timeline**.

## 2. Career office endorses: WR2 REFERRAL, cross-enterprise (2 min) — `uadmin`
1. Header badge: "items need action".
2. Application Reviews: select Maya Chen, read GPA and cover note, then **Endorse & refer**.
3. Decline Daniel Brooks (seeded application) with a reason, to show the rejection path.
4. Students page: **Add**, **Edit** (change GPA) and **Delete** a student. *(full CRUD)*

## 3. HR schedules an interview: WR3 INTERVIEW_ASSIGNMENT (2 min) — `hradmin`
1. Postings: **New posting**, edit it, then delete it. *(full CRUD)*
2. Referrals: the referral from Lakeview University is here. **Schedule interview** with Ethan Clarke.
3. Interviewers page: show interviewer CRUD.

## 4. Interviewer gives feedback: WR4 INTERVIEW_FEEDBACK (1 min) — `interviewer1`
1. My Interviews: select the candidate and **Submit feedback** (score 5, recommend).

## 5. HR decides: WR5 DECISION_NOTICE, cross-enterprise (1 min) — `hradmin`
1. Interview Feedback: score and recommendation are visible. **Extend offer**.
2. Activity Log: filter by type and point out the From/To enterprises.

## 6. Loop closes (1 min) — `uadmin`, then `student1`
1. Decision Notices: **Acknowledge** the offer.
2. As student1, My Applications: **Accept offer**. Show the timeline with all 5 work requests.

## 7. Database (2 min) — MySQL Workbench
Run `docs/workbench-crud-queries.sql`: the `work_requests` rows, the application status and the reduced
`openings` on the posting.

## 8. Design and wrap-up (1 min)
- Layers: model, DAO (JDBC with `CrudDao<T>`), service (transactions, permissions), Swing UI.
- OOP: abstract `BaseEntity`, interfaces `CrudDao<T>`, `Page` and `Labeled`, inheritance `InboxPage` -> `InterviewsPage`, polymorphic role workspaces.
- Why both enterprises are essential: the university verifies and endorses students. The company owns the
  jobs and the interviews. Neither can complete a placement alone.
