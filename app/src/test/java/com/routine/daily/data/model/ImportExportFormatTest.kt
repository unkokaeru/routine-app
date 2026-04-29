package com.routine.daily.data.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportExportFormatTest {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test fun `round-trip preserves shape`() {
        val original = ImportExportData(
            tags = listOf(
                ImportTag(id = "shampoo_day", name = "Shampoo", behavior = "ALTERNATE"),
                ImportTag(
                    id = "weekday",
                    name = "Weekday",
                    behavior = "SCHEDULED",
                    scheduledDays = listOf("MONDAY", "TUESDAY"),
                ),
            ),
            routines = listOf(
                ImportRoutine(
                    id = "weekday",
                    name = "Weekday",
                    applicableDays = listOf("MONDAY", "TUESDAY", "WEDNESDAY"),
                    items = listOf(
                        ImportRoutineItem(
                            id = "wake",
                            title = "Wake",
                            startTime = "06:30",
                            children = listOf(
                                ImportRoutineItem(
                                    id = "wake-water",
                                    title = "Drink water",
                                ),
                            ),
                        ),
                    ),
                ),
            ),
        )

        val encoded = json.encodeToString(ImportExportData.serializer(), original)
        val decoded = json.decodeFromString(ImportExportData.serializer(), encoded)

        assertEquals(original, decoded)
        assertTrue(encoded.contains("\"shampoo_day\""))
        assertTrue(encoded.contains("\"wake-water\""))
    }

    @Test fun `defaults fill missing fields`() {
        val sparse = """
            {
              "tags": [{"id": "x", "name": "X", "behavior": "MANUAL"}],
              "routines": []
            }
        """.trimIndent()
        val decoded = json.decodeFromString(ImportExportData.serializer(), sparse)
        assertEquals(1, decoded.version)
        assertEquals(1, decoded.tags.size)
        assertEquals(emptyList<String>(), decoded.tags[0].scheduledDays)
        assertEquals(false, decoded.tags[0].defaultValue)
    }
}
