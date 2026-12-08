/**
 * Meloflow (C) 2026 AIZULRAMDN27
 * Modified from Metrolist Project (C) 2026, December 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.api

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Terjemahan lirik untuk Meloflow:
 *  - [translateGemini]: Gemini (kunci gratis dari Google AI Studio) dengan prompt lirik bawaan Meloflow.
 *  - [translateGoogleFree]: Google Terjemahan tanpa kunci (endpoint publik gtx), baris per baris.
 */
object MeloflowTranslateService {
    const val PROVIDER_GOOGLE_FREE = "Google Gratis"

    private val client =
        OkHttpClient
            .Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()

    private const val PROMPT =
        "You translate song lyrics into {language}. Translate every line so it reads naturally and could be sung, " +
            "keeping the meaning, the mood and the images. Keep names, places and made-up words as they are. " +
            "Line N of your answer is the translation of line N of the input. Return exactly {count} lines, " +
            "never merge or split lines, and add no notes. Answer only with JSON: {\"lines\": [\"...\"]}."

    suspend fun translateGemini(
        text: String,
        languageName: String,
        apiKey: String,
        baseUrl: String,
        model: String,
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = text.split("\n")
                val count = input.size
                val system = PROMPT.replace("{language}", languageName).replace("{count}", count.toString())
                val body =
                    JSONObject()
                        .put("model", model.ifBlank { "gemini-2.5-flash-lite" }.removePrefix("google/"))
                        .put("temperature", 0.3)
                        .put("response_format", JSONObject().put("type", "json_object"))
                        .put(
                            "messages",
                            JSONArray()
                                .put(JSONObject().put("role", "system").put("content", system))
                                .put(JSONObject().put("role", "user").put("content", text)),
                        )
                val url =
                    baseUrl.ifBlank { "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions" }
                var lastError = "Gagal menerjemahkan"
                repeat(3) { attempt ->
                    val req =
                        Request
                            .Builder()
                            .url(url)
                            .header("Authorization", "Bearer $apiKey")
                            .post(body.toString().toRequestBody("application/json".toMediaType()))
                            .build()
                    client.newCall(req).execute().use { resp ->
                        val raw = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            lastError = "HTTP ${resp.code}: ${raw.take(160)}"
                            if (resp.code in 400..499 && resp.code != 429) throw Exception(lastError)
                        } else {
                            val content =
                                JSONObject(raw)
                                    .getJSONArray("choices")
                                    .getJSONObject(0)
                                    .getJSONObject("message")
                                    .getString("content")
                                    .trim()
                                    .removePrefix("```json")
                                    .removePrefix("```")
                                    .removeSuffix("```")
                                    .trim()
                            val arr = JSONObject(content).getJSONArray("lines")
                            val out = List(arr.length()) { arr.getString(it) }
                            if (out.size == count) return@runCatching out
                            lastError = "Jumlah baris tidak cocok (${out.size} dari $count)"
                        }
                    }
                    Thread.sleep(700L * (attempt + 1))
                }
                throw Exception(lastError)
            }
        }

    suspend fun translateGoogleFree(
        text: String,
        targetLanguageCode: String,
    ): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val lines = text.split("\n")
                val tl = targetLanguageCode.substringBefore('-').ifBlank { "id" }
                // gabungkan beberapa baris per permintaan (dipisah baris baru), lalu pecah lagi
                val out = ArrayList<String>(lines.size)
                lines.chunked(25).forEach { chunk ->
                    val q = URLEncoder.encode(chunk.joinToString("\n"), "UTF-8")
                    val req =
                        Request
                            .Builder()
                            .url("https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=$tl&dt=t&q=$q")
                            .header("User-Agent", "Mozilla/5.0")
                            .build()
                    client.newCall(req).execute().use { resp ->
                        if (!resp.isSuccessful) throw Exception("Google Terjemahan HTTP ${resp.code}")
                        val segs = JSONArray(resp.body?.string().orEmpty()).getJSONArray(0)
                        val sb = StringBuilder()
                        for (i in 0 until segs.length()) sb.append(segs.getJSONArray(i).optString(0, ""))
                        val parts = sb.toString().split("\n")
                        for (i in chunk.indices) out.add(parts.getOrNull(i)?.trim().orEmpty().ifBlank { chunk[i] })
                    }
                }
                out
            }
        }
}
