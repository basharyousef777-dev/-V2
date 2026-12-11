package com.adhkari.app.data

import android.content.Context
import org.json.JSONArray

data class Dhikr(
    val id: String,
    val kind: String, // morning | evening | sleep | friday | qiyam
    val title: String,
    val text: String,
    val count: Int,
    val virtue: String,
    val source: String,
    val grade: String,
    val verified: Boolean,
)

data class Ayah(
    val surah: Int,
    val ayah: Int,
    val surahName: String,
    val text: String,
    val tafsir: String,
    val reason: String?, // null = لا يوجد سبب نزول صحيح، فيُخفى الحقل
    val verified: Boolean,
) {
    val key: String get() = "$surah:$ayah"
}

/** المحتوى يُقرأ من ملفات JSON في assets، فيمكن لأي أحد تصحيحه أو إضافة أذكار بدون لمس الكود. */
object Content {
    private var dhikrCache: List<Dhikr>? = null
    private var ayatCache: List<Ayah>? = null

    private fun read(c: Context, name: String): String =
        c.assets.open(name).bufferedReader(Charsets.UTF_8).use { it.readText() }

    fun adhkar(c: Context): List<Dhikr> {
        dhikrCache?.let { return it }
        val arr = JSONArray(read(c, "adhkar.json"))
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Dhikr(
                id = o.getString("id"),
                kind = o.getString("kind"),
                title = o.getString("title"),
                text = o.getString("text"),
                count = o.optInt("count", 1),
                virtue = o.optString("virtue", ""),
                source = o.optString("source", ""),
                grade = o.optString("grade", ""),
                verified = o.optBoolean("verified", false),
            )
        }
        dhikrCache = list
        return list
    }

    /** الحقل kind قد يحمل أكثر من نوع مفصولة بفاصلة، مثل "morning,evening". */
    fun byKind(c: Context, kind: String): List<Dhikr> =
        adhkar(c).filter { d -> d.kind.split(",").map { it.trim() }.contains(kind) }

    fun ayat(c: Context): List<Ayah> {
        ayatCache?.let { return it }
        val arr = JSONArray(read(c, "hifz.json"))
        val list = (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            Ayah(
                surah = o.getInt("surah"),
                ayah = o.getInt("ayah"),
                surahName = o.getString("surahName"),
                text = o.getString("text"),
                tafsir = o.optString("tafsir", ""),
                reason = if (o.isNull("reason")) null else o.optString("reason").ifBlank { null },
                verified = o.optBoolean("verified", false),
            )
        }
        ayatCache = list
        return list
    }
}
