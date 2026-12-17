package com.ascend.app.data

data class TaskItem(val id: Long, val title: String, val detail: String, val due: String, val done: Boolean)
data class ProjectItem(val id: Long, val title: String, val detail: String, val progress: Int)
data class ProjectMilestone(val id: Long, val projectId: Long, val title: String, val detail: String, val due: String, val done: Boolean, val dependsOn: Long?)
data class NoteItem(val id: Long, val title: String, val body: String, val url: String, val created: Long)
data class ChatItem(val id: Long, val role: String, val message: String, val created: Long)
data class ReviewCard(val id: Long, val prompt: String, val answer: String, val intervalDays: Int, val ease: Double, val repetitions: Int, val dueAt: Long)
data class FocusSession(val id: Long, val label: String, val durationSeconds: Int, val startedAt: Long)
