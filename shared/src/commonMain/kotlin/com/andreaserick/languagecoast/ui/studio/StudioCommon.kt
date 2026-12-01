package com.andreaserick.languagecoast.ui.studio

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.andreaserick.languagecoast.data.AddedCard
import com.andreaserick.languagecoast.data.Coast
import com.andreaserick.languagecoast.data.FlashcardRepository
import com.andreaserick.languagecoast.data.Level
import com.andreaserick.languagecoast.data.SettingsRepository
import com.andreaserick.languagecoast.data.StudioIsland
import com.andreaserick.languagecoast.data.Wording
import com.andreaserick.languagecoast.ui.theme.CoralText
import com.andreaserick.languagecoast.ui.theme.TextSecondary
import kotlinx.coroutines.flow.first

/** What every studio needs to know about the coast it is on and the learner. */
data class StudioSetup(
    val coast: Coast,
    val nativeLanguage: String,
    val wording: Wording,
    val level: Level
) {
    val targetLanguage: String get() = coast.language
    val region: String? get() = coast.region
}

/** The setup of a studio on coast [coastId] at the level named [levelName]; null if the coast is gone. */
suspend fun loadStudioSetup(flashcards: FlashcardRepository, settings: SettingsRepository, coastId: Int, levelName: String): StudioSetup? {
    val coast = flashcards.observeCoast(coastId).first() ?: return null
    return StudioSetup(
        coast = coast,
        nativeLanguage = settings.nativeLanguage.first(),
        wording = settings.wording.first(),
        level = Level.entries.firstOrNull { it.name == levelName } ?: Level.A1
    )
}

/** Saves a sentence met in a studio as a card on that studio's island of coast [coastId]. */
suspend fun saveStudioCard(
    flashcards: FlashcardRepository,
    coastId: Int,
    island: StudioIsland,
    nativeText: String,
    targetText: String,
    note: String? = null
): AddedCard = flashcards.addFlashcard(
    coastId = coastId,
    nativeText = nativeText.trim(),
    targetText = targetText.trim(),
    category = island.islandName,
    emoji = island.emoji,
    note = note?.trim()?.takeIf { it.isNotEmpty() }
)

/** What the snackbar says once a card is saved from a studio. */
fun savedMessage(island: StudioIsland) = "Saved to ${island.emoji} ${island.islandName}"

/** A quiet line that the AI provider is working, with a spinner. Read out by screen readers. */
@Composable
fun StudioWorking(text: String, modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.semantics { liveRegion = LiveRegionMode.Polite }
    ) {
        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
    }
}

/** What went wrong, in the coral of errors, with an optional action under it. */
@Composable
fun StudioError(message: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(verticalAlignment = Alignment.Top) {
            Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = CoralText, modifier = Modifier.size(20.dp).padding(top = 2.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(message, style = MaterialTheme.typography.bodyMedium, color = CoralText)
        }
        action?.invoke()
    }
}
