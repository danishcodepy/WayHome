  <p align="center">
 <img src="docs/assets/home-page.png" alt="WayHome home page" width="700">
</p>

<h1 align="center">WayHome</h1>

<p align="center">
  <strong>A modern real-estate and student-accommodation platform.</strong>
</p>

<p align="center">
  Discover properties • Search by location • Apply • List • Review • Manage
</p>

<p align="center">
  <a href="https://wayhomelive.vercel.app/">
    <img
      src="https://img.shields.io/badge/🌐%20EXPLORE%20LIVE%20WEBSITE-2563EB?style=for-the-badge&labelColor=#FEF4E6"
      alt="Explore Website"
    />
  </a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=white" alt="React">
  <img src="https://img.shields.io/badge/Vite-646CFF?logo=vite&logoColor=white" alt="Vite">
  <img src="https://img.shields.io/badge/Tailwind%20CSS-3.4-06B6D4?logo=tailwindcss&logoColor=white" alt="Tailwind CSS">
  <img src="https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white" alt="Java 17">
  <img src="https://img.shields.io/badge/Spring%20Boot-6DB33F?logo=springboot&logoColor=white" alt="Spring Boot">
  <img src="https://img.shields.io/badge/TiDB%20Cloud-MySQL%208.0%20compatible-4479A1?logo=mysql&logoColor=white" alt="TiDB Cloud">
  <img src="https://img.shields.io/badge/JWT-Authentication-111827" alt="JWT">
  <img src="https://img.shields.io/badge/Vercel-000000?logo=vercel&logoColor=white" alt="Vercel">
  <img src="https://img.shields.io/badge/Render-46E3B7?logo=render&logoColor=black" alt="Render">
</p>

---

## 📌 Overview

**WayHome** is a full-stack property platform designed to bring property discovery, student accommodation, rental applications, property listing management, and administrative review into one system.

### Project objective

The project applies full-stack software engineering to a common housing problem: people looking for a home or student accommodation use separate services for discovery, applications, communication, and listing administration. WayHome brings those workflows together and separates capabilities by user role.

### Problem statement

Students, tenants, and property managers need a reliable way to discover suitable accommodation and coordinate rental workflows. A listing marketplace also needs moderation and server-side access control so that submitted properties are reviewed before public display and users can only perform actions permitted for their role.

The platform is built around four user roles:

| Role | What they can do |
|---|---|
| 🎓 **Student** | Discover student accommodation, explore properties and manage applications |
| 🏠 **Tenant** | Search rental properties, save homes and apply |
| 🔑 **Property Owner** | Create and manage listings and track listing status |
| 🛡️ **Admin** | Review listings, approve/reject submissions and manage the platform |

---

# 🖥️ Interface Preview

### Home Page

<p align="center">
  <img src="docs/assets/home-page.png" alt="WayHome Home Page" width="100%">
</p>

The home page provides a simple entry point for property discovery with rent, buy and PG/hostel search options.

### Property Discovery

<p align="center">
  <img src="docs/assets/property-discovery-map.png" alt="WayHome Property Discovery Map" width="100%">
</p>

The property discovery experience combines filters, property results and an interactive map to help users explore available homes by location.

### Property Cards

<p align="center">
  <img src="docs/assets/property-cards.png" alt="WayHome Property Cards" width="100%">
</p>

Property cards surface the information users need at a glance, including verification, location, price, bedrooms, bathrooms and area.

---

# ✨ Core Features

## 🏡 Property Discovery

- Property search
- City and neighbourhood search
- Property-type filtering
- Budget filtering
- Bedroom and bathroom information
- Furnishing information
- Verified property indicators
- Property detail pages
- Interactive map-based discovery
- Saved/favourite properties

## 🎓 Student Accommodation

WayHome also supports accommodation discovery for students, including:

- PG
- Hostel
- Apartment
- Villa
- Studio
- Flat
- University/location-based discovery

## 👤 Authentication

The application supports role-based access with:

- Account registration
- Login
- Email OTP verification
- Password authentication
- Password recovery
- JWT-based sessions
- Protected routes
- Role-aware dashboards

## 🏠 Property Owner

Owners can:

1. Create a property listing
2. Add property information
3. Upload property images
4. Submit the listing
5. Track its review status
6. Edit/manage their listings
7. View applications and related information

---

# 🛡️ Property Approval System

One of the important workflows in WayHome is the **admin-controlled property approval process**.

A newly submitted property does not immediately become public.

```text
Property Owner
      │
      ▼
Create Listing
      │
      ▼
Submit Property
      │
      ▼
┌─────────────────┐
│     PENDING     │
│   Under Review  │
└────────┬────────┘
         │
         ▼
    Admin Review
      /       \
     /         \
    ▼           ▼
APPROVED     REJECTED
    │           │
    ▼           ▼
Verified      Rejection
  = true       Reason
    │
    ▼
 Public Website
```

### Listing Status

| Status | Meaning | Public visibility 
|---|---|---|
| 🟡 **PENDING** | Waiting for admin review | Hidden |
| 🟢 **APPROVED** | Approved and verified | Visible |
| 🔴 **REJECTED** | Rejected by admin | Hidden |

When an admin rejects a property, the rejection reason is retained so the owner can understand what needs to be corrected.

---

# 🛡️ Admin Workspace

The admin role acts as the moderation and management layer of the platform.

### Admin responsibilities

- Review property submissions
- Approve listings
- Reject listings
- Add rejection reasons
- Manage users
- Monitor platform activity
- Control administrative workflows

This creates a clear separation between **owner submission** and **public publication**.

---

# 🔄 User Journey

```text
                    WAYHOME
                       │
          ┌────────────┼────────────┐
          ▼            ▼            ▼
       Student       Tenant       Owner
          │            │            │
          ▼            ▼            ▼
    Find Housing   Find Home    List Property
          │            │            │
          ▼            ▼            ▼
       Details      Details      Submit
          │            │            │
          ▼            ▼            ▼
       Apply         Apply       Pending
          │            │            │
          │            │            ▼
          │            │        Admin Review
          │            │          /     \
          │            │         ▼       ▼
          │            │     Approved  Rejected
          │            │         │       │
          │            │         ▼       ▼
          │            │       Public   Reason
          │            │       Listing
          ▼            ▼
       Applications & Communication
```

---

# 🏗️ System Architecture

```text
┌──────────────────┐    HTTPS / REST     ┌────────────────────────┐
│ User's browser   │ ──────────────────► │ React 18 + Vite on     │
│ Desktop / mobile │                     │ Vercel                 │
└──────────────────┘                     └───────────┬────────────┘
                                                     │ HTTPS /api
                                                     ▼
                                         ┌────────────────────────┐
                                         │ Spring Boot 3.2.5 /    │
                                         │ Java 17 on Render      │
                                         │ Security + JWT         │
                                         └────────┬────────┬──────┘
                                                  │        │
                                      JDBC + TLS  │        │ HTTPS email / OTP
                                                  ▼        ▼
                                         ┌────────────┐ ┌───────────┐
                                         │ TiDB Cloud │ │ Brevo     │
                                         │ Starter    │ │ email API │
                                         └────────────┘ └───────────┘
```

### Technology Stack

| Layer | Technology |
|---|---|
| Frontend | React 18, Vite, Tailwind CSS, React Router |
| UI / maps | Framer Motion, Lucide React, Leaflet / React Leaflet |
| Backend | Java 17, Spring Boot 3.2.5 |
| Persistence | JDBC, Spring Data JPA, Hibernate, MySQL Connector/J |
| Database | TiDB Cloud Starter (MySQL 8.0 compatible) |
| Authentication | Spring Security, JWT |
| Email and OTP | Brevo |
| Frontend hosting | Vercel |
| Backend hosting | Render |
| Version control | Git and GitHub |

---

# 📂 Project Structure

```text
WayHome/
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── context/
│   │   ├── services/
│   │   ├── data/
│   │   ├── utils/
│   │   └── styles/
│   ├── public/
│   ├── package.json
│   ├── vite.config.js
│   ├── tailwind.config.js
│   └── vercel.json
│
├── backend/
│   ├── src/main/java/com/wayhome/
│   │   ├── controller/
│   │   ├── service/
│   │   ├── repository/
│   │   ├── model/
│   │   ├── dto/
│   │   ├── security/
│   │   └── exception/
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   └── schema.sql
│   ├── src/test/
│   ├── pom.xml
│   └── Dockerfile
│
├── docs/assets/                 # Screenshots used in this README
│
├── Architecture.md
├── Design.md
├── PRD.md
├── Rules.md
├── Task.md
├── REVIEW_2.md
└── README.md
```

---

# ⚙️ Local Setup

## Prerequisites

Make sure you have:

- Node.js 20 or later
- Java Development Kit (JDK) 17 or later
- Apache Maven 3.8 or later
- MySQL 8-compatible database (local MySQL or TiDB Cloud)
- Git

## 1. Clone the repository

```bash
git clone https://github.com/danishcodepy/WayHome.git
cd WayHome
```

## 2. Prepare and start the backend

For local development, create a local database. Do not run local schema setup or auto-update against production:

```bash
mysql -u root -p -e "CREATE DATABASE wayhome CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;"
```

In the same PowerShell window used to run Maven, configure the required environment variables with your local credentials. The backend requires a database URL, username, password, JWT secret, and verified Brevo sender settings:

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
Set-Location backend
mvn spring-boot:run
```

`application.properties` reads environment variables from the process; Spring Boot does not load `backend/.env.example` automatically. Set `JPA_DDL_AUTO=update` only for a disposable local database. The default is `none`; production must use `JPA_DDL_AUTO=validate` only after production metadata checks and an approved migration.

Demo data seeding is disabled by default to avoid inserting sample records into a production database and to keep startup smaller. To populate a disposable local demo database, explicitly set `SEED_DEMO_DATA=true`.

The backend listens at:

```text
http://localhost:8080
```

## 3. Configure and start the frontend

In another terminal, create `frontend/.env.local` with the local API URL (not a secret):

```env
VITE_API_BASE_URL=http://localhost:8080/api
```

Then run:

```bash
Set-Location frontend
npm ci
npm run dev
```

Frontend:

```text
http://localhost:4173
```

The Vite configuration uses port `4173`.

### Environment variable reference

Backend variables configured locally or in Render:

```env
DB_URL=jdbc:mysql://<tidb-host>:4000/<database>?sslMode=VERIFY_IDENTITY&serverTimezone=UTC
DB_USERNAME=<tidb-username>
DB_PASSWORD=<tidb-password>
JWT_SECRET=<random-secret-at-least-32-characters>
JWT_EXPIRATION=604800000
BREVO_API_KEY=<Brevo-API-key>
BREVO_SENDER_EMAIL=<verified-sender-email>
BREVO_SENDER_NAME=WayHome
FRONTEND_URL=<allowed-frontend-origin>
SEED_DEMO_DATA=false
SHOW_SQL=false
JPA_DDL_AUTO=none  # use update only locally; validate in production after schema review
RATE_LIMIT_TRUSTED_PROXIES=<verified-proxy-CIDRs-or-blank>
```

For local MySQL, use its local host and port in `DB_URL`. For TiDB Cloud, use the endpoint and database name provided by TiDB Cloud, port `4000`, and TLS hostname verification (`sslMode=VERIFY_IDENTITY`). Configure the backend values in your terminal/IDE and Render's environment settings. The frontend only needs `VITE_API_BASE_URL`; never expose database credentials, Brevo keys, or JWT secrets in frontend variables.

---

# 🗄️ Database design

The persistence layer uses MySQL-compatible TiDB Cloud through MySQL Connector/J JDBC, Spring Data JPA, and Hibernate. There are 13 core application tables (11 entity tables plus the two property element-collection tables) and two authentication-support tables, `otp_verification` and `password_reset_token`. The local `backend/src/main/resources/schema.sql` includes all 15 tables and current entity-mapped fields, including `property.rejection_reason` and `user.token_version`. It is for local/development installation only; do not run it against the live TiDB database. Production migration checks and steps are documented in [backend/README.md](backend/README.md#production-schema-safety).

| Table | Purpose and key relationships |
|---|---|
| `user` | Accounts and roles; referenced by properties, applications, agreements, messages, and notifications. |
| `property` | Residential listing; `owner_id` references `user`. |
| `property_facility` | Facilities; composite key `(property_id, facility)`, owned by `property`. |
| `property_custom_field` | Extensible fields; composite key `(property_id, field_name)`, owned by `property`. |
| `property_image` | Property images; `property_id` references `property`. |
| `university` | University/campus directory. |
| `student_accommodation` | Student housing; optional `university_id` references `university`. |
| `application` | Rental application; `property_id` references `property`, `tenant_id` references `user`. |
| `agreement` | Rental agreement; references an optional unique application, property, tenant, and owner. |
| `message` | Message; references sender and receiver users and an optional property. |
| `notification` | User notification; `user_id` references `user`. |
| `system_setting` | Key/value settings; `setting_key` is unique. |
| `audit_log` | Activity records; `actor_id` is a scalar, not a declared foreign key. |
| `otp_verification` | Email OTP records; stores an OTP hash and email; no user foreign key is declared. |
| `password_reset_token` | Current entity mapping stores email and a token hash; no user foreign key is declared. |

```mermaid
erDiagram
    user {
        BIGINT id PK
        VARCHAR name
        VARCHAR email UK
        VARCHAR phone
        VARCHAR password
        VARCHAR role
        VARCHAR status
        BIGINT token_version
        DATETIME created_at
    }
    property {
        BIGINT id PK
        VARCHAR title
        VARCHAR type
        VARCHAR city
        VARCHAR state
        VARCHAR pin
        VARCHAR location
        DOUBLE rent_monthly
        DOUBLE sale_price
        VARCHAR listing_for
        INT bedrooms
        INT bathrooms
        DOUBLE area_sqft
        VARCHAR furnishing
        DOUBLE deposit
        DOUBLE maintenance
        LONGTEXT image_url
        DOUBLE latitude
        DOUBLE longitude
        LONGTEXT description
        VARCHAR status
        BOOLEAN verified
        VARCHAR(1000) rejection_reason
        BIGINT owner_id FK
    }
    property_facility {
        BIGINT property_id PK, FK
        VARCHAR facility PK
    }
    property_custom_field {
        BIGINT property_id PK, FK
        VARCHAR field_name PK
        VARCHAR field_value
    }
    property_image {
        BIGINT id PK
        BIGINT property_id FK
        LONGTEXT image_url
    }
    university {
        BIGINT id PK
        VARCHAR name
        VARCHAR city
        VARCHAR state
        DOUBLE latitude
        DOUBLE longitude
    }
    student_accommodation {
        BIGINT id PK
        VARCHAR name
        VARCHAR type
        BIGINT university_id FK
        DOUBLE distance_km
        DOUBLE rent_monthly
        VARCHAR room_type
        VARCHAR furnishing
        LONGTEXT image_url
        DOUBLE latitude
        DOUBLE longitude
        LONGTEXT description
        DOUBLE rating
        INT review_count
        INT available_rooms
        BOOLEAN wifi
        BOOLEAN food
        BOOLEAN laundry
        BOOLEAN security
        VARCHAR owner_name
        VARCHAR owner_phone
    }
    application {
        BIGINT id PK
        BIGINT property_id FK
        BIGINT tenant_id FK
        VARCHAR status
        VARCHAR applicant_phone
        VARCHAR message
        DATE move_in_date
        DATETIME applied_at
    }
    agreement {
        BIGINT id PK
        BIGINT application_id FK, UK
        BIGINT property_id FK
        BIGINT tenant_id FK
        BIGINT owner_id FK
        DATE start_date
        DATE end_date
        DOUBLE monthly_rent
        VARCHAR status
    }
    message {
        BIGINT id PK
        BIGINT sender_id FK
        BIGINT receiver_id FK
        BIGINT property_id FK
        LONGTEXT content
        DATETIME sent_at
        BOOLEAN is_read
    }
    notification {
        BIGINT id PK
        BIGINT user_id FK
        VARCHAR title
        VARCHAR body
        BOOLEAN is_read
        DATETIME created_at
    }
    system_setting {
        BIGINT id PK
        VARCHAR setting_key UK
        TEXT setting_value
        VARCHAR description
        DATETIME updated_at
    }
    audit_log {
        BIGINT id PK
        BIGINT actor_id
        VARCHAR action
        VARCHAR entity_type
        BIGINT entity_id
        TEXT details
        DATETIME timestamp
        VARCHAR ip_address
    }
    otp_verification {
        BIGINT id PK
        VARCHAR email
        VARCHAR otp_hash
        DATETIME created_at
        DATETIME expires_at
        INT attempts
        BOOLEAN used
        VARCHAR purpose
    }
    password_reset_token {
        BIGINT id PK
        VARCHAR email
        VARCHAR token_hash UK
        DATETIME created_at
        DATETIME expires_at
        BOOLEAN used
    }

    user ||--o{ property : owns
    property ||--o{ property_facility : has
    property ||--o{ property_custom_field : has
    property ||--o{ property_image : contains
    university ||--o{ student_accommodation : near
    property ||--o{ application : receives
    user ||--o{ application : submits
    application o|--o| agreement : may_generate
    property ||--o{ agreement : concerns
    user ||--o{ agreement : tenant
    user ||--o{ agreement : owner
    user ||--o{ message : sends
    user ||--o{ message : receives
    property o|--o{ message : context
    user ||--o{ notification : receives
```

`property_facility` has composite primary key `(property_id, facility)`, `property_custom_field` has `(property_id, field_name)`, and `agreement.application_id` is unique. The local schema includes the entity-mapped `application` fields, `property.rejection_reason`, and `user.token_version`, as well as both OTP tables. `audit_log.actor_id`, OTP email, and reset-token email remain scalar values with no declared user foreign keys. No production schema or data was queried or changed. TiDB Cloud credentials remain server-side; use the TiDB-provided hostname with `sslMode=VERIFY_IDENTITY` so MySQL Connector/J uses TLS and validates the server identity. Do not disable certificate checks or place credentials in source control. For safe production rollout, use the read-only metadata queries and reviewed migration procedure in [backend/README.md](backend/README.md#production-schema-safety).

---

# 📧 Email & OTP

WayHome includes email-based verification for authentication flows and password-reset notifications.

The email service is integrated with **Brevo** and is used for OTP delivery.

```text
User enters email
       ↓
Backend generates OTP
       ↓
Email service
       ↓
OTP delivered to inbox
       ↓
User enters OTP
       ↓
Backend verifies OTP
       ↓
Authenticated session
```

---

# 🔌 API documentation

The REST API is served below `https://wayhome-64vd.onrender.com/api` in production and `http://localhost:8080/api` locally. Examples below are paths relative to `/api`:

| API area | Implemented route examples |
|---|---|
| Authentication | `POST /auth/register/send-otp`, `/auth/register`, `/auth/login`, `/auth/forgot-password`, `/auth/verify-reset`, `/auth/reset-password` |
| OTP | `POST /auth/otp/send`, `/auth/otp/verify` |
| Properties | `GET /properties`, `GET /properties/{id}`, `POST /properties`, `PATCH /properties/{id}`, `PUT /properties/{id}/approve`, `PUT /properties/{id}/reject`, `DELETE /properties/{id}` |
| Student accommodation | `GET /accommodations`, `GET /accommodations/{id}`, `GET /accommodations/universities` |
| Applications | `GET /applications`, `POST /applications`, `PUT /applications/{id}/status` |
| Agreements | `GET /agreements`, `POST /agreements`, `GET /agreements/{id}`, `GET /agreements/history/me`, `PUT /agreements/{id}/status` |
| Messaging and notifications | `/messages`, `/notifications` |
| Users, tenant, admin, settings, analytics, audit | `/users`, `/tenant`, `/admin`, `/admin/settings`, `/analytics`, `/audit-logs` |
| Health | `GET /health` |

These are route examples, not an exhaustive contract. See the controller classes in `backend/src/main/java/com/wayhome/controller/` for the current methods, authentication requirements, validation, and response behavior. Protected operations require JWT authentication and backend authorization; frontend route guards are not the security boundary. The repository does not currently include an OpenAPI/Swagger specification.

---

# 🚀 Deployment architecture

The browser loads the React frontend from Vercel and makes HTTPS REST requests to the Spring Boot API on Render. The backend connects to TiDB Cloud over JDBC/TLS and uses Brevo's email API for transactional email and OTP delivery.

```text
User
  │ HTTPS
  ▼
React 18 + Vite frontend (Vercel)
  │ HTTPS REST API (/api)
  ▼
Spring Boot 3.2.5 / Java 17 backend (Render)
  ├── JDBC over TLS ──► TiDB Cloud Starter
  └── HTTPS API ──────► Brevo (email and OTP)
```

| Service | Address |
|---|---|
| Live frontend | [https://wayhomelive.vercel.app/](https://wayhomelive.vercel.app/) |
| Live backend | [https://wayhome-64vd.onrender.com](https://wayhome-64vd.onrender.com) |
| API base URL | [https://wayhome-64vd.onrender.com/api](https://wayhome-64vd.onrender.com/api) |
| GitHub repository | [https://github.com/danishcodepy/WayHome](https://github.com/danishcodepy/WayHome) |

Set `VITE_API_BASE_URL` as a public frontend build-time value in Vercel. Configure database credentials, JWT secret, Brevo sender settings, and `FRONTEND_URL` as server-side environment variables in Render. Secrets must never be embedded in the frontend bundle or repository. Existing hosting configuration was not changed.

### Production Checklist

- [ ] Production environment variables configured
- [ ] Database connection verified
- [ ] CORS configured
- [ ] JWT secret configured securely
- [ ] Email / OTP verified
- [ ] Authentication tested
- [ ] Owner listing flow tested
- [ ] Admin approval flow tested
- [ ] Rejection reason tested
- [ ] Public visibility tested
- [ ] Frontend production build tested

## 📱 Responsive design

The existing interface is designed for desktop, tablet, and mobile layouts. Evidence in the project includes responsive Tailwind styling, a dedicated mobile navigation component, adaptive property search/cards, and mobile-friendly pages. Existing screenshots provide a visual reference; the interface was not redesigned for this documentation update.

---

# 🧪 Important Functional Tests

Before considering a release complete, verify:

### Authentication
- [ ] Register
- [ ] Login
- [ ] OTP email
- [ ] OTP verification
- [ ] Logout
- [ ] Password recovery

### Property Discovery
- [ ] Search
- [ ] Filters
- [ ] Property cards
- [ ] Property details
- [ ] Map
- [ ] Favourites

### Owner
- [ ] Add property
- [ ] Upload images
- [ ] Submit listing
- [ ] View My Listings
- [ ] See `PENDING`
- [ ] See `APPROVED`
- [ ] See `REJECTED`
- [ ] See rejection reason

### Admin
- [ ] Login as Admin
- [ ] View pending properties
- [ ] Approve property
- [ ] Reject property
- [ ] Add rejection reason
- [ ] Verify approved listing becomes public

---

# 📚 Project Documentation

Additional project documentation is available in the repository:

| File | Purpose |
|---|---|
| [PRD.md](PRD.md) | Product requirements |
| [Architecture.md](Architecture.md) | Technical architecture and deployment/database design |
| [Design.md](Design.md) | Design system and UI direction |
| [Rules.md](Rules.md) | Project rules |
| [Task.md](Task.md) | Development tasks |
| [REVIEW_2.md](REVIEW_2.md) | College Review 2 evidence |

---

# 🎯 What Makes WayHome Different?

WayHome is designed as more than a basic property listing website.

It connects the complete journey:

```text
DISCOVER
   ↓
SEARCH
   ↓
COMPARE
   ↓
APPLY
   ↓
COMMUNICATE
   ↓
MANAGE
   ↓
ADMIN REVIEW
   ↓
PUBLISH
```

The platform combines **property discovery, student accommodation, role-based authentication, owner listing management, applications, communication and admin-controlled verification** into one full-stack application.

---

## 🌐 Live project and repository

- **Frontend:** [https://wayhomelive.vercel.app/](https://wayhomelive.vercel.app/)
- **Backend:** [https://wayhome-64vd.onrender.com](https://wayhome-64vd.onrender.com)
- **API base URL:** [https://wayhome-64vd.onrender.com/api](https://wayhome-64vd.onrender.com/api)
- **GitHub:** [https://github.com/danishcodepy/WayHome](https://github.com/danishcodepy/WayHome)

## ✅ Automated verification

Commands executed during this documentation review:

| Check | Result |
|---|---|
| Frontend unit tests (`npm test`) | Passed: 9 tests, 0 failures |
| Backend tests (`cd backend; mvn test`) | Passed: 19 tests, 0 failures, 0 errors, 0 skipped. The build targets Java 17 and ran locally on JDK 26. |
| Frontend production build (`cd frontend; npm run build`) | Passed after restoring dependencies from the lockfile: Vite transformed 2,039 modules and built the production bundle. |
| Dependency install audit | `npm ci` reported 5 advisories (3 moderate, 2 high); package remediation was outside this documentation update. |

These are local automated checks only. A live deployment check, production database write, browser-based visual test, and physical-device responsiveness test were not performed during this documentation review.

# 🌐 Live Project

<p align="center">
  <a href="https://wayhomelive.vercel.app/">
    <strong>🚀 Open WayHome</strong>
  </a>
</p>

---

