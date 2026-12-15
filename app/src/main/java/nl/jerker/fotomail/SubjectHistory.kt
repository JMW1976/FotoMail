package nl.jerker.fotomail

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Onthoudt gebruikte onderwerpen met hoe vaak en wanneer ze voor het laatst zijn gebruikt.
 * Volgorde: vaakst gebruikt eerst, bij gelijkspel het meest recente eerst.
 */
class SubjectHistory(context: Context) {
    private val p = context.applicationContext.getSharedPreferences("fotomail", Context.MODE_PRIVATE)

    private data class Entry(val text: String, val count: Int, val last: Long)

    private fun load(): MutableList<Entry> = try {
        val arr = JSONArray(p.getString(KEY, "[]"))
        MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Entry(o.getString("s"), o.optInt("n", 1), o.optLong("t", 0L))
        }
    } catch (e: Exception) {
        mutableListOf()
    }

    private fun save(list: List<Entry>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("s", it.text).put("n", it.count).put("t", it.last)) }
        p.edit().putString(KEY, arr.toString()).apply()
    }

    private fun sorted(list: List<Entry>) =
        list.sortedWith(compareByDescending<Entry> { it.count }.thenByDescending { it.last })

    /** Onderwerp registreren na gebruik (hoofdletters maken niet uit voor herkenning). */
    fun remember(subject: String) {
        val s = subject.trim()
        if (s.isEmpty()) return
        val list = load()
        val i = list.indexOfFirst { it.text.equals(s, ignoreCase = true) }
        val now = System.currentTimeMillis()
        if (i >= 0) list[i] = Entry(s, list[i].count + 1, now) else list += Entry(s, 1, now)
        save(sorted(list).take(MAX_STORED))
    }

    fun remove(subject: String) {
        save(load().filterNot { it.text.equals(subject, ignoreCase = true) })
    }

    /** Meest gebruikte onderwerpen, voor de knopjes. */
    fun top(limit: Int = 6): List<String> = sorted(load()).take(limit).map { it.text }

    /** Alle onthouden onderwerpen, voor suggesties tijdens het typen. */
    fun all(): List<String> = sorted(load()).map { it.text }

    companion object {
        private const val KEY = "subjectHistory"
        private const val MAX_STORED = 30
    }
}
