package fr.jarod.camijote.domain.voice

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class StringSimilarityTest {
    @Test
    fun `identical strings score one`() {
        assertEquals(1.0, jaroWinkler("curry", "curry"))
    }

    @Test
    fun `empty or disjoint strings score zero`() {
        assertEquals(0.0, jaroWinkler("", "curry"))
        assertEquals(0.0, jaroWinkler("abc", "xyz"))
    }

    @Test
    fun `known reference value`() {
        assertEquals(0.961, jaroWinkler("martha", "marhta"), 0.001)
    }

    @Test
    fun `close dishes are above the matching threshold and different ones below`() {
        assertTrue(jaroWinkler("poulet cari", "poulet curry") >= 0.8)
        assertTrue(jaroWinkler("pizza", "poulet curry") < 0.8)
    }
}
