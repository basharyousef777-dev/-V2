package com.adhkari.app.update

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * التحديث بدون فقدان البيانات:
 * نقرأ آخر Release من GitHub، فإن كان أحدث ننزّل ملف APK ونثبّته فوق القديم.
 * أندرويد يحتفظ ببيانات التطبيق عند التثبيت فوقه بشرط: نفس applicationId + نفس مفتاح التوقيع + versionCode أكبر.
 */
object Updater {
    data class Release(val tag: String, val notes: String, val apkUrl: String?, val pageUrl: String)

    /** استدعِها من خيط خلفي (IO). ترجع null عند أي خطأ في الشبكة. */
    fun latest(repo: String): Release? = try {
        val c = URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.connectTimeout = 8000
        c.readTimeout = 8000
        if (c.responseCode != 200) null else {
            val o = JSONObject(c.inputStream.bufferedReader().use { it.readText() })
            val assets = o.optJSONArray("assets")
            var apk: String? = null
            if (assets != null) for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.getString("name").endsWith(".apk")) apk = a.getString("browser_download_url")
            }
            Release(o.getString("tag_name"), o.optString("body", ""), apk, o.getString("html_url"))
        }
    } catch (t: Throwable) {
        null
    }

    /** يقارن v1.2.3 مع 1.2.0 رقماً رقماً. */
    fun isNewer(tag: String, current: String): Boolean {
        fun parts(s: String) = s.trim().removePrefix("v").split(".").map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }
        val a = parts(tag)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }
            val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }
}
