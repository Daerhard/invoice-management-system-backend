package invoice.management.system.services.csvImport

import invoice.management.system.api.CSVImportApiDelegate
import invoice.management.system.model.ImportResultDto
import invoice.management.system.repositories.CardmarketOrderRepository
import org.springframework.core.io.Resource
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.stereotype.Service

@Service
class CSVImportService(
    private val csvTranslationService: CSVTranslationService,
    private val csvEntityConverter: CSVEntityConverter,
    private val csvSchemaValidationService: CSVSchemaValidationService,
    private val cardmarketOrderRepository: CardmarketOrderRepository,
) : CSVImportApiDelegate {

    override fun importCSVData(replaceItems: Boolean, file: Resource?): ResponseEntity<ImportResultDto> {

        if (file == null) {
            return ResponseEntity(ImportResultDto("No file provided"), HttpStatus.BAD_REQUEST)
        }

        val validationErrors = csvSchemaValidationService.validateSchema(file)
        if (validationErrors.isNotEmpty()) {
            return ResponseEntity(
                ImportResultDto(
                    "CSV schema validation failed:$validationErrors"
                ),
                HttpStatus.BAD_REQUEST
            )
        }

        return try {
            val csvOrders = csvTranslationService.translateOrders(file)
            csvEntityConverter.convertCSVOrders(csvOrders, replaceItems)
            ResponseEntity(
                ImportResultDto(
                    message = "CSV file import was successful",
                    notInFile = findOrdersNotInFile(file.filename, csvOrders),
                ),
                HttpStatus.CREATED
            )
        } catch (ex: Exception) {
            ResponseEntity(ImportResultDto(
                ex.message ?: "CSV file import failed"
            ),HttpStatus.BAD_REQUEST)
        }
    }

    // Orders of the file's date range that the file does not contain, e.g. an export that missed some.
    private fun findOrdersNotInFile(fileName: String?, csvOrders: List<CSVOrder>): List<Long> {
        val range = ImportDateRange.of(fileName, csvOrders.map { it.dateOfPayment.toLocalDate() })
            ?: return emptyList()
        val fileOrderIds = csvOrders.map { it.externalOrderId }.toSet()
        return cardmarketOrderRepository.findByStartDateAndEndDate(range.start, range.end)
            .map { it.externalOrderId }
            .filterNot { it in fileOrderIds }
            .sorted()
    }
}
