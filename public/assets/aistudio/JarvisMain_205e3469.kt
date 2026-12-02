package com.naim.jarvis

import android.Manifest
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import com.naim.jarvis.ui.core.CoreState
import com.naim.jarvis.ui.core.JarvisHomeScreen
import java.util.Locale

class JarvisViewModel(app: Application) : AndroidViewModel(app) {

    var state by mutableStateOf(CoreState.IDLE)
        private set
    var micLevel by mutableFloatStateOf(0f)   // 0f..1f
        private set
    var lastText by mutableStateOf("")
        private set

    private val bangla = Locale("bn", "BD")
    private var recognizer: SpeechRecognizer? = null

    private val tts: TextToSpeech = TextToSpeech(app) { status ->
        if (status == TextToSpeech.SUCCESS) tts.language = bangla
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) { state = CoreState.LISTENING }
        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {
            // rmsdB is roughly -2..10 -> normalize to 0..1
            micLevel = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
        }
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { micLevel = 0f; state = CoreState.THINKING }
        override fun onError(error: Int) { micLevel = 0f; state = CoreState.IDLE }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
        override fun onResults(results: Bundle?) {
            val text = results
                ?.getStringArrayList(SpeechRecognizer.RESULTS_ARRAY)
                ?.firstOrNull().orEmpty()
            lastText = text
            reply(text)
        }
    }

    /** Tap on the core calls this. */
    fun startListening() {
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

    // Placeholder reply. Replace with your AI API call later.
    private fun reply(userText: String) {
        state = CoreState.SPEAKING
        val answer = if (userText.isBlank()) "আমি শুনতে পাইনি।" else "আপনি বলেছেন: $userText"
        tts.speak(answer, TextToSpeech.QUEUE_FLUSH, null, "jarvis")
        // Simple demo: return to idle after a short delay
        android.os.Handler(android.os.Looper.getMainLooper())
            .postDelayed({ state = CoreState.IDLE }, 2500)
    }

    override fun onCleared() {
        recognizer?.destroy()
        tts.shutdown()
    }
}

class MainActivity : ComponentActivity() {

    private val vm: JarvisViewModel by viewModels()

    private val micPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) vm.startListening()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            JarvisHomeScreen(
                state = vm.state,
                level = vm.micLevel,
                onCoreTap = {
                    val granted = ContextCompat.checkSelfPermission(
                        this, Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (granted) vm.startListening()
                    else micPermission.launch(Manifest.permission.RECORD_AUDIO)
                }
            )
        }
    }
}
