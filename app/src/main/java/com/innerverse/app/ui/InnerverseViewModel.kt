package com.innerverse.app.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.innerverse.app.ai.AiContext
import com.innerverse.app.ai.AiProvider
import com.innerverse.app.ai.ProposedHypothesisUpdate
import com.innerverse.app.ai.SuggestedMemory
import com.innerverse.app.astrology.AstrologyEngine
import com.innerverse.app.astrology.AstrologyProfile
import com.innerverse.app.astrology.BirthDataInput
import com.innerverse.app.domain.model.AiEngineMode
import com.innerverse.app.domain.model.AuthUserSummary
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.ChatRole
import com.innerverse.app.domain.model.CloudSyncState
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DailyPrompt
import com.innerverse.app.domain.model.DimensionSummary
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.DiscoveryQuestion
import com.innerverse.app.domain.model.FactCategory
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.MemorySource
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.SuggestedFollowUpQuestion
import com.innerverse.app.domain.model.ThemeMode
import com.innerverse.app.domain.model.UserFact
import com.innerverse.app.domain.model.UserPreferences
import com.innerverse.app.domain.repository.AuthGateway
import com.innerverse.app.domain.repository.CloudSyncGateway
import com.innerverse.app.domain.repository.InnerverseRepository
import com.innerverse.app.domain.repository.PreferencesRepository
import com.innerverse.app.domain.usecase.AdaptiveDiscoveryEngine
import com.innerverse.app.domain.usecase.AdaptiveSelection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class OnboardingFormData(
    val preferredName: String = "",
    val birthDateIso: String = "",
    val birthTimeIso: String = "",
    val birthTimeUnknown: Boolean = true,
    val birthPlace: String = "",
    val pronouns: String = "",
    val interests: String = "",
    val explorationGoals: String = ""
)

data class InnerverseUiState(
    val isLoaded: Boolean = false,
    val preferences: UserPreferences = UserPreferences(),
    val userFacts: List<UserFact> = emptyList(),
    val responses: List<QuestionnaireResponse> = emptyList(),
    val hypotheses: List<PersonalityHypothesis> = emptyList(),
    val memories: List<MemoryRecord> = emptyList(),
    val chatMessages: List<ChatMessage> = emptyList(),
    val dimensionSummaries: List<DimensionSummary> = emptyList(),
    val astrologyProfile: AstrologyProfile? = null,
    val currentSelection: AdaptiveSelection? = null,
    val dailyPrompt: DailyPrompt? = null,
    val preferredDiscoveryDimension: DiscoveryDimension? = null,
    val isCompanionThinking: Boolean = false,
    val isAnalyzingDiscovery: Boolean = false,
    val aiErrorMessage: String? = null,
    val suggestedFollowUp: SuggestedFollowUpQuestion? = null,
    val usingSuggestedFollowUp: Boolean = false,
    val aiProviderName: String = "",
    val authUser: AuthUserSummary? = null,
    val isAuthBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    val cloudStatusNote: String = "",
    val authStatusNote: String = "",
    val exportedJsonPreview: String? = null,
    val statusBanner: String? = null
) {
    val preferredName: String?
        get() = userFacts.firstOrNull { it.key == FactKeys.PREFERRED_NAME }?.value?.takeIf { it.isNotBlank() }

    val answeredDimensionsCount: Int
        get() = dimensionSummaries.count { it.responseCount > 0 }

    val pendingMemoriesCount: Int
        get() = memories.count { !it.isConfirmed }

    val confirmedMemoriesCount: Int
        get() = memories.count { it.isConfirmed }

    val discoveryCompletionFraction: Float
        get() = (responses.map { it.questionId }.distinct().size.toFloat() / AdaptiveDiscoveryEngine.questionBank.size.toFloat())
            .coerceIn(0f, 1f)

    fun toOnboardingFormData(): OnboardingFormData {
        val map = userFacts.associateBy { it.key }
        return OnboardingFormData(
            preferredName = map[FactKeys.PREFERRED_NAME]?.value.orEmpty(),
            birthDateIso = map[FactKeys.BIRTH_DATE]?.value.orEmpty(),
            birthTimeIso = map[FactKeys.BIRTH_TIME]?.value.orEmpty(),
            birthTimeUnknown = map[FactKeys.BIRTH_TIME_UNKNOWN]?.value?.toBooleanStrictOrNull() ?: true,
            birthPlace = map[FactKeys.BIRTH_PLACE]?.value.orEmpty(),
            pronouns = map[FactKeys.PRONOUNS]?.value.orEmpty(),
            interests = map[FactKeys.INTERESTS]?.value.orEmpty(),
            explorationGoals = map[FactKeys.EXPLORATION_GOALS]?.value.orEmpty()
        )
    }
}

private data class EphemeralUiState(
    val skippedQuestionIds: Set<String> = emptySet(),
    val preferredDimension: DiscoveryDimension? = null,
    val isCompanionThinking: Boolean = false,
    val isAnalyzingDiscovery: Boolean = false,
    val aiErrorMessage: String? = null,
    val suggestedFollowUp: SuggestedFollowUpQuestion? = null,
    val usingSuggestedFollowUp: Boolean = false,
    val isAuthBusy: Boolean = false,
    val authErrorMessage: String? = null,
    val exportedJsonPreview: String? = null,
    val statusBanner: String? = null
)

class InnerverseViewModel(
    private val repository: InnerverseRepository,
    private val preferencesRepository: PreferencesRepository,
    private val geminiAiProvider: AiProvider,
    private val offlineAiProvider: AiProvider,
    private val cloudSyncGateway: CloudSyncGateway,
    private val authGateway: AuthGateway
) : ViewModel() {

    private val ephemeral = MutableStateFlow(EphemeralUiState())

    private val repoFlow = combine(
        repository.userFacts,
        repository.questionnaireResponses,
        repository.personalityHypotheses,
        repository.memoryRecords,
        repository.chatMessages
    ) { facts, responses, hypotheses, memories, messages ->
        RepoSnapshot(facts, responses, hypotheses, memories, messages)
    }

    private val cloudAuthFlow = combine(
        authGateway.currentUser,
        cloudSyncGateway.syncState
    ) { user, syncState ->
        user to syncState
    }

    val uiState: StateFlow<InnerverseUiState> = combine(
        preferencesRepository.preferences,
        repoFlow,
        ephemeral,
        cloudAuthFlow
    ) { prefs, snapshot, eph, (authUser, syncState) ->
        val hypByDim = snapshot.hypotheses.associateBy { it.dimension }
        val summaries = DiscoveryDimension.entries.map { dim ->
            val dimResponses = snapshot.responses.filter { it.dimension == dim }
            val scores = dimResponses.mapNotNull { it.normalizedScore }
            DimensionSummary(
                dimension = dim,
                responseCount = dimResponses.size,
                averageScore = if (scores.isNotEmpty()) scores.average().toFloat() else null,
                latestAnswerPreview = dimResponses.firstOrNull()?.answerText,
                hypothesis = hypByDim[dim]
            )
        }

        val factsMap = snapshot.facts.associateBy { it.key }
        val birthDate = AstrologyEngine.parseDateOrNull(factsMap[FactKeys.BIRTH_DATE]?.value)
        val birthTimeUnknown = factsMap[FactKeys.BIRTH_TIME_UNKNOWN]?.value?.toBooleanStrictOrNull() ?: true
        val birthTime = if (birthTimeUnknown) null else AstrologyEngine.parseTimeOrNull(factsMap[FactKeys.BIRTH_TIME]?.value)
        val birthPlace = factsMap[FactKeys.BIRTH_PLACE]?.value

        val astrology = birthDate?.let {
            AstrologyEngine.calculateProfile(
                BirthDataInput(
                    birthDate = it,
                    birthTime = birthTime,
                    birthTimeUnknown = birthTimeUnknown || birthTime == null,
                    birthPlace = birthPlace
                )
            )
        }

        val baseSelection = AdaptiveDiscoveryEngine.selectNextQuestion(
            responses = snapshot.responses,
            skippedQuestionIds = eph.skippedQuestionIds,
            preferredDimension = eph.preferredDimension
        )

        val activeSelection = if (eph.usingSuggestedFollowUp && eph.suggestedFollowUp != null) {
            AdaptiveSelection(
                question = eph.suggestedFollowUp.question,
                selectionReason = "${eph.suggestedFollowUp.sourceProvider} Follow-Up · ${eph.suggestedFollowUp.rationale}",
                answeredInDimension = summaries.firstOrNull { it.dimension == eph.suggestedFollowUp.question.dimension }?.responseCount ?: 0,
                totalAnsweredUnique = baseSelection.totalAnsweredUnique,
                totalBankSize = baseSelection.totalBankSize
            )
        } else {
            baseSelection
        }

        val activeProvider = providerFor(prefs.aiEngineMode)
        val aiContext = AiContext(
            userFacts = snapshot.facts,
            dimensionSummaries = summaries,
            hypotheses = snapshot.hypotheses,
            confirmedMemories = snapshot.memories.filter {
                it.isConfirmed && it.privacyLevel != PrivacyLevel.PRIVATE_DEVICE_ONLY
            },
            astrologyProfile = astrology,
            recentMessages = snapshot.messages.takeLast(8),
            allowContextUse = prefs.companionContextEnabled,
            allowSymbolicCosmos = prefs.symbolicCosmosEnabled
        )

        val dailyPrompt = activeProvider.generateDailyReflection(
            context = aiContext,
            dayOfYear = LocalDate.now().dayOfYear
        )

        InnerverseUiState(
            isLoaded = true,
            preferences = prefs,
            userFacts = snapshot.facts,
            responses = snapshot.responses,
            hypotheses = snapshot.hypotheses,
            memories = snapshot.memories,
            chatMessages = snapshot.messages,
            dimensionSummaries = summaries,
            astrologyProfile = astrology,
            currentSelection = activeSelection,
            dailyPrompt = dailyPrompt,
            preferredDiscoveryDimension = eph.preferredDimension,
            isCompanionThinking = eph.isCompanionThinking,
            isAnalyzingDiscovery = eph.isAnalyzingDiscovery,
            aiErrorMessage = eph.aiErrorMessage,
            suggestedFollowUp = eph.suggestedFollowUp,
            usingSuggestedFollowUp = eph.usingSuggestedFollowUp,
            aiProviderName = activeProvider.displayName,
            authUser = authUser,
            isAuthBusy = eph.isAuthBusy,
            authErrorMessage = eph.authErrorMessage,
            cloudSyncState = syncState,
            cloudStatusNote = syncState.message,
            authStatusNote = authUser?.let { "Google: ${it.email ?: it.displayName ?: it.uid.take(8)}" }
                ?: "Local-only mode (optional Google Sign-In available)",
            exportedJsonPreview = eph.exportedJsonPreview,
            statusBanner = eph.statusBanner
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = InnerverseUiState(isLoaded = false)
    )

    private fun providerFor(mode: AiEngineMode): AiProvider {
        return when (mode) {
            AiEngineMode.GEMINI_CLOUD -> geminiAiProvider
            AiEngineMode.OFFLINE_DEMO -> offlineAiProvider
        }
    }

    fun saveOnboardingAndComplete(form: OnboardingFormData) {
        viewModelScope.launch {
            persistProfileForm(form, createGoalMemory = true)
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun skipOnboarding() {
        viewModelScope.launch {
            preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun updateProfileFacts(form: OnboardingFormData) {
        viewModelScope.launch {
            persistProfileForm(form, createGoalMemory = false)
            showBanner("Profile facts updated locally")
            maybeAutoSyncToCloud()
        }
    }

    private suspend fun persistProfileForm(form: OnboardingFormData, createGoalMemory: Boolean) {
        val now = System.currentTimeMillis()
        val entries = listOf(
            Triple(FactKeys.PREFERRED_NAME, "Preferred Name" to FactCategory.IDENTITY, form.preferredName.trim()),
            Triple(FactKeys.PRONOUNS, "Pronouns" to FactCategory.IDENTITY, form.pronouns.trim()),
            Triple(FactKeys.BIRTH_DATE, "Date of Birth" to FactCategory.BIRTH, form.birthDateIso.trim()),
            Triple(FactKeys.BIRTH_TIME, "Birth Time" to FactCategory.BIRTH, if (form.birthTimeUnknown) "" else form.birthTimeIso.trim()),
            Triple(FactKeys.BIRTH_TIME_UNKNOWN, "Birth Time Unknown" to FactCategory.BIRTH, form.birthTimeUnknown.toString()),
            Triple(FactKeys.BIRTH_PLACE, "Birthplace" to FactCategory.BIRTH, form.birthPlace.trim()),
            Triple(FactKeys.INTERESTS, "Interests" to FactCategory.INTERESTS, form.interests.trim()),
            Triple(FactKeys.EXPLORATION_GOALS, "Exploration Goals" to FactCategory.GOALS, form.explorationGoals.trim())
        )

        entries.forEach { (key, meta, value) ->
            if (value.isBlank() && key != FactKeys.BIRTH_TIME_UNKNOWN) {
                repository.deleteFactByKey(key)
            } else {
                repository.upsertFact(
                    UserFact(
                        key = key,
                        label = meta.first,
                        value = value,
                        category = meta.second,
                        updatedAt = now
                    )
                )
            }
        }

        if (createGoalMemory && form.explorationGoals.isNotBlank()) {
            repository.saveMemory(
                MemoryRecord(
                    category = "Exploration Goal",
                    content = form.explorationGoals.trim(),
                    source = MemorySource.ONBOARDING,
                    evidence = "Explicitly provided during local onboarding",
                    confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                    createdAt = now,
                    updatedAt = now,
                    isConfirmed = true,
                    privacyLevel = PrivacyLevel.COMPANION_CONTEXT
                )
            )
        }
    }

    // --- Discover Engine Actions ---
    fun submitDiscoveryAnswer(
        question: DiscoveryQuestion,
        answerText: String,
        normalizedScore: Float?
    ) {
        val cleaned = answerText.trim()
        if (cleaned.isBlank()) return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val newResponse = QuestionnaireResponse(
                questionId = question.id,
                dimension = question.dimension,
                questionType = question.type,
                promptSnapshot = question.prompt,
                answerText = cleaned,
                normalizedScore = normalizedScore,
                answeredAt = now
            )
            // Always persist locally immediately so local-first flow is instant & resilient
            repository.saveQuestionnaireResponse(newResponse)

            val updatedForDimension = listOf(newResponse) + uiState.value.responses.filter { it.dimension == question.dimension }
            AdaptiveDiscoveryEngine.synthesizeHypothesis(
                dimension = question.dimension,
                dimensionResponses = updatedForDimension,
                nowMillis = now
            )?.let { repository.upsertHypothesis(it) }

            val wasFollowUp = ephemeral.value.usingSuggestedFollowUp
            ephemeral.update {
                it.copy(
                    skippedQuestionIds = it.skippedQuestionIds - question.id,
                    usingSuggestedFollowUp = false,
                    suggestedFollowUp = if (wasFollowUp) null else it.suggestedFollowUp,
                    aiErrorMessage = null,
                    statusBanner = "Reflection recorded · ${question.dimension.shortLabel} updated"
                )
            }

            // Enrich with structured Gemini analysis when Gemini Cloud mode is selected
            if (uiState.value.preferences.aiEngineMode == AiEngineMode.GEMINI_CLOUD) {
                ephemeral.update { it.copy(isAnalyzingDiscovery = true) }
                try {
                    val analysis = geminiAiProvider.analyzeQuestionnaireResponse(
                        response = newResponse,
                        dimensionResponses = updatedForDimension,
                        context = buildCurrentAiContext()
                    )
                    analysis.hypothesisUpdate?.let { update ->
                        persistProposedHypothesis(update, updatedForDimension.size, now)
                    }
                    val savedCandidates = saveCandidateMemoriesPendingReview(analysis.candidateMemories, now)
                    ephemeral.update {
                        it.copy(
                            isAnalyzingDiscovery = false,
                            suggestedFollowUp = analysis.suggestedFollowUp ?: it.suggestedFollowUp,
                            statusBanner = if (savedCandidates > 0) {
                                "${analysis.summaryNote} · $savedCandidates candidate memory queued for review"
                            } else {
                                analysis.summaryNote
                            }
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.e(TAG, "Gemini discovery analysis failed", e)
                    ephemeral.update {
                        it.copy(
                            isAnalyzingDiscovery = false,
                            aiErrorMessage = "Gemini discovery analysis unavailable (${e.message ?: "network/App Check error"}). Your reflection was still saved locally; you can switch to Offline Local Engine in Profile."
                        )
                    }
                }
            }

            maybeAutoSyncToCloud()
        }
    }

    fun activateSuggestedFollowUp() {
        if (ephemeral.value.suggestedFollowUp != null) {
            ephemeral.update { it.copy(usingSuggestedFollowUp = true) }
        }
    }

    fun dismissSuggestedFollowUp() {
        ephemeral.update { it.copy(suggestedFollowUp = null, usingSuggestedFollowUp = false) }
    }

    fun skipCurrentQuestion(questionId: String) {
        if (ephemeral.value.usingSuggestedFollowUp) {
            ephemeral.update { it.copy(usingSuggestedFollowUp = false, suggestedFollowUp = null) }
            return
        }
        ephemeral.update { state ->
            val nextSkipped = state.skippedQuestionIds + questionId
            val resetIfAllSkipped = if (nextSkipped.size >= AdaptiveDiscoveryEngine.questionBank.size) emptySet() else nextSkipped
            state.copy(skippedQuestionIds = resetIfAllSkipped)
        }
    }

    fun setPreferredDiscoveryDimension(dimension: DiscoveryDimension?) {
        ephemeral.update {
            it.copy(
                preferredDimension = dimension,
                skippedQuestionIds = emptySet(),
                usingSuggestedFollowUp = false
            )
        }
    }

    // --- Companion Chat Actions ---
    fun sendCompanionMessage(text: String) {
        val cleaned = text.trim()
        if (cleaned.isBlank() || uiState.value.isCompanionThinking) return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.insertChatMessage(
                ChatMessage(
                    role = ChatRole.USER,
                    content = cleaned,
                    timestamp = now
                )
            )
            ephemeral.update { it.copy(isCompanionThinking = true, aiErrorMessage = null) }

            val mode = uiState.value.preferences.aiEngineMode
            val activeProvider = providerFor(mode)
            try {
                val reply = activeProvider.generateReply(cleaned, buildCurrentAiContext(), variationSeed = 0)
                val replyTimestamp = System.currentTimeMillis()

                // Queue Gemini-proposed candidate memories as UNCONFIRMED (`isConfirmed = false`) for explicit review
                val pendingCreated = if (!reply.isOfflineDemo) {
                    saveCandidateMemoriesPendingReview(reply.candidateMemories, replyTimestamp)
                } else {
                    0
                }

                // Apply any tentative Gemini hypothesis updates (never promoted to UserFact)
                if (!reply.isOfflineDemo && reply.proposedHypotheses.isNotEmpty()) {
                    reply.proposedHypotheses.forEach { proposed ->
                        val existingCount = uiState.value.responses.count { it.dimension == proposed.dimension }
                            .coerceAtLeast(1)
                        persistProposedHypothesis(proposed, existingCount, replyTimestamp)
                    }
                }

                repository.insertChatMessage(
                    ChatMessage(
                        role = ChatRole.COMPANION,
                        content = reply.content,
                        timestamp = replyTimestamp,
                        regenerationCount = 0,
                        sourcePrompt = cleaned,
                        referencedSignals = reply.referencedSignals,
                        suggestedMemoryContent = reply.suggestedMemory?.content,
                        suggestedMemoryCategory = reply.suggestedMemory?.category
                    )
                )

                ephemeral.update {
                    it.copy(
                        isCompanionThinking = false,
                        suggestedFollowUp = reply.suggestedFollowUp ?: it.suggestedFollowUp,
                        statusBanner = if (pendingCreated > 0) {
                            "$pendingCreated candidate ${if (pendingCreated == 1) "memory" else "memories"} added to Memory Manager for your review"
                        } else {
                            it.statusBanner
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Companion AI reply failed in mode=$mode", e)
                ephemeral.update {
                    it.copy(
                        isCompanionThinking = false,
                        aiErrorMessage = "Gemini request failed: ${e.message ?: "unable to reach Firebase AI Logic"}. You can retry or switch to Offline Local Engine."
                    )
                }
            }
        }
    }

    fun regenerateCompanionMessage(message: ChatMessage) {
        if (message.role != ChatRole.COMPANION || uiState.value.isCompanionThinking) return
        val prompt = message.sourcePrompt ?: return

        viewModelScope.launch {
            ephemeral.update { it.copy(isCompanionThinking = true, aiErrorMessage = null) }
            val nextSeed = message.regenerationCount + 1
            val activeProvider = providerFor(uiState.value.preferences.aiEngineMode)
            try {
                val reply = activeProvider.generateReply(prompt, buildCurrentAiContext(), variationSeed = nextSeed)
                repository.updateChatMessage(
                    message.copy(
                        content = reply.content,
                        regenerationCount = nextSeed,
                        referencedSignals = reply.referencedSignals,
                        suggestedMemoryContent = reply.suggestedMemory?.content ?: message.suggestedMemoryContent,
                        suggestedMemoryCategory = reply.suggestedMemory?.category ?: message.suggestedMemoryCategory
                    )
                )
                ephemeral.update {
                    it.copy(
                        isCompanionThinking = false,
                        statusBanner = "Response regenerated (perspective #${nextSeed + 1})"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Companion regenerate failed", e)
                ephemeral.update {
                    it.copy(
                        isCompanionThinking = false,
                        aiErrorMessage = "Regeneration failed: ${e.message ?: "unable to reach Firebase AI Logic"}."
                    )
                }
            }
        }
    }

    fun saveMemoryFromMessage(
        message: ChatMessage,
        category: String,
        content: String,
        privacyLevel: PrivacyLevel,
        confirmImmediately: Boolean
    ) {
        val cleaned = content.trim()
        if (cleaned.isBlank()) return

        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val memoryId = repository.saveMemory(
                MemoryRecord(
                    category = category.ifBlank { "Reflection" },
                    content = cleaned,
                    source = MemorySource.COMPANION_CHAT,
                    evidence = if (message.role == ChatRole.USER) {
                        "Saved directly from your Companion message"
                    } else {
                        "Distilled from Companion dialogue (${message.sourcePrompt?.take(60) ?: "reflection"})"
                    },
                    confidenceLabel = if (confirmImmediately) ConfidenceLabel.EXPLICIT_FACT else ConfidenceLabel.EMERGING_SIGNAL,
                    createdAt = now,
                    updatedAt = now,
                    isConfirmed = confirmImmediately,
                    privacyLevel = privacyLevel
                )
            )
            repository.markMessageMemorySaved(message.id, memoryId)
            showBanner("Saved to local memories")
            if (confirmImmediately) maybeAutoSyncToCloud()
        }
    }

    fun clearCompanionChat() {
        viewModelScope.launch {
            repository.clearChatHistory()
            showBanner("Conversation history cleared")
        }
    }

    // --- Memory Manager & Profile Actions ---
    fun addManualMemory(category: String, content: String, privacyLevel: PrivacyLevel) {
        val cleaned = content.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repository.saveMemory(
                MemoryRecord(
                    category = category.ifBlank { "Personal Note" },
                    content = cleaned,
                    source = MemorySource.USER_MANUAL,
                    evidence = "Entered directly by you in Profile",
                    confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                    createdAt = now,
                    updatedAt = now,
                    isConfirmed = true,
                    privacyLevel = privacyLevel
                )
            )
            showBanner("Memory added")
            maybeAutoSyncToCloud()
        }
    }

    fun confirmMemory(memory: MemoryRecord) {
        viewModelScope.launch {
            repository.updateMemoryConfirmation(memory.id, true)
            showBanner("Memory confirmed")
            maybeAutoSyncToCloud()
        }
    }

    fun toggleMemoryConfirmed(memory: MemoryRecord) {
        viewModelScope.launch {
            val next = !memory.isConfirmed
            repository.updateMemoryConfirmation(memory.id, next)
            if (next) maybeAutoSyncToCloud()
        }
    }

    fun editMemory(id: Long, category: String, content: String, privacyLevel: PrivacyLevel) {
        if (content.isBlank()) return
        viewModelScope.launch {
            repository.updateMemoryDetails(id, category, content, privacyLevel)
            showBanner("Memory updated")
            maybeAutoSyncToCloud()
        }
    }

    fun rejectMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            showBanner("Candidate memory rejected")
        }
    }

    fun cycleMemoryPrivacy(memory: MemoryRecord) {
        viewModelScope.launch {
            val next = when (memory.privacyLevel) {
                PrivacyLevel.COMPANION_CONTEXT -> PrivacyLevel.PRIVATE_DEVICE_ONLY
                PrivacyLevel.PRIVATE_DEVICE_ONLY -> PrivacyLevel.EXPORTABLE
                PrivacyLevel.EXPORTABLE -> PrivacyLevel.COMPANION_CONTEXT
            }
            repository.updateMemoryPrivacy(memory.id, next)
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            showBanner("Memory removed")
        }
    }

    // --- AI Engine, Preferences, Export & Reset ---
    fun setAiEngineMode(mode: AiEngineMode) {
        viewModelScope.launch {
            preferencesRepository.setAiEngineMode(mode)
            ephemeral.update {
                it.copy(
                    aiErrorMessage = null,
                    statusBanner = "AI engine switched to ${mode.displayName}"
                )
            }
        }
    }

    fun dismissAiError() {
        ephemeral.update { it.copy(aiErrorMessage = null) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setCompanionContextEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setCompanionContextEnabled(enabled) }
    }

    fun setSymbolicCosmosEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setSymbolicCosmosEnabled(enabled) }
    }

    fun toggleDemoProfile(load: Boolean) {
        viewModelScope.launch {
            if (load) {
                repository.loadDemoProfileData()
                preferencesRepository.setDemoProfileLoaded(true)
                preferencesRepository.setOnboardingCompleted(true)
                showBanner("Demo profile loaded locally (Lyra)")
            } else {
                repository.clearAllLocalData()
                preferencesRepository.setDemoProfileLoaded(false)
                showBanner("Demo profile cleared")
            }
        }
    }

    // --- Optional Google Sign-In & Cloud Firestore Sync ---
    fun signInWithGoogle(activityContext: Context) {
        if (ephemeral.value.isAuthBusy) return
        viewModelScope.launch {
            ephemeral.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            val result = authGateway.signInWithGoogle(activityContext)
            result.fold(
                onSuccess = { user ->
                    ephemeral.update {
                        it.copy(
                            isAuthBusy = false,
                            authErrorMessage = null,
                            statusBanner = "Signed in as ${user.email ?: user.displayName ?: "Google User"}"
                        )
                    }
                },
                onFailure = { error ->
                    ephemeral.update {
                        it.copy(
                            isAuthBusy = false,
                            authErrorMessage = error.message ?: "Google Sign-In did not complete."
                        )
                    }
                }
            )
        }
    }

    fun signOut(context: Context) {
        if (ephemeral.value.isAuthBusy) return
        viewModelScope.launch {
            ephemeral.update { it.copy(isAuthBusy = true, authErrorMessage = null) }
            preferencesRepository.setCloudSyncEnabled(false)
            authGateway.signOut(context).fold(
                onSuccess = {
                    ephemeral.update {
                        it.copy(
                            isAuthBusy = false,
                            statusBanner = "Signed out · Local-only mode active"
                        )
                    }
                },
                onFailure = { err ->
                    ephemeral.update {
                        it.copy(
                            isAuthBusy = false,
                            authErrorMessage = err.message ?: "Sign-out failed."
                        )
                    }
                }
            )
        }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            if (enabled && !authGateway.isSignedIn) {
                showBanner("Sign in with Google first to enable optional Cloud Sync")
                return@launch
            }
            preferencesRepository.setCloudSyncEnabled(enabled)
            if (enabled) {
                syncNow()
            } else {
                showBanner("Cloud sync paused · changes stay local on-device")
            }
        }
    }

    fun syncNow() {
        viewModelScope.launch {
            if (!authGateway.isSignedIn) {
                showBanner("Sign in with Google first to sync to Firestore")
                return@launch
            }
            val current = uiState.value
            val result = cloudSyncGateway.syncLocalSnapshot(
                facts = current.userFacts,
                responses = current.responses,
                hypotheses = current.hypotheses,
                memories = current.memories
            )
            result.fold(
                onSuccess = { summary ->
                    preferencesRepository.setLastSyncTimestamp(summary.syncedAtMillis)
                    showBanner(
                        "Synced ${summary.responsesSynced} responses & ${summary.confirmedMemoriesSynced} confirmed memories"
                    )
                },
                onFailure = { err ->
                    showBanner("Cloud sync failed: ${err.message ?: "check connection"}")
                }
            )
        }
    }

    fun pullFromCloud() {
        viewModelScope.launch {
            if (!authGateway.isSignedIn) {
                showBanner("Sign in with Google first to pull cloud backup")
                return@launch
            }
            cloudSyncGateway.pullRemoteSnapshot().fold(
                onSuccess = { snapshot ->
                    val merged = repository.mergeRemoteSnapshot(snapshot)
                    preferencesRepository.setLastSyncTimestamp(System.currentTimeMillis())
                    showBanner("Pulled & merged $merged cloud records into local vault")
                },
                onFailure = { err ->
                    showBanner("Cloud pull failed: ${err.message ?: "check connection"}")
                }
            )
        }
    }

    private suspend fun maybeAutoSyncToCloud() {
        val state = uiState.value
        if (state.preferences.cloudSyncEnabled && authGateway.isSignedIn) {
            cloudSyncGateway.syncLocalSnapshot(
                facts = state.userFacts,
                responses = state.responses,
                hypotheses = state.hypotheses,
                memories = state.memories
            ).onSuccess { summary ->
                preferencesRepository.setLastSyncTimestamp(summary.syncedAtMillis)
            }
        }
    }

    fun generateJsonExport() {
        viewModelScope.launch {
            val json = repository.exportAllDataAsJson()
            ephemeral.update { it.copy(exportedJsonPreview = json) }
        }
    }

    fun dismissJsonExport() {
        ephemeral.update { it.copy(exportedJsonPreview = null) }
    }

    fun resetAllLocalData(reopenOnboarding: Boolean) {
        viewModelScope.launch {
            repository.clearAllLocalData()
            preferencesRepository.resetPreferences()
            if (!reopenOnboarding) {
                preferencesRepository.setOnboardingCompleted(true)
            }
            ephemeral.update {
                EphemeralUiState(statusBanner = "All local data wiped from this device")
            }
        }
    }

    fun dismissBanner() {
        ephemeral.update { it.copy(statusBanner = null) }
    }

    private fun showBanner(message: String) {
        ephemeral.update { it.copy(statusBanner = message) }
    }

    private suspend fun persistProposedHypothesis(
        update: ProposedHypothesisUpdate,
        responseCount: Int,
        now: Long
    ) {
        val existingId = uiState.value.hypotheses.firstOrNull { it.dimension == update.dimension }?.id ?: 0L
        repository.upsertHypothesis(
            PersonalityHypothesis(
                id = existingId,
                dimension = update.dimension,
                title = update.title,
                interpretation = update.interpretation,
                supportingEvidence = update.supportingEvidence,
                uncertaintyNote = update.uncertaintyNote,
                confidenceLabel = update.confidenceLabel,
                responseCount = responseCount,
                spectrumScore = update.spectrumScore.coerceIn(0f, 1f),
                updatedAt = now
            )
        )
    }

    private suspend fun saveCandidateMemoriesPendingReview(
        candidates: List<SuggestedMemory>,
        now: Long
    ): Int {
        if (candidates.isEmpty()) return 0
        val existingNormalized = uiState.value.memories
            .map { it.content.lowercase().trim() }
            .toMutableSet()
        var saved = 0
        candidates.forEach { candidate ->
            val norm = candidate.content.lowercase().trim()
            if (norm.length >= 8 && norm !in existingNormalized) {
                repository.saveMemory(
                    MemoryRecord(
                        category = candidate.category.ifBlank { "Reflection" },
                        content = candidate.content,
                        source = MemorySource.GEMINI_PROPOSED,
                        evidence = candidate.evidence,
                        confidenceLabel = candidate.confidenceLabel,
                        createdAt = now,
                        updatedAt = now,
                        isConfirmed = false, // Always requires explicit user confirmation
                        privacyLevel = PrivacyLevel.COMPANION_CONTEXT
                    )
                )
                existingNormalized.add(norm)
                saved++
            }
        }
        return saved
    }

    private fun buildCurrentAiContext(): AiContext {
        val state = uiState.value
        return AiContext(
            userFacts = state.userFacts,
            dimensionSummaries = state.dimensionSummaries,
            hypotheses = state.hypotheses,
            confirmedMemories = state.memories.filter {
                it.isConfirmed && it.privacyLevel != PrivacyLevel.PRIVATE_DEVICE_ONLY
            },
            astrologyProfile = state.astrologyProfile,
            recentMessages = state.chatMessages.takeLast(10),
            allowContextUse = state.preferences.companionContextEnabled,
            allowSymbolicCosmos = state.preferences.symbolicCosmosEnabled
        )
    }

    private data class RepoSnapshot(
        val facts: List<UserFact>,
        val responses: List<QuestionnaireResponse>,
        val hypotheses: List<PersonalityHypothesis>,
        val memories: List<MemoryRecord>,
        val messages: List<ChatMessage>
    )

    companion object {
        private const val TAG = "InnerverseViewModel"

        fun factory(
            repository: InnerverseRepository,
            preferencesRepository: PreferencesRepository,
            geminiAiProvider: AiProvider,
            offlineAiProvider: AiProvider,
            cloudSyncGateway: CloudSyncGateway,
            authGateway: AuthGateway
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return InnerverseViewModel(
                    repository = repository,
                    preferencesRepository = preferencesRepository,
                    geminiAiProvider = geminiAiProvider,
                    offlineAiProvider = offlineAiProvider,
                    cloudSyncGateway = cloudSyncGateway,
                    authGateway = authGateway
                ) as T
            }
        }
    }
}
