# WayHome Backend

Java 17 / Spring Boot 3.2.5 REST API for **WayHome — Online Real Estate & Student Accommodation Management System**. The backend uses Spring Data JPA and Hibernate over JDBC, Spring Security with JWT authentication, TiDB Cloud (MySQL 8.0 compatible), and Brevo for email and OTP.

Production API: <https://wayhome-64vd.onrender.com/api> (hosted on Render).

## Requirements

- JDK 17 or later
- Maven 3.8 or later
- MySQL 8-compatible database (local MySQL or TiDB Cloud)

## Setup

1. For local development, create a local database:

```bash
mysql -u root -p -e "CREATE DATABASE wayhome CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

2. Set the environment variables in the same terminal or IDE run configuration used to start the backend:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/wayhome?serverTimezone=UTC"
$env:DB_USERNAME = "<database-username>"
$env:DB_PASSWORD = "<database-password>"
$env:JWT_SECRET = "<random-secret-at-least-32-characters>"
$env:BREVO_API_KEY = "<Brevo-API-key>"
$env:BREVO_SENDER_EMAIL = "<verified-sender-email>"
$env:FRONTEND_URL = "http://localhost:4173"
$env:SEED_DEMO_DATA = "false"
$env:JPA_DDL_AUTO = "update"
```

For TiDB Cloud, use its provided hostname and port `4000`, database name, and a JDBC URL with `sslMode=VERIFY_IDENTITY` to enable TLS and validate the server identity. The backend reads the values from the process environment; Spring Boot does not load `.env.example` automatically. Never commit actual credentials.

3. Start the backend from this directory:

```bash
mvn spring-boot:run
```

The local API base URL is:

```text
http://localhost:8080/api
```

Set `JPA_DDL_AUTO=update` only for a disposable local database. The default is `none`, so startup does not create or alter schema. Set `JPA_DDL_AUTO=validate` in production only after the read-only schema checks and approved migration steps below are complete.

Demo data seeding is disabled by default. To seed a disposable local demo database, set `SEED_DEMO_DATA=true` before startup; keep it `false` for production.

## API overview

Routes are grouped under `/api/auth`, `/api/auth/otp`, `/api/properties`, `/api/accommodations`, `/api/applications`, `/api/agreements`, `/api/messages`, `/api/notifications`, `/api/users`, `/api/tenant`, `/api/admin`, `/api/admin/settings`, `/api/analytics`, and `/api/audit-logs`. The health route is `/api/health`. Check the controller classes in `src/main/java/com/wayhome/controller/` for the current methods, authentication requirements, and request/response behavior. An OpenAPI/Swagger document is not currently configured.

## Frontend connection

Create `frontend/.env.local` for local frontend development:

```text
VITE_API_BASE_URL=http://localhost:8080/api
```

Set the same variable in the Vercel project for production builds. This is a public API address, not a secret. Do not put database credentials, JWT secrets, or the Brevo API key in frontend variables.

## Production schema safety

The application does not run schema updates against the database by default (`JPA_DDL_AUTO=none`). Local development may explicitly set `JPA_DDL_AUTO=update` for a disposable database. Production must explicitly use `JPA_DDL_AUTO=validate`, which checks mappings and fails startup if required schema is missing without changing it. Do not set this on a live Render service or deploy a schema-dependent release until the following read-only checks have been reviewed against the intended TiDB database.

Run these queries in a read-only TiDB session connected to the application database. They do not change database state:

```sql
SELECT DATABASE() AS selected_database;

SELECT TABLE_NAME, COLUMN_NAME, COLUMN_TYPE, IS_NULLABLE, COLUMN_DEFAULT, COLUMN_KEY
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN (
    'agreement', 'application', 'audit_log', 'message', 'notification',
    'otp_verification', 'password_reset_token', 'property',
    'property_custom_field', 'property_facility', 'property_image',
    'student_accommodation', 'system_setting', 'university', 'user'
  )
ORDER BY TABLE_NAME, ORDINAL_POSITION;

SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME, tc.CONSTRAINT_TYPE,
       kcu.COLUMN_NAME, kcu.REFERENCED_TABLE_NAME, kcu.REFERENCED_COLUMN_NAME
FROM INFORMATION_SCHEMA.TABLE_CONSTRAINTS tc
LEFT JOIN INFORMATION_SCHEMA.KEY_COLUMN_USAGE kcu
  ON kcu.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA
 AND kcu.TABLE_NAME = tc.TABLE_NAME
 AND kcu.CONSTRAINT_NAME = tc.CONSTRAINT_NAME
WHERE tc.TABLE_SCHEMA = DATABASE()
  AND tc.TABLE_NAME IN (
    'agreement', 'application', 'audit_log', 'message', 'notification',
    'otp_verification', 'password_reset_token', 'property',
    'property_custom_field', 'property_facility', 'property_image',
    'student_accommodation', 'system_setting', 'university', 'user'
  )
ORDER BY tc.TABLE_NAME, tc.CONSTRAINT_NAME, kcu.ORDINAL_POSITION;

SELECT TABLE_NAME, INDEX_NAME, NON_UNIQUE, COLUMN_NAME, SEQ_IN_INDEX
FROM INFORMATION_SCHEMA.STATISTICS
WHERE TABLE_SCHEMA = DATABASE()
  AND TABLE_NAME IN (
    'agreement', 'application', 'audit_log', 'message', 'notification',
    'otp_verification', 'password_reset_token', 'property',
    'property_custom_field', 'property_facility', 'property_image',
    'student_accommodation', 'system_setting', 'university', 'user'
  )
ORDER BY TABLE_NAME, INDEX_NAME, SEQ_IN_INDEX;
```

### Reviewed migration sequence (not executed)

The checked-in local schema includes `property.rejection_reason`, `user.token_version`, `otp_verification`, and `password_reset_token`. The code now requires the first two columns for property moderation and JWT session invalidation. Before production rollout:

1. Confirm `selected_database` is the intended database and compare all query output with `src/main/resources/schema.sql` and the JPA entities. Do not share query output containing user data; these queries read metadata only.
2. Take/confirm an operator-controlled TiDB backup or snapshot and prepare a rollback window. No backup is included in this repository.
3. If and only if a column is absent, apply the corresponding reviewed DDL in a controlled maintenance window:

   ```sql
   ALTER TABLE `property` ADD COLUMN `rejection_reason` VARCHAR(1000) NULL;
   ALTER TABLE `user` ADD COLUMN `token_version` BIGINT NOT NULL DEFAULT 0;
   ```

4. If `password_reset_token` is absent, create it only after confirming absence:

   ```sql
   CREATE TABLE `password_reset_token` (
     `id` BIGINT NOT NULL AUTO_INCREMENT,
     `email` VARCHAR(320) NOT NULL,
     `token_hash` VARCHAR(64) NOT NULL,
     `created_at` DATETIME(6) NOT NULL,
     `expires_at` DATETIME(6) NOT NULL,
     `used` BIT(1) NOT NULL DEFAULT b'0',
     PRIMARY KEY (`id`),
     UNIQUE KEY `idx_reset_token_hash` (`token_hash`),
     KEY `idx_reset_token_email` (`email`)
   ) ENGINE=InnoDB;
   ```

   If `otp_verification` is absent, stop and investigate existing OTP usage before planning its creation. Do not execute duplicate DDL or apply the local setup script to production.
5. Re-run the metadata queries, then set `JPA_DDL_AUTO=validate` in Render and deploy. Hibernate's `validate` must pass before the release is considered healthy. If validation or smoke checks fail, roll back the application release and use the approved database recovery plan; do not attempt an automatic reverse migration.

No live TiDB connection or production query was performed during this repository change. Current Render environment/profile settings and live schema are unverified, so production deployment is not approved by this document.

## Rate-limit deployment boundary

The rate limiter is process-local: counters expire after the one-minute window, are capped at 4,096 keys, and reset on process restart. It is not a distributed limiter; multiple Render instances each enforce their own counters. The filter ignores `X-Forwarded-For` unless the immediate peer matches a trusted CIDR configured through `RATE_LIMIT_TRUSTED_PROXIES`. Leave this unset unless Render's current proxy ranges are confirmed from authoritative deployment settings. Ignoring the header prevents client spoofing but may cause all requests to share the proxy's remote address; test the configured boundary before relying on per-client limits. No paid shared cache or infrastructure is required.
