package com.adhkari.app.notify

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Calendar

/** أوقات الصلاة تُحسب محلياً بدون إنترنت، بطريقة أم القرى. كل القيم بالمللي ثانية. */
object PrayerCalc {
    data class Day(
        val fajr: Long,
        val sunrise: Long,
        val asr: Long,
        val maghrib: Long,
        val qiyamStart: Long, // بداية الثلث الأخير من الليلة التي تبدأ بمغرب هذا اليوم
    )

    fun day(lat: Double, lon: Double, cal: Calendar): Day {
        val coords = Coordinates(lat, lon)
        val params = CalculationMethod.UMM_AL_QURA.parameters
        val today = PrayerTimes(coords, DateComponents.from(cal.time), params)
        val next = Calendar.getInstance().apply {
            time = cal.time
            add(Calendar.DAY_OF_YEAR, 1)
        }
        val tomorrow = PrayerTimes(coords, DateComponents.from(next.time), params)
        val night = tomorrow.fajr.time - today.maghrib.time
        return Day(
            fajr = today.fajr.time,
            sunrise = today.sunrise.time,
            asr = today.asr.time,
            maghrib = today.maghrib.time,
            qiyamStart = tomorrow.fajr.time - night / 3,
        )
    }
}
