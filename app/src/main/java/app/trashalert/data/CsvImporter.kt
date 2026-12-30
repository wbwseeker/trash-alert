package app.trashalert.data

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class CsvImportRow(val date: LocalDate, val typeId: String)

data class CsvImportError(val lineNumber: Int, val rawLine: String, val reason: String)

data class CsvImportResult(val rows: List<CsvImportRow>, val errors: List<CsvImportError>)

data class CsvImportOutcome(val insertedCount: Int, val skippedDuplicates: Int, val errors: List<CsvImportError>)

private val ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE
private val GERMAN_DATE = DateTimeFormatter.ofPattern("d.M.yyyy")

fun parseCsv(content: String, knownTypes: List<PickupType>): CsvImportResult {
    val typesByName = knownTypes.associateBy { it.name.trim().lowercase() }
    val rows = mutableListOf<CsvImportRow>()
    val errors = mutableListOf<CsvImportError>()

    content.lines()
        .filter { it.isNotBlank() }
        .forEachIndexed { index, rawLine ->
            val lineNumber = index + 1
            val fields = rawLine.split(",").map { it.trim() }
            val isHeaderCandidate = index == 0

            if (fields.size < 2) {
                if (!isHeaderCandidate) errors += CsvImportError(lineNumber, rawLine, "Ungültiges Format")
                return@forEachIndexed
            }

            val date = parseDate(fields[0])
            if (date == null) {
                if (!isHeaderCandidate) {
                    errors += CsvImportError(lineNumber, rawLine, "Datum konnte nicht gelesen werden: \"${fields[0]}\"")
                }
                return@forEachIndexed
            }

            val type = typesByName[fields[1].lowercase()]
            if (type == null) {
                errors += CsvImportError(lineNumber, rawLine, "Unbekannter Mülltyp: \"${fields[1]}\"")
                return@forEachIndexed
            }

            rows += CsvImportRow(date, type.id)
        }

    return CsvImportResult(rows, errors)
}

private fun parseDate(text: String): LocalDate? =
    try {
        LocalDate.parse(text, ISO_DATE)
    } catch (e: DateTimeParseException) {
        try {
            LocalDate.parse(text, GERMAN_DATE)
        } catch (e2: DateTimeParseException) {
            null
        }
    }
