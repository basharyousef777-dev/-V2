package com.adhkari.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhkari.app.data.Content
import com.adhkari.app.data.Dhikr
import com.adhkari.app.data.Store

@Composable
fun AdhkarScreen(store: Store, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var kind by remember { mutableStateOf("morning") }
    var refresh by remember { mutableIntStateOf(0) }
    val items = remember(kind) { Content.byKind(ctx, kind) }
    // قراءة refresh هنا تجعل الشاشة تُعاد رسمها بعد كل ضغطة عدّ
    val finished = items.count { store.counter(it.id) >= it.count } + 0 * refresh

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle(
            if (kind == "morning") "أذكار الصباح" else "أذكار المساء",
            if (kind == "morning") "الوقت الأفضل: من الفجر إلى ما بعد الشروق · $finished من ${items.size} أُنجزت"
            else "الوقت الأفضل: بعد العصر إلى المغرب · $finished من ${items.size} أُنجزت",
        )

        Row(Modifier.fillMaxWidth().background(Color(0xFFE9E1CF), RoundedCornerShape(16.dp)).padding(4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("morning" to "الصباح", "evening" to "المساء").forEach { (k, label) ->
                val on = kind == k
                Box(
                    Modifier.weight(1f).height(44.dp)
                        .background(if (on) C.Green else Color.Transparent, RoundedCornerShape(12.dp))
                        .clickable { kind = k },
                    contentAlignment = Alignment.Center,
                ) { Text(label, fontSize = 15.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) Color.White else C.Muted) }
            }
        }

        items.forEach { d ->
            DhikrCard(d, store.counter(d.id)) {
                val n = (store.counter(d.id) + 1).coerceAtMost(d.count)
                store.setCounter(d.id, n)
                if (items.all { store.counter(it.id) >= it.count }) store.markDone(kind)
                refresh++
                onChanged()
            }
        }
    }
}

@Composable
private fun DhikrCard(d: Dhikr, count: Int, onTap: () -> Unit) {
    val done = count >= d.count
    AppCard(gold = !done && d.count > 1) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(d.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                Text(if (d.count > 1) "${d.count} مرة" else "مرة واحدة", fontSize = 12.sp, color = C.Muted)
            }
            QuranText(d.text, size = if (d.count >= 100) 24 else 18, color = if (d.count >= 100) C.Green else C.Text, center = d.count >= 100)
            if (d.virtue.isNotBlank()) Text("الفضل: " + d.virtue, fontSize = 13.sp, lineHeight = 21.sp, color = C.Muted)
            val tail = listOf(d.source, d.grade).filter { it.isNotBlank() }.joinToString(" · ")
            if (tail.isNotBlank()) Text(tail, fontSize = 12.sp, color = C.Muted)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.weight(1f).height(8.dp).background(Color(0xFFE6DDCB), RoundedCornerShape(4.dp))) {
                    Box(Modifier.fillMaxWidth(count.toFloat() / d.count).height(8.dp).background(C.Green, RoundedCornerShape(4.dp)))
                }
                Box(
                    Modifier.size(64.dp).background(if (done) C.GreenSoft else C.Green, CircleShape).clickable(enabled = !done, onClick = onTap),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (done) "تم" else "$count", fontSize = 20.sp, fontWeight = FontWeight.SemiBold, color = if (done) C.Green else Color.White, textAlign = TextAlign.Center)
                }
            }
        }
    }
}
