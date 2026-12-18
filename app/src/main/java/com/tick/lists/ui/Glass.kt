package com.tick.lists.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Palette {
    val Bg1 = Color(0xFF0B1026)
    val Bg2 = Color(0xFF1B1446)
    val Bg3 = Color(0xFF0E2A47)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Orange = Color(0xFFFF9F0A)
    val Pink = Color(0xFFFF375F)
    val Purple = Color(0xFFBF5AF2)
    val Teal = Color(0xFF64D2FF)
    val Text = Color.White
    val TextDim = Color.White.copy(alpha = 0.62f)
    val TextFaint = Color.White.copy(alpha = 0.38f)
    val Glass = Color.White.copy(alpha = 0.09f)
    val GlassStrong = Color.White.copy(alpha = 0.16f)
}

/** Deep gradient with slowly drifting colour blobs that show through the frosted cards. */
@Composable
fun GlassBackground(content: @Composable BoxScope.() -> Unit) {
    val t = rememberInfiniteTransition(label = "bg")
    val shift by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Reverse),
        label = "shift",
    )
    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Palette.Bg1, Palette.Bg2, Palette.Bg3)))
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            fun blob(c: Color, x: Float, y: Float, r: Float) = drawCircle(
                brush = Brush.radialGradient(listOf(c.copy(alpha = 0.42f), Color.Transparent), Offset(x, y), r),
                radius = r, center = Offset(x, y),
            )
            blob(Palette.Blue, w * (0.10f + 0.25f * shift), h * 0.15f, w * 0.8f)
            blob(Palette.Purple, w * (0.95f - 0.30f * shift), h * 0.48f, w * 0.7f)
            blob(Palette.Teal, w * (0.25f + 0.35f * shift), h * (0.95f - 0.1f * shift), w * 0.75f)
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    padding: Dp = 18.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(26.dp)
    var m = modifier
        .clip(shape)
        .background(if (strong) Palette.GlassStrong else Palette.Glass)
        .border(
            1.dp,
            Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.05f))),
            shape,
        )
    if (onClick != null) m = m.clickable(onClick = onClick)
    Column(m.padding(padding), content = content)
}

@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Palette.Blue,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (enabled) color else color.copy(alpha = 0.3f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 16.dp, horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
    }
}

@Composable
fun CircleButton(
    size: Dp = 52.dp,
    color: Color = Palette.GlassStrong,
    onClick: () -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
        content = content,
    )
}

@Composable
fun LargeTitle(text: String, subtitle: String? = null) {
    Column(Modifier.padding(top = 8.dp, bottom = 6.dp)) {
        subtitle?.let {
            Text(it.uppercase(), color = Palette.TextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp)
        }
        Text(text, color = Palette.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(text, color = Palette.TextDim, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(bottom = 8.dp))
}

@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    stroke: Dp = 12.dp,
    color: Color = Palette.Green,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val tl = Offset(s / 2, s / 2)
            val sz = Size(size.width - s, size.height - s)
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, tl, sz, style = Stroke(s))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, sz, style = Stroke(s, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun LinearBar(progress: Float, modifier: Modifier = Modifier, color: Color = Palette.Green, height: Dp = 8.dp) {
    Box(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(Color.White.copy(alpha = 0.12f))
    ) {
        Box(
            Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .height(height)
                .clip(RoundedCornerShape(50))
                .background(color)
        )
    }
}

@Composable
fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, color = Palette.Text, fontSize = 16.sp)
            Text(subtitle, color = Palette.TextDim, fontSize = 13.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White, checkedTrackColor = Palette.Green,
                uncheckedThumbColor = Color.White, uncheckedTrackColor = Color.White.copy(alpha = 0.18f),
                uncheckedBorderColor = Color.Transparent, checkedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
fun Chip(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.8.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
fun StatTile(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    GlassCard(modifier, padding = 16.dp) {
        Text(value, color = color, fontSize = 28.sp, fontWeight = FontWeight.Bold)
        Text(label, color = Palette.TextDim, fontSize = 13.sp)
    }
}

/** Two vertical bars — the pause glyph (not in the core icon set). */
@Composable
fun PauseGlyph(color: Color = Color.White) {
    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        repeat(2) { Box(Modifier.size(width = 5.dp, height = 18.dp).clip(RoundedCornerShape(2.dp)).background(color)) }
    }
}

fun formatTime(seconds: Int): String = "%d:%02d".format(seconds / 60, seconds % 60)

/** The colours a list can be tagged with. */
val ListColors = listOf(Palette.Blue, Palette.Green, Palette.Orange, Palette.Pink, Palette.Purple, Palette.Teal)
fun listColor(i: Int): Color = ListColors[((i % ListColors.size) + ListColors.size) % ListColors.size]

/** Microphone glyph (not in the core icon set). */
@Composable
fun MicGlyph(color: Color = Color.White, modifier: Modifier = Modifier.size(22.dp)) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        val s = w * 0.1f
        // capsule
        drawRoundRect(
            color,
            topLeft = Offset(w * 0.34f, 0f),
            size = Size(w * 0.32f, h * 0.6f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.16f),
        )
        // cradle
        drawArc(
            color, 0f, 180f, false,
            topLeft = Offset(w * 0.18f, h * 0.22f), size = Size(w * 0.64f, h * 0.56f),
            style = Stroke(s, cap = StrokeCap.Round),
        )
        // stem
        drawLine(color, Offset(w / 2, h * 0.79f), Offset(w / 2, h * 0.95f), s, StrokeCap.Round)
    }
}
