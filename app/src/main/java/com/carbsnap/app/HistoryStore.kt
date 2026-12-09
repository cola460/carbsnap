package com.carbsnap.app

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
data class HistoryEntry(
    val id: String,
    val createdAt: Long,
    val result: CarbResult,
    val photoCount: Int = 0,
    val text: String? = null
) {
    val title: String
        get() {
            val items = result.items.filter { it.name.isNotBlank() }
            val namesTitle = when {
                items.isEmpty() -> null
                items.size == 1 -> {
                    val item = items.first()
                    val name = item.name.trim()
                    val grams = item.grams
                    if (grams > 0 && !GRAMS_IN_NAME.containsMatchIn(name)) {
                        "$name, ${historyGrams(grams)} г"
                    } else {
                        name
                    }
                }
                else -> {
                    val names = items.map { it.name.trim() }
                    val shown = names.take(2).joinToString(", ")
                    if (names.size > 2) "$shown +${names.size - 2}" else shown
                }
            }

            if (namesTitle != null) return namesTitle

            return when {
                photoCount > 1 -> "$photoCount фото"
                photoCount == 1 -> "Фото"
                !text.isNullOrBlank() -> "Описание"
                else -> "Расчёт"
            }
        }
}

private fun historyGrams(value: Double): String {
    if (value <= 0.0) return "0"
    if (value < 1.0) return "<1"
    return value.roundToInt().toString()
}

private val GRAMS_IN_NAME = Regex("""\d+\s*(грамм|гр|г|g)\b""", RegexOption.IGNORE_CASE)

class HistoryStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("history", Context.MODE_PRIVATE)

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun load(): List<HistoryEntry> = runCatching {
        prefs.getString(KEY, null)
            ?.let { json.decodeFromString<List<HistoryEntry>>(it) }
    }.getOrNull().orEmpty()

    fun save(entries: List<HistoryEntry>) {
        prefs.edit()
            .putString(KEY, json.encodeToString(entries.take(MAX_ENTRIES)))
            .apply()
    }

    companion object {
        const val MAX_ENTRIES = 20
        private const val KEY = "entries"
    }
}
