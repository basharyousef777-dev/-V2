package com.adhkari.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.adhkari.app.BuildConfig
import com.adhkari.app.data.Store
import com.adhkari.app.notify.Scheduler
import com.adhkari.app.update.Updater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun updateLocation(ctx: Context, store: Store): Boolean {
    val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    if (!ok) return false
    val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val best = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER, LocationManager.GPS_PROVIDER)
        .mapNotNull { p -> try { lm.getLastKnownLocation(p) } catch (_: SecurityException) { null } catch (_: IllegalArgumentException) { null } }
        .maxByOrNull { it.time } ?: return false
    store.lat = best.latitude
    store.lon = best.longitude
    return true
}

@Composable
fun SettingsScreen(store: Store, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var refresh by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf<String?>(null) }
    var release by remember { mutableStateOf<Updater.Release?>(null) }

    fun changed() { Scheduler.scheduleAll(ctx); refresh++; onChanged() }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(store.exportJson().toByteArray(Charsets.UTF_8)) }
            status = "تم حفظ النسخة الاحتياطية"
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val text = ctx.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
            status = if (text != null && store.importJson(text)) "تم استرجاع بياناتك" else "الملف غير صالح"
            changed()
        }
    }
    val locationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        status = if (granted && updateLocation(ctx, store)) "تم تحديث موقعك وأوقات الصلاة"
        else "تعذّر تحديد الموقع. افتح تطبيق الخرائط مرة ثم أعد المحاولة، وإلا تُستخدم الرياض."
        changed()
    }

    // key(refresh) يعيد بناء الشاشة كلها بعد كل تغيير، فتُقرأ القيم الجديدة من Store
    androidx.compose.runtime.key(refresh) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ScreenTitle("الإعدادات")

        Section("التنبيهات") {
            SwitchRow("حساب الأوقات تلقائياً", "حسب موقعك، وتتغير مع الفصول", store.flag("auto")) { on ->
                store.setFlag("auto", on)
                if (on) locationPermission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                changed()
            }
            SwitchRow("أذكار الصباح", "بعد الفجر", store.flag("morning")) { store.setFlag("morning", it); changed() }
            SwitchRow("أذكار المساء", "بعد العصر", store.flag("evening")) { store.setFlag("evening", it); changed() }
            SwitchRow("آيتا آخر سورة البقرة", "كل ليلة قبل النوم", store.flag("sleep")) { store.setFlag("sleep", it); changed() }
            if (store.flag("sleep")) StepRow("وقت تنبيه النوم", store.sleepMinutes) { store.sleepMinutes = it; changed() }
            SwitchRow("آخر ساعة يوم الجمعة", "ساعة قبل المغرب للدعاء", store.flag("friday")) { store.setFlag("friday", it); changed() }
            SwitchRow("قيام الليل", "في الثلث الأخير من الليل", store.flag("qiyam")) { store.setFlag("qiyam", it); changed() }
            SwitchRow("حفظ اليوم", "تنبيه يومي بآيتك الجديدة", store.flag("hifz")) { store.setFlag("hifz", it); changed() }
            if (store.flag("hifz")) StepRow("وقت تنبيه الحفظ", store.hifzMinutes) { store.hifzMinutes = it; changed() }
            if (Build.VERSION.SDK_INT >= 31) {
                val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                if (!am.canScheduleExactAlarms()) {
                    BigButton("اسمح بالتنبيهات الدقيقة", true, C.Gold, Modifier.fillMaxWidth()) {
                        ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                    }
                }
            }
        }

        Section("كشف اليقظة لقيام الليل") {
            SwitchRow("لا تنبّهني إلا إن كنت مستيقظاً", "يعتمد على إضاءة الشاشة وحركة الهاتف. إن كان ثابتاً ومنطفئاً لا يصلك شيء. تقدير وليس ضماناً.", store.flag("wake")) { store.setFlag("wake", it); changed() }
        }

        Section("حفظ القرآن") {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("عدد الآيات يومياً", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Text, modifier = Modifier.weight(1f))
                Chip(if (store.ayatPerDay == 1) "آية واحدة" else "آيتان") { store.ayatPerDay = if (store.ayatPerDay == 1) 2 else 1; changed() }
            }
            SwitchRow("التفسير وسبب النزول", "يظهران مع كل آية جديدة", store.showTafsir) { store.showTafsir = it; changed() }
        }

        Section("بياناتك والتحديث") {
            Text("النسخة ${BuildConfig.VERSION_NAME}", fontSize = 13.sp, color = C.Muted)
            Text("عند التحديث فوق النسخة الحالية تبقى كل بياناتك. نسخة احتياطية إضافية تحميك حتى لو غيّرت الهاتف.", fontSize = 12.sp, lineHeight = 19.sp, color = C.Muted)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton("حفظ نسخة احتياطية", false, C.Green, Modifier.weight(1f)) { exportLauncher.launch("adhkari-backup.json") }
                BigButton("استرجاع نسخة", false, C.Green, Modifier.weight(1f)) { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
            }
            BigButton("التحقق من وجود تحديث", true, C.Green, Modifier.fillMaxWidth()) {
                status = "جارٍ التحقق…"
                scope.launch {
                    val latest = withContext(Dispatchers.IO) { Updater.latest(BuildConfig.GITHUB_REPO) }
                    release = latest
                    status = when {
                        latest == null -> "تعذّر الاتصال، أو لا يوجد إصدار منشور بعد."
                        Updater.isNewer(latest.tag, BuildConfig.VERSION_NAME) -> "يوجد إصدار أحدث: ${latest.tag}"
                        else -> "أنت على آخر إصدار."
                    }
                }
            }
            val rel = release
            if (rel != null && Updater.isNewer(rel.tag, BuildConfig.VERSION_NAME)) {
                BigButton("تنزيل وتثبيت ${rel.tag}", true, C.Gold, Modifier.fillMaxWidth()) {
                    ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(rel.apkUrl ?: rel.pageUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            }
        }

        status?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.GoldDark) }
    }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = C.Muted)
        AppCard { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { content() } }
    }
}

@Composable
private fun Chip(text: String, onClick: () -> Unit) {
    Box(Modifier.height(36.dp).background(C.GreenSoft, RoundedCornerShape(18.dp)).clickable(onClick = onClick).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = C.Green)
    }
}

/** تعديل الوقت بخطوات 15 دقيقة بدل نافذة اختيار الوقت. */
@Composable
private fun StepRow(title: String, minutes: Int, onChange: (Int) -> Unit) {
    val h = minutes / 60
    val m = minutes % 60
    val h12 = if (h % 12 == 0) 12 else h % 12
    val label = "%d:%02d %s".format(h12, m, if (h < 12) "ص" else "م")
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 14.sp, color = C.Text, modifier = Modifier.weight(1f))
        Chip("−") { onChange((minutes - 15 + 1440) % 1440) }
        Box(Modifier.width(78.dp), contentAlignment = Alignment.Center) { Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.Green) }
        Chip("+") { onChange((minutes + 15) % 1440) }
    }
}
