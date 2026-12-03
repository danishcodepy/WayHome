# College Review 2 — WayHome

This evidence summary maps the requested Review 2 topics to the current repository. It documents implementation artifacts, not individual team contributions or an external review score.

## Evidence matrix

| Review area | Repository evidence | What it demonstrates |
|---|---|---|
| Project planning and structure | [PRD.md](PRD.md), [Task.md](Task.md), [Rules.md](Rules.md), [Architecture.md](Architecture.md), `frontend/src/`, `backend/src/main/java/com/wayhome/` | Product scope, role-oriented workflows, engineering constraints, architecture, and separation of UI pages/components/services from backend controllers/services/repositories/models. |
| Database design | [backend/src/main/resources/schema.sql](backend/src/main/resources/schema.sql), [backend/src/main/java/com/wayhome/model/](backend/src/main/java/com/wayhome/model/), [Architecture.md](Architecture.md), [in-app ER diagram](frontend/src/pages/ERDiagram.jsx) | MySQL-compatible relational model, primary keys, foreign keys, collection tables, and JPA entity mappings. The SQL now includes the 13 requested core tables plus `otp_verification` and `password_reset_token`, with entity-mapped columns. |
| Database connectivity | [backend/src/main/resources/application.properties](backend/src/main/resources/application.properties), [backend/.env.example](backend/.env.example), [backend/pom.xml](backend/pom.xml) | Environment-based JDBC configuration, MySQL Connector/J, Spring Data JPA/Hibernate, and an example TiDB Cloud endpoint configured for TLS identity verification. No real credentials are documented. |
| UI/UX design principles | [Design.md](Design.md), `frontend/src/components/`, `frontend/src/pages/`, `frontend/src/context/` | Shared components, role-specific flows, loading/empty/error states, keyboard/accessibility expectations, and consistency with WayHome's existing visual language. |
| Interface aesthetics | [docs/assets/home-page.png](docs/assets/home-page.png), [docs/assets/property-discovery-map.png](docs/assets/property-discovery-map.png), [docs/assets/property-cards.png](docs/assets/property-cards.png), [Design.md](Design.md) | Existing visual examples and documented brand, color, typography, spacing, and card hierarchy. The interface was not redesigned for this documentation work. |
| Desktop and mobile responsiveness | `frontend/src/components/MobileNav.jsx`, `frontend/src/components/`, `frontend/src/pages/`, `frontend/src/index.css`, [frontend/tailwind.config.js](frontend/tailwind.config.js) | Mobile navigation and responsive layout/styling code are part of the current application. Automated build success does not replace manual viewport/device testing. |
| Code quality and testing | `frontend/src/services/`, `frontend/src/utils/`, `backend/src/main/java/com/wayhome/`, `frontend/src/utils/*.test.js`, `backend/src/test/java/` | Frontend service/utility modules and backend controller/service/repository/model layering. Frontend tests exercise price formatting, property/accommodation filters, and sorting; backend tests cover auth response disclosure, JWT/config validation, password-reset OTP/token security, and JWT-only security configuration. |
| Innovation and additional effort | `frontend/src/pages/StudentFinder.jsx`, `backend/src/main/java/com/wayhome/model/StudentAccommodation.java`, `frontend/src/pages/Compare.jsx`, `backend/src/main/java/com/wayhome/controller/PropertyController.java` | Student accommodation discovery, comparison workflows, extensible listing details, and moderated property publication are additional capabilities alongside property search and management. |

## Dependency audit and remediation

The initial `npm audit` scan found five vulnerable package entries (two high and three moderate):

| Dependency | Initial version | Finding | Action |
|---|---:|---|---|
| Vite | 5.4.21 | High: multiple Vite advisories (including GHSA-587h-7wmj-h5pm); Vite's affected range included versions through 6.4.3 | Upgraded to Vite 6.4.6, compatible with the existing `@vitejs/plugin-react` 4 peer range. |
| React Router | 6.30.6 | High: multiple `react-router` advisories (including GHSA-wrjc-x8rr-h8h6 and GHSA-x8j4-g9rr-8j87); `react-router-dom` also had a moderate finding | Upgraded `react-router-dom` to 7.18.7. This is a major-version upgrade; existing declarative routing APIs were preserved, and the production build passes. Node.js minimum is now 20. |
| `postcss-selector-parser` | 6.1.4 | Moderate: GHSA-rj75-hqrm-r3gf | Patched transitively by non-forced `npm audit fix`. |
| esbuild | 0.21.5 | Moderate: GHSA-67mh-4wv8-2f99 | Patched transitively with the Vite upgrade. |

After these targeted updates and non-forced `npm audit fix`, `npm audit` reported **0 vulnerabilities** across the resolved npm graph. The GitHub Security Advisories scan also found no known CVEs in the four updated packages checked (Vite, React Router DOM, `postcss-selector-parser`, and esbuild). No `--force` upgrade was used. The React Router major upgrade is a compatibility risk beyond what the current unit tests cover.

## Database consistency review

The local schema covers **15 tables**: the 13 requested core application tables, `otp_verification`, and `password_reset_token`. The two property collection tables (`property_facility`, `property_custom_field`) are JPA collection mappings, not standalone entity classes. The local SQL includes the reset-token table, `application.applicant_phone`, `application.message`, `application.move_in_date`, `property.rejection_reason`, and `user.token_version`.

Column widths and TEXT/LONGTEXT definitions were aligned with entity mappings where they differed. OTP and reset-token indexes and uniqueness are represented. Foreign keys are only declared for mapped relationships; `audit_log.actor_id`, OTP email, and reset-token email intentionally have no user FK. The reset-token entity declares uniqueness on its token column and as a named unique index; the SQL uses one unique index to provide the same constraint without redundant indexes.

The SQL file explicitly warns it is for local/development use only. No production TiDB connection, query, or write was made. Existing SQL `ON DELETE` actions remain schema-level rules and are not represented as JPA cascade annotations; schemas generated by Hibernate alone may differ in delete behavior. `JPA_DDL_AUTO` defaults to non-mutating `none`; local development may explicitly use `update`, and production must use non-mutating `validate` after schema verification/migration. Read-only TiDB metadata queries and a gated migration sequence are in [backend/README.md](backend/README.md#production-schema-safety). Render settings and the live schema remain unverified, so production deployment is still blocked on operator verification.

Password reset now returns the same generic response for unknown, blocked, and cooldown-limited accounts, including email-delivery failure. Failed OTP attempts and successful OTP consumption use conditional atomic repository updates; reset password updates increment the user's `token_version` in the same database statement so previously issued JWTs are rejected. The rate limiter ignores forwarded headers unless the immediate peer is explicitly configured as trusted, caps process-local counters at 4,096, and expires counters at the one-minute window. It remains per-process and resets on restart; no distributed infrastructure was added.

## Render warning review

Render logs and service settings were not available during this local audit; these are repository-based assessments, not production log diagnoses:

| Warning | Assessment and action |
|---|---|
| HikariCP stale connections | No pool timeout was changed without exact validation errors, TiDB Cloud connection limits, or Render logs. Investigate the close/validation cause before tuning `maxLifetime` or keepalive. |
| Broken pipe | Often indicates a client/proxy closed the socket before response completion. No broad catch/retry was added; inspect request duration and disconnect timing before changing application behavior. |
| Slow Spring Boot startup | Demo seed data previously defaulted on and can bulk-save records. The default is now `SEED_DEMO_DATA=false`; local demo seeding remains available by explicitly setting it `true`. A Render cold-start measurement was unavailable. |
| Generated Spring Security password | Excluded Spring Boot's fallback `UserDetailsService` auto-configuration and explicitly disabled HTTP Basic/form login. Custom auth endpoints and the JWT filter remain in use; a test checks that no generated service exists and protected admin endpoints require JWT. |
| Open-in-view | Left enabled: controllers return JPA entities directly, so disabling the persistence context during response serialization without broader DTO/integration coverage could break lazy-loaded fields. |
| Explicit MySQLDialect warning | Removed the explicit dialect so Hibernate can detect it from JDBC metadata. |

## Responsive browser verification

The live frontend was checked on `/`, `/properties`, and `/student-housing` at 375px, 768px, 1024px, and 1440px widths. All 12 route/viewport checks loaded without navigation errors, rendered one `<main>`, and reported no horizontal overflow (`scrollWidth` was 15px less than `innerWidth`, matching the browser's vertical scrollbar). This is a smoke check of deployed routes, not a physical-device test or verification of un-deployed local changes.

## Existing worktree changes and asset deletions

The worktree was dirty before this audit. `docs/assets/WayHome-Landingpage.gif` and `docs/assets/wayhome-animation.gif` were already deleted; they were not restored or deleted by this work. The existing PNG screenshots remain. Pre-existing `.agents/`, `skills-lock.json`, backend auth/JWT/email/password-reset changes and tests, frontend password-reset/property-data/test changes, and `.gitignore`/`pom.xml` modifications were left in place and not staged. Git status cannot establish their original intent or authorship; review them separately before submission.

## Automated checks run for this review

| Command | Result |
|---|---|
| `npm audit` (frontend) | **Passed:** 0 vulnerabilities after upgrades. |
| GitHub Security Advisories scan | **Passed:** no known CVEs found in the four remediated dependency coordinates checked. |
| `npm --prefix frontend test` | **Passed:** 9 tests, 0 failures. |
| `mvn test` (from `backend/`) | **Passed after targeted hardening:** 27 tests, 0 failures, 0 errors, 0 skipped. Includes concurrent OTP attempt/consume tests, JWT invalidation, and rate-limit trust/bounds regressions. |
| `npm --prefix frontend run build` | **Passed:** Vite 6.4.6 transformed 2,045 modules and produced the production bundle. |
| `mvn package` (from `backend/`) | **Passed:** reran all 27 tests and created the Spring Boot executable JAR. |
| `typescript_validate_runtime` (standalone) | **Passed:** production build, test command exit code, and local home-route HTTP probe (3 assertions). Its test-count parser reported `unknown/0`; the direct npm test output above is the count evidence. |
| `git diff --check` | **Passed:** no whitespace errors. |

## Verification limits

- The automated checks above were executed locally; they do not prove all product requirements or production workflows.
- No production database was changed or queried.
- The responsive browser smoke checks were against the deployed site, not this local worktree; no physical-device, local-build browser, or end-to-end authentication test was performed.
- The local React Router v7 code builds and the standalone runtime plan confirms `/` responds successfully, but login/logout, protected-route redirection, role-based dashboards, and password recovery were not browser-tested. The pinned isolated Playwright toolchain was absent and installation was not approved; these local authentication flows remain manual verification requirements.
- Local links in the application Markdown documentation resolved. The workspace-wide link scan also found seven unresolved relative links in the pre-existing, untracked `.agents/skills/gravitas/` reference files; these are outside the application documentation and were left unchanged.
- Do not infer named team members or contributions from these files; none are recorded here.
