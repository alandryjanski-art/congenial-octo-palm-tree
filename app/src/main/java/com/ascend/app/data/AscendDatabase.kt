package com.ascend.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AscendDatabase(context: Context) : SQLiteOpenHelper(context, "ascend.db", null, 6) {
    override fun onCreate(db: SQLiteDatabase) {
        createConversations(db)
        db.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, message TEXT NOT NULL, created INTEGER NOT NULL, conversation_id INTEGER NOT NULL REFERENCES conversations(id) ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX idx_chat_conversation ON chat(conversation_id,id)")
        db.execSQL("INSERT INTO conversations(title,created,updated) VALUES('Nowa rozmowa',${System.currentTimeMillis()},${System.currentTimeMillis()})")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 6) {
            createConversations(db)
            db.execSQL("INSERT INTO conversations(title,created,updated) VALUES('Poprzednia rozmowa',${System.currentTimeMillis()},${System.currentTimeMillis()})")
            db.execSQL("ALTER TABLE chat ADD COLUMN conversation_id INTEGER NOT NULL DEFAULT 1")
            db.execSQL("UPDATE chat SET conversation_id=(SELECT MIN(id) FROM conversations)")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_chat_conversation ON chat(conversation_id,id)")
        }
    }
    private fun createConversations(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS conversations(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,created INTEGER NOT NULL,updated INTEGER NOT NULL)")
    }

    /**
     * Merge legacy conversation threads into one persistent main chat.
     * All chat rows are retained and keep their original global ID order.
     */
    fun ensureSingleMainConversation(): Long {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existingId = db.rawQuery(
                "SELECT id FROM conversations ORDER BY created ASC, id ASC LIMIT 1", null
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
            val now = System.currentTimeMillis()
            val mainId = existingId ?: db.insertOrThrow(
                "conversations",
                null,
                ContentValues().apply {
                    put("title", "Czat główny")
                    put("created", now)
                    put("updated", now)
                }
            )
            db.execSQL("UPDATE chat SET conversation_id=?", arrayOf(mainId))
            db.delete("conversations", "id<>?", arrayOf(mainId.toString()))
            db.update(
                "conversations",
                ContentValues().apply { put("title", "Czat główny") },
                "id=?",
                arrayOf(mainId.toString())
            )
            db.setTransactionSuccessful()
            return mainId
        } finally {
            db.endTransaction()
        }
    }

    fun conversations(): List<Conversation> = readableDatabase.rawQuery(
        "SELECT c.id,c.title,c.created,c.updated,(SELECT COUNT(*) FROM chat m WHERE m.conversation_id=c.id) FROM conversations c ORDER BY c.updated DESC", null
    ).use { cursor ->
        buildList { while (cursor.moveToNext()) add(Conversation(cursor.getLong(0),cursor.getString(1),cursor.getLong(2),cursor.getLong(3),cursor.getInt(4))) }
    }
    fun createConversation(title: String = "Nowa rozmowa"): Long {
        val now = System.currentTimeMillis()
        return writableDatabase.insertOrThrow("conversations", null, ContentValues().apply { put("title",title); put("created",now); put("updated",now) })
    }
    fun renameConversation(id: Long, title: String) {
        require(title.isNotBlank()) { "Nazwa rozmowy nie może być pusta." }
        writableDatabase.update("conversations", ContentValues().apply { put("title",title.trim().take(80)); put("updated",System.currentTimeMillis()) }, "id=?", arrayOf(id.toString()))
    }
    fun deleteConversation(id: Long) {
        writableDatabase.beginTransaction()
        try {
            writableDatabase.delete("chat","conversation_id=?",arrayOf(id.toString()))
            writableDatabase.delete("conversations","id=?",arrayOf(id.toString()))
            if (conversations().isEmpty()) createConversation()
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
    fun chat(conversationId: Long): List<ChatItem> =
        readableDatabase.rawQuery("SELECT id,role,message,created FROM chat WHERE conversation_id=? ORDER BY id ASC", arrayOf(conversationId.toString())).use { cursor ->
            buildList { while (cursor.moveToNext()) add(ChatItem(cursor.getLong(0),cursor.getString(1),cursor.getString(2),cursor.getLong(3))) }
        }
    fun addChat(role: String, message: String, conversationId: Long) {
        require(role == "user" || role == "assistant") { "Nieprawidłowa rola wiadomości." }
        require(message.isNotBlank()) { "Wiadomość nie może być pusta." }
        writableDatabase.insertOrThrow("chat",null,ContentValues().apply {
            put("role",role); put("message",message); put("created",System.currentTimeMillis()); put("conversation_id",conversationId)
        })
        if (role == "user") {
            val current = readableDatabase.rawQuery("SELECT title FROM conversations WHERE id=?",arrayOf(conversationId.toString())).use { if(it.moveToFirst()) it.getString(0) else "" }
            if (current == "Nowa rozmowa" || current == "Poprzednia rozmowa") {
                val title = message.replace(Regex("\\s+")," ").trim().take(48).ifBlank { "Nowa rozmowa" }
                renameConversation(conversationId,title)
            } else writableDatabase.execSQL("UPDATE conversations SET updated=? WHERE id=?",arrayOf(System.currentTimeMillis(),conversationId))
        } else writableDatabase.execSQL("UPDATE conversations SET updated=? WHERE id=?",arrayOf(System.currentTimeMillis(),conversationId))
    }
    fun clearChat(conversationId: Long) { writableDatabase.delete("chat","conversation_id=?",arrayOf(conversationId.toString())) }
    fun deleteLastAssistantMessage(conversationId: Long) {
        writableDatabase.delete("chat","id=(SELECT MAX(id) FROM chat WHERE role=? AND conversation_id=?)",arrayOf("assistant",conversationId.toString()))
    }
    fun updateMessage(id: Long, message: String) {
        require(message.isNotBlank()) { "Wiadomość nie może być pusta." }
        writableDatabase.update("chat",ContentValues().apply { put("message",message.trim()) },"id=?",arrayOf(id.toString()))
    }
    fun deleteMessagesAfter(conversationId: Long, messageId: Long) {
        writableDatabase.delete("chat","conversation_id=? AND id>?",arrayOf(conversationId.toString(),messageId.toString()))
    }
}
