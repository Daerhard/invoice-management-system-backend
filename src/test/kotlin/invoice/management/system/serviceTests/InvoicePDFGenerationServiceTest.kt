package invoice.management.system.serviceTests

import invoice.management.system.factories.EntityFactory.Companion.createCard
import invoice.management.system.factories.EntityFactory.Companion.createOrderItem
import invoice.management.system.services.invoiceGeneration.pdfGeneration.InvoicePDFGenerationService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class InvoicePDFGenerationServiceTest {

    private val invoicePDFGenerationService = InvoicePDFGenerationService()

    @Test
    fun whenItemIsVersionTwo_thenArticleLineShowsRarityOfThatVersion() {
        val versionTwo = createCard(
            konamiSet = "Rarity Collection 5",
            konamiNumber = "080",
            version = "V.2",
            productName = "Dominus Impulse",
            rarity = "Collectors Rare",
            productId = 881240,
        )
        val orderItem = createOrderItem(card = versionTwo, condition = "NM", isFirstEdition = true, language = "English")

        val description = invoicePDFGenerationService.createArticleDescription(orderItem)

        assertEquals("Dominus Impulse - (Rarity Collection 5) - 080 - Collectors Rare - NM - 1. Edition", description)
    }
}
