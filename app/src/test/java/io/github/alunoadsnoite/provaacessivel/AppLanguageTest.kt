package io.github.alunoadsnoite.provaacessivel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppLanguageTest {

    @Test
    fun fromTagResolvesKnownLanguages() {
        assertEquals(AppLanguage.PORTUGUESE, AppLanguage.fromTag("pt-BR"))
        assertEquals(AppLanguage.ENGLISH, AppLanguage.fromTag("en"))
        assertEquals(AppLanguage.SPANISH, AppLanguage.fromTag("es"))
        assertEquals(AppLanguage.FRENCH, AppLanguage.fromTag("fr"))
    }

    @Test
    fun fromTagFallsBackToSystem() {
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(null))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag("de"))
        assertEquals(AppLanguage.SYSTEM, AppLanguage.fromTag(""))
    }

    @Test
    fun systemHasNoFixedLocale() {
        assertNull(AppLanguage.SYSTEM.tag)
        assertNull(AppLanguage.SYSTEM.locale)
        assertEquals("pt", AppLanguage.PORTUGUESE.locale?.language)
        assertEquals("BR", AppLanguage.PORTUGUESE.locale?.country)
    }
}
