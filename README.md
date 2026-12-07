# INNERVERSE (Phase 01–03: Local-First Foundation + Firebase AI Logic, Memory Manager & Optional Cloud Sync)

**Version:** `0.1.0-alpha`  
**Application ID & Namespace:** `com.innerverse.app`  
**Min SDK:** 26 (Android 8.0+)  
**Mode:** Local-First (`Room` + `DataStore` + `OfflineDemoAiProvider`) with Phase 03 Firebase AI Logic (`GeminiAiProvider`), Firebase App Check, Dedicated Memory Manager, and Optional Google Sign-In + Batched Cloud Firestore Sync.

Innerverse is a native Android application built with Kotlin, Jetpack Compose, and Material 3 designed as a calm observatory for self-reflection, adaptive personality discovery, transparent memory management, and symbolic astrology.

## Features Implemented (Phase 01–03)

- **Local-First Invariant Preserved:** Every screen (`Home`, `Discover`, `Companion`, `Cosmos`, `Profile`, `Memory Manager`) works 100% locally without requiring an account, cloud sync, or even a `google-services.json` file.
- **Firebase AI Logic & App Check (`ai/`):**
  - `GeminiAiProvider` implements the existing `AiProvider` interface via `Firebase.ai(backend = GenerativeBackend.googleAI())` with **no hardcoded API keys** and no `GEMINI_API_KEY`.
  - Protected by Firebase App Check initialized safely in `MainActivity.onCreate()` (`DebugAppCheckProviderFactory` with optional `FIREBASE_APPCHECK_DEBUG_TOKEN` intent extra in debug; `RecaptchaAppCheckProviderFactory` in release). If Firebase is not configured on a local machine, initialization degrades gracefully without crashing.
  - Automatic failover from primary `gemini-4-hydrogen` (`ThinkingLevel.LOW`) to `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) on transient timeout/5xx/quota failures.
  - Structured JSON output (`responseMimeType = "application/json"`, `Schema.obj(...)`) generates Companion replies, tentative `PersonalityHypothesis` updates with explicit `supportingEvidence` and `uncertaintyNote` (no fabricated confidence percentages), tailored follow-up discovery questions targeting under-explored dimensions, and candidate `MemoryRecord` items requiring user confirmation (`isConfirmed = false`).
  - Users can switch anytime between **Gemini (Firebase AI Logic)** and **Offline Local Engine** (`OfflineDemoAiProvider`) in *Profile → Sanctuary Controls*.
- **Context-Efficient `MemoryRetriever` (`ai/MemoryRetriever.kt`):**
  - Scores and selects only the most relevant `UserFact`s (max 4), **confirmed non-private** `MemoryRecord`s (max 4), active `PersonalityHypothesis` entries (max 3), and last 4 dialogue turns per Gemini call rather than sending full history.
- **Dedicated Memory Manager (`Profile → Open Memory Manager`):**
  - Tabs for **Pending Review**, **Confirmed**, **All Memories**, and **AI Hypotheses**.
  - Inspect, confirm, edit (category, content, privacy), reject, or delete individual `MemoryRecord` items and review explicit supporting evidence + uncertainty notes behind every AI hypothesis.
- **Optional Firebase Auth & Batched Cloud Firestore Sync (`data/remote/`):**
  - Optional **Google Sign-In** via Jetpack Credential Manager (`GetSignInWithGoogleOption`) + Firebase Auth.
  - Optional Cloud Firestore backup/restore (`Sync Now`, `Pull Backup`, and opt-in auto-sync toggle) for profile facts, Discover responses, working hypotheses, and confirmed non-private memories.
  - `FirestoreSyncRepository.syncLocalSnapshot()` uses **4 parallel collection reads** followed by **chunked Firestore `WriteBatch` commits** (up to 450 ops per batch) with `SetOptions.merge()` on existing documents (preserving immutable `userId` and `createdAt`), avoiding sequential N+1 round-trips.
  - `PRIVATE_DEVICE_ONLY` and unconfirmed memories are never synced and are rejected by `firestore.rules`.
- **Safe Room Schema Migrations (`data/local/InnerverseDatabase.kt`):**
  - Room `exportSchema = true` exports versioned SQL schemas to `app/schemas/` via KSP (`room.schemaLocation`).
  - Destructive fallback migration is disabled; future schema increments register explicit `Migration` instances in `InnerverseDatabase.ALL_MIGRATIONS`.

## Moving to Local Android Studio (Linux / macOS / Windows)

When exporting this project as a ZIP from Google AI Studio, `app/google-services.json` is intentionally omitted by the platform so project credentials are not bundled into downloadable archives. The app still compiles (via `MissingGoogleServicesStrategy.WARN`) and runs in full **Local-First / Offline** mode immediately.

To enable **Firebase Auth**, **Cloud Firestore Sync**, and **Gemini (Firebase AI Logic)** in your local Android Studio build:

1. **Download `google-services.json`:**
   - Open your project in the [Firebase Console](https://console.firebase.google.com/) → **Project Settings → Your apps**.
   - Register (or select) an Android app with package name **`com.innerverse.app`**.
   - Register your local debug SHA-1 fingerprint so Google Sign-In (`CredentialManager`) works:
     ```bash
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android
     ```
     *(If using the repo's `debug.keystore`, point `-keystore` to `./debug.keystore`.)*
   - Download `google-services.json` and place it at **`app/google-services.json`**. See `app/google-services.json.example` for the expected structure.
2. **Verify `app/src/main/res/values/firebase_applet_config.xml`:**
   - Ensure `firestore_database_id` matches your Cloud Firestore database ID (use `(default)` if your Firebase project uses the default database) and `recaptcha_site_key` is set for release builds.
3. **App Check:**
   - Debug builds install `DebugAppCheckProviderFactory` in `MainActivity.onCreate()`. Copy the debug secret printed in Logcat (`DebugAppCheckProvider`) into **Firebase Console → App Check → Apps → Manage debug tokens**, or launch with intent extra `FIREBASE_APPCHECK_DEBUG_TOKEN`.
   - Release builds install `RecaptchaAppCheckProviderFactory` using `R.string.recaptcha_site_key`.
4. **Deploy Security Rules & Test Locally:**
   - Security rules live in `firestore.rules` (mirrored by `firebase-blueprint.json` and `firebase.json`).
   - Run the local Firestore emulator security & batch-sync test suite anytime:
     ```bash
     firebase emulators:start --only firestore --project demo-no-project
     FIRESTORE_EMULATOR_HOST="127.0.0.1:8085" node --test firestore.test.js
     ```

## Building & Testing

```bash
gradle :app:assembleDebug
gradle :app:testDebugUnitTest --tests com.innerverse.app.ExampleUnitTest
```

See [ARCHITECTURE.md](./ARCHITECTURE.md) for package boundaries, Room schema exports & migrations, batched Firestore sync, `MemoryRetriever` scoring, and exact Gemini JSON schemas.
