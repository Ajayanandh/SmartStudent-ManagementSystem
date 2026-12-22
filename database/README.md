# Database Directory (`database/`)

This directory holds the manually managed MySQL 8 schema for the **Smart Student Management System**.

## Files

- `schema.sql` — Complete DDL for `smart_student_db` (15 tables, primary/foreign keys, unique constraints, indexes, and initial `roles` seed data).

## Design Principles

- **Explicit Schema Control**: Spring Boot uses `spring.jpa.hibernate.ddl-auto=validate`, meaning Hibernate validates entity mappings against this schema without altering tables automatically.
- **No Hardcoded Credentials**: Never commit production user credentials or passwords in SQL scripts.
- **Auditability & Integrity**: Unique constraints prevent duplicate enrollments and duplicate attendance records; foreign keys enforce referential integrity across users, academics, and analytics.

## Applying the Schema

```powershell
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe" -u root -p < database/schema.sql
```
