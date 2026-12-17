package com.ascend.app.data

data class ChatItem(
    val id: Long,
    val role: String,
    val message: String,
    val created: Long
)
