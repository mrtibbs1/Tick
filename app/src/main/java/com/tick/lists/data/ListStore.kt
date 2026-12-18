package com.tick.lists.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Item(
    val id: Long,
    val text: String,
    val done: Boolean = false,
    val doneAt: Long = 0L,
)

class TickList(val id: Long, name: String, color: Int) {
    var name by mutableStateOf(name)
    var color by mutableIntStateOf(color)
    val items = mutableStateListOf<Item>()

    val todo: List<Item> get() = items.filter { !it.done }
    val ticked: List<Item> get() = items.filter { it.done }.sortedByDescending { it.doneAt }
    val remaining: Int get() = items.count { !it.done }
    val doneCount: Int get() = items.count { it.done }
    val progress: Float get() = if (items.isEmpty()) 0f else doneCount.toFloat() / items.size
}

private class Seen(val text: String, val count: Int)

/** All lists, stored as one JSON file in private app storage. */
class ListStore(context: Context) {
    private val file = File(context.filesDir, "tick.json")
    private var nextId = 1L

    val lists = mutableStateListOf<TickList>()
    private val _textSize = mutableIntStateOf(1)
    /** 0 = small, 1 = medium, 2 = large. */
    var textSize: Int
        get() = _textSize.intValue
        set(v) { _textSize.intValue = v.coerceIn(0, 2); save() }

    /** Everything you've ever added, for suggestions. Key = lowercase text. */
    private val history = mutableStateMapOf<String, Seen>()

    init {
        load()
        if (lists.isEmpty()) createList("Groceries", 0)
    }

    fun find(id: Long?): TickList? = lists.firstOrNull { it.id == id }

    // ---- lists ----

    fun createList(name: String, color: Int): TickList {
        val l = TickList(nextId++, name.ifBlank { "New list" }, color)
        lists.add(0, l)
        save()
        return l
    }

    fun updateList(l: TickList, name: String, color: Int) {
        l.name = name.ifBlank { l.name }
        l.color = color
        save()
    }

    fun deleteList(l: TickList) {
        lists.remove(l)
        save()
    }

    /** Adds a list someone texted you, either as a new list or merged into one of yours. */
    fun importShared(shared: Share.Shared, into: TickList?): TickList {
        val target = into ?: TickList(nextId++, shared.name, shared.color).also { lists.add(0, it) }
        val now = System.currentTimeMillis()
        shared.items.forEachIndexed { k, (raw, done) ->
            val t = tidy(raw)
            if (t.isEmpty()) return@forEachIndexed
            if (target.items.none { it.text.equals(t, ignoreCase = true) }) {
                target.items.add(Item(nextId++, t, done, if (done) now - k else 0L))
            }
            history[t.lowercase()] = Seen(t, (history[t.lowercase()]?.count ?: 0) + 1)
        }
        save()
        return target
    }

    // ---- items ----

    /** Adds items, skipping ones already on the list and moving ticked ones back. Returns how many changed. */
    fun addItems(l: TickList, texts: List<String>): Int {
        var n = 0
        for (raw in texts) {
            val t = tidy(raw)
            if (t.isEmpty()) continue
            val key = t.lowercase()
            val existing = l.items.firstOrNull { it.text.lowercase() == key }
            when {
                existing == null -> { l.items.add(Item(nextId++, t)); n++ }
                existing.done -> {
                    l.items.remove(existing)
                    l.items.add(existing.copy(done = false, doneAt = 0L))
                    n++
                }
                else -> {}
            }
            history[key] = Seen(t, (history[key]?.count ?: 0) + 1)
        }
        if (n > 0 || texts.isNotEmpty()) save()
        return n
    }

    fun toggle(l: TickList, item: Item) {
        val i = l.items.indexOfFirst { it.id == item.id }
        if (i < 0) return
        val cur = l.items[i]
        l.items[i] = cur.copy(done = !cur.done, doneAt = if (cur.done) 0L else System.currentTimeMillis())
        save()
    }

    fun editItem(l: TickList, item: Item, text: String) {
        val t = tidy(text)
        val i = l.items.indexOfFirst { it.id == item.id }
        if (i < 0 || t.isEmpty()) return
        l.items[i] = l.items[i].copy(text = t)
        history[t.lowercase()] = Seen(t, (history[t.lowercase()]?.count ?: 0) + 1)
        save()
    }

    /** Returns a snapshot to pass to [restore] for undo, or null if nothing was removed. */
    fun deleteItem(l: TickList, item: Item): List<Item>? {
        if (l.items.none { it.id == item.id }) return null
        val before = l.items.toList()
        l.items.removeAll { it.id == item.id }
        save()
        return before
    }

    fun clearTicked(l: TickList): List<Item> {
        val before = l.items.toList()
        l.items.removeAll { it.done }
        save()
        return before
    }

    fun untickAll(l: TickList): List<Item> {
        val before = l.items.toList()
        for (i in l.items.indices) if (l.items[i].done) l.items[i] = l.items[i].copy(done = false, doneAt = 0L)
        save()
        return before
    }

    fun restore(l: TickList, snapshot: List<Item>) {
        l.items.clear()
        l.items.addAll(snapshot)
        save()
    }

    /** Past items not already waiting on this list, best matches first. */
    fun suggestions(l: TickList, typed: String, max: Int = 10): List<String> {
        val q = typed.trim().lowercase()
        val onList = l.items.filter { !it.done }.map { it.text.lowercase() }.toSet()
        return history.entries
            .asSequence()
            .filter { it.key !in onList && it.key != q }
            .filter { q.isEmpty() || it.key.contains(q) }
            .sortedWith(
                compareByDescending<Map.Entry<String, Seen>> { q.isNotEmpty() && it.key.startsWith(q) }
                    .thenByDescending { it.value.count }
            )
            .map { it.value.text }
            .take(max)
            .toList()
    }

    private fun tidy(s: String): String {
        val t = s.trim().trim('.', ',', ';', '!', '?').replace(Regex("\\s+"), " ").trim()
        return t.replaceFirstChar { it.uppercase() }
    }

    // ---- storage ----

    private fun load() {
        if (!file.exists()) return
        runCatching {
            val root = JSONObject(file.readText())
            nextId = root.optLong("nextId", 1L)
            _textSize.intValue = root.optInt("textSize", 1).coerceIn(0, 2)
            val ls = root.optJSONArray("lists") ?: JSONArray()
            for (i in 0 until ls.length()) {
                val o = ls.getJSONObject(i)
                val l = TickList(o.getLong("id"), o.getString("name"), o.optInt("color", 0))
                val items = o.optJSONArray("items") ?: JSONArray()
                for (j in 0 until items.length()) {
                    val it = items.getJSONObject(j)
                    l.items.add(Item(it.getLong("id"), it.getString("text"), it.optBoolean("done"), it.optLong("doneAt")))
                }
                lists.add(l)
            }
            val h = root.optJSONArray("history") ?: JSONArray()
            for (i in 0 until h.length()) {
                val o = h.getJSONObject(i)
                val t = o.getString("text")
                history[t.lowercase()] = Seen(t, o.optInt("count", 1))
            }
            val maxId = lists.flatMap { l -> l.items.map { it.id } + l.id }.maxOrNull() ?: 0L
            if (nextId <= maxId) nextId = maxId + 1
        }
    }

    private fun save() {
        val root = JSONObject()
        root.put("nextId", nextId)
        root.put("textSize", _textSize.intValue)
        root.put("lists", JSONArray().apply {
            lists.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("name", l.name); put("color", l.color)
                    put("items", JSONArray().apply {
                        l.items.forEach { i ->
                            put(JSONObject().put("id", i.id).put("text", i.text).put("done", i.done).put("doneAt", i.doneAt))
                        }
                    })
                })
            }
        })
        root.put("history", JSONArray().apply {
            history.values.forEach { put(JSONObject().put("text", it.text).put("count", it.count)) }
        })
        runCatching {
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(root.toString())
            if (!tmp.renameTo(file)) { file.writeText(root.toString()); tmp.delete() }
        }
    }
}

/** Splits what you said or typed into items: "milk next eggs next bread", or "milk, eggs". */
object Phrase {
    private val stopWords = listOf("that's all", "that's it", "all done", "finished", "finish", "done", "stop")
    private val splitter = Regex("\\s*(?:\\bnext\\b|,|;)\\s*", RegexOption.IGNORE_CASE)

    class Parsed(val items: List<String>, val stop: Boolean)

    fun parse(raw: String, listenForStop: Boolean): Parsed {
        var s = raw.trim().trimEnd('.', '!', '?').trim()
        var stop = false
        if (listenForStop) {
            val lower = s.lowercase()
            for (w in stopWords) {
                if (lower == w || lower.endsWith(" $w")) {
                    stop = true
                    s = s.dropLast(w.length).trim()
                    break
                }
            }
        }
        val items = s.split(splitter).map { it.trim() }.filter { it.isNotEmpty() && !it.equals("next", true) }
        return Parsed(items, stop)
    }
}
