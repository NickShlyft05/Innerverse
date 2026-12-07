package com.innerverse.app.ai

import android.util.Log
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DailyPrompt
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.DiscoveryQuestion
import com.innerverse.app.domain.model.QuestionOption
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.SuggestedFollowUpQuestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Phase 03 cloud AI provider powered by Firebase AI Logic (`Firebase.ai`) and protected by
 * Firebase App Check (no API keys in client code).
 *
 * Uses strict structured JSON output (`responseMimeType = "application/json"`, `Schema.obj(...)`)
 * paired with `MemoryRetriever` so only the most relevant user context is sent per turn.
 */
class GeminiAiProvider(
    private val dailyFallback: OfflineDemoAiProvider = OfflineDemoAiProvider()
) : AiProvider {

    override val providerId: String = "firebase_ai_logic_gemini"
    override val displayName: String = "Gemini · Firebase AI Logic"
    override val isOffline: Boolean = false

    private val dimensionValues = DiscoveryDimension.entries.map { it.name }
    private val confidenceValues = listOf(
        ConfidenceLabel.EMERGING_SIGNAL.name,
        ConfidenceLabel.EARLY_HYPOTHESIS.name,
        ConfidenceLabel.MODERATE_HYPOTHESIS.name,
        ConfidenceLabel.UNCERTAIN.name
    )
    private val questionTypeValues = QuestionType.entries.map { it.name }

    private fun candidateMemorySchema(): Schema = Schema.obj(
        properties = mapOf(
            "category" to Schema.string(description = "Short memory category such as Intention, Preference, Rhythm, Emotional Signal, or Decision Pattern."),
            "content" to Schema.string(description = "Concise, respectful memory candidate (max 180 chars) requiring explicit user confirmation."),
            "evidence" to Schema.string(description = "Direct grounded evidence from what the user actually wrote."),
            "confidenceLabel" to Schema.enumeration(
                values = confidenceValues,
                description = "Qualitative epistemic label — never a percentage."
            )
        )
    )

    private fun hypothesisSchema(): Schema = Schema.obj(
        properties = mapOf(
            "dimension" to Schema.enumeration(
                values = dimensionValues,
                description = "One of the 7 Innerverse discovery dimensions."
            ),
            "title" to Schema.string(description = "Short hypothesis title, e.g. 'Curiosity: Wide exploration'."),
            "interpretation" to Schema.string(description = "Tentative, grounded interpretive summary using non-dogmatic language."),
            "supportingEvidence" to Schema.string(description = "Explicit evidence referencing the user's actual response(s) or message."),
            "uncertaintyNote" to Schema.string(description = "Explicit epistemic humility note explaining limits/uncertainty without numeric percentages."),
            "confidenceLabel" to Schema.enumeration(
                values = confidenceValues,
                description = "Qualitative epistemic confidence label."
            ),
            "spectrumScore" to Schema.float(description = "Normalized leaning along the dimension spectrum from 0.0 (low pole) to 1.0 (high pole).")
        )
    )

    private fun followUpQuestionSchema(): Schema = Schema.obj(
        properties = mapOf(
            "dimension" to Schema.enumeration(
                values = dimensionValues,
                description = "Target an under-explored dimension from the retrieved context."
            ),
            "questionType" to Schema.enumeration(
                values = questionTypeValues,
                description = "Question format: MULTIPLE_CHOICE, RATING_SCALE, SCENARIO, or FREE_TEXT."
            ),
            "prompt" to Schema.string(description = "Clear, thoughtful reflective question."),
            "subtitle" to Schema.string(description = "Short subtitle showing dimension and question style."),
            "options" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "label" to Schema.string(description = "Short option title."),
                        "detail" to Schema.string(description = "Brief clarifying phrase."),
                        "scoreWeight" to Schema.float(description = "0.0 to 1.0 position on the dimension spectrum.")
                    )
                ),
                description = "Provide 3 options for MULTIPLE_CHOICE/SCENARIO, or empty array for RATING_SCALE/FREE_TEXT."
            ),
            "scaleMinLabel" to Schema.string(description = "Low pole label for RATING_SCALE, empty otherwise."),
            "scaleMaxLabel" to Schema.string(description = "High pole label for RATING_SCALE, empty otherwise."),
            "rationale" to Schema.string(description = "Why this follow-up helps illuminate an under-explored dimension.")
        )
    )

    private val companionSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "reply" to Schema.string(
                    description = "Warm, grounded, astronomy-inspired reflective response (2-4 concise paragraphs). Never claim certainty or fabricate percentages."
                ),
                "candidateMemories" to Schema.array(
                    items = candidateMemorySchema(),
                    description = "0 to 2 candidate memory items strictly grounded in this turn. Always require user confirmation later."
                ),
                "hypothesisUpdates" to Schema.array(
                    items = hypothesisSchema(),
                    description = "0 to 1 tentative hypothesis update ONLY when the message provides concrete evidence for a dimension."
                ),
                "suggestedFollowUp" to followUpQuestionSchema()
            ),
            optionalProperties = listOf("suggestedFollowUp")
        )
    }

    private val discoveryAnalysisSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "summaryNote" to Schema.string(
                    description = "One concise sentence summarizing the updated hypothesis for the user banner."
                ),
                "hypothesisUpdate" to hypothesisSchema(),
                "candidateMemories" to Schema.array(
                    items = candidateMemorySchema(),
                    description = "0 to 1 concise candidate memory distilled from the user's reflection, pending user confirmation."
                ),
                "suggestedFollowUp" to followUpQuestionSchema()
            ),
            optionalProperties = listOf("suggestedFollowUp")
        )
    }

    private val companionSystemInstruction = content {
        text(
            """
            You are Innerverse Companion, a calm, observant, self-reflection partner rooted in epistemic humility.
            Strict rules:
            1. Respond ONLY with JSON matching the provided schema.
            2. Distinguish explicit User Facts from tentative Working Hypotheses. Never state hypotheses as settled truth.
            3. NEVER invent confidence percentages (no "87%", "92% sure", etc.). Use qualitative uncertainty notes only.
            4. If symbolic astrology is present, frame it explicitly as a symbolic reflection lens, never as scientific fact or prediction.
            5. Propose at most 2 concise candidateMemories ONLY when the user reveals a meaningful preference, goal, pattern, or emotional signal.
            6. If proposing a suggestedFollowUp, target one of the under-explored dimensions listed in the context.
            """.trimIndent()
        )
    }

    private val discoverySystemInstruction = content {
        text(
            """
            You are Innerverse's Adaptive Discovery Analyst.
            Strict rules:
            1. Respond ONLY with JSON matching the provided schema.
            2. Synthesize a tentative PersonalityHypothesis for the answered dimension with explicit supportingEvidence citing the user's answer and an honest uncertaintyNote.
            3. NEVER include numeric confidence percentages (no "85% confidence"). Keep all confidence qualitative via confidenceLabel and uncertaintyNote.
            4. Propose at most 1 concise candidateMemory if the reflection contains a durable self-insight worth confirming.
            5. Suggest 1 tailored follow-up DiscoveryQuestion targeting an under-explored dimension from the context. For MULTIPLE_CHOICE or SCENARIO, include 3 distinct options with scoreWeight between 0.0 and 1.0. For RATING_SCALE, populate scaleMinLabel and scaleMaxLabel.
            """.trimIndent()
        )
    }

    // Lazily initialized Firebase AI Logic models — zero Firebase calls at construction time
    private val primaryCompanionModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = companionSchema
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = companionSystemInstruction
        )
    }

    private val fallbackCompanionModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = companionSchema
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = companionSystemInstruction
        )
    }

    private val primaryDiscoveryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = discoveryAnalysisSchema
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = discoverySystemInstruction
        )
    }

    private val fallbackDiscoveryModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = discoveryAnalysisSchema
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = discoverySystemInstruction
        )
    }

    override suspend fun generateReply(
        userMessage: String,
        context: AiContext,
        variationSeed: Int
    ): AiReply {
        val retrieved = MemoryRetriever.retrieve(
            queryText = userMessage,
            context = context
        )

        val promptText = buildString {
            appendLine(retrieved.toCompactPromptBlock())
            appendLine()
            appendLine("=== CURRENT COMPANION TURN ===")
            if (variationSeed > 0) {
                appendLine("Regeneration perspective #$variationSeed: offer a fresh, distinct angle without repeating prior phrasing.")
            }
            appendLine("User message: ${userMessage.trim()}")
        }

        val (rawJson, usedModel) = executeStructuredWithFailover(
            primary = primaryCompanionModel,
            fallback = fallbackCompanionModel,
            promptText = promptText
        )

        val json = JSONObject(rawJson)
        val replyText = json.optString("reply").trim()
        if (replyText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty reply field.")
        }

        val candidates = parseCandidateMemories(json.optJSONArray("candidateMemories"))
        val hypotheses = parseHypotheses(json.optJSONArray("hypothesisUpdates"))
        val followUp = json.optJSONObject("suggestedFollowUp")?.let {
            parseFollowUp(it, usedModel)
        }

        val signals = buildList {
            add("Gemini ($usedModel)")
            addAll(retrieved.transparencyBadges)
            if (candidates.isNotEmpty()) {
                add("${candidates.size} candidate ${if (candidates.size == 1) "memory" else "memories"} pending review")
            }
        }

        return AiReply(
            content = replyText,
            suggestedMemory = candidates.firstOrNull(),
            candidateMemories = candidates,
            proposedHypotheses = hypotheses,
            suggestedFollowUp = followUp,
            referencedSignals = signals,
            providerName = "$displayName ($usedModel)",
            isOfflineDemo = false
        )
    }

    override suspend fun analyzeQuestionnaireResponse(
        response: QuestionnaireResponse,
        dimensionResponses: List<QuestionnaireResponse>,
        context: AiContext
    ): DiscoveryAnalysisResult {
        val retrieved = MemoryRetriever.retrieve(
            queryText = "${response.dimension.title} ${response.promptSnapshot} ${response.answerText}",
            context = context,
            targetDimension = response.dimension
        )

        val promptText = buildString {
            appendLine(retrieved.toCompactPromptBlock())
            appendLine()
            appendLine("=== NEW DISCOVERY RESPONSE TO ANALYZE ===")
            appendLine("Dimension: ${response.dimension.name} (${response.dimension.title})")
            appendLine("Poles: low='${response.dimension.lowPole}' (0.0), high='${response.dimension.highPole}' (1.0)")
            appendLine("Question (${response.questionType.name}): ${response.promptSnapshot}")
            appendLine("User Answer: ${response.answerText}")
            response.normalizedScore?.let { appendLine("Quantified score for this answer: $it") }
            appendLine("Total responses in this dimension now: ${dimensionResponses.size}")
            if (dimensionResponses.size > 1) {
                appendLine("Prior answers in this dimension (most recent first):")
                dimensionResponses.take(3).forEach { r ->
                    appendLine("- ${r.answerText.take(140)} (score=${r.normalizedScore ?: "open"})")
                }
            }
        }

        val (rawJson, usedModel) = executeStructuredWithFailover(
            primary = primaryDiscoveryModel,
            fallback = fallbackDiscoveryModel,
            promptText = promptText
        )

        val json = JSONObject(rawJson)
        val hypObj = json.optJSONObject("hypothesisUpdate")
        val hypothesis = hypObj?.let { parseSingleHypothesis(it, fallbackDimension = response.dimension) }
        val candidates = parseCandidateMemories(json.optJSONArray("candidateMemories"))
        val followUp = json.optJSONObject("suggestedFollowUp")?.let { parseFollowUp(it, usedModel) }
        val summaryNote = json.optString("summaryNote").trim()
            .ifBlank { "Gemini updated tentative ${response.dimension.shortLabel} hypothesis." }

        return DiscoveryAnalysisResult(
            hypothesisUpdate = hypothesis,
            candidateMemories = candidates,
            suggestedFollowUp = followUp,
            summaryNote = summaryNote,
            providerName = "$displayName ($usedModel)",
            isOfflineDemo = false
        )
    }

    override fun generateDailyReflection(context: AiContext, dayOfYear: Int): DailyPrompt {
        // Daily prompt on Home is synchronous/zero-latency; reuse local deterministic reflection
        return dailyFallback.generateDailyReflection(context, dayOfYear)
    }

    private suspend fun executeStructuredWithFailover(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        promptText: String
    ): Pair<String, String> {
        return try {
            val raw = withTimeout(PRIMARY_TIMEOUT_MS) {
                streamToText(primary, promptText)
            }
            raw to PRIMARY_MODEL
        } catch (t: Throwable) {
            if (t is CancellationException && t !is TimeoutCancellationException) {
                throw t
            }
            if (!isTransientFailure(t)) {
                Log.e(TAG, "Non-transient Gemini error (not falling back): ${t.message}", t)
                throw t
            }
            Log.w(TAG, "Primary model $PRIMARY_MODEL transient failure (${t::class.simpleName}); failing over to $FALLBACK_MODEL", t)
            val fallbackRaw = withTimeout(FALLBACK_TIMEOUT_MS) {
                streamToText(fallback, promptText)
            }
            fallbackRaw to FALLBACK_MODEL
        }
    }

    private suspend fun streamToText(model: GenerativeModel, promptText: String): String {
        val sb = StringBuilder()
        model.generateContentStream(promptText).collect { chunk ->
            chunk.text?.let { sb.append(it) }
        }
        val output = sb.toString().trim()
        if (output.isEmpty()) {
            throw IllegalStateException("Empty response stream from Firebase AI Logic.")
        }
        return output
    }

    private fun isTransientFailure(t: Throwable): Boolean {
        if (t is TimeoutCancellationException || t is RequestTimeoutException || t is QuotaExceededException) {
            return true
        }
        if (t is ServerException) {
            val msg = t.message?.lowercase().orEmpty()
            if (msg.contains("400") || msg.contains("401") || msg.contains("403") || msg.contains("app check")) {
                return false
            }
            return msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("overloaded") || msg.contains("unavailable") || msg.contains("timeout")
        }
        return false
    }

    private fun parseCandidateMemories(array: JSONArray?): List<SuggestedMemory> {
        if (array == null) return emptyList()
        val list = mutableListOf<SuggestedMemory>()
        for (i in 0 until minOf(array.length(), 2)) {
            val obj = array.optJSONObject(i) ?: continue
            val content = obj.optString("content").trim()
            if (content.length < 8) continue
            val category = obj.optString("category").trim().ifBlank { "Reflection" }.take(50)
            val evidence = obj.optString("evidence").trim()
                .ifBlank { "Proposed by Gemini from your recent reflection (pending confirmation)." }
                .take(300)
            val label = parseConfidenceLabel(obj.optString("confidenceLabel"), ConfidenceLabel.EMERGING_SIGNAL)
            list.add(
                SuggestedMemory(
                    category = category,
                    content = content.take(300),
                    evidence = evidence,
                    confidenceLabel = label
                )
            )
        }
        return list
    }

    private fun parseHypotheses(array: JSONArray?): List<ProposedHypothesisUpdate> {
        if (array == null) return emptyList()
        val list = mutableListOf<ProposedHypothesisUpdate>()
        for (i in 0 until minOf(array.length(), 2)) {
            val obj = array.optJSONObject(i) ?: continue
            parseSingleHypothesis(obj, fallbackDimension = null)?.let { list.add(it) }
        }
        return list
    }

    private fun parseSingleHypothesis(
        obj: JSONObject,
        fallbackDimension: DiscoveryDimension?
    ): ProposedHypothesisUpdate? {
        val dimName = obj.optString("dimension").trim()
        val dimension = runCatching { DiscoveryDimension.valueOf(dimName) }.getOrNull()
            ?: fallbackDimension
            ?: return null
        val title = obj.optString("title").trim().ifBlank { "${dimension.shortLabel}: Emerging pattern" }.take(110)
        val interpretation = stripFabricatedPercentages(obj.optString("interpretation").trim())
        if (interpretation.isBlank()) return null
        val evidence = stripFabricatedPercentages(obj.optString("supportingEvidence").trim())
            .ifBlank { "Derived from your latest ${dimension.title} reflection." }
            .take(500)
        val uncertainty = stripFabricatedPercentages(obj.optString("uncertaintyNote").trim())
            .ifBlank { "Tentative working hypothesis; people shift across contexts and this is never treated as an absolute fact." }
            .take(500)
        val label = parseConfidenceLabel(obj.optString("confidenceLabel"), ConfidenceLabel.EARLY_HYPOTHESIS)
        val score = obj.optDouble("spectrumScore", 0.5).toFloat().coerceIn(0f, 1f)
        return ProposedHypothesisUpdate(
            dimension = dimension,
            title = title,
            interpretation = interpretation.take(800),
            supportingEvidence = evidence,
            uncertaintyNote = uncertainty,
            confidenceLabel = label,
            spectrumScore = score
        )
    }

    private fun parseFollowUp(obj: JSONObject, modelName: String): SuggestedFollowUpQuestion? {
        val dim = runCatching { DiscoveryDimension.valueOf(obj.optString("dimension").trim()) }.getOrNull()
            ?: return null
        val type = runCatching { QuestionType.valueOf(obj.optString("questionType").trim()) }.getOrDefault(QuestionType.FREE_TEXT)
        val prompt = obj.optString("prompt").trim()
        if (prompt.length < 10) return null
        val subtitle = obj.optString("subtitle").trim().ifBlank { "${dim.title} · Gemini Follow-Up" }
        val rationale = obj.optString("rationale").trim()
            .ifBlank { "Targets under-explored dimension: ${dim.title}." }

        val parsedOptions = mutableListOf<QuestionOption>()
        val optsArray = obj.optJSONArray("options")
        if (optsArray != null) {
            for (i in 0 until minOf(optsArray.length(), 4)) {
                val optObj = optsArray.optJSONObject(i) ?: continue
                val label = optObj.optString("label").trim()
                if (label.isBlank()) continue
                val detail = optObj.optString("detail").trim().ifBlank { "Select if this resonates most." }
                val weight = optObj.optDouble("scoreWeight", 0.5).toFloat().coerceIn(0f, 1f)
                parsedOptions.add(QuestionOption(label = label, detail = detail, scoreWeight = weight))
            }
        }

        val safeType = if ((type == QuestionType.MULTIPLE_CHOICE || type == QuestionType.SCENARIO) && parsedOptions.size < 2) {
            QuestionType.FREE_TEXT
        } else {
            type
        }

        val scaleMin = obj.optString("scaleMinLabel").trim().ifBlank { dim.lowPole }
        val scaleMax = obj.optString("scaleMaxLabel").trim().ifBlank { dim.highPole }

        val question = DiscoveryQuestion(
            id = "ai_${dim.name.lowercase().take(3)}_${UUID.randomUUID().toString().take(8)}",
            dimension = dim,
            type = safeType,
            prompt = prompt,
            subtitle = subtitle,
            options = if (safeType == QuestionType.MULTIPLE_CHOICE || safeType == QuestionType.SCENARIO) parsedOptions else emptyList(),
            scaleMinLabel = if (safeType == QuestionType.RATING_SCALE) scaleMin else "",
            scaleMaxLabel = if (safeType == QuestionType.RATING_SCALE) scaleMax else ""
        )

        return SuggestedFollowUpQuestion(
            question = question,
            rationale = rationale,
            sourceProvider = "Gemini ($modelName)"
        )
    }

    private fun parseConfidenceLabel(raw: String, fallback: ConfidenceLabel): ConfidenceLabel {
        val parsed = runCatching { ConfidenceLabel.valueOf(raw.trim()) }.getOrNull()
        // Never allow Gemini to self-promote an interpretation to EXPLICIT_FACT
        return if (parsed == null || parsed == ConfidenceLabel.EXPLICIT_FACT) fallback else parsed
    }

    private fun stripFabricatedPercentages(input: String): String {
        return input.replace(Regex("\\b\\d{1,3}%\\s*(confidence|confident|certain|sure|likely)?", RegexOption.IGNORE_CASE), "tentative signal")
    }

    companion object {
        private const val TAG = "GeminiAiProvider"
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val MAX_OUTPUT_TOKENS = 4096
    }
}
