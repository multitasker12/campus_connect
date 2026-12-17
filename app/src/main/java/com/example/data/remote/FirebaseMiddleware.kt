package com.example.data.remote

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore

/**
 * ============================================================================
 * FirebaseMiddleware — Centralized Firebase & Admin Configuration Middleware
 * ============================================================================
 *
 * HOW TO POINT THIS APP TO ANOTHER FIREBASE ACCOUNT / DATABASE:
 * ----------------------------------------------------------------------------
 * 1. Line 35 (ADMIN_EMAIL):
 *    Replace with your primary Campus Admin Gmail address.
 *    Also update Line 22 in /firestore.rules (`request.auth.token.email == '...'`).
 *
 * 2. Line 40 (FIREBASE_PROJECT_ID) & Line 44 (FIREBASE_PROJECT_NUMBER):
 *    Replace with your new Firebase Project ID & Project Number from:
 *    Firebase Console -> Project Settings -> General.
 *
 * 3. Line 49 (FIRESTORE_DATABASE_ID):
 *    Set to "(default)" if you created the standard Firestore database in your
 *    own Firebase Console, OR your custom database ID if using a named DB.
 *    Also update Line 3 in /app/src/main/res/values/firebase_applet_config.xml.
 *
 * 4. Line 55 (WEB_CLIENT_ID_FALLBACK):
 *    Copy the Web Client ID (client_type == 3) from your downloaded
 *    /app/google-services.json -> oauth_client -> client_id.
 *    Note: resolveWebClientId() first reads R.string.default_web_client_id
 *    dynamically via getIdentifier(), so GitHub Actions builds NEVER fail
 *    with "Unresolved reference 'default_web_client_id'".
 *
 * 5. Lines 60-61 (SHA1_DEBUG & SHA256_DEBUG):
 *    Register these signing fingerprints in:
 *    Firebase Console -> Project Settings -> Your Apps -> Android (app.campus.connect).
 *
 * 6. Config Files to Replace when switching Firebase accounts:
 *    - /app/google-services.json (download from new Firebase Console)
 *    - /app/src/main/res/values/firebase_applet_config.xml (line 3: database ID)
 *    - /firestore.rules (line 22: admin email, then run `firebase deploy --only firestore:rules`)
 *    - /app/build.gradle.kts (lines 16-20: applicationId / versionCode / versionName)
 */
object FirebaseMiddleware {

    // Line 35: Primary Admin Email (must also match firestore.rules line 22)
    const val ADMIN_EMAIL: String = "ds0617773@gmail.com"

    // Line 38: Android Application Package ID (must match app/build.gradle.kts line 16 & google-services.json)
    const val APP_PACKAGE_NAME: String = "app.campus.connect"

    // Line 41: Firebase Project ID (from Firebase Console -> Project Settings)
    const val FIREBASE_PROJECT_ID: String = "gen-lang-client-0552814991"

    // Line 44: Firebase Project Number
    const val FIREBASE_PROJECT_NUMBER: String = "625798880317"

    // Line 47-49: Cloud Firestore Database ID
    // Change to "(default)" when migrating to a standard manually created Firebase project.
    const val FIRESTORE_DATABASE_ID: String =
        "ai-studio-android-campusco-c764b74d-2efe-4f28-add2-73cf1250a61e"

    // Line 53-55: Fallback OAuth 2.0 Web Client ID (client_type = 3 in app/google-services.json)
    // Prevents compile-time Unresolved Reference errors on GitHub Actions CI.
    const val WEB_CLIENT_ID_FALLBACK: String =
        "625798880317-q3nvqja4r68qveel1a3j3269vi9gtelq.apps.googleusercontent.com"

    // Line 59-61: Debug Keystore Fingerprints registered in Firebase Console for APK builds
    const val SHA1_DEBUG: String =
        "1D:9B:57:A3:AF:42:DF:96:CB:EC:F7:D8:1A:2C:2E:42:4C:1B:2E:61"
    const val SHA256_DEBUG: String =
        "31:7F:AF:F4:55:AE:E3:D2:21:D1:88:01:73:11:09:CA:B8:E8:B3:CF:49:DE:F7:9B:FE:BF:8C:C9:76:52:E9:B6"

    /**
     * Resolves the Cloud Firestore database ID from XML resources safely,
     * falling back to [FIRESTORE_DATABASE_ID] if missing.
     */
    fun resolveDatabaseId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "firestore_database_id",
            "string",
            context.packageName
        )
        if (resId != 0) {
            val value = context.getString(resId).trim()
            if (value.isNotEmpty()) return value
        }
        return FIRESTORE_DATABASE_ID
    }

    /**
     * Resolves the Google Sign-In Web Client ID dynamically via getIdentifier()
     * instead of compile-time R.string.default_web_client_id so GitHub CI builds
     * never fail even if google-services.json is swapped or edited.
     */
    fun resolveWebClientId(context: Context): String {
        val resId = context.resources.getIdentifier(
            "default_web_client_id",
            "string",
            context.packageName
        )
        if (resId != 0) {
            val value = context.getString(resId).trim()
            if (value.isNotEmpty()) return value
        }
        return WEB_CLIENT_ID_FALLBACK
    }

    /**
     * Returns the configured FirebaseFirestore instance targeting the active database ID.
     */
    fun getFirestore(context: Context): FirebaseFirestore {
        return FirebaseFirestore.getInstance(resolveDatabaseId(context.applicationContext))
    }

    /**
     * Checks whether the authenticated email matches the bootstrapped Primary Admin.
     */
    fun isBootstrapAdminEmail(email: String?): Boolean {
        return !email.isNullOrBlank() && email.trim().equals(ADMIN_EMAIL, ignoreCase = true)
    }
}
