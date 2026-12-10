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
    val text: String? = null,
    val language: String = "",
    val originalResult: CarbResult? = null,
    val originalLanguage: String = "",
    val translations: Map<String, CarbResult> = emptyMap()
) {
    fun title(strings: Strings): String {
        val items = result.items.filter { it.name.isNotBlank() }
        val namesTitle = when {
            items.isEmpty() -> null
            items.size == 1 -> {
                val item = items.first()
                val name = item.name.trim()
                val grams = item.grams
                if (grams > 0 && !GRAMS_IN_NAME.containsMatchIn(name)) {
                    "$name, ${strings.grams(historyGrams(grams))}"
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
            photoCount > 1 -> strings.photos(photoCount)
            photoCount == 1 -> strings.photo
            !text.isNullOrBlank() -> strings.description
            else -> strings.calculation
        }
    }
}

private fun historyGrams(value: Double): String {
    if (value <= 0.0) return "0"
    if (value < 1.0) return "<1"
    return value.roundToInt().toString()
}

private val CYRILLIC = Regex("[А-Яа-яЁё]")

fun HistoryEntry.hasTranslatableContent(): Boolean =
    result.items.any { it.name.isNotBlank() } || result.note.isNotBlank()

fun HistoryEntry.effectiveLanguage(): String {
    if (language.isNotBlank()) return language
    val sample = buildString {
        result.items.forEach { append(it.name).append(' ') }
        append(result.note)
    }
    return if (CYRILLIC.containsMatchIn(sample)) "ru" else "en"
}

fun HistoryEntry.sourceResult(): CarbResult = originalResult ?: result

fun HistoryEntry.sourceLanguage(): String {
    if (originalResult != null && originalLanguage.isNotBlank()) return originalLanguage
    return effectiveLanguage()
}

fun HistoryEntry.resultFor(target: Language): Pair<CarbResult, Language> {
    translations[target.code]?.let { return it to target }
    if (originalResult != null && originalLanguage == target.code) {
        return originalResult to target
    }
    return result to languageFromCode(effectiveLanguage())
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
