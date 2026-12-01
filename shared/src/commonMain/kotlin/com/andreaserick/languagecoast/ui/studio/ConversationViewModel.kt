package com.andreaserick.languagecoast.ui.studio

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.andreaserick.languagecoast.data.AddedCard
import com.andreaserick.languagecoast.data.AskAi
import com.andreaserick.languagecoast.data.CONVERSATION_MESSAGE_LIMIT
import com.andreaserick.languagecoast.data.ConversationTurn
import com.andreaserick.languagecoast.data.FlashcardRepository
import com.andreaserick.languagecoast.data.ReplyIdea
import com.andreaserick.languagecoast.data.Scenario
import com.andreaserick.languagecoast.data.SettingsRepository
import com.andreaserick.languagecoast.data.Speaker
import com.andreaserick.languagecoast.data.StudioIsland
import com.andreaserick.languagecoast.data.Translator
import com.andreaserick.languagecoast.data.buildConversationPrompt
import com.andreaserick.languagecoast.data.buildReplyIdeasPrompt
import com.andreaserick.languagecoast.data.buildSentenceMeaningPrompt
import com.andreaserick.languagecoast.data.customScenario
import com.andreaserick.languagecoast.data.islandEmoji
import com.andreaserick.languagecoast.data.parseConversationReply
import com.andreaserick.languagecoast.data.parseReplyIdeas
import com.andreaserick.languagecoast.data.parseSentenceMeaning
import com.andreaserick.languagecoast.data.topicScenario
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** One of the learner's topics, offered as a scene. */
data class TopicChoice(val name: String, val emoji: String)

/**
 * A role-play.
 *
 * @property scenario The scene being played, or null while the learner picks one.
 * @property isThinking The partner's next line is being written.
 * @property error Why the last line couldn't be had; [ConversationViewModel.retry] asks again.
 * @property ideas Things the learner could say next, once asked for.
 * @property savedTurns Turns saved as cards, by index.
 */
data class ConversationUiState(
    val setup: StudioSetup? = null,
    val topics: List<TopicChoice> = emptyList(),
    val scenario: Scenario? = null,
    val turns: List<ConversationTurn> = emptyList(),
    val isThinking: Boolean = false,
    val error: String? = null,
    val ideas: List<ReplyIdea>? = null,
    val ideasLoading: Boolean = false,
    val savingTurn: Int? = null,
    val savedTurns: Set<Int> = emptySet(),
    val isMissing: Boolean = false
)

class ConversationViewModel(
    savedStateHandle: SavedStateHandle,
    private val flashcards: FlashcardRepository,
    private val settings: SettingsRepository,
    translator: Translator
) : ViewModel() {

    private val coastId: Int = checkNotNull(savedStateHandle["coastId"])
    private val levelName: String = savedStateHandle["level"] ?: ""
    private val askAi = AskAi(translator, settings)
    private var askJob: Job? = null

    var uiState by mutableStateOf(ConversationUiState())
        private set

    init {
        viewModelScope.launch {
            val setup = loadStudioSetup(flashcards, settings, coastId, levelName)
            if (setup == null) {
                uiState = uiState.copy(isMissing = true)
                return@launch
            }
            val topics = flashcards.observeIslands(coastId).first()
                // The studios' own islands are what came out of them, not topics to talk about.
                .filter { island -> StudioIsland.entries.none { it.islandName == island.name } }
                .map { TopicChoice(it.name, islandEmoji(it)) }
            uiState = uiState.copy(setup = setup, topics = topics)
        }
    }

    fun start(scenario: Scenario) {
        uiState = uiState.copy(scenario = scenario, turns = emptyList(), error = null, ideas = null, savedTurns = emptySet())
        askPartner()
    }

    fun startCustom(description: String) {
        if (description.isNotBlank()) start(customScenario(description))
    }

    fun startTopic(topic: TopicChoice) = start(topicScenario(topic.name, topic.emoji))

    /** Back to choosing a scene; the conversation is dropped. */
    fun leaveScene() {
        askJob?.cancel()
        uiState = uiState.copy(scenario = null, turns = emptyList(), isThinking = false, error = null, ideas = null, savedTurns = emptySet())
    }

    /** Sends the learner's [message]; false if it can't be sent now (empty, or the partner is still answering). */
    fun send(message: String): Boolean {
        val text = message.trim().take(CONVERSATION_MESSAGE_LIMIT)
        if (text.isEmpty() || uiState.isThinking || uiState.scenario == null) return false
        uiState = uiState.copy(turns = uiState.turns + ConversationTurn(Speaker.Learner, text), ideas = null, error = null)
        askPartner()
        return true
    }

    fun retry() {
        if (!uiState.isThinking) askPartner()
    }

    private fun askPartner() {
        val setup = uiState.setup ?: return
        val scenario = uiState.scenario ?: return
        val turns = uiState.turns
        val learnerMessage = turns.lastOrNull()?.takeIf { it.speaker == Speaker.Learner }?.text
        uiState = uiState.copy(isThinking = true, error = null)
        askJob = viewModelScope.launch {
            val prompt = buildConversationPrompt(scenario, setup.level, setup.nativeLanguage, setup.targetLanguage, setup.region, setup.wording, turns)
            val reply = askAi.ask(prompt) { parseConversationReply(it, learnerMessage) }
            val answer = reply.value
            if (answer == null) {
                uiState = uiState.copy(isThinking = false, error = reply.error)
                return@launch
            }
            val checked = if (learnerMessage != null) {
                turns.dropLast(1) + turns.last().copy(corrected = answer.corrected, note = answer.note)
            } else turns
            uiState = uiState.copy(
                turns = checked + ConversationTurn(Speaker.Partner, answer.reply, meaning = answer.meaning),
                isThinking = false
            )
        }
    }

    fun askForIdeas() {
        val setup = uiState.setup ?: return
        val scenario = uiState.scenario ?: return
        if (uiState.ideasLoading || uiState.turns.isEmpty()) return
        uiState = uiState.copy(ideasLoading = true, error = null)
        viewModelScope.launch {
            val prompt = buildReplyIdeasPrompt(scenario, setup.level, setup.nativeLanguage, setup.targetLanguage, setup.region, uiState.turns)
            val reply = askAi.ask(prompt, ::parseReplyIdeas)
            uiState = uiState.copy(ideas = reply.value, ideasLoading = false, error = reply.error)
        }
    }

    fun dismissIdeas() {
        uiState = uiState.copy(ideas = null)
    }

    /**
     * Saves turn [index] as a card: the partner's line with its meaning, or the learner's line as corrected
     * (or as written, if it was right), translated first since a learner's line comes without a meaning.
     */
    fun saveTurn(index: Int, onSaved: (AddedCard) -> Unit) {
        val setup = uiState.setup ?: return
        val turn = uiState.turns.getOrNull(index) ?: return
        if (uiState.savingTurn != null || index in uiState.savedTurns) return
        uiState = uiState.copy(savingTurn = index, error = null)
        viewModelScope.launch {
            val target = turn.spoken
            val meaning = turn.meaning ?: askAi.ask(buildSentenceMeaningPrompt(target, setup.nativeLanguage, setup.targetLanguage), ::parseSentenceMeaning).let { reply ->
                reply.value ?: run {
                    uiState = uiState.copy(savingTurn = null, error = reply.error)
                    return@launch
                }
            }
            val added = saveStudioCard(flashcards, coastId, StudioIsland.Conversation, meaning, target, note = turn.note)
            uiState = uiState.copy(savingTurn = null, savedTurns = uiState.savedTurns + index)
            onSaved(added)
        }
    }

    fun undoSave(index: Int, added: AddedCard) {
        viewModelScope.launch {
            flashcards.undoAdd(added)
            uiState = uiState.copy(savedTurns = uiState.savedTurns - index)
        }
    }
}
