package com.naim.jarvis

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.naim.jarvis.ai.JarvisAi
import com.naim.jarvis.ui.core.CoreState
import com.naim.jarvis.ui.core.JarvisHomeScreen
import kotlinx.coroutines.launch
import java.util.Locale

class JarvisViewModel(app: Application) : AndroidViewModel(app) {

    var state by mutableStateOf(CoreState.IDLE)
        private set
    var micLevel by mutableFloatStateOf(0f)
        private set
    var lastText by mutableStateOf("")
        private set
    var handsFree by mutableStateOf(false)
        private set

    private val main = Handler(Looper.getMainLooper())
    private val ai = JarvisAi()
    private val bangla = Locale("bn", "BD")
    private var recognizer: SpeechRecognizer? = null
    private lateinit var tts: TextToSpeech

    // Words that wake Jarvis in hands-free mode (Bangla spellings + English)
    private val wakeWords = listOf("জার্ভিস", "জারভিস", "জার্ভিছ", "জারবিস", "jarvis")

    init {
        tts = TextToSpeech(app) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts.language = bangla
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { main.post { onSpeechFinished() } }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { main.post { onSpeechFinished() } }
                })
            }
        }
    }

    // ---------- Public controls ----------

    /** One question: tap the core. */
    fun startListening() {
        if (state == CoreState.SPEAKING || state == CoreState.THINKING) return
        val ctx = getApplication<Application>()
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) return
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(ctx).apply {
            setRecognitionListener(listener)
            startListening(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "bn-BD")
                }
            )
        }
    }

    /** Hands-free: keeps listening and answers only when it hears "জার্ভিস". */
    fun setHandsFree(on: Boolean) {
        handsFree = on
        main.removeCallbacksAndMessages(null)
        if (on) {
            startListening()
        } else {
            recognizer?.destroy()
            recognizer = null
            tts.stop()
            micLevel = 0f
            state = CoreState.IDLE
        }
    }

    // ---------- Speech recognition ----------

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { state = CoreState.LISTENING }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            micLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {
            micLevel = 0f
            if (!handsFree) state = CoreState.THINKING
        }
        override fun onError(error: Int) {
            micLevel = 0f
            state = CoreState.IDLE
            if (handsFree) {
                val retry = error == SpeechRecognizer.ERROR_NO_MATCH ||
                    error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT ||
                    error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY
                if (retry) restartSoon(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 1500 else 400)
                else handsFree = false // permission or network problem: stop the loop
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_ARRAY)
                ?.firstOrNull().orEmpty().trim()
            handleHeard(text)
        }
    }

    private fun handleHeard(text: String) {
        lastText = text
        if (!handsFree) {
            reply(text)
            return
        }
        // Hands-free: look for the wake word
        val lower = text.lowercase()
        val hit = wakeWords.firstOrNull { lower.contains(it) }
        if (hit == null) {
            state = CoreState.IDLE
            restartSoon(300)
            return
        }
        val command = text.substring(lower.indexOf(hit) + hit.length)
            .trim(' ', ',', '।', '.', '-')
        if (command.isEmpty()) speak("জি, বলুন।") else reply(command)
    }

    // ---------- AI + speech ----------

    private fun reply(userText: String) {
        if (userText.isBlank()) {
            speak("আমি শুনতে পাইনি।")
            return
        }
        state = CoreState.THINKING
        viewModelScope.launch {
            ai.ask(userText)
                .onSuccess { speak(it) }
                .onFailure { speak("দুঃখিত, এখন সংযোগ করতে পারছি না।") }
        }
    }

    private fun speak(text: String) {
        state = CoreState.SPEAKING
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
    }

    private fun onSpeechFinished() {
        state = CoreState.IDLE
        if (handsFree) restartSoon(500)
    }

    private fun restartSoon(delayMs: Long) {
        main.postDelayed({ if (handsFree) startListening() }, delayMs)
    }

    private fun restartSoon(delayMs: Int) = restartSoon(delayMs.toLong())

    override fun onCleared() {
        main.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts.shutdown()
    }
}

class MainActivity : ComponentActivity() {

    private val vm: JarvisViewModel by viewModels()
    private var wantHandsFree = false

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                if (wantHandsFree) vm.setHandsFree(true) else vm.startListening()
            }
        }

    private fun hasMic() = ContextCompat.checkSelfPermission(
        this, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Box(Modifier.fillMaxSize()) {
                JarvisHomeScreen(
                    state = vm.state,
                    level = vm.micLevel,
                    onCoreTap = {
                        wantHandsFree = false
                        if (hasMic()) vm.startListening()
                        else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                )
                Button(
                    onClick = {
                        if (vm.handsFree) {
                            vm.setHandsFree(false)
                        } else {
                            wantHandsFree = true
                            if (hasMic()) vm.setHandsFree(true)
                            else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 40.dp)
                ) {
                    Text(if (vm.handsFree) "হ্যান্ডস-ফ্রি বন্ধ করুন" else "হ্যান্ডস-ফ্রি চালু করুন")
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Foreground-only for now: stop the loop when the app leaves the screen
        if (vm.handsFree) vm.setHandsFree(false)
    }
}
