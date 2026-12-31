package com.samioutic.angaar.ui

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

typealias Cfg = Map<String, String>
val accents = listOf("Amber" to 0xFFFFB020, "Red" to 0xFFFF4757, "Blue" to 0xFF3D8BFF, "Cyan" to 0xFF22D3EE,
    "Purple" to 0xFFA78BFA, "White" to 0xFFF5F7FA, "Silver" to 0xFFB8C2CC)
val paints = listOf("Silver" to 0xFFAEB6BF, "White" to 0xFFF1F3F5, "Black" to 0xFF23272E,
    "Grey" to 0xFF5D6670, "Red" to 0xFFB3202A, "Blue" to 0xFF1F4FA8)
val Cfg.accent get() = Color(accents.firstOrNull { it.first == this["accent"] }?.second ?: accents[0].second)

@Composable fun Panel(m: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Surface(m, RoundedCornerShape(24.dp), MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = .09f))) {
        Column((if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier).padding(14.dp), content = content)
    }

@Composable fun Choices(items: List<String>, selected: String?, pick: (String) -> Unit) =
    Row(Modifier.horizontalScroll(rememberScrollState()), Arrangement.spacedBy(8.dp)) {
        items.forEach { if (it == selected) Button({ pick(it) }) { Text(it) } else OutlinedButton({ pick(it) }) { Text(it) } }
    }

@Composable fun Car(cfg: Cfg, m: Modifier) {
    val c = LocalContext.current
    val image = remember(cfg["image"]) { cfg["image"]?.takeIf { it.isNotEmpty() }?.let { u -> runCatching {
        c.contentResolver.openInputStream(Uri.parse(u)).use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = 2 })?.asImageBitmap() }
    }.getOrNull() } }
    if (image != null) { Image(image, "Your car", m); return }
    val paint = Color(paints.firstOrNull { it.first == cfg["paint"] }?.second ?: paints[0].second)
    val glow = cfg.accent
    val type = cfg["preset"] ?: "Sedan"
    Canvas(m) {
        val k = minOf(size.width / 1000f, size.height / 400f)
        withTransform({ translate((size.width - 1000 * k) / 2, (size.height - 400 * k) / 2); scale(k, k, Offset.Zero) }) {
            drawOval(Brush.radialGradient(listOf(glow.copy(alpha = .45f), Color.Transparent), Offset(500f, 340f), 480f),
                Offset(20f, 290f), Size(960f, 100f))
            val top = if (type == "SUV") 60f else if (type == "Hatchback") 95f else 110f
            val rear = if (type == "Sedan") 730f else 850f
            val end = if (type == "Sedan") 845f else 925f
            val body = Path().apply {
                moveTo(60f, 310f); cubicTo(45f, 250f, 60f, 225f, 130f, 212f)
                cubicTo(200f, 195f, 260f, 188f, 315f, 182f); cubicTo(380f, 125f, 420f, top, 520f, top)
                lineTo(rear - 90f, top); cubicTo(rear - 30f, top + 5f, rear, 150f, end, 185f)
                cubicTo(955f, 195f, 960f, 230f, 950f, 310f); close()
            }
            drawPath(body, Brush.verticalGradient(listOf(lerp(paint, Color.White, .45f), paint, lerp(paint, Color.Black, .55f)), top, 320f))
            drawPath(body, Color.White.copy(alpha = .25f), style = Stroke(3f))
            val glass = Path().apply {
                moveTo(355f, 184f); cubicTo(405f, 135f, 440f, top + 18f, 520f, top + 18f)
                lineTo(rear - 100f, top + 18f); cubicTo(rear - 55f, top + 25f, rear - 30f, 150f, rear + 20f, 184f); close()
            }
            drawPath(glass, Brush.verticalGradient(listOf(Color(0xFF5B7083), Color(0xFF0B1016)), top, 190f))
            drawLine(paint, Offset(555f, top + 15f), Offset(565f, 186f), 14f)
            drawLine(Color.Black.copy(alpha = .35f), Offset(330f, 195f), Offset(350f, 300f), 3f)
            drawLine(Color.Black.copy(alpha = .35f), Offset(565f, 190f), Offset(565f, 300f), 3f)
            drawLine(Color.White.copy(alpha = .4f), Offset(150f, 235f), Offset(900f, 222f), 3f)
            drawRoundRect(Color(0xFFFFF4C2), Offset(68f, 232f), Size(62f, 20f), CornerRadius(10f))
            drawRoundRect(Color(0xFFFF3040), Offset(908f, 212f), Size(40f, 24f), CornerRadius(8f))
            listOf(235f, 765f).forEach { x ->
                val o = Offset(x, 305f)
                drawCircle(Color.Black, 76f, o); drawCircle(Color(0xFF15181D), 68f, o); drawCircle(Color(0xFFC9D1D9), 46f, o)
                for (a in 0 until 360 step 72) {
                    val r = Math.toRadians(a.toDouble())
                    drawLine(Color(0xFF3A424C), o, Offset(x + 42f * kotlin.math.cos(r).toFloat(), 305f + 42f * kotlin.math.sin(r).toFloat()), 12f)
                }
                drawCircle(Color(0xFF8B949E), 13f, o)
            }
        }
    }
}

@Composable fun Ico(name: String, color: Color, m: Modifier) = Canvas(m) {
    val u = size.width / 24f
    fun p(x: Int, y: Int) = Offset(x * u, y * u)
    fun path(vararg v: Int, close: Boolean = false) {
        val path = Path().apply { moveTo(v[0] * u, v[1] * u); for (i in 2 until v.size step 2) lineTo(v[i] * u, v[i + 1] * u); if (close) close() }
        drawPath(path, color, style = Stroke(2 * u, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
    fun ring(x: Int, y: Int, r: Int) = drawCircle(color, r * u, p(x, y), style = Stroke(2 * u))
    when (name) {
        "Home" -> path(3, 11, 12, 3, 21, 11, 21, 21, 3, 21, close = true)
        "Navi" -> path(12, 3, 20, 21, 12, 17, 4, 21, close = true)
        "Music" -> { ring(7, 18, 3); path(10, 18, 10, 5, 20, 3, 20, 15); ring(17, 16, 3) }
        "Phone" -> path(5, 3, 9, 3, 11, 9, 8, 11, 13, 16, 15, 13, 21, 15, 21, 19, 18, 21, 9, 17, 4, 8, close = true)
        "Apps" -> listOf(7 to 7, 17 to 7, 7 to 17, 17 to 17).forEach { ring(it.first, it.second, 3) }
        "Engine" -> path(3, 10, 7, 10, 9, 7, 15, 7, 18, 10, 21, 10, 21, 18, 8, 18, 6, 15, 3, 15, close = true)
        "Sport" -> { ring(12, 12, 9); path(12, 12, 17, 8) }
        "Settings" -> { path(4, 7, 20, 7); path(4, 17, 20, 17); ring(9, 7, 2); ring(15, 17, 2) }
        "Theme" -> { ring(12, 12, 5); listOf(0, 1).forEach { path(12, 1 + it * 20, 12, 3 + it * 20); path(1 + it * 20, 12, 3 + it * 20, 12) } }
        "Play" -> path(8, 5, 19, 12, 8, 19, close = true)
        "Prev" -> { path(18, 6, 9, 12, 18, 18, close = true); path(6, 6, 6, 18) }
        "Next" -> { path(6, 6, 15, 12, 6, 18, close = true); path(18, 6, 18, 18) }
    }
}

@Composable fun Gauge(value: Int, max: Int, color: Color, m: Modifier) {
    val track = MaterialTheme.colorScheme.onSurface.copy(alpha = .1f)
    Canvas(m.aspectRatio(1f)) {
        val s = Stroke(size.width * .07f, cap = StrokeCap.Round)
        val o = Offset(s.width, s.width); val d = Size(size.width - s.width * 2, size.height - s.width * 2)
        drawArc(track, 135f, 270f, false, o, d, style = s)
        drawArc(color, 135f, 270f * (value.toFloat() / max).coerceIn(0f, 1f), false, o, d, style = s)
    }
}
