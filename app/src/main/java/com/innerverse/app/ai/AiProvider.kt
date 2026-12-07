package com.innerverse.app.ai

import com.innerverse.app.astrology.AstrologyProfile
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DailyPrompt
import com.innerverse.app.domain.model.DimensionSummary
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.SuggestedFollowUpQuestion
import com.innerverse.app.domain.model.UserFact

data class AiContext(
    val userFacts: List<UserFact>,
    val dimensionSummaries: List<DimensionSummary>,
    val hypotheses: List<PersonalityHypothesis>,
    val confirmedMemories: List<MemoryRecord>,
    val astrologyProfile: AstrologyProfile?,
    val recentMessages: List<ChatMessage>,
    val allowContextUse: Boolean = true,
    val allowSymbolicCosmos: Boolean = true
)

data class SuggestedMemory(
    val category: String,
    val content: String,
    val evidence: String,
    val confidenceLabel: ConfidenceLabel
)

data class ProposedHypothesisUpdate(
    val dimension: DiscoveryDimension,
    val title: String,
    val interpretation: String,
    val supportingEvidence: String,
    val uncertaintyNote: String,
    val confidenceLabel: ConfidenceLabel,
    val spectrumScore: Float
)

data class DiscoveryAnalysisResult(
    val hypothesisUpdate: ProposedHypothesisUpdate?,
    val candidateMemories: List<SuggestedMemory>,
    val suggestedFollowUp: SuggestedFollowUpQuestion?,
    val summaryNote: String,
    val providerName: String,
    val isOfflineDemo: Boolean
)

data class AiReply(
    val content: String,
    val suggestedMemory: SuggestedMemory?,
    val candidateMemories: List<SuggestedMemory> = listOfNotNull(suggestedMemory),
    val proposedHypotheses: List<ProposedHypothesisUpdate> = emptyList(),
    val suggestedFollowUp: SuggestedFollowUpQuestion? = null,
    val referencedSignals: List<String>,
    val providerName: String,
    val isOfflineDemo: Boolean
)

/**
 * Provider-independent conversational & discovery analysis AI interface.
 * Supports GeminiAiProvider (Firebase AI Logic + App Check) and OfflineDemoAiProvider fallback.
 */
interface AiProvider {
    val providerId: String
    val displayName: String
    val isOffline: Boolean

    suspend fun generateReply(
        userMessage: String,
        context: AiContext,
        variationSeed: Int = 0
    ): AiReply

    suspend fun analyzeQuestionnaireResponse(
        response: QuestionnaireResponse,
        dimensionResponses: List<QuestionnaireResponse>,
        context: AiContext
    ): DiscoveryAnalysisResult

    fun generateDailyReflection(
        context: AiContext,
        dayOfYear: Int
    ): DailyPrompt
}
