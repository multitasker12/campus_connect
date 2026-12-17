# CampusConnect

**A Unified College Club Management and Activity Coordination System**  
Maintained by **Ayush Raj (`@Ayushraaj19`)**

- **Application ID:** `app.campus.connect`
- **Version:** `1.0.0` (`versionCode = 1`)
- **UI Theme:** Light White-to-Soft-Pink Material 3 Gradient
- **Stack:** Kotlin, Jetpack Compose (Material 3), Firebase Authentication (Email/Password + Credential Manager Google Sign-In), Cloud Firestore
- **Primary Admin Email:** `ds0617773@gmail.com`

---

## Core Features

1. **Manual Sign-In / Sign-Up + OR Sync with Google:** Clean, empty manual Email & Password authentication screen (no pre-filled IDs/passwords, no autofill buttons) paired with an `OR` `Sync with Google` button via Jetpack `CredentialManager`.
2. **All 7 Campus Categories with Custom Artwork:** `Tech`, `Music`, `Sports`, `Robotics`, `Arts`, `Literary`, and `Community` clubs, each paired with high-resolution category photography.
3. **21 Events & 14 Category Tasks + 6 Starter Members:** Pre-seeded student roster (no passwords stored or displayed), 3 events per category, and 2 club tasks per category covering `Coming Soon`, `In Process`, `Completed`, and `Rejected` statuses.
4. **Full 5-Tab Campus Admin Console:** Real-time governance for `ds0617773@gmail.com` and delegated co-admins across **Clubs**, **Events**, **Tasks**, **Users**, and **Notices**.
5. **Centralized Middleware (`FirebaseMiddleware.kt`):** All Firebase parameters (`ADMIN_EMAIL`, `FIREBASE_PROJECT_ID`, `FIRESTORE_DATABASE_ID`, `WEB_CLIENT_ID_FALLBACK`, `SHA1_DEBUG`, `SHA256_DEBUG`) are isolated in one file with dynamic `getIdentifier()` lookup so GitHub Actions CI builds cleanly across any project or friend's machine.

---

## Switching to Another Firebase Account (Middleware Guide)

Update these exact files when moving CampusConnect to another Firebase project:
1. `/app/src/main/java/com/example/data/remote/FirebaseMiddleware.kt`:
   - Line 46 (`ADMIN_EMAIL`), Line 52 (`FIREBASE_PROJECT_ID`), Line 55 (`FIREBASE_PROJECT_NUMBER`), Line 59 (`FIRESTORE_DATABASE_ID`), Line 64 (`WEB_CLIENT_ID_FALLBACK`), Lines 68-71 (`SHA1_DEBUG`, `SHA256_DEBUG`)
2. `/app/google-services.json` — Replace with the `google-services.json` downloaded from your Firebase Console.
3. `/app/src/main/res/values/firebase_applet_config.xml` — Line 3 (`firestore_database_id`, set to `(default)` or your named database ID).
4. `/firestore.rules` — Line 22 (`request.auth.token.email == '...'`), then deploy with `firebase deploy --only firestore:rules`.
5. **Firebase Console -> Authentication -> Sign-in method:** Enable **Email/Password** and **Google**, and create your admin account (`ds0617773@gmail.com`).

---

## Project Deliverables (`public/`)

- `public/CampusConnect-v1.0.0.apk` — Installable Android Debug APK
- `public/CampusConnect_Project_Report.md` — Full project documentation & database architecture
- `public/CampusConnect_Presentation.html` — Interactive 9-slide presentation deck
- `public/CampusConnect_Demo_Script.md` — Speaker & live walkthrough script
