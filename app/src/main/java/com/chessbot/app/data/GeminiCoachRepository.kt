package com.chessbot.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class GeminiCoachRepository(
    private val apiKeyStore: ApiKeyStore,
    private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(45, TimeUnit.SECONDS).build()
) {
    suspend fun explainPosition(fen: String, question: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = apiKeyStore.read()?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Add your Gemini API key in Settings first.")
                val prompt = """
                    You are ChessBot, a patient chess tutor.
                    This request is for a training/analysis environment, not a live rated game.
                    Explain the position and answer the learner clearly.
                    FEN: $fen
                    Learner question: $question
                    Do not invent legal moves. If the position is uncertain, say so.
                """.trimIndent()
                val body = JSONObject().put("contents", JSONArray().put(
                    JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))
                )).toString().toRequestBody("application/json; charset=utf-8".toMediaType())
                val request = Request.Builder()
                    .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent")
                    .header("x-goog-api-key", key).post(body).build()
                client.newCall(request).execute().use { response ->
                    val responseText = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val message = runCatching {
                            JSONObject(responseText).getJSONObject("error").optString("message")
                        }.getOrNull().orEmpty()
                        throw IOException(
                            "Gemini request failed (HTTP ${response.code}): " +
                                (message.ifBlank { response.message })
                        )
                    }
                    val json = JSONObject(responseText)
                    json.optJSONArray("candidates")?.optJSONObject(0)
                        ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                        ?.optString("text")?.takeIf { it.isNotBlank() }
                        ?: throw IOException("Gemini returned an empty answer. Check API key and model access.")
                }
            }
        }
}
