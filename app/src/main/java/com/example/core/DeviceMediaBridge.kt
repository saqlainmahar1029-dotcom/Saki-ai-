package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

class VoiceNarrationController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var ready = false

    private val _speakingId = MutableStateFlow<String?>(null)
    val speakingId: StateFlow<String?> = _speakingId.asStateFlow()

    init {
        try {
            tts = TextToSpeech(appContext) { status ->
                ready = status == TextToSpeech.SUCCESS
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingId.value = null
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingId.value = null
                    }
                })
            }
        } catch (e: Exception) {
            Log.w("NexusTTS", "TTS unavailable: ${e.message}")
        }
    }

    fun speak(id: String, text: String, languageName: String) {
        val engine = tts ?: return
        if (!ready || text.isBlank()) return
        if (_speakingId.value == id) {
            stop()
            return
        }
        val locale = localeForLanguage(languageName)
        engine.language = locale
        engine.setSpeechRate(0.95f)
        _speakingId.value = id
        engine.speak(text.take(3500), TextToSpeech.QUEUE_FLUSH, null, UUID.randomUUID().toString())
    }

    fun stop() {
        tts?.stop()
        _speakingId.value = null
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {}
        tts = null
        ready = false
    }

    private fun localeForLanguage(languageName: String): Locale = when (languageName.lowercase()) {
        "urdu", "roman urdu" -> Locale.forLanguageTag("ur-PK")
        "hindi" -> Locale.forLanguageTag("hi-IN")
        "arabic" -> Locale.forLanguageTag("ar-SA")
        "spanish" -> Locale.forLanguageTag("es-ES")
        "french" -> Locale.forLanguageTag("fr-FR")
        "sindhi" -> Locale.forLanguageTag("sd-PK")
        "saraiki" -> Locale.forLanguageTag("ur-PK")
        else -> Locale.US
    }
}

fun copyTextToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

fun shareProductionBundle(context: Context, subject: String, content: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(intent, "Export Production Package"))
}
