package com.voyaword.app.core

import com.voyaword.app.core.locale.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class AppLanguageTest {
    private fun best(vararg tags: String) = AppLanguage.best(tags.map(Locale::forLanguageTag))

    @Test
    fun `the first language the app speaks is used`() {
        assertEquals(AppLanguage.GERMAN, best("de-AT"))
        assertEquals(AppLanguage.PORTUGUESE, best("pt-PT"))
        assertEquals(AppLanguage.FRENCH, best("ja-JP", "fr-CA", "tr"))
    }

    @Test
    fun `an unknown language falls back to english`() {
        assertEquals(AppLanguage.ENGLISH, best("ja-JP"))
        assertEquals(AppLanguage.ENGLISH, best())
    }

    @Test
    fun `the list matches the languages declared to android`() {
        val declared = Regex("android:name=\"([^\"]+)\"").findAll(File("src/main/res/xml/locales_config.xml").readText())
            .map { it.groupValues[1] }.toSet()
        assertEquals(declared, AppLanguage.entries.map { it.tag }.toSet())
    }

    @Test
    fun `every language has its texts`() {
        val folders = mapOf(AppLanguage.ENGLISH to "values", AppLanguage.PORTUGUESE to "values-pt-rBR")
        AppLanguage.entries.forEach {
            assertTrue(it.name, File("src/main/res/${folders[it] ?: "values-${it.tag}"}/strings.xml").exists())
        }
    }
}
