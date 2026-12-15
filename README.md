# 🐾 PetCareSystem

[![Build and test](https://github.com/ssaimonas09/pet-care-system/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ssaimonas09/pet-care-system/actions/workflows/ci.yml)

**Multi-platform pet care booking, workforce scheduling, and service execution system** built with **Java 21**, **JavaFX + Hibernate/JPA**, **Spring Boot 3 REST API**, **Android**, and **MariaDB / MySQL**.

Designed as a complete 4-tier architecture where pet care companies and administrators operate through a desktop management suite, while pet owners and caregivers interact via a dedicated Android mobile app backed by a shared relational database and token-authenticated REST API.

## Android APK

[**Download PetCareSystem for Android**](https://github.com/ssaimonas09/pet-care-system/releases/download/v1.0/PetCareSystem-Android.apk)

This debug build runs on Android 11 or later. To sign in, start the [PetCareSystem REST API](#3-run-the-spring-boot-rest-api) and enter its URL in the app's server settings.

---

## Demo

Follow an Android dog-walking booking from service search to the completed care report.

![PetCareSystem demo showing service search, booking, and the final care report](docs/demo/petcare-demo.gif)

[Download the MP4 (33 seconds)](docs/demo/petcare-demo.mp4?raw=true)

---

## ✨ Key Highlights

- **4-Tier Full-Stack Architecture:** JavaFX desktop admin/owner portal (`src/`), Spring Boot 3 REST API (`rest-api/`), Android mobile application (`android-app/`), and normalized MariaDB/MySQL schema (`database/`).
- **Role-Based Access Control (RBAC):** Strict separation of `ADMIN`, `COMPANY_OWNER`, `EMPLOYEE`, and `CLIENT` permissions across both desktop and mobile tiers (desktop-only roles are blocked from mobile login).
- **End-to-End Booking & Care Execution:** Multi-criteria service search (price, species, size, duration, rating, Haversine distance, real-time slot availability), conflict-free reservation booking against work schedules & time-off blocks, in-app messaging with unread tracking, care logs with photo uploads, incident reporting, and bidirectional ratings/reviews.
- **Security & Data Integrity:** PBKDF2 password hashing, database-backed session tokens, password-free Android `SessionManager` (`SharedPreferences` + Gson), HTTPS / local-network-only cleartext policy, and SQL integrity constraints.
- **Automated Verification:** Unit tests across desktop & Android, Spring Boot REST API integration tests, and live Android instrumentation tests verifying UI validation and MariaDB persistence end-to-end.

---

## 📱 Android App Showcase

Redesigned with a custom **Botanical Emerald & Sage** visual design system, custom adaptive paw launcher icon, edge-to-edge WindowInsets support, `SessionManager` persistence, and `CompanyAdapter` + `ListView` company browsing.

| Login & Server Settings | Client Dashboard | Companies (`CompanyAdapter`) | Company Profile & Services | Care Report & Incidents |
| :---: | :---: | :---: | :---: | :---: |
| ![Android Login](docs/screenshots/android-login.png) | ![Android Home](docs/screenshots/android-home.png) | ![Android Companies](docs/screenshots/android-companies.png) | ![Android Services](docs/screenshots/android-services.png) | ![Android Care Report](docs/screenshots/android-care-report.png) |

### Desktop Management Portal (JavaFX)

| Reservations Management | Care Logs & Public Comments Moderation |
| :---: | :---: |
| ![Desktop Reservations](docs/report-assets/desktop-reservations.png) | ![Desktop Care and Comments](docs/report-assets/desktop-care-comments.png) |

---

## 🏗️ System Architecture & Data Model

### Multi-Module Architecture

![System Architecture](docs/architecture.png)

### Relational Database Schema (ER Diagram)

![Domain ER Diagram](docs/domain-er.png)

### Module Layout

```text
PetCareSystem/
├── src/                # JavaFX Desktop App (ADMIN & COMPANY_OWNER) + Hibernate/JPA
├── rest-api/           # Spring Boot 3 REST API (shared JPA entities, Bearer auth, uploads)
├── android-app/        # Native Android App (CLIENT & EMPLOYEE, Gradle / Java)
├── database/           # SQL schema, REST extension & integrity constraint migrations
└── docs/               # Architecture/ER/Class/Navigation diagrams, report & screenshots
```

---

## 📋 Functional Capabilities (Requirements 1–13)

| # | Domain Capability | Platform |
|---|---|---|
| 1–2 | Role-based authentication, registration & company registration (`ADMIN`, `COMPANY_OWNER`, `EMPLOYEE`, `CLIENT`) | JavaFX, REST API, Android |
| 3 | Pet profiles CRUD (species, breed, size, description) | Android, REST API |
| 4 | Service catalog management with pricing, duration, species/size rules & coordinates | JavaFX, REST API |
| 5 | Full Administrator CRUD over users, companies, pets, services, reservations, care logs, photos & comments | JavaFX (`Care and comments` + main tabs) |
| 6 | Multi-criteria service search (keyword, city, price range, species, size, duration, min rating, GPS radius, date/time availability, sorting) | Android, REST API |
| 7 | Employee work schedule, capacity, lunch breaks & vacation/time-off blocks | Android, JavaFX, REST API |
| 8 | Slot-checked reservation booking, rescheduling, confirmation, cancellation & deletion | Android, JavaFX, REST API |
| 9 | Reservation chat messages with unread indicators, read timestamps & message editing | Android, REST API |
| 10 | Bidirectional reviews & ratings (client ↔ employee/company, pet behavior rating, duplicate protection) | Android, REST API |
| 11 | Care execution lifecycle (`CONFIRMED → IN_PROGRESS → COMPLETED`), walk distance, feeding log, photo upload/preview & incident reports | Android, REST API, JavaFX |
| 12 | Threaded public company comments & Q&A with soft-delete moderation preserving reply trees | Android, REST API, JavaFX |
| 13 | Data integrity constraints, session management (`SessionManager`), audit-friendly status transitions & automated tests | MariaDB, REST API, Android, JavaFX |

---

## 🚀 Getting Started

### Prerequisites

- **JDK 21** (`java -version` should report 21; Maven Wrapper `./mvnw` is included)
- **MariaDB / MySQL** running on `localhost:3306` (default DB: `pet_care_coursework`, user: `root`, empty password — configurable in [`persistence.xml`](src/main/resources/META-INF/persistence.xml) and [`rest-api/src/main/resources/application.properties`](rest-api/src/main/resources/application.properties))
- **Android Studio / Android SDK** (optional, to run the Android module)

### 1. Start MariaDB & Initialize Schema

**macOS (XAMPP):**

```bash
sudo /Applications/XAMPP/xamppfiles/xampp startmysql
sudo /Applications/XAMPP/xamppfiles/xampp status
```

**Windows (XAMPP):** Start **MySQL** in XAMPP Control Panel (or run `& "C:\xampp\mysql_start.bat"`).

For a **fresh empty database**, import the SQL scripts in order:
1. [`database/schema.sql`](database/schema.sql)
2. [`database/rest-api-extension.sql`](database/rest-api-extension.sql)
3. [`database/requirements-integrity.sql`](database/requirements-integrity.sql)

For an installation that already uses the REST extension, rerun `database/requirements-integrity.sql` to enable individual caregiver discussions and shifts ending at midnight. Existing company discussions keep their parent links.

> If upgrading an older schema, skip `schema.sql` and run `add-service-user-key.sql` → `add-id-counters.sql` → `rest-api-extension.sql` → `requirements-integrity.sql`.

### 2. Run the JavaFX Desktop Application

```bash
# macOS / Linux
./mvnw clean javafx:run

# Windows PowerShell
.\mvnw.cmd clean javafx:run
```

On an empty database, click **Create first administrator** on the login screen to initialize the first `ADMIN` account.

### 3. Run the Spring Boot REST API

```bash
./mvnw -f rest-api/pom.xml spring-boot:run
```

The API listens on `http://localhost:8080`. See [`rest-api/README.md`](rest-api/README.md) for endpoint details.

### 4. Run the Android Mobile Application

```bash
cd android-app
./gradlew installDebug
```

In the Android Emulator, use `http://10.0.2.2:8080` as the server URL (pre-configured by default). On a physical device on the same LAN, use your host's local IP or HTTPS endpoint. See [`android-app/README.md`](android-app/README.md) for more details.

---

## 🧪 Running Tests

GitHub Actions runs the desktop unit tests, REST API tests against a fresh MariaDB instance, and the Android unit tests and debug build on pushes and pull requests to `main`. To reproduce the REST API checks locally, use a disposable database initialized with the schema, migrations, and [`ci-fixtures.sql`](.github/ci-fixtures.sql).

```bash
# JavaFX desktop & persistence unit tests
./mvnw test

# Spring Boot REST API tests
./mvnw -f rest-api/pom.xml test

# Android JVM unit tests (URL security, mobile role policy, Company/User/SessionManager)
cd android-app && ./gradlew testDebugUnitTest

# Android end-to-end UI + REST + MariaDB instrumentation tests (requires running emulator & REST API)
cd android-app && ./gradlew connectedDebugAndroidTest
```

---

## 📄 Documentation & Reports

- [Coursework Report (PDF)](docs/PetCareSystem_kursinio_ataskaita_atnaujinta.pdf) & [DOCX](docs/PetCareSystem_kursinio_ataskaita_atnaujinta.docx)
- [Requirements Checklist & Verification Boundaries](docs/coursework-requirements.md)
- [Class Diagram](docs/class-diagram.png) & [Android Navigation Map](docs/android-navigation.png)
- [REST API Guide](rest-api/README.md) & [Android App Guide](android-app/README.md)
