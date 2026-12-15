package fr.jarod.camijote.domain.text

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TextNormalizerTest {
    @Test
    fun `accents and case are removed`() {
        assertEquals("pates carbonara", "  Pâtes Carbonara ".normalizedForSearch())
    }

    @Test
    fun `cedilla and ligatures keep a searchable base`() {
        assertEquals("facon", "Façon".normalizedForSearch())
        assertEquals("gouter", "Goûter".normalizedForSearch())
    }
}
