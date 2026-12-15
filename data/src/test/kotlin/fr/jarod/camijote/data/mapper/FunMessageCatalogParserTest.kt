package fr.jarod.camijote.data.mapper

import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.FunTone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class FunMessageCatalogParserTest {
    private val bundled = parseFunMessageCatalog(File("src/main/assets/fun_messages.json").readText())

    @Test
    fun `categories and any are parsed per tone`() {
        val catalog = parseFunMessageCatalog("""{"DROLE":{"PASTA":["a"],"ANY":["b","c"],"UNKNOWN":["d"]}}""")
        val drole = catalog.byTone.getValue(FunTone.DROLE)
        assertEquals(listOf("b", "c"), drole.any)
        assertEquals(mapOf(DishCategory.PASTA to listOf("a")), drole.byCategory)
    }

    @Test
    fun `bundled catalog has every tone with at least 15 generic phrases`() {
        FunTone.entries.forEach { tone ->
            val messages = bundled.byTone.getValue(tone)
            assertTrue("$tone has ${messages.any.size} generic phrases", messages.any.size >= 15)
        }
    }

    @Test
    fun `bundled catalog has several phrases for the main categories of every tone`() {
        val main =
            listOf(DishCategory.PASTA, DishCategory.MEAT, DishCategory.FISH, DishCategory.VEGGIE, DishCategory.PIZZA)
        FunTone.entries.forEach { tone ->
            main.forEach { category ->
                assertTrue(
                    "$tone/$category",
                    bundled.byTone
                        .getValue(tone)
                        .byCategory[category]
                        .orEmpty()
                        .size >= 2,
                )
            }
        }
    }

    @Test
    fun `bundled phrases only use known placeholders`() {
        val known = setOf("{plat}", "{dessert}", "{repas}")
        val phrases = bundled.byTone.values.flatMap { it.any + it.byCategory.values.flatten() }
        phrases.forEach { phrase ->
            Regex("\\{[^}]*}").findAll(phrase).forEach { assertTrue("$phrase uses ${it.value}", it.value in known) }
        }
    }

    @Test
    fun `bundled phrases are unique inside a tone`() {
        bundled.byTone.forEach { (tone, messages) ->
            val all = messages.any + messages.byCategory.values.flatten()
            assertEquals("duplicates in $tone", all.size, all.toSet().size)
        }
    }
}
