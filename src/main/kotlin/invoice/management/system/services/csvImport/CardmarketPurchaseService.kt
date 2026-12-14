package invoice.management.system.services.csvImport

import invoice.management.system.api.CardmarketPurchasesApiDelegate
import invoice.management.system.model.CardmarketPurchaseDto
import invoice.management.system.model.ImportResultDto
import invoice.management.system.model.ResponseMessageDto
import invoice.management.system.repositories.CardmarketPurchaseRepository
import invoice.management.system.services.invoiceGeneration.mapper.toDto
import org.springframework.core.io.Resource
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CardmarketPurchaseService(
    private val csvTranslationService: CSVTranslationService,
    private val csvEntityConverter: CSVEntityConverter,
    private val csvSchemaValidationService: CSVSchemaValidationService,
    private val cardmarketPurchaseRepository: CardmarketPurchaseRepository,
) : CardmarketPurchasesApiDelegate {

    override fun importCSVPurchaseData(replaceItems: Boolean, file: Resource?): ResponseEntity<ImportResultDto> {
        if (file == null) {
            return ResponseEntity(ImportResultDto("No file provided"), HttpStatus.BAD_REQUEST)
        }

        val validationErrors = csvSchemaValidationService.validatePurchaseSchema(file)
        if (validationErrors.isNotEmpty()) {
            return ResponseEntity(
                ImportResultDto("CSV schema validation failed:$validationErrors"),
                HttpStatus.BAD_REQUEST
            )
        }

        return try {
            val csvPurchases = csvTranslationService.translatePurchases(file)
            csvEntityConverter.convertCSVPurchases(csvPurchases, replaceItems)
            ResponseEntity(
                ImportResultDto(
                    message = "CSV file import was successful",
                    notInFile = findPurchasesNotInFile(file.filename, csvPurchases),
                ),
                HttpStatus.CREATED
            )
        } catch (ex: Exception) {
            ResponseEntity(ImportResultDto(ex.message ?: "CSV file import failed"), HttpStatus.BAD_REQUEST)
        }
    }

    // Purchases of the file's date range that the file does not contain.
    private fun findPurchasesNotInFile(fileName: String?, csvPurchases: List<CSVPurchase>): List<Long> {
        val range = ImportDateRange.of(fileName, csvPurchases.map { it.dateOfPayment.toLocalDate() })
            ?: return emptyList()
        val filePurchaseIds = csvPurchases.map { it.externalOrderId }.toSet()
        return cardmarketPurchaseRepository.findByDateOfPaymentBetween(range.start, range.end)
            .map { it.externalOrderId }
            .filterNot { it in filePurchaseIds }
            .sorted()
    }

    @Transactional(readOnly = true)
    override fun getPurchases(): ResponseEntity<List<CardmarketPurchaseDto>> {
        val purchases = cardmarketPurchaseRepository.findAll()
        return ResponseEntity(purchases.map { it.toDto() }, HttpStatus.OK)
    }

    @Transactional(readOnly = true)
    override fun getPurchasesByUserName(userName: String): ResponseEntity<List<CardmarketPurchaseDto>> {
        val purchases = cardmarketPurchaseRepository.findBySellerUserName(userName)
        return ResponseEntity(purchases.map { it.toDto() }, HttpStatus.OK)
    }
}
