package io.github.alpaca233114514.iridium

import android.content.Context
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

enum class Kind(val label: String) { DATE("纪念日"), WEEK("周记"), LETTER("时间胶囊") }

data class Entry(
    val kind: Kind,
    val day: LocalDate,
    val title: String,
    val body: String = "",
    val yearly: Boolean = false,
    val id: String = UUID.randomUUID().toString()
) : java.io.Serializable {
    fun locked(today: LocalDate) = kind == Kind.LETTER && today < day
    fun occurrence(today: LocalDate): LocalDate {
        if (!yearly || day >= today) return day
        val date = day.withYear(today.year)
        return if (date < today) day.withYear(today.year + 1) else date
    }

    fun json() = JSONObject().put("id", id).put("kind", kind.name).put("day", day.toString())
        .put("title", title).put("body", body).put("yearly", yearly)
}

data class Book(val profile: Profile, val entries: List<Entry> = emptyList()) {
    fun encode(): String = JSONObject().apply {
        put("iridium", 1)
        put("birth", profile.birth.toString())
        put("zone", profile.zone.id)
        put("years", profile.years)
        put("blue", profile.blue)
        put("motion", profile.motion)
        put("entries", JSONArray().also { a -> entries.forEach { a.put(it.json()) } })
    }.toString()

    companion object {
        fun decode(raw: String): Book {
            val o = JSONObject(raw)
            require(o.getInt("iridium") == 1)
            val profile = Profile(LocalDateTime.parse(o.getString("birth")), ZoneId.of(o.getString("zone")),
                o.getInt("years"), o.getBoolean("blue"), o.getBoolean("motion"))
            val array = o.getJSONArray("entries")
            val entries = List(array.length()) { index ->
                val e = array.getJSONObject(index)
                Entry(Kind.valueOf(e.getString("kind")), LocalDate.parse(e.getString("day")),
                    e.getString("title"), e.getString("body"), e.getBoolean("yearly"),
                    UUID.fromString(e.getString("id")).toString()).also {
                    require(it.title.isNotBlank() && it.title.length <= 60 && it.body.length <= 8000)
                    require(it.day.year in 1..9999 && (!it.yearly || it.kind == Kind.DATE))
                }
            }
            require(entries.distinctBy { it.id }.size == entries.size)
            return Book(profile, entries)
        }
    }
}

class Journal(context: Context) {
    private val prefs = context.getSharedPreferences("iridium", Context.MODE_PRIVATE)
    fun read() = prefs.getString("book", null)?.let(Book::decode)
    fun save(book: Book) = prefs.edit { putString("book", book.encode()) }
    fun played(life: Life) = prefs.getBoolean(life.birthdayKey, false)
    fun finish(life: Life) {
        if (life.birthday) prefs.edit { putBoolean(life.birthdayKey, true) }
    }
    fun merge(raw: String, now: Instant): Book {
        val imported = Book.decode(raw)
        require(imported.profile.valid(now))
        val current = read() ?: return imported
        return current.copy(entries = (current.entries + imported.entries).distinctBy { it.id })
    }
}
