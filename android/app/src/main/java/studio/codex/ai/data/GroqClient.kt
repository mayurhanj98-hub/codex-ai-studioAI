package studio.codex.ai.data

import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Groq client. Model list runtime par fetch hoti hai, kyunki Groq
 * apne model IDs badalta rehta hai — hardcoded ID ek din 404 de deti hai.
 */
object GroqClient {

    private const val BASE = "https://api.groq.com/openai/v1"

    // Ye models chat ke liye nahi hain — list se hata dete hain.
    private val EXCLUDE = listOf("whisper", "tts", "prompt-guard", "orpheus", "safeguard")

    fun listModels(apiKey: String): Result<List<String>> = runCatching {
        val (code, body) = request("$BASE/models", "GET", apiKey, null)
        if (code !in 200..299) error(cleanError(code, body))

        val data = JSONObject(body).optJSONArray("data") ?: JSONArray()
        val ids = mutableListOf<String>()
        for (i in 0 until data.length()) {
            val id = data.optJSONObject(i)?.optString("id").orEmpty()
            if (id.isNotEmpty() && EXCLUDE.none { id.contains(it) }) ids.add(id)
        }
        if (ids.isEmpty()) error("Is key par koi chat model nahi mila")
        ids.sorted()
    }

    fun ask(apiKey: String, model: String, system: String, question: String): Result<String> = runCatching {
        val payload = JSONObject().apply {
            put("model", model)
            put("temperature", 0.2)
            put("max_tokens", 1024)
            put(
                "messages",
                JSONArray().apply {
                    put(JSONObject().put("role", "system").put("content", system))
                    put(JSONObject().put("role", "user").put("content", question))
                }
            )
        }

        val (code, body) = request("$BASE/chat/completions", "POST", apiKey, payload.toString())
        if (code !in 200..299) error(cleanError(code, body))

        val content = JSONObject(body)
            .getJSONArray("choices")
            .getJSONObject(0)
            .getJSONObject("message")
            .optString("content")

        if (content.isBlank()) error("Model ne khali jawab diya")
        content
    }

    private fun request(
        url: String,
        method: String,
        apiKey: String,
        body: String?,
    ): Pair<Int, String> {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 20_000
            readTimeout = 60_000
            setRequestProperty("Authorization", "Bearer $apiKey")
            setRequestProperty("Content-Type", "application/json")
            if (body != null) doOutput = true
        }
        return try {
            if (body != null) conn.outputStream.use { it.write(body.toByteArray()) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            code to text
        } finally {
            conn.disconnect()
        }
    }

    private fun cleanError(code: Int, body: String): String {
        val message = runCatching {
            JSONObject(body).getJSONObject("error").optString("message")
        }.getOrNull().orEmpty()

        return when {
            code == 401 -> "API key galat hai. Settings me dobara daalo."
            message.contains("does not exist") || message.contains("model_not_found") ->
                "Ye model is key par available nahi hai. Settings me 'Models fetch karo' dabao."
            message.contains("rate limit") || code == 429 ->
                "Rate limit lag gaya. Thodi der baad try karo."
            message.isNotBlank() -> "Groq: ${message.take(160)}"
            else -> "Groq error $code"
        }
    }
}
