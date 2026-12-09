@file:OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)

package com.carbsnap.app

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.*
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Serializable
data class CarbItem(
    @SerialName("n") @JsonNames("name") val name: String = "",
    @SerialName("g") @JsonNames("grams") val grams: Double = 0.0,
    @SerialName("c") @JsonNames("carbs_g") val carbsG: Double = 0.0
) {
    val carbsPer100g: Double
        get() = if (grams > 0.0) carbsG / grams * 100.0 else 0.0
}

@Serializable
data class CarbResult(
    @SerialName("i") @JsonNames("items") val items: List<CarbItem> = emptyList(),
    @SerialName("t") @JsonNames("total_carbs_g") val totalCarbsG: Double = 0.0,
    @SerialName("a") @JsonNames("range_min_g") val rangeMinG: Double = 0.0,
    @SerialName("b") @JsonNames("range_max_g") val rangeMaxG: Double = 0.0,
    @SerialName("f") @JsonNames("confidence") val confidence: String = "medium",
    @SerialName("nt") @JsonNames("note") val note: String = ""
) {
    val confidenceRu: String
        get() = when (confidence.lowercase()) {
            "high" -> "высокая"
            "low" -> "низкая"
            else -> "средняя"
        }
}

class GeminiException(message: String) : Exception(message)

class GeminiClient {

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

    suspend fun analyze(
        apiKey: String,
        model: String,
        imageBase64List: List<String>,
        descriptions: List<String> = emptyList()
    ): CarbResult {
        val payload = buildJsonObject {
            putJsonArray("contents") {
                addJsonObject {
                    putJsonArray("parts") {
                        addJsonObject {
                            put("text", prompt(descriptions, imageBase64List.isNotEmpty()))
                        }
                        imageBase64List.forEach { imageBase64 ->
                            addJsonObject {
                                putJsonObject("inline_data") {
                                    put("mime_type", "image/webp")
                                    put("data", imageBase64)
                                }
                            }
                        }
                    }
                }
            }
            put("generationConfig", generationConfig())
        }
        return send(apiKey, model, payload)
    }

    private suspend fun send(
        apiKey: String,
        model: String,
        payload: JsonObject
    ): CarbResult {
        val request = Request.Builder()
            .url("$BASE_URL/v1beta/models/${nativeModel(model)}:generateContent")
            .addHeader("x-goog-api-key", apiKey.trim())
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()

        val response = execute(request)

        response.use { result ->
            val body = result.body?.string().orEmpty()

            if (!result.isSuccessful) {
                throw GeminiException(errorText(result.code))
            }

            val root = runCatching { json.parseToJsonElement(body).jsonObject }
                .getOrElse {
                    throw GeminiException("Сервер вернул неожиданный ответ. Попробуй ещё раз.")
                }

            val candidate = root["candidates"]?.jsonArray?.firstOrNull()?.jsonObject
                ?: throw GeminiException("Модель ничего не вернула. Попробуй ещё раз.")

            val finishReason = candidate["finishReason"]?.jsonPrimitive?.contentOrNull
            if (finishReason == "SAFETY" || finishReason == "BLOCKED" || finishReason == "RECITATION") {
                throw GeminiException("Модель отказалась обрабатывать этот запрос. Попробуй другой вариант.")
            }

            val text = candidate["content"]?.jsonObject?.get("parts")?.jsonArray
                ?.mapNotNull { part -> part.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
                ?.joinToString("")
                ?.trim()
                .orEmpty()

            if (text.isEmpty()) {
                throw GeminiException("Модель вернула пустой ответ. Попробуй ещё раз.")
            }

            return runCatching { json.decodeFromString<CarbResult>(extractJson(text)) }
                .getOrElse {
                    if (finishReason == "MAX_TOKENS") {
                        throw GeminiException("Слишком много блюд для одного ответа. Сфотографируй меньше или добавь текстом.")
                    }
                    throw GeminiException("Не смог разобрать ответ модели. Попробуй ещё раз.")
                }
        }
    }

    private fun generationConfig(): JsonObject = buildJsonObject {
        put("responseMimeType", "application/json")
        put("responseSchema", schema)
        put("temperature", 0.0)
        put("maxOutputTokens", 1024)
        putJsonObject("thinkingConfig") {
            put("thinkingLevel", "low")
        }
    }

    private suspend fun execute(request: Request): Response =
        suspendCancellableCoroutine { continuation ->
            val call = http.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) {
                        continuation.resumeWithException(
                            GeminiException("Нет связи с сервером. Проверь интернет и попробуй ещё раз.")
                        )
                    }
                }

                override fun onResponse(call: Call, response: Response) {
                    if (continuation.isActive) {
                        continuation.resume(response)
                    } else {
                        response.close()
                    }
                }
            })
        }

    private fun errorText(code: Int): String = when (code) {
        400 -> "Запрос не подошёл. Попробуй другое фото или описание."
        401, 403 -> "Ключ не подошёл. Проверь ключ в настройках."
        402 -> "Сервис отклонил запрос. Проверь баланс ключа."
        404 -> "Сервис временно недоступен. Попробуй позже."
        429 -> "Слишком много запросов. Подожди минуту."
        in 500..599 -> "Сервер временно недоступен. Попробуй позже."
        else -> "Ошибка $code. Попробуй ещё раз."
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
                putJsonObject("i") {
                    put("type", "ARRAY")
                    put("maxItems", 8)
                    put("description", "Food components")
                    putJsonObject("items") {
                        put("type", "OBJECT")
                        putJsonObject("properties") {
                            putJsonObject("n") {
                                put("type", "STRING")
                                put("description", "Component name in Russian")
                            }
                            putJsonObject("g") {
                                put("type", "NUMBER")
                                put("description", "Estimated weight in grams")
                            }
                            putJsonObject("c") {
                                put("type", "NUMBER")
                                put("description", "Carbohydrates in this portion, grams")
                            }
                        }
                        putJsonArray("required") {
                            add("n")
                            add("g")
                            add("c")
                        }
                    }
                }
                putJsonObject("t") {
                    put("type", "NUMBER")
                    put("description", "Total carbohydrates, grams")
                }
                putJsonObject("a") {
                    put("type", "NUMBER")
                    put("description", "Range minimum, grams")
                }
                putJsonObject("b") {
                    put("type", "NUMBER")
                    put("description", "Range maximum, grams")
                }
                putJsonObject("f") {
                    put("type", "STRING")
                    put("description", "Confidence: low, medium, high")
                    putJsonArray("enum") {
                        add("low")
                        add("medium")
                        add("high")
                    }
                }
                putJsonObject("nt") {
                    put("type", "STRING")
                    put("description", "Short note in Russian; omit if empty")
                }
            }
            putJsonArray("required") {
                add("i")
                add("t")
                add("a")
                add("b")
                add("f")
            }
        }

        val PHOTO_PROMPT = """
            You are a nutritionist. Estimate ONLY carbohydrates from the photos and user descriptions.

            Rules:
            1. The inputs may show one meal from different angles or several different dishes. Treat everything as one meal.
            2. If the same dish, package, or label appears more than once, count it only once.
            3. Break the food into components. Estimate grams using plates, utensils, packaging, and typical portions. Use clean names with a capital letter, fix typos, and include the brand and net weight for packaged food.
            4. If a label or package is visible, read the printed carbs per 100 g and net weight. Label data overrides visual estimates.
            5. If there are many dishes, merge similar ones. Return no more than 8 components.
            6. Sum the carbs of all components into the total field and give a realistic range. Account for weight-estimation error.
            7. Count total carbs as on a label. Do not subtract fiber separately, but mention it in the note if important.
            8. Include hidden carbs from sauces, marinades, drinks, flour, and breading. Do not invent food that is not shown or described.
            9. If there is no food or drink, return zeros, confidence "low", and explain in the note.
            10. confidence: high = label or simple product; medium = normal dish; low = complex mixed dish or partially hidden.
            11. IMPORTANT: Write component names and the note in Russian. Keep the note short. Omit the note if there is nothing important.
            12. Return strict JSON by the schema, with no markdown or extra text.
        """.trimIndent()

        val TEXT_PROMPT = """
            You are a nutritionist. Estimate ONLY carbohydrates from the user's descriptions.

            Rules:
            1. Break the description into components and estimate grams.
            2. Use clean Russian names with a capital letter, fix typos, and include the brand and net weight for packaged food.
            3. Sum the carbs into the total field and give a realistic range.
            4. Include hidden carbs from sauces, drinks, and marinades, but do not invent food.
            5. If the description is not about food or drink, return zeros, confidence "low", and explain in the note.
            6. confidence: high = exact products and grams; medium = normal description; low = little data.
            7. IMPORTANT: Write component names and the note in Russian. Keep the note short. Omit the note if there is nothing important.
            8. Return strict JSON by the schema, with no markdown or extra text.
        """.trimIndent()

        fun prompt(descriptions: List<String>, hasImages: Boolean): String {
            val base = if (hasImages) PHOTO_PROMPT else TEXT_PROMPT
            val cleaned = descriptions.map { it.trim() }.filter { it.isNotEmpty() }
            if (cleaned.isEmpty()) return base
            val block = cleaned.mapIndexed { index, description ->
                "${index + 1}. «$description»"
            }.joinToString("\n")
            return "$base\n\nUser descriptions:\n$block"
        }
    }
}
