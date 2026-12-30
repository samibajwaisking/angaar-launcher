package com.samioutic.angaar.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.samioutic.angaar.audio.Greeter
import com.samioutic.angaar.data.Store
import com.samioutic.angaar.launcher.*
import com.samioutic.angaar.obd.*
import java.text.SimpleDateFormat
import java.util.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private var greeted = false

@Composable fun Root(store: Store, greeter: Greeter, screen: MutableState<String>) {
    val cfg = store.flow.collectAsState(null).value ?: return
    val scope = rememberCoroutineScope()
    val set: (String, String) -> Unit = { k, v -> scope.launch { store.set(k, v) } }
    val base = if (cfg["light"] == "yes") lightColorScheme() else darkColorScheme(background = androidx.compose.ui.graphics.Color(0xFF0D141B))
    MaterialTheme(base.copy(primary = cfg.accent)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (cfg["done"] != "yes") Wizard(cfg, set, greeter) else {
                LaunchedEffect(Unit) { if (!greeted) { greeted = true; greeter.play(cfg["sound"] ?: "Chime", greeting(cfg), cfg["audio"]) } }
                Main(cfg, set, screen)
            }
        }
    }
}

@Composable private fun Main(cfg: Cfg, set: (String, String) -> Unit, screen: MutableState<String>) {
    val c = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    BackHandler { screen.value = "home" }
    Row(Modifier.fillMaxSize().padding(8.dp)) {
        Column(Modifier.width(92.dp).fillMaxHeight().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(SimpleDateFormat("HH:mm", Locale.US).format(now), style = MaterialTheme.typography.headlineSmall)
            val bt = remember(now) { runCatching { BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false) }
            Text(if (bt) "BT on" else "BT off", style = MaterialTheme.typography.labelSmall)
            TextButton({ screen.value = "home" }) { Text("Home") }
            TextButton({ c.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS)) }) { Text("Navi") }
            TextButton({ c.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC)) }) { Text("Music") }
            TextButton({ c.open(Intent(Intent.ACTION_DIAL)) }) { Text("Phone") }
            listOf("apps" to "Apps", "engine" to "Engine", "sport" to "Sport", "settings" to "Settings").forEach { (k, l) ->
                TextButton({ screen.value = k }) { Text(l) }
            }
            TextButton({ set("light", if (cfg["light"] == "yes") "no" else "yes") }) { Text("Theme") }
        }
        Box(Modifier.weight(1f).fillMaxHeight().padding(start = 8.dp)) {
            when (screen.value) {
                "apps" -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { AppList { c.openApp(it.pkg) } }
                "engine", "sport" -> EngineScreen(cfg, screen.value == "sport")
                "settings" -> SettingsScreen(cfg, set)
                else -> Home(cfg, now)
            }
        }
    }
}

@Composable private fun Home(cfg: Cfg, now: Date) {
    val c = LocalContext.current
    val minutes = SystemClock.elapsedRealtime() / 60000
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1.7f), Arrangement.spacedBy(8.dp)) {
            Panel(Modifier.weight(1f).fillMaxWidth()) {
                Text(cfg["car"] ?: "My car", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text(cfg["subtitle"] ?: "", color = MaterialTheme.colorScheme.primary)
                Car(cfg, Modifier.weight(1f).fillMaxWidth())
            }
            if (cfg["wDrive"] != "off") Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Panel(Modifier.weight(1f)) { Text("Since boot"); Text("$minutes min") }
                Panel(Modifier.weight(1f)) { Text("Date"); Text(SimpleDateFormat("EEE d MMM", Locale.US).format(now)) }
                Panel(Modifier.weight(1f)) { Text("Weather"); Text("--°C") }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
            if (cfg["wMedia"] != "off") Panel(Modifier.fillMaxWidth()) {
                val track = remember(now) { c.track() }
                Text(track, maxLines = 2)
                Row {
                    TextButton({ c.mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) }) { Text("Prev") }
                    Button({ c.mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) }) { Text("Play") }
                    TextButton({ c.mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) }) { Text("Next") }
                }
            }
            if (cfg["wCar"] != "off") Panel(Modifier.fillMaxWidth(), { c.openApp(cfg["companion"] ?: "") }) {
                Text("CarPlay / Android Auto", fontWeight = FontWeight.Bold)
                Text(cfg["companionName"]?.let { "Open $it" } ?: "Choose an app in Settings")
            }
        }
    }
}

@Composable private fun EngineScreen(cfg: Cfg, sport: Boolean) {
    val address = cfg["obd"] ?: ""
    val flow = remember(address) { (if (address.isEmpty()) DemoObd() else Elm327(address)).stream() }
    val t by flow.collectAsState(Telemetry(status = "Connecting"))
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
        Box(Modifier.weight(1f), Alignment.Center) {
            Gauge(t.rpm, 7000, cfg.accent, Modifier.fillMaxWidth())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${if (sport) t.speed else t.rpm}", style = MaterialTheme.typography.displayLarge)
                Text(if (sport) "km/h" else "rpm"); Text(t.status, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (sport) Box(Modifier.weight(1f), Alignment.Center) {
            Gauge(t.speed, 220, cfg.accent, Modifier.fillMaxWidth()); Text("${t.rpm} rpm")
        } else Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            listOf("Coolant" to "${t.coolant} °C", "Battery" to "%.1f V".format(t.volts),
                "Throttle" to "${t.throttle} %", "Load" to "${t.load} %").forEach { (k, v) ->
                Panel(Modifier.fillMaxWidth()) { Text("$k: $v", style = MaterialTheme.typography.titleLarge) }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable private fun SettingsScreen(cfg: Cfg, set: (String, String) -> Unit) {
    var paired by remember { mutableStateOf(emptyList<Pair<String, String>>()) }
    val load = { paired = runCatching { BluetoothAdapter.getDefaultAdapter()!!.bondedDevices.map { (it.name ?: it.address) to it.address } }.getOrDefault(emptyList()) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { load() }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        Button({ set("done", "no") }) { Text("Run setup again") }
        Permissions()
        Text("OBD-II adapter: ${cfg["obd"]?.ifEmpty { null } ?: "Demo mode"}")
        Row {
            OutlinedButton({ if (android.os.Build.VERSION.SDK_INT >= 31) ask.launch("android.permission.BLUETOOTH_CONNECT") else load() }) { Text("Show paired") }
            TextButton({ set("obd", "") }) { Text("Use demo") }
        }
        paired.forEach { (name, addr) -> TextButton({ set("obd", addr) }) { Text(name) } }
    }
}
