package io.github.rch40.luckyslake.domain

/** "Laps of Honor" milestones from luckysapp.com. A lap is one 1 km crossing. */
data class Badge(val name: String, val minLaps: Int)

object Badges {
    val all = listOf(
        Badge("Wall of Famer", 1),
        Badge("White Cap Recipient", 25),
        Badge("100K Club Member", 100),
        Badge("Yellow Cap Recipient", 150),
        Badge("T-Shirt Recipient", 200),
        Badge("Silver Cap Recipient", 500),
        Badge("Gold Cap Recipient", 1000),
        Badge("Yo-Yo Recipient", 1500),
        Badge("Lucky's Golden Fish", 2000),
    )

    /** The highest badge earned, or null before the first crossing. */
    fun current(totalLaps: Int): Badge? = all.lastOrNull { totalLaps >= it.minLaps }

    /** The next badge to aim for, or null once the Golden Fish is earned. */
    fun next(totalLaps: Int): Badge? = all.firstOrNull { totalLaps < it.minLaps }
}
