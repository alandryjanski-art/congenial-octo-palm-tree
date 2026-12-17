package com.ascend.app.data

data class ChatItem(val id: Long, val role: String, val message: String, val created: Long)
data class Conversation(val id: Long, val title: String, val created: Long, val updated: Long, val messageCount: Int)
