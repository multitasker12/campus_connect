# CampusConnect: A Unified College Club Management and Activity Coordination System

**Author:** Ayush Raj (`GitHub: @Ayushraaj19`)  
**Application ID (Package):** `app.campus.connect`  
**Version:** `1.0.0` (`versionCode: 1`)  
**Platform:** Android (Kotlin, Jetpack Compose, Material Design 3 — Light White-Pink Gradient Theme)  
**Backend:** Firebase Authentication (Email/Password + Credential Manager Google Sign-In) & Cloud Firestore  
**Primary Campus Admin:** `ds0617773@gmail.com`  

---

## 1. Abstract

CampusConnect is a mobile-first college club management and activity coordination system built to replace fragmented campus messaging groups, static notice boards, and manual spreadsheets. Designed around real verified student identities, the application connects students, club coordinators, and campus administrators inside a unified real-time Android experience.

Version `1.0.0` (`app.campus.connect`) delivers clean manual Email/Password Sign-In and Sign-Up alongside `OR` **Sync with Google** authentication, structured student registration onboarding, a richly illustrated 7-category club directory (`Tech`, `Music`, `Sports`, `Robotics`, `Arts`, `Literary`, `Community`), 21 starter campus events, 14 category club tasks, 6 pre-registered campus members (with zero passwords stored or exposed), campus-wide official notice broadcasting, and a full 5-tab **Campus Admin Console**.

---

## 2. Problem Statement

College campuses operate dozens of technical, music, sports, robotics, arts, literary, and community societies simultaneously, leading to recurring operational gaps:
1. **Fragmented Club Discovery:** New and returning students struggle to locate active societies, schedules, venues, and official groups in one place.
2. **Unverified Sign-Ups:** Informal forms allow duplicate entries, unverified emails, and inconsistent attendance rosters.
3. **Manual Event & Task Lifecycle Tracking:** Tracking seat capacities and status transitions (`Coming Soon`, `In Process`, `Completed`, `Rejected`) across chat threads causes overbooking and missed deliverables.
4. **Lack of Administrative Governance:** Campus authorities lack a central mobile console to verify clubs, moderate member/user statuses, manage club tasks, override event states, and broadcast official notices.

---

## 3. System Objectives

- **Dual Authentication & Student Sign-Up:** Provide clean manual Email & Password Sign-In / Sign-Up forms (empty inputs, no pre-filled credentials) plus `OR` **Sync with Google** via Jetpack `CredentialManager`.
- **7-Category Visual Club Directory:** Showcase dedicated photography for `Tech`, `Music`, `Sports`, `Robotics`, `Arts`, `Literary`, and `Community` clubs with verified badges and atomic join/leave counts.
- **Events & Club Tasks Lifecycle:** Coordinate 21 category events and 14 club tasks spanning `Coming Soon` (`coming_soon`), `In Process` (`in_progress`), `Completed` (`completed`), and `Rejected` (`rejected`).
- **5-Tab Campus Admin Console:** Provide `ds0617773@gmail.com` (and delegated co-admins) with live governance over **Clubs**, **Events**, **Tasks**, **Users** (member roster), and **Notices**.
- **Portable Middleware Architecture:** Centralize Firebase configuration, SHA fingerprints, and dynamic `getIdentifier()` Web Client ID resolution inside `FirebaseMiddleware.kt` for effortless portability and reliable GitHub Actions CI builds.

---

## 4. System Architecture

CampusConnect follows a modular **MVVM + Repository** architecture using Kotlin Coroutines and `StateFlow`:

- **Presentation Layer (`ui/screens`, `ui/theme`, `MainActivity.kt`):**
  - Built in Jetpack Compose with Material Design 3 using a Light White-to-Soft-Pink (`#FFFFFF` -> `#FFF4F7` -> `#FCE7EF`) gradient aesthetic.
  - Adaptive navigation switches automatically between a bottom `NavigationBar` on phones and a `NavigationRail` on tablets/foldables (`>= 840.dp`).
- **Middleware Layer (`FirebaseMiddleware.kt`):**
  - Centralizes `ADMIN_EMAIL`, `FIREBASE_PROJECT_ID`, `FIRESTORE_DATABASE_ID`, `WEB_CLIENT_ID_FALLBACK`, and debug SHA-1 / SHA-256 fingerprints with dynamic `getIdentifier()` lookup so GitHub CI never fails on `default_web_client_id`.
- **State Management (`CampusViewModel.kt`):**
  - Exposes lifecycle-aware `UiState` streams for profile, clubs, events, campus tasks, campus members, notices, personal checklist, and admin delegation rosters.
- **Data Layer (`CampusRepository.kt`, `CampusModels.kt`, `AuthHelper.kt`):**
  - Executes club join/leave and event RSVP mutations inside `FirebaseFirestore.runTransaction` to prevent race conditions and count drift.

---

## 5. Database Schema & Zero-Trust Security Model

| Collection Path | Purpose | Access Control & Integrity Rules |
| :--- | :--- | :--- |
| `/users/{userId}` | Student sign-up & academic profile | Strictly owner-only (`request.auth.uid == userId`), immutable `userId`, `email`, `createdAt` |
| `/users/{userId}/tasks/{taskId}` | Personal club preparation checklist | Owner-only subcollection with priority (`low`, `medium`, `high`) |
| `/campus_members/{memberId}` | Public campus member roster (no passwords) | Authenticated read; owner edits own bio fields; `isAdmin()` moderates `active` / `pending` / `rejected` |
| `/campus_tasks/{taskId}` | Category club tasks across all 7 categories | Campus-wide authenticated read; `isAdmin()` updates `status` (`coming_soon`, `in_progress`, `completed`, `rejected`) |
| `/admins/{adminUid}` | Delegated co-admin roster | Controlled strictly by `isAdmin()` (`ds0617773@gmail.com` verified email or existing admin) |
| `/notices/{noticeId}` | Official campus-wide announcements | Campus-wide authenticated read; admin-only create, update, and delete |
| `/clubs/{clubId}` | Campus club directory | Authenticated read; atomic student join/leave; admin verify/status/delete |
| `/events/{eventId}` | Campus events & RSVP coordination | Capacity-checked RSVP transactions; admin & organizer lifecycle status control |

---

## 6. Automated GitHub Workspace CI & Build Deliverables

- **GitHub Repository Readiness (`@Ayushraaj19`):** `.github/workflows/android-ci.yml` configures pre-installed `$ANDROID_HOME` licenses directly, generates `debug.keystore` and `.env` fallbacks when absent, compiles Kotlin sources, runs unit tests, and produces `CampusConnect-v1.0.0.apk`.
- **Included `public/` Deliverables:**
  - `public/CampusConnect-v1.0.0.apk` — Installable Android Debug APK (`app.campus.connect`, v1.0.0)
  - `public/CampusConnect_Project_Report.md` — Technical project report
  - `public/CampusConnect_Presentation.html` — Interactive 9-slide presentation deck
  - `public/CampusConnect_Demo_Script.md` — Presentation speech & live walkthrough script

---

## 7. Conclusion & Future Scope

CampusConnect (`v1.0.0`) delivers a cohesive, real-time, and security-hardened platform for campus club coordination and administrative governance. Future enhancements can add QR code attendance check-in at event venues, `.ics` calendar export, and Firebase Cloud Messaging push alerts for urgent campus notices.
