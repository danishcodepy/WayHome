# WayHome — Architecture

## 1. Purpose

This document is the technical source of truth for the WayHome repository. Coding agents must inspect and follow this architecture before modifying code.

## 2. Stack and deployment

### Frontend
- React 18, Vite, Tailwind CSS, React Router
- Hosted on Vercel

### Backend
- Java 17 and Spring Boot 3.2.5
- Spring Web, Spring Data JPA / Hibernate, Spring Security, JWT
- MySQL Connector/J (JDBC), Maven
- Hosted on Render

### Data and external services
- TiDB Cloud Starter (MySQL 8.0 compatible)
- Brevo for transactional email and OTP
- Git and GitHub for version control

Production URLs:
- Frontend: https://wayhomelive.vercel.app/
- Backend: https://wayhome-64vd.onrender.com
- API base: https://wayhome-64vd.onrender.com/api

## 3. High-Level Flow

User
-> React/Vite frontend on Vercel
-> HTTPS REST API
-> Spring Boot backend on Render
-> Controller -> Service -> Repository
-> JDBC / Spring Data JPA / Hibernate
-> TiDB Cloud over TLS

The backend also calls Brevo over HTTPS to deliver transactional email and OTP. The frontend calls the Render API directly; database credentials and the Brevo API key are server-side only.

Authentication:
User
-> password login or email OTP endpoint
-> JWT
-> frontend stores/uses authenticated session
-> Authorization header
-> Spring Security
-> controller/service authorization
-> database

## 4. Backend Responsibility

### Controllers
Controllers expose REST APIs and should:
- Validate request boundaries.
- Obtain authenticated identity from the security context.
- Delegate business logic to services.
- Avoid embedding complex business rules.

### Services
Services own:
- Business rules
- Ownership checks
- Role checks
- Application/agreement workflows
- Notification generation
- Audit logging
- Analytics calculations

### Repositories
Repositories own persistence queries and database access.

### Security
Spring Security/JWT is the authoritative authentication/authorization boundary.

Never trust client-supplied:
- userId
- ownerId
- senderId
- role
when the value can be derived from the authenticated identity.

## 5. Core Domain Areas

Implemented domain areas include:
- User and role management
- Property listing and image management
- Student accommodation and university lookup
- Application and agreement workflows
- Messages and notifications
- Audit logs, system settings, and analytics
- Authentication, email OTP, and password recovery

Use the repository's actual entity names and relationships when modifying existing code.

## 6. Role Model

Roles currently relevant to the project:
- ADMIN
- PROPERTY_MANAGER
- TENANT
- STUDENT

### Authorization principle

Role controls capability, but resource ownership controls which resource can be modified.

Example:
- PROPERTY_MANAGER can modify own property.
- PROPERTY_MANAGER cannot modify another manager's property.
- ADMIN can perform administrator-level operations according to configured policy.
- TENANT/STUDENT cannot create normal property listings.

## 7. Property Types

Do not create one universal form containing every possible field.

Use type-aware schemas/forms where appropriate.

### Normal Residential Property
Examples:
- Flat/apartment
- Villa
- House
- Other residential rental/sale property

Possible fields:
- title
- type
- location
- city/state/pin
- rent/sale price
- furnishing
- bedrooms
- bathrooms
- area
- parking
- security
- power backup
- Wi-Fi
- other relevant amenities
- photos

### Student Accommodation
Examples:
- PG
- Hostel
- Student housing

Possible fields:
- sharing type
- bed
- furnishing
- bathroom
- kitchen
- food availability
- Wi-Fi
- cooling
- security
- campus/university
- distance from campus
- rent
- deposit
- facilities
- photos
- reviews

## 8. Extensible Listing Fields

The listing form may provide an optional extra-field mechanism.

Recommended conceptual structure:
- fieldName
- fieldValue
- optional fieldType

The system should validate field names/values and prevent arbitrary executable content.

Required fields remain structured and searchable.

## 9. Frontend Role Routing

The frontend should use authenticated role state to determine:
- navigation
- dashboard
- visible actions
- route guards

However, route hiding is not security.

Backend authorization must reject unauthorized API requests.

## 10. Existing backend modules

Controllers, services, repositories, models, DTOs, and security code are grouped under `backend/src/main/java/com/wayhome/`. Current services include `PropertyService`, `AccommodationService`, `ApplicationService`, `AgreementService`, `AuthService`, `OtpService`, `PasswordResetService`, `EmailService`, `MessageService`, `NotificationService`, `AuditLogService`, `SystemSettingService`, `TenantService`, `UserService`, and `AdminAnalyticsService`. Inspect the actual package before adding a new module.

## 11. Data Persistence

Persistent entities must remain after application restart.

At minimum verify persistence for:
- users
- properties
- applications
- agreements
- messages
- notifications
- audit logs
- system settings

### Database design and connectivity

The 13 core application tables are `agreement`, `application`, `audit_log`, `message`, `notification`, `property`, `property_custom_field`, `property_facility`, `property_image`, `student_accommodation`, `system_setting`, `university`, and `user`. The checked-in `backend/src/main/resources/schema.sql` additionally defines `otp_verification` and `password_reset_token`. It includes the entity-mapped `Application.applicantPhone`, `Application.message`, `Application.moveInDate`, `Property.rejectionReason`, and `User.tokenVersion` columns. The local schema and entity mappings should be reviewed together; SQL-level `ON DELETE` actions in the installation schema are not JPA cascade declarations.

The ER diagram in [README.md](README.md) is based on the actual model mappings and SQL declarations. Important declared relationships include:
- `property.owner_id` -> `user.id`; its facilities, custom fields, and images are property-owned.
- `application.property_id` -> `property.id`; `application.tenant_id` -> `user.id`.
- `agreement` references a property, tenant, owner, and an optional unique application.
- `message` references sender, receiver, and an optional property.
- `notification.user_id` -> `user.id`.
- `student_accommodation.university_id` -> `university.id` and is nullable.
- `audit_log.actor_id`, OTP email, and reset-token email are scalar columns, not declared foreign keys.

Spring Boot reads the TiDB JDBC endpoint and credentials from `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. Use the TiDB Cloud endpoint on port `4000` with `sslMode=VERIFY_IDENTITY` in the JDBC URL; MySQL Connector/J negotiates TLS and verifies the server identity. Keep the hostname unchanged for certificate verification. Configure credentials only in local process/IDE settings or Render's server-side environment. Do not put database credentials in frontend `VITE_` variables or source control. Hibernate schema behavior is controlled by `JPA_DDL_AUTO`: the default is `none`, local development may use `update` only on a disposable database, and production must use `validate` after schema verification/migration. Read-only production schema checks and a gated migration sequence are documented in `backend/README.md`; the live TiDB schema and Render settings were not inspected, so deployment must wait for that verification.

## 12. Analytics

Analytics must be calculated from actual persisted data.

Recommendation logic is not automatically equivalent to listing analytics.

Listing analytics should have explicit metrics such as:
- listing views/interactions where available
- application counts
- pending/approved/rejected applications
- active listings
- agreement-related counts
- other metrics actually supported by stored data

Do not claim a metric exists if the database does not provide the underlying data.

## 13. Audit Logging

Important state-changing actions should generate persistent audit records.

Useful fields include:
- actor
- action
- entity type
- entity ID
- details
- timestamp
- IP address where supported

Audit endpoints are admin-only.

## 14. External Services

Do not invent external API credentials or services.

If maps/geocoding or other external integrations exist, keep provider-specific logic isolated behind the existing service boundary.

## 15. Architecture Change Rule

If a durable architecture decision changes:
1. Update this document.
2. Update Rules.md if the change creates a non-negotiable rule.
3. Update Design.md if UI behavior/design changes.
4. Update Task.md with the reason and implementation status.

Do not silently change core authentication, database schema, or role semantics.
