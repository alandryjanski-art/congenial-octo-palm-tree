package com.ascend.app.data

import android.content.ContentValues
import com.ascend.app.core.CoreMemoryStore
import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun export(db: AscendDatabase, memory: CoreMemoryStore): String {
        val root=JSONObject().put("format","ASCEND_BACKUP").put("schemaVersion",4).put("exportedAt",System.currentTimeMillis())
        root.put("tasks",JSONArray().apply{db.tasks().forEach{put(JSONObject().put("title",it.title).put("detail",it.detail).put("due",it.due).put("done",it.done))}})
        root.put("projects",JSONArray().apply {
            db.projects().forEach { project ->
                val milestones = db.milestones(project.id)
                put(JSONObject()
                    .put("title",project.title)
                    .put("detail",project.detail)
                    .put("progress",project.progress)
                    .put("milestones",JSONArray().apply {
                        milestones.forEach { milestone ->
                            put(JSONObject()
                                .put("title",milestone.title)
                                .put("detail",milestone.detail)
                                .put("due",milestone.due)
                                .put("done",milestone.done)
                                .put("dependsOnIndex",MilestoneBackupLinks.dependencyIndex(milestones,milestone.dependsOn)))
                        }
                    }))
            }
        })
        root.put("notes",JSONArray().apply{db.notes().forEach{put(JSONObject().put("title",it.title).put("body",it.body).put("url",it.url).put("created",it.created))}})
        root.put("reviewCards",JSONArray().apply{db.allReviewCards().forEach{put(JSONObject().put("prompt",it.prompt).put("answer",it.answer).put("intervalDays",it.intervalDays).put("ease",it.ease).put("repetitions",it.repetitions).put("dueAt",it.dueAt))}})
        root.put("chat",JSONArray().apply{db.chat().forEach{put(JSONObject().put("role",it.role).put("message",it.message).put("created",it.created))}})
        root.put("focusSessions",JSONArray().apply {
            db.focusSessions(5_000).asReversed().forEach { session ->
                put(JSONObject()
                    .put("label",session.label)
                    .put("durationSeconds",session.durationSeconds)
                    .put("startedAt",session.startedAt))
            }
        })
        root.put("memories",JSONArray().apply{memory.all().forEach{put(JSONObject().put("title",it.title).put("content",it.content))}})
        return root.toString(2)
    }

    fun restore(db: AscendDatabase, memory: CoreMemoryStore, json: String): Int {
        val root=JSONObject(json)
        require(root.optString("format")=="ASCEND_BACKUP") { "Nieprawidłowy plik kopii ASCEND." }
        val version=root.optInt("schemaVersion",2)
        require(version in 2..4) { "Ta wersja kopii ASCEND nie jest obsługiwana." }
        val sql=db.writableDatabase
        val memoryDb=memory.writableDatabase
        var count=0
        sql.beginTransaction()
        try {
            memoryDb.beginTransaction()
            try {
            val tasks=root.optJSONArray("tasks") ?: JSONArray()
            for(i in 0 until tasks.length()){val o=tasks.getJSONObject(i);sql.insertOrThrow("tasks",null,ContentValues().apply{put("title",o.optString("title"));put("detail",o.optString("detail"));put("due",o.optString("due"));put("done",if(o.optBoolean("done"))1 else 0)});count++}
            val projects=root.optJSONArray("projects") ?: JSONArray()
            for(i in 0 until projects.length()){
                val o=projects.getJSONObject(i);val id=sql.insertOrThrow("projects",null,ContentValues().apply{put("title",o.optString("title"));put("detail",o.optString("detail"));put("progress",o.optInt("progress").coerceIn(0,100))});count++
                val milestones=o.optJSONArray("milestones") ?: JSONArray()
                val insertedIds=mutableListOf<Long>()
                for(j in 0 until milestones.length()){val m=milestones.getJSONObject(j);val milestoneId=sql.insertOrThrow("milestones",null,ContentValues().apply{put("project_id",id);put("title",m.optString("title"));put("detail",m.optString("detail"));put("due",m.optString("due"));put("done",if(m.optBoolean("done"))1 else 0)});insertedIds+=milestoneId;count++}
                for(j in 0 until milestones.length()){
                    val dependencyIndex=milestones.getJSONObject(j).optInt("dependsOnIndex",-1).takeIf{it>=0}
                    val dependencyId=MilestoneBackupLinks.resolveDependencyId(insertedIds,dependencyIndex,j)
                    if(dependencyId!=null) sql.update("milestones",ContentValues().apply{put("depends_on",dependencyId)},"id=?",arrayOf(insertedIds[j].toString()))
                }
            }
            val notes=root.optJSONArray("notes") ?: JSONArray()
            for(i in 0 until notes.length()){val o=notes.getJSONObject(i);sql.insertOrThrow("notes",null,ContentValues().apply{put("title",o.optString("title"));put("body",o.optString("body"));put("url",o.optString("url"));put("created",o.optLong("created",System.currentTimeMillis()))});count++}
            val cards=root.optJSONArray("reviewCards") ?: JSONArray()
            for(i in 0 until cards.length()){val o=cards.getJSONObject(i);sql.insertOrThrow("review_cards",null,ContentValues().apply{put("prompt",o.optString("prompt"));put("answer",o.optString("answer"));put("interval_days",o.optInt("intervalDays"));put("ease",o.optDouble("ease",2.5));put("repetitions",o.optInt("repetitions"));put("due_at",o.optLong("dueAt",System.currentTimeMillis()))});count++}
            val chat=root.optJSONArray("chat") ?: JSONArray()
            for(i in 0 until chat.length()){val o=chat.getJSONObject(i);sql.insertOrThrow("chat",null,ContentValues().apply{put("role",o.optString("role"));put("message",o.optString("message"));put("created",o.optLong("created",System.currentTimeMillis()))});count++}
            val focusSessions=root.optJSONArray("focusSessions") ?: JSONArray()
            for(i in 0 until focusSessions.length()) {
                val o=focusSessions.getJSONObject(i)
                val duration=o.optInt("durationSeconds",0)
                val started=o.optLong("startedAt",0L)
                if(duration in 60..14_400 && started > 0L && started <= System.currentTimeMillis() + 300_000L) {
                    sql.insertOrThrow("focus_sessions",null,ContentValues().apply {
                        put("label",o.optString("label").trim().take(80))
                        put("duration_seconds",duration)
                        put("started_at",started)
                    })
                    count++
                }
            }
            val memories=root.optJSONArray("memories") ?: JSONArray()
            for(i in 0 until memories.length()){val o=memories.getJSONObject(i);memory.add(o.optString("title"),o.optString("content"));count++}
            sql.setTransactionSuccessful()
            memoryDb.setTransactionSuccessful()
            } finally { memoryDb.endTransaction() }
        } finally { sql.endTransaction() }
        return count
    }
}
