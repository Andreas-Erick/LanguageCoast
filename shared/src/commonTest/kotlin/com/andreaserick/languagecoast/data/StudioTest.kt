package com.andreaserick.languagecoast.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StudioTest {

    // --- Shared ---

    @Test
    fun theLevelFollowsTheLearnedCards() {
        assertEquals(Level.A1, studioLevelFor(0))
        assertEquals(Level.A1, studioLevelFor(STUDIO_A2_FROM_LEARNED - 1))
        assertEquals(Level.A2, studioLevelFor(STUDIO_A2_FROM_LEARNED))
        assertEquals(Level.B1, studioLevelFor(STUDIO_B1_FROM_LEARNED))
        assertEquals(Level.B2, studioLevelFor(STUDIO_B2_FROM_LEARNED))
        assertEquals(Level.C1, studioLevelFor(STUDIO_C1_FROM_LEARNED))
        assertEquals(Level.C2, studioLevelFor(STUDIO_C2_FROM_LEARNED))
        assertEquals(Level.C2, studioLevelFor(100_000))
    }

    @Test
    fun theStudioAndTheRouteGoUpToC2() {
        assertEquals(listOf("A1", "A2", "B1", "B2", "C1", "C2"), Level.entries.map { it.label })
        assertEquals(Level.entries.toList(), ROUTE_LEVELS)
        // Every level has scenes of its own to start from.
        Level.entries.forEach { level -> assertTrue(SCENARIOS.any { it.level == level }, "$level") }
    }

    @Test
    fun aLabelledAnswerIgnoresMarkdownCaseAndPlaceholders() {
        val answer = LabelledAnswer.parse(
            """
            ```
            **Corrected**: NONE
            - note: [NONE]
            REPLY: Hola, ¿qué tal?
            Muy bien.
            Meaning: Hi, how are you?
            ```
            """.trimIndent(),
            listOf("CORRECTED", "NOTE", "REPLY", "MEANING")
        )
        assertNull(answer["CORRECTED"])
        assertNull(answer["NOTE"])
        assertEquals("Hola, ¿qué tal?\nMuy bien.", answer["REPLY"])
        assertEquals("Hi, how are you?", answer["MEANING"])
    }

    @Test
    fun aRepeatedLabelKeepsEveryValue() {
        val answer = LabelledAnswer.parse("IDEA: a\nIDEA: b\nidea: c", listOf("IDEA"))
        assertEquals(listOf("a", "b", "c"), answer.all("IDEA"))
    }

    @Test
    fun theSentenceAroundAWordStopsAtSentenceEnds() {
        val text = "Ich gehe nach Hause. Dort wartet mein Hund! Er heißt Max."
        assertEquals("Dort wartet mein Hund!", sentenceAround(text, text.indexOf("mein")))
        assertEquals("Ich gehe nach Hause.", sentenceAround(text, 0))
        assertEquals("Er heißt Max.", sentenceAround(text, text.length - 1))
        assertEquals("", sentenceAround("", 0))
    }

    @Test
    fun aWordKeepsItsApostrophesAndHyphensButNotItsPunctuation() {
        val text = "Je bois de l'eau, puis Rhein-Main."
        assertEquals("l'eau", text.substring(wordRangeAt(text, text.indexOf("eau"))!!))
        assertEquals("Rhein-Main", text.substring(wordRangeAt(text, text.indexOf("Main"))!!))
        assertNull(wordRangeAt(text, text.indexOf(",")))
        assertNull(wordRangeAt(text, text.indexOf(" ")))
        assertNull(wordRangeAt(text, 99))
    }

    // --- Conversation ---

    private val cafe = SCENARIOS.first { it.id == "cafe" }

    @Test
    fun theFirstLineOpensTheSceneWithoutACheck() {
        val prompt = buildConversationPrompt(cafe, Level.A1, "English", "Spanish", "Mexico", Wording.Unspecified, emptyList())
        assertTrue("the Spanish of Mexico" in prompt)
        assertTrue(cafe.situation in prompt)
        assertTrue("Open the scene" in prompt)
        assertFalse("CORRECTED:" in prompt)
        assertTrue(prompt.lines().last().startsWith("MEANING:"))
    }

    @Test
    fun aLearnersMessageIsCheckedAndTheConversationRemembered() {
        val turns = listOf(
            ConversationTurn(Speaker.Partner, "¡Hola! ¿Qué desea?", "Hi! What would you like?"),
            ConversationTurn(Speaker.Learner, "Yo quiero un cafe", corrected = "Quiero un café, por favor."),
            ConversationTurn(Speaker.Partner, "¿Algo más?", "Anything else?"),
            ConversationTurn(Speaker.Learner, "un tostada")
        )
        val prompt = buildConversationPrompt(cafe, Level.A1, "English", "Spanish", null, Wording.Feminine, turns)
        assertTrue("The learner just said: \"un tostada\"" in prompt)
        // Earlier lines are remembered as corrected, so a mistake isn't picked up again.
        assertTrue("Learner: Quiero un café, por favor." in prompt)
        assertFalse("Learner: un tostada" in prompt)
        assertTrue("CORRECTED:" in prompt)
        assertTrue("woman" in prompt)
    }

    @Test
    fun onlyTheLastLinesAreSent() {
        val turns = (1..40).map { ConversationTurn(if (it % 2 == 0) Speaker.Learner else Speaker.Partner, "line $it") }
        val prompt = buildConversationPrompt(cafe, Level.A2, "English", "Spanish", null, Wording.Unspecified, turns + ConversationTurn(Speaker.Learner, "last"))
        assertFalse(": line 1\n" in prompt)
        assertTrue(": line 40" in prompt)
    }

    @Test
    fun aReplyIsReadWithItsCorrection() {
        val reply = parseConversationReply(
            "CORRECTED: Una tostada, por favor.\nNOTE: Tostada is feminine.\nREPLY: ¡Claro! ¿Con mantequilla?\nMEANING: Sure! With butter?",
            learnerMessage = "un tostada"
        )
        assertNotNull(reply)
        assertEquals("Una tostada, por favor.", reply.corrected)
        assertEquals("Tostada is feminine.", reply.note)
        assertEquals("¡Claro! ¿Con mantequilla?", reply.reply)
        assertEquals("Sure! With butter?", reply.meaning)
    }

    @Test
    fun aCorrectionThatChangesNothingIsNone() {
        val reply = parseConversationReply("CORRECTED: Quiero un café\nNOTE: Add a full stop.\nREPLY: Bien.\nMEANING: Fine.", "quiero un café.")
        assertNotNull(reply)
        assertNull(reply.corrected)
        assertNull(reply.note)
    }

    @Test
    fun aReplyWithoutALineIsUnreadable() {
        assertNull(parseConversationReply("CORRECTED: NONE\nNOTE: NONE", "hola"))
    }

    @Test
    fun replyIdeasAreReadInPairs() {
        val ideas = parseReplyIdeas("IDEA: Sí, gracias. || Yes, thanks.\nIDEA: broken\nIDEA: [No, nada más.] || [No, nothing else.]")
        assertEquals(listOf(ReplyIdea("Sí, gracias.", "Yes, thanks."), ReplyIdea("No, nada más.", "No, nothing else.")), ideas)
        assertNull(parseReplyIdeas("Sorry, I can't."))
    }

    // --- Writing ---

    @Test
    fun everyLevelHasPrompts() {
        Level.entries.forEach { assertTrue(JOURNAL_PROMPTS.getValue(it).size >= 5, "$it") }
    }

    @Test
    fun theReviewPromptHoldsTheEntryAndPrompt() {
        val prompt = buildJournalReviewPrompt("Gestern ich bin ins Kino gegangen.", "What did you do?", Level.A2, "English", "German", null, Wording.Unspecified)
        assertTrue("Gestern ich bin ins Kino gegangen." in prompt)
        assertTrue("in answer to \"What did you do?\"" in prompt)
        assertTrue(prompt.lines().last().startsWith("PRAISE:"))
    }

    @Test
    fun aReviewIsReadWithItsMistakes() {
        val review = parseJournalReview(
            """
            CORRECTED: Gestern bin ich ins Kino gegangen.
            MEANING: Yesterday I went to the cinema.
            MISTAKE: ich bin || bin ich || I went || After "gestern" the verb comes second.
            MISTAKE: Kino || Kino || cinema || Nothing.
            MISTAKE: half a line
            PRAISE: Good use of the perfect tense.
            """.trimIndent()
        )
        assertNotNull(review)
        assertEquals("Gestern bin ich ins Kino gegangen.", review.corrected)
        // The unchanged "mistake" and the broken line are dropped.
        assertEquals(listOf(JournalMistake("ich bin", "bin ich", "I went", "After \"gestern\" the verb comes second.")), review.mistakes)
        assertEquals("Good use of the perfect tense.", review.praise)
    }

    @Test
    fun aReviewWithoutMistakesHasNone() {
        val review = parseJournalReview("CORRECTED: Alles gut.\nMEANING: All good.\nMISTAKE: NONE\nPRAISE: Perfect.")
        assertNotNull(review)
        assertTrue(review.mistakes.isEmpty())
        assertNull(parseJournalReview("MEANING: no correction here"))
    }

    // --- Reading ---

    @Test
    fun aStoryPromptUsesTheLearnersSentences() {
        val known = (1..60).map { "Satz $it." }
        val prompt = buildStoryPrompt(Level.A1, StoryLength.Short, "  a lost dog ", known + "Satz 1.", "English", "German", null)
        assertTrue("It is about: a lost dog." in prompt)
        assertTrue("  Satz 1." in prompt)
        assertFalse("Satz ${STORY_KNOWN_SENTENCES + 1}." in prompt)
        assertTrue("80 to 120 words" in prompt)
    }

    @Test
    fun aStoryIsReadWithItsTitle() {
        val story = parseStory("TITLE: \"Der Hund\"\nTEXT: Max ist ein Hund.\n\n  Er ist klein.")
        assertEquals(ReadingText("Der Hund", "Max ist ein Hund.\n\nEr ist klein."), story)
        assertNull(parseStory("TITLE: Nur ein Titel"))
    }

    @Test
    fun aSentenceMeaningIsReadWithOrWithoutItsLabel() {
        assertEquals("The dog is small.", parseSentenceMeaning("MEANING: \"The dog is small.\""))
        assertEquals("The dog is small.", parseSentenceMeaning("The dog is small."))
        assertNull(parseSentenceMeaning(""))
    }
}
