package com.ascend.app.data

import org.json.JSONArray
import org.json.JSONObject

object BackupManager {
    fun export(tasks: List<TaskItem>, projects: List<ProjectItem>, notes: List<NoteItem>): String {
        val root = JSONObject().put("schemaVersion", 1).put("exportedAt", System.currentTimeMillis())
        root.put("tasks", JSONArray().apply { tasks.forEach { put(JSONObject().put("title",it.title).put("detail",it.detail).put("due",it.due).put("done",it.done)) } })
        root.put("projects", JSONArray().apply { projects.forEach { put(JSONObject().put("title",it.title).put("detail",it.detail).put("progress",it.progress)) } })
        root.put("notes", JSONArray().apply { notes.forEach { put(JSONObject().put("title",it.title).put("body",it.body).put("url",it.url).put("created",it.created)) } })
        return root.toString(2)
    }
}
