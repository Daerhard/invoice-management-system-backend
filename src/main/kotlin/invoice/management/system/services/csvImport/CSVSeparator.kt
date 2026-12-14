package invoice.management.system.services.csvImport

import com.opencsv.CSVParser
import com.opencsv.CSVParserBuilder
import org.springframework.core.io.Resource

/**
 * Cardmarket exports come with ';' (Orders-/Purchased_ exports) or ',' with quoted fields
 * (Sold_Shipments- exports). The header line has no quotes and no commas in its column names, so the
 * separator that occurs more often there is the one of the file.
 */
object CSVSeparator {

    fun detect(headerLine: String): Char =
        if (headerLine.count { it == ',' } > headerLine.count { it == ';' }) ',' else ';'

    fun parserFor(file: Resource): CSVParser {
        val headerLine = file.inputStream.bufferedReader().use { it.readLine() }
            ?: throw IllegalArgumentException("CSV file is empty or missing headers.")
        return CSVParserBuilder().withSeparator(detect(headerLine)).build()
    }
}
