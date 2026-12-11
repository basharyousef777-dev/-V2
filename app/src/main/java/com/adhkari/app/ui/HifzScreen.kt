package com.adhkari.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhkari.app.data.Ayah
import com.adhkari.app.data.Content
import com.adhkari.app.data.Store

@Composable
fun HifzScreen(store: Store, onOpenReview: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val all = remember { Content.ayat(ctx) }
    var refresh by remember { mutableIntStateOf(0) }
    val (batch, isRelearn) = remember(refresh) { store.currentBatch(all) }
    val memorizedCount = remember(refresh) { store.memorized().size }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            ScreenTitle("حفظ اليوم", "لن ننتقل للآية التالية قبل أن تحفظها")
            Box(
                Modifier.height(40.dp).background(C.Card, RoundedCornerShape(20.dp)).clickable(onClick = onOpenReview).padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Text("مراجعة الأسبوع", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Green) }
        }

        if (batch.isEmpty()) {
            AppCard { Text("أتممت كل المقرر الحالي. ما شاء الله. أضف المزيد في ملف hifz.json.", fontSize = 15.sp, color = C.Text) }
            Text("المحفوظ: $memorizedCount آية", fontSize = 13.sp, color = C.Muted)
            return@Column
        }

        if (isRelearn) {
            Text("آية نسيتها في المراجعة، أعد حفظها أولاً", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Danger)
        }

        Column(Modifier.fillMaxWidth().background(C.Green, RoundedCornerShape(22.dp)).padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val first = batch.first()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("سورة ${first.surahName} · ${rangeText(batch)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.GoldLight)
                Text("${batch.size} اليوم", fontSize = 13.sp, color = C.GoldLight)
            }
            QuranText(batch.joinToString(" ") { it.text }, size = 22, color = C.Bg)
        }

        if (store.showTafsir) {
            val tafsir = batch.map { it.tafsir }.filter { it.isNotBlank() }
            if (tafsir.isNotEmpty()) InfoCard("التفسير الميسر", tafsir.joinToString("\n"))
            // سبب النزول يظهر فقط إن وُجد سبب صحيح موثّق، وإلا يُخفى الحقل كاملاً
            val reasons = batch.mapNotNull { it.reason }
            if (reasons.isNotEmpty()) InfoCard("سبب النزول", reasons.joinToString("\n"))
        }

        if (batch.any { !it.verified }) {
            Text("تنبيه: هذا النص لم يُراجَع بعد. راجعه من مصدر موثوق قبل الاعتماد عليه.", fontSize = 12.sp, color = C.Danger)
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigButton("لم أحفظها بعد", false, C.Green, Modifier.weight(1f)) { /* تبقى الآية كما هي */ }
            BigButton("حفظتها ✓", true, C.Gold, Modifier.weight(1.3f)) {
                store.confirmBatch(batch, isRelearn)
                store.markDone("hifz")
                refresh++
                onChanged()
            }
        }
        Text("المحفوظ: $memorizedCount آية", fontSize = 13.sp, color = C.Muted)
    }
}

private fun rangeText(b: List<Ayah>) =
    if (b.size == 1) "الآية ${b[0].ayah}" else "الآيات ${b.first().ayah} – ${b.last().ayah}"

@Composable
fun InfoCard(title: String, body: String) {
    AppCard {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.GoldDark)
            Text(body, fontSize = 14.sp, lineHeight = 24.sp, color = Color(0xFF2D3D38))
        }
    }
}

@Composable
fun ReviewScreen(store: Store, onBack: () -> Unit, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val all = remember { Content.ayat(ctx) }
    var refresh by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    val items = remember(refresh) { store.reviewItems() }
    val byKey = remember { all.associateBy { it.key } }
    val current = items.firstOrNull { it.second == null }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
            ScreenTitle("مراجعة الأسبوع", "آيات اختيرت عشوائياً من محفوظك")
            Box(Modifier.height(40.dp).background(C.Card, RoundedCornerShape(20.dp)).clickable(onClick = onBack).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                Text("رجوع", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Green)
            }
        }

        if (items.isEmpty()) {
            AppCard { Text("لا يوجد محفوظ للمراجعة بعد. احفظ آية أولاً.", fontSize = 15.sp, color = C.Text) }
            return@Column
        }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { (_, r) ->
                Box(Modifier.weight(1f).height(6.dp).background(if (r != null) C.Green else Color(0xFFD9CFB9), RoundedCornerShape(3.dp)))
            }
        }

        val ayah = current?.let { byKey[it.first] }
        if (current == null || ayah == null) {
            AppCard { Text("أتممت مراجعة هذا الأسبوع. بارك الله فيك.", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Green) }
        } else {
            AppCard(gold = true) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("أكمل الآية", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.GoldDark)
                        Text("${ayah.surahName} · ${ayah.ayah}", fontSize = 13.sp, color = C.Muted)
                    }
                    val words = ayah.text.split(" ")
                    val head = words.take(3).joinToString(" ")
                    QuranText(if (revealed) ayah.text else "$head …", size = 24, color = C.Green)
                    if (!revealed) BigButton("أظهر الآية", false, C.Green, Modifier.fillMaxWidth()) { revealed = true }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("نسيتها", false, C.Danger, Modifier.weight(1f)) {
                    store.reviewResult(current.first, false); revealed = false; refresh++; onChanged()
                }
                BigButton("تذكرتها", true, C.Green, Modifier.weight(1f)) {
                    store.reviewResult(current.first, true); revealed = false; refresh++; onChanged()
                }
            }
        }

        Text("قائمة المراجعة", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
        items.forEach { (key, r) ->
            val a = byKey[key]
            AppCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (a != null) "${a.surahName} · ${a.ayah}" else key, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                    Text(when (r) { true -> "تذكرتها"; false -> "نسيتها"; null -> "بالانتظار" }, fontSize = 12.sp,
                        color = when (r) { true -> C.Green; false -> C.Danger; null -> C.Muted })
                }
            }
        }
    }
}
