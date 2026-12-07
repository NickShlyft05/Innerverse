package com.innerverse.app.domain.model

enum class DiscoveryDimension(
    val title: String,
    val shortLabel: String,
    val description: String,
    val lowPole: String,
    val highPole: String
) {
    CURIOSITY(
        title = "Curiosity & Inquiry",
        shortLabel = "Curiosity",
        description = "How you pursue unfamiliar questions, wonder, and open-ended exploration.",
        lowPole = "Focused depth",
        highPole = "Wide exploration"
    ),
    INDEPENDENCE(
        title = "Independence & Agency",
        shortLabel = "Independence",
        description = "How you balance self-direction with collaborative resonance.",
        lowPole = "Shared consensus",
        highPole = "Self-authored path"
    ),
    EMOTIONAL_EXPRESSION(
        title = "Emotional Expression",
        shortLabel = "Emotion",
        description = "How feelings move from inner awareness into language or stillness.",
        lowPole = "Quietly held",
        highPole = "Openly voiced"
    ),
    DECISION_MAKING(
        title = "Decision-Making",
        shortLabel = "Decisions",
        description = "How you weigh intuition, evidence, and values at crossroads.",
        lowPole = "Intuitive resonance",
        highPole = "Analytical mapping"
    ),
    UNCERTAINTY_TOLERANCE(
        title = "Uncertainty Tolerance",
        shortLabel = "Uncertainty",
        description = "How you inhabit ambiguity when answers have not yet crystallized.",
        lowPole = "Clarity-seeking",
        highPole = "Ambiguity-friendly"
    ),
    STRUCTURE(
        title = "Structure & Rhythm",
        shortLabel = "Structure",
        description = "How routines, rituals, and spontaneity shape your energy.",
        lowPole = "Fluid & emergent",
        highPole = "Intentional cadence"
    ),
    COMMUNICATION(
        title = "Communication Style",
        shortLabel = "Communication",
        description = "How you share ideas, listen, and navigate nuance with others.",
        lowPole = "Reflective & concise",
        highPole = "Expansive & dialogic"
    )
}

enum class QuestionType(val badge: String) {
    MULTIPLE_CHOICE("Choice"),
    RATING_SCALE("Spectrum"),
    SCENARIO("Scenario"),
    FREE_TEXT("Reflection")
}

data class DiscoveryQuestion(
    val id: String,
    val dimension: DiscoveryDimension,
    val type: QuestionType,
    val prompt: String,
    val subtitle: String,
    val options: List<QuestionOption> = emptyList(),
    val scaleMinLabel: String = "",
    val scaleMaxLabel: String = ""
)

data class QuestionOption(
    val label: String,
    val detail: String,
    val scoreWeight: Float // 0.0f to 1.0f along dimension spectrum
)

data class SuggestedFollowUpQuestion(
    val question: DiscoveryQuestion,
    val rationale: String,
    val sourceProvider: String
)

enum class FactCategory(val displayName: String) {
    IDENTITY("Identity"),
    BIRTH("Birth Coordinates"),
    INTERESTS("Interests"),
    GOALS("Exploration Goals"),
    PREFERENCE("Preferences")
}

enum class PrivacyLevel(val displayName: String) {
    PRIVATE_DEVICE_ONLY("Device Only (Hidden from Companion)"),
    COMPANION_CONTEXT("Local Companion Context"),
    EXPORTABLE("Local & Exportable")
}

enum class MemorySource(val displayName: String) {
    ONBOARDING("Onboarding"),
    DISCOVERY_ENGINE("Discovery Engine"),
    COMPANION_CHAT("Companion Chat"),
    USER_MANUAL("Personal Note"),
    GEMINI_PROPOSED("Gemini Proposal")
}

enum class ConfidenceLabel(val displayName: String) {
    EXPLICIT_FACT("User Stated"),
    EMERGING_SIGNAL("Emerging Signal"),
    EARLY_HYPOTHESIS("Early Hypothesis · Uncertain"),
    MODERATE_HYPOTHESIS("Working Hypothesis · Evolving"),
    UNCERTAIN("Tentative · Low Confidence")
}

enum class ChatRole {
    USER,
    COMPANION
}

enum class ThemeMode(val displayName: String) {
    DARK("Midnight Dark"),
    LIGHT("Dawn Light"),
    SYSTEM("Follow System")
}

enum class AiEngineMode(
    val displayName: String,
    val subtitle: String
) {
    GEMINI_CLOUD(
        displayName = "Gemini (Firebase AI Logic)",
        subtitle = "Structured JSON analysis, candidate memories, and adaptive follow-ups protected by App Check."
    ),
    OFFLINE_DEMO(
        displayName = "Offline Local Engine",
        subtitle = "100% on-device reflective fallback with zero network calls."
    )
}

data class AuthUserSummary(
    val uid: String,
    val displayName: String?,
    val email: String?
)

enum class CloudSyncStatus {
    SIGNED_OUT,
    IDLE,
    SYNCING,
    SUCCESS,
    ERROR
}

data class CloudSyncState(
    val status: CloudSyncStatus = CloudSyncStatus.SIGNED_OUT,
    val message: String = "Local-only mode active — sign in optionally to enable Cloud Firestore sync.",
    val lastSyncedAtMillis: Long? = null
)

data class SyncSummary(
    val profileSynced: Boolean,
    val responsesSynced: Int,
    val confirmedMemoriesSynced: Int,
    val hypothesesSynced: Int,
    val syncedAtMillis: Long
)

data class RemoteCloudSnapshot(
    val facts: List<UserFact>,
    val responses: List<QuestionnaireResponse>,
    val hypotheses: List<PersonalityHypothesis>,
    val confirmedMemories: List<MemoryRecord>
)

data class UserFact(
    val id: Long = 0,
    val key: String,
    val label: String,
    val value: String,
    val category: FactCategory,
    val updatedAt: Long
)

data class QuestionnaireResponse(
    val id: Long = 0,
    val questionId: String,
    val dimension: DiscoveryDimension,
    val questionType: QuestionType,
    val promptSnapshot: String,
    val answerText: String,
    val normalizedScore: Float?, // 0.0..1.0 when quantifiable, null for open free-text
    val answeredAt: Long
)

data class PersonalityHypothesis(
    val id: Long = 0,
    val dimension: DiscoveryDimension,
    val title: String,
    val interpretation: String,
    val supportingEvidence: String,
    val uncertaintyNote: String,
    val confidenceLabel: ConfidenceLabel,
    val responseCount: Int,
    val spectrumScore: Float, // 0.0..1.0
    val updatedAt: Long
)

data class MemoryRecord(
    val id: Long = 0,
    val category: String,
    val content: String,
    val source: MemorySource,
    val evidence: String,
    val confidenceLabel: ConfidenceLabel,
    val createdAt: Long,
    val updatedAt: Long,
    val isConfirmed: Boolean,
    val privacyLevel: PrivacyLevel
)

data class ChatMessage(
    val id: Long = 0,
    val role: ChatRole,
    val content: String,
    val timestamp: Long,
    val regenerationCount: Int = 0,
    val sourcePrompt: String? = null,
    val referencedSignals: List<String> = emptyList(),
    val suggestedMemoryContent: String? = null,
    val suggestedMemoryCategory: String? = null,
    val savedMemoryId: Long? = null
)

data class UserPreferences(
    val onboardingCompleted: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val companionContextEnabled: Boolean = true,
    val symbolicCosmosEnabled: Boolean = true,
    val demoProfileLoaded: Boolean = false,
    val aiEngineMode: AiEngineMode = AiEngineMode.GEMINI_CLOUD,
    val cloudSyncEnabled: Boolean = false,
    val lastSyncTimestamp: Long? = null
)

data class DimensionSummary(
    val dimension: DiscoveryDimension,
    val responseCount: Int,
    val averageScore: Float?,
    val latestAnswerPreview: String?,
    val hypothesis: PersonalityHypothesis?
)

data class DailyPrompt(
    val title: String,
    val prompt: String,
    val focusTag: String
)

object FactKeys {
    const val PREFERRED_NAME = "preferred_name"
    const val BIRTH_DATE = "birth_date"
    const val BIRTH_TIME = "birth_time"
    const val BIRTH_TIME_UNKNOWN = "birth_time_unknown"
    const val BIRTH_PLACE = "birth_place"
    const val PRONOUNS = "pronouns"
    const val INTERESTS = "interests"
    const val EXPLORATION_GOALS = "exploration_goals"
}
