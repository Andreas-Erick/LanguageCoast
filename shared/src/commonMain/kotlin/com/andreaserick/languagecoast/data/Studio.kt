package com.andreaserick.languagecoast.data

/*
 * The Studio: where a language is used rather than drilled. Conversation (role-play with the AI provider),
 * Writing (a journal the AI corrects) and Reading (a text to read with any word explained). Each can save
 * what the learner meets as a card, onto an island of its own. This file holds what the three share: the
 * level a coast is pitched at, and reading a model's labelled answer.
 */

/** The island a studio saves its cards onto, with its emoji. */
enum class StudioIsland(val islandName: String, val emoji: String) {
    Conversation("Conversations", "💬"),
    Writing("Journal", "✍️"),
    Reading("Reading", "📖")
}

/** Below this many learned cards a coast is pitched at A1; see [studioLevelFor]. */
const val STUDIO_A2_FROM_LEARNED = 150

/** From this many learned cards a coast is pitched at B1; see [studioLevelFor]. */
const val STUDIO_B1_FROM_LEARNED = 450

/** From this many learned cards a coast is pitched at B2; see [studioLevelFor]. */
const val STUDIO_B2_FROM_LEARNED = 1_000

/** From this many learned cards a coast is pitched at C1; see [studioLevelFor]. */
const val STUDIO_C1_FROM_LEARNED = 2_000

/** From this many learned cards a coast is pitched at C2; see [studioLevelFor]. */
const val STUDIO_C2_FROM_LEARNED = 3_500

/**
 * The level a studio starts at on a coast with [learnedCards] studied cards. A guess the learner can change:
 * the cards a learner has studied are the best measure the app has of what they can read and say.
 */
fun studioLevelFor(learnedCards: Int): Level = when {
    learnedCards >= STUDIO_C2_FROM_LEARNED -> Level.C2
    learnedCards >= STUDIO_C1_FROM_LEARNED -> Level.C1
    learnedCards >= STUDIO_B2_FROM_LEARNED -> Level.B2
    learnedCards >= STUDIO_B1_FROM_LEARNED -> Level.B1
    learnedCards >= STUDIO_A2_FROM_LEARNED -> Level.A2
    else -> Level.A1
}

/** "the German of Austria", or "German" without a region; for a prompt. */
internal fun studioLanguage(targetLanguage: String, region: String?): String =
    region?.trim()?.takeIf { it.isNotEmpty() }?.let { "the $targetLanguage of $it" } ?: targetLanguage

/**
 * A model's answer of `LABEL: value` lines, read leniently: markdown, bullets and the case of a label are
 * ignored, and a value runs on over lines until the next label. A label that appears more than once (a list,
 * such as MISTAKE) keeps every value in order. Values of "NONE" and placeholders in brackets are dropped.
 */
class LabelledAnswer private constructor(private val values: Map<String, List<String>>) {

    /** The first value given for [label], or null. */
    operator fun get(label: String): String? = values[label]?.firstOrNull()

    /** Every value given for [label], in order. */
    fun all(label: String): List<String> = values[label].orEmpty()

    companion object {
        fun parse(text: String, labels: List<String>): LabelledAnswer {
            val cleaned = text.replace(Regex("```[a-zA-Z]*"), "").replace("**", "")
            val labelPattern = Regex(
                "^\\s*[-*•#>]*\\s*(${labels.joinToString("|") { Regex.escape(it) }})\\s*:\\s?(.*)$",
                RegexOption.IGNORE_CASE
            )
            val values = LinkedHashMap<String, MutableList<String>>()
            var current: String? = null
            val buffer = StringBuilder()
            fun flush() {
                val label = current ?: return
                val value = clean(buffer.toString())
                if (value != null) values.getOrPut(label) { ArrayList() }.add(value)
                buffer.clear()
            }
            for (line in cleaned.lines()) {
                val match = labelPattern.find(line)
                if (match != null) {
                    flush()
                    current = labels.first { it.equals(match.groupValues[1], ignoreCase = true) }
                    buffer.append(match.groupValues[2])
                } else if (current != null) {
                    buffer.append('\n').append(line)
                }
            }
            flush()
            return LabelledAnswer(values)
        }

        private fun clean(raw: String): String? {
            var value = raw.trim()
            if (value.length >= 2 && value.startsWith("[") && value.endsWith("]") && '[' !in value.substring(1, value.length - 1)) {
                value = value.substring(1, value.length - 1).trim()
            }
            value = value.replace(Regex("\\n{3,}"), "\n\n")
            return value.takeIf { it.isNotEmpty() && !it.equals("NONE", ignoreCase = true) && !it.equals("NONE.", ignoreCase = true) }
        }
    }
}

/** The sentence of [text] around character [offset]: from after the last sentence end before it to the next one. */
fun sentenceAround(text: String, offset: Int): String {
    if (text.isEmpty()) return ""
    val at = offset.coerceIn(0, text.length - 1)
    fun isEnd(c: Char) = c == '.' || c == '!' || c == '?' || c == '。' || c == '！' || c == '？' || c == '\n'
    var start = at
    while (start > 0 && !isEnd(text[start - 1])) start--
    var end = at
    while (end < text.length && !isEnd(text[end])) end++
    if (end < text.length && text[end] != '\n') end++
    // Closing quotes and brackets belong to the sentence they close.
    while (end < text.length && text[end] in "\"'»”’)」』") end++
    return text.substring(start, end).trim()
}

/**
 * The word of [text] at character [offset], as start and end offsets, or null when [offset] is not on a
 * word. Letters, digits, apostrophes and hyphens inside a word count as part of it. In scripts written without
 * spaces (Japanese, Chinese) a run of them is one "word", which [sentenceAround] then explains in context.
 */
fun wordRangeAt(text: String, offset: Int): IntRange? {
    if (offset !in text.indices) return null
    fun isWordChar(i: Int): Boolean {
        val c = text[i]
        if (c.isLetterOrDigit()) return true
        // An apostrophe or hyphen joins two letters ("l'eau", "Rhein-Main"), but doesn't start or end a word.
        return (c == '\'' || c == '’' || c == '-') && i > 0 && i < text.length - 1 && text[i - 1].isLetterOrDigit() && text[i + 1].isLetterOrDigit()
    }
    if (!isWordChar(offset)) return null
    var start = offset
    while (start > 0 && isWordChar(start - 1)) start--
    var end = offset
    while (end < text.length - 1 && isWordChar(end + 1)) end++
    return start..end
}
