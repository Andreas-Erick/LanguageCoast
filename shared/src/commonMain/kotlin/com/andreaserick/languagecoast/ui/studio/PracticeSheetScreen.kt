package com.andreaserick.languagecoast.ui.studio

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.andreaserick.languagecoast.data.Languages
import com.andreaserick.languagecoast.ui.coast.CoastViewModel
import com.andreaserick.languagecoast.ui.coast.WorksheetContent
import com.andreaserick.languagecoast.ui.coast.rememberWorksheetFiles
import com.andreaserick.languagecoast.ui.components.CoastButton
import com.andreaserick.languagecoast.ui.components.EmptyState
import com.andreaserick.languagecoast.ui.components.KeepScreenOn
import com.andreaserick.languagecoast.ui.components.ScreenHeader
import org.koin.compose.viewmodel.koinViewModel

/**
 * Practice sheets, as a page of the Studio: a printable sheet of exercises written from one language's cards.
 * The sheet's state and its writing live in [CoastViewModel], which reads the language from the route
 * (coastId and coastName) the same way it does for a language's own page.
 */
@Composable
fun PracticeSheetScreen(onNavigateBack: () -> Unit, viewModel: CoastViewModel = koinViewModel()) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val files = rememberWorksheetFiles()
    // A practice sheet takes minutes and stops when the screen goes dark.
    if (uiState.worksheet.isCreating) KeepScreenOn()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = "Practice sheets",
            subtitle = "${Languages.byName(uiState.coastLanguage)?.flag ?: "🌍"} ${uiState.coastName}",
            onBack = onNavigateBack
        )
        when {
            uiState.isLoading -> Unit
            uiState.islands.isEmpty() -> EmptyState(
                icon = Icons.Default.PictureAsPdf,
                title = "No cards to practise yet",
                body = "A sheet is written from this language's cards. Add some topics first."
            ) {
                CoastButton(onClick = onNavigateBack) { Text("Back to the Studio") }
            }
            else -> WorksheetContent(
                state = uiState.worksheet,
                coastLanguage = uiState.coastLanguage,
                nativeLanguage = uiState.nativeLanguage,
                islands = uiState.islands,
                provider = uiState.translationProvider,
                files = files,
                onOptionsChange = viewModel::setWorksheetOptions,
                onCreate = viewModel::createWorksheet,
                onCancel = viewModel::cancelWorksheet,
                onStartNew = viewModel::startNewWorksheet,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
