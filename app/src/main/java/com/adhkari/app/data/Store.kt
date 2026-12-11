package com.adhkari.app.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * كل بيانات المستخدم (التقدم، الإعدادات) هنا في SharedPreferences.
 * قواعد عدم ضياع البيانات عند التحديث:
 *  1) تحديث التطبيق فوق النسخة القديمة يحفظ البيانات تلقائياً بشرط نفس applicationId ونفس مفتاح التوقيع.
 *  2) لا نحذف مفاتيح قديمة ولا نغيّر معناها، نضيف مفاتيح جديدة فقط. أي تغيير في الشكل يمرّ عبر migrate().
 *  3) النسخة الاحتياطية (تصدير/استيراد) تحمي حتى لو فُقد مفتاح التوقيع.
 */
class Store(ctx: Context) {
    private val p = ctx.applicationContext.getSharedPreferences("adhkari", Context.MODE_PRIVATE)

    companion object {
        const val SCHEMA = 1
        const val FRIDAY_HOUR = "k_friday"
        val TOGGLES = listOf("auto", "morning", "evening", "sleep", "friday", "qiyam", "hifz", "wake")
    }

    init { migrate() }

    private fun migrate() {
        val v = p.getInt("schema", 0)
        val e = p.edit()
        // مثال للمستقبل: if (v < 2) { /* حوّل بيانات الإصدار 1 إلى 2 هنا بدون حذف شيء */ }
        if (v < SCHEMA) e.putInt("schema", SCHEMA)
        e.apply()
    }

    // ---- إعدادات عامة
    fun flag(k: String, d: Boolean = true) = p.getBoolean(k, d)
    fun setFlag(k: String, v: Boolean) = p.edit().putBoolean(k, v).apply()
    fun int(k: String, d: Int) = p.getInt(k, d)
    fun setInt(k: String, v: Int) = p.edit().putInt(k, v).apply()

    var lat: Double
        get() = p.getString("lat", null)?.toDoubleOrNull() ?: 24.7136 // الرياض افتراضياً
        set(v) = p.edit().putString("lat", v.toString()).apply()
    var lon: Double
        get() = p.getString("lon", null)?.toDoubleOrNull() ?: 46.6753
        set(v) = p.edit().putString("lon", v.toString()).apply()

    var sleepMinutes: Int // دقائق من منتصف الليل، الافتراضي 22:30
        get() = p.getInt("sleep_min", 22 * 60 + 30)
        set(v) = p.edit().putInt("sleep_min", v).apply()
    var hifzMinutes: Int
        get() = p.getInt("hifz_min", 19 * 60)
        set(v) = p.edit().putInt("hifz_min", v).apply()
    var ayatPerDay: Int
        get() = p.getInt("ayat_per_day", 1)
        set(v) = p.edit().putInt("ayat_per_day", v.coerceIn(1, 2)).apply()
    var showTafsir: Boolean
        get() = p.getBoolean("show_tafsir", true)
        set(v) = p.edit().putBoolean("show_tafsir", v).apply()

    // ---- «تم» اليومية
    private fun day(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    fun markDone(kind: String) = p.edit().putBoolean("done_${day()}_$kind", true).apply()
    fun isDone(kind: String) = p.getBoolean("done_${day()}_$kind", false)

    // ---- عدّاد الأذكار (يُصفَّر كل يوم)
    fun counter(id: String) = p.getInt("cnt_${day()}_$id", 0)
    fun setCounter(id: String, v: Int) = p.edit().putInt("cnt_${day()}_$id", v).apply()

    // ---- الحفظ
    private var hifzIndex: Int
        get() = p.getInt("hifz_index", 0)
        set(v) = p.edit().putInt("hifz_index", v).apply()

    private fun list(k: String): MutableList<String> {
        val a = JSONArray(p.getString(k, "[]"))
        return (0 until a.length()).map { a.getString(it) }.toMutableList()
    }
    private fun putList(k: String, l: List<String>) = p.edit().putString(k, JSONArray(l).toString()).apply()

    fun memorized(): List<String> = list("memorized")
    fun relearn(): List<String> = list("relearn")

    /** الدفعة الحالية: الآيات التي نُسيت في المراجعة أولاً، ثم التالي في الترتيب. */
    fun currentBatch(all: List<Ayah>): Pair<List<Ayah>, Boolean> {
        val n = ayatPerDay
        val rel = relearn()
        if (rel.isNotEmpty()) return all.filter { it.key in rel }.take(n) to true
        return all.drop(hifzIndex).take(n) to false
    }

    fun confirmBatch(batch: List<Ayah>, isRelearn: Boolean) {
        val mem = memorized().toMutableList()
        val rel = relearn().toMutableList()
        batch.forEach { a ->
            if (a.key !in mem) mem.add(a.key)
            rel.remove(a.key)
        }
        putList("memorized", mem)
        putList("relearn", rel)
        if (!isRelearn) hifzIndex += batch.size
    }

    // ---- مراجعة الأسبوع (5 آيات عشوائية من المحفوظ، تثبت طوال الأسبوع)
    private fun weekKey(): String {
        val c = Calendar.getInstance().apply { firstDayOfWeek = Calendar.SATURDAY }
        return "${c.get(Calendar.YEAR)}-${c.get(Calendar.WEEK_OF_YEAR)}"
    }

    /** يرجع قائمة المفاتيح ونتائجها (null = لم تُراجَع بعد). */
    fun reviewItems(): List<Pair<String, Boolean?>> {
        val k = "review_${weekKey()}"
        var o = p.getString(k, null)?.let { JSONObject(it) }
        if (o == null) {
            val picks = memorized().shuffled().take(5)
            o = JSONObject().put("items", JSONArray(picks)).put("results", JSONObject())
            p.edit().putString(k, o.toString()).apply()
        }
        val items = o.getJSONArray("items")
        val res = o.getJSONObject("results")
        return (0 until items.length()).map { i ->
            val key = items.getString(i)
            key to (if (res.has(key)) res.getBoolean(key) else null)
        }
    }

    fun reviewResult(key: String, remembered: Boolean) {
        val k = "review_${weekKey()}"
        val o = JSONObject(p.getString(k, null) ?: return)
        o.getJSONObject("results").put(key, remembered)
        p.edit().putString(k, o.toString()).apply()
        if (!remembered) {
            val rel = relearn().toMutableList()
            if (key !in rel) rel.add(key)
            putList("relearn", rel)
        }
    }

    // ---- نسخة احتياطية: تصدير واستيراد كل شيء كملف JSON
    fun exportJson(): String {
        val data = JSONObject()
        for ((k, v) in p.all) {
            val e = JSONObject()
            when (v) {
                is Boolean -> e.put("t", "b").put("v", v)
                is Int -> e.put("t", "i").put("v", v)
                is Long -> e.put("t", "l").put("v", v)
                is Float -> e.put("t", "f").put("v", v.toDouble())
                is String -> e.put("t", "s").put("v", v)
                else -> continue
            }
            data.put(k, e)
        }
        return JSONObject().put("app", "adhkari").put("schema", SCHEMA).put("data", data).toString()
    }

    fun importJson(json: String): Boolean = try {
        val root = JSONObject(json)
        require(root.getString("app") == "adhkari")
        val data = root.getJSONObject("data")
        val e = p.edit()
        for (k in data.keys()) {
            val o = data.getJSONObject(k)
            when (o.getString("t")) {
                "b" -> e.putBoolean(k, o.getBoolean("v"))
                "i" -> e.putInt(k, o.getInt("v"))
                "l" -> e.putLong(k, o.getLong("v"))
                "f" -> e.putFloat(k, o.getDouble("v").toFloat())
                "s" -> e.putString(k, o.getString("v"))
            }
        }
        e.apply()
        migrate() // لو كانت النسخة من إصدار أقدم
        true
    } catch (t: Throwable) {
        false
    }
}
