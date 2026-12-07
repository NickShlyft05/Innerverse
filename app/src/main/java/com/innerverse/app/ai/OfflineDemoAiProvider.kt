package com.innerverse.app.ai

import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DailyPrompt
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.SuggestedFollowUpQuestion
import com.innerverse.app.domain.usecase.AdaptiveDiscoveryEngine
import kotlinx.coroutines.delay

/**
 * Local, deterministic, context-aware Companion AI engine.
 * Used as the 100% offline fallback or user-selected local engine when Firebase AI Logic
 * is unavailable or offline mode is preferred.
 */
class OfflineDemoAiProvider : AiProvider {

    override val providerId: String = "offline_demo_v1"
    override val displayName: String = "Offline Local Engine"
    override val isOffline: Boolean = true

    override suspend fun generateReply(
        userMessage: String,
        context: AiContext,
        variationSeed: Int
    ): AiReply {
        delay(260L)

        val cleaned = userMessage.trim()
        val lower = cleaned.lowercase()
        val retrieved = MemoryRetriever.retrieve(queryText = cleaned, context = context)
        val signals = mutableListOf<String>()

        if (!context.allowContextUse) {
            val neutralReplies = listOf(
                "Context sharing is currently paused in your privacy settings, so I'm responding purely to this message.\n\n" +
                    "You shared: \"${cleaned.take(120)}\". What part of that feels most alive or unresolved for you right now?",
                "Holding this with a clean slate (local context paused). When you sit with \"${cleaned.take(100)}\", " +
                    "what is the quietest question underneath it?",
                "Without pulling from saved records, let's look right at what you wrote. If you gave this thought one word of clarity—not a fix, just a name—what would it be?"
            )
            val suggested = extractSuggestedMemory(cleaned)
            return AiReply(
                content = neutralReplies[variationSeed % neutralReplies.size],
                suggestedMemory = suggested,
                candidateMemories = listOfNotNull(suggested),
                referencedSignals = listOf("Offline Local Engine", "Privacy mode: no stored context used"),
                providerName = displayName,
                isOfflineDemo = true
            )
        }

        val factsMap = context.userFacts.associateBy { it.key }
        val preferredName = factsMap[FactKeys.PREFERRED_NAME]?.value?.takeIf { it.isNotBlank() }
        val goals = factsMap[FactKeys.EXPLORATION_GOALS]?.value?.takeIf { it.isNotBlank() }
        val interests = factsMap[FactKeys.INTERESTS]?.value?.takeIf { it.isNotBlank() }

        val topHypothesis = retrieved.selectedHypotheses.firstOrNull() ?: context.hypotheses.maxByOrNull { it.responseCount }
        val answeredDimensions = context.dimensionSummaries.filter { it.responseCount > 0 }
        val unexploredDimension = retrieved.underExploredDimensions.firstOrNull { it.responseCount == 0 }
        val latestMemory = retrieved.selectedMemories.firstOrNull()
        val astro = retrieved.symbolicAstrology

        val greetingPrefix = if (preferredName != null) "$preferredName, " else ""

        val body = when {
            lower.contains("astro") || lower.contains("sign") || lower.contains("cosmos") || lower.contains("zodiac") -> {
                if (astro != null) {
                    signals.add("Cosmos: ${astro.sunSign.displayName} (symbolic)")
                    val variants = listOf(
                        "${greetingPrefix}through a purely symbolic lens, your ${astro.sunSign.displayName} Sun (${astro.sunSign.element.displayName} · ${astro.sunSign.modality.displayName}) invites reflection around ${astro.sunSign.keywords.joinToString(", ").lowercase()}.\n\n" +
                            "Remember this isn't a scientific label—it's a mirror. ${astro.sunSign.inquiryPrompt}",
                        "${greetingPrefix}looking at ${astro.sunSign.displayName} symbolically (${astro.sunSign.symbolicArchetype}), the theme of ${astro.sunSign.element.symbolicTheme.lowercase()} stands out. " +
                            "Does that archetype feel resonant right now, or does your lived experience point somewhere different?"
                    )
                    variants[variationSeed % variants.size]
                } else {
                    "${greetingPrefix}you haven't added a birth date yet (or symbolic Cosmos is toggled off). You can add it anytime in Profile if you'd like to explore symbolic solar archetypes—totally optional."
                }
            }

            lower.contains("pattern") || lower.contains("personality") || lower.contains("discover") || lower.contains("trait") || lower.contains("about me") -> {
                if (topHypothesis != null) {
                    signals.add("Hypothesis: ${topHypothesis.title}")
                    val exploredCount = answeredDimensions.size
                    val nextHint = unexploredDimension?.let {
                        " Meanwhile, ${it.dimension.title} is still quiet (0 responses)—exploring it in Discover could widen the picture."
                    } ?: ""
                    val variants = listOf(
                        "${greetingPrefix}across $exploredCount explored ${if (exploredCount == 1) "dimension" else "dimensions"}, one tentative working hypothesis is emerging: ${topHypothesis.title}.\n\n" +
                            "${topHypothesis.interpretation} (${topHypothesis.confidenceLabel.displayName}.)$nextHint\n\nDoes that reflection feel accurate, or is there nuance it misses?",
                        "${greetingPrefix}right now your reflections give the clearest signal around ${topHypothesis.dimension.title}: ${topHypothesis.interpretation}\n\n" +
                            "I keep this explicitly marked as a hypothesis rather than a fact—you're always the author of what actually fits.$nextHint"
                    )
                    variants[variationSeed % variants.size]
                } else {
                    val goalNote = goals?.let { " You mentioned exploring: \"$it\"." } ?: ""
                    if (goals != null) signals.add("Goal: ${goals.take(32)}")
                    "${greetingPrefix}your discovery map is still a fresh sky—no questionnaire reflections are stored yet.$goalNote\n\n" +
                        "Try answering 2 or 3 prompts in Discover, or tell me here what feels most worth noticing about how you move through decisions and emotions."
                }
            }

            lower.contains("decision") || lower.contains("choice") || lower.contains("stuck") || lower.contains("unsure") || lower.contains("uncertain") -> {
                val decisionHyp = context.hypotheses.firstOrNull {
                    it.dimension.name == "DECISION_MAKING" || it.dimension.name == "UNCERTAINTY_TOLERANCE"
                }
                if (decisionHyp != null) signals.add("Hypothesis: ${decisionHyp.title}")
                val hypLine = decisionHyp?.let {
                    "Looking at your earlier reflections (${it.title}), ${it.interpretation.replaceFirstChar { c -> c.lowercase() }} "
                } ?: ""
                val variants = listOf(
                    "${greetingPrefix}standing inside a crossroads can feel heavy when you expect immediate certainty. $hypLine\n\n" +
                        "What happens if we separate two things: what you genuinely value here, versus what you fear losing if you choose imperfectly?",
                    "${greetingPrefix}let's slow the moment down. $hypLine\n\n" +
                        "If you didn't have to justify this choice to anyone else for 24 hours, which option makes your shoulders drop even slightly?"
                )
                variants[variationSeed % variants.size]
            }

            lower.contains("goal") || lower.contains("focus") || lower.contains("interest") -> {
                if (goals != null) signals.add("Exploration Goal")
                if (interests != null) signals.add("Interests")
                val anchor = buildString {
                    if (goals != null) append("You noted your exploration focus as \"$goals\". ")
                    if (interests != null) append("Your curiosities include $interests. ")
                }
                if (anchor.isNotBlank()) {
                    val variants = listOf(
                        "${greetingPrefix}$anchor\n\nLooking at what you just shared, does this feel like movement toward that intention—or a signal that your focus is evolving?",
                        "${greetingPrefix}$anchor\n\nWhat is one small, honest experiment you could try this week that honors that curiosity without pressure?"
                    )
                    variants[variationSeed % variants.size]
                } else {
                    "${greetingPrefix}you haven't set an exploration goal in your profile yet—and that's completely fine. What feels like the truest north star for your reflection right now?"
                }
            }

            else -> {
                val contextThread = buildString {
                    if (topHypothesis != null) {
                        signals.add("Signal: ${topHypothesis.dimension.shortLabel}")
                        append("I'm noticing this alongside your emerging ${topHypothesis.dimension.title.lowercase()} signal (${topHypothesis.title}). ")
                    } else if (goals != null) {
                        signals.add("Goal context")
                        append("Holding this alongside your intention around \"$goals\". ")
                    }
                    if (latestMemory != null) {
                        signals.add("Memory: ${latestMemory.category}")
                        append("It also echoes a memory you confirmed earlier (\"${latestMemory.content.take(70)}\"). ")
                    }
                    if (astro != null && variationSeed % 3 == 2) {
                        signals.add("Symbolic ${astro.sunSign.displayName}")
                        append("Symbolically, ${astro.sunSign.displayName}'s ${astro.sunSign.element.displayName.lowercase()} lens asks: ${astro.sunSign.inquiryPrompt} ")
                    }
                }

                val variants = listOf(
                    "${greetingPrefix}thank you for putting that into words.\n\n" +
                        (if (contextThread.isNotBlank()) "$contextThread\n\n" else "") +
                        "When you re-read what you just wrote, which phrase feels like the real center of gravity—and what feels like background noise?",
                    "${greetingPrefix}there is real clarity in pausing to name this.\n\n" +
                        (if (contextThread.isNotBlank()) "$contextThread\n\n" else "") +
                        "If this thought were a signal rather than a problem to solve immediately, what might it be asking you to notice or protect?",
                    "${greetingPrefix}let's stay with that for a breath.\n\n" +
                        (if (contextThread.isNotBlank()) "$contextThread\n\n" else "") +
                        "What is one concrete observation from the past few days that connects to what you're describing?"
                )
                variants[variationSeed % variants.size]
            }
        }

        val combinedSignals = buildList {
            add("Offline Local")
            addAll(retrieved.transparencyBadges)
            addAll(signals)
        }.distinct()

        val suggested = extractSuggestedMemory(cleaned)
        return AiReply(
            content = body,
            suggestedMemory = suggested,
            candidateMemories = listOfNotNull(suggested),
            referencedSignals = combinedSignals,
            providerName = displayName,
            isOfflineDemo = true
        )
    }

    override suspend fun analyzeQuestionnaireResponse(
        response: QuestionnaireResponse,
        dimensionResponses: List<QuestionnaireResponse>,
        context: AiContext
    ): DiscoveryAnalysisResult {
        val now = System.currentTimeMillis()
        val hyp = AdaptiveDiscoveryEngine.synthesizeHypothesis(
            dimension = response.dimension,
            dimensionResponses = dimensionResponses,
            nowMillis = now
        )
        val update = hyp?.let {
            ProposedHypothesisUpdate(
                dimension = it.dimension,
                title = it.title,
                interpretation = it.interpretation,
                supportingEvidence = it.supportingEvidence,
                uncertaintyNote = it.uncertaintyNote,
                confidenceLabel = it.confidenceLabel,
                spectrumScore = it.spectrumScore
            )
        }
        val nextUnderExplored = AdaptiveDiscoveryEngine.selectNextQuestion(
            responses = dimensionResponses,
            preferredDimension = context.dimensionSummaries
                .filter { it.dimension != response.dimension }
                .minByOrNull { it.responseCount }?.dimension
        )
        val followUp = SuggestedFollowUpQuestion(
            question = nextUnderExplored.question,
            rationale = nextUnderExplored.selectionReason,
            sourceProvider = displayName
        )
        return DiscoveryAnalysisResult(
            hypothesisUpdate = update,
            candidateMemories = emptyList(),
            suggestedFollowUp = followUp,
            summaryNote = "Reflection recorded · ${response.dimension.shortLabel} hypothesis updated locally",
            providerName = displayName,
            isOfflineDemo = true
        )
    }

    override fun generateDailyReflection(context: AiContext, dayOfYear: Int): DailyPrompt {
        val prompts = listOf(
            DailyPrompt(
                title = "Horizon Check",
                prompt = "What quiet assumption guided most of your decisions this week—and does it still fit who you are becoming?",
                focusTag = "Awareness"
            ),
            DailyPrompt(
                title = "Unfinished Questions",
                prompt = "Which open question in your life feels healthier to live with than to force into a premature answer?",
                focusTag = "Uncertainty"
            ),
            DailyPrompt(
                title = "Signal & Rhythm",
                prompt = "When did your attention feel most calm and undivided over the last few days?",
                focusTag = "Rhythm"
            ),
            DailyPrompt(
                title = "Honest Boundary",
                prompt = "Where could a gentler, clearer boundary preserve your energy without closing your curiosity?",
                focusTag = "Agency"
            ),
            DailyPrompt(
                title = "Inner Dialogue",
                prompt = "If you spoke to yourself today with the same patience you offer a close friend, what would shift first?",
                focusTag = "Compassion"
            ),
            DailyPrompt(
                title = "Constellation of Values",
                prompt = "Name two small choices from yesterday that quietly reflected what matters most to you.",
                focusTag = "Values"
            )
        )

        val unexplored = context.dimensionSummaries.firstOrNull { it.responseCount == 0 }
        val base = prompts[dayOfYear.mod(prompts.size)]
        return if (unexplored != null && dayOfYear % 2 == 0) {
            DailyPrompt(
                title = "Uncharted: ${unexplored.dimension.shortLabel}",
                prompt = "You haven't explored ${unexplored.dimension.title.lowercase()} yet. Today, notice how ${unexplored.dimension.lowPole.lowercase()} and ${unexplored.dimension.highPole.lowercase()} show up in small moments.",
                focusTag = unexplored.dimension.shortLabel
            )
        } else {
            base
        }
    }

    private fun extractSuggestedMemory(userMessage: String): SuggestedMemory? {
        if (userMessage.length < 18) return null
        val lower = userMessage.lowercase()
        val category = when {
            lower.contains("goal") || lower.contains("want to") || lower.contains("hope") -> "Intention"
            lower.contains("feel") || lower.contains("anxious") || lower.contains("calm") || lower.contains("happy") -> "Emotional Signal"
            lower.contains("prefer") || lower.contains("like") || lower.contains("need") -> "Preference"
            lower.contains("decide") || lower.contains("choice") -> "Decision Pattern"
            else -> "Reflection"
        }
        val snippet = if (userMessage.length > 140) userMessage.take(137) + "..." else userMessage
        return SuggestedMemory(
            category = category,
            content = snippet,
            evidence = "Captured from Companion dialogue",
            confidenceLabel = ConfidenceLabel.EMERGING_SIGNAL
        )
    }
}
