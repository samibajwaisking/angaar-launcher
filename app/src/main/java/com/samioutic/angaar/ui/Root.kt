package com.samioutic.angaar.ui

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import androidx.core.graphics.drawable.toBitmap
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
    val light = cfg["light"] == "yes"
    val colors = if (light) lightColorScheme(primary = if (cfg["accent"] in listOf("White", "Silver")) Color(0xFF2B313A) else cfg.accent,
        background = Color(0xFFE9ECF0), surface = Color(0xFFE9ECF0), surfaceVariant = Color.White)
    else darkColorScheme(primary = cfg.accent, onPrimary = Color.Black, background = Color(0xFF050608),
        surface = Color(0xFF0B0D11), surfaceVariant = Color(0xFF12151B), onSurface = Color(0xFFF4F6F8))
    MaterialTheme(colors) {
        Surface(Modifier.fillMaxSize(), color = colors.background) {
            Box(Modifier.background(Brush.radialGradient(listOf(colors.primary.copy(alpha = .14f), Color.Transparent), radius = 1400f))) {
                if (cfg["done"] != "yes") Wizard(cfg, set, greeter) else {
                    LaunchedEffect(Unit) { if (!greeted) { greeted = true; greeter.play(cfg["sound"] ?: "Chime", greeting(cfg), cfg["audio"]) } }
                    Main(cfg, set, screen)
                }
            }
        }
    }
}

@Composable private fun Main(cfg: Cfg, set: (String, String) -> Unit, screen: MutableState<String>) {
    val c = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { now = Date(); delay(1000) } }
    BackHandler { screen.value = "Home" }
    val current = if (screen.value == "home") "Home" else screen.value
    Row(Modifier.fillMaxSize().padding(10.dp), Arrangement.spacedBy(10.dp)) {
        Panel(Modifier.width(92.dp).fillMaxHeight()) {
            listOf("Home", "Navi", "Music", "Phone", "Apps", "Engine", "Sport", "Settings", "Theme").forEach { item ->
                val tint = if (item == current) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface.copy(alpha = .65f)
                Column(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable {
                    when (item) {
                        "Navi" -> c.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MAPS))
                        "Music" -> c.open(Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_MUSIC))
                        "Phone" -> c.open(Intent(Intent.ACTION_DIAL))
                        "Theme" -> set("light", if (cfg["light"] == "yes") "no" else "yes")
                        else -> screen.value = item
                    }
                }, Arrangement.Center, Alignment.CenterHorizontally) {
                    Ico(item, tint, Modifier.size(20.dp))
                    Text(item, color = tint, fontSize = 10.sp, lineHeight = 12.sp)
                }
            }
        }
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                Text(SimpleDateFormat("HH:mm", Locale.US).format(now), fontSize = 30.sp, fontWeight = FontWeight.Light)
                Text(SimpleDateFormat("EEEE, d MMMM", Locale.US).format(now))
                Text(cfg["driver"]?.takeIf { it.isNotBlank() }?.let { "Hi, $it" } ?: "Angaar", color = MaterialTheme.colorScheme.primary)
            }
            when (current) {
                "Apps" -> AppGrid()
                "Engine", "Sport" -> EngineScreen(cfg, current == "Sport")
                "Settings" -> SettingsScreen(cfg, set)
                else -> Home(cfg, set, now)
            }
        }
    }
}

@Composable private fun AppGrid() {
    val c = LocalContext.current
    val apps = remember { c.apps() }
    LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize()) {
        items(apps) { a ->
            val icon = remember(a.pkg) { runCatching { c.packageManager.getApplicationIcon(a.pkg).toBitmap(96, 96).asImageBitmap() }.getOrNull() }
            Column(Modifier.clickable { c.openApp(a.pkg) }.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (icon != null) Image(icon, a.name, Modifier.size(52.dp))
                Text(a.name, maxLines = 1, fontSize = 12.sp)
            }
        }
    }
}

@Composable private fun Home(cfg: Cfg, set: (String, String) -> Unit, now: Date) {
    val c = LocalContext.current
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp)) {
        Panel(Modifier.weight(1.8f).fillMaxHeight()) {
            Text(cfg["subtitle"]?.uppercase() ?: "", color = MaterialTheme.colorScheme.primary, fontSize = 12.sp, letterSpacing = 3.sp)
            Text(cfg["car"] ?: "My car", fontSize = 30.sp, fontWeight = FontWeight.Black)
            Car(cfg, Modifier.weight(1f).fillMaxWidth())
            if (cfg["image"].isNullOrEmpty()) Row(Modifier.fillMaxWidth(), Arrangement.Center) {
                paints.forEach { (name, value) ->
                    val selected = (cfg["paint"] ?: "Silver") == name
                    Box(Modifier.padding(horizontal = 6.dp).size(26.dp).clip(CircleShape).background(Color(value))
                        .border(if (selected) 3.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else Color.Gray, CircleShape)
                        .clickable { set("paint", name) })
                }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()), Arrangement.spacedBy(10.dp)) {
            if (cfg["wMedia"] != "off") Panel(Modifier.fillMaxWidth()) {
                val track = remember(now) { c.track() }
                Text("NOW PLAYING", fontSize = 10.sp, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.primary)
                Text(track, maxLines = 2, fontWeight = FontWeight.Medium)
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceEvenly, Alignment.CenterVertically) {
                    listOf("Prev" to KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Play" to KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
                        "Next" to KeyEvent.KEYCODE_MEDIA_NEXT).forEach { (name, key) ->
                        IconButton({ c.mediaKey(key) }) { Ico(name, MaterialTheme.colorScheme.onSurface, Modifier.size(26.dp)) }
                    }
                }
            }
            if (cfg["wCar"] != "off") Panel(Modifier.fillMaxWidth(), { c.openApp(cfg["companion"] ?: "") }) {
                Text("CarPlay / Android Auto", fontWeight = FontWeight.Bold)
                Text(cfg["companionName"]?.let { "Open $it" } ?: "Choose an app in Settings", fontSize = 13.sp)
            }
            if (cfg["wDrive"] != "off") Panel(Modifier.fillMaxWidth()) {
                Text("DRIVE TIME", fontSize = 10.sp, letterSpacing = 2.sp)
                Text("${android.os.SystemClock.elapsedRealtime() / 60000} min", fontSize = 24.sp)
            }
        }
    }
}

@Composable private fun EngineScreen(cfg: Cfg, sport: Boolean) {
    val address = cfg["obd"] ?: ""
    val flow = remember(address) { (if (address.isEmpty()) DemoObd() else Elm327(address)).stream() }
    val t by flow.collectAsState(Telemetry(status = "Connecting"))
    Row(Modifier.fillMaxSize(), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        Box(Modifier.weight(1f), Alignment.Center) {
            Gauge(t.rpm, 7000, MaterialTheme.colorScheme.primary, Modifier.fillMaxHeight())
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${if (sport) t.speed else t.rpm}", fontSize = 56.sp, fontWeight = FontWeight.Black)
                Text(if (sport) "km/h" else "rpm"); Text(t.status, fontSize = 11.sp)
            }
        }
        if (sport) Box(Modifier.weight(1f), Alignment.Center) {
            Gauge(t.speed, 220, MaterialTheme.colorScheme.primary, Modifier.fillMaxHeight()); Text("${t.rpm} rpm")
        } else Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp)) {
            listOf("Coolant" to "${t.coolant} °C", "Battery" to "%.1f V".format(t.volts),
                "Throttle" to "${t.throttle} %", "Load" to "${t.load} %").forEach { (k, v) ->
                Panel(Modifier.fillMaxWidth()) { Text("$k   $v", fontSize = 20.sp) }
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
        Text("Accent color")
        Choices(accents.map { it.first }, cfg["accent"] ?: "Amber") { set("accent", it) }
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
