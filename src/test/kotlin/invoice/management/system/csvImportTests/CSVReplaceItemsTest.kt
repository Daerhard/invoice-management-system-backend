package invoice.management.system.csvImportTests

import invoice.management.system.factories.EntityFactory.Companion.createCard
import invoice.management.system.factories.EntityFactory.Companion.createCardmarketOrder
import invoice.management.system.factories.EntityFactory.Companion.createCardmarketPurchase
import invoice.management.system.factories.EntityFactory.Companion.createCustomer
import invoice.management.system.factories.EntityFactory.Companion.createInvoice
import invoice.management.system.factories.EntityFactory.Companion.createOrderItem
import invoice.management.system.factories.EntityFactory.Companion.createPurchaseItem
import invoice.management.system.repositories.CardmarketPurchaseRepository
import invoice.management.system.services.csvImport.CSVEntityConverter
import invoice.management.system.services.csvImport.CSVImportService
import invoice.management.system.services.csvImport.CSVSchemaValidationService
import invoice.management.system.services.csvImport.CSVTranslationService
import invoice.management.system.services.csvImport.CardmarketPurchaseService
import invoice.management.system.utils.RepositoryTest
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.core.io.ClassPathResource
import org.springframework.http.HttpStatus
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Rebuild of existing orders and purchases with replaceItems. Test data is synthetic. */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(
    CSVImportService::class,
    CardmarketPurchaseService::class,
    CSVEntityConverter::class,
    CSVTranslationService::class,
    CSVSchemaValidationService::class,
)
class CSVReplaceItemsTest : RepositoryTest() {

    companion object {
        private const val SOLD_SEMICOLON = "csv/Sold_Orders-byPaymentDate-card-versions.csv"
        private const val SOLD_COMMA = "csv/Sold_Shipments-byPaymentDate-2026-03-01_2026-03-31.csv"
        private const val PURCHASED_SEMICOLON = "csv/Purchased_Shipments-byPaymentDate-2026-04-01_2026-04-30.csv"
        private val PDF_BYTES = byteArrayOf(0x25, 0x50, 0x44, 0x46)
    }

    @Autowired
    lateinit var csvImportService: CSVImportService

    @Autowired
    lateinit var cardmarketPurchaseService: CardmarketPurchaseService

    @Autowired
    lateinit var cardmarketPurchaseRepository: CardmarketPurchaseRepository

    private val createdAt = Instant.now().truncatedTo(ChronoUnit.SECONDS)
    private val sentAt = createdAt.plus(1, ChronoUnit.DAYS)

    // State before the rebuild: the V.7 item was stored with the V.1 card.
    private fun seedOrderWithWrongVersion(): Long {
        val customer = entityManager.persist(createCustomer(userName = "fakeBuyerOne", email = "buyer@example.com"))
        val versionOne = entityManager.persist(
            createCard(konamiSet = "Rarity Collection 5", konamiNumber = "080", version = "V.1", rarity = "Secret Rare", productId = 881233)
        )
        val order = entityManager.persist(
            createCardmarketOrder(customer = customer, orderId = 9000001, merchandiseValue = 99.0, orderItems = mutableListOf())
        )
        order.orderItems.add(createOrderItem(cardmarketOrder = order, card = versionOne, count = 2))
        val invoice = entityManager.persist(createInvoice(order = order, createdAt = createdAt, invoicePdf = PDF_BYTES, sentAt = sentAt))
        entityManager.flushAndClear()
        return invoice.id
    }

    private fun importOrders(path: String, replaceItems: Boolean) =
        csvImportService.importCSVData(replaceItems, ClassPathResource(path)).also { response ->
            assertEquals(HttpStatus.CREATED, response.statusCode, response.body?.message)
            entityManager.flushAndClear()
        }

    @Test
    fun whenReplaceItems_thenItemsAreRebuiltAndInvoiceAndHeaderStay() {
        val invoiceId = seedOrderWithWrongVersion()

        importOrders(SOLD_SEMICOLON, replaceItems = true)

        val order = cardmarketOrderRepository.findByExternalOrderId(9000001)!!
        assertEquals(
            setOf(881233L to "Secret Rare", 881240L to "Collectors Rare"),
            order.orderItems.map { it.card.productId to it.card.rarity }.toSet()
        )
        assertEquals(99.0, order.merchandiseValue)

        val invoice = invoiceRepository.findByOrder(order)!!
        assertEquals(invoiceId, invoice.id)
        assertArrayEquals(PDF_BYTES, invoice.invoicePdf)
        assertEquals(sentAt, invoice.sentAt)
        assertEquals(createdAt, invoice.createdAt)

        assertEquals("buyer@example.com", customerRepository.findByUserName("fakeBuyerOne")?.email)
    }

    @Test
    fun whenReplaceItemsTwice_thenSameResult() {
        seedOrderWithWrongVersion()

        importOrders(SOLD_SEMICOLON, replaceItems = true)
        val cardCount = cardRepository.count()
        importOrders(SOLD_SEMICOLON, replaceItems = true)

        val order = cardmarketOrderRepository.findByExternalOrderId(9000001)!!
        assertEquals(2, order.orderItems.size)
        assertEquals(cardCount, cardRepository.count())
    }

    @Test
    fun whenNotReplaceItems_thenExistingOrderIsUnchanged() {
        seedOrderWithWrongVersion()

        importOrders(SOLD_SEMICOLON, replaceItems = false)

        val order = cardmarketOrderRepository.findByExternalOrderId(9000001)!!
        assertEquals(listOf(881233L), order.orderItems.map { it.card.productId })
    }

    @Test
    fun whenOrdersOfTheFileRangeAreMissingInTheFile_thenTheyAreListed() {
        val customer = entityManager.persist(createCustomer(userName = "fakeBuyerFive"))
        entityManager.persist(createCardmarketOrder(customer = customer, orderId = 9000099, dateOfPayment = LocalDate.of(2026, 3, 15)))
        entityManager.persist(createCardmarketOrder(customer = customer, orderId = 9000100, dateOfPayment = LocalDate.of(2026, 4, 2)))
        entityManager.flushAndClear()

        val response = importOrders(SOLD_COMMA, replaceItems = true)

        assertEquals(listOf(9000099L), response.body?.notInFile)
    }

    @Test
    fun whenReplacePurchaseItems_thenOneCardAndTwoItemsForTheSameProduct() {
        val wrongCard = entityManager.persist(createCard(konamiSet = "Some Set", konamiNumber = "001", productId = 100001))
        val purchase = entityManager.persist(
            createCardmarketPurchase(externalOrderId = 1269200001, dateOfPayment = LocalDate.of(2026, 4, 20), trusteeFee = 9.99)
        )
        purchase.purchaseItems.add(createPurchaseItem(cardmarketPurchase = purchase, card = wrongCard))
        entityManager.persist(createCardmarketPurchase(externalOrderId = 1269299999, dateOfPayment = LocalDate.of(2026, 4, 28)))
        entityManager.flushAndClear()

        val response = cardmarketPurchaseService.importCSVPurchaseData(true, ClassPathResource(PURCHASED_SEMICOLON))
        assertEquals(HttpStatus.CREATED, response.statusCode, response.body?.message)
        entityManager.flushAndClear()

        val rebuilt = cardmarketPurchaseRepository.findByExternalOrderId(1269200001)!!
        assertEquals(listOf(883722L, 883722L), rebuilt.purchaseItems.map { it.card.productId })
        assertEquals(setOf("NM", "EX"), rebuilt.purchaseItems.map { it.condition }.toSet())
        assertEquals(9.99, rebuilt.trusteeFee)
        assertEquals(1, cardRepository.findByKonamiSetAndKonamiNumber("Legendary Modern Decks 2026", "15").size)
        assertEquals(listOf(1269299999L), response.body?.notInFile)
    }
}
