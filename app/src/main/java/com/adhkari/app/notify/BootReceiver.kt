package com.adhkari.app.notify

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** بعد إعادة تشغيل الهاتف أو تحديث التطبيق أو تغيّر الوقت/المنطقة: نعيد جدولة كل التنبيهات. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Scheduler.scheduleAll(ctx)
    }
}
