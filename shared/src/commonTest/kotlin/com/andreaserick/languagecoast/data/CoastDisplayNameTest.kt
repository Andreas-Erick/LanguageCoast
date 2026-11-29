package com.andreaserick.languagecoast.data

import kotlin.test.Test
import kotlin.test.assertEquals

class CoastDisplayNameTest {

    @Test
    fun aLanguageIsShownByItsNameAlone() {
        assertEquals("German", Coast(language = "German").displayName)
    }

    @Test
    fun aLanguageWithSeveralWordsKeepsThemAll() {
        assertEquals("Norwegian Bokmål", Coast(language = "Norwegian Bokmål").displayName)
    }
}
