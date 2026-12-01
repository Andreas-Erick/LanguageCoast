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
import com.andreaserick.languagecoast.data.READING_TEXT_LIMIT
import com.andreaserick.languagecoast.data.ReadingText
import com.andreaserick.languagecoast.data.STORY_KNOWN_SENTENCES
import com.andreaserick.languagecoast.data.SettingsRepository
import com.andreaserick.languagecoast.data.StoryLength
import com.andreaserick.languagecoast.data.StudioIsland
import com.andreaserick.languagecoast.data.Translator
import com.andreaserick.languagecoast.data.buildExplainPrompt
import com.andreaserick.languagecoast.data.buildSentenceMeaningPrompt
import com.andreaserick.languagecoast.data.buildStoryPrompt
import com.andreaserick.languagecoast.data.parseCardAnswer
import com.andreaserick.languagecoast.data.parseSentenceMeaning
import com.andreaserick.languagecoast.data.parseStory
import com.andreaserick.languagecoast.data.sentenceAround
import com.andreaserick.languagecoast.data.wordRangeAt
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The word tapped in a text, the sentence it is in, and what the AI provider said about them. */
data class TappedWord(
    val range: IntRange,
    val word: String,
    val sentence: String,
    val explanation: String? = null,
    val isExplaining: Boolean = true,
    val meaning: String? = null,
    val isTranslating: Boolean = false,
    val error: String? = null
)

/**
 * Reading.
 *
 * @property text The text being read, or null while the learner picks one.
 * @property isWriting A story is being written.
 * @property savedSentences Sentences of [text] saved as cards.
 */
data class ReadingUiState(
    val setup: StudioSetup? = null,
    val text: ReadingText? = null,
    val isWriting: Boolean = false,
    val error: String? = null,
    val tapped: TappedWord? = null,
    val savingSentence: Boolean = false,
    val savedSentences: Set<String> = emptySet(),
    val knownCount: Int = 0,
    val isMissing: Boolean = false
)

class ReadingViewModel(
    savedStateHandle: SavedStateHandle,
    private val flashcards: FlashcardRepository,
    private val settings: SettingsRepository,
    translator: Translator
) : ViewModel() {

    private val coastId: Int = checkNotNull(savedStateHandle["coastId"])
    private val levelName: String = savedStateHandle["level"] ?: ""
    private val askAi = AskAi(translator, settings)
    private var tapJob: Job? = null

    /** The coast's cards in the target language, learned ones first, for a story to be written around. */
    private var knownSentences: List<String> = emptyList()

    var uiState by mutableStateOf(ReadingUiState())
        private set

    init {
        viewModelScope.launch {
            val setup = loadStudioSetup(flashcards, settings, coastId, levelName)
            if (setup == null) {
                uiState = uiState.copy(isMissing = true)
                return@launch
            }
            val cards = flashcards.getWorksheetCards(coastId)
            knownSentences = cards.filter { it.lastReviewed != null }.map { it.targetText }.shuffled() +
                cards.filter { it.lastReviewed == null }.map { it.targetText }.shuffled()
            uiState = uiState.copy(setup = setup, knownCount = cards.count { it.lastReviewed != null })
        }
    }

    fun writeStory(length: StoryLength, theme: String) {
        val setup = uiState.setup ?: return
        if (uiState.isWriting) return
        uiState = uiState.copy(isWriting = true, error = null)
        viewModelScope.launch {
            val prompt = buildStoryPrompt(
                setup.level, length, theme.takeIf { it.isNotBlank() },
                knownSentences.take(STORY_KNOWN_SENTENCES), setup.nativeLanguage, setup.targetLanguage, setup.region
            )
            val reply = askAi.ask(prompt, ::parseStory)
            uiState = uiState.copy(isWriting = false, error = reply.error, text = reply.value ?: uiState.text, savedSentences = emptySet())
        }
    }

    fun readPasted(title: String, body: String) {
        val text = body.trim().take(READING_TEXT_LIMIT)
        if (text.isEmpty()) return
        uiState = uiState.copy(text = ReadingText(title.trim().ifEmpty { "Your text" }, text), error = null, savedSentences = emptySet())
    }

    /** Back to picking a text. */
    fun closeText() {
        tapJob?.cancel()
        uiState = uiState.copy(text = null, tapped = null, error = null)
    }

    /** The learner tapped character [offset] of the text's body: explain the word there, in its sentence. */
    fun tap(offset: Int) {
        val setup = uiState.setup ?: return
        val body = uiState.text?.body ?: return
        val range = wordRangeAt(body, offset) ?: return
        if (uiState.tapped?.range == range) return
        val word = body.substring(range.first, range.last + 1)
        val sentence = sentenceAround(body, offset)
        tapJob?.cancel()
        uiState = uiState.copy(tapped = TappedWord(range, word, sentence))
        tapJob = viewModelScope.launch {
            val reply = askAi.ask(buildExplainPrompt(word, sentence, setup.targetLanguage, setup.nativeLanguage), ::parseCardAnswer)
            uiState.tapped?.takeIf { it.range == range }?.let {
                uiState = uiState.copy(tapped = it.copy(explanation = reply.value, isExplaining = false, error = reply.error))
            }
        }
    }

    fun dismissTapped() {
        tapJob?.cancel()
        uiState = uiState.copy(tapped = null)
    }

    /** Translates the tapped word's sentence. */
    fun translateSentence() {
        viewModelScope.launch { meaningOfTapped() }
    }

    private suspend fun meaningOfTapped(): String? {
        val setup = uiState.setup ?: return null
        val tapped = uiState.tapped ?: return null
        tapped.meaning?.let { return it }
        uiState = uiState.copy(tapped = tapped.copy(isTranslating = true, error = null))
        val reply = askAi.ask(buildSentenceMeaningPrompt(tapped.sentence, setup.nativeLanguage, setup.targetLanguage), ::parseSentenceMeaning)
        uiState.tapped?.takeIf { it.range == tapped.range }?.let {
            uiState = uiState.copy(tapped = it.copy(meaning = reply.value, isTranslating = false, error = reply.error))
        }
        return reply.value
    }

    /** Saves the tapped word's sentence as a card, translating it first if it hasn't been. */
    fun saveSentence(onSaved: (AddedCard) -> Unit) {
        val tapped = uiState.tapped ?: return
        if (uiState.savingSentence || tapped.sentence in uiState.savedSentences) return
        uiState = uiState.copy(savingSentence = true)
        viewModelScope.launch {
            val meaning = meaningOfTapped()
            if (meaning == null) {
                uiState = uiState.copy(savingSentence = false)
                return@launch
            }
            val added = saveStudioCard(flashcards, coastId, StudioIsland.Reading, meaning, tapped.sentence)
            uiState = uiState.copy(savingSentence = false, savedSentences = uiState.savedSentences + tapped.sentence)
            onSaved(added)
        }
    }

    fun undoSave(sentence: String, added: AddedCard) {
        viewModelScope.launch {
            flashcards.undoAdd(added)
            uiState = uiState.copy(savedSentences = uiState.savedSentences - sentence)
        }
    }
}
