package com.carbsnap.app

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.add
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

data class HistoryTranslationInput(
    val id: String,
    val names: List<String>,
    val note: String
)

data class HistoryTranslationOutput(
    val id: String,
    val names: List<String>,
    val note: String
)

@Serializable
private data class TranslationEntryDto(
    @SerialName("id") val id: String = "",
    @SerialName("n") val names: List<String> = emptyList(),
    @SerialName("nt") val note: String = ""
)

@Serializable
private data class TranslationResponseDto(
    @SerialName("e") val entries: List<TranslationEntryDto> = emptyList()
)

class HistoryTranslator {

    private val http = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .build()

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    fun translate(
        apiKey: String,
        model: String,
        entries: List<HistoryTranslationInput>,
        from: Language,
        to: Language
    ): List<HistoryTranslationOutput> {
        val input = buildJsonArray {
            entries.forEach { entry ->
                addJsonObject {
                    put("id", entry.id)
                    putJsonArray("n") {
                        entry.names.forEach { add(it) }
                    }
                    put("nt", entry.note)
                }
            }
        }
        val prompt = """
            Translate food names and short notes from ${from.englishName} to ${to.englishName}.
            Keep brand names, numbers, and meaning. Do not add, remove, or reorder items.
            Each entry's "n" array must have the same number of names in the same order as the input.
            Always include "nt" when the input has a note.
            Return strict JSON by the schema.

            Entries:
            $input
        """.trimIndent()

        val payload = buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    putJsonArray("parts") {
                        addJsonObject {
                            put("text", prompt)
                        }
                    }
                }
            }
            put("generationConfig", buildJsonObject {
                put("responseMimeType", "application/json")
                put("responseSchema", schema)
                put("temperature", 0.0)
                put("maxOutputTokens", 4096)
                putJsonObject("thinkingConfig") {
                    put("thinkingLevel", "low")
                }
            })
        }

        val request = Request.Builder()
            .url("$BASE_URL/v1beta/models/${nativeModel(model)}:generateContent")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        val response = try {
            http.newCall(request).execute()
        } catch (e: IOException) {
            throw GeminiException(GeminiError.NETWORK, cause = e)
        }

        response.use { result ->
            val body = result.body?.string().orEmpty()
            if (!result.isSuccessful) {
                throw GeminiException(errorKind(result.code), result.code)
            }

            val root = runCatching { json.parseToJsonElement(body).jsonObject }
                .getOrElse { throw GeminiException(GeminiError.UNEXPECTED_RESPONSE) }

            val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?: throw GeminiException(GeminiError.NO_CANDIDATE)

            val finishReason = candidate["finishReason"]?.jsonPrimitive?.contentOrNull
            if (finishReason == "SAFETY" || finishReason == "BLOCKED" || finishReason == "RECITATION") {
                throw GeminiException(GeminiError.SAFETY)
            }

            val text = candidate["content"]?.jsonObject?.get("parts")?.jsonArray
                ?.mapNotNull { part -> part.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                ?.joinToString("")
                ?.trim()
                .orEmpty()

            if (text.isEmpty()) {
                if (finishReason == "MAX_TOKENS") {
                    throw GeminiException(GeminiError.MAX_TOKENS)
                }
                throw GeminiException(GeminiError.EMPTY_TEXT)
            }

            val parsed = runCatching {
                json.decodeFromString<TranslationResponseDto>(extractJson(text))
            }.getOrElse {
                throw GeminiException(GeminiError.PARSE)
            }

            return parsed.entries.map {
                HistoryTranslationOutput(
                    id = it.id,
                    names = it.names,
                    note = it.note
                )
            }
        }
    }

    private fun errorKind(code: Int): GeminiError = when (code) {
        400 -> GeminiError.BAD_REQUEST
        401, 403 -> GeminiError.AUTH
        402 -> GeminiError.PAYMENT
        404 -> GeminiError.NOT_FOUND
        429 -> GeminiError.RATE_LIMIT
        in 500..599 -> GeminiError.SERVER
        else -> GeminiError.UNKNOWN
    }

    private fun nativeModel(model: String): String = model.trim().removePrefix("google/")

    private fun extractJson(raw: String): String {
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        return if (start >= 0 && end > start) raw.substring(start, end + 1) else raw
    }

    private companion object {
        const val BASE_URL = "https://api.proxyapi.ru"
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()

        val schema = buildJsonObject {
            put("type", "OBJECT")
            putJsonObject("properties") {
                putJsonObject("e") {
                    put("type", "ARRAY")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            putJsonObject("id") {
                                put("type", "STRING")
                            }
                            putJsonObject("n") {
                                put("type", "ARRAY")
                                putJsonObject("items") {
                                    put("type", "STRING")
                                }
                            }
                            putJsonObject("nt") {
                                put("type", "STRING")
                            }
                        }
                        putJsonArray("required") {
                            add("id")
                            add("n")
                        }
                    }
                }
            }
            putJsonArray("required") {
                add("e")
            }
        }
    }
}
