package com.andreaserick.languagecoast.navigation

import com.andreaserick.languagecoast.data.BONUS_NEW_SENTENCES
import com.andreaserick.languagecoast.data.StudyScope
import kotlinx.serialization.Serializable

// Top-level destinations shown in the bottom navigation bar
@Serializable
object CreateScreenRoute

@Serializable
object MyCoastScreenRoute

/** Settings. [focus] names a section to open at (e.g. backup), or null for the top. */
@Serializable
data class SettingsScreenRoute(val focus: String? = null)

/**
 * The questions the app asks about the user, opened from Settings or from a coast. [islandId] is the
 * island about the user ([com.andreaserick.languagecoast.data.PersonalIsland.id]) to open at, or empty.
 */
@Serializable
data class AboutYouScreenRoute(val islandId: String = "")

/** The Studio tab: conversation, writing and reading in a language. */
@Serializable
object StudioScreenRoute

/** A role-play on coast [coastId], pitched at [level] (a [com.andreaserick.languagecoast.data.Level] name). */
@Serializable
data class ConversationScreenRoute(val coastId: Int, val level: String)

/** The journal of coast [coastId], pitched at [level]. */
@Serializable
data class WritingScreenRoute(val coastId: Int, val level: String)

/** A text to read on coast [coastId], pitched at [level]. */
@Serializable
data class ReadingScreenRoute(val coastId: Int, val level: String)

/**
 * The practice sheets of coast [coastId], opened from the Studio. Named like [CoastScreenRoute]'s arguments,
 * since the sheet is run by the coast's ViewModel.
 */
@Serializable
data class PracticeSheetScreenRoute(val coastId: Int, val coastName: String)

// Search across all coasts, opened from My Coasts
@Serializable
object SearchScreenRoute

// The month's study recap, opened from My Coasts
@Serializable
object RecapScreenRoute

// The islands of a single coast, opened from My Coasts
@Serializable
data class CoastScreenRoute(
    val coastId: Int,
    val coastName: String
)

/**
 * A study session. [scope] says what it covers: one island ("island", the default), every island of a
 * coast ("coast"), today's due cards across all coasts ("today"), the leaky words the user keeps
 * forgetting ("leaky") or the daily session on one coast ("daily": a few due cards, then a few new
 * sentences). [islandName] doubles as the session's title for the other scopes.
 *
 * [bonusNew] above 0 makes a daily session a bonus round: no reviews, up to that many new cards and
 * sentences. It is what "Keep going" after the first daily session opens.
 */
@Serializable
data class StudyScreenRoute(
    val islandId: Int = 0,
    val islandName: String = "",
    val scope: String = SCOPE_ISLAND,
    val coastId: Int = 0,
    val bonusNew: Int = 0
) {
    companion object {
        val SCOPE_ISLAND = StudyScope.Island.key
        val SCOPE_COAST = StudyScope.Coast.key
        val SCOPE_TODAY = StudyScope.Today.key
        val SCOPE_LEAKY = StudyScope.Leaky.key
        val SCOPE_DAILY = StudyScope.Daily.key

        fun island(islandId: Int, islandName: String) = StudyScreenRoute(islandId = islandId, islandName = islandName)
        fun coast(coastId: Int, coastName: String) = StudyScreenRoute(islandName = coastName, scope = SCOPE_COAST, coastId = coastId)
        val Today = StudyScreenRoute(islandName = "Today's review", scope = SCOPE_TODAY)
        val Leaky = StudyScreenRoute(islandName = "Words you keep forgetting", scope = SCOPE_LEAKY)
        fun daily(coastId: Int, language: String) = StudyScreenRoute(islandName = "Today · $language", scope = SCOPE_DAILY, coastId = coastId)
        fun bonus(coastId: Int, language: String, count: Int = BONUS_NEW_SENTENCES) =
            StudyScreenRoute(islandName = "Bonus round · $language", scope = SCOPE_DAILY, coastId = coastId, bonusNew = count)
    }
}

// The cards of a single island, opened from a coast or a study session
@Serializable
data class IslandScreenRoute(
    val islandId: Int,
    val islandName: String
)
