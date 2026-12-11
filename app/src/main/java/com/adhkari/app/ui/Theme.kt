package com.adhkari.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.hypot
import kotlin.random.Random

object C {
    val Bg = Color(0xFFF5F0E6)
    val Card = Color(0xFFFBF8F1)
    val Border = Color(0xFFE6DDCB)
    val Green = Color(0xFF1F5446)
    val GreenSoft = Color(0xFFE4EEE9)
    val Gold = Color(0xFFA97B2C)
    val GoldDark = Color(0xFF8A6420)
    val GoldLight = Color(0xFFE6C27A)
    val Text = Color(0xFF1B2B27)
    val Muted = Color(0xFF5B6B65)
    val Danger = Color(0xFF8A3B2E)
}

val QuranFont: FontFamily = FontFamily.Serif // استبدله بخط مصحف (مثل Amiri Quran) بوضعه في res/font

/** خلفية الزخارف: أشكال صغيرة متقاربة موزعة عشوائياً (ثابتة لكل شاشة حسب seed). */
@Composable
fun OrnamentBackground(seed: Int, modifier: Modifier = Modifier) {
    val rnd = remember(seed) { Random(seed) }
    // نخزّن مواضع عشوائية ثابتة لتبقى كما هي عند إعادة الرسم
    val items = remember(seed) {
        List(520) { Triple(rnd.nextFloat(), rnd.nextFloat(), rnd.nextInt(1000)) }
    }
    Canvas(modifier.fillMaxSize().background(C.Bg)) {
        val cell = 34.dp.toPx()
        val cols = (size.width / cell).toInt() + 2
        val rows = (size.height / cell).toInt() + 2
        val line = Stroke(1.1.dp.toPx())
        val ink = C.Green.copy(alpha = 0.15f)
        var idx = 0
        for (gy in -1 until rows) for (gx in -1 until cols) {
            val (jx, jy, r) = items[idx % items.size]; idx++
            if (r % 100 < 12) continue
            val x = gx * cell + cell / 2 + (jx - .5f) * 22.dp.toPx()
            val y = gy * cell + cell / 2 + (jy - .5f) * 22.dp.toPx()
            if (hypot(x - 66.dp.toPx(), y - 52.dp.toPx()) < 46.dp.toPx()) continue
            val rad = (0.42f + (r % 38) / 100f) * 10.dp.toPx()
            withTransform({ translate(x, y); rotate((r % 90).toFloat(), Offset.Zero) }) {
                shape(r / 100 % 9, rad, ink, line)
            }
        }
        // الهلال الكبير في الزاوية
        crescent(Offset(66.dp.toPx(), 52.dp.toPx()), 20.dp.toPx(), C.Gold.copy(alpha = 0.38f), C.Bg)
    }
}

private fun DrawScope.shape(t: Int, r: Float, ink: Color, line: Stroke) {
    when (t) {
        0 -> rotate(45f, Offset.Zero) { drawRect(ink, Offset(-r * .5f, -r * .5f), Size(r, r), style = line) }
        1 -> {
            drawRect(ink, Offset(-r * .8f, -r * .8f), Size(r * 1.6f, r * 1.6f), style = line)
            rotate(45f, Offset.Zero) { drawRect(ink, Offset(-r * .8f, -r * .8f), Size(r * 1.6f, r * 1.6f), style = line) }
        }
        2 -> drawCircle(ink, r * .6f, style = line)
        3 -> drawCircle(ink.copy(alpha = 0.2f), r * .2f)
        4 -> {
            drawLine(ink, Offset(-r * .7f, 0f), Offset(r * .7f, 0f), line.width)
            drawLine(ink, Offset(0f, -r * .7f), Offset(0f, r * .7f), line.width)
        }
        5 -> for (i in 0..2) rotate(i * 60f, Offset.Zero) {
            drawOval(ink, Offset(-r * .22f, -r * .8f), Size(r * .44f, r * 1.6f), style = line)
        }
        6 -> {
            val o = r * .4f
            drawCircle(ink, o, Offset(-o, 0f), style = line); drawCircle(ink, o, Offset(o, 0f), style = line)
            drawCircle(ink, o, Offset(0f, -o), style = line); drawCircle(ink, o, Offset(0f, o), style = line)
        }
        7 -> {
            val p = Path().apply {
                moveTo(-r * .6f, r * .9f); lineTo(-r * .6f, -r * .1f)
                arcTo(androidx.compose.ui.geometry.Rect(-r * .6f, -r * .7f, r * .6f, r * .5f), 180f, 180f, false)
                lineTo(r * .6f, r * .9f); close()
            }
            drawPath(p, ink, style = line)
        }
        else -> crescent(Offset.Zero, r * .7f, C.Gold.copy(alpha = 0.34f), C.Bg)
    }
}

private fun DrawScope.crescent(c: Offset, r: Float, fill: Color, bg: Color) {
    drawCircle(fill, r, c)
    drawCircle(bg, r * .82f, Offset(c.x + r * .32f, c.y))
}

// ---------- مكوّنات مشتركة

@Composable
fun AppCard(modifier: Modifier = Modifier, gold: Boolean = false, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    var m = modifier.fillMaxWidth().background(C.Card, shape)
        .border(if (gold) BorderStroke(2.dp, C.Gold) else BorderStroke(1.dp, C.Border), shape)
    if (onClick != null) m = m.clickable(onClick = onClick)
    Box(m.padding(horizontal = 16.dp, vertical = 14.dp)) { content() }
}

@Composable
fun ScreenTitle(title: String, sub: String? = null) {
    Column(Modifier.padding(bottom = 4.dp)) {
        Text(title, fontSize = 30.sp, fontWeight = FontWeight.SemiBold, color = C.Green)
        if (sub != null) Text(sub, fontSize = 13.sp, color = C.Muted)
    }
}

@Composable
fun BigButton(text: String, filled: Boolean, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.height(52.dp)
            .then(if (filled) Modifier.background(color, shape) else Modifier.border(1.5.dp, color, shape))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (filled) Color.White else color)
    }
}

@Composable
fun SwitchRow(title: String, sub: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
            if (sub != null) Text(sub, fontSize = 12.sp, color = C.Muted, lineHeight = 18.sp)
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = C.Green, checkedThumbColor = Color.White,
                uncheckedTrackColor = Color(0xFFBDB39D), uncheckedThumbColor = Color.White, uncheckedBorderColor = Color(0xFFBDB39D)),
        )
    }
}

@Composable
fun QuranText(text: String, size: Int = 22, color: Color = C.Text, center: Boolean = false) {
    Text(text, fontFamily = QuranFont, fontSize = size.sp, lineHeight = (size * 1.9f).sp, color = color,
        textAlign = if (center) TextAlign.Center else TextAlign.Start)
}
