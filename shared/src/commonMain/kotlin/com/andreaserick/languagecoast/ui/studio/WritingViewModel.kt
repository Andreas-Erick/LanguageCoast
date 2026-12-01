package com.andreaserick.languagecoast.ui.studio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreaserick.languagecoast.data.AddedCard
import com.andreaserick.languagecoast.data.AskAi
import com.andreaserick.languagecoast.data.FlashcardRepository
import com.andreaserick.languagecoast.data.JOURNAL_ENTRY_LIMIT
import com.andreaserick.languagecoast.data.JOURNAL_PROMPTS
import com.andreaserick.languagecoast.data.JournalEntry
import com.andreaserick.languagecoast.data.JournalMistake
import com.andreaserick.languagecoast.data.JournalRepository
import com.andreaserick.languagecoast.data.SettingsRepository
import com.andreaserick.languagecoast.data.StudioIsland
import com.andreaserick.languagecoast.data.Translator
import com.andreaserick.languagecoast.data.buildJournalReviewPrompt
import com.andreaserick.languagecoast.data.parseJournalReview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The journal.
 *
 * @property prompts What to write about at the learner's level, in a shuffled order.
 * @property promptIndex The prompt being answered, or null for free writing.
 * @property openEntryId The entry being looked at, with its correction.
 * @property checkingEntryId The entry being corrected right now.
 * @property savedMistakes Mistakes saved as cards: the entry's ID and the mistake's place in its correction.
 */
data class WritingUiState(
    val setup: StudioSetup? = null,
    val entries: List<JournalEntry> = emptyList(),
    val prompts: List<String> = emptyList(),
    val promptIndex: Int? = 0,
    val openEntryId: Int? = null,
    val checkingEntryId: Int? = null,
    val error: String? = null,
    val savedMistakes: Set<Pair<Int, Int>> = emptySet(),
    val isMissing: Boolean = false
) {
    val prompt: String? get() = promptIndex?.let { prompts.getOrNull(it) }
    val openEntry: JournalEntry? get() = entries.firstOrNull { it.entryId == openEntryId }
}

class WritingViewModel(
    savedStateHandle: SavedStateHandle,
    private val flashcards: FlashcardRepository,
    private val journal: JournalRepository,
    private val settings: SettingsRepository,
    translator: Translator
) : ViewModel() {

    private val coastId: Int = checkNotNull(savedStateHandle["coastId"])
    private val levelName: String = savedStateHandle["level"] ?: ""
    private val askAi = AskAi(translator, settings)

    var uiState by mutableStateOf(WritingUiState())
        private set

    /** What the learner is writing; Compose state so the field never waits on anything. */
    var draft by mutableStateOf("")
        private set

    init {
        viewModelScope.launch {
            val setup = loadStudioSetup(flashcards, settings, coastId, levelName)
            if (setup == null) {
                uiState = uiState.copy(isMissing = true)
                return@launch
            }
            uiState = uiState.copy(setup = setup, prompts = JOURNAL_PROMPTS.getValue(setup.level).shuffled())
            journal.observeEntries(coastId).collectLatest { entries -> uiState = uiState.copy(entries = entries) }
        }
    }

    fun onDraftChange(text: String) {
        draft = text.take(JOURNAL_ENTRY_LIMIT)
    }

    fun nextPrompt() {
        val count = uiState.prompts.size
        if (count == 0) return
        uiState = uiState.copy(promptIndex = ((uiState.promptIndex ?: -1) + 1) % count)
    }

    fun writeFreely() {
        uiState = uiState.copy(promptIndex = null)
    }

    /** Saves the draft as an entry and has it corrected; the entry is kept even if the correction fails. */
    fun submit() {
        val text = draft.trim()
        if (text.isEmpty() || uiState.checkingEntryId != null) return
        viewModelScope.launch {
            val entry = JournalEntry(coastId = coastId, prompt = uiState.prompt, text = text)
            val id = journal.save(entry)
            draft = ""
            uiState = uiState.copy(openEntryId = id)
            check(entry.copy(entryId = id))
            // The next entry gets a fresh prompt.
            if (uiState.promptIndex != null) nextPrompt()
        }
    }

    /** Has [entry] corrected (again). */
    fun recheck(entry: JournalEntry) {
        if (uiState.checkingEntryId == null) viewModelScope.launch { check(entry) }
    }

    private suspend fun check(entry: JournalEntry) {
        val setup = uiState.setup ?: return
        uiState = uiState.copy(checkingEntryId = entry.entryId, error = null)
        val prompt = buildJournalReviewPrompt(entry.text, entry.prompt, setup.level, setup.nativeLanguage, setup.targetLanguage, setup.region, setup.wording)
        // The answer is kept as it came, once it can be read.
        val reply = askAi.ask(prompt) { text -> text.takeIf { parseJournalReview(it) != null } }
        reply.value?.let { journal.save(entry.copy(review = it)) }
        uiState = uiState.copy(checkingEntryId = null, error = reply.error)
    }

    fun open(entry: JournalEntry) {
        uiState = uiState.copy(openEntryId = entry.entryId, error = null)
    }

    fun close() {
        uiState = uiState.copy(openEntryId = null, error = null)
    }

    fun delete(entry: JournalEntry, onDeleted: () -> Unit) {
        viewModelScope.launch {
            journal.delete(entry)
            if (uiState.openEntryId == entry.entryId) close()
            onDeleted()
        }
    }

    fun restore(entry: JournalEntry) {
        viewModelScope.launch { journal.restore(entry) }
    }

    /** Saves [mistake] as a card: what it means on the front, the right form on the back, and why as its note. */
    fun saveMistake(entry: JournalEntry, index: Int, mistake: JournalMistake, onSaved: (AddedCard) -> Unit) {
        val key = entry.entryId to index
        if (key in uiState.savedMistakes) return
        uiState = uiState.copy(savedMistakes = uiState.savedMistakes + key)
        viewModelScope.launch {
            val added = saveStudioCard(flashcards, coastId, StudioIsland.Writing, mistake.meaning, mistake.right, note = "You wrote \"${mistake.wrong}\". ${mistake.why}")
            onSaved(added)
        }
    }

    /** Saves every mistake of [entry] not saved yet; [onSaved] gets their places and the cards added. */
    fun saveAllMistakes(entry: JournalEntry, mistakes: List<JournalMistake>, onSaved: (indexes: List<Int>, added: List<AddedCard>) -> Unit) {
        val pending = mistakes.withIndex().filter { (entry.entryId to it.index) !in uiState.savedMistakes }
        if (pending.isEmpty()) return
        uiState = uiState.copy(savedMistakes = uiState.savedMistakes + pending.map { entry.entryId to it.index })
        viewModelScope.launch {
            val added = pending.map { (_, mistake) ->
                saveStudioCard(flashcards, coastId, StudioIsland.Writing, mistake.meaning, mistake.right, note = "You wrote \"${mistake.wrong}\". ${mistake.why}")
            }
            onSaved(pending.map { it.index }, added)
        }
    }

    fun undoSaves(entry: JournalEntry, indexes: List<Int>, added: List<AddedCard>) {
        viewModelScope.launch {
            flashcards.undoAddAll(added)
            uiState = uiState.copy(savedMistakes = uiState.savedMistakes - indexes.map { entry.entryId to it }.toSet())
        }
    }
}
