# Pharmacy Management System

Java Swing + JDBC desktop application (NetBeans, Java with Ant).
Current module: database, users, authentication and access control.

## Requirements
- JDK 17 or newer
- NetBeans
- MySQL 8.0.16 or newer (the team uses a central database on AWS)
- Libraries: MySQL Connector/J; for tests, JUnit 4.13+ and Hamcrest

## Setup
1. Clone the repository and open the project with **File > Open Project**.
2. Under **Libraries**, add the MySQL Connector/J `.jar`. Under **Test Libraries**, add JUnit and Hamcrest.
3. Create `src/db.properties` (never commit it):

        db.url=jdbc:mysql://<server-address>:3306/pharmacy_db?sslMode=REQUIRED
        db.user=pharmacy_app
        db.password=<ask the database maintainer>

4. **Clean and Build**, then **Test File** on `test/com/pharmacy/AuthServiceTest.java`.
   The tests use an in-memory user store, so they do not check the database connection.

The environment variables `DB_URL`, `DB_USER` and `DB_PASSWORD` override the file.

## Database
- `database/schema.sql` creates the tables. Run it only on an empty database.
- `database/seed.sql` adds sample data and demo accounts (listed at the top of the file).
  Change the demo passwords if you load it on the shared server.
- **Never drop the central database.** Apply schema changes with `ALTER TABLE`, after a backup
  and after telling the team, and update `schema.sql` in the same pull request.

## Using authentication from other modules

```java
AuthService auth = new AuthService(new JdbcUserDAO(), new JdbcAuditLogDAO()); // once, at start-up
auth.login(usernameField.getText(), passwordField.getPassword());
User user = auth.require(Permission.PROCESS_SALE);   // first line of a protected service method
```

- Inside a JDBC transaction, log with `JdbcAuditLogDAO.insert(connection, ...)`.
- Login is deliberately slow (PBKDF2). Call it from a `SwingWorker` so the window does not freeze.
- Administrators manage staff with `createStaff`, `updateStaff`, `listStaff`, `resetPassword`
  and `deactivate`.

## Design notes
- Passwords: salted PBKDF2-HMAC-SHA256, 600,000 iterations.
- Only cashiers can process sales.
- `audit_log.user_id` is nullable, for failed logins with unknown usernames.
- Last login is the newest `LOGIN` row in `audit_log`.
- Design documents are in `docs/`.

## Git flow
`feat/*` -> pull request -> `develop` -> pull request -> `main`.
Never push directly to `develop` or `main`. The maintainer merges only after the pull request
checklist passes.