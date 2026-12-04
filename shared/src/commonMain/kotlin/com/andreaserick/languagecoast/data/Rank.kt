package com.andreaserick.languagecoast.data

/**
 * The ranks a daily streak earns, from a first day to three unbroken years. A rank is set by the longest streak
 * ever reached ([SettingsRepository.bestStreak]), so it is kept when a streak breaks: the count starts again,
 * the medal stays.
 *
 * @property days The streak, in days, that earns this rank.
 * @property title What the rank is called.
 * @property span [days] as people say it: "2 weeks", "1 year".
 * @property motto One line about what reaching it means, for the rank card.
 */
enum class Rank(val days: Int, val title: String, val span: String, val motto: String) {
    Spark(1, "Spark", "1 day", "Every language starts with one spark."),
    Ember(3, "Ember", "3 days", "Three days in. The fire caught."),
    Lantern(7, "Lantern", "1 week", "A week of light, carried into the dark."),
    Compass(14, "Compass", "2 weeks", "Two weeks. You know which way you're heading."),
    Wayfarer(30, "Wayfarer", "1 month", "A month on the road, one day at a time."),
    Navigator(60, "Navigator", "2 months", "Sixty days. You steer by habit now."),
    Voyager(100, "Voyager", "100 days", "A hundred days across open water."),
    Cartographer(180, "Cartographer", "6 months", "Half a year. You're mapping the language yourself."),
    Luminary(270, "Luminary", "9 months", "Nine months. Others learn by your light."),
    Lodestar(365, "Lodestar", "1 year", "One full year. You are your own north star."),
    Meridian(545, "Meridian", "18 months", "A year and a half, circling the whole world of words."),
    Zenith(730, "Zenith", "2 years", "Two years at the top of the sky."),
    Polyglot(1095, "Polyglot", "3 years", "Three years, unbroken. Forged in every season.");

    /** Its place on the ladder, from 1 (Spark) to 13 (Polyglot). */
    val tier: Int get() = ordinal + 1

    /** [tier] in Roman numerals, as the medal's ribbon shows it. */
    val numeral: String get() = NUMERALS[ordinal]

    /** The rank after this one, or null at the top. */
    val next: Rank? get() = entries.getOrNull(ordinal + 1)

    companion object {
        private val NUMERALS = listOf("I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII", "XIII")

        /** The rank a best streak of [days] has earned, or null before the first day. */
        fun earnedWith(days: Int): Rank? = entries.lastOrNull { days >= it.days }

        /** The next rank to reach with a best streak of [days], or null once every rank is earned. */
        fun nextAfter(days: Int): Rank? = entries.firstOrNull { days < it.days }

        /**
         * The rank reached by going from a best streak of [before] to [after], if that crossed into a new one:
         * what a rank-up moment celebrates. Null if no new rank was reached.
         */
        fun reachedBetween(before: Int, after: Int): Rank? =
            earnedWith(after)?.takeIf { after > before && it != earnedWith(before) }
    }
}

/**
 * How far a streak is from the next rank: [progress] from 0 to 1 between the rank earned and the next, and the
 * days still to go. Null [next] means every rank is earned.
 */
data class RankProgress(val earned: Rank?, val next: Rank?, val daysToGo: Int, val progress: Float)

/**
 * Where [streak] stands on the way to the next rank above [bestStreak]'s. Progress counts the current streak,
 * since that is what has to grow to reach it.
 */
fun rankProgress(streak: Int, bestStreak: Int): RankProgress {
    val best = maxOf(streak, bestStreak)
    val earned = Rank.earnedWith(best)
    val next = Rank.nextAfter(best) ?: return RankProgress(earned, null, 0, 1f)
    val from = earned?.days ?: 0
    val span = (next.days - from).coerceAtLeast(1)
    val progress = ((streak - from).toFloat() / span).coerceIn(0f, 1f)
    return RankProgress(earned, next, (next.days - streak).coerceAtLeast(0), progress)
}
