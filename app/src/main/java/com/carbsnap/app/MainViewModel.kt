package com.carbsnap.app

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.exifinterface.media.ExifInterface
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

data class UiState(
    val loading: Boolean = false,
    val result: CarbResult? = null,
    val error: String? = null,
    val lastPhotoUri: Uri? = null,
    val lastText: String? = null,
    val sessionPhotoUris: List<Uri> = emptyList(),
    val sessionTexts: List<String> = emptyList(),
    val photoCount: Int = 0,
    val historyView: Boolean = false
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = SettingsStore(app)
    private val client = GeminiClient()
    private val historyStore = HistoryStore(app)
    private val historyTranslator = HistoryTranslator()
    private var requestJob: Job? = null
    private var translationJob: Job? = null
    private var currentHistoryId: String? = null
    private var currentHistoryViewId: String? = null
    private var stateBeforeRequest: UiState? = null
    private var historyIdBeforeRequest: String? = null

    var state by mutableStateOf(UiState())
        private set

    var history by mutableStateOf(historyStore.load())
        private set

    var historyTranslating by mutableStateOf(false)
        private set

    var historyTranslationFailed by mutableStateOf(false)
        private set

    private var translationTarget: Language? = null

    val apiKey: String get() = settings.apiKey()

    var appLanguage by mutableStateOf(settings.appLanguage)
        private set

    val language: Language get() = appLanguage.resolve()

    fun hasApiKey(): Boolean = settings.apiKey().isNotBlank()

    fun setLanguage(value: AppLanguage) {
        appLanguage = value
        settings.appLanguage = value
        state = state.copy(error = null)
        translateHistoryIfNeeded()
    }

    fun saveApiKey(key: String) {
        settings.setApiKey(key)
        if (state.lastText == null && state.lastPhotoUri == null) {
            state = state.copy(error = null)
        }
        translateHistoryIfNeeded()
    }

    fun analyze(uri: Uri, append: Boolean = false) {
        if (state.loading) return
        val canAppend = append &&
            (state.sessionPhotoUris.isNotEmpty() || state.sessionTexts.isNotEmpty())
        if (!canAppend) {
            currentHistoryId = UUID.randomUUID().toString()
        }
        val photos = if (canAppend) state.sessionPhotoUris + uri else listOf(uri)
        val texts = if (canAppend) state.sessionTexts else emptyList()
        analyzeSession(photos, texts)
    }

    fun analyzeText(text: String, append: Boolean = false) {
        if (state.loading || text.isBlank()) return
        val clean = text.trim()
        val canAppend = append &&
            (state.sessionPhotoUris.isNotEmpty() || state.sessionTexts.isNotEmpty())
        if (!canAppend) {
            currentHistoryId = UUID.randomUUID().toString()
        }
        val photos = if (canAppend) state.sessionPhotoUris else emptyList()
        val texts = if (canAppend) state.sessionTexts + clean else listOf(clean)
        analyzeSession(photos, texts)
    }

    private fun analyzeSession(photos: List<Uri>, texts: List<String>) {
        if (state.loading || (photos.isEmpty() && texts.isEmpty())) return

        val key = settings.apiKey()
        if (key.isBlank()) {
            state = state.copy(error = stringsFor(language).apiKeyMissing)
            return
        }
        val model = SettingsStore.MODEL

        startRequest(photos = photos, texts = texts) {
            val maxSide = if (photos.size > 1) 896 else 1024
            val images = photos.map { prepareImage(it, maxSide) }
            client.analyze(key, model, images, texts, language)
        }
    }

    private fun startRequest(
        photos: List<Uri>,
        texts: List<String>,
        block: suspend () -> CarbResult
    ) {
        val joinedText = texts.joinToString("\n").ifBlank { null }
        val requestLanguage = language
        currentHistoryViewId = null
        if (state.result != null) {
            stateBeforeRequest = state
            historyIdBeforeRequest = currentHistoryId
        }
        state = state.copy(
            loading = true,
            error = null,
            result = null,
            lastPhotoUri = photos.lastOrNull(),
            lastText = texts.lastOrNull(),
            sessionPhotoUris = photos,
            sessionTexts = texts,
            photoCount = photos.size,
            historyView = false
        )

        requestJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) { block() }
                state = state.copy(loading = false, result = result)
                stateBeforeRequest = null
                historyIdBeforeRequest = null
                recordHistory(result, photos.size, joinedText, requestLanguage)
            } catch (e: CancellationException) {
                throw e
            } catch (e: GeminiException) {
                state = state.copy(
                    loading = false,
                    error = e.localizedMessage(stringsFor(language))
                )
            } catch (e: Exception) {
                state = state.copy(
                    loading = false,
                    error = stringsFor(language).genericError
                )
            } finally {
                requestJob = null
            }
        }
    }

    fun cancel() {
        requestJob?.cancel()
        requestJob = null
        currentHistoryId = historyIdBeforeRequest
        historyIdBeforeRequest = null
        state = stateBeforeRequest ?: UiState()
        stateBeforeRequest = null
    }

    fun reset() {
        requestJob?.cancel()
        requestJob = null
        currentHistoryId = null
        currentHistoryViewId = null
        stateBeforeRequest = null
        historyIdBeforeRequest = null
        state = UiState()
    }

    fun retry() {
        analyzeSession(state.sessionPhotoUris, state.sessionTexts)
    }

    fun updateItem(index: Int, name: String, grams: Double) {
        val current = state.result ?: return
        val item = current.items.getOrNull(index) ?: return
        if (grams <= 0.0) return
        val updated = item.copy(
            name = name.trim().ifBlank { item.name },
            grams = grams,
            carbsG = item.carbsPer100g * grams / 100.0
        )
        val items = current.items.toMutableList().also { it[index] = updated }
        applyResultEdit(current, items)
    }

    fun deleteItem(index: Int) {
        val current = state.result ?: return
        if (index !in current.items.indices) return
        val items = current.items.filterIndexed { itemIndex, _ -> itemIndex != index }
        applyResultEdit(current, items)
    }

    fun addItem(name: String, grams: Double, carbsPer100g: Double) {
        val current = state.result ?: return
        if (name.isBlank() || grams <= 0.0 || carbsPer100g < 0.0) return
        val item = CarbItem(
            name = name.trim(),
            grams = grams,
            carbsG = carbsPer100g * grams / 100.0
        )
        applyResultEdit(current, current.items + item)
    }

    private fun applyResultEdit(current: CarbResult, items: List<CarbItem>) {
        val total = items.sumOf { it.carbsG }
        val ratio = if (current.totalCarbsG > 0.0) total / current.totalCarbsG else 0.0
        val edited = current.copy(
            items = items,
            totalCarbsG = total,
            rangeMinG = if (ratio > 0.0) current.rangeMinG * ratio else 0.0,
            rangeMaxG = if (ratio > 0.0) current.rangeMaxG * ratio else 0.0,
            confidence = if (items.isEmpty()) "low" else current.confidence
        )
        state = state.copy(result = edited)

        val historyId = if (state.historyView) currentHistoryViewId else currentHistoryId
        if (historyId == null) return
        val updated = history.map { entry ->
            if (entry.id != historyId) {
                entry
            } else {
                entry.copy(
                    result = edited,
                    language = language.code,
                    originalResult = edited,
                    originalLanguage = language.code,
                    translations = emptyMap()
                )
            }
        }
        if (updated != history) {
            history = updated
            historyStore.save(updated)
        }
    }

    fun repeatHistory() {
        val id = currentHistoryViewId ?: return
        val entry = history.firstOrNull { it.id == id } ?: return
        repeatHistory(entry)
    }

    fun repeatHistory(entry: HistoryEntry) {
        val (displayResult, resultLanguage) = entry.resultFor(language)
        currentHistoryId = UUID.randomUUID().toString()
        currentHistoryViewId = null
        state = UiState(result = displayResult, photoCount = 0, historyView = false)
        recordHistory(displayResult, 0, entry.text, resultLanguage)
    }

    fun deleteHistory(id: String) {
        history = history.filterNot { it.id == id }
        historyStore.save(history)
        if (currentHistoryId == id) currentHistoryId = null
        if (currentHistoryViewId == id) {
            currentHistoryViewId = null
            state = UiState()
        }
    }

    fun clearHistory() {
        translationJob?.cancel()
        translationJob = null
        translationTarget = null
        historyTranslating = false
        historyTranslationFailed = false
        history = emptyList()
        historyStore.save(emptyList())
    }

    fun openHistory(entry: HistoryEntry) {
        requestJob?.cancel()
        requestJob = null
        currentHistoryId = null
        currentHistoryViewId = entry.id
        stateBeforeRequest = null
        historyIdBeforeRequest = null
        state = UiState(
            result = entry.result,
            photoCount = entry.photoCount,
            historyView = true
        )
        translateHistoryIfNeeded()
    }

    fun translateHistoryIfNeeded() {
        val key = settings.apiKey()
        if (key.isBlank()) return

        val target = language
        val normalized = history.map { entry ->
            val cached = entry.translations[target.code]
            val restored = when {
                entry.originalResult != null &&
                    entry.originalLanguage == target.code &&
                    entry.language != target.code ->
                    entry.copy(result = entry.originalResult, language = target.code)
                cached != null && entry.language != target.code ->
                    entry.copy(result = cached, language = target.code)
                else -> entry
            }
            if (!restored.hasTranslatableContent() && restored.effectiveLanguage() != target.code) {
                restored.copy(language = target.code)
            } else {
                restored
            }
        }
        if (normalized != history) {
            history = normalized
            historyStore.save(normalized)
        }

        val pending = normalized.filter {
            it.hasTranslatableContent() && it.effectiveLanguage() != target.code
        }
        if (pending.isEmpty()) {
            translationJob?.cancel()
            translationJob = null
            translationTarget = null
            historyTranslating = false
            historyTranslationFailed = false
            return
        }
        if (historyTranslating && translationTarget == target) return

        translationJob?.cancel()
        translationJob = null
        translationTarget = target
        historyTranslating = true
        historyTranslationFailed = false

        translationJob = viewModelScope.launch {
            try {
                val translated = mutableListOf<HistoryTranslationOutput>()
                pending.groupBy { it.sourceLanguage() }.forEach { (sourceCode, entries) ->
                    val source = languageFromCode(sourceCode)
                    if (source == target) return@forEach
                    val input = entries.map { entry ->
                        val sourceResult = entry.sourceResult()
                        HistoryTranslationInput(
                            id = entry.id,
                            names = sourceResult.items.map { it.name },
                            note = sourceResult.note
                        )
                    }
                    translated += withContext(Dispatchers.IO) {
                        historyTranslator.translate(
                            apiKey = key,
                            model = SettingsStore.MODEL,
                            entries = input,
                            from = source,
                            to = target
                        )
                    }
                }
                if (language != target) return@launch
                historyTranslationFailed = !applyHistoryTranslations(translated, target)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (language == target) {
                    historyTranslationFailed = true
                }
            } finally {
                if (language == target) {
                    historyTranslating = false
                }
            }
        }
    }

    private fun applyHistoryTranslations(
        outputs: List<HistoryTranslationOutput>,
        target: Language
    ): Boolean {
        if (outputs.isEmpty()) return false
        val byId = outputs.associateBy { it.id }
        var changed = false

        val updated = history.map { entry ->
            if (entry.language == target.code) return@map entry
            val output = byId[entry.id] ?: return@map entry
            val sourceResult = entry.sourceResult()
            val sourceLanguage = entry.sourceLanguage()
            val items = sourceResult.items
            if (output.names.size != items.size) return@map entry
            if (sourceResult.note.isNotBlank() && output.note.isBlank()) return@map entry
            if (output.names.indices.any { index ->
                    output.names[index].isBlank() && items[index].name.isNotBlank()
                }
            ) {
                return@map entry
            }

            changed = true
            val translatedResult = sourceResult.copy(
                items = items.mapIndexed { index, item ->
                    item.copy(name = output.names[index].ifBlank { item.name })
                },
                note = output.note.ifBlank { sourceResult.note }
            )
            entry.copy(
                language = target.code,
                originalResult = entry.originalResult ?: sourceResult,
                originalLanguage = entry.originalLanguage.ifBlank { sourceLanguage },
                result = translatedResult,
                translations = entry.translations + (target.code to translatedResult)
            )
        }

        if (changed) {
            history = updated
            historyStore.save(updated)
            val activeId = if (state.historyView) currentHistoryViewId else currentHistoryId
            if (activeId != null) {
                updated.firstOrNull { it.id == activeId }?.let { entry ->
                    state = state.copy(result = entry.result, photoCount = entry.photoCount)
                }
            }
        }

        return history.none {
            it.hasTranslatableContent() && it.effectiveLanguage() != target.code
        }
    }

    private fun recordHistory(
        result: CarbResult,
        photoCount: Int,
        text: String?,
        recordedLanguage: Language
    ) {
        val id = currentHistoryId ?: UUID.randomUUID().toString().also {
            currentHistoryId = it
        }
        val entry = HistoryEntry(
            id = id,
            createdAt = System.currentTimeMillis(),
            result = result,
            photoCount = photoCount,
            text = text,
            language = recordedLanguage.code
        )
        history = (listOf(entry) + history.filterNot { it.id == id })
            .take(HistoryStore.MAX_ENTRIES)
        historyStore.save(history)
        if (recordedLanguage != language) {
            translateHistoryIfNeeded()
        }
    }

    @Suppress("DEPRECATION")
    private fun prepareImage(uri: Uri, maxSide: Int = 1024): String {
        val context = getApplication<Application>()

        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw GeminiException(GeminiError.IMAGE_OPEN)

        val orientation = runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)

        val sample = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
        val options = BitmapFactory.Options().apply { inSampleSize = sample }

        var bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
            ?: throw GeminiException(GeminiError.IMAGE_READ)

        bitmap = rotate(bitmap, orientation)
        bitmap = scaleDown(bitmap, maxSide)

        val out = ByteArrayOutputStream()
        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            Bitmap.CompressFormat.WEBP
        }
        bitmap.compress(format, 72, out)

        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun sampleSize(width: Int, height: Int, target: Int): Int {
        if (width <= 0 || height <= 0) return 1
        var sample = 1
        while (max(width, height) / sample > target) {
            sample *= 2
        }
        return sample
    }

    private fun rotate(bitmap: Bitmap, orientation: Int): Bitmap {
        val degrees = when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
        if (degrees == 0f) return bitmap

        val matrix = Matrix().apply { postRotate(degrees) }
        val rotated = Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
        if (rotated !== bitmap) bitmap.recycle()
        return rotated
    }

    private fun scaleDown(bitmap: Bitmap, maxSide: Int): Bitmap {
        val longest = max(bitmap.width, bitmap.height)
        if (longest <= maxSide) return bitmap

        val ratio = maxSide.toFloat() / longest
        val scaled = Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).roundToInt().coerceAtLeast(1),
            (bitmap.height * ratio).roundToInt().coerceAtLeast(1),
            true
        )
        if (scaled !== bitmap) bitmap.recycle()
        return scaled
    }
}
