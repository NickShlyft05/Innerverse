package com.innerverse.app.astrology

import java.time.LocalDate
import java.time.LocalTime

enum class ZodiacElement(
    val displayName: String,
    val symbolicTheme: String,
    val reflectiveLens: String
) {
    FIRE(
        displayName = "Fire",
        symbolicTheme = "Momentum, spark, and creative initiative",
        reflectiveLens = "Notice where vitality rises naturally and where urgency invites a pause."
    ),
    EARTH(
        displayName = "Earth",
        symbolicTheme = "Grounding, craft, and tangible presence",
        reflectiveLens = "Explore how steadiness supports you and where routine can soften into curiosity."
    ),
    AIR(
        displayName = "Air",
        symbolicTheme = "Perspective, inquiry, and relational synthesis",
        reflectiveLens = "Observe how ideas move through your mind and when embodiment brings clarity."
    ),
    WATER(
        displayName = "Water",
        symbolicTheme = "Depth, resonance, and emotional attunement",
        reflectiveLens = "Attend to subtle undercurrents while keeping clear boundaries around what is yours."
    )
}

enum class ZodiacModality(
    val displayName: String,
    val symbolicRole: String,
    val reflectiveLens: String
) {
    CARDINAL(
        displayName = "Cardinal",
        symbolicRole = "Initiating cycles and opening new paths",
        reflectiveLens = "Reflect on how you begin things—and what helps you sustain them after the first step."
    ),
    FIXED(
        displayName = "Fixed",
        symbolicRole = "Deepening focus and holding steady form",
        reflectiveLens = "Consider where devotion serves you well and where gentle flexibility creates room to breathe."
    ),
    MUTABLE(
        displayName = "Mutable",
        symbolicRole = "Adapting, bridging, and integrating change",
        reflectiveLens = "Notice how effortlessly you shift viewpoints and what anchors you amid transition."
    )
}

enum class ZodiacSign(
    val displayName: String,
    val glyph: String,
    val element: ZodiacElement,
    val modality: ZodiacModality,
    val dateRangeLabel: String,
    val symbolicArchetype: String,
    val keywords: List<String>,
    val reflectionSummary: String,
    val inquiryPrompt: String,
    val eclipticStartDeg: Int
) {
    ARIES(
        displayName = "Aries",
        glyph = "♈",
        element = ZodiacElement.FIRE,
        modality = ZodiacModality.CARDINAL,
        dateRangeLabel = "Mar 21 – Apr 19",
        symbolicArchetype = "The Pioneer of First Light",
        keywords = listOf("Initiative", "Directness", "Courage", "Immediacy"),
        reflectionSummary = "Symbolically associated with beginnings, candid energy, and learning through direct action.",
        inquiryPrompt = "Where in your life does an honest first step matter more than a flawless plan?",
        eclipticStartDeg = 0
    ),
    TAURUS(
        displayName = "Taurus",
        glyph = "♉",
        element = ZodiacElement.EARTH,
        modality = ZodiacModality.FIXED,
        dateRangeLabel = "Apr 20 – May 20",
        symbolicArchetype = "The Keeper of Craft",
        keywords = listOf("Steadiness", "Sensory depth", "Patience", "Values"),
        reflectionSummary = "Symbolically associated with grounded rhythm, enduring beauty, and deliberate nourishment.",
        inquiryPrompt = "What quiet daily ritual brings you back to a sense of steadiness?",
        eclipticStartDeg = 30
    ),
    GEMINI(
        displayName = "Gemini",
        glyph = "♊",
        element = ZodiacElement.AIR,
        modality = ZodiacModality.MUTABLE,
        dateRangeLabel = "May 21 – Jun 20",
        symbolicArchetype = "The Weaver of Questions",
        keywords = listOf("Curiosity", "Dialogue", "Agility", "Synthesis"),
        reflectionSummary = "Symbolically associated with mental play, multiple perspectives, and curiosity in motion.",
        inquiryPrompt = "Which two seemingly opposite ideas are currently teaching you the most?",
        eclipticStartDeg = 60
    ),
    CANCER(
        displayName = "Cancer",
        glyph = "♋",
        element = ZodiacElement.WATER,
        modality = ZodiacModality.CARDINAL,
        dateRangeLabel = "Jun 21 – Jul 22",
        symbolicArchetype = "The Sanctuary Keeper",
        keywords = listOf("Attunement", "Belonging", "Memory", "Care"),
        reflectionSummary = "Symbolically associated with emotional shelter, intuitive pacing, and protective warmth.",
        inquiryPrompt = "What makes an inner or outer space feel genuinely safe for you to open up?",
        eclipticStartDeg = 90
    ),
    LEO(
        displayName = "Leo",
        glyph = "♌",
        element = ZodiacElement.FIRE,
        modality = ZodiacModality.FIXED,
        dateRangeLabel = "Jul 23 – Aug 22",
        symbolicArchetype = "The Radiant Hearth",
        keywords = listOf("Expression", "Warmth", "Creative pride", "Heart"),
        reflectionSummary = "Symbolically associated with wholehearted presence, generosity, and creative visibility.",
        inquiryPrompt = "When do you feel most freely yourself without performing for approval?",
        eclipticStartDeg = 120
    ),
    VIRGO(
        displayName = "Virgo",
        glyph = "♍",
        element = ZodiacElement.EARTH,
        modality = ZodiacModality.MUTABLE,
        dateRangeLabel = "Aug 23 – Sep 22",
        symbolicArchetype = "The Discerning Observer",
        keywords = listOf("Clarity", "Refinement", "Service", "Pattern"),
        reflectionSummary = "Symbolically associated with attentive craft, quiet care, and distilling complexity into order.",
        inquiryPrompt = "Where can discernment stay compassionate rather than tipping into self-critique?",
        eclipticStartDeg = 150
    ),
    LIBRA(
        displayName = "Libra",
        glyph = "♎",
        element = ZodiacElement.AIR,
        modality = ZodiacModality.CARDINAL,
        dateRangeLabel = "Sep 23 – Oct 22",
        symbolicArchetype = "The Mirror of Equilibrium",
        keywords = listOf("Harmony", "Reciprocity", "Aesthetics", "Perspective"),
        reflectionSummary = "Symbolically associated with relational nuance, poise, and weighing values with care.",
        inquiryPrompt = "How do you honor your own center while staying attuned to the people around you?",
        eclipticStartDeg = 180
    ),
    SCORPIO(
        displayName = "Scorpio",
        glyph = "♏",
        element = ZodiacElement.WATER,
        modality = ZodiacModality.FIXED,
        dateRangeLabel = "Oct 23 – Nov 21",
        symbolicArchetype = "The Alchemist of Depth",
        keywords = listOf("Intensity", "Honesty", "Transformation", "Focus"),
        reflectionSummary = "Symbolically associated with looking beneath surfaces, quiet resilience, and inner renewal.",
        inquiryPrompt = "What truth becomes lighter simply by letting yourself name it plainly?",
        eclipticStartDeg = 210
    ),
    SAGITTARIUS(
        displayName = "Sagittarius",
        glyph = "♐",
        element = ZodiacElement.FIRE,
        modality = ZodiacModality.MUTABLE,
        dateRangeLabel = "Nov 22 – Dec 21",
        symbolicArchetype = "The Horizon Seeker",
        keywords = listOf("Meaning", "Exploration", "Candor", "Expansiveness"),
        reflectionSummary = "Symbolically associated with philosophical curiosity, movement, and searching for larger patterns.",
        inquiryPrompt = "What question feels wide enough to keep you learning for years?",
        eclipticStartDeg = 240
    ),
    CAPRICORN(
        displayName = "Capricorn",
        glyph = "♑",
        element = ZodiacElement.EARTH,
        modality = ZodiacModality.CARDINAL,
        dateRangeLabel = "Dec 22 – Jan 19",
        symbolicArchetype = "The Architect of Time",
        keywords = listOf("Endurance", "Integrity", "Structure", "Long view"),
        reflectionSummary = "Symbolically associated with steady mastery, quiet responsibility, and building things that last.",
        inquiryPrompt = "Which long-term commitment genuinely reflects your values rather than external duty?",
        eclipticStartDeg = 270
    ),
    AQUARIUS(
        displayName = "Aquarius",
        glyph = "♒",
        element = ZodiacElement.AIR,
        modality = ZodiacModality.FIXED,
        dateRangeLabel = "Jan 20 – Feb 18",
        symbolicArchetype = "The Independent Observer",
        keywords = listOf("Originality", "Systems", "Autonomy", "Foresight"),
        reflectionSummary = "Symbolically associated with fresh vantage points, unconventional thought, and collective imagination.",
        inquiryPrompt = "How do you balance intellectual detachment with deep human connection?",
        eclipticStartDeg = 300
    ),
    PISCES(
        displayName = "Pisces",
        glyph = "♓",
        element = ZodiacElement.WATER,
        modality = ZodiacModality.MUTABLE,
        dateRangeLabel = "Feb 19 – Mar 20",
        symbolicArchetype = "The Dreaming Horizon",
        keywords = listOf("Imagination", "Empathy", "Fluidity", "Contemplation"),
        reflectionSummary = "Symbolically associated with porous perception, poetic intuition, and compassion for complexity.",
        inquiryPrompt = "What helps your imagination stay anchored in the tangible world today?",
        eclipticStartDeg = 330
    );

    companion object {
        fun fromEclipticLongitude(longitudeDeg: Double): ZodiacSign {
            val normalized = ((longitudeDeg % 360.0) + 360.0) % 360.0
            val index = (normalized / 30.0).toInt().coerceIn(0, 11)
            return entries[index]
        }
    }
}

enum class CelestialBody(val displayName: String, val glyph: String) {
    SUN("Sun", "☉"),
    MOON("Moon", "☽"),
    ASCENDANT("Rising (Ascendant)", "↑"),
    MERCURY("Mercury", "☿"),
    VENUS("Venus", "♀"),
    MARS("Mars", "♂")
}

enum class CalculationPrecision(val label: String, val isVerified: Boolean) {
    VERIFIED_SOLAR_INTERIOR("Verified (Tropical Solar Model)", true),
    APPROXIMATE_CUSP_WINDOW("Approximate (Near Sign Cusp)", false),
    PENDING_EPHEMERIS("Planned (Phase 03 Ephemeris)", false)
}

data class BirthDataInput(
    val birthDate: LocalDate,
    val birthTime: LocalTime? = null,
    val birthTimeUnknown: Boolean = true,
    val birthPlace: String? = null
)

data class PlanetaryPosition(
    val body: CelestialBody,
    val sign: ZodiacSign?,
    val degreeInSign: Double?,
    val precision: CalculationPrecision,
    val note: String
)

data class AstrologyProfile(
    val sunSign: ZodiacSign,
    val solarLongitudeDeg: Double,
    val degreeInSign: Double,
    val isNearCusp: Boolean,
    val cuspNeighborSign: ZodiacSign?,
    val precision: CalculationPrecision,
    val precisionExplanation: String,
    val sunPosition: PlanetaryPosition,
    val upcomingPlacements: List<PlanetaryPosition>,
    val symbolicDisclaimer: String
)
