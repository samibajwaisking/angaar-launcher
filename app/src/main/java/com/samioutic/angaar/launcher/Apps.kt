package com.samioutic.angaar.launcher

import android.content.*
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.service.notification.NotificationListenerService
import android.view.KeyEvent
import android.widget.Toast

data class App(val name: String, val pkg: String)

fun Context.apps(): List<App> = packageManager
    .queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
    .map { App(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
    .distinctBy { it.pkg }.sortedBy { it.name.lowercase() }

fun Context.open(i: Intent?) {
    val ok = i != null && runCatching { startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    if (!ok) Toast.makeText(this, "Not available on this device", Toast.LENGTH_SHORT).show()
}
fun Context.openApp(pkg: String) = open(packageManager.getLaunchIntentForPackage(pkg))

class MediaListener : NotificationListenerService()

private fun Context.session(): MediaController? = runCatching {
    (getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager)
        .getActiveSessions(ComponentName(this, MediaListener::class.java)).firstOrNull()
}.getOrNull()

fun Context.track(): String = session()?.metadata?.let {
    listOfNotNull(it.getString(MediaMetadata.METADATA_KEY_TITLE), it.getString(MediaMetadata.METADATA_KEY_ARTIST)).joinToString("\n")
}?.ifBlank { null } ?: "No track info"

fun Context.mediaKey(code: Int) {
    val a = getSystemService(Context.AUDIO_SERVICE) as AudioManager
    a.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
    a.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
}
