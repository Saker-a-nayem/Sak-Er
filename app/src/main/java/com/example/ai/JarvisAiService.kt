package com.example.ai

import android.util.Log
import com.example.localization.AppLanguage
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "JarvisAiService"

data class StructuredResearchResult(
    val summary: String,
    val opportunities: List<String>,
    val risks: List<String>,
    val nextSteps: List<String>
)

data class TtsAudioPayload(
    val audioBytes: ByteArray,
    val mimeType: String
)

class JarvisAiService {

    companion object {
        const val CHAT_MODEL = "gemini-3.8-flash"
        const val TTS_MODEL = "gemini-3.8-flash-tts"
        val AVAILABLE_VOICES = listOf("Kore", "Fenrir", "Puck", "Aoede", "Zephyr")
    }

    private val chatModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CHAT_MODEL,
            systemInstruction = content { text(JarvisSystemPrompt.MASTER_SYSTEM_PROMPT) }
        )
    }

    private val researchSchema = Schema.obj(
        properties = mapOf(
            "summary" to Schema.string(description = "Executive summary of the business or market topic"),
            "opportunities" to Schema.array(
                items = Schema.string(),
                description = "Key market opportunities (3-5 items)"
            ),
            "risks" to Schema.array(
                items = Schema.string(),
                description = "Key risks and challenges (3-5 items)"
            ),
            "nextSteps" to Schema.array(
                items = Schema.string(),
                description = "Concrete actionable next steps (3-5 items)"
            )
        )
    )

    private val researchModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CHAT_MODEL,
            systemInstruction = content { text(JarvisSystemPrompt.MASTER_SYSTEM_PROMPT) },
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = researchSchema
            }
        )
    }

    private val milestonesSchema = Schema.obj(
        properties = mapOf(
            "milestones" to Schema.array(
                items = Schema.string(),
                description = "Ordered actionable project milestones (4-6 items)"
            )
        )
    )

    private val milestonesModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CHAT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = milestonesSchema
            }
        )
    }

    private val memoryExtractionSchema = Schema.obj(
        properties = mapOf(
            "memories" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "content" to Schema.string(description = "Concise personal fact, preference, or goal"),
                        "category" to Schema.enumeration(
                            values = listOf("PREFERENCE", "FACT", "GOAL", "CONTEXT"),
                            description = "Memory category"
                        ),
                        "importance" to Schema.integer(description = "Importance from 1 to 5")
                    )
                ),
                description = "Extracted durable user memories"
            )
        )
    )

    private val memoryExtractionModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = CHAT_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memoryExtractionSchema
            }
        )
    }

    fun streamAssistantReply(contextualPrompt: String): Flow<String> = flow {
        val sb = StringBuilder()
        withTimeout(60_000L) {
            chatModel.generateContentStream(contextualPrompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    sb.append(part)
                    emit(sb.toString())
                }
            }
        }
        if (sb.isBlank()) {
            throw IllegalStateException("Empty response from $CHAT_MODEL")
        }
    }

    suspend fun generateText(prompt: String): String {
        return try {
            withTimeout(60_000L) {
                val response = chatModel.generateContent(prompt)
                response.text?.takeIf { it.isNotBlank() }
                    ?: throw IllegalStateException("Empty response from $CHAT_MODEL")
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI request timed out", e)
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            throw e
        }
    }

    suspend fun generateBusinessResearch(
        topic: String,
        language: AppLanguage
    ): StructuredResearchResult {
        val prompt = """
            Conduct a deep, realistic business and market research analysis on: "$topic".
            Write all field values in ${language.nativeLabel} (${language.code}).
            Include concrete opportunities, risks, and actionable next steps.
        """.trimIndent()

        val response = withTimeout(60_000L) {
            researchModel.generateContent(prompt)
        }
        val raw = response.text ?: throw IllegalStateException("Empty research response")
        val json = JSONObject(raw)
        return StructuredResearchResult(
            summary = json.optString("summary", raw),
            opportunities = json.optJSONArray("opportunities")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            }.orEmpty(),
            risks = json.optJSONArray("risks")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            }.orEmpty(),
            nextSteps = json.optJSONArray("nextSteps")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
            }.orEmpty()
        )
    }

    suspend fun generateProjectMilestones(
        projectName: String,
        description: String,
        language: AppLanguage
    ): List<String> {
        val prompt = """
            Break down this project into 4 to 6 clear sequential milestones in ${language.nativeLabel}:
            Project: $projectName
            Description: $description
        """.trimIndent()

        val response = withTimeout(45_000L) {
            milestonesModel.generateContent(prompt)
        }
        val raw = response.text ?: throw IllegalStateException("Empty milestones response")
        val json = JSONObject(raw)
        val arr = json.optJSONArray("milestones") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
    }

    suspend fun extractMemoriesFromTranscript(
        transcript: String,
        language: AppLanguage
    ): List<Triple<String, String, Long>> {
        val prompt = """
            Extract up to 4 durable personal preferences, goals, facts, or work context from this conversation transcript.
            Write the memory content in ${language.nativeLabel}.
            Transcript:
            $transcript
        """.trimIndent()

        val response = withTimeout(45_000L) {
            memoryExtractionModel.generateContent(prompt)
        }
        val raw = response.text ?: return emptyList()
        val json = JSONObject(raw)
        val arr = json.optJSONArray("memories") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { idx ->
            val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
            val contentText = obj.optString("content").trim()
            if (contentText.isBlank()) return@mapNotNull null
            val category = obj.optString("category", "CONTEXT")
                .takeIf { it in listOf("PREFERENCE", "FACT", "GOAL", "CONTEXT") } ?: "CONTEXT"
            val importance = obj.optLong("importance", 3L).coerceIn(1L, 5L)
            Triple(contentText, category, importance)
        }
    }

    @OptIn(PublicPreviewAPI::class)
    suspend fun synthesizeSpeech(
        textToSpeak: String,
        voiceName: String = "Kore"
    ): TtsAudioPayload {
        val safeVoice = if (voiceName in AVAILABLE_VOICES) voiceName else "Kore"
        val ttsModel = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = TTS_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(voice = Voice(safeVoice))
            }
        )

        val cleanedText = textToSpeak
            .replace(Regex("[*#`_]"), "")
            .trim()
            .take(1500)

        val response = withTimeout(60_000L) {
            ttsModel.generateContent(
                content {
                    text("Read the following text aloud naturally and clearly without adding extra commentary:\n\n$cleanedText")
                }
            )
        }

        val audioPart = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/") }
            ?: throw IllegalStateException("$TTS_MODEL did not return an audio payload.")

        return TtsAudioPayload(
            audioBytes = audioPart.inlineData,
            mimeType = audioPart.mimeType
        )
    }
}
