package com.ascend.app.data

data class TaskItem(val id: Long, val title: String, val detail: String, val due: String, val done: Boolean)
data class ProjectItem(val id: Long, val title: String, val detail: String, val progress: Int)
data class NoteItem(val id: Long, val title: String, val body: String, val url: String, val created: Long)
data class ChatItem(val id: Long, val role: String, val message: String, val created: Long)
