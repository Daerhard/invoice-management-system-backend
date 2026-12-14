package invoice.management.system.csvImportTests

import invoice.management.system.services.csvImport.ImportDateRange
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.LocalDate

class ImportDateRangeTest {

    @Test
    fun whenFileNameHasRange_thenRangeComesFromName() {
        val range = ImportDateRange.of(
            "Sold_Shipments-byPaymentDate-2026-03-01_2026-03-31.csv",
            listOf(LocalDate.of(2026, 3, 2)),
        )

        assertEquals(ImportDateRange(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 31)), range)
    }

    @Test
    fun whenOldFileNameHasRange_thenRangeComesFromName() {
        val range = ImportDateRange.of("Orders-byPaymentDate-2024-10-01_2024-10-31.csv", emptyList())

        assertEquals(ImportDateRange(LocalDate.of(2024, 10, 1), LocalDate.of(2024, 10, 31)), range)
    }

    @Test
    fun whenFileNameHasNoRange_thenRangeComesFromPaymentDates() {
        val range = ImportDateRange.of(
            "export.csv",
            listOf(LocalDate.of(2026, 3, 5), LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9)),
        )

        assertEquals(ImportDateRange(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9)), range)
    }

    @Test
    fun whenNoNameAndNoRows_thenNoRange() {
        assertNull(ImportDateRange.of(null, emptyList()))
    }
}
