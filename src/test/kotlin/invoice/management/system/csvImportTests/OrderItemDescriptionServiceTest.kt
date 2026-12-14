package invoice.management.system.csvImportTests

import invoice.management.system.services.orderItemDescription.OrderItemDescriptionService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class OrderItemDescriptionServiceTest {

    private val orderItemDescriptionService = OrderItemDescriptionService()

    @Test
    fun whenDescriptionHasVersion_thenParseAllParts() {
        val testDescription = "1x Pressured Planet Wraitsoth (V.1 - Super Rare) (25th Anniversary Rarity Collection II) - 073 - Super Rare - NM - German - FirstEd - 0,50 EUR"

        val detail = orderItemDescriptionService.getDescriptionDetails(testDescription)

        assertEquals(1, detail.articleCount)
        assertEquals("Pressured Planet Wraitsoth", detail.productName)
        assertEquals("25th Anniversary Rarity Collection II", detail.konamiSet)
        assertEquals("073", detail.productNumber)
        assertEquals("V.1", detail.version)
        assertEquals("Super Rare", detail.rarity)
        assertEquals("NM", detail.condition)
        assertEquals("German", detail.language)
        assertTrue(detail.isFirstEdition)
        assertEquals(0.50, detail.price)
    }

    @Test
    fun whenDescriptionHasVersionTwo_thenVersionIsV2() {
        val testDescription = "1x Maxx \"C\" (V.2 - Starlight Rare) (Rarity Collection 5) - 089 - Starlight Rare - NM - German - FirstEd - 4,00 EUR"

        val detail = orderItemDescriptionService.getDescriptionDetails(testDescription)

        assertEquals("V.2", detail.version)
        assertEquals("Maxx \"C\"", detail.productName)
        assertEquals("Rarity Collection 5", detail.konamiSet)
        assertEquals("Starlight Rare", detail.rarity)
    }

    @Test
    fun whenDescriptionHasNoVersion_thenVersionIsNull() {
        val testDescription = "2x Goblin Bikers Gone Wild (Rage of the Abyss) - 012 - Super Rare - NM - English - FirstEd - 0,25 EUR"

        val detail = orderItemDescriptionService.getDescriptionDetails(testDescription)

        assertNull(detail.version)
        assertEquals("Rage of the Abyss", detail.konamiSet)
        assertEquals("English", detail.language)
        assertEquals(2, detail.articleCount)
    }

    @Test
    fun whenDescriptionHasNoFirstEdition_thenIsFirstEditionIsFalse() {
        val testDescription = "1x Dominus Impulse (V.7 - Collectors Rare) (Rarity Collection 5) - 080 - Collectors Rare - NM - German - 19,00 EUR"

        val detail = orderItemDescriptionService.getDescriptionDetails(testDescription)

        assertEquals("V.7", detail.version)
        assertEquals("Collectors Rare", detail.rarity)
        assertFalse(detail.isFirstEdition)
        assertEquals(19.0, detail.price)
    }
}
