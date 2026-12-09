package com.carbsnap.app

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryTest {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    @Test
    fun roundTripKeepsChainAsOneEntry() {
        val entry = HistoryEntry(
            id = "chain-1",
            createdAt = 1_733_660_400_000,
            result = CarbResult(
                items = listOf(
                    CarbItem("Батончик", 60.0, 37.0),
                    CarbItem("Кофе с молоком", 200.0, 8.0)
                ),
                totalCarbsG = 45.0,
                rangeMinG = 40.0,
                rangeMaxG = 52.0,
                confidence = "high",
                note = "Этикетка прочитана"
            ),
            photoCount = 2
        )

        val decoded = json.decodeFromString<HistoryEntry>(json.encodeToString(entry))

        assertEquals(entry, decoded)
        assertEquals(2, decoded.photoCount)
        assertEquals("Батончик, Кофе с молоком", decoded.title(RussianStrings))
    }

    @Test
    fun legacyHistoryStillDecodes() {
        val legacy = """
            {
              "id": "legacy",
              "createdAt": 1733660400000,
              "result": {
                "items": [
                  {
                    "name": "Батончик",
                    "grams": 60.0,
                    "carbs_per_100g": 62.0,
                    "carbs_g": 37.0
                  }
                ],
                "total_carbs_g": 37.0,
                "range_min_g": 33.0,
                "range_max_g": 41.0,
                "confidence": "high",
                "note": ""
              },
              "photoCount": 1
            }
        """.trimIndent()

        val entry = json.decodeFromString<HistoryEntry>(legacy)

        assertEquals("Батончик", entry.result.items.first().name)
        assertEquals(37.0, entry.result.totalCarbsG, 0.01)
        assertEquals(61.67, entry.result.items.first().carbsPer100g, 0.1)
    }

    @Test
    fun textEntryUsesDescriptionAsTitle() {
        val entry = HistoryEntry(
            id = "text-1",
            createdAt = 1_733_574_000_000,
            result = CarbResult(
                items = listOf(CarbItem("Овсянка", 250.0, 30.0)),
                totalCarbsG = 30.0,
                rangeMinG = 26.0,
                rangeMaxG = 34.0,
                confidence = "medium"
            ),
            text = "Овсянка на молоке, 250 г"
        )

        assertEquals("Овсянка, 250 г", entry.title(RussianStrings))
    }

    @Test
    fun oldRussianHistoryIsDetectedAsRussian() {
        val entry = HistoryEntry(
            id = "old-ru",
            createdAt = 1_733_574_000_000,
            result = CarbResult(
                items = listOf(CarbItem("Батончик", 60.0, 37.0)),
                totalCarbsG = 37.0,
                note = "Прочитана этикетка"
            )
        )

        assertEquals("ru", entry.effectiveLanguage())
        assertEquals(true, entry.hasTranslatableContent())
    }

    @Test
    fun englishHistoryIsDetectedAsEnglish() {
        val entry = HistoryEntry(
            id = "old-en",
            createdAt = 1_733_574_000_000,
            result = CarbResult(
                items = listOf(CarbItem("Chocolate bar", 60.0, 37.0)),
                totalCarbsG = 37.0,
                note = "Label read"
            )
        )

        assertEquals("en", entry.effectiveLanguage())
    }

    @Test
    fun storedLanguageWinsOverGuess() {
        val entry = HistoryEntry(
            id = "lang",
            createdAt = 1_733_574_000_000,
            result = CarbResult(
                items = listOf(CarbItem("Chocolate bar", 60.0, 37.0)),
                totalCarbsG = 37.0
            ),
            language = "ru"
        )

        assertEquals("ru", entry.effectiveLanguage())
    }
}
