package com.example.ai

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import com.example.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

private const val GEMINI_BASE_URL = "https://generativelanguage.googleapis.com/v1beta/models"
private const val PLACEHOLDER_KEY = "YOUR_GEMINI_API_KEY"

const val GEMINI_CHAT_PRIMARY_MODEL = "gemini-3.5-flash-lite"
const val GEMINI_CHAT_FALLBACK_MODEL = "gemini-2.5-flash"
const val GEMINI_IMAGE_PRIMARY_MODEL = "gemini-2.5-flash-image"
const val GEMINI_IMAGE_FALLBACK_MODEL = "gemini-2.0-flash-exp-image-generation"

data class GeminiTurn(
    val role: String,
    val text: String,
    val imageBitmap: Bitmap? = null
)

class GeminiApiException(
    val httpCode: Int,
    override val message: String
) : IOException(message)

object GeminiDirectClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
            .build()
    }

    fun getConfiguredApiKey(): String {
        val raw = BuildConfig.GEMINI_API_KEY.trim()
        if (raw.isEmpty() || raw.equals(PLACEHOLDER_KEY, ignoreCase = true)) {
            return ""
        }
        return raw
    }

    fun hasConfiguredApiKey(): Boolean = getConfiguredApiKey().isNotEmpty()

    fun streamChat(
        modelName: String,
        systemInstruction: String,
        history: List<GeminiTurn>,
        temperature: Double = 0.4
    ): Flow<String> = flow {
        val apiKey = getConfiguredApiKey()
        if (apiKey.isEmpty()) {
            throw GeminiApiException(401, "GEMINI_API_KEY is not configured.")
        }

        val payload = JSONObject().apply {
            if (systemInstruction.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            put("contents", buildContentsArray(history))
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", temperature)
                    when {
                        modelName.startsWith("gemini-3") -> {
                            put("thinkingConfig", JSONObject().put("thinkingLevel", "LOW"))
                        }
                        modelName.startsWith("gemini-2.5-flash") -> {
                            put("thinkingConfig", JSONObject().put("thinkingBudget", 512))
                        }
                    }
                }
            )
        }

        val url = "$GEMINI_BASE_URL/$modelName:streamGenerateContent?alt=sse"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body
            if (!response.isSuccessful) {
                val errBody = body?.string().orEmpty()
                throw GeminiApiException(
                    response.code,
                    extractErrorMessage(errBody, response.code)
                )
            }
            if (body == null) {
                throw GeminiApiException(500, "Empty response stream from Gemini API.")
            }

            val reader = body.charStream().buffered()
            val eventBuffer = StringBuilder()

            while (true) {
                currentCoroutineContext().ensureActive()
                val line = reader.readLine() ?: break
                if (line.startsWith("data:")) {
                    val dataPart = line.removePrefix("data:").trim()
                    if (dataPart.isNotEmpty() && dataPart != "[DONE]") {
                        if (eventBuffer.isNotEmpty() &&
                            eventBuffer.trimEnd().endsWith("}") &&
                            dataPart.startsWith("{")
                        ) {
                            val chunkText = extractTextFromResponseJson(eventBuffer.toString())
                            eventBuffer.clear()
                            if (chunkText.isNotEmpty()) {
                                emit(chunkText)
                            }
                        }
                        if (eventBuffer.isNotEmpty()) eventBuffer.append('\n')
                        eventBuffer.append(dataPart)
                    }
                } else if (line.isBlank() && eventBuffer.isNotEmpty()) {
                    val chunkText = extractTextFromResponseJson(eventBuffer.toString())
                    eventBuffer.clear()
                    if (chunkText.isNotEmpty()) {
                        emit(chunkText)
                    }
                }
            }

            if (eventBuffer.isNotEmpty()) {
                val chunkText = extractTextFromResponseJson(eventBuffer.toString())
                if (chunkText.isNotEmpty()) {
                    emit(chunkText)
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    suspend fun generateQuizJson(
        modelName: String,
        systemInstruction: String,
        prompt: String
    ): String = withContext(Dispatchers.IO) {
        val apiKey = getConfiguredApiKey()
        if (apiKey.isEmpty()) {
            throw GeminiApiException(401, "GEMINI_API_KEY is not configured.")
        }

        val questionSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("question", JSONObject().put("type", "STRING"))
                    put(
                        "options",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", JSONObject().put("type", "STRING"))
                        }
                    )
                    put("correctIndex", JSONObject().put("type", "INTEGER"))
                    put("explanation", JSONObject().put("type", "STRING"))
                }
            )
            put("required", JSONArray(listOf("question", "options", "correctIndex", "explanation")))
        }

        val rootSchema = JSONObject().apply {
            put("type", "OBJECT")
            put(
                "properties",
                JSONObject().apply {
                    put("quizTitle", JSONObject().put("type", "STRING"))
                    put(
                        "questions",
                        JSONObject().apply {
                            put("type", "ARRAY")
                            put("items", questionSchema)
                        }
                    )
                }
            )
            put("required", JSONArray(listOf("quizTitle", "questions")))
        }

        val payload = JSONObject().apply {
            if (systemInstruction.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", systemInstruction))
                    )
                )
            }
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().apply {
                    put("temperature", 0.2)
                    put("maxOutputTokens", 4096)
                    put("responseMimeType", "application/json")
                    put("responseSchema", rootSchema)
                    when {
                        modelName.startsWith("gemini-3") -> {
                            put("thinkingConfig", JSONObject().put("thinkingLevel", "MINIMAL"))
                        }
                        modelName.startsWith("gemini-2.5-flash") -> {
                            put("thinkingConfig", JSONObject().put("thinkingBudget", 256))
                        }
                    }
                }
            )
        }

        val url = "$GEMINI_BASE_URL/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw GeminiApiException(response.code, extractErrorMessage(raw, response.code))
            }
            val text = extractTextFromResponseJson(raw)
            if (text.isBlank()) {
                throw GeminiApiException(500, "Empty quiz response from Gemini API.")
            }
            text
        }
    }

    suspend fun generateImage(
        modelName: String,
        prompt: String
    ): Bitmap? = withContext(Dispatchers.IO) {
        val apiKey = getConfiguredApiKey()
        if (apiKey.isEmpty()) {
            throw GeminiApiException(401, "GEMINI_API_KEY is not configured.")
        }

        val payload = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                    }
                )
            )
            put(
                "generationConfig",
                JSONObject().put("responseModalities", JSONArray(listOf("IMAGE", "TEXT")))
            )
        }

        val url = "$GEMINI_BASE_URL/$modelName:generateContent"
        val request = Request.Builder()
            .url(url)
            .addHeader("x-goog-api-key", apiKey)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .build()

        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw GeminiApiException(response.code, extractErrorMessage(raw, response.code))
            }
            extractBitmapFromResponseJson(raw)
        }
    }

    private fun buildContentsArray(history: List<GeminiTurn>): JSONArray {
        val contents = JSONArray()
        for (turn in history) {
            val parts = JSONArray()
            if (turn.imageBitmap != null) {
                val base64Img = bitmapToBase64Jpeg(turn.imageBitmap)
                parts.put(
                    JSONObject().put(
                        "inlineData",
                        JSONObject().apply {
                            put("mimeType", "image/jpeg")
                            put("data", base64Img)
                        }
                    )
                )
            }
            if (turn.text.isNotBlank()) {
                parts.put(JSONObject().put("text", turn.text))
            }
            contents.put(
                JSONObject().apply {
                    put("role", turn.role)
                    put("parts", parts)
                }
            )
        }
        return contents
    }

    private fun bitmapToBase64Jpeg(bitmap: Bitmap): String {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }

    private fun extractTextFromResponseJson(rawJson: String): String {
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return ""
            val first = candidates.optJSONObject(0) ?: return ""
            val content = first.optJSONObject("content") ?: return ""
            val parts = content.optJSONArray("parts") ?: return ""
            val sb = StringBuilder()
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                if (part.optBoolean("thought", false)) continue
                val text = part.optString("text", "")
                if (text.isNotEmpty()) sb.append(text)
            }
            sb.toString()
        } catch (_: Exception) {
            ""
        }
    }

    private fun extractBitmapFromResponseJson(rawJson: String): Bitmap? {
        return try {
            val root = JSONObject(rawJson)
            val candidates = root.optJSONArray("candidates") ?: return null
            val first = candidates.optJSONObject(0) ?: return null
            val content = first.optJSONObject("content") ?: return null
            val parts = content.optJSONArray("parts") ?: return null
            for (i in 0 until parts.length()) {
                val part = parts.optJSONObject(i) ?: continue
                val inlineData = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data") ?: continue
                val base64Data = inlineData.optString("data", "")
                if (base64Data.isNotBlank()) {
                    val bytes = Base64.decode(base64Data, Base64.DEFAULT)
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                    if (decoded != null) return decoded
                }
            }
            null
        } catch (_: Exception) {
            null
        }
    }

    private fun extractErrorMessage(rawBody: String, httpCode: Int): String {
        return try {
            val obj = JSONObject(rawBody)
            val msg = obj.optJSONObject("error")?.optString("message").orEmpty()
            if (msg.isNotBlank()) msg else "Gemini API error ($httpCode)"
        } catch (_: Exception) {
            "Gemini API error ($httpCode)"
        }
    }
}
