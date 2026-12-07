package com.innerverse.app.astrology

import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.PI
import kotlin.math.floor
import kotlin.math.sin

/**
 * Independent Western tropical astrology calculation engine.
 * Deliberately decoupled from AI providers and persistence layers.
 *
 * Uses a low-precision astronomical solar longitude model (Meeus / USNO approximation,
 * accuracy ~0.01 deg for geocentric apparent longitude) to determine the Western tropical
 * Sun sign and flag dates near sign ingresses (cusps) when birth time or timezone is unknown.
 */
object AstrologyEngine {

    const val SYMBOLIC_DISCLAIMER =
        "Astrological profiles in Innerverse are symbolic lenses for contemplation and self-inquiry, " +
            "not scientific measurements, personality diagnoses, or predictions."

    fun calculateProfile(input: BirthDataInput): AstrologyProfile {
        val hourDecimal = if (!input.birthTimeUnknown && input.birthTime != null) {
            input.birthTime.hour + (input.birthTime.minute / 60.0)
        } else {
            12.0 // Midday reference when birth time is unknown
        }

        val jd = toJulianDay(input.birthDate, hourDecimal)
        val solarLon = approximateSolarLongitudeDeg(jd)
        val sunSign = ZodiacSign.fromEclipticLongitude(solarLon)
        val degreeInSign = solarLon - sunSign.eclipticStartDeg

        // Detect cusp boundary: within 1.25 degrees of sign ingress (~30 hours)
        val nearStart = degreeInSign < 1.25
        val nearEnd = degreeInSign > 28.75
        val isNearCusp = nearStart || nearEnd

        val cuspNeighbor = when {
            nearStart -> ZodiacSign.entries[(sunSign.ordinal + 11) % 12]
            nearEnd -> ZodiacSign.entries[(sunSign.ordinal + 1) % 12]
            else -> null
        }

        val precision = when {
            isNearCusp && input.birthTimeUnknown -> CalculationPrecision.APPROXIMATE_CUSP_WINDOW
            isNearCusp -> CalculationPrecision.APPROXIMATE_CUSP_WINDOW
            else -> CalculationPrecision.VERIFIED_SOLAR_INTERIOR
        }

        val precisionExplanation = when {
            isNearCusp && input.birthTimeUnknown ->
                "Your birth date falls near the tropical boundary between ${sunSign.displayName} and " +
                    "${cuspNeighbor?.displayName}. Without an exact birth time and UTC offset, this Sun sign is approximate."
            isNearCusp ->
                "Your birth date falls near a tropical sign ingress (within ~1.25°). Local timezone-to-UTC " +
                    "conversion is approximated in this offline build, so this cusp placement is labeled approximate."
            !input.birthTimeUnknown && input.birthTime != null ->
                "Verified within the interior of tropical ${sunSign.displayName} (~${String.format("%.1f", degreeInSign)}°). " +
                    "Well clear of seasonal cusp boundaries."
            else ->
                "Verified within the interior of tropical ${sunSign.displayName} (~${String.format("%.1f", degreeInSign)}° at midday reference). " +
                    "Clear of seasonal sign boundaries even without birth time."
        }

        val sunPosition = PlanetaryPosition(
            body = CelestialBody.SUN,
            sign = sunSign,
            degreeInSign = degreeInSign,
            precision = precision,
            note = precisionExplanation
        )

        val timeNote = if (input.birthTimeUnknown || input.birthTime == null) {
            "Requires birth time and full ephemeris (Phase 03)."
        } else if (input.birthPlace.isNullOrBlank()) {
            "Birth time recorded (${formatTime(input.birthTime)}). Add birthplace + Phase 03 ephemeris for calculation."
        } else {
            "Birth time (${formatTime(input.birthTime)}) & place (${input.birthPlace}) stored; ready for Phase 03 ephemeris."
        }

        val upcomingPlacements = listOf(
            PlanetaryPosition(
                body = CelestialBody.MOON,
                sign = null,
                degreeInSign = null,
                precision = CalculationPrecision.PENDING_EPHEMERIS,
                note = "Lunar sign moves ~13° per day. $timeNote"
            ),
            PlanetaryPosition(
                body = CelestialBody.ASCENDANT,
                sign = null,
                degreeInSign = null,
                precision = CalculationPrecision.PENDING_EPHEMERIS,
                note = "Rising sign depends on exact time & geographic coordinates. $timeNote"
            ),
            PlanetaryPosition(
                body = CelestialBody.MERCURY,
                sign = null,
                degreeInSign = null,
                precision = CalculationPrecision.PENDING_EPHEMERIS,
                note = "Planned planetary ephemeris slot for Phase 03."
            ),
            PlanetaryPosition(
                body = CelestialBody.VENUS,
                sign = null,
                degreeInSign = null,
                precision = CalculationPrecision.PENDING_EPHEMERIS,
                note = "Planned planetary ephemeris slot for Phase 03."
            ),
            PlanetaryPosition(
                body = CelestialBody.MARS,
                sign = null,
                degreeInSign = null,
                precision = CalculationPrecision.PENDING_EPHEMERIS,
                note = "Planned planetary ephemeris slot for Phase 03."
            )
        )

        return AstrologyProfile(
            sunSign = sunSign,
            solarLongitudeDeg = solarLon,
            degreeInSign = degreeInSign,
            isNearCusp = isNearCusp,
            cuspNeighborSign = cuspNeighbor,
            precision = precision,
            precisionExplanation = precisionExplanation,
            sunPosition = sunPosition,
            upcomingPlacements = upcomingPlacements,
            symbolicDisclaimer = SYMBOLIC_DISCLAIMER
        )
    }

    /**
     * Converts Gregorian date + decimal UTC-approx hour to Julian Day.
     */
    internal fun toJulianDay(date: LocalDate, hourDecimal: Double): Double {
        var year = date.year
        var month = date.monthValue
        val day = date.dayOfMonth + hourDecimal / 24.0
        if (month <= 2) {
            year -= 1
            month += 12
        }
        val a = floor(year / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (year + 4716)) +
            floor(30.6001 * (month + 1)) +
            day + b - 1524.5
    }

    /**
     * Low-precision geocentric apparent solar longitude in degrees [0, 360)
     * based on the Astronomical Almanac / Meeus simplified formula relative to J2000.0.
     */
    internal fun approximateSolarLongitudeDeg(julianDay: Double): Double {
        val d = julianDay - 2451545.0
        val g = normalizeDeg(357.529 + 0.98560028 * d) // Mean anomaly
        val q = normalizeDeg(280.459 + 0.98564736 * d) // Mean longitude
        val gRad = g * PI / 180.0
        val l = q + 1.915 * sin(gRad) + 0.020 * sin(2.0 * gRad)
        return normalizeDeg(l)
    }

    private fun normalizeDeg(deg: Double): Double = ((deg % 360.0) + 360.0) % 360.0

    private fun formatTime(time: LocalTime): String =
        String.format("%02d:%02d", time.hour, time.minute)

    fun parseDateOrNull(isoDate: String?): LocalDate? {
        if (isoDate.isNullOrBlank()) return null
        return runCatching { LocalDate.parse(isoDate.trim()) }.getOrNull()
    }

    fun parseTimeOrNull(isoTime: String?): LocalTime? {
        if (isoTime.isNullOrBlank()) return null
        return runCatching { LocalTime.parse(isoTime.trim()) }.getOrNull()
    }
}
