package app.trashalert.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

private const val TEST_COLOR = 0xFFE53935.toInt()

class CsvImporterTest {

    private val restmuell = PickupType(id = "type-1", name = "Restmüll", requiresPutOut = true, color = TEST_COLOR)
    private val biomuell = PickupType(id = "type-2", name = "Biomüll", requiresPutOut = false, color = TEST_COLOR)
    private val knownTypes = listOf(restmuell, biomuell)

    @Test
    fun `parses ISO dates`() {
        val result = parseCsv("2026-08-26,Restmüll", knownTypes)

        assertEquals(listOf(CsvImportRow(LocalDate.of(2026, 8, 26), restmuell.id)), result.rows)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `parses German dates`() {
        val result = parseCsv("26.8.2026,Restmüll", knownTypes)

        assertEquals(listOf(CsvImportRow(LocalDate.of(2026, 8, 26), restmuell.id)), result.rows)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `matches type names case-insensitively and trims whitespace`() {
        val result = parseCsv("2026-08-26,  restMÜLL  ", knownTypes)

        assertEquals(listOf(CsvImportRow(LocalDate.of(2026, 8, 26), restmuell.id)), result.rows)
    }

    @Test
    fun `skips a non-date header row silently`() {
        val result = parseCsv("Datum,Typ\n2026-08-26,Restmüll", knownTypes)

        assertEquals(1, result.rows.size)
        assertTrue(result.errors.isEmpty())
    }

    @Test
    fun `reports an unparseable date on a data row as an error`() {
        val result = parseCsv("2026-08-26,Restmüll\nnot-a-date,Biomüll", knownTypes)

        assertEquals(1, result.rows.size)
        assertEquals(1, result.errors.size)
        assertEquals(2, result.errors.first().lineNumber)
    }

    @Test
    fun `reports an unknown type name as an error`() {
        val result = parseCsv("2026-08-26,Gelber Sack", knownTypes)

        assertTrue(result.rows.isEmpty())
        assertEquals(1, result.errors.size)
        assertTrue(result.errors.first().reason.contains("Gelber Sack"))
    }

    @Test
    fun `ignores blank lines`() {
        val result = parseCsv("2026-08-26,Restmüll\n\n\n2026-08-27,Biomüll", knownTypes)

        assertEquals(2, result.rows.size)
    }

    @Test
    fun `multiple valid rows for different types`() {
        val result = parseCsv(
            "2026-08-26,Restmüll\n2026-08-27,Biomüll\n2026-08-28,Restmüll",
            knownTypes,
        )

        assertEquals(
            listOf(
                CsvImportRow(LocalDate.of(2026, 8, 26), restmuell.id),
                CsvImportRow(LocalDate.of(2026, 8, 27), biomuell.id),
                CsvImportRow(LocalDate.of(2026, 8, 28), restmuell.id),
            ),
            result.rows,
        )
        assertTrue(result.errors.isEmpty())
    }
}
