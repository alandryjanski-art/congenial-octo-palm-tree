package com.ascend.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class GoalItem(val id: Long, val title: String, val description: String, val status: String, val createdAt: Long)
data class MilestoneItem(val id: Long, val goalId: Long, val title: String, val status: String)
data class StudyCardItem(val id: Long, val deck: String, val question: String, val answer: String, val streak: Int)
data class CheckpointItem(val id: Long, val project: String, val summary: String, val createdAt: Long)
data class ResearchSourceItem(val id: Long, val title: String, val url: String, val note: String)

class AscendIntelligenceStore(context: Context) : SQLiteOpenHelper(context, "ascend_intelligence.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE goals(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,description TEXT NOT NULL,status TEXT NOT NULL,created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE milestones(id INTEGER PRIMARY KEY AUTOINCREMENT,goal_id INTEGER NOT NULL,title TEXT NOT NULL,status TEXT NOT NULL)")
        db.execSQL("CREATE TABLE study_cards(id INTEGER PRIMARY KEY AUTOINCREMENT,deck TEXT NOT NULL,question TEXT NOT NULL,answer TEXT NOT NULL,streak INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE INDEX idx_study_deck ON study_cards(deck,id)")
        db.execSQL("CREATE TABLE checkpoints(id INTEGER PRIMARY KEY AUTOINCREMENT,project TEXT NOT NULL,summary TEXT NOT NULL,created_at INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE research_sources(id INTEGER PRIMARY KEY AUTOINCREMENT,title TEXT NOT NULL,url TEXT NOT NULL,note TEXT NOT NULL,created_at INTEGER NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    fun createGoal(title: String, description: String = ""): Long {
        require(title.isNotBlank()) { "Nazwa celu jest wymagana." }
        return writableDatabase.insertOrThrow("goals", null, ContentValues().apply { put("title",title.trim().take(160)); put("description",description.trim().take(3000)); put("status","active"); put("created_at",System.currentTimeMillis()) })
    }
    fun goals(): List<GoalItem> = readableDatabase.rawQuery("SELECT id,title,description,status,created_at FROM goals ORDER BY created_at DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(GoalItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getLong(4))) }
    }
    fun addMilestone(goalId: Long, title: String): Long {
        require(goals().any { it.id == goalId }) { "Nie znaleziono celu." }
        require(title.isNotBlank()) { "Nazwa etapu jest wymagana." }
        return writableDatabase.insertOrThrow("milestones",null,ContentValues().apply { put("goal_id",goalId); put("title",title.trim().take(180)); put("status","open") })
    }
    fun milestones(goalId: Long): List<MilestoneItem> = readableDatabase.rawQuery("SELECT id,goal_id,title,status FROM milestones WHERE goal_id=? ORDER BY id",arrayOf(goalId.toString())).use { c ->
        buildList { while(c.moveToNext()) add(MilestoneItem(c.getLong(0),c.getLong(1),c.getString(2),c.getString(3))) }
    }
    fun addCard(deck: String, question: String, answer: String): Long {
        require(deck.isNotBlank() && question.isNotBlank() && answer.isNotBlank()) { "Talia, pytanie i odpowiedź są wymagane." }
        return writableDatabase.insertOrThrow("study_cards",null,ContentValues().apply { put("deck",deck.trim().take(100)); put("question",question.trim().take(500)); put("answer",answer.trim().take(1500)); put("streak",0) })
    }
    fun cards(deck: String): List<StudyCardItem> = readableDatabase.rawQuery("SELECT id,deck,question,answer,streak FROM study_cards WHERE deck=? ORDER BY id",arrayOf(deck)).use { c ->
        buildList { while(c.moveToNext()) add(StudyCardItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3),c.getInt(4))) }
    }
    fun gradeCard(id: Long, correct: Boolean): Int {
        val old = readableDatabase.rawQuery("SELECT streak FROM study_cards WHERE id=?",arrayOf(id.toString())).use { if(it.moveToFirst()) it.getInt(0) else return -1 }
        val next = if(correct) (old+1).coerceAtMost(12) else 0
        writableDatabase.update("study_cards",ContentValues().apply { put("streak",next) },"id=?",arrayOf(id.toString()))
        return next
    }
    fun checkpoint(project: String, summary: String): Long {
        require(project.isNotBlank() && summary.isNotBlank()) { "Projekt i podsumowanie są wymagane." }
        return writableDatabase.insertOrThrow("checkpoints",null,ContentValues().apply { put("project",project.trim().take(160)); put("summary",summary.trim().take(5000)); put("created_at",System.currentTimeMillis()) })
    }
    fun checkpoints(project: String): List<CheckpointItem> = readableDatabase.rawQuery("SELECT id,project,summary,created_at FROM checkpoints WHERE project=? ORDER BY created_at DESC",arrayOf(project)).use { c ->
        buildList { while(c.moveToNext()) add(CheckpointItem(c.getLong(0),c.getString(1),c.getString(2),c.getLong(3))) }
    }
    fun saveSource(title: String, url: String, note: String = ""): Long {
        require(title.isNotBlank() && url.startsWith("https://")) { "Źródło musi mieć nazwę i bezpieczny adres HTTPS." }
        return writableDatabase.insertOrThrow("research_sources",null,ContentValues().apply { put("title",title.trim().take(240)); put("url",url.trim().take(1200)); put("note",note.trim().take(2000)); put("created_at",System.currentTimeMillis()) })
    }
    fun sources(): List<ResearchSourceItem> = readableDatabase.rawQuery("SELECT id,title,url,note FROM research_sources ORDER BY created_at DESC",null).use { c ->
        buildList { while(c.moveToNext()) add(ResearchSourceItem(c.getLong(0),c.getString(1),c.getString(2),c.getString(3))) }
    }
    fun updateGoal(id: Long, title: String?, description: String?, status: String?): Int {
        require(status == null || status in setOf("active", "paused", "done")) { "Status celu musi być active, paused albo done." }
        val values = ContentValues()
        title?.trim()?.takeIf { it.isNotBlank() }?.let { values.put("title", it.take(160)) }
        description?.let { values.put("description", it.trim().take(3000)) }
        status?.let { values.put("status", it) }
        return if (values.size() == 0) 0 else writableDatabase.update("goals", values, "id=?", arrayOf(id.toString()))
    }
    fun setMilestoneStatus(id: Long, status: String): Int {
        require(status in setOf("open", "done")) { "Status etapu musi być open albo done." }
        return writableDatabase.update("milestones", ContentValues().apply { put("status", status) }, "id=?", arrayOf(id.toString()))
    }
    fun projectProgress(project: String, workspace: WorkspaceStore): String {
        val tasks = workspace.tasks(includeDone = true).filter { it.projectId != null && workspace.projects().any { p -> p.id == it.projectId && p.title.equals(project, true) } }
        val done = tasks.count { it.status == "done" }
        return "Projekt: $project\\nZadania otwarte: ${tasks.size}\\nZadania ukończone: $done\\nPostęp zadań: ${if(tasks.isEmpty()) 0 else done * 100 / tasks.size}%"
    }
    fun dashboard(workspace: WorkspaceStore, memoryCount: Int): String {
        val activeGoals = goals().count { it.status == "active" }
        val openTasks = workspace.tasks().size
        val activeProjects = workspace.projects().count { it.status == "active" }
        val cardCount = readableDatabase.rawQuery("SELECT COUNT(*) FROM study_cards",null).use { if(it.moveToFirst()) it.getInt(0) else 0 }
        val checkpointCount = readableDatabase.rawQuery("SELECT COUNT(*) FROM checkpoints",null).use { if(it.moveToFirst()) it.getInt(0) else 0 }
        return "PULPIT ASCEND\nAktywne cele: $activeGoals\nOtwarte zadania: $openTasks\nAktywne projekty: $activeProjects\nFiszki: $cardCount\nPunkty kontrolne: $checkpointCount\nWspomnienia: $memoryCount\nDokumenty: ${workspace.documents().size}"
    }
}
