package com.samioutic.angaar.ui

import android.content.*
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.content.ContextCompat
import com.samioutic.angaar.audio.Greeter
import java.io.File
import java.util.Calendar
import kotlinx.coroutines.delay

private fun brand(cfg: Cfg) = cfg["brand"]?.takeIf { it != "None" } ?: cfg["car"] ?: "Angaar"

@Composable fun CarStage(cfg: Cfg, set: (String, String) -> Unit, m: Modifier, editable: Boolean) {
    val c = LocalContext.current
    val photo = !cfg["image"].isNullOrEmpty()
    var marking by remember { mutableStateOf(false) }
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    val night = hour >= 18 || hour < 6
    val pulse by rememberInfiniteTransition(label = "lights").animateFloat(.6f, .95f,
        infiniteRepeatable(tween(1800), RepeatMode.Reverse), label = "pulse")
    val marks = cfg["lights"].orEmpty().split(";").mapNotNull { s ->
        val p = s.split(",").mapNotNull { it.toFloatOrNull() }
        if (p.size == 2) Offset(p[0], p[1]) else null
    }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) runCatching {
            // Copy into app storage so the photo stays after the USB drive is removed
            val file = File(c.filesDir, "car_${System.currentTimeMillis()}.png")
            c.contentResolver.openInputStream(u)!!.use { input -> file.outputStream().use { input.copyTo(it) } }
            c.filesDir.listFiles()?.filter { it.name.startsWith("car_") && it != file }?.forEach { it.delete() }
            set("image", Uri.fromFile(file).toString()); set("lights", "")
        }
    }
    Column(m, horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.weight(1f).fillMaxWidth(), Alignment.Center) {
            Box(Modifier.aspectRatio(2.5f)) {
                Car(cfg, Modifier.fillMaxSize())
                Canvas(Modifier.fillMaxSize().pointerInput(marking, marks) {
                    if (marking) detectTapGestures {
                        set("lights", (marks + Offset(it.x / size.width, it.y / size.height)).joinToString(";") { p -> "${p.x},${p.y}" })
                    }
                }) {
                    fun glow(at: Offset, color: Color, r: Float) =
                        drawCircle(Brush.radialGradient(listOf(color.copy(alpha = pulse), Color.Transparent), at, r), r, at)
                    if (night || marking) {
                        if (photo) marks.forEach { glow(Offset(it.x * size.width, it.y * size.height), Color(0xFFFFF1B8), size.width * .06f) }
                        else {
                            val u = size.width / 1000f
                            glow(Offset(99f * u, 242f * u), Color(0xFFFFF1B8), 100f * u)
                            glow(Offset(928f * u, 224f * u), Color(0xFFFF2030), 60f * u)
                        }
                    }
                }
            }
        }
        if (editable) Row {
            TextButton({ runCatching { pick.launch(arrayOf("image/*")) } }) { Text("Upload car photo") }
            if (photo) {
                TextButton({ if (!marking) set("lights", ""); marking = !marking }) { Text(if (marking) "Done" else "Set lights") }
                TextButton({ set("image", "") }) { Text("Remove") }
            }
        }
    }
}

@Composable fun Welcome(cfg: Cfg, set: (String, String) -> Unit, greeter: Greeter) {
    val c = LocalContext.current
    var wake by remember { mutableStateOf(0) }
    var visible by remember { mutableStateOf(true) }
    val enter = remember { Animatable(0f) }
    DisposableEffect(Unit) {
        val receiver = object : BroadcastReceiver() { override fun onReceive(x: Context?, i: Intent?) { wake++ } }
        ContextCompat.registerReceiver(c, receiver, IntentFilter(Intent.ACTION_SCREEN_ON), ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { c.unregisterReceiver(receiver) }
    }
    val name = cfg["driver"]?.takeIf { it.isNotBlank() } ?: "Driver"
    LaunchedEffect(wake) {
        visible = true; enter.snapTo(0f)
        greeter.play(cfg["sound"] ?: "Voice",
            "Welcome to ${brand(cfg)} Airlines, dear $name. Please fasten your seat belt, and enjoy your journey.", cfg["audio"])
        enter.animateTo(1f, tween(2200, easing = FastOutSlowInEasing))
        delay(6000); visible = false
    }
    if (!visible) return
    Column(Modifier.fillMaxSize().background(Color.Black).clickable { visible = false }.padding(24.dp),
        Arrangement.Center, Alignment.CenterHorizontally) {
        Text("${brand(cfg).uppercase()} AIRLINES", color = cfg.accent, fontSize = 13.sp, letterSpacing = 6.sp)
        Text("Welcome, $name", color = Color.White.copy(alpha = enter.value), fontSize = 44.sp, fontWeight = FontWeight.Thin)
        CarStage(cfg, set, Modifier.weight(1f).fillMaxWidth().offset(x = (300 * (1 - enter.value)).dp), false)
    }
}
