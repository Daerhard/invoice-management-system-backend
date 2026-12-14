package invoice.management.system.csvImportTests

import invoice.management.system.services.csvImport.CSVEntityConverter
import invoice.management.system.services.csvImport.CSVTranslationService
import invoice.management.system.utils.RepositoryTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.core.io.ClassPathResource

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(CSVEntityConverter::class, CSVTranslationService::class)
class CSVEntityConverterTest : RepositoryTest() {

    companion object {
        private const val SOLD_CSV = "csv/Sold_Orders-byPaymentDate-card-versions.csv"
    }

    @Autowired
    lateinit var csvEntityConverter: CSVEntityConverter

    @Autowired
    lateinit var csvTranslationService: CSVTranslationService

    private fun importOrders(path: String) {
        csvEntityConverter.convertCSVOrders(csvTranslationService.translateOrders(ClassPathResource(path)))
        entityManager.flushAndClear()
    }

    @Test
    fun whenTwoVersionsOfOneSetNumber_thenTwoCardsWithOwnRarityVersionAndProductId() {
        importOrders(SOLD_CSV)

        val cards = cardRepository.findByKonamiSetAndKonamiNumber("Rarity Collection 5", "080")
            .sortedBy { it.productId }

        assertEquals(listOf(881233L, 881240L), cards.map { it.productId })
        assertEquals(listOf("V.1", "V.7"), cards.map { it.version })
        assertEquals(listOf("Secret Rare", "Collectors Rare"), cards.map { it.rarity })

        val order = cardmarketOrderRepository.findByExternalOrderId(9000001)
        assertNotNull(order)
        assertEquals(
            setOf(881233L to "Secret Rare", 881240L to "Collectors Rare"),
            order!!.orderItems.map { it.card.productId to it.card.rarity }.toSet()
        )
    }

    @Test
    fun whenOneProductInTwoLanguages_thenOneCardAndTwoItemsWithOwnLanguage() {
        importOrders(SOLD_CSV)

        val cards = cardRepository.findByKonamiSetAndKonamiNumber("Rarity Collection 5", "089")
        assertEquals(listOf(881283L), cards.map { it.productId })
        assertEquals("V.2", cards.single().version)

        val order = cardmarketOrderRepository.findByExternalOrderId(9000002)
        assertNotNull(order)
        assertEquals(2, order!!.orderItems.size)
        assertEquals(setOf("German", "English"), order.orderItems.map { it.language }.toSet())
        assertEquals(setOf(881283L), order.orderItems.map { it.card.productId }.toSet())
    }

    @Test
    fun whenSameFileImportedTwice_thenNoNewCards() {
        importOrders(SOLD_CSV)
        val cardCount = cardRepository.count()

        importOrders(SOLD_CSV)

        assertEquals(cardCount, cardRepository.count())
    }
}
