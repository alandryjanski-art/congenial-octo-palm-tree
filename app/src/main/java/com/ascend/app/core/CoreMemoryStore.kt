package com.ascend.app.core

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

enum class MemoryCategory { PROFILE, PREFERENCE, GOAL, PROJECT, LEARNING, WORKFLOW, FACT, GENERAL }
data class MemoryEntry(val id:Long,val title:String,val content:String,val createdAt:Long,val category:MemoryCategory=MemoryCategory.GENERAL)

/** User-controlled persistent memory with categories, retrieval, edit, export and deletion. */
class CoreMemoryStore(context:Context):SQLiteOpenHelper(context,"ascend_memory.db",null,2) {
    override fun onCreate(db:SQLiteDatabase) {
        db.execSQL("CREATE TABLE memories(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,content TEXT NOT NULL,created_at INTEGER NOT NULL,category TEXT NOT NULL DEFAULT 'GENERAL')")
        db.execSQL("CREATE INDEX idx_memory_category_created ON memories(category,created_at)")
    }
    override fun onUpgrade(db:SQLiteDatabase,oldVersion:Int,newVersion:Int) {
        if(oldVersion<2) {
            db.execSQL("ALTER TABLE memories ADD COLUMN category TEXT NOT NULL DEFAULT 'GENERAL'")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_memory_category_created ON memories(category,created_at)")
        }
    }
    fun add(title:String,content:String):Long=add(MemoryCategory.GENERAL,title,content)
    fun add(category:MemoryCategory,title:String,content:String):Long {
        validate(title,content)
        return writableDatabase.insertOrThrow("memories",null,ContentValues().apply {
            put("title",title.trim());put("content",content.trim());put("created_at",System.currentTimeMillis());put("category",category.name)
        })
    }
    fun all():List<MemoryEntry> = readableDatabase.rawQuery("SELECT id,title,content,created_at,category FROM memories ORDER BY created_at DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(decode(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3),c.getString(4))) }
    }
    fun byCategory(category:MemoryCategory):List<MemoryEntry> = readableDatabase.rawQuery("SELECT id,title,content,created_at,category FROM memories WHERE category=? ORDER BY created_at DESC",arrayOf(category.name)).use { c ->
        buildList { while(c.moveToNext()) add(decode(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3),c.getString(4))) }
    }
    fun relevant(query:String,limit:Int=5):List<MemoryEntry> {
        val terms=query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length>=4 }.toSet()
        if(terms.isEmpty()) return emptyList()
        return all().map { entry -> entry to terms.count((entry.title+" "+entry.content).lowercase()::contains) }
            .filter { it.second>0 }.sortedByDescending { it.second }.take(limit.coerceIn(1,20)).map { it.first }
    }
    fun update(id:Long,title:String,content:String):Int=update(id,null,title,content)
    fun update(id:Long,category:MemoryCategory?,title:String,content:String):Int {
        validate(title,content)
        val values=ContentValues().apply { put("title",title.trim());put("content",content.trim());category?.let { put("category",it.name) } }
        return writableDatabase.update("memories",values,"id=?",arrayOf(id.toString()))
    }
    fun delete(id:Long)=writableDatabase.delete("memories","id=?",arrayOf(id.toString()))
    fun clear()=writableDatabase.delete("memories",null,null)
    fun exportText():String=all().joinToString("\n\n") { "["+it.category+"] "+it.title+"\n"+it.content }
    fun count():Int=readableDatabase.rawQuery("SELECT COUNT(*) FROM memories",null).use { if(it.moveToFirst()) it.getInt(0) else 0 }
    private fun validate(title:String,content:String) {
        require(title.isNotBlank() && content.isNotBlank()) { "Tytuł i treść pamięci są wymagane." }
        require(title.length<=160 && content.length<=5_000) { "Wpis pamięci może mieć maksymalnie 160 znaków tytułu i 5000 znaków treści." }
        require(!MemoryIntelligence.containsSensitive(title,content)) { "Pamięć nie zapisuje sekretów, danych kontaktowych ani prywatnych informacji." }
    }
    private fun decode(id:Long,title:String,content:String,created:Long,category:String)=MemoryEntry(id,title,content,created,runCatching { MemoryCategory.valueOf(category) }.getOrDefault(MemoryCategory.GENERAL))
}
