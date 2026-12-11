package com.adhkari.app.notify

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import kotlin.math.abs

/**
 * هل المستخدم مستيقظ الآن؟
 *  - الشاشة مضاءة  => مستيقظ.
 *  - غير ذلك: نقرأ مقياس التسارع ثوانيَ قليلة، فإن تحرك الهاتف => مستيقظ، وإن بقي ثابتاً => نائم.
 * ملاحظة: النافذة 8 ثوانٍ فقط لأن المستقبِل لا يملك وقتاً أطول. وهي تقدير لا ضمان.
 */
object WakeCheck {
    private const val WINDOW_MS = 8_000L
    private const val THRESHOLD = 0.5f

    fun isAwake(ctx: Context, done: (Boolean) -> Unit) {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isInteractive) { done(true); return }

        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val acc = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (acc == null) { done(true); return } // لا حساس: الأفضل أن ننبّه

        var moved = false
        var last: FloatArray? = null
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val prev = last
                if (prev != null) {
                    val d = abs(e.values[0] - prev[0]) + abs(e.values[1] - prev[1]) + abs(e.values[2] - prev[2])
                    if (d > THRESHOLD) moved = true
                }
                last = e.values.clone()
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        sm.registerListener(listener, acc, SensorManager.SENSOR_DELAY_NORMAL)
        Handler(Looper.getMainLooper()).postDelayed({
            sm.unregisterListener(listener)
            done(moved)
        }, WINDOW_MS)
    }
}
