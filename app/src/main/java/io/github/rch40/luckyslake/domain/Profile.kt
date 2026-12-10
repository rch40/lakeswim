package io.github.rch40.luckyslake.domain

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.Period

/** The swimmer's settings, matching luckysapp.com's Settings page. */
@Serializable
data class Profile(
    val firstName: String = "",
    val lastName: String = "",
    /** Crossings swum before using the app, added to the total like on the site. */
    val previousCrossings: Int = 0,
    val leaderboardOptIn: Boolean = true,
) {
    val displayName: String get() = listOf(firstName, lastName).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "You" }
}

object Stats {
    fun totalCrossings(profile: Profile, swims: List<Swim>): Int =
        profile.previousCrossings + swims.filter { !it.deleted && it.isConfirmed }.sumOf { it.crossings }

    /** "1 YRS 4 MO" style text, from the first logged swim to [today]. */
    fun activeFor(firstSwim: LocalDate?, today: LocalDate): String {
        if (firstSwim == null || firstSwim.isAfter(today)) return "–"
        val p = Period.between(firstSwim, today)
        return when {
            p.years > 0 -> "${p.years} YRS ${p.months} MO"
            p.months > 0 -> "${p.months} MO"
            else -> "${p.days} DAYS"
        }
    }
}
