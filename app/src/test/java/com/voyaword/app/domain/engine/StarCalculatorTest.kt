package com.voyaword.app.domain.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class StarCalculatorTest {
    @Test
    fun `stars follow the number of hints`() {
        val expected = mapOf(0 to 3, 1 to 2, 2 to 2, 3 to 1, 10 to 1)
        assertEquals(expected, expected.mapValues { StarCalculator.starsFor(it.key) })
    }
}
