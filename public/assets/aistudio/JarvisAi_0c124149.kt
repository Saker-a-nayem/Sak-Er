package com.naim.jarvis.ai

import com.naim.jarvis.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Minimal Claude API client.
 * Keeps the last few turns so Jarvis remembers the conversation.
 */
class JarvisAi {

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val history = mutableListOf<Pair<String, String>>() // role to text

    private val systemPrompt = """
        তুমি জার্ভিস বাংলা, একটি বন্ধুসুলভ বাংলা ভয়েস অ্যাসিস্ট্যান্ট।
        সবসময় সহজ, শুদ্ধ বাংলায় উত্তর দাও।
        উত্তর ছোট রাখো (সর্বোচ্চ ২-৩ বাক্য), কারণ উত্তরটি জোরে পড়ে শোনানো হবে।
        মার্কডাউন, তারকাচিহ্ন বা ইমোজি ব্যবহার করবে না।
    """.trimIndent()

    suspend fun ask(userText: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            history += "user" to userText
            while (history.size > 12) history.removeAt(0)

            val messages = JSONArray()
            history.forEach { (role, text) ->
                messages.put(JSONObject().put("role", role).put("content", text))
            }

            val body = JSONObject()
                .put("model", "claude-sonnet-5-5")
                .put("max_tokens", 400)
                .put("system", systemPrompt)
                .put("messages", messages)
                .toString()
                .toRequestBody("application/json".toMediaType())

            val request = Request.Builder()
                .url("https://api.anthropic.com/v1/messages")
                .header("x-api-key", BuildConfig.ANTHROPIC_API_KEY)
                .header("anthropic-version", "2023-06-01")
                .post(body)
                .build()

            client.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) error("API ${resp.code}: $raw")

                val content = JSONObject(raw).getJSONArray("content")
                val sb = StringBuilder()
                for (i in 0 until content.length()) {
                    val block = content.getJSONObject(i)
                    if (block.optString("type") == "text") sb.append(block.getString("text"))
                }
                val answer = sb.toString().trim()
                history += "assistant" to answer
                answer
            }
        }.onFailure {
            // Remove the unanswered user turn so history stays valid
            if (history.lastOrNull()?.first == "user") history.removeAt(history.lastIndex)
        }
    }
}
