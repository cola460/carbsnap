package com.carbsnap.app

import androidx.compose.runtime.staticCompositionLocalOf
import java.text.SimpleDateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

enum class AppLanguage {
    SYSTEM,
    RUSSIAN,
    ENGLISH
}

enum class Language {
    RUSSIAN,
    ENGLISH
}

fun AppLanguage.resolve(): Language = when (this) {
    AppLanguage.SYSTEM -> if (Locale.getDefault().language == "ru") {
        Language.RUSSIAN
    } else {
        Language.ENGLISH
    }
    AppLanguage.RUSSIAN -> Language.RUSSIAN
    AppLanguage.ENGLISH -> Language.ENGLISH
}

val Language.code: String
    get() = when (this) {
        Language.RUSSIAN -> "ru"
        Language.ENGLISH -> "en"
    }

val Language.englishName: String
    get() = when (this) {
        Language.RUSSIAN -> "Russian"
        Language.ENGLISH -> "English"
    }

fun languageFromCode(code: String): Language =
    if (code == "en") Language.ENGLISH else Language.RUSSIAN

interface Strings {
    val language: Language

    val settings: String
    val back: String
    val close: String
    val cancel: String
    val retry: String
    val save: String
    val home: String
    val clear: String
    val history: String
    val historyTranslating: String
    val more: String
    val editComponent: String
    val addComponent: String
    val componentName: String
    val gramsLabel: String
    val carbsPer100gLabel: String
    val delete: String
    val repeat: String
    val deleteEntryTitle: String
    val deleteEntryText: String
    val cameraTipTitle: String
    val cameraTipText: String
    val gotIt: String
    val today: String
    val yesterday: String
    fun historyDay(timestamp: Long): String

    val headline: String
    val inputPlaceholder: String
    val calculate: String
    val takePhoto: String
    val clearHistoryTitle: String
    val clearHistoryText: String

    val photo: String
    val text: String
    val description: String
    val calculation: String
    fun photos(count: Int): String
    fun photosTogether(count: Int): String
    fun countingPhotos(count: Int): String

    val gramUnit: String
    val per100gUnit: String
    fun grams(value: String): String
    fun range(min: String, max: String): String
    fun historyDate(timestamp: Long): String
    fun historyTime(timestamp: Long): String

    val languageLabel: String
    val systemLanguage: String
    val russian: String
    val english: String
    val apiKey: String
    val showKey: String
    val hideKey: String

    val loading: String
    val usually: String

    val errorTitle: String
    val apiKeyMissing: String
    val genericError: String

    val cameraUnavailable: String
    val captureFailed: String
    val cameraAccess: String
    val cameraPermissionText: String
    val cameraPermissionDenied: String
    val allow: String

    val result: String
    val fromHistory: String
    val carbs: String
    val confidenceLabel: String
    val high: String
    val medium: String
    val low: String
    fun confidenceText(value: String): String
    val breakdown: String
    val total: String
    val component: String
    val addMore: String
    val startOver: String
    val addMorePhotoSubtitle: String
    val addMoreTextSubtitle: String
    val describe: String
    val whatElse: String
    val add: String

    val requestRejected: String
    val keyRejected: String
    val balanceRejected: String
    val serviceUnavailable: String
    val tooManyRequests: String
    val serverUnavailable: String
    val networkError: String
    val unexpectedResponse: String
    val emptyResponse: String
    val modelNothing: String
    val safetyRefusal: String
    val maxTokens: String
    val parseError: String
    val imageOpenError: String
    val imageReadError: String
    fun errorCode(code: Int): String
}

object RussianStrings : Strings {
    override val language = Language.RUSSIAN

    override val settings = "Настройки"
    override val back = "Назад"
    override val close = "Закрыть"
    override val cancel = "Отмена"
    override val retry = "Повторить"
    override val save = "Сохранить"
    override val home = "На главную"
    override val clear = "Очистить"
    override val history = "История"
    override val historyTranslating = "Перевожу историю…"
    override val more = "Ещё"
    override val editComponent = "Редактировать компонент"
    override val addComponent = "Добавить компонент"
    override val componentName = "Название"
    override val gramsLabel = "Граммы"
    override val carbsPer100gLabel = "Углеводы на 100 г"
    override val delete = "Удалить"
    override val repeat = "Повторить"
    override val deleteEntryTitle = "Удалить запись?"
    override val deleteEntryText = "Запись исчезнет из истории."
    override val cameraTipTitle = "Для точного расчёта"
    override val cameraTipText = "Снимай сверху, чтобы были видны все продукты. Положи рядом вилку или ладонь для масштаба."
    override val gotIt = "Понятно"
    override val today = "Сегодня"
    override val yesterday = "Вчера"
    override fun historyDay(timestamp: Long): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val todayDate = LocalDate.now(zone)
        return when (date) {
            todayDate -> today
            todayDate.minusDays(1) -> yesterday
            else -> {
                val pattern = if (date.year == todayDate.year) "d MMMM" else "d MMMM yyyy"
                SimpleDateFormat(pattern, Locale.forLanguageTag("ru")).format(Date(timestamp))
            }
        }
    }

    override val headline = "Сколько углеводов?"
    override val inputPlaceholder = "Опиши, что съел"
    override val calculate = "Посчитать"
    override val takePhoto = "Сфотографировать"
    override val clearHistoryTitle = "Очистить историю?"
    override val clearHistoryText = "Все записи исчезнут."

    override val photo = "Фото"
    override val text = "Текст"
    override val description = "Описание"
    override val calculation = "Расчёт"
    override fun photos(count: Int) = "$count фото"
    override fun photosTogether(count: Int) = "$count фото вместе"
    override fun countingPhotos(count: Int) = "Учитываю $count фото вместе"

    override val gramUnit = "г"
    override val per100gUnit = "г/100 г"
    override fun grams(value: String) = "$value г"
    override fun range(min: String, max: String) = "диапазон $min–$max г"
    override fun historyDate(timestamp: Long): String =
        SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("ru")).format(Date(timestamp))
    override fun historyTime(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.forLanguageTag("ru")).format(Date(timestamp))

    override val languageLabel = "Язык"
    override val systemLanguage = "Системный"
    override val russian = "Русский"
    override val english = "English"
    override val apiKey = "API-ключ"
    override val showKey = "Показать"
    override val hideKey = "Скрыть"

    override val loading = "Считаю углеводы…"
    override val usually = "Обычно 5–20 секунд"

    override val errorTitle = "Не получилось"
    override val apiKeyMissing = "Сначала добавь API-ключ в настройках."
    override val genericError = "Что-то пошло не так. Попробуй ещё раз."

    override val cameraUnavailable = "Камера недоступна"
    override val captureFailed = "Не удалось снять фото. Попробуй ещё раз."
    override val cameraAccess = "Доступ к камере"
    override val cameraPermissionText = "Разреши камеру, чтобы снимать еду."
    override val cameraPermissionDenied = "Без доступа к камере снять фото не получится."
    override val allow = "Разрешить"

    override val result = "Результат"
    override val fromHistory = "Из истории"
    override val carbs = "Углеводы"
    override val confidenceLabel = "уверенность"
    override val high = "высокая"
    override val medium = "средняя"
    override val low = "низкая"
    override fun confidenceText(value: String) = "$confidenceLabel: ${when (value.lowercase()) {
        "high" -> high
        "low" -> low
        else -> medium
    }}"
    override val breakdown = "Из чего сложилось"
    override val total = "Итого"
    override val component = "Компонент"
    override val addMore = "Добавить ещё"
    override val startOver = "Заново"
    override val addMorePhotoSubtitle = "Добавить ещё фото к этому расчёту"
    override val addMoreTextSubtitle = "Добавить блюдо текстом"
    override val describe = "Описать словами"
    override val whatElse = "Что ещё съел?"
    override val add = "Добавить"

    override val requestRejected = "Запрос не подошёл. Попробуй другое фото или описание."
    override val keyRejected = "Ключ не подошёл. Проверь ключ в настройках."
    override val balanceRejected = "Сервис отклонил запрос. Проверь баланс ключа."
    override val serviceUnavailable = "Сервис временно недоступен. Попробуй позже."
    override val tooManyRequests = "Слишком много запросов. Подожди минуту."
    override val serverUnavailable = "Сервер временно недоступен. Попробуй позже."
    override val networkError = "Нет связи с сервером. Проверь интернет и попробуй ещё раз."
    override val unexpectedResponse = "Сервер вернул неожиданный ответ. Попробуй ещё раз."
    override val emptyResponse = "Модель вернула пустой ответ. Попробуй ещё раз."
    override val modelNothing = "Модель ничего не вернула. Попробуй ещё раз."
    override val safetyRefusal = "Модель отказалась обрабатывать этот запрос. Попробуй другой вариант."
    override val maxTokens = "Слишком много блюд для одного ответа. Сфотографируй меньше или добавь текстом."
    override val parseError = "Не смог разобрать ответ модели. Попробуй ещё раз."
    override val imageOpenError = "Не удалось открыть фото."
    override val imageReadError = "Не удалось прочитать фото."
    override fun errorCode(code: Int) = "Ошибка $code. Попробуй ещё раз."
}

object EnglishStrings : Strings {
    override val language = Language.ENGLISH

    override val settings = "Settings"
    override val back = "Back"
    override val close = "Close"
    override val cancel = "Cancel"
    override val retry = "Retry"
    override val save = "Save"
    override val home = "Home"
    override val clear = "Clear"
    override val history = "History"
    override val historyTranslating = "Translating history…"
    override val more = "More"
    override val editComponent = "Edit component"
    override val addComponent = "Add component"
    override val componentName = "Name"
    override val gramsLabel = "Grams"
    override val carbsPer100gLabel = "Carbs per 100 g"
    override val delete = "Delete"
    override val repeat = "Repeat"
    override val deleteEntryTitle = "Delete entry?"
    override val deleteEntryText = "This entry will be removed from history."
    override val cameraTipTitle = "For a better estimate"
    override val cameraTipText = "Shoot from above so all food is visible. Put a fork or your hand next to it for scale."
    override val gotIt = "Got it"
    override val today = "Today"
    override val yesterday = "Yesterday"
    override fun historyDay(timestamp: Long): String {
        val zone = ZoneId.systemDefault()
        val date = Instant.ofEpochMilli(timestamp).atZone(zone).toLocalDate()
        val todayDate = LocalDate.now(zone)
        return when (date) {
            todayDate -> today
            todayDate.minusDays(1) -> yesterday
            else -> {
                val pattern = if (date.year == todayDate.year) "d MMMM" else "d MMMM yyyy"
                SimpleDateFormat(pattern, Locale.forLanguageTag("en")).format(Date(timestamp))
            }
        }
    }

    override val headline = "How many carbs?"
    override val inputPlaceholder = "Describe what you ate"
    override val calculate = "Calculate"
    override val takePhoto = "Take a photo"
    override val clearHistoryTitle = "Clear history?"
    override val clearHistoryText = "All entries will be removed."

    override val photo = "Photo"
    override val text = "Text"
    override val description = "Description"
    override val calculation = "Estimate"
    override fun photos(count: Int) = if (count == 1) "1 photo" else "$count photos"
    override fun photosTogether(count: Int) =
        if (count == 1) "1 photo together" else "$count photos together"
    override fun countingPhotos(count: Int) =
        if (count == 1) "Counting 1 photo" else "Counting $count photos together"

    override val gramUnit = "g"
    override val per100gUnit = "g/100 g"
    override fun grams(value: String) = "$value g"
    override fun range(min: String, max: String) = "Range $min–$max g"
    override fun historyDate(timestamp: Long): String =
        SimpleDateFormat("d MMM, HH:mm", Locale.forLanguageTag("en")).format(Date(timestamp))
    override fun historyTime(timestamp: Long): String =
        SimpleDateFormat("HH:mm", Locale.forLanguageTag("en")).format(Date(timestamp))

    override val languageLabel = "Language"
    override val systemLanguage = "System"
    override val russian = "Russian"
    override val english = "English"
    override val apiKey = "API key"
    override val showKey = "Show"
    override val hideKey = "Hide"

    override val loading = "Counting carbs…"
    override val usually = "Usually 5–20 seconds"

    override val errorTitle = "Something went wrong"
    override val apiKeyMissing = "Add an API key in Settings first."
    override val genericError = "Something went wrong. Try again."

    override val cameraUnavailable = "Camera unavailable"
    override val captureFailed = "Could not take the photo. Try again."
    override val cameraAccess = "Camera access"
    override val cameraPermissionText = "Allow camera access to photograph your food."
    override val cameraPermissionDenied = "Camera access is needed to take photos."
    override val allow = "Allow"

    override val result = "Result"
    override val fromHistory = "From history"
    override val carbs = "Carbohydrates"
    override val confidenceLabel = "Confidence"
    override val high = "high"
    override val medium = "medium"
    override val low = "low"
    override fun confidenceText(value: String) = "$confidenceLabel: ${when (value.lowercase()) {
        "high" -> high
        "low" -> low
        else -> medium
    }}"
    override val breakdown = "Breakdown"
    override val total = "Total"
    override val component = "Component"
    override val addMore = "Add more"
    override val startOver = "Start over"
    override val addMorePhotoSubtitle = "Add another photo to this estimate"
    override val addMoreTextSubtitle = "Add a dish as text"
    override val describe = "Describe in words"
    override val whatElse = "What else did you eat?"
    override val add = "Add"

    override val requestRejected = "The request was rejected. Try another photo or description."
    override val keyRejected = "Invalid API key. Check it in Settings."
    override val balanceRejected = "The service rejected the request. Check the key balance."
    override val serviceUnavailable = "Service temporarily unavailable. Try again later."
    override val tooManyRequests = "Too many requests. Wait a minute."
    override val serverUnavailable = "Server temporarily unavailable. Try again later."
    override val networkError = "No connection. Check your internet and try again."
    override val unexpectedResponse = "The server returned an unexpected response. Try again."
    override val emptyResponse = "The model returned an empty response. Try again."
    override val modelNothing = "The model returned nothing. Try again."
    override val safetyRefusal = "The model refused this request. Try another one."
    override val maxTokens = "Too many dishes for one answer. Photograph fewer or add text."
    override val parseError = "Could not parse the model response. Try again."
    override val imageOpenError = "Could not open the photo."
    override val imageReadError = "Could not read the photo."
    override fun errorCode(code: Int) = "Error $code. Try again."
}

fun stringsFor(language: Language): Strings = when (language) {
    Language.RUSSIAN -> RussianStrings
    Language.ENGLISH -> EnglishStrings
}

val LocalStrings = staticCompositionLocalOf<Strings> { RussianStrings }
val LocalLanguage = staticCompositionLocalOf { Language.RUSSIAN }
