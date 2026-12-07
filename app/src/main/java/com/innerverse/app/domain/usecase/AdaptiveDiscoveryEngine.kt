package com.innerverse.app.domain.usecase

import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.DiscoveryQuestion
import com.innerverse.app.domain.model.PersonalityHypothesis
import com.innerverse.app.domain.model.QuestionOption
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.domain.model.QuestionnaireResponse

data class AdaptiveSelection(
    val question: DiscoveryQuestion,
    val selectionReason: String,
    val answeredInDimension: Int,
    val totalAnsweredUnique: Int,
    val totalBankSize: Int
)

/**
 * Adaptive questionnaire selector and hypothesis synthesizer.
 * Dynamically prioritizes dimensions with the fewest responses rather than random order.
 */
object AdaptiveDiscoveryEngine {

    val questionBank: List<DiscoveryQuestion> = listOf(
        // CURIOSITY
        DiscoveryQuestion(
            id = "cur_01",
            dimension = DiscoveryDimension.CURIOSITY,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "When an unfamiliar topic catches your attention late at night, what usually happens next?",
            subtitle = "Curiosity & Inquiry · Choice",
            options = listOf(
                QuestionOption("Follow five connected rabbit holes", "Breadth and unexpected links energize me", 0.9f),
                QuestionOption("Read one deep source carefully", "I prefer staying with a single thread", 0.45f),
                QuestionOption("Bookmark it for a dedicated time", "Curiosity fits better inside my rhythm", 0.25f),
                QuestionOption("Ask someone else how they see it", "Dialogue sharpens my wonder", 0.7f)
            )
        ),
        DiscoveryQuestion(
            id = "cur_02",
            dimension = DiscoveryDimension.CURIOSITY,
            type = QuestionType.RATING_SCALE,
            prompt = "How drawn are you to questions that have no single definitive answer?",
            subtitle = "Curiosity & Inquiry · Spectrum (1–5)",
            scaleMinLabel = "Prefer clear answers",
            scaleMaxLabel = "Love open mysteries"
        ),
        DiscoveryQuestion(
            id = "cur_03",
            dimension = DiscoveryDimension.CURIOSITY,
            type = QuestionType.FREE_TEXT,
            prompt = "What is one question about yourself or the world that you keep returning to lately?",
            subtitle = "Curiosity & Inquiry · Open Reflection"
        ),

        // INDEPENDENCE
        DiscoveryQuestion(
            id = "ind_01",
            dimension = DiscoveryDimension.INDEPENDENCE,
            type = QuestionType.SCENARIO,
            prompt = "You are starting a personal project that excites you, and a close friend suggests a very different direction. What feels truest?",
            subtitle = "Independence & Agency · Scenario",
            options = listOf(
                QuestionOption("Protect the original vision first", "I need room to test my own compass", 0.9f),
                QuestionOption("Weave their idea in if it fits", "Selective integration keeps agency intact", 0.65f),
                QuestionOption("Co-design it together from scratch", "Shared authorship sparks better work", 0.25f)
            )
        ),
        DiscoveryQuestion(
            id = "ind_02",
            dimension = DiscoveryDimension.INDEPENDENCE,
            type = QuestionType.RATING_SCALE,
            prompt = "How much solitude do you need each week to feel anchored in your own voice?",
            subtitle = "Independence & Agency · Spectrum (1–5)",
            scaleMinLabel = "Thrive in company",
            scaleMaxLabel = "Deep solitude essential"
        ),
        DiscoveryQuestion(
            id = "ind_03",
            dimension = DiscoveryDimension.INDEPENDENCE,
            type = QuestionType.FREE_TEXT,
            prompt = "Describe a moment when trusting your own judgment mattered—even if it felt quiet or unconventional.",
            subtitle = "Independence & Agency · Open Reflection"
        ),

        // EMOTIONAL EXPRESSION
        DiscoveryQuestion(
            id = "emo_01",
            dimension = DiscoveryDimension.EMOTIONAL_EXPRESSION,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "When a strong emotion arrives unexpectedly, what is your most natural first move?",
            subtitle = "Emotional Expression · Choice",
            options = listOf(
                QuestionOption("Step back and process privately", "Internal clarity comes before words", 0.2f),
                QuestionOption("Write, walk, or move through it", "Somatic or creative expression unlocks it", 0.55f),
                QuestionOption("Talk it through with someone trusted", "Voicing it aloud helps me understand it", 0.88f)
            )
        ),
        DiscoveryQuestion(
            id = "emo_02",
            dimension = DiscoveryDimension.EMOTIONAL_EXPRESSION,
            type = QuestionType.RATING_SCALE,
            prompt = "How transparent do your feelings tend to be to people you trust?",
            subtitle = "Emotional Expression · Spectrum (1–5)",
            scaleMinLabel = "Mostly inward",
            scaleMaxLabel = "Readily visible"
        ),
        DiscoveryQuestion(
            id = "emo_03",
            dimension = DiscoveryDimension.EMOTIONAL_EXPRESSION,
            type = QuestionType.SCENARIO,
            prompt = "Someone asks 'How are you really doing?' on a complex day. Which response sounds most like you?",
            subtitle = "Emotional Expression · Scenario",
            options = listOf(
                QuestionOption("Give a calm, brief summary for now", "I share deeper layers when ready", 0.25f),
                QuestionOption("Name the honest mix in a sentence", "Clear and grounded without oversharing", 0.6f),
                QuestionOption("Open the full story right away", "Candor creates closeness", 0.9f)
            )
        ),

        // DECISION MAKING
        DiscoveryQuestion(
            id = "dec_01",
            dimension = DiscoveryDimension.DECISION_MAKING,
            type = QuestionType.SCENARIO,
            prompt = "Two meaningful opportunities appear at once—one looks stronger on paper, the other feels quietly magnetic. How do you decide?",
            subtitle = "Decision-Making · Scenario",
            options = listOf(
                QuestionOption("Map criteria, trade-offs, and timelines", "Structured analysis brings confidence", 0.9f),
                QuestionOption("Sit with both for 48 hours and feel the pull", "Somatic resonance reveals what fits", 0.2f),
                QuestionOption("Compare facts, then check gut alignment", "Logic and intuition must both consent", 0.55f)
            )
        ),
        DiscoveryQuestion(
            id = "dec_02",
            dimension = DiscoveryDimension.DECISION_MAKING,
            type = QuestionType.RATING_SCALE,
            prompt = "When facing a major choice, how heavily do you lean on structured analysis over intuitive resonance?",
            subtitle = "Decision-Making · Spectrum (1–5)",
            scaleMinLabel = "Intuitive pull",
            scaleMaxLabel = "Analytical mapping"
        ),
        DiscoveryQuestion(
            id = "dec_03",
            dimension = DiscoveryDimension.DECISION_MAKING,
            type = QuestionType.FREE_TEXT,
            prompt = "What signal tells you that a decision you made was genuinely aligned with who you are?",
            subtitle = "Decision-Making · Open Reflection"
        ),

        // UNCERTAINTY TOLERANCE
        DiscoveryQuestion(
            id = "unc_01",
            dimension = DiscoveryDimension.UNCERTAINTY_TOLERANCE,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "When a plan unravels halfway through and the next chapter is unclear, what rises first?",
            subtitle = "Uncertainty Tolerance · Choice",
            options = listOf(
                QuestionOption("An urge to rebuild a solid map quickly", "Clarity restores calm", 0.2f),
                QuestionOption("Brief tension, then creative curiosity", "Ambiguity becomes workable after a breath", 0.6f),
                QuestionOption("Quiet relief at open possibility", "Unscripted space feels alive", 0.9f)
            )
        ),
        DiscoveryQuestion(
            id = "unc_02",
            dimension = DiscoveryDimension.UNCERTAINTY_TOLERANCE,
            type = QuestionType.RATING_SCALE,
            prompt = "How comfortable are you holding an unresolved question without rushing to close it?",
            subtitle = "Uncertainty Tolerance · Spectrum (1–5)",
            scaleMinLabel = "Prefer swift closure",
            scaleMaxLabel = "Comfortable in mystery"
        ),
        DiscoveryQuestion(
            id = "unc_03",
            dimension = DiscoveryDimension.UNCERTAINTY_TOLERANCE,
            type = QuestionType.SCENARIO,
            prompt = "You are invited on a trip where only the first day is planned. What is your honest reaction?",
            subtitle = "Uncertainty Tolerance · Scenario",
            options = listOf(
                QuestionOption("Excited—spontaneity is the point", "Emergence beats itinerary", 0.9f),
                QuestionOption("Fine if a few anchor points exist", "Light scaffolding keeps me relaxed", 0.55f),
                QuestionOption("I'd gently sketch options beforehand", "Preparation lets me enjoy the moment", 0.2f)
            )
        ),

        // STRUCTURE
        DiscoveryQuestion(
            id = "str_01",
            dimension = DiscoveryDimension.STRUCTURE,
            type = QuestionType.MULTIPLE_CHOICE,
            prompt = "Which rhythm brings out your clearest thinking and calmest energy?",
            subtitle = "Structure & Rhythm · Choice",
            options = listOf(
                QuestionOption("Predictable daily anchors & rituals", "Consistency protects my focus", 0.9f),
                QuestionOption("Loose themes with room to improvise", "Gentle rhythm without rigidity", 0.55f),
                QuestionOption("Following waves of inspiration", "Strict schedules dull my curiosity", 0.2f)
            )
        ),
        DiscoveryQuestion(
            id = "str_02",
            dimension = DiscoveryDimension.STRUCTURE,
            type = QuestionType.RATING_SCALE,
            prompt = "How helpful do structured systems and checklists feel in your daily life?",
            subtitle = "Structure & Rhythm · Spectrum (1–5)",
            scaleMinLabel = "Prefer fluid flow",
            scaleMaxLabel = "Love clear systems"
        ),
        DiscoveryQuestion(
            id = "str_03",
            dimension = DiscoveryDimension.STRUCTURE,
            type = QuestionType.FREE_TEXT,
            prompt = "What small daily ritual—or intentional lack of one—keeps you feeling grounded?",
            subtitle = "Structure & Rhythm · Open Reflection"
        ),

        // COMMUNICATION
        DiscoveryQuestion(
            id = "com_01",
            dimension = DiscoveryDimension.COMMUNICATION,
            type = QuestionType.SCENARIO,
            prompt = "In a thoughtful group conversation where everyone is speaking quickly, where do you naturally land?",
            subtitle = "Communication Style · Scenario",
            options = listOf(
                QuestionOption("Listen deeply, then offer one distilled thought", "Precision over volume", 0.2f),
                QuestionOption("Bridge viewpoints and ask clarifying questions", "Connecting threads keeps dialogue rich", 0.55f),
                QuestionOption("Think aloud and spark live back-and-forth", "Energy builds through expressive exchange", 0.9f)
            )
        ),
        DiscoveryQuestion(
            id = "com_02",
            dimension = DiscoveryDimension.COMMUNICATION,
            type = QuestionType.RATING_SCALE,
            prompt = "Do you tend to refine thoughts silently before speaking, or discover them through conversation?",
            subtitle = "Communication Style · Spectrum (1–5)",
            scaleMinLabel = "Refine silently first",
            scaleMaxLabel = "Think aloud in dialogue"
        ),
        DiscoveryQuestion(
            id = "com_03",
            dimension = DiscoveryDimension.COMMUNICATION,
            type = QuestionType.FREE_TEXT,
            prompt = "What kind of conversation makes you walk away feeling genuinely understood?",
            subtitle = "Communication Style · Open Reflection"
        )
    )

    fun selectNextQuestion(
        responses: List<QuestionnaireResponse>,
        skippedQuestionIds: Set<String> = emptySet(),
        preferredDimension: DiscoveryDimension? = null
    ): AdaptiveSelection {
        val countsByDimension = DiscoveryDimension.entries.associateWith { dim ->
            responses.count { it.dimension == dim }
        }
        val answeredIds = responses.map { it.questionId }.toSet()

        val candidatePool = if (preferredDimension != null) {
            val dimQuestions = questionBank.filter { it.dimension == preferredDimension }
            val unansweredInDim = dimQuestions.filter { it.id !in answeredIds && it.id !in skippedQuestionIds }
            unansweredInDim.ifEmpty { dimQuestions.filter { it.id !in skippedQuestionIds }.ifEmpty { dimQuestions } }
        } else {
            val sortedDimensions = DiscoveryDimension.entries.sortedWith(
                compareBy<DiscoveryDimension> { countsByDimension[it] ?: 0 }
                    .thenBy { dim -> responses.filter { it.dimension == dim }.maxOfOrNull { it.answeredAt } ?: 0L }
                    .thenBy { it.ordinal }
            )
            val chosenDim = sortedDimensions.firstOrNull { dim ->
                questionBank.any { it.dimension == dim && it.id !in answeredIds && it.id !in skippedQuestionIds }
            } ?: sortedDimensions.first()

            val unansweredInDim = questionBank.filter {
                it.dimension == chosenDim && it.id !in answeredIds && it.id !in skippedQuestionIds
            }
            unansweredInDim.ifEmpty {
                questionBank.filter { it.dimension == chosenDim }
            }
        }

        val selected = candidatePool.first()
        val dimCount = countsByDimension[selected.dimension] ?: 0
        val reason = when {
            preferredDimension != null ->
                "Focused on ${selected.dimension.title} ($dimCount responses recorded)"
            dimCount == 0 ->
                "Prioritized ${selected.dimension.title} — unexplored dimension (0 responses)"
            else ->
                "Balanced toward ${selected.dimension.title} — fewest responses so far ($dimCount)"
        }

        return AdaptiveSelection(
            question = selected,
            selectionReason = reason,
            answeredInDimension = dimCount,
            totalAnsweredUnique = answeredIds.size,
            totalBankSize = questionBank.size
        )
    }

    /**
     * Synthesizes a working PersonalityHypothesis for a dimension from its responses.
     * Explicitly preserves supporting evidence and uncertainty — never auto-promoted to UserFact.
     */
    fun synthesizeHypothesis(
        dimension: DiscoveryDimension,
        dimensionResponses: List<QuestionnaireResponse>,
        nowMillis: Long
    ): PersonalityHypothesis? {
        if (dimensionResponses.isEmpty()) return null

        val scored = dimensionResponses.mapNotNull { it.normalizedScore }
        val avgScore = if (scored.isNotEmpty()) scored.average().toFloat() else 0.5f
        val count = dimensionResponses.size

        val leaning = when {
            avgScore >= 0.67f -> dimension.highPole
            avgScore <= 0.35f -> dimension.lowPole
            else -> "Balanced between ${dimension.lowPole.lowercase()} & ${dimension.highPole.lowercase()}"
        }

        val title = "${dimension.shortLabel}: $leaning"

        val interpretation = when {
            scored.isEmpty() ->
                "You shared an open reflection in ${dimension.title.lowercase()}. Your own words carry nuance that a single score cannot capture."
            avgScore >= 0.67f ->
                "Recent responses suggest a tendency toward ${dimension.highPole.lowercase()} in how you approach ${dimension.title.lowercase()}."
            avgScore <= 0.35f ->
                "Recent responses suggest a tendency toward ${dimension.lowPole.lowercase()} in how you approach ${dimension.title.lowercase()}."
            else ->
                "Your responses point toward a flexible middle ground—drawing on both ${dimension.lowPole.lowercase()} and ${dimension.highPole.lowercase()} depending on context."
        }

        val latestSnippet = dimensionResponses.maxByOrNull { it.answeredAt }?.answerText?.take(90) ?: ""
        val evidence = "Based on $count ${if (count == 1) "response" else "responses"} in ${dimension.title}. " +
            if (latestSnippet.isNotBlank()) "Latest reflection: \"$latestSnippet\"." else ""

        val (confidence, uncertaintyNote) = when {
            count == 1 -> ConfidenceLabel.EARLY_HYPOTHESIS to
                "Very early signal from a single response. Treated strictly as a tentative hypothesis, never as an established fact."
            count == 2 -> ConfidenceLabel.MODERATE_HYPOTHESIS to
                "Working pattern from 2 reflections. People shift across contexts; revisit anytime to refine."
            else -> ConfidenceLabel.MODERATE_HYPOTHESIS to
                "Synthesized from $count reflections. Remains an interpretive hypothesis rather than a fixed identity label."
        }

        return PersonalityHypothesis(
            dimension = dimension,
            title = title,
            interpretation = interpretation,
            supportingEvidence = evidence,
            uncertaintyNote = uncertaintyNote,
            confidenceLabel = confidence,
            responseCount = count,
            spectrumScore = avgScore,
            updatedAt = nowMillis
        )
    }
}
