package com.ascend.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class AscendDatabase(context: Context) : SQLiteOpenHelper(context, "ascend.db", null, 4) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE tasks(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', due TEXT NOT NULL DEFAULT '', done INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE projects(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', progress INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE notes(id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, body TEXT NOT NULL DEFAULT '', url TEXT NOT NULL DEFAULT '', created INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE chat(id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, message TEXT NOT NULL, created INTEGER NOT NULL)")
        createV2(db)
        createV3(db)
        createV4(db)
    }
    private fun createV2(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS milestones(id INTEGER PRIMARY KEY AUTOINCREMENT, project_id INTEGER NOT NULL, title TEXT NOT NULL, detail TEXT NOT NULL DEFAULT '', due TEXT NOT NULL DEFAULT '', done INTEGER NOT NULL DEFAULT 0, depends_on INTEGER, FOREIGN KEY(project_id) REFERENCES projects(id) ON DELETE CASCADE)")
        db.execSQL("CREATE TABLE IF NOT EXISTS review_cards(id INTEGER PRIMARY KEY AUTOINCREMENT, prompt TEXT NOT NULL, answer TEXT NOT NULL, interval_days INTEGER NOT NULL DEFAULT 0, ease REAL NOT NULL DEFAULT 2.5, repetitions INTEGER NOT NULL DEFAULT 0, due_at INTEGER NOT NULL DEFAULT 0)")
    }
    private fun createV3(db: SQLiteDatabase) {
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_tasks_due_done ON tasks(due,done)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_milestones_project ON milestones(project_id)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_milestones_dependency ON milestones(depends_on)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_review_due ON review_cards(due_at)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_notes_created ON notes(created)")
    }
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }
    private fun createV4(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS focus_sessions(id INTEGER PRIMARY KEY AUTOINCREMENT, label TEXT NOT NULL DEFAULT '', duration_seconds INTEGER NOT NULL, started_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_focus_started ON focus_sessions(started_at)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createV2(db)
        if (oldVersion < 3) createV3(db)
        if (oldVersion < 4) createV4(db)
    }

    fun tasks(): List<TaskItem> = readableDatabase.rawQuery("SELECT id,title,detail,due,done FROM tasks ORDER BY done ASC,id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(TaskItem(c.getLong(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4) == 1)) }
    }
    fun addTask(title: String, detail: String, due: String) {
        require(title.isNotBlank()) { "Nazwa zadania jest wymagana." }
        writableDatabase.insertOrThrow("tasks", null, ContentValues().apply { put("title",title.trim()); put("detail",detail.trim()); put("due",due.trim()) })
    }
    fun updateTask(id: Long, title: String, detail: String, due: String): Int {
        require(title.isNotBlank()) { "Nazwa zadania jest wymagana." }
        return writableDatabase.update("tasks", ContentValues().apply { put("title",title.trim()); put("detail",detail.trim()); put("due",due.trim()) }, "id=?", arrayOf(id.toString()))
    }
    fun toggleTask(id: Long, done: Boolean) { writableDatabase.update("tasks", ContentValues().apply { put("done",if(done) 1 else 0) }, "id=?", arrayOf(id.toString())) }
    fun deleteTask(id: Long) { writableDatabase.delete("tasks", "id=?", arrayOf(id.toString())) }

    fun projects(): List<ProjectItem> = readableDatabase.rawQuery("SELECT id,title,detail,progress FROM projects ORDER BY id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(ProjectItem(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3))) }
    }
    fun addProject(title: String, detail: String) { writableDatabase.insertOrThrow("projects", null, ContentValues().apply { put("title",title); put("detail",detail); put("progress",0) }) }
    fun setProjectProgress(id: Long, progress: Int) { writableDatabase.update("projects", ContentValues().apply { put("progress",progress.coerceIn(0,100)) }, "id=?", arrayOf(id.toString())) }
    fun deleteProject(id: Long) { writableDatabase.delete("milestones", "project_id=?", arrayOf(id.toString())); writableDatabase.delete("projects", "id=?", arrayOf(id.toString())) }

    fun milestones(projectId: Long): List<ProjectMilestone> = readableDatabase.rawQuery("SELECT id,project_id,title,detail,due,done,depends_on FROM milestones WHERE project_id=? ORDER BY id", arrayOf(projectId.toString())).use { c ->
        buildList { while(c.moveToNext()) add(ProjectMilestone(c.getLong(0),c.getLong(1),c.getString(2),c.getString(3),c.getString(4),c.getInt(5)==1,if(c.isNull(6)) null else c.getLong(6))) }
    }
    fun addMilestone(projectId: Long, title: String, detail: String = "", due: String = "", dependsOn: Long? = null): Long {
        require(title.isNotBlank())
        return writableDatabase.insertOrThrow("milestones", null, ContentValues().apply { put("project_id",projectId); put("title",title.trim()); put("detail",detail); put("due",due); if(dependsOn==null) putNull("depends_on") else put("depends_on",dependsOn) })
    }
    fun toggleMilestone(id: Long, done: Boolean): Boolean {
        val db=writableDatabase
        if(done) {
            val blocked=db.rawQuery("SELECT depends_on FROM milestones WHERE id=?",arrayOf(id.toString())).use { c ->
                c.moveToFirst() && !c.isNull(0) && db.rawQuery("SELECT done FROM milestones WHERE id=?",arrayOf(c.getLong(0).toString())).use { dep -> !dep.moveToFirst() || dep.getInt(0)!=1 }
            }
            if(blocked) return false
        } else {
            val hasCompletedDependent=db.rawQuery("SELECT id FROM milestones WHERE depends_on=? AND done=1 LIMIT 1",arrayOf(id.toString())).use { it.moveToFirst() }
            if(hasCompletedDependent) return false
        }
        db.update("milestones",ContentValues().apply{put("done",if(done)1 else 0)},"id=?",arrayOf(id.toString()))
        return true
    }
    fun deleteMilestone(id: Long) { writableDatabase.update("milestones",ContentValues().apply{putNull("depends_on")},"depends_on=?",arrayOf(id.toString())); writableDatabase.delete("milestones","id=?",arrayOf(id.toString())) }

    fun notes(): List<NoteItem> = readableDatabase.rawQuery("SELECT id,title,body,url,created FROM notes ORDER BY id DESC", null).use { c ->
        buildList { while (c.moveToNext()) add(NoteItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) }
    }
    fun addNote(title: String, body: String, url: String) { writableDatabase.insertOrThrow("notes", null, ContentValues().apply { put("title",title); put("body",body); put("url",url); put("created",System.currentTimeMillis()) }) }
    fun deleteNote(id: Long) { writableDatabase.delete("notes", "id=?", arrayOf(id.toString())) }
    fun deleteReviewCard(id: Long) { writableDatabase.delete("review_cards", "id=?", arrayOf(id.toString())) }

    fun chat(): List<ChatItem> = readableDatabase.rawQuery("SELECT id,role,message,created FROM chat ORDER BY id ASC", null).use { c ->
        buildList { while (c.moveToNext()) add(ChatItem(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3))) }
    }
    fun addChat(role: String, message: String) { writableDatabase.insertOrThrow("chat", null, ContentValues().apply { put("role",role); put("message",message); put("created",System.currentTimeMillis()) }) }
    fun clearChat() { writableDatabase.delete("chat", null, null) }
    fun deleteLastAssistantMessage() {
        writableDatabase.delete("chat", "id=(SELECT MAX(id) FROM chat WHERE role=?)", arrayOf("assistant"))
    }

    fun addReviewCard(prompt: String, answer: String): Long = writableDatabase.insertOrThrow("review_cards",null,ContentValues().apply{put("prompt",prompt);put("answer",answer);put("due_at",System.currentTimeMillis())})
    fun dueReviewCards(now: Long = System.currentTimeMillis()): List<ReviewCard> = readableDatabase.rawQuery("SELECT id,prompt,answer,interval_days,ease,repetitions,due_at FROM review_cards WHERE due_at<=? ORDER BY due_at",arrayOf(now.toString())).use { c ->
        buildList { while(c.moveToNext()) add(ReviewCard(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3),c.getDouble(4),c.getInt(5),c.getLong(6))) }
    }
    fun updateReviewCard(card: ReviewCard) { writableDatabase.update("review_cards",ContentValues().apply{put("interval_days",card.intervalDays);put("ease",card.ease);put("repetitions",card.repetitions);put("due_at",card.dueAt)},"id=?",arrayOf(card.id.toString())) }
    fun allReviewCards(): List<ReviewCard> = readableDatabase.rawQuery("SELECT id,prompt,answer,interval_days,ease,repetitions,due_at FROM review_cards ORDER BY due_at",null).use { c ->
        buildList { while(c.moveToNext()) add(ReviewCard(c.getLong(0),c.getString(1),c.getString(2),c.getInt(3),c.getDouble(4),c.getInt(5),c.getLong(6))) }
    }

    fun addFocusSession(label: String, durationSeconds: Int, startedAt: Long): Long {
        require(durationSeconds in 60..14_400) { "Sesja skupienia musi trwać od 1 minuty do 4 godzin." }
        require(startedAt > 0L && startedAt <= System.currentTimeMillis() + 300_000L) { "Nieprawidłowa data sesji." }
        return writableDatabase.insertOrThrow(
            "focus_sessions",
            null,
            ContentValues().apply {
                put("label", label.trim().take(80))
                put("duration_seconds", durationSeconds)
                put("started_at", startedAt)
            }
        )
    }

    fun focusSessions(limit: Int = 100): List<FocusSession> {
        val safeLimit = limit.coerceIn(1, 5_000)
        return readableDatabase.rawQuery(
            "SELECT id,label,duration_seconds,started_at FROM focus_sessions ORDER BY started_at DESC,id DESC LIMIT ?",
            arrayOf(safeLimit.toString())
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(FocusSession(c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3)))
                }
            }
        }
    }

}
