package com.innerverse.app.data.repository

import com.innerverse.app.data.local.ChatMessageEntity
import com.innerverse.app.data.local.InnerverseDao
import com.innerverse.app.data.local.MemoryRecordEntity
import com.innerverse.app.data.local.PersonalityHypothesisEntity
import com.innerverse.app.data.local.QuestionnaireResponseEntity
import com.innerverse.app.data.local.UserFactEntity
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.ChatRole
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.FactCategory
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.MemorySource
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.RemoteCloudSnapshot
import com.innerverse.app.domain.model.UserFact
import com.innerverse.app.domain.repository.InnerverseRepository
import com.innerverse.app.domain.usecase.AdaptiveDiscoveryEngine
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

class LocalInnerverseRepository(
    private val dao: InnerverseDao
) : InnerverseRepository {

    override val userFacts: Flow<List<UserFact>> =
        dao.observeUserFacts().map { list -> list.map { it.toDomain() } }

    override val questionnaireResponses: Flow<List<QuestionnaireResponse>> =
        dao.observeResponses().map { list -> list.map { it.toDomain() } }

    override val personalityHypotheses: Flow<List<PersonalityHypothesis>> =
        dao.observeHypotheses().map { list -> list.map { it.toDomain() } }

    override val memoryRecords: Flow<List<MemoryRecord>> =
        dao.observeMemories().map { list -> list.map { it.toDomain() } }

    override val chatMessages: Flow<List<ChatMessage>> =
        dao.observeChatMessages().map { list -> list.map { it.toDomain() } }

    override suspend fun upsertFact(fact: UserFact) {
        dao.upsertUserFact(fact.toEntity())
    }

    override suspend fun upsertFacts(facts: List<UserFact>) {
        if (facts.isEmpty()) return
        dao.upsertUserFacts(facts.map { it.toEntity() })
    }

    override suspend fun deleteFactByKey(key: String) {
        dao.deleteUserFactByKey(key)
    }

    override suspend fun saveQuestionnaireResponse(response: QuestionnaireResponse) {
        dao.insertResponse(response.toEntity())
    }

    override suspend fun upsertHypothesis(hypothesis: PersonalityHypothesis) {
        dao.upsertHypothesis(hypothesis.toEntity())
    }

    override suspend fun saveMemory(memory: MemoryRecord): Long {
        return dao.insertMemory(memory.toEntity())
    }

    override suspend fun updateMemoryConfirmation(id: Long, confirmed: Boolean) {
        dao.updateMemoryConfirmation(id, confirmed, System.currentTimeMillis())
    }

    override suspend fun updateMemoryPrivacy(id: Long, privacyLevel: PrivacyLevel) {
        dao.updateMemoryPrivacy(id, privacyLevel.name, System.currentTimeMillis())
    }

    override suspend fun updateMemoryDetails(
        id: Long,
        category: String,
        content: String,
        privacyLevel: PrivacyLevel
    ) {
        dao.updateMemoryDetails(
            id = id,
            category = category.trim().ifBlank { "Reflection" },
            content = content.trim(),
            privacyLevel = privacyLevel.name,
            updatedAt = System.currentTimeMillis()
        )
    }

    override suspend fun deleteMemory(id: Long) {
        dao.deleteMemoryById(id)
    }

    override suspend fun insertChatMessage(message: ChatMessage): Long {
        return dao.insertChatMessage(message.toEntity())
    }

    override suspend fun updateChatMessage(message: ChatMessage) {
        dao.updateChatMessage(message.toEntity())
    }

    override suspend fun markMessageMemorySaved(messageId: Long, memoryId: Long) {
        dao.markMessageMemorySaved(messageId, memoryId)
    }

    override suspend fun clearChatHistory() {
        dao.clearChatMessages()
    }

    override suspend fun mergeRemoteSnapshot(snapshot: RemoteCloudSnapshot): Int {
        var mergedCount = 0

        // 1. Merge user facts (remote updates existing keys or fills missing facts)
        val localFactsByKey = dao.getAllUserFactsOnce().associateBy { it.factKey }
        snapshot.facts.forEach { remoteFact ->
            val local = localFactsByKey[remoteFact.key]
            if (local == null || remoteFact.updatedAt >= local.updatedAt) {
                dao.upsertUserFact(
                    remoteFact.copy(id = local?.id ?: 0).toEntity()
                )
                mergedCount++
            }
        }

        // 2. Merge questionnaire responses deduplicated by questionId + answeredAt
        val existingRespKeys = dao.getAllResponsesOnce()
            .map { "${it.questionId}_${it.answeredAt}" }
            .toSet()
        snapshot.responses.forEach { remoteResp ->
            val key = "${remoteResp.questionId}_${remoteResp.answeredAt}"
            if (key !in existingRespKeys) {
                dao.insertResponse(remoteResp.copy(id = 0).toEntity())
                mergedCount++
            }
        }

        // 3. Merge hypotheses by dimension if newer
        val localHypByDim = dao.getAllHypothesesOnce().associateBy { it.dimension }
        snapshot.hypotheses.forEach { remoteHyp ->
            val local = localHypByDim[remoteHyp.dimension.name]
            if (local == null || remoteHyp.updatedAt >= local.updatedAt) {
                dao.upsertHypothesis(remoteHyp.copy(id = local?.id ?: 0).toEntity())
                mergedCount++
            }
        }

        // 4. Merge confirmed memories deduplicated by normalized category + content
        val existingMemKeys = dao.getAllMemoriesOnce()
            .map { "${it.category.lowercase().trim()}|${it.content.lowercase().trim()}" }
            .toSet()
        snapshot.confirmedMemories.forEach { remoteMem ->
            val key = "${remoteMem.category.lowercase().trim()}|${remoteMem.content.lowercase().trim()}"
            if (key !in existingMemKeys) {
                dao.insertMemory(remoteMem.copy(id = 0, isConfirmed = true).toEntity())
                mergedCount++
            }
        }

        return mergedCount
    }

    override suspend fun exportAllDataAsJson(): String {
        val facts = dao.getAllUserFactsOnce()
        val responses = dao.getAllResponsesOnce()
        val hypotheses = dao.getAllHypothesesOnce()
        val memories = dao.getAllMemoriesOnce()
        val messages = dao.getAllChatMessagesOnce()

        val root = JSONObject().apply {
            put("app", "Innerverse")
            put("version", "0.1.0-alpha")
            put("storageMode", "local_room_sqlite")
            put("exportedAt", Instant.now().toString())

            put("userFacts", JSONArray().apply {
                facts.forEach { f ->
                    put(JSONObject().apply {
                        put("key", f.factKey)
                        put("label", f.label)
                        put("value", f.value)
                        put("category", f.category)
                        put("updatedAt", f.updatedAt)
                    })
                }
            })

            put("questionnaireResponses", JSONArray().apply {
                responses.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("questionId", r.questionId)
                        put("dimension", r.dimension)
                        put("questionType", r.questionType)
                        put("prompt", r.promptSnapshot)
                        put("answer", r.answerText)
                        if (r.normalizedScore != null) put("normalizedScore", r.normalizedScore)
                        put("answeredAt", r.answeredAt)
                    })
                }
            })

            put("personalityHypotheses", JSONArray().apply {
                hypotheses.forEach { h ->
                    put(JSONObject().apply {
                        put("dimension", h.dimension)
                        put("title", h.title)
                        put("interpretation", h.interpretation)
                        put("supportingEvidence", h.supportingEvidence)
                        put("uncertaintyNote", h.uncertaintyNote)
                        put("confidenceLabel", h.confidenceLabel)
                        put("responseCount", h.responseCount)
                        put("spectrumScore", h.spectrumScore)
                        put("updatedAt", h.updatedAt)
                    })
                }
            })

            put("memoryRecords", JSONArray().apply {
                memories.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("category", m.category)
                        put("content", m.content)
                        put("source", m.source)
                        put("evidence", m.evidence)
                        put("confidenceLabel", m.confidenceLabel)
                        put("isConfirmed", m.isConfirmed)
                        put("privacyLevel", m.privacyLevel)
                        put("createdAt", m.createdAt)
                        put("updatedAt", m.updatedAt)
                    })
                }
            })

            put("companionMessages", JSONArray().apply {
                messages.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("role", c.role)
                        put("content", c.content)
                        put("timestamp", c.timestamp)
                        put("regenerationCount", c.regenerationCount)
                        put("savedMemoryId", c.savedMemoryId ?: JSONObject.NULL)
                    })
                }
            })
        }

        return root.toString(2)
    }

    override suspend fun clearAllLocalData() {
        dao.clearUserFacts()
        dao.clearResponses()
        dao.clearHypotheses()
        dao.clearMemories()
        dao.clearChatMessages()
    }

    /**
     * Populates a transparent sample profile ONLY when the user explicitly toggles
     * "Load Demo Profile" in Profile settings.
     */
    override suspend fun loadDemoProfileData() {
        val now = System.currentTimeMillis()
        clearAllLocalData()

        val demoFacts = listOf(
            UserFact(0, FactKeys.PREFERRED_NAME, "Preferred Name", "Lyra", FactCategory.IDENTITY, now),
            UserFact(0, FactKeys.PRONOUNS, "Pronouns", "she/they", FactCategory.IDENTITY, now),
            UserFact(0, FactKeys.BIRTH_DATE, "Date of Birth", "1996-11-08", FactCategory.BIRTH, now),
            UserFact(0, FactKeys.BIRTH_TIME, "Birth Time", "06:40", FactCategory.BIRTH, now),
            UserFact(0, FactKeys.BIRTH_TIME_UNKNOWN, "Birth Time Unknown", "false", FactCategory.BIRTH, now),
            UserFact(0, FactKeys.BIRTH_PLACE, "Birthplace", "Portland, OR", FactCategory.BIRTH, now),
            UserFact(0, FactKeys.INTERESTS, "Interests", "Astronomy, phenomenology, acoustic music, nocturnal walks", FactCategory.INTERESTS, now),
            UserFact(0, FactKeys.EXPLORATION_GOALS, "Exploration Goals", "Clarify creative direction without rushing uncertain seasons", FactCategory.GOALS, now)
        )
        upsertFacts(demoFacts)

        val demoResponses = listOf(
            QuestionnaireResponse(
                questionId = "cur_01",
                dimension = DiscoveryDimension.CURIOSITY,
                questionType = QuestionType.MULTIPLE_CHOICE,
                promptSnapshot = "When an unfamiliar topic catches your attention late at night, what usually happens next?",
                answerText = "Follow five connected rabbit holes — Breadth and unexpected links energize me",
                normalizedScore = 0.9f,
                answeredAt = now - 300_000L
            ),
            QuestionnaireResponse(
                questionId = "dec_01",
                dimension = DiscoveryDimension.DECISION_MAKING,
                questionType = QuestionType.SCENARIO,
                promptSnapshot = "Two meaningful opportunities appear at once—one looks stronger on paper, the other feels quietly magnetic. How do you decide?",
                answerText = "Compare facts, then check gut alignment — Logic and intuition must both consent",
                normalizedScore = 0.55f,
                answeredAt = now - 200_000L
            ),
            QuestionnaireResponse(
                questionId = "unc_02",
                dimension = DiscoveryDimension.UNCERTAINTY_TOLERANCE,
                questionType = QuestionType.RATING_SCALE,
                promptSnapshot = "How comfortable are you holding an unresolved question without rushing to close it?",
                answerText = "4 / 5 — Comfortable in mystery",
                normalizedScore = 0.75f,
                answeredAt = now - 100_000L
            )
        )
        demoResponses.forEach { saveQuestionnaireResponse(it) }

        demoResponses.groupBy { it.dimension }.forEach { (dim, list) ->
            AdaptiveDiscoveryEngine.synthesizeHypothesis(dim, list, now)?.let { upsertHypothesis(it) }
        }

        saveMemory(
            MemoryRecord(
                category = "Intention",
                content = "Wants to treat creative uncertainty as open sky rather than a problem to solve overnight.",
                source = MemorySource.ONBOARDING,
                evidence = "Explicitly noted in demo onboarding exploration goals",
                confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                createdAt = now - 250_000L,
                updatedAt = now - 250_000L,
                isConfirmed = true,
                privacyLevel = PrivacyLevel.COMPANION_CONTEXT
            )
        )
        saveMemory(
            MemoryRecord(
                category = "Rhythm",
                content = "Clear thinking arrives most easily during quiet early mornings or late-night walks.",
                source = MemorySource.COMPANION_CHAT,
                evidence = "Saved from sample reflective conversation",
                confidenceLabel = ConfidenceLabel.EMERGING_SIGNAL,
                createdAt = now - 150_000L,
                updatedAt = now - 150_000L,
                isConfirmed = false,
                privacyLevel = PrivacyLevel.COMPANION_CONTEXT
            )
        )

        insertChatMessage(
            ChatMessage(
                role = ChatRole.COMPANION,
                content = "Welcome back, Lyra. This sample profile is stored locally on-device so you can explore Discover, Cosmos, and Memory tools right away. You can reset all local data anytime in Profile.",
                timestamp = now - 60_000L,
                referencedSignals = listOf("Demo Profile Active", "Local Room Storage")
            )
        )
    }

    // --- Mappers ---
    private fun UserFactEntity.toDomain() = UserFact(
        id = id,
        key = factKey,
        label = label,
        value = value,
        category = runCatching { FactCategory.valueOf(category) }.getOrDefault(FactCategory.IDENTITY),
        updatedAt = updatedAt
    )

    private fun UserFact.toEntity() = UserFactEntity(
        id = id,
        factKey = key,
        label = label,
        value = value,
        category = category.name,
        updatedAt = updatedAt
    )

    private fun QuestionnaireResponseEntity.toDomain() = QuestionnaireResponse(
        id = id,
        questionId = questionId,
        dimension = runCatching { DiscoveryDimension.valueOf(dimension) }.getOrDefault(DiscoveryDimension.CURIOSITY),
        questionType = runCatching { QuestionType.valueOf(questionType) }.getOrDefault(QuestionType.MULTIPLE_CHOICE),
        promptSnapshot = promptSnapshot,
        answerText = answerText,
        normalizedScore = normalizedScore,
        answeredAt = answeredAt
    )

    private fun QuestionnaireResponse.toEntity() = QuestionnaireResponseEntity(
        id = id,
        questionId = questionId,
        dimension = dimension.name,
        questionType = questionType.name,
        promptSnapshot = promptSnapshot,
        answerText = answerText,
        normalizedScore = normalizedScore,
        answeredAt = answeredAt
    )

    private fun PersonalityHypothesisEntity.toDomain() = PersonalityHypothesis(
        id = id,
        dimension = runCatching { DiscoveryDimension.valueOf(dimension) }.getOrDefault(DiscoveryDimension.CURIOSITY),
        title = title,
        interpretation = interpretation,
        supportingEvidence = supportingEvidence,
        uncertaintyNote = uncertaintyNote,
        confidenceLabel = runCatching { ConfidenceLabel.valueOf(confidenceLabel) }.getOrDefault(ConfidenceLabel.EARLY_HYPOTHESIS),
        responseCount = responseCount,
        spectrumScore = spectrumScore,
        updatedAt = updatedAt
    )

    private fun PersonalityHypothesis.toEntity() = PersonalityHypothesisEntity(
        id = id,
        dimension = dimension.name,
        title = title,
        interpretation = interpretation,
        supportingEvidence = supportingEvidence,
        uncertaintyNote = uncertaintyNote,
        confidenceLabel = confidenceLabel.name,
        responseCount = responseCount,
        spectrumScore = spectrumScore,
        updatedAt = updatedAt
    )

    private fun MemoryRecordEntity.toDomain() = MemoryRecord(
        id = id,
        category = category,
        content = content,
        source = runCatching { MemorySource.valueOf(source) }.getOrDefault(MemorySource.USER_MANUAL),
        evidence = evidence,
        confidenceLabel = runCatching { ConfidenceLabel.valueOf(confidenceLabel) }.getOrDefault(ConfidenceLabel.EMERGING_SIGNAL),
        createdAt = createdAt,
        updatedAt = updatedAt,
        isConfirmed = isConfirmed,
        privacyLevel = runCatching { PrivacyLevel.valueOf(privacyLevel) }.getOrDefault(PrivacyLevel.COMPANION_CONTEXT)
    )

    private fun MemoryRecord.toEntity() = MemoryRecordEntity(
        id = id,
        category = category,
        content = content,
        source = source.name,
        evidence = evidence,
        confidenceLabel = confidenceLabel.name,
        createdAt = createdAt,
        updatedAt = updatedAt,
        isConfirmed = isConfirmed,
        privacyLevel = privacyLevel.name
    )

    private fun ChatMessageEntity.toDomain() = ChatMessage(
        id = id,
        role = runCatching { ChatRole.valueOf(role) }.getOrDefault(ChatRole.COMPANION),
        content = content,
        timestamp = timestamp,
        regenerationCount = regenerationCount,
        sourcePrompt = sourcePrompt,
        referencedSignals = referencedSignalsSerialized.split("||").filter { it.isNotBlank() },
        suggestedMemoryContent = suggestedMemoryContent,
        suggestedMemoryCategory = suggestedMemoryCategory,
        savedMemoryId = savedMemoryId
    )

    private fun ChatMessage.toEntity() = ChatMessageEntity(
        id = id,
        role = role.name,
        content = content,
        timestamp = timestamp,
        regenerationCount = regenerationCount,
        sourcePrompt = sourcePrompt,
        referencedSignalsSerialized = referencedSignals.joinToString("||"),
        suggestedMemoryContent = suggestedMemoryContent,
        suggestedMemoryCategory = suggestedMemoryCategory,
        savedMemoryId = savedMemoryId
    )
}
