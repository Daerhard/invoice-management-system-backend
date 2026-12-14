package invoice.management.system.services.csvImport

import java.time.LocalDate

/**
 * The payment date range a Cardmarket export covers. Taken from the file name
 * (e.g. Sold_Shipments-byPaymentDate-2026-03-01_2026-03-31.csv), otherwise from the first and last
 * payment date in the file. Null for a file without rows and without a range in its name.
 */
data class ImportDateRange(
    val start: LocalDate,
    val end: LocalDate,
) {
    companion object {
        private val FILE_NAME_RANGE = Regex("""(\d{4}-\d{2}-\d{2})_(\d{4}-\d{2}-\d{2})\.csv$""", RegexOption.IGNORE_CASE)

        fun of(fileName: String?, paymentDates: List<LocalDate>): ImportDateRange? {
            val fromName = fileName?.let { FILE_NAME_RANGE.find(it) }
            if (fromName != null) {
                return ImportDateRange(
                    LocalDate.parse(fromName.groupValues[1]),
                    LocalDate.parse(fromName.groupValues[2]),
                )
            }
            if (paymentDates.isEmpty()) return null
            return ImportDateRange(paymentDates.min(), paymentDates.max())
        }
    }
}
