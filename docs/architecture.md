# Smart Student Management System — Architecture Overview

## 1. System Architecture

The Smart Student Management System follows a **three-tier, decoupled client-server architecture**:

```text
+-------------------+       REST / JSON (HTTPS)       +-----------------------+       JPA / Hibernate       +-------------------+
|  React + Vite UI  |  <--------------------------->  | Spring Boot 3 Backend |  <----------------------->  |    MySQL 8 DB     |
|  (frontend/)      |       JWT Bearer Auth           | (backend/)            |       JDBC (MySQL)          | (smart_student_db)|
+-------------------+                                 +-----------------------+                             +-------------------+
```

### Layers

1. **Presentation Layer (`frontend/`)**
   - Built with **React**, **Vite**, **Tailwind CSS**, **React Router DOM**, **Axios**, **Recharts**, and **Lucide React**.
   - Communicates exclusively with the backend via RESTful JSON APIs.
   - Organized into `layouts/`, `pages/`, `components/`, `services/`, `context/`, `hooks/`, `utils/`, and `styles/`.

2. **Application & Business Layer (`backend/`)**
   - Built with **Java**, **Spring Boot 3.x**, **Spring Web**, **Spring Data JPA**, **Spring Security**, **Jakarta Validation**, and **Lombok**.
   - Follows a clean layered package structure:
     - `controller/` — REST endpoints and request/response handling
     - `service/` — Business logic and transaction boundaries
     - `repository/` — Spring Data JPA data access interfaces
     - `entity/` — JPA entities mapped to `smart_student_db`
     - `dto/` — Data Transfer Objects for API contracts
     - `mapper/` — Entity ↔ DTO conversion
     - `security/` — Security filters, JWT utilities, and role-based access control
     - `config/` — Application configuration (CORS, security, beans)
     - `exception/` — Global exception handling (`@RestControllerAdvice`)

3. **Data Layer (`database/`)**
   - **MySQL 8** database (`smart_student_db`) managed via explicit SQL (`database/schema.sql`).
   - Hibernate is configured with `spring.jpa.hibernate.ddl-auto=validate` so schema changes are controlled and audited explicitly rather than auto-mutated.

---

## 2. User Roles (Future Phase 2+ RBAC)

- **ADMIN**: Manages departments, courses, faculty/student accounts, offerings, system notifications, and audit logs.
- **FACULTY**: Manages attendance sessions/records, assessments, marks entry, and course analytics.
- **STUDENT**: Views enrolled courses, attendance, assessment marks, academic performance analytics, and notifications.

---

## 3. Security & Configuration Principles

- Sensitive credentials (DB username/password, JWT secrets) are injected via **environment variables**, never hardcoded in source control.
- Passwords use **BCrypt** hashing (`password_hash`).
- Stateless **JWT** authentication will be layered onto `security/` in Phase 2.
