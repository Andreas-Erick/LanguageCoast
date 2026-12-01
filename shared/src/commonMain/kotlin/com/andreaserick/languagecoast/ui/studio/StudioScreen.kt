package com.andreaserick.languagecoast.ui.studio

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.andreaserick.languagecoast.data.Languages
import com.andreaserick.languagecoast.data.Level
import com.andreaserick.languagecoast.ui.components.CoastButton
import com.andreaserick.languagecoast.ui.components.ContentCard
import com.andreaserick.languagecoast.ui.components.EmptyState
import com.andreaserick.languagecoast.ui.components.IconTile
import com.andreaserick.languagecoast.ui.components.ScreenHeader
import com.andreaserick.languagecoast.ui.components.ScreenMargin
import com.andreaserick.languagecoast.ui.components.SegmentedSwitch
import com.andreaserick.languagecoast.ui.components.coastChipBorder
import com.andreaserick.languagecoast.ui.components.coastChipColors
import com.andreaserick.languagecoast.ui.theme.TextPrimary
import com.andreaserick.languagecoast.ui.theme.TextSecondary
import org.koin.compose.viewmodel.koinViewModel

/**
 * The Studio tab: a language and a level, then a studio to use them in.
 *
 * @param onOpen Opens a studio on a language at a level.
 * @param onOpenSettings Opens Settings at the AI providers, for when none is set up.
 * @param onAddLanguage Opens Today, where a language is added, for a learner without one.
 */
@Composable
fun StudioScreen(
    onOpen: (studio: Studio, coastId: Int, coastName: String, level: Level) -> Unit,
    onOpenSettings: () -> Unit,
    onAddLanguage: () -> Unit,
    viewModel: StudioViewModel = koinViewModel()
) {
    val uiState = viewModel.uiState
    // A provider set up in Settings meanwhile counts as soon as the tab is back.
    LaunchedEffect(Unit) { viewModel.refreshAi() }

    if (!uiState.isLoading && uiState.coasts.isEmpty()) {
        EmptyState(
            icon = Icons.Default.Translate,
            title = "No language yet",
            body = "Add a language on Today, and you can talk, write and read in it here."
        ) {
            CoastButton(onClick = onAddLanguage) { Text("Add a language") }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ScreenHeader(title = "Your studio.", continuation = "Use what you've learned.")

        if (uiState.coasts.size > 1) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = ScreenMargin)
            ) {
                uiState.coasts.forEach { summary ->
                    val selected = summary.coast.coastId == uiState.selectedCoastId
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.selectCoast(summary.coast.coastId) },
                        label = { Text("${Languages.byName(summary.coast.language)?.flag ?: "🌍"}  ${summary.coast.displayName}") },
                        colors = coastChipColors(),
                        border = coastChipBorder(enabled = true, selected = selected)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Column(modifier = Modifier.padding(horizontal = ScreenMargin)) {
            Text("Level", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
            Spacer(modifier = Modifier.height(6.dp))
            // Six levels fit as codes; the one picked is named in full under them.
            SegmentedSwitch(
                options = Level.entries.map { it.label },
                selectedIndex = uiState.level.ordinal,
                onSelect = { viewModel.selectLevel(Level.entries[it]) },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(uiState.level.shortLabel, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
            Text(
                "${uiState.level.can} Guessed from the cards you've learned; change it any time.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(horizontal = ScreenMargin).padding(bottom = 24.dp)) {
            uiState.aiProblem?.let { problem ->
                ContentCard {
                    Text("The studios need an AI provider", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(problem, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Spacer(modifier = Modifier.height(12.dp))
                    CoastButton(onClick = onOpenSettings) { Text("Set one up") }
                }
            }
            val coast = uiState.selectedCoast?.coast
            val ready = coast != null && uiState.aiProblem == null
            // Practice sheets are drawn as PDFs, which only the Android app can do.
            Studio.entries.filter { it != Studio.PracticeSheets || uiState.canPrintSheets }.forEach { studio ->
                StudioCard(
                    studio = studio,
                    enabled = ready,
                    onClick = { if (coast != null) onOpen(studio, coast.coastId, coast.displayName, uiState.level) }
                )
            }
        }
    }
}

/** The studios, in the order the tab shows them. */
enum class Studio(val title: String, val description: String, val icon: ImageVector) {
    Conversation("Conversation", "Role-play a scene with the AI. It answers at your level and corrects you as you go.", Icons.Default.Chat),
    Writing("Writing", "Keep a journal. Each entry comes back corrected, and your mistakes can become cards.", Icons.Default.Edit),
    Reading("Reading", "Read a story made from words you know, or paste a text. Tap any word to have it explained.", Icons.AutoMirrored.Filled.MenuBook),
    PracticeSheets("Practice sheets", "Print exercises written from your cards, weighted toward the ones you keep forgetting.", Icons.Default.PictureAsPdf)
}

@Composable
private fun StudioCard(studio: Studio, enabled: Boolean, onClick: () -> Unit) {
    ContentCard(onClick = if (enabled) onClick else null, onClickLabel = "open ${studio.title}") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile { Icon(studio.icon, contentDescription = null) }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    studio.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) TextPrimary else TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(studio.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}
