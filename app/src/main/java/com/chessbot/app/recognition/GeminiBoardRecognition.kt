package com.chessbot.app.recognition

import android.graphics.Bitmap
import android.util.Base64
import com.chessbot.app.chess.ChessGame
import com.chessbot.app.data.ApiKeyStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Uses Gemini vision to turn a user-approved screenshot into a validated FEN. */
class GeminiBoardRecognition(
    private val keys: ApiKeyStore,
    private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
) {
    suspend fun recognize(bitmap: Bitmap): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val key = keys.read()?.takeIf { it.isNotBlank() } ?: error("Add your Gemini API key in Settings.")
            val bytes = ByteArrayOutputStream().use {
                bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it)
                it.toByteArray()
            }
            val prompt = "Inspect the image for one visible 8x8 chessboard. Return ONLY a valid six-field FEN. " +
                "Use standard FEN notation. If no clear board exists, return INVALID. Do not guess hidden squares."
            val parts = JSONArray()
                .put(JSONObject().put("text", prompt))
                .put(JSONObject().put("inline_data", JSONObject()
                    .put("mime_type", "image/jpeg")
                    .put("data", Base64.encodeToString(bytes, Base64.NO_WRAP))))
            val body = JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", parts)))
                .toString().toRequestBody("application/json; charset=utf-8".toMediaType())
            val request = Request.Builder()
                .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent")
                .header("x-goog-api-key", key).post(body).build()
            client.newCall(request).execute().use { response ->
                val raw = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val message = runCatching {
                        JSONObject(raw).getJSONObject("error").optString("message")
                    }.getOrNull().orEmpty()
                    throw IOException("Gemini vision failed (HTTP ${response.code}): ${message.ifBlank { response.message }}")
                }
                val answer = JSONObject(raw).optJSONArray("candidates")?.optJSONObject(0)
                    ?.optJSONObject("content")?.optJSONArray("parts")?.optJSONObject(0)
                    ?.optString("text")?.trim()?.replace("```", "")?.trim()
                    ?: error("Gemini returned no board description.")
                require(answer != "INVALID" && answer.split(Regex("\\s+")).size == 6) {
                    "Chessboard could not be recognized confidently."
                }
                ChessGame(answer).fen()
            }
        }
    }
}
