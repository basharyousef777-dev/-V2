package com.adhkari.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.adhkari.app.data.Store
import com.adhkari.app.notify.Scheduler
import com.adhkari.app.ui.AdhkarScreen
import com.adhkari.app.ui.C
import com.adhkari.app.ui.HifzScreen
import com.adhkari.app.ui.OrnamentBackground
import com.adhkari.app.ui.ReviewScreen
import com.adhkari.app.ui.SettingsScreen
import com.adhkari.app.ui.TodayScreen
import com.adhkari.app.ui.updateLocation

enum class Tab(val id: String, val label: String, val seed: Int) {
    TODAY("today", "اليوم", 11),
    ADHKAR("adhkar", "الأذكار", 23),
    HIFZ("hifz", "الحفظ", 37),
    REVIEW("review", "مراجعة", 41), // لا تظهر في الشريط
    SETTINGS("settings", "الإعدادات", 53);
}

private const val FADE_MS = 120 // مدة الانتقال بين الصفحات. ضعها 0 لإلغائه تماماً.

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val store = Store(this)
        val startTab = Tab.values().firstOrNull { it.id == intent.getStringExtra("tab") } ?: Tab.TODAY

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                var tab by remember { mutableStateOf(startTab) }
                var tick by remember { mutableIntStateOf(0) }

                val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= 33) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                    if (store.flag("auto")) updateLocation(this@MainActivity, store)
                    Scheduler.scheduleAll(this@MainActivity)
                    tick++
                }

                Box(Modifier.fillMaxSize()) {
                    OrnamentBackground(seed = tab.seed)
                    Column(Modifier.fillMaxSize().statusBarsPadding()) {
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            Crossfade(targetState = tab, animationSpec = tween(FADE_MS), label = "tab") { t ->
                                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 16.dp)) {
                                    when (t) {
                                        Tab.TODAY -> TodayScreen(store, tick)
                                        Tab.ADHKAR -> AdhkarScreen(store) { tick++ }
                                        Tab.HIFZ -> HifzScreen(store, onOpenReview = { tab = Tab.REVIEW }) { tick++ }
                                        Tab.REVIEW -> ReviewScreen(store, onBack = { tab = Tab.HIFZ }) { tick++ }
                                        Tab.SETTINGS -> SettingsScreen(store) { tick++ }
                                    }
                                }
                            }
                        }
                        BottomBar(selected = tab, onSelect = { tab = it })
                    }
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun BottomBar(selected: Tab, onSelect: (Tab) -> Unit) {
    Column(Modifier.fillMaxWidth().background(C.Card).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Border))
        Row(Modifier.fillMaxWidth().height(64.dp), horizontalArrangement = Arrangement.SpaceAround, verticalAlignment = Alignment.CenterVertically) {
            listOf(Tab.TODAY, Tab.ADHKAR, Tab.HIFZ, Tab.SETTINGS).forEach { t ->
                val on = selected == t || (t == Tab.HIFZ && selected == Tab.REVIEW)
                Box(Modifier.weight(1f).height(64.dp).clickable { onSelect(t) }, contentAlignment = Alignment.Center) {
                    Text(t.label, fontSize = 13.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium, color = if (on) C.Green else C.Muted)
                }
            }
        }
    }
}
