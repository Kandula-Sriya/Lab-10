# InternLink - Design Diagrams

These diagrams are written in Mermaid, so GitHub renders them in place. Rendered images are in
[`diagrams/`](diagrams): a landscape UML use case diagram, the class diagram split into a domain view and a
layers view, the work request flow, the application states and the ER diagram.

---

## 1. Use Case Diagram

```mermaid
flowchart LR
    student([Student])
    uadmin([Career Office Admin])
    hr([Company HR Admin])
    interviewer([Interviewer])

    subgraph University["Enterprise 1: University"]
        UC1(Browse open internships)
        UC2(Apply with cover note)
        UC3(Withdraw application)
        UC4(Accept or decline offer)
        UC5(Track application timeline)
        UC6(Review and endorse application)
        UC7(Decline application)
        UC8(Acknowledge decision notice)
        UC9(Manage student accounts - CRUD)
    end

    subgraph Company["Enterprise 2: Company"]
        UC10(Manage internship postings - CRUD)
        UC11(Schedule interview from referral)
        UC12(Decline referral)
        UC13(Extend offer or reject after feedback)
        UC14(Manage interviewer accounts - CRUD)
        UC15(Submit interview feedback and score)
    end

    UC16(Sign in / update profile / change password)
    UC17(View dashboard and activity log)

    student --> UC1 & UC2 & UC3 & UC4 & UC5 & UC16 & UC17
    uadmin --> UC6 & UC7 & UC8 & UC9 & UC5 & UC16 & UC17
    hr --> UC10 & UC11 & UC12 & UC13 & UC14 & UC16 & UC17
    interviewer --> UC15 & UC16 & UC17
```

## 2. Work Request Flow (between roles and enterprises)

```mermaid
sequenceDiagram
    actor S as Student
    participant U as Career Office (University)
    participant H as HR Admin (Company)
    actor I as Interviewer
    S->>U: WR1 APPLICATION (internal)
    U->>H: WR2 REFERRAL (cross-enterprise)
    H->>I: WR3 INTERVIEW_ASSIGNMENT (internal)
    I->>H: WR4 INTERVIEW_FEEDBACK (internal)
    H->>U: WR5 DECISION_NOTICE (cross-enterprise)
    U-->>S: Status visible on timeline
    S->>S: Accept / decline offer (fills an opening)
```

## 3. Application State Machine

```mermaid
stateDiagram-v2
    [*] --> SUBMITTED : student applies
    SUBMITTED --> [*] : student withdraws
    SUBMITTED --> REFERRED : career office endorses
    SUBMITTED --> REJECTED_BY_UNIVERSITY : career office declines
    REFERRED --> INTERVIEW_SCHEDULED : HR schedules
    REFERRED --> REJECTED_BY_COMPANY : HR declines
    INTERVIEW_SCHEDULED --> INTERVIEWED : interviewer submits feedback
    INTERVIEWED --> OFFERED : HR extends offer
    INTERVIEWED --> REJECTED_BY_COMPANY : HR rejects
    OFFERED --> OFFER_ACCEPTED : student accepts
    OFFERED --> OFFER_DECLINED : student declines
```

## 4. Class Diagram

```mermaid
classDiagram
    direction TB

    class BaseEntity {
        <<abstract>>
        #long id
        #LocalDateTime createdAt
        +isNew() boolean
    }
    class Labeled {
        <<interface>>
        +label() String
        +tone() Tone
    }
    class Enterprise {
        -String name
        -EnterpriseType type
        -String city
    }
    class UserAccount {
        -String username
        -String passwordHash
        -String fullName
        -String email
        -Role role
        -long enterpriseId
        -String program
        -BigDecimal gpa
        -String jobTitle
        -boolean active
        +initials() String
    }
    class Posting {
        -long companyId
        -String title
        -String description
        -WorkMode workMode
        -int openings
        -LocalDate deadline
        -PostingStatus status
        +isAcceptingApplications() boolean
    }
    class Application {
        -long studentId
        -long postingId
        -String coverNote
        -ApplicationStatus status
    }
    class WorkRequest {
        -WorkRequestType type
        -WorkRequestStatus status
        -long applicationId
        -long senderEnterpriseId
        -long receiverEnterpriseId
        -Role receiverRole
        -Long assignedUserId
        -LocalDateTime scheduledAt
        -Integer score
        +isPending() boolean
    }
    class Role {
        <<enumeration>>
        UNIVERSITY_ADMIN
        STUDENT
        COMPANY_ADMIN
        INTERVIEWER
        +isAdmin() boolean
        +managedRole() Role
    }
    class WorkRequestType {
        <<enumeration>>
        APPLICATION
        REFERRAL
        INTERVIEW_ASSIGNMENT
        INTERVIEW_FEEDBACK
        DECISION_NOTICE
        +isCrossEnterprise() boolean
    }
    class ApplicationStatus {
        <<enumeration>>
    }

    BaseEntity <|-- Enterprise
    BaseEntity <|-- UserAccount
    BaseEntity <|-- Posting
    BaseEntity <|-- Application
    BaseEntity <|-- WorkRequest
    Labeled <|.. Role
    Labeled <|.. WorkRequestType
    Labeled <|.. ApplicationStatus

    Enterprise "1" --> "*" UserAccount : employs / enrols
    Enterprise "1" --> "*" Posting : publishes
    UserAccount "1" --> "*" Application : submits
    Posting "1" --> "*" Application : receives
    Application "1" --> "*" WorkRequest : moves through
    UserAccount --> Role
    WorkRequest --> WorkRequestType

    class CrudDao~T~ {
        <<interface>>
        +insert(Connection, T) T
        +findById(Connection, long) Optional~T~
        +update(Connection, T) void
        +delete(Connection, long) boolean
    }
    class JdbcSupport {
        <<abstract>>
        #list() List
        #execute() int
        #insertAndGetId() long
    }
    JdbcSupport <|-- UserDao
    JdbcSupport <|-- PostingDao
    JdbcSupport <|-- ApplicationDao
    JdbcSupport <|-- WorkRequestDao
    CrudDao <|.. UserDao
    CrudDao <|.. PostingDao
    CrudDao <|.. ApplicationDao
    CrudDao <|.. WorkRequestDao

    class WorkflowService {
        +apply()
        +reviewApplication()
        +processReferral()
        +submitFeedback()
        +decide()
        +acknowledgeDecision()
        +respondToOffer()
    }
    WorkflowService --> ApplicationDao
    WorkflowService --> WorkRequestDao
    WorkflowService --> PostingDao

    class Page {
        <<interface>>
        +title() String
        +refresh() void
    }
    class AbstractPage {
        <<abstract>>
        #UserAccount user
        #dataChanged(String)
    }
    Page <|.. AbstractPage
    AbstractPage <|-- DashboardPage
    AbstractPage <|-- InboxPage
    InboxPage <|-- InterviewsPage
    AbstractPage <|-- PostingsPage
    AbstractPage <|-- ManagedUsersPage
    AbstractPage <|-- BrowseInternshipsPage
    AbstractPage <|-- MyApplicationsPage
    AbstractPage <|-- ActivityPage
    AbstractPage <|-- ProfilePage
```

## 5. Entity Relationship Diagram

```mermaid
erDiagram
    ENTERPRISES ||--o{ USERS : has
    ENTERPRISES ||--o{ POSTINGS : publishes
    USERS ||--o{ APPLICATIONS : submits
    POSTINGS ||--o{ APPLICATIONS : receives
    APPLICATIONS ||--o{ WORK_REQUESTS : generates
    USERS ||--o{ WORK_REQUESTS : sends
    USERS ||--o{ WORK_REQUESTS : "assigned to"

    ENTERPRISES { bigint id PK
        varchar name
        varchar type
        varchar city }
    USERS { bigint id PK
        varchar username
        varchar password_hash
        varchar role
        bigint enterprise_id FK
        decimal gpa }
    POSTINGS { bigint id PK
        bigint company_id FK
        varchar title
        int openings
        date deadline
        varchar status }
    APPLICATIONS { bigint id PK
        bigint student_id FK
        bigint posting_id FK
        varchar status }
    WORK_REQUESTS { bigint id PK
        varchar type
        varchar status
        bigint application_id FK
        bigint sender_enterprise_id FK
        bigint receiver_enterprise_id FK
        varchar receiver_role
        bigint assigned_user_id FK
        datetime scheduled_at
        int score }
```
