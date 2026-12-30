package com.samioutic.angaar.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*
import com.samioutic.angaar.audio.Greeter
import com.samioutic.angaar.launcher.*

val steps = listOf("Welcome", "You and your car", "Car picture", "Startup sound", "Permissions", "CarPlay / Android Auto", "Home widgets", "Finish")

@Composable fun Field(cfg: Cfg, set: (String, String) -> Unit, key: String, label: String) {
    var v by remember { mutableStateOf(cfg[key] ?: "") }
    OutlinedTextField(v, { v = it; set(key, it) }, label = { Text(label) }, singleLine = true)
}

@Composable fun FilePick(label: String, type: String, done: (String) -> Unit) {
    val c = LocalContext.current
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u ->
        if (u != null) {
            runCatching { c.contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            done(u.toString())
        }
    }
    OutlinedButton({ runCatching { l.launch(arrayOf(type)) } }) { Text(label) }
}

@Composable fun Permissions() {
    val c = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {}
    Button({ c.open(Intent(Settings.ACTION_HOME_SETTINGS)) }) { Text("Choose home launcher") }
    Button({ c.open(Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS")) }) { Text("Allow track info") }
    Button({ ask.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)) }) { Text("Allow location") }
    Button({ c.open(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:${c.packageName}"))) }) { Text("Overlay setting") }
}

@Composable fun AppList(pick: (App) -> Unit) {
    val c = LocalContext.current
    val apps = remember { c.apps() }
    apps.forEach { a -> TextButton({ pick(a) }) { Text(a.name) } }
}

@Composable fun Step(i: Int, cfg: Cfg, set: (String, String) -> Unit, greeter: Greeter) {
    when (i) {
        0 -> Text("Set up your car screen. You can change everything later.")
        1 -> { Field(cfg, set, "driver", "Driver name"); Field(cfg, set, "car", "Car model"); Field(cfg, set, "subtitle", "Subtitle") }
        2 -> {
            Car(cfg, Modifier.size(240.dp, 110.dp))
            Choices(listOf("Sedan", "Hatchback", "SUV"), cfg["preset"] ?: "Sedan") { set("preset", it); set("image", "") }
            Choices(accents.map { it.first }, cfg["accent"] ?: "Amber") { set("accent", it) }
            FilePick("Pick image from storage or USB", "image/*") { set("image", it) }
        }
        3 -> {
            Text("Brand for greeting")
            Choices(listOf("None", "Honda", "Toyota", "Suzuki", "Kia", "Hyundai"), cfg["brand"] ?: "None") { set("brand", it) }
            Choices(listOf("Off", "Chime", "Voice", "Custom"), cfg["sound"] ?: "Chime") { set("sound", it) }
            FilePick("Pick audio file", "audio/*") { set("audio", it); set("sound", "Custom") }
            Button({ greeter.play(cfg["sound"] ?: "Chime", greeting(cfg), cfg["audio"]) }) { Text("Play") }
        }
        4 -> Permissions()
        5 -> {
            Text("Selected: ${cfg["companionName"] ?: "none"}. Pick your dongle app (Zlink, Autokit, etc).")
            AppList { set("companion", it.pkg); set("companionName", it.name) }
        }
        6 -> listOf("wDrive" to "Drive time, date and speed", "wMedia" to "Media controls", "wCar" to "Companion shortcut").forEach { (k, label) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(cfg[k] != "off", { set(k, if (it) "on" else "off") }); Spacer(Modifier.width(10.dp)); Text(label)
            }
        }
        else -> Text("All set. Your dashboard is ready.")
    }
}

fun greeting(cfg: Cfg) = "Welcome ${cfg["driver"] ?: ""}. Your ${cfg["brand"]?.takeIf { it != "None" } ?: ""} ${cfg["car"] ?: "car"} is ready."

@Composable fun Wizard(cfg: Cfg, set: (String, String) -> Unit, greeter: Greeter) {
    var i by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("${steps[i]} (${i + 1} of 8)", style = MaterialTheme.typography.headlineMedium)
        key(i) {
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(vertical = 12.dp),
                Arrangement.spacedBy(8.dp)) { Step(i, cfg, set, greeter) }
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
            TextButton({ i-- }, enabled = i > 0) { Text("Back") }
            Button({ if (i < 7) i++ else set("done", "yes") }) { Text(if (i < 7) "Next" else "Finish") }
        }
    }
}
