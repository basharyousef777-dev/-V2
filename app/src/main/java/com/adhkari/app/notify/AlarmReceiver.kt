package com.adhkari.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.adhkari.app.data.Store

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_FIRE = "com.adhkari.app.FIRE"
        const val ACTION_DONE = "com.adhkari.app.DONE"
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        val kind = Kind.fromId(intent.getStringExtra("kind")) ?: return
        val store = Store(ctx)

        if (intent.action == ACTION_DONE) {
            store.markDone(kind.id)
            NotificationManagerCompat.from(ctx).cancel(Notifier.notificationId(kind))
            return
        }

        val pending = goAsync()
        fun finish() {
            Scheduler.scheduleAll(ctx) // جدولة التالي
            pending.finish()
        }

        // لا نزعجك بما أتممته اليوم
        if (store.isDone(kind.id)) { finish(); return }

        if (kind == Kind.QIYAM && store.flag("wake")) {
            WakeCheck.isAwake(ctx) { awake ->
                if (awake) Notifier.show(ctx, kind)
                finish()
            }
        } else {
            Notifier.show(ctx, kind)
            finish()
        }
    }
}
