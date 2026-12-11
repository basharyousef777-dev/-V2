package com.adhkari.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.adhkari.app.data.Content
import com.adhkari.app.data.Store
import com.adhkari.app.notify.Kind
import com.adhkari.app.notify.Scheduler
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun kindTitle(k: Kind) = when (k) {
    Kind.MORNING -> "أذكار الصباح"
    Kind.EVENING -> "أذكار المساء"
    Kind.SLEEP -> "آيتا آخر البقرة"
    Kind.FRIDAY -> "آخر ساعة قبل المغرب"
    Kind.QIYAM -> "قيام الليل"
    Kind.HIFZ -> "حفظ اليوم"
}

fun kindSub(k: Kind) = when (k) {
    Kind.MORNING -> "بعد الفجر"
    Kind.EVENING -> "بعد العصر"
    Kind.SLEEP -> "كل ليلة قبل النوم"
    Kind.FRIDAY -> "يوم الجمعة · وقت الدعاء"
    Kind.QIYAM -> "الثلث الأخير · إن كنت مستيقظاً"
    Kind.HIFZ -> "آيتك الجديدة"
}

fun timeText(ms: Long): String = SimpleDateFormat("h:mm a", Locale("ar")).format(Date(ms))

@Composable
fun TodayScreen(store: Store, tick: Int) {
    val ctx = LocalContext.current
    val now = System.currentTimeMillis()
    val today = remember(tick) { Scheduler.events(store, 0) }
    val tomorrow = remember(tick) { Scheduler.events(store, 1) }
    val next = (today + tomorrow).firstOrNull { it.second > now }

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("اليوم", "الأوقات محسوبة تلقائياً حسب موقعك")

        if (next != null) {
            val (kind, at) = next
            val d = when (kind) {
                Kind.SLEEP -> Content.byKind(ctx, "sleep").firstOrNull()
                Kind.FRIDAY -> Content.byKind(ctx, "friday").firstOrNull()
                Kind.QIYAM -> Content.byKind(ctx, "qiyam").firstOrNull()
                else -> null
            }
            Column(
                Modifier.fillMaxWidth().background(C.Green, RoundedCornerShape(22.dp)).padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("التذكير القادم", fontSize = 13.sp, fontWeight = FontWeight.Medium, color = C.GoldLight)
                    Text(timeText(at), fontSize = 13.sp, color = C.GoldLight)
                }
                Text(kindTitle(kind), fontSize = 21.sp, fontWeight = FontWeight.SemiBold, color = androidx.compose.ui.graphics.Color.White)
                if (d != null) {
                    QuranText(d.text, size = 19, color = C.Bg)
                    Text(d.source, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color(0xFFCFE0D8))
                }
            }
        }

        Text("جدول التنبيهات", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
        if (today.isEmpty()) {
            Text("لا توجد تنبيهات مفعّلة. فعّلها من الإعدادات.", fontSize = 13.sp, color = C.Muted)
        }
        today.forEach { (kind, at) ->
            val isNext = next != null && next.first == kind && next.second == at
            AppCard(gold = isNext) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text(kindTitle(kind), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
                        val status = if (store.isDone(kind.id)) "تمّت" else kindSub(kind)
                        Text(status, fontSize = 13.sp, color = C.Muted)
                    }
                    Text(timeText(at), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = if (isNext) C.GoldDark else C.Green)
                }
            }
        }
    }
}
