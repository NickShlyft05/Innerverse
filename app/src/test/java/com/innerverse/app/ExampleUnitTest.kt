package com.innerverse.app

import com.innerverse.app.ai.AiContext
import com.innerverse.app.ai.MemoryRetriever
import com.innerverse.app.ai.OfflineDemoAiProvider
import com.innerverse.app.ai.RetrievalBudget
import com.innerverse.app.astrology.AstrologyEngine
import com.innerverse.app.astrology.BirthDataInput
import com.innerverse.app.astrology.CalculationPrecision
import com.innerverse.app.astrology.ZodiacSign
import com.innerverse.app.domain.model.ConfidenceLabel
import com.innerverse.app.domain.model.DiscoveryDimension
import com.innerverse.app.domain.model.FactCategory
import com.innerverse.app.domain.model.FactKeys
import com.innerverse.app.domain.model.MemoryRecord
import com.innerverse.app.domain.model.MemorySource
import com.innerverse.app.domain.model.PrivacyLevel
import com.innerverse.app.domain.model.QuestionType
import com.innerverse.app.domain.model.QuestionnaireResponse
import com.innerverse.app.domain.model.UserFact
import com.innerverse.app.domain.usecase.AdaptiveDiscoveryEngine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ExampleUnitTest {

    @Test
    fun astrologyEngine_computesTropicalSunSignsAccurately() {
        val scorpio = AstrologyEngine.calculateProfile(
            BirthDataInput(LocalDate.of(1996, 11, 8))
        )
        assertEquals(ZodiacSign.SCORPIO, scorpio.sunSign)
        assertEquals(CalculationPrecision.VERIFIED_SOLAR_INTERIOR, scorpio.precision)

        val aries = AstrologyEngine.calculateProfile(
            BirthDataInput(LocalDate.of(1994, 4, 5))
        )
        assertEquals(ZodiacSign.ARIES, aries.sunSign)

        val capricorn = AstrologyEngine.calculateProfile(
            BirthDataInput(LocalDate.of(2000, 1, 5))
        )
        assertEquals(ZodiacSign.CAPRICORN, capricorn.sunSign)
    }

    @Test
    fun astrologyEngine_marksCuspWindowAsApproximate() {
        val cusp = AstrologyEngine.calculateProfile(
            BirthDataInput(LocalDate.of(1998, 3, 21), birthTimeUnknown = true)
        )
        assertTrue(cusp.isNearCusp)
        assertEquals(CalculationPrecision.APPROXIMATE_CUSP_WINDOW, cusp.precision)
    }

    @Test
    fun adaptiveDiscoveryEngine_prioritizesLeastExploredDimension() {
        val responses = listOf(
            QuestionnaireResponse(
                questionId = "cur_01",
                dimension = DiscoveryDimension.CURIOSITY,
                questionType = QuestionType.MULTIPLE_CHOICE,
                promptSnapshot = "p",
                answerText = "a",
                normalizedScore = 0.8f,
                answeredAt = 1000L
            )
        )
        val selection = AdaptiveDiscoveryEngine.selectNextQuestion(responses)
        assertNotEquals(DiscoveryDimension.CURIOSITY, selection.question.dimension)
        assertEquals(0, selection.answeredInDimension)
    }

    @Test
    fun offlineAiProvider_referencesFactsAndVariesOnRegeneration() = runTest {
        val provider = OfflineDemoAiProvider()
        val ctx = AiContext(
            userFacts = listOf(
                UserFact(1, FactKeys.PREFERRED_NAME, "Preferred Name", "Soren", FactCategory.IDENTITY, 1L)
            ),
            dimensionSummaries = emptyList(),
            hypotheses = emptyList(),
            confirmedMemories = emptyList(),
            astrologyProfile = null,
            recentMessages = emptyList(),
            allowContextUse = true
        )

        val first = provider.generateReply("I feel torn between two paths.", ctx, variationSeed = 0)
        val second = provider.generateReply("I feel torn between two paths.", ctx, variationSeed = 1)

        assertTrue(first.content.contains("Soren"))
        assertNotEquals(first.content, second.content)
    }

    @Test
    fun memoryRetriever_enforcesBudgetAndExcludesUnconfirmedOrPrivateMemories() {
        val now = 1_700_000_000_000L
        val memories = listOf(
            MemoryRecord(
                id = 1,
                category = "Decision Pattern",
                content = "Prefers comparing trade-offs and checking gut alignment before big decisions.",
                source = MemorySource.USER_MANUAL,
                evidence = "User note",
                confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                createdAt = now,
                updatedAt = now,
                isConfirmed = true,
                privacyLevel = PrivacyLevel.COMPANION_CONTEXT
            ),
            MemoryRecord(
                id = 2,
                category = "Private",
                content = "Secret decision diary note that must never leave device.",
                source = MemorySource.USER_MANUAL,
                evidence = "User note",
                confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                createdAt = now,
                updatedAt = now,
                isConfirmed = true,
                privacyLevel = PrivacyLevel.PRIVATE_DEVICE_ONLY
            ),
            MemoryRecord(
                id = 3,
                category = "Candidate",
                content = "Unconfirmed Gemini decision proposal awaiting review.",
                source = MemorySource.GEMINI_PROPOSED,
                evidence = "Gemini",
                confidenceLabel = ConfidenceLabel.EMERGING_SIGNAL,
                createdAt = now,
                updatedAt = now,
                isConfirmed = false,
                privacyLevel = PrivacyLevel.COMPANION_CONTEXT
            ),
            MemoryRecord(
                id = 4,
                category = "Rhythm",
                content = "Enjoys quiet early morning walks and coffee.",
                source = MemorySource.USER_MANUAL,
                evidence = "User note",
                confidenceLabel = ConfidenceLabel.EXPLICIT_FACT,
                createdAt = now - 500_000_000L,
                updatedAt = now - 500_000_000L,
                isConfirmed = true,
                privacyLevel = PrivacyLevel.EXPORTABLE
            )
        )

        val ctx = AiContext(
            userFacts = listOf(
                UserFact(1, FactKeys.PREFERRED_NAME, "Preferred Name", "Lyra", FactCategory.IDENTITY, now),
                UserFact(2, FactKeys.EXPLORATION_GOALS, "Exploration Goals", "Clarify creative direction", FactCategory.GOALS, now),
                UserFact(3, FactKeys.INTERESTS, "Interests", "Astronomy", FactCategory.INTERESTS, now)
            ),
            dimensionSummaries = emptyList(),
            hypotheses = emptyList(),
            confirmedMemories = memories,
            astrologyProfile = null,
            recentMessages = emptyList(),
            allowContextUse = true
        )

        val retrieved = MemoryRetriever.retrieve(
            queryText = "I am stuck on a hard decision and checking trade-offs",
            context = ctx,
            targetDimension = DiscoveryDimension.DECISION_MAKING,
            budget = RetrievalBudget(maxFacts = 2, maxMemories = 1, maxHypotheses = 2, maxRecentMessages = 2)
        )

        assertEquals(2, retrieved.selectedFacts.size)
        assertEquals(1, retrieved.selectedMemories.size)
        assertEquals(1L, retrieved.selectedMemories.first().id)
        assertTrue(retrieved.selectedMemories.none { !it.isConfirmed })
        assertTrue(retrieved.selectedMemories.none { it.privacyLevel == PrivacyLevel.PRIVATE_DEVICE_ONLY })
    }
}
