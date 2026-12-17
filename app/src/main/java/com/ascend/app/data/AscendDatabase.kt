package com.ascend.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AscendDatabase(context: Context) : SQLiteOpenHelper(context, "ascend.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', due TEXT NOT NULL DEFAULT '', done INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE projects(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', progress INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT NOT NULL DEFAULT '', url TEXT NOT NULL DEFAULT '', created INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, message TEXT NOT NULL, created INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun tasks(): List<TaskItem> = readableDatabase.rawQuery("SELECT id,title,detail,due,done FROM tasks ORDER BY done ASC,id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(TaskItem(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4) == 1)) }
    }
    fun addTask(title: String, detail: String, due: String) {
        writableDatabase.insertOrThrow("tasks", null, ContentValues().apply { put("title",title); put("detail",detail); put("due",due) })
    }
    fun toggleTask(id: Long, done: Boolean) {
        writableDatabase.update("tasks", ContentValues().apply { put("done",if(done) 1 else 0) }, "id=?", arrayOf(id.toString()))
    }
    fun deleteTask(id: Long) { writableDatabase.delete("tasks", "id=?", arrayOf(id.toString())) }

    fun projects(): List<ProjectItem> = readableDatabase.rawQuery("SELECT id,title,detail,progress FROM projects ORDER BY id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(ProjectItem(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3))) }
    }
    fun addProject(title: String, detail: String) {
        writableDatabase.insertOrThrow("projects", null, ContentValues().apply { put("title",title); put("detail",detail); put("progress",0) })
    }
    fun setProjectProgress(id: Long, progress: Int) {
        writableDatabase.update("projects", ContentValues().apply { put("progress",progress.coerceIn(0,100)) }, "id=?", arrayOf(id.toString()))
    }
    fun deleteProject(id: Long) { writableDatabase.delete("projects", "id=?", arrayOf(id.toString())) }

    fun notes(): List<NoteItem> = readableDatabase.rawQuery("SELECT id,title,body,url,created FROM notes ORDER BY id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(NoteItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) }
    }
    fun addNote(title: String, body: String, url: String) {
        writableDatabase.insertOrThrow("notes", null, ContentValues().apply { put("title",title); put("body",body); put("url",url); put("created",System.currentTimeMillis()) })
    }
    fun deleteNote(id: Long) { writableDatabase.delete("notes", "id=?", arrayOf(id.toString())) }

    fun chat(): List<ChatItem> = readableDatabase.rawQuery("SELECT id,role,message,created FROM chat ORDER BY id ASC", null).use { c ->
        buildList { while (c.moveToNext()) add(ChatItem(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3))) }
    }
    fun addChat(role: String, message: String) {
        writableDatabase.insertOrThrow("chat", null, ContentValues().apply { put("role",role); put("message",message); put("created",System.currentTimeMillis()) })
    }
    fun clearChat() { writableDatabase.delete("chat", null, null) }
}
