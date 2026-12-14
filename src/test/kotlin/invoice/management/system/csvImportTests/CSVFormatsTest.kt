package invoice.management.system.csvImportTests

import invoice.management.system.services.csvImport.CSVSchemaValidationService
import invoice.management.system.services.csvImport.CSVSeparator
import invoice.management.system.services.csvImport.CSVTranslationService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.core.io.ClassPathResource

/** The three Cardmarket export formats the rebuild imports. Test data is synthetic. */
class CSVFormatsTest {

    companion object {
        private const val SOLD_SEMICOLON = "csv/Sold_Orders-byPaymentDate-card-versions.csv"
        private const val SOLD_COMMA = "csv/Sold_Shipments-byPaymentDate-2026-03-01_2026-03-31.csv"
        private const val PURCHASED_SEMICOLON = "csv/Purchased_Shipments-byPaymentDate-2026-04-01_2026-04-30.csv"
    }

    private val csvSchemaValidationService = CSVSchemaValidationService()
    private val csvTranslationService = CSVTranslationService()

    @Test
    fun whenHeaderUsesSemicolons_thenSeparatorIsSemicolon() {
        assertEquals(';', CSVSeparator.detect("OrderID;Username;Name;Street"))
    }

    @Test
    fun whenHeaderUsesCommas_thenSeparatorIsComma() {
        assertEquals(',', CSVSeparator.detect("OrderID,Username,Name,Street"))
    }

    @Test
    fun whenSoldFileUsesSemicolons_thenSchemaIsValidAndOrdersAreRead() {
        val file = ClassPathResource(SOLD_SEMICOLON)

        assertTrue(csvSchemaValidationService.validateSchema(file).isEmpty())
        val orders = csvTranslationService.translateOrders(file)

        assertEquals(listOf(9000001L, 9000002L), orders.map { it.externalOrderId })
        assertEquals(listOf("Maxx \"C\"", "Maxx \"C\""), orders[1].orderProducts.map { it.descriptionDetail.productName })
    }

    @Test
    fun whenSoldFileUsesCommasAndQuotes_thenSchemaIsValidAndOrdersAreRead() {
        val file = ClassPathResource(SOLD_COMMA)

        assertTrue(csvSchemaValidationService.validateSchema(file).isEmpty())
        val orders = csvTranslationService.translateOrders(file)

        assertEquals(2, orders.size)
        val first = orders[0]
        assertEquals(1259834639L, first.externalOrderId)
        assertEquals(13.00, first.merchandiseValue)
        assertEquals(1.25, first.shipmentCosts)
        assertEquals(14.25, first.totalValue)
        assertEquals(0.67, first.commission)
        assertEquals(listOf(804723L, 790421L), first.productIds)
        assertEquals("A Bao A Qu, the Lightless Shadow", first.orderProducts[0].descriptionDetail.productName)
        assertEquals("A Bao A Qu, der lichtlose Schatten (V.1 - Secret Rare)", first.orderProducts[0].localizedName)
        assertEquals("V.1", first.orderProducts[0].descriptionDetail.version)
        assertEquals(12.50, first.orderProducts[0].descriptionDetail.price)

        val second = orders[1]
        assertEquals("English", second.orderProducts[0].descriptionDetail.language)
        assertEquals("Cybernetic Horizon", second.orderProducts[1].descriptionDetail.konamiSet)
        assertEquals("Super Rare", second.orderProducts[1].descriptionDetail.rarity)
    }

    @Test
    fun whenPurchasedFileUsesSemicolons_thenSchemaIsValidAndPurchasesAreRead() {
        val file = ClassPathResource(PURCHASED_SEMICOLON)

        assertTrue(csvSchemaValidationService.validatePurchaseSchema(file).isEmpty())
        val purchases = csvTranslationService.translatePurchases(file)

        assertEquals(listOf(1268882024L, 1269191436L, 1269200001L), purchases.map { it.externalOrderId })

        val dominus = purchases[0].orderProducts.single().descriptionDetail
        assertEquals("V.7", dominus.version)
        assertEquals("Collectors Rare", dominus.rarity)
        assertEquals(false, dominus.isFirstEdition)

        val maxx = purchases[1].orderProducts.single().descriptionDetail
        assertEquals("Maxx \"C\"", maxx.productName)
        assertEquals("V.2", maxx.version)

        val mitsurugi = purchases[2].orderProducts
        assertEquals(listOf(883722L, 883722L), mitsurugi.map { it.productId })
        assertEquals(listOf("NM", "EX"), mitsurugi.map { it.descriptionDetail.condition })
    }

    @Test
    fun whenSoldFileIsCheckedAsPurchase_thenSchemaErrors() {
        assertTrue(csvSchemaValidationService.validatePurchaseSchema(ClassPathResource(SOLD_COMMA)).isNotEmpty())
    }
}
