# Database Design — Smart Student Management System

Database: `smart_student_db` (MySQL 8, `InnoDB`, `utf8mb4_unicode_ci`)

## 1. Entity-Relationship Diagram

```mermaid
erDiagram
    app_users ||--o{ user_roles : has
    roles ||--o{ user_roles : assigned_to
    app_users ||--o| students : profile
    app_users ||--o| faculty : profile
    app_users ||--o{ refresh_tokens : owns
    app_users ||--o{ password_reset_tokens : requests
    app_users ||--o{ notifications : receives
    app_users ||--o{ audit_logs : performs

    departments ||--o{ students : contains
    departments ||--o{ faculty : employs
    departments ||--o{ courses : offers

    courses ||--o{ course_offerings : scheduled_as
    faculty ||--o{ course_offerings : teaches

    students ||--o{ enrollments : enrolls_in
    course_offerings ||--o{ enrollments : has

    course_offerings ||--o{ attendance_sessions : conducts
    faculty ||--o{ attendance_sessions : leads
    attendance_sessions ||--o{ attendance_records : records
    students ||--o{ attendance_records : marked_in

    course_offerings ||--o{ assessments : evaluates
    assessments ||--o{ marks : has
    students ||--o{ marks : earns
    faculty ||--o{ marks : grades
```

## 2. Tables & Purposes

| # | Table | Purpose | Primary Key | Key Foreign Keys & Unique Constraints |
| :-: | :--- | :--- | :--- | :--- |
| 1 | `app_users` | Core user accounts and BCrypt `password_hash` | `id` | `UNIQUE(username)`, `UNIQUE(email)` |
| 2 | `roles` | System roles (`ADMIN`, `FACULTY`, `STUDENT`) | `id` | `UNIQUE(name)` |
| 3 | `user_roles` | Many-to-many user-to-role mapping | `(user_id, role_id)` | FK `app_users(id)`, FK `roles(id)` |
| 4 | `departments` | Academic departments | `id` | `UNIQUE(code)`, `UNIQUE(name)` |
| 5 | `students` | Student academic profiles | `id` | `UNIQUE(user_id)`, `UNIQUE(student_code)`, FK `departments(id)` |
| 6 | `faculty` | Faculty profiles | `id` | `UNIQUE(user_id)`, `UNIQUE(faculty_code)`, FK `departments(id)` |
| 7 | `courses` | Course catalog | `id` | `UNIQUE(course_code)`, FK `departments(id)` |
| 8 | `course_offerings` | Term/section course instances taught by faculty | `id` | `UNIQUE(course_id, academic_term, section)`, FK `courses(id)`, FK `faculty(id)` |
| 9 | `enrollments` | Student enrollment in course offerings | `id` | `UNIQUE(student_id, course_offering_id)` |
| 10 | `attendance_sessions` | Class sessions for a course offering | `id` | `UNIQUE(course_offering_id, session_date, session_number)` |
| 11 | `attendance_records` | Student attendance per session (`PRESENT`, `ABSENT`, `LATE`, `EXCUSED`) | `id` | `UNIQUE(session_id, student_id)` |
| 12 | `assessments` | Exams, quizzes, assignments, labs | `id` | FK `course_offerings(id)` |
| 13 | `marks` | Student scores per assessment | `id` | `UNIQUE(assessment_id, student_id)` |
| 14 | `notifications` | User/role-targeted notifications | `id` | FK `recipient_user_id`, FK `created_by_user_id` |
| 15 | `audit_logs` | Security and administrative audit trail | `id` | FK `actor_user_id` |
| 16 | `refresh_tokens` | SHA-256 hashed refresh tokens for rotation/revocation | `id` | `UNIQUE(token_hash)`, FK `app_users(id)` |
| 17 | `password_reset_tokens` | SHA-256 hashed password reset tokens | `id` | `UNIQUE(token_hash)`, FK `app_users(id)` |

## 3. Relationship Summary

- **One-to-One**: `app_users` ↔ `students` (`uk_students_user`), `app_users` ↔ `faculty` (`uk_faculty_user`).
- **One-to-Many**: `departments` → `students`, `faculty`, `courses`; `courses` → `course_offerings`; `course_offerings` → `attendance_sessions`, `assessments`; `attendance_sessions` → `attendance_records`; `assessments` → `marks`.
- **Many-to-Many**: `app_users` ↔ `roles` (via `user_roles`); `students` ↔ `course_offerings` (via `enrollments`).
