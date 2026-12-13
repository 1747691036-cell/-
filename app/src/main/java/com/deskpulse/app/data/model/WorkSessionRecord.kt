package com.deskpulse.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "work_session_records")
data class WorkSessionRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String, // YYYY-MM-DD
    val startedAt: Long,
    val endedAt: Long,
    val totalWorkMinutes: Int,
    val standUpsCompleted: Int,
    val waterCups: Int
)
