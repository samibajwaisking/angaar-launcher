package com.samioutic.angaar.audio

import android.content.Context
import android.media.*
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import java.util.Locale

class Greeter(private val c: Context) {
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null

    private fun chime() {
        val t = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
        t.startTone(ToneGenerator.TONE_PROP_ACK, 600)
        Handler(Looper.getMainLooper()).postDelayed({ t.release() }, 800)
    }

    fun play(mode: String, text: String, uri: String?) {
        release()
        when (mode) {
            "Chime" -> chime()
            "Voice" -> {
                chime()
                tts = TextToSpeech(c) { status ->
                    if (status == TextToSpeech.SUCCESS) tts?.let { t ->
                        t.language = Locale.US
                        runCatching { t.voices?.firstOrNull { "female" in it.name.lowercase() }?.let { t.voice = it } }
                        t.setPitch(1.1f); t.setSpeechRate(0.9f)
                        t.playSilentUtterance(900, TextToSpeech.QUEUE_FLUSH, "gap")
                        t.speak(text, TextToSpeech.QUEUE_ADD, null, "welcome")
                    }
                }
            }
            "Custom" -> uri?.let { u -> runCatching { player = MediaPlayer.create(c, Uri.parse(u))?.apply { start() } } }
        }
    }
    fun release() { tts?.shutdown(); tts = null; player?.release(); player = null }
}
