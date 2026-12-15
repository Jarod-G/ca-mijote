package fr.jarod.camijote.domain.funmessage

import fr.jarod.camijote.domain.fake.meal
import fr.jarod.camijote.domain.model.DishCategory
import fr.jarod.camijote.domain.model.FunTone
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate
import kotlin.random.Random

class FunMessagePickerTest {
    private val today = LocalDate.of(2026, 12, 16)
    private val picker = FunMessagePicker(Random(42))

    private fun catalog(
        any: List<String>,
        pasta: List<String> = emptyList(),
    ) = FunMessageCatalog(
        mapOf(FunTone.DROLE to ToneMessages(any, mapOf(DishCategory.PASTA to pasta))),
    )

    private fun pick(
        catalog: FunMessageCatalog,
        recent: List<String> = emptyList(),
        main: String? = "Lasagnes",
        dessert: String? = null,
        category: DishCategory? = null,
    ) = picker.pick(
        catalog,
        FunMessageRequest(FunTone.DROLE, meal(today, main = main, dessert = dessert), category, "déjeuner"),
        recent,
    )

    @Test
    fun `placeholders are replaced`() {
        val message = pick(catalog(listOf("{plat} puis {dessert} au {repas}")), dessert = "Flan")
        assertEquals("Lasagnes puis Flan au déjeuner", message?.text)
        assertEquals("{plat} puis {dessert} au {repas}", message?.template)
    }

    @Test
    fun `a phrase needing a dessert is skipped when there is none`() {
        val message = pick(catalog(listOf("Et le {dessert} ?", "Bon appétit")))
        assertEquals("Bon appétit", message?.text)
    }

    @Test
    fun `a phrase needing a dish is skipped for a dessert only meal`() {
        val message = pick(catalog(listOf("Le {plat} t'attend", "À table")), main = null, dessert = "Flan")
        assertEquals("À table", message?.text)
    }

    @Test
    fun `none of the last ten phrases is picked`() {
        val phrases = List(12) { "Phrase $it" }
        val recent = phrases.take(10)
        repeat(30) {
            val text = pick(catalog(phrases), recent)?.text
            assertEquals(true, text == "Phrase 10" || text == "Phrase 11")
        }
    }

    @Test
    fun `only the last ten of a longer history count`() {
        val phrases = List(11) { "Phrase $it" }
        val history = phrases.reversed()
        assertEquals("Phrase 0", pick(catalog(phrases), history)?.text)
    }

    @Test
    fun `returns null when every phrase was used recently`() {
        assertNull(pick(catalog(listOf("A", "B")), recent = listOf("A", "B")))
    }

    @Test
    fun `category phrases are candidates for a matching dish`() {
        val catalog = catalog(any = emptyList(), pasta = listOf("Al dente !"))
        assertEquals("Al dente !", pick(catalog, category = DishCategory.PASTA)?.text)
        assertNull(pick(catalog, category = DishCategory.MEAT))
    }

    @Test
    fun `unknown tone gives nothing`() {
        val empty = FunMessageCatalog(emptyMap())
        assertNull(pick(empty))
    }

    @Test
    fun `different phrases get picked over time`() {
        val phrases = List(15) { "P$it" }
        val picked = List(30) { pick(catalog(phrases))?.template }.toSet()
        assertNotNull(picked.firstOrNull())
        assertEquals(true, picked.size > 1)
    }
}
