# CampusConnect (v1.0.0) — Presentation & Live Demo Script

**Project Title:** CampusConnect: A Unified College Club Management and Activity Coordination System  
**Package ID:** `app.campus.connect` (`v1.0.0`, `versionCode: 1`)  
**Presenter:** Ayush Raj (`@Ayushraaj19`)  
**Estimated Duration:** 6–8 Minutes (Slides + Live Android App Walkthrough)

---

## Part 1: Slide-by-Slide Presentation Script

### Slide 1 — Title & Overview
> "Good morning everyone. Today I am presenting **CampusConnect**, a unified college club management and activity coordination system built for Android (`app.campus.connect`, version `1.0.0`). It brings together students, club coordinators, and campus administrators inside a clean light white-pink Material 3 app powered by Kotlin, Jetpack Compose, Firebase Authentication, and Cloud Firestore."

### Slide 2 — Problem Statement
> "In most colleges, club management across Tech, Music, Sports, Robotics, Arts, Literary, and Community societies is scattered across messaging groups and spreadsheets. Students miss events, coordinators lose track of tasks and seat limits, and campus admins lack a single place to approve clubs, members, and schedules."

### Slide 3 — Rich Content & Categories
> "CampusConnect ships with dedicated visual photography across all 7 campus categories—including Music, Sports, Robotics, Literary, Community, Tech, and Arts—plus 6 starter campus members, 21 scheduled events, and 14 club coordination tasks spanning Coming Soon, In Process, Completed, and Rejected statuses."

### Slide 4 — Architecture & Portable Middleware
> "Under the hood, the app uses an MVVM + Repository architecture paired with a centralized `FirebaseMiddleware.kt` file. That middleware holds our Firebase project ID, database ID, admin email, Web Client ID fallback, and SHA fingerprints in one well-commented place so any teammate or GitHub CI runner can build or point to a new Firebase project cleanly."

### Slide 5 — Manual Sign-In / Sign-Up + OR Sync with Google
> "On startup, CampusConnect offers a clean manual Email and Password Sign-In / Sign-Up screen with empty fields and no pre-filled credentials or autofill shortcuts, alongside an `OR` **Sync with Google** button powered by Jetpack Credential Manager. First-time users complete Student Sign-Up before accessing the campus workspace."

### Slide 6 — 5-Tab Campus Admin Console
> "Signed in with our primary administrator account (`ds0617773@gmail.com`) or a delegated co-admin, the app unlocks a 5-tab **Admin Console**: Clubs, Events, Tasks, Users, and Notices. From here, admins can verify/suspend clubs, update any event or task between Coming Soon, In Process, Completed, and Rejected, approve or reject members without ever exposing passwords, and broadcast official campus notices."

### Slide 7 — Zero-Trust Security Model
> "Security is enforced server-side in `firestore.rules`. Passwords are never stored in Firestore or displayed in the app. Student profiles and personal checklists stay private to the owner UID, joins and RSVPs use atomic transactions, and admin mutations check `isAdmin()` on Firestore."

### Slide 8 — GitHub CI/CD & Conclusion
> "Our GitHub Actions pipeline (`.github/workflows/android-ci.yml`) resolves Android SDK licenses directly, ensures `.env` and `debug.keystore` exist, compiles Kotlin, runs unit tests, and packages `CampusConnect-v1.0.0.apk`. The APK, report, presentation, and script are all ready inside `public/`."

---

## Part 2: Live App Walkthrough Script (3–4 Minutes)

### Step 1: Authentication & Student Sign-Up (30s)
1. Launch **CampusConnect** (`app.campus.connect`) to display the light white-pink Sign-In / Sign-Up screen.
2. Enter Email & Password manually (or toggle to Sign Up), OR tap **Sync with Google**.
3. On first login, fill out the **Complete Student Sign-Up** form and submit.

### Step 2: Discover All 7 Club Categories (45s)
1. Show the **Official Campus Notices** strip and category filter chips (`Tech`, `Music`, `Sports`, `Robotics`, `Arts`, `Literary`, `Community`).
2. Highlight the custom category photography on every club card and open a club detail sheet to show member count updates.

### Step 3: Events & Club Tasks Across All Statuses (45s)
1. Switch to **Events** — filter by category (`Music`, `Sports`, etc.) or status (`Coming Soon`, `In Process`, `Completed`, `Rejected`) and tap **Reserve Seat**.
2. Switch to **My Clubs** — browse Joined Societies, **Club Coordination Tasks** across categories, create a new club task, and toggle personal checklist items.

### Step 4: 5-Tab Campus Admin Console (60s)
1. Open the **Admin** tab when logged in as **`ds0617773@gmail.com`**:
   - **Clubs Tab:** Verify/Unverify or toggle Active / Suspended / Rejected.
   - **Events Tab:** Update any event card's status chip (`Coming Soon`, `In Process`, `Completed`, `Rejected`).
   - **Tasks Tab:** Create a new category task or change task statuses live.
   - **Users Tab:** Inspect the 6+ campus members (confirming zero passwords shown), update member statuses (`Active`, `Pending`, `Rejected`), or delegate a Co-Admin by UID.
   - **Notices Tab:** Broadcast an official notice and confirm it appears immediately on Discover.
