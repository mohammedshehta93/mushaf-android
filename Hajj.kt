package com.shehta.mushaf.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * «دليل الحج والعمرة» (assets/quran/hajj.json, built by tools/hajj_prep.py): Ibn Baz's «التحقيق والإيضاح», Ibn
 * Uthaymeen's «أخطاء يرتكبها بعض الحجاج», hadiths of the six books with every grader's ruling, and al-Albani's
 * gradings of what is reported from the Companions and the Successors. Nothing in it is written by hand.
 */
object Hajj {
    class Item(val title: String, val text: String, val source: String)
    class Group(val title: String, val items: List<Item>)
    /** A block of a book: a heading or a paragraph. */
    class Block(val heading: Boolean, val text: String)
    class Chapter(val title: String, val blocks: List<Block>)
    class Section(
        val id: String, val title: String, val hadiths: List<Item>, val groups: List<Group>,
        val chapters: List<Chapter>, val days: List<Chapter>, val source: String,
    )

    val sections: List<Section> by lazy {
        try {
            val a = JSONObject(Quran.asset("hajj.json")).getJSONArray("sections")
            (0 until a.length()).map { section(a.getJSONObject(it)) }
        } catch (e: Exception) { emptyList() }
    }

    fun byId(id: String) = sections.firstOrNull { it.id == id }

    private fun items(a: JSONArray?) = if (a == null) emptyList() else (0 until a.length()).map {
        val o = a.getJSONObject(it)
        Item(o.optString("title"), o.getString("t"), o.getString("src"))
    }

    private fun chapters(a: JSONArray?) = if (a == null) emptyList() else (0 until a.length()).map {
        val o = a.getJSONObject(it)
        val b = o.getJSONArray("blocks")
        Chapter(o.getString("title"), (0 until b.length()).map { k ->
            val x = b.getJSONObject(k)
            if (x.has("h")) Block(true, x.getString("h")) else Block(false, x.getString("p"))
        })
    }

    private fun section(o: JSONObject): Section {
        val g = o.optJSONArray("groups")
        return Section(
            o.getString("id"), o.getString("title"), items(o.optJSONArray("hadiths")),
            if (g == null) emptyList() else (0 until g.length()).map { Group(g.getJSONObject(it).getString("title"), items(g.getJSONObject(it).getJSONArray("items"))) },
            chapters(o.optJSONArray("chapters")), chapters(o.optJSONArray("days")), o.optString("src"),
        )
    }
}
