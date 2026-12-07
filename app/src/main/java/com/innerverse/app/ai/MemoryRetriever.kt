package com.innerverse.app.ai

import com.innerverse.app.astrology.AstrologyProfile
import com.innerverse.app.domain.model.ChatMessage
import com.innerverse.app.domain.model.DimensionSummary
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.UserFact

data class RetrievalBudget(
    val maxFacts: Int = 4,
    val maxMemories: Int = 4,
    val maxHypotheses: Int = 3,
    val maxRecentMessages: Int = 4
)

data class RetrievedContext(
    val selectedFacts: List<UserFact>,
    val selectedMemories: List<MemoryRecord>,
    val selectedHypotheses: List<PersonalityHypothesis>,
    val recentMessages: List<ChatMessage>,
    val underExploredDimensions: List<DimensionSummary>,
    val symbolicAstrology: AstrologyProfile?,
    val totalAvailableFacts: Int,
    val totalAvailableConfirmedMemories: Int,
    val totalAvailableHypotheses: Int,
    val transparencyBadges: List<String>
) {
    /**
     * Produces a compact, token-efficient context block for Gemini requests
     * instead of sending the user's entire local database history.
     */
    fun toCompactPromptBlock(): String = buildString {
        appendLine("=== RETRIEVED USER CONTEXT (SELECTIVE SUBSET) ===")
        if (selectedFacts.isNotEmpty()) {
            appendLine("User Facts (Explicit, user-authored):")
            selectedFacts.forEach { fact ->
                appendLine("- ${fact.label}: ${fact.value.take(160)}")
            }
        } else {
            appendLine("User Facts: none selected or provided.")
        }

        if (selectedMemories.isNotEmpty()) {
            appendLine("Confirmed Memories (User-approved, non-private):")
            selectedMemories.forEach { mem ->
                appendLine("- [${mem.category}] ${mem.content.take(200)} (evidence: ${mem.evidence.take(100)})")
            }
        } else {
            appendLine("Confirmed Memories: none relevant to this turn.")
        }

        if (selectedHypotheses.isNotEmpty()) {
            appendLine("Working Hypotheses (Tentative — NEVER treat as absolute facts):")
            selectedHypotheses.forEach { hyp ->
                appendLine(
                    "- ${hyp.dimension.name} | ${hyp.title} (${hyp.confidenceLabel.name}, ${hyp.responseCount} responses): " +
                        "${hyp.interpretation.take(180)} | Evidence: ${hyp.supportingEvidence.take(140)} | Uncertainty: ${hyp.uncertaintyNote.take(140)}"
                )
            }
        } else {
            appendLine("Working Hypotheses: none yet.")
        }

        if (underExploredDimensions.isNotEmpty()) {
            appendLine("Under-Explored Discovery Dimensions (prioritize for suggestedFollowUp):")
            underExploredDimensions.forEach { sum ->
                appendLine("- ${sum.dimension.name} (${sum.dimension.title}): ${sum.responseCount} responses so far")
            }
        }

        if (symbolicAstrology != null) {
            val sign = symbolicAstrology.sunSign
            appendLine(
                "Optional Symbolic Cosmos Lens (NOT scientific): Sun in ${sign.displayName} " +
                    "(${sign.element.displayName}, ${sign.modality.displayName}; keywords: ${sign.keywords.joinToString(", ")})"
            )
        }

        if (recentMessages.isNotEmpty()) {
            appendLine("Recent Dialogue Window (last ${recentMessages.size} turns):")
            recentMessages.forEach { msg ->
                appendLine("- ${msg.role.name}: ${msg.content.take(220)}")
            }
        }
    }
}

/**
 * Context-efficient retrieval engine that selects only the most relevant UserFacts,
 * confirmed non-private MemoryRecords, and active PersonalityHypotheses for the
 * current conversation or discovery turn.
 */
object MemoryRetriever {

    private val stopWords = setOf(
        "the", "and", "for", "with", "that", "this", "from", "have", "about",
        "what", "when", "where", "which", "your", "you", "are", "was", "were",
        "into", "just", "like", "more", "some", "very", "feel", "really", "been",
        "being", "they", "them", "their", "there", "here", "would", "could", "should"
    )

    private val dimensionKeywords: Map<DiscoveryDimension, Set<String>> = mapOf(
        DiscoveryDimension.CURIOSITY to setOf("curious", "curiosity", "wonder", "learn", "explore", "question", "rabbit", "topic", "idea"),
        DiscoveryDimension.INDEPENDENCE to setOf("independent", "independence", "alone", "solitude", "autonomy", "agency", "self", "boundary", "own"),
        DiscoveryDimension.EMOTIONAL_EXPRESSION to setOf("emotion", "emotional", "feeling", "feelings", "sad", "anxious", "calm", "joy", "anger", "vulnerable", "share"),
        DiscoveryDimension.DECISION_MAKING to setOf("decide", "decision", "choice", "choose", "option", "crossroads", "logic", "intuition", "gut", "tradeoff"),
        DiscoveryDimension.UNCERTAINTY_TOLERANCE to setOf("uncertain", "uncertainty", "unknown", "ambiguous", "mystery", "unsure", "plan", "unplanned", "clarity"),
        DiscoveryDimension.STRUCTURE to setOf("structure", "routine", "ritual", "schedule", "habit", "rhythm", "flow", "spontaneous", "checklist", "organize"),
        DiscoveryDimension.COMMUNICATION to setOf("communicate", "communication", "talk", "listen", "conversation", "dialogue", "speak", "words", "understood", "group")
    )

    fun retrieve(
        queryText: String,
        context: AiContext,
        targetDimension: DiscoveryDimension? = null,
        budget: RetrievalBudget = RetrievalBudget()
    ): RetrievedContext {
        val underExplored = context.dimensionSummaries
            .sortedWith(compareBy<DimensionSummary> { it.responseCount }.thenBy { it.dimension.ordinal })
            .take(3)

        if (!context.allowContextUse) {
            return RetrievedContext(
                selectedFacts = emptyList(),
                selectedMemories = emptyList(),
                selectedHypotheses = emptyList(),
                recentMessages = emptyList(),
                underExploredDimensions = underExplored,
                symbolicAstrology = null,
                totalAvailableFacts = context.userFacts.size,
                totalAvailableConfirmedMemories = 0,
                totalAvailableHypotheses = context.hypotheses.size,
                transparencyBadges = listOf("Privacy mode · 0 stored records sent")
            )
        }

        val queryTokens = tokenize(queryText)
        val inferredDimensions = inferRelevantDimensions(queryTokens, targetDimension)

        // 1. Score and select UserFacts (exclude blank & internal helper flags)
        val eligibleFacts = context.userFacts.filter {
            it.value.isNotBlank() && it.key != FactKeys.BIRTH_TIME_UNKNOWN
        }
        val selectedFacts = eligibleFacts
            .map { fact ->
                val factTokens = tokenize("${fact.label} ${fact.value} ${fact.category.displayName}")
                var score = overlapScore(queryTokens, factTokens) * 3.0
                if (fact.key == FactKeys.PREFERRED_NAME) score += 2.5
                if (fact.key == FactKeys.EXPLORATION_GOALS) score += 1.6
                if (fact.key == FactKeys.INTERESTS && queryTokens.isNotEmpty()) score += 0.6
                if (fact.key == FactKeys.BIRTH_DATE && queryTokens.any { it in setOf("astro", "astrology", "sign", "cosmos", "zodiac", "sun") }) {
                    score += 3.0
                }
                fact to score
            }
            .sortedWith(compareByDescending<Pair<UserFact, Double>> { it.second }.thenByDescending { it.first.updatedAt })
            .take(budget.maxFacts)
            .map { it.first }

        // 2. Score and select strictly CONFIRMED, NON-PRIVATE MemoryRecords
        val confirmedEligibleMemories = context.confirmedMemories.filter {
            it.isConfirmed && it.privacyLevel != PrivacyLevel.PRIVATE_DEVICE_ONLY
        }
        val now = System.currentTimeMillis()
        val selectedMemories = confirmedEligibleMemories
            .map { mem ->
                val memTokens = tokenize("${mem.category} ${mem.content} ${mem.evidence}")
                var score = overlapScore(queryTokens, memTokens) * 4.0
                // Dimension keyword match bonus
                inferredDimensions.forEach { dim ->
                    val kws = dimensionKeywords[dim].orEmpty()
                    if (memTokens.any { it in kws }) score += 1.5
                }
                // Gentle recency tiebreaker (0..0.8)
                val ageDays = ((now - mem.updatedAt).coerceAtLeast(0L) / 86_400_000.0)
                score += (0.8 / (1.0 + ageDays / 7.0))
                mem to score
            }
            .sortedWith(compareByDescending<Pair<MemoryRecord, Double>> { it.second }.thenByDescending { it.first.updatedAt })
            .take(budget.maxMemories)
            .map { it.first }

        // 3. Score and select active PersonalityHypotheses
        val selectedHypotheses = context.hypotheses
            .map { hyp ->
                val hypTokens = tokenize("${hyp.dimension.title} ${hyp.title} ${hyp.interpretation} ${hyp.supportingEvidence}")
                var score = overlapScore(queryTokens, hypTokens) * 3.5
                if (hyp.dimension == targetDimension) score += 5.0
                if (hyp.dimension in inferredDimensions) score += 2.5
                score += (hyp.responseCount.coerceAtMost(5) * 0.25)
                hyp to score
            }
            .sortedWith(compareByDescending<Pair<PersonalityHypothesis, Double>> { it.second }.thenByDescending { it.first.updatedAt })
            .take(budget.maxHypotheses)
            .map { it.first }

        // 4. Trim chat history strictly to recent window
        val trimmedMessages = context.recentMessages.takeLast(budget.maxRecentMessages)

        // 5. Symbolic astrology only if opted-in AND either explicitly mentioned or concise profile available
        val mentionsCosmos = queryTokens.any {
            it in setOf("astro", "astrology", "sign", "cosmos", "zodiac", "sun", "element", "modality")
        }
        val symbolicAstro = if (context.allowSymbolicCosmos && context.astrologyProfile != null && (mentionsCosmos || targetDimension == null)) {
            context.astrologyProfile
        } else {
            null
        }

        val badges = buildList {
            add("Context: ${selectedFacts.size}/${eligibleFacts.size} facts")
            add("${selectedMemories.size}/${confirmedEligibleMemories.size} memories")
            if (selectedHypotheses.isNotEmpty()) {
                add("${selectedHypotheses.size}/${context.hypotheses.size} hypotheses")
            }
            if (symbolicAstro != null && mentionsCosmos) {
                add("Symbolic ${symbolicAstro.sunSign.displayName}")
            }
        }

        return RetrievedContext(
            selectedFacts = selectedFacts,
            selectedMemories = selectedMemories,
            selectedHypotheses = selectedHypotheses,
            recentMessages = trimmedMessages,
            underExploredDimensions = underExplored,
            symbolicAstrology = symbolicAstro,
            totalAvailableFacts = eligibleFacts.size,
            totalAvailableConfirmedMemories = confirmedEligibleMemories.size,
            totalAvailableHypotheses = context.hypotheses.size,
            transparencyBadges = badges
        )
    }

    internal fun tokenize(text: String): Set<String> {
        return text
            .lowercase()
            .split(Regex("[^a-z0-9]+"))
            .asSequence()
            .filter { it.length >= 3 && it !in stopWords }
            .toSet()
    }

    private fun overlapScore(queryTokens: Set<String>, docTokens: Set<String>): Double {
        if (queryTokens.isEmpty() || docTokens.isEmpty()) return 0.0
        var matches = 0.0
        for (q in queryTokens) {
            if (q in docTokens) {
                matches += 1.0
            } else if (docTokens.any { it.startsWith(q.take(4)) && q.length >= 4 }) {
                matches += 0.45
            }
        }
        return matches / kotlin.math.sqrt(queryTokens.size.toDouble())
    }

    private fun inferRelevantDimensions(
        queryTokens: Set<String>,
        explicitTarget: DiscoveryDimension?
    ): Set<DiscoveryDimension> {
        val result = mutableSetOf<DiscoveryDimension>()
        if (explicitTarget != null) result.add(explicitTarget)
        dimensionKeywords.forEach { (dim, kws) ->
            if (queryTokens.any { it in kws }) {
                result.add(dim)
            }
        }
        return result
    }
}
