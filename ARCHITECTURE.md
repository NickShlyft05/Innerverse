# INNERVERSE Architecture (Phase 01–03)

Innerverse uses a single-activity (`MainActivity`), single-module (`:app`) architecture with strict package-level separation inside `app/src/main/java/com/innerverse/app/` (`namespace = "com.innerverse.app"`, `applicationId = "com.innerverse.app"`, `versionName = "0.1.0-alpha"`).

## 1. Package Boundaries

```text
app/src/main/java/com/innerverse/app/
├── MainActivity.kt                         # Initializes App Check BEFORE Compose/ViewModels, edge-to-edge setup
├── astrology/                              # Independent Western tropical Sun sign engine (zero AI/data deps)
│   ├── AstrologyModels.kt
│   └── AstrologyEngine.kt
├── ai/                                     # Provider-independent AI layer + selective retrieval + App Check
│   ├── AppCheckInit.kt                     # Safe FirebaseApp init + Debug/reCAPTCHA App Check setup
│   ├── AiProvider.kt                       # AiProvider interface, AiContext, AiReply, DiscoveryAnalysisResult
│   ├── MemoryRetriever.kt                  # Token-efficient relevance & recency context selector
│   ├── GeminiAiProvider.kt                 # Firebase AI Logic (gemini-4-hydrogen -> gemini-3.5-flash-lite)
│   └── OfflineDemoAiProvider.kt            # 100% local deterministic fallback engine
├── domain/                                 # Pure domain models, repository interfaces & adaptive use cases
│   ├── model/DomainModels.kt               # DiscoveryDimension, UserFact, MemoryRecord, AiEngineMode, CloudSyncState
│   ├── repository/InnerverseRepositories.kt # InnerverseRepository, PreferencesRepository, CloudSyncGateway, AuthGateway
│   └── usecase/AdaptiveDiscoveryEngine.kt  # 21-question bank, least-explored selection & baseline hypothesis synthesis
├── data/                                   # Local Room SQLite, DataStore, optional Firebase Auth & Firestore sync
│   ├── AppContainer.kt                     # Constructor-injection container
│   ├── local/                              # InnerverseEntities.kt, InnerverseDao.kt, InnerverseDatabase.kt
│   ├── preferences/                        # DataStorePreferencesRepository.kt
│   ├── repository/                         # LocalInnerverseRepository.kt (Room, JSON export, remote snapshot merge)
│   └── remote/
│       ├── FirestoreErrorHandler.kt        # Structured JSON Firestore error logger
│       ├── FirebaseAuthManager.kt          # Optional Google Sign-In via Jetpack Credential Manager + Firebase Auth
│       └── FirestoreSyncRepository.kt      # Batched Cloud Firestore sync (named database ID, WriteBatch + merge)
└── ui/                                     # Jetpack Compose Material 3 presentation layer
    ├── InnerverseViewModel.kt              # MVVM StateFlow coordinator
    ├── theme/                              # Cosmic Midnight Dark default + Dawn Light theme
    ├── components/                         # Cached CosmicBackdrop, CosmicGlassCard, OrbitalProgressRing, SpectrumBar
    ├── navigation/InnerverseApp.kt         # NavHost (5 tabs + ROUTE_MEMORY_MANAGER sub-screen)
    └── screens/                            # Splash/Onboarding, Home, Discover, Companion, Cosmos, Profile, MemoryManagerScreen
```

## 2. Context-Efficient `MemoryRetriever`

Instead of sending the user's full Room history on every Gemini call, `MemoryRetriever.retrieve(...)` applies strict budgets (`maxFacts = 4`, `maxMemories = 4`, `maxHypotheses = 3`, `maxRecentMessages = 4`):

1. **Privacy & Confirmation Gate:** Automatically drops unconfirmed memories (`!isConfirmed`) and `PRIVATE_DEVICE_ONLY` memories before scoring. If `companionContextEnabled == false`, sends 0 stored records.
2. **Lexical + Dimension + Recency Scoring:** Tokenizes the current user message or discovery response, matches keywords against each `UserFact`, confirmed `MemoryRecord`, and `PersonalityHypothesis`, boosts the active `targetDimension` and inferred dimensions, and applies a gentle recency decay tie-breaker.
3. **Under-Explored Dimensions:** Always attaches the top 3 least-explored `DiscoveryDimension`s so Gemini's `suggestedFollowUp` targets gaps in the user's reflection map.
4. **Transparency:** Returns `transparencyBadges` (e.g., `"Context: 3/7 facts"`, `"2/9 memories"`) displayed beneath Companion messages.

## 3. Gemini Structured JSON Schemas (`GeminiAiProvider`)

`GeminiAiProvider` invokes Firebase AI Logic (`Firebase.ai(backend = GenerativeBackend.googleAI())`) with `responseMimeType = "application/json"`, `maxOutputTokens = 4096`, and streaming (`generateContentStream`) with split timeouts (`25s` primary `gemini-4-hydrogen` / `ThinkingLevel.LOW` → `35s` fallback `gemini-3.5-flash-lite` / `ThinkingLevel.MINIMAL` on transient failures only).

### 3.1 Companion Turn JSON Schema

```json
{
  "reply": "string (2-4 concise paragraphs; epistemically humble, no fabricated percentages)",
  "candidateMemories": [
    {
      "category": "string (e.g., Intention, Preference, Rhythm, Emotional Signal, Decision Pattern)",
      "content": "string (concise candidate insight; persisted locally with isConfirmed = false)",
      "evidence": "string (grounded quote/reference from the user's message)",
      "confidenceLabel": "EMERGING_SIGNAL | EARLY_HYPOTHESIS | MODERATE_HYPOTHESIS | UNCERTAIN"
    }
  ],
  "hypothesisUpdates": [
    {
      "dimension": "CURIOSITY | INDEPENDENCE | EMOTIONAL_EXPRESSION | DECISION_MAKING | UNCERTAINTY_TOLERANCE | STRUCTURE | COMMUNICATION",
      "title": "string",
      "interpretation": "string",
      "supportingEvidence": "string (explicit evidence citing user input)",
      "uncertaintyNote": "string (explicit qualitative uncertainty; no %)",
      "confidenceLabel": "EMERGING_SIGNAL | EARLY_HYPOTHESIS | MODERATE_HYPOTHESIS | UNCERTAIN",
      "spectrumScore": 0.0
    }
  ],
  "suggestedFollowUp": {
    "dimension": "DiscoveryDimension enum (under-explored target)",
    "questionType": "MULTIPLE_CHOICE | RATING_SCALE | SCENARIO | FREE_TEXT",
    "prompt": "string",
    "subtitle": "string",
    "options": [
      { "label": "string", "detail": "string", "scoreWeight": 0.5 }
    ],
    "scaleMinLabel": "string",
    "scaleMaxLabel": "string",
    "rationale": "string"
  }
}
```

### 3.2 Discovery Response Analysis JSON Schema

```json
{
  "summaryNote": "string (concise status banner summary)",
  "hypothesisUpdate": {
    "dimension": "DiscoveryDimension enum",
    "title": "string",
    "interpretation": "string",
    "supportingEvidence": "string",
    "uncertaintyNote": "string",
    "confidenceLabel": "EMERGING_SIGNAL | EARLY_HYPOTHESIS | MODERATE_HYPOTHESIS | UNCERTAIN",
    "spectrumScore": 0.5
  },
  "candidateMemories": [
    {
      "category": "string",
      "content": "string",
      "evidence": "string",
      "confidenceLabel": "EMERGING_SIGNAL | EARLY_HYPOTHESIS | MODERATE_HYPOTHESIS | UNCERTAIN"
    }
  ],
  "suggestedFollowUp": {
    "dimension": "DiscoveryDimension enum (under-explored target)",
    "questionType": "MULTIPLE_CHOICE | RATING_SCALE | SCENARIO | FREE_TEXT",
    "prompt": "string",
    "subtitle": "string",
    "options": [
      { "label": "string", "detail": "string", "scoreWeight": 0.5 }
    ],
    "scaleMinLabel": "string",
    "scaleMaxLabel": "string",
    "rationale": "string"
  }
}
```

> **Epistemic Guardrails in Code:** `GeminiAiProvider` rejects `EXPLICIT_FACT` on AI-generated items, strips any accidental numeric percentage strings from `interpretation`/`supportingEvidence`/`uncertaintyNote`, and `InnerverseViewModel` always persists Gemini `candidateMemories` with `source = MemorySource.GEMINI_PROPOSED` and `isConfirmed = false`.

## 4. Local Room & Optional Cloud Firestore Schemas

### 4.1 Local Room Database (`innerverse_local.db`, v1)
- Configured with `exportSchema = true` and KSP `room.schemaLocation = "$projectDir/schemas"`, generating tracked version snapshots (`app/schemas/com.innerverse.app.data.local.InnerverseDatabase/1.json`).
- Destructive migration fallback is intentionally removed; all future schema version increments must register explicit `Migration` objects in `InnerverseDatabase.ALL_MIGRATIONS`.
- Tables:
  - `user_facts` (`UserFactEntity`) — explicit user-authored facts
  - `questionnaire_responses` (`QuestionnaireResponseEntity`) — Discover reflections
  - `personality_hypotheses` (`PersonalityHypothesisEntity`) — tentative interpretations with evidence & uncertainty notes
  - `memory_records` (`MemoryRecordEntity`) — auditable memories with `isConfirmed` and `privacyLevel`
  - `chat_messages` (`ChatMessageEntity`) — persistent local Companion dialogue

### 4.2 Optional Cloud Firestore (`firebase-blueprint.json` & `firestore.rules`)
Initialized strictly with `FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))` (guarded against missing `google-services.json` on local builds) and gated behind an authenticated Google user (`GetSignInWithGoogleOption`):
- `/users/{userId}` — `UserProfileSync` (owner-only `get`, `list: false`)
- `/users/{userId}/responses/{responseId}` — `SyncedQuestionnaireResponse`
- `/users/{userId}/memories/{memoryId}` — `SyncedMemoryRecord` (rules strictly enforce `confirmed == true` and `privacyLevel in ['COMPANION_CONTEXT', 'EXPORTABLE']`)
- `/users/{userId}/hypotheses/{dimensionId}` — `SyncedHypothesis`

**Batched Sync Pipeline (`FirestoreSyncRepository.syncLocalSnapshot`):**
1. Runs 4 parallel `async` existence checks (`users/{uid}`, `responses`, `memories`, `hypotheses`) in a single round-trip phase instead of per-document `get()` calls.
2. Enqueues writes into chunked Firestore `WriteBatch` commits (capped at `450` operations per batch, safely under Firestore's 500-op hard limit):
   - **New documents:** `batch.set(ref, fullCreatePayload)` (includes immutable `userId` and `createdAt`).
   - **Existing documents:** `batch.set(ref, mutableFields, SetOptions.merge())` (omits `userId` and `createdAt` so `firestore.rules` immutability checks pass).

All Firestore security rules and batched merge semantics are verified against the local Firestore Emulator via `firestore.test.js`.
