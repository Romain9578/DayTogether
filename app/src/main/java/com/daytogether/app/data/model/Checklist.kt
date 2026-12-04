package com.daytogether.app.data.model

import java.time.Instant

data class ChecklistItem(val id: Long, val text: String, val completed: Boolean)

data class Checklist(
    val id: Long,
    val title: String,
    val profileId: Long?,
    val createdAt: Instant,
    val items: List<ChecklistItem>,
    val eventId: Long? = null
) {
    val completedCount: Int get() = items.count { it.completed }
    val remainingCount: Int get() = items.size - completedCount
    val progress: Float get() = if (items.isEmpty()) 0f else completedCount.toFloat() / items.size
}
