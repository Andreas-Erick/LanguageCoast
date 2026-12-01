package com.andreaserick.languagecoast.data

/*
 * Reading Studio: a text to read in the language being learned, either one the AI provider writes from words
 * the learner already knows, or one the learner pastes in. Any word can be tapped for an explanation in its
 * sentence, and a sentence can be translated or saved as a card. Nothing is read aloud: a phone's voice gets
 * too many words of too many languages wrong to teach pronunciation by.
 */

/** How long a story is, in words, by what the learner picks. */
enum class StoryLength(val label: String, val words: IntRange) {
    Short("Short", 80..120),
    Medium("Medium", 180..250),
    Long("Long", 350..450)
}

/** The longest text a learner can paste in to read. */
const val READING_TEXT_LIMIT = 8_000

/** How many of the learner's own sentences a story is written around, at most. */
const val STORY_KNOWN_SENTENCES = 40

/** A text to read. */
data class ReadingText(val title: String, val body: String)

/**
 * The prompt for a story at [level] about [theme] (null: the model picks something everyday), written with
 * the words of [knownSentences] (the learner's cards, in the target language) wherever it can.
 */
fun buildStoryPrompt(
    level: Level,
    length: StoryLength,
    theme: String?,
    knownSentences: List<String>,
    nativeLanguage: String,
    targetLanguage: String,
    region: String?
): String = buildString {
    val language = studioLanguage(targetLanguage, region)
    appendLine("Write a short story in $language for a learner at level ${level.label} (${level.title}) whose native language is $nativeLanguage.")
    appendLine()
    appendLine("- Length: ${length.words.first} to ${length.words.last} words, in a few short paragraphs.")
    appendLine("- Write ${level.writing}.")
    appendLine("- ${theme?.trim()?.takeIf { it.isNotEmpty() }?.let { "It is about: $it." } ?: "Pick an everyday situation with a small turn of events, so it is worth reading to the end."}")
    appendLine("- Give it a title. Use some dialogue if it fits.")
    val known = knownSentences.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(STORY_KNOWN_SENTENCES)
    if (known.isNotEmpty()) {
        appendLine("- The learner knows these sentences from their flashcards. Reuse as many of their words as fit naturally, so the story is mostly words they know:")
        known.forEach { appendLine("  $it") }
    }
    appendLine()
    appendLine("Format your EXACT response like this (no other text, no markdown):")
    appendLine("TITLE: [the title in $targetLanguage]")
    append("TEXT: [the story in $targetLanguage]")
}

/** Reads a reply to [buildStoryPrompt]; null without a text. */
fun parseStory(text: String): ReadingText? {
    val answer = LabelledAnswer.parse(text, listOf("TITLE", "TEXT"))
    val body = answer["TEXT"]?.lines()?.joinToString("\n") { it.trim() }?.trim() ?: return null
    return ReadingText(title = answer["TITLE"]?.lineSequence()?.first()?.trim('"', ' ') ?: "A story", body = body)
}

/** The prompt that translates [sentence] from [targetLanguage] into [nativeLanguage] for a learner. */
fun buildSentenceMeaningPrompt(sentence: String, nativeLanguage: String, targetLanguage: String): String = """
    Translate this $targetLanguage sentence into natural $nativeLanguage for a language learner. Keep the meaning exact.
    "${sentence.trim()}"
    Format your EXACT response like this (no other text):
    MEANING: [the $nativeLanguage translation]
""".trimIndent()

/** Reads a reply to [buildSentenceMeaningPrompt]; null without a translation. */
fun parseSentenceMeaning(text: String): String? =
    LabelledAnswer.parse(text, listOf("MEANING"))["MEANING"]?.trim('"', ' ')
        // A model that skipped the label still answered.
        ?: text.trim().trim('"').takeIf { it.isNotEmpty() && '\n' !in it && !it.contains(':') }
