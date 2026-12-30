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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.*

typealias Cfg = Map<String, String>
val accents = listOf("Amber" to 0xFFFFB300, "Red" to 0xFFFF4D4D, "Blue" to 0xFF4C8DFF, "Cyan" to 0xFF22D3EE, "Purple" to 0xFFA78BFA)
val Cfg.accent get() = Color(accents.firstOrNull { it.first == this["accent"] }?.second ?: accents[0].second)

@Composable fun Panel(m: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) =
    Surface(m, RoundedCornerShape(18.dp), MaterialTheme.colorScheme.surfaceVariant) {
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
    val tint = cfg.accent
    Canvas(m) {
        val w = size.width; val h = size.height
        val roof = when (cfg["preset"]) { "SUV" -> .14f; "Hatchback" -> .22f; else -> .26f }
        val tail = if (cfg["preset"] == "Sedan" || cfg["preset"] == null) .76f else .88f
        drawPath(Path().apply {
            moveTo(w * .05f, h * .72f); lineTo(w * .07f, h * .55f); lineTo(w * .27f, h * .48f)
            lineTo(w * .41f, h * roof); lineTo(w * .67f, h * roof); lineTo(w * tail, h * .47f)
            lineTo(w * .95f, h * .52f); lineTo(w * .95f, h * .72f); close()
        }, tint)
        listOf(.23f, .77f).forEach { x ->
            drawCircle(Color.Black, h * .13f, Offset(w * x, h * .72f))
            drawCircle(Color.LightGray, h * .07f, Offset(w * x, h * .72f), style = Stroke(h * .025f))
        }
    }
}

@Composable fun Gauge(value: Int, max: Int, color: Color, m: Modifier) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(m.aspectRatio(1f)) {
        val s = Stroke(size.width * .08f, cap = StrokeCap.Round)
        val o = Offset(s.width, s.width); val d = Size(size.width - s.width * 2, size.height - s.width * 2)
        drawArc(track, 135f, 270f, false, o, d, style = s)
        drawArc(color, 135f, 270f * (value.toFloat() / max).coerceIn(0f, 1f), false, o, d, style = s)
    }
}
