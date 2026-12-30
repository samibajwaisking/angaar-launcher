package com.samioutic.angaar.audio

import android.content.Context
import android.media.*
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.os.Handler
import android.os.Looper

class Greeter(private val c: Context) {
    private var tts: TextToSpeech? = null
    private var player: MediaPlayer? = null

    fun play(mode: String, text: String, uri: String?) {
        release()
        when (mode) {
            "Chime" -> {
                val t = ToneGenerator(AudioManager.STREAM_MUSIC, 80)
                t.startTone(ToneGenerator.TONE_PROP_ACK, 600)
                Handler(Looper.getMainLooper()).postDelayed({ t.release() }, 800)
            }
            "Voice" -> tts = TextToSpeech(c) { if (it == TextToSpeech.SUCCESS) tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "hi") }
            "Custom" -> uri?.let { u -> runCatching { player = MediaPlayer.create(c, Uri.parse(u))?.apply { start() } } }
        }
    }
    fun release() { tts?.shutdown(); tts = null; player?.release(); player = null }
}
