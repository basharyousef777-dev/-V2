package com.adhkari.app.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.adhkari.app.MainActivity
import com.adhkari.app.R
import com.adhkari.app.data.Content
import com.adhkari.app.data.Store

object Notifier {
    private const val CHANNEL = "adhkari_main"

    fun notificationId(kind: Kind) = 100 + kind.ordinal

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "الأذكار", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    fun show(ctx: Context, kind: Kind) {
        val store = Store(ctx)
        val (title, big, sub) = content(ctx, store, kind) ?: return
        ensureChannel(ctx)
        if (!NotificationManagerCompat.from(ctx).areNotificationsEnabled()) return

        val open = PendingIntent.getActivity(
            ctx, notificationId(kind),
            Intent(ctx, MainActivity::class.java)
                .putExtra("tab", if (kind == Kind.HIFZ) "hifz" else if (kind == Kind.MORNING || kind == Kind.EVENING) "adhkar" else "today")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val done = PendingIntent.getBroadcast(
            ctx, notificationId(kind),
            Intent(ctx, AlarmReceiver::class.java)
                .setAction(AlarmReceiver.ACTION_DONE)
                .putExtra("kind", kind.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(big.lineSequence().first())
            .setSubText(sub)
            .setStyle(NotificationCompat.BigTextStyle().bigText(big))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(0, "تم", done) // لا يوجد زر تأجيل، بقرارك
            .build()
        try {
            NotificationManagerCompat.from(ctx).notify(notificationId(kind), n)
        } catch (_: SecurityException) { /* إذن الإشعارات غير ممنوح */ }
    }

    /** (العنوان، النص الكامل، السطر الصغير) */
    private fun content(ctx: Context, store: Store, kind: Kind): Triple<String, String, String>? {
        fun hadith(k: String): Triple<String, String, String>? {
            val d = Content.byKind(ctx, k).firstOrNull() ?: return null
            val tail = listOf(d.source, d.grade).filter { it.isNotBlank() }.joinToString(" · ")
            val body = if (d.virtue.isBlank()) d.text else d.text + "\n\n" + d.virtue
            return Triple(d.title, body, tail)
        }
        return when (kind) {
            Kind.SLEEP -> hadith("sleep")
            Kind.FRIDAY -> hadith("friday")
            Kind.QIYAM -> hadith("qiyam")
            Kind.MORNING, Kind.EVENING -> {
                val first = Content.byKind(ctx, kind.id).firstOrNull()
                val name = if (kind == Kind.MORNING) "أذكار الصباح" else "أذكار المساء"
                val body = if (first == null) "حان وقتها الأفضل." else "حان وقتها الأفضل. ابدأ بـ" + first.title + "\n\n" + first.virtue
                Triple(name, body, "الوقت محسوب حسب موقعك")
            }
            Kind.HIFZ -> {
                val (batch, _) = store.currentBatch(Content.ayat(ctx))
                if (batch.isEmpty()) return null
                val a = batch.first()
                Triple("حفظ اليوم", batch.joinToString("\n") { it.text } + "\n\n" + a.surahName + " " + a.ayah, "لن تنتقل للتالية قبل أن تحفظها")
            }
        }
    }
}
