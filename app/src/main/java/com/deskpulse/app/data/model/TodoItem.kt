package com.deskpulse.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class TodoPriority(val label: String) {
    HIGH("高优"),
    MEDIUM("常规"),
    LOW("低优")
}

enum class TodoCategory(val label: String) {
    WORK("工作"),
    PERSONAL("个人"),
    READ_LATER("稍后深读")
}

@Entity(tableName = "todo_items")
data class TodoItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val note: String = "",
    val priority: TodoPriority = TodoPriority.MEDIUM,
    val category: TodoCategory = TodoCategory.WORK,
    val isCompleted: Boolean = false,
    val isPinnedFocus: Boolean = false,
    val sourceUrl: String? = null,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
