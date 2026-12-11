package com.adhkari.app.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.adhkari.app.data.Store
import java.util.Calendar

enum class Kind(val id: String, val flag: String) {
    MORNING("morning", "morning"),
    EVENING("evening", "evening"),
    SLEEP("sleep", "sleep"),
    FRIDAY("friday", "friday"),
    QIYAM("qiyam", "qiyam"),
    HIFZ("hifz", "hifz");

    companion object {
        fun fromId(id: String?): Kind? = values().firstOrNull { it.id == id }
    }
}

object Scheduler {
    private const val MIN = 60_000L

    /** يحسب كل تنبيهات أمس واليوم وغداً ويجدولها. يُستدعى عند فتح التطبيق وبعد كل تنبيه وبعد إعادة التشغيل. */
    fun scheduleAll(ctx: Context) {
        val store = Store(ctx)
        val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()
        val canExact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()

        for (offset in -1..1) {
            val dayStart = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, offset)
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }
            val day = PrayerCalc.day(store.lat, store.lon, dayStart)

            for (kind in Kind.values()) {
                val pi = pending(ctx, kind, offset)
                val t: Long? = if (!store.flag(kind.flag)) null else eventTime(store, kind, dayStart, day)
                // نتجاهل ما فات، وأي تنبيه خلال دقيقة (يمنع تكرار تنبيه أُطلق قبل وقته بقليل)
                if (t == null || t <= now + MIN) {
                    am.cancel(pi)
                    continue
                }
                if (canExact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, pi)
            }
        }
    }

    /** وقت التنبيه لهذا اليوم (بدون النظر لمفتاح التفعيل)، أو null إن لم ينطبق (مثل الجمعة في غير الجمعة). */
    fun eventTime(store: Store, kind: Kind, dayStart: Calendar, day: PrayerCalc.Day): Long? =
        when (kind) {
            Kind.MORNING -> minOf(day.fajr + 25 * MIN, day.sunrise - 5 * MIN) // بعد الفجر وقبل الشروق
            Kind.EVENING -> day.asr + 10 * MIN                                // بعد العصر
            Kind.SLEEP -> dayStart.timeInMillis + store.sleepMinutes * MIN
            Kind.FRIDAY ->
                if (dayStart.get(Calendar.DAY_OF_WEEK) == Calendar.FRIDAY) day.maghrib - 60 * MIN else null
            Kind.QIYAM -> day.qiyamStart + 10 * MIN                           // بداية الثلث الأخير
            Kind.HIFZ -> dayStart.timeInMillis + store.hifzMinutes * MIN
        }

    /** تنبيهات اليوم (offset=0) أو غداً (1) المفعّلة، مرتبة زمنياً. */
    fun events(store: Store, offset: Int): List<Pair<Kind, Long>> {
        val dayStart = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, offset)
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
        }
        val day = PrayerCalc.day(store.lat, store.lon, dayStart)
        return Kind.values()
            .filter { store.flag(it.flag) }
            .mapNotNull { k -> eventTime(store, k, dayStart, day)?.let { k to it } }
            .sortedBy { it.second }
    }

    private fun pending(ctx: Context, kind: Kind, offset: Int): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .setAction(AlarmReceiver.ACTION_FIRE)
            .putExtra("kind", kind.id)
        return PendingIntent.getBroadcast(
            ctx, kind.ordinal * 10 + (offset + 1), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
