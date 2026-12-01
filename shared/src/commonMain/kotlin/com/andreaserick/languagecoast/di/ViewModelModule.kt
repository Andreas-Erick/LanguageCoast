package com.andreaserick.languagecoast.di

import com.andreaserick.languagecoast.ui.about.AboutYouViewModel
import com.andreaserick.languagecoast.ui.coast.CoastViewModel
import com.andreaserick.languagecoast.ui.create.CreateViewModel
import com.andreaserick.languagecoast.ui.island.IslandViewModel
import com.andreaserick.languagecoast.ui.mycoast.MyCoastViewModel
import com.andreaserick.languagecoast.ui.search.SearchViewModel
import com.andreaserick.languagecoast.ui.settings.AiSharingPromptViewModel
import com.andreaserick.languagecoast.ui.settings.BackupViewModel
import com.andreaserick.languagecoast.ui.settings.CardTransferViewModel
import com.andreaserick.languagecoast.ui.settings.SettingsViewModel
import com.andreaserick.languagecoast.ui.recap.RecapViewModel
import com.andreaserick.languagecoast.ui.study.StudyViewModel
import com.andreaserick.languagecoast.ui.studio.ConversationViewModel
import com.andreaserick.languagecoast.ui.studio.ReadingViewModel
import com.andreaserick.languagecoast.ui.studio.StudioViewModel
import com.andreaserick.languagecoast.ui.studio.WritingViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Every screen's ViewModel; Koin passes in the navigation arguments' SavedStateHandle where one is asked for. */
val viewModelModule = module {
    viewModelOf(::AboutYouViewModel)
    viewModelOf(::CoastViewModel)
    viewModelOf(::CreateViewModel)
    viewModelOf(::IslandViewModel)
    viewModelOf(::MyCoastViewModel)
    viewModelOf(::RecapViewModel)
    viewModelOf(::SearchViewModel)
    viewModelOf(::AiSharingPromptViewModel)
    viewModelOf(::BackupViewModel)
    viewModelOf(::CardTransferViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::StudyViewModel)
    viewModelOf(::StudioViewModel)
    viewModelOf(::ConversationViewModel)
    viewModelOf(::WritingViewModel)
    viewModelOf(::ReadingViewModel)
}
