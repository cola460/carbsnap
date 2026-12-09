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
    private var requestJob: Job? = null
    private var currentHistoryId: String? = null
    private var stateBeforeRequest: UiState? = null
    private var historyIdBeforeRequest: String? = null

    var state by mutableStateOf(UiState())
        private set

    var history by mutableStateOf(historyStore.load())
        private set

    val apiKey: String get() = settings.apiKey()

    var appLanguage by mutableStateOf(settings.appLanguage)
        private set

    val language: Language get() = appLanguage.resolve()

    fun hasApiKey(): Boolean = settings.apiKey().isNotBlank()

    fun setLanguage(value: AppLanguage) {
        appLanguage = value
        settings.appLanguage = value
        state = state.copy(error = null)
    }

    fun saveApiKey(key: String) {
        settings.setApiKey(key)
        if (state.lastText == null && state.lastPhotoUri == null) {
            state = state.copy(error = null)
        }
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
                recordHistory(result, photos.size, joinedText)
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
        stateBeforeRequest = null
        historyIdBeforeRequest = null
        state = UiState()
    }

    fun retry() {
        analyzeSession(state.sessionPhotoUris, state.sessionTexts)
    }

    fun clearHistory() {
        history = emptyList()
        historyStore.save(emptyList())
    }

    fun openHistory(entry: HistoryEntry) {
        requestJob?.cancel()
        requestJob = null
        currentHistoryId = null
        stateBeforeRequest = null
        historyIdBeforeRequest = null
        state = UiState(
            result = entry.result,
            photoCount = entry.photoCount,
            historyView = true
        )
    }

    private fun recordHistory(result: CarbResult, photoCount: Int, text: String?) {
        val id = currentHistoryId ?: UUID.randomUUID().toString().also {
            currentHistoryId = it
        }
        val entry = HistoryEntry(
            id = id,
            createdAt = System.currentTimeMillis(),
            result = result,
            photoCount = photoCount,
            text = text
        )
        history = (listOf(entry) + history.filterNot { it.id == id })
            .take(HistoryStore.MAX_ENTRIES)
        historyStore.save(history)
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
