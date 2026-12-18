package com.ascend.app.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class MemoryEntry(val id: Long, val title: String, val content: String, val createdAt: Long)

class CoreMemoryStore(context: Context) : SQLiteOpenHelper(context, "ascend_memory.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE memories(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, content TEXT NOT NULL, created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(title: String, content: String): Long {
        require(title.isNotBlank() && content.isNotBlank()) { "Tytuł i treść pamięci są wymagane." }
        require(title.length <= 160 && content.length <= 5_000) { "Wpis pamięci może mieć maksymalnie 160 znaków tytułu i 5000 znaków treści." }
        require(!MemoryIntelligence.containsSensitive(title,content)) { "Pamięć nie zapisuje sekretów, danych kontaktowych ani prywatnych informacji." }
        return writableDatabase.insertOrThrow("memories", null, ContentValues().apply {
            put("title", title.trim()); put("content", content.trim()); put("created_at", System.currentTimeMillis())
        })
    }

    fun all(): List<MemoryEntry> = readableDatabase.rawQuery(
        "SELECT id,title,content,created_at FROM memories ORDER BY created_at DESC", null
    ).use { cursor ->
        buildList { while (cursor.moveToNext()) add(MemoryEntry(cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getLong(3))) }
    }

    fun relevant(query: String, limit: Int = 5): List<MemoryEntry> {
        val terms = query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 4 }.toSet()
        if (terms.isEmpty()) return emptyList()
        return all().map { entry ->
            val haystack = (entry.title + " " + entry.content).lowercase()
            entry to terms.count(haystack::contains)
        }.filter { it.second > 0 }.sortedByDescending { it.second }.take(limit).map { it.first }
    }

    fun update(id: Long, title: String, content: String): Int {
        require(title.isNotBlank() && content.isNotBlank()) { "Tytuł i treść pamięci są wymagane." }
        require(title.length <= 160 && content.length <= 5_000) { "Wpis pamięci może mieć maksymalnie 160 znaków tytułu i 5000 znaków treści." }
        require(!MemoryIntelligence.containsSensitive(title,content)) { "Pamięć nie zapisuje sekretów, danych kontaktowych ani prywatnych informacji." }
        return writableDatabase.update("memories", ContentValues().apply { put("title",title.trim()); put("content",content.trim()) }, "id=?", arrayOf(id.toString()))
    }

    fun delete(id: Long): Int = writableDatabase.delete("memories", "id=?", arrayOf(id.toString()))
    fun clear() = writableDatabase.delete("memories", null, null)
}
