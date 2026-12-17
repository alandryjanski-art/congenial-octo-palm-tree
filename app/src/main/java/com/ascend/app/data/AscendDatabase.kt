package com.ascend.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local conversation storage.
 *
 * Version 5 creates only the chat table for new installations. Existing v4
 * databases are upgraded without dropping legacy tables, preserving user data.
 */
class AscendDatabase(context: Context) : SQLiteOpenHelper(context, "ascend.db", null, 5) {
    override fun onCreate(db: SQLiteDatabase) {
        createChatTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Deliberately non-destructive: existing chat history and legacy data remain intact.
        createChatTable(db)
    }

    private fun createChatTable(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE IF NOT EXISTS chat(" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "role TEXT NOT NULL, " +
                "message TEXT NOT NULL, " +
                "created INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_chat_created ON chat(id)")
    }

    fun chat(): List<ChatItem> =
        readableDatabase.rawQuery(
            "SELECT id,role,message,created FROM chat ORDER BY id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        ChatItem(
                            id = cursor.getLong(0),
                            role = cursor.getString(1),
                            message = cursor.getString(2),
                            created = cursor.getLong(3)
                        )
                    )
                }
            }
        }

    fun addChat(role: String, message: String) {
        require(role == "user" || role == "assistant") { "Nieprawidłowa rola wiadomości." }
        require(message.isNotBlank()) { "Wiadomość nie może być pusta." }
        writableDatabase.insertOrThrow(
            "chat",
            null,
            ContentValues().apply {
                put("role", role)
                put("message", message)
                put("created", System.currentTimeMillis())
            }
        )
    }

    fun clearChat() {
        writableDatabase.delete("chat", null, null)
    }

    fun deleteLastAssistantMessage() {
        writableDatabase.delete(
            "chat",
            "id=(SELECT MAX(id) FROM chat WHERE role=?)",
            arrayOf("assistant")
        )
    }
}
