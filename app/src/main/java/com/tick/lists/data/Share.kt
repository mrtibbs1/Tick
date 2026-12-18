package com.tick.lists.data

import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject

/**
 * Share links. A list travels inside the link itself, so no account or server is needed:
 *   https://mrtibbs1.github.io/Tick/#s=<base64url JSON>
 * The same format is read by the iPhone web app, so lists move between Android and iPhone.
 */
object Share {
    const val BASE = "https://mrtibbs1.github.io/Tick/"

    class Shared(val name: String, val color: Int, val items: List<Pair<String, Boolean>>)

    fun link(l: TickList): String {
        val o = JSONObject()
            .put("v", 1)
            .put("n", l.name)
            .put("c", l.color)
            .put("i", JSONArray().apply {
                l.items.forEach { put(JSONArray().put(it.text).put(if (it.done) 1 else 0)) }
            })
        val code = Base64.encodeToString(o.toString().toByteArray(Charsets.UTF_8), Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
        return "$BASE#s=$code"
    }

    fun message(l: TickList): String {
        val n = l.items.size
        return "${l.name} ($n item${if (n == 1) "" else "s"}) from Tick. Tap to open:\n${link(l)}"
    }

    /** Accepts a full link, a tick://import?d=… link, or a whole pasted message. */
    fun decode(text: String?): Shared? {
        if (text.isNullOrBlank()) return null
        val m = Regex("[#?&](?:s|d)=([A-Za-z0-9_\\-]+)").find(text) ?: return null
        return runCatching {
            val json = String(Base64.decode(m.groupValues[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING), Charsets.UTF_8)
            val o = JSONObject(json)
            val arr = o.getJSONArray("i")
            val items = (0 until arr.length()).mapNotNull { k ->
                val e = arr.getJSONArray(k)
                val t = e.optString(0).trim()
                if (t.isEmpty()) null else t to (e.optInt(1) == 1)
            }
            Shared(o.optString("n").trim().ifBlank { "Shared list" }, o.optInt("c", 0).coerceIn(0, 5), items)
        }.getOrNull()
    }
}
