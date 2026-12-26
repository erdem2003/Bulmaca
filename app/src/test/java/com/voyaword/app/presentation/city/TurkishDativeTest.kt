package com.voyaword.app.presentation.city

import org.junit.Assert.assertEquals
import org.junit.Test

class TurkishDativeTest {
    @Test
    fun `city names get the right ending`() {
        val expected = listOf(
            "Roma’ya", "İstanbul’a", "Kahire’ye", "Nairobi’ye", "Dubai’ye", "Agra’ya", "Tokyo’ya", "Sidney’e", "New York’a", "Paris’e", "Seul’e",
        )
        assertEquals(expected, expected.map { turkishDative(it.substringBefore('’')) })
    }
}
